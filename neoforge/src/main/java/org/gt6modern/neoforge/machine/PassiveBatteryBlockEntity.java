// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/**
 * P12-E06 S5: dedicated host BE for the legacy single-block passive batteries —
 * the {@code MultiTileEntityBatteryEU*}/{@code MultiTileEntityBatteryAdvEU*} rows
 * (EU) and {@code MultiTileEntityBatteryLU*} rows (LU), plus the Power Cells.
 *
 * <p>Legacy {@code TileEntityBase08Battery} semantics: a bare buffer with no
 * inventory, no self-production and no per-tick timer. Legacy world flow is
 * pull-driven (cables call doEnergyInjection/doEnergyExtraction directly); the
 * modern push model expresses that as a per-tick front dispatch of one
 * recommended-size packet, while every side keeps the full legacy reception
 * gates. Admission window is [{@code sizeRec/2} (or 1 when that is &le; 8),
 * {@code sizeRec*2}] unless the catalog row overrides it, capacity is
 * {@code V[tier] * material multiplier} from the legacy Loader registration,
 * and a single packet may still inject even when it overshoots the capacity
 * (the legacy single-packet remainder path).
 *
 * <p>{@code TileEntityBase09PowerCell} (Power Cell 14700/14701) refuses every
 * injection and, when its charge drops below the packet maximum, collapses to
 * its empty catalog variant. The ZPM (QU family, 14999) is a charge-preserving
 * portable deposit, never a world network input or output, as in the source artifact.
 */
public final class PassiveBatteryBlockEntity extends BlockEntity {
    private static final String DATA = "gt6modern_passive_battery";
    private static final int SCHEMA_VERSION = 1;
    private static final Logger LOGGER = LoggerFactory.getLogger("gt6modern.passive_battery");

    private static final java.util.Set<String> PASSIVE_CLASSES = java.util.Set.of(
        "MultiTileEntityBatteryEU8", "MultiTileEntityBatteryEU32", "MultiTileEntityBatteryEU128",
        "MultiTileEntityBatteryEU512", "MultiTileEntityBatteryEU2048",
        "MultiTileEntityBatteryAdvEU8", "MultiTileEntityBatteryAdvEU32", "MultiTileEntityBatteryAdvEU128",
        "MultiTileEntityBatteryAdvEU512", "MultiTileEntityBatteryAdvEU2048",
        "MultiTileEntityBatteryLU8", "MultiTileEntityBatteryLU32", "MultiTileEntityBatteryLU128",
        "MultiTileEntityBatteryLU512", "MultiTileEntityBatteryLU2048", "MultiTileEntityBatteryLU8192",
        "MultiTileEntityPowerCell", "MultiTileEntityAneutronicFusion", "MultiTileEntityZPM");

    /** Single-block battery and inert ZPM deposit identities. */
    public static boolean isPassiveBattery(MachineCatalogEntry entry) {
        return PASSIVE_CLASSES.contains(entry.legacyClass());
    }

    private static final int ZPM_ID = 14999;
    private static final long ZPM_CAPACITY = 2_000_000_000_000L;
    private static final int ZPM_TIER = 7;
    private static final int EMPTY_IV_POWER_CELL = 14600;
    private static final int FILLED_IV_POWER_CELL = 14601;
    private static final long IV_POWER_CELL_CAPACITY = 1_024_000_000L;
    private static final ResourceLocation EMPTY_IV_VARIANT =
        ResourceLocation.parse("gt6modern:machine/multiblock_processor/14600");

    private final long capacity;
    private final long sizeMin;
    private final long sizeRec;
    private final long sizeMax;
    private final EnergyTypeId type;
    private final boolean acceptsInjection;
    private final boolean inertDeposit;
    private final boolean collapsesWhenEmpty;
    private final ResourceLocation emptyVariant;
    private long stored;

    public PassiveBatteryBlockEntity(BlockPos pos, BlockState blockState) {
        super(Gt6BlockEntities.PASSIVE_BATTERY.get(), pos, blockState);
        MachineCatalogEntry entry = ((PassiveBatteryBlock) blockState.getBlock()).entry();
        Params params = paramsFor(entry);
        this.capacity = params.capacity();
        this.sizeRec = params.sizeRec();
        this.sizeMin = params.sizeMin();
        this.sizeMax = params.sizeMax();
        this.type = params.type();
        this.acceptsInjection = params.acceptsInjection();
        this.inertDeposit = entry.legacyId() == ZPM_ID;
        this.collapsesWhenEmpty = params.collapsesWhenEmpty();
        this.emptyVariant = params.emptyVariant();
        // Legacy NBT_ACTIVE_ENERGY rows (the filled Power Cell) place fully charged;
        // every other passive battery places empty and waits for cable charging.
        this.stored = params.filledOnPlace() ? capacity : 0;
    }

    public record Params(long capacity, long sizeRec, long sizeMin, long sizeMax, EnergyTypeId type,
                         boolean acceptsInjection, boolean filledOnPlace,
                         boolean collapsesWhenEmpty, ResourceLocation emptyVariant) {
    }

    /** Legacy Loader registration parameters, keyed by multi tile entity id. */
    public static Params paramsFor(MachineCatalogEntry entry) {
        int id = entry.legacyId();
        if (id >= 14000 && id <= 14004) return standard(id - 14000, 2_000, StarterEnergyTypes.ELECTRICITY);
        if (id >= 14010 && id <= 14014) return standard(id - 14010, 4_000, StarterEnergyTypes.ELECTRICITY);
        if (id >= 14020 && id <= 14024) return standard(id - 14020, 4_000, StarterEnergyTypes.ELECTRICITY);
        if (id >= 14030 && id <= 14034) return standard(id - 14030, 64_000, StarterEnergyTypes.ELECTRICITY);
        if (id >= 14040 && id <= 14044) return standard(id - 14040, 128_000, StarterEnergyTypes.ELECTRICITY);
        if (id >= 14500 && id <= 14505) return standard(id - 14500, 400_000, StarterEnergyTypes.LIGHT);
        if (id >= 14510 && id <= 14515) return standard(id - 14510, 800_000, StarterEnergyTypes.LIGHT);
        // 源版 14600/14601 是一次性便携 EU 电池，保留已发布的两种目录 ID。
        if (id == EMPTY_IV_POWER_CELL) {
            return new Params(0, 0, 0, 0, StarterEnergyTypes.ELECTRICITY, false, false, false, null);
        }
        if (id == FILLED_IV_POWER_CELL) {
            long voltage = LegacyVoltages.V[5];
            return new Params(IV_POWER_CELL_CAPACITY, voltage, 1, voltage,
                StarterEnergyTypes.ELECTRICITY, false, true, true, EMPTY_IV_VARIANT);
        }
        if (id == ZPM_ID) {
            long rated = LegacyVoltages.V[ZPM_TIER];
            return new Params(ZPM_CAPACITY, rated, 1, rated * 2, StarterEnergyTypes.QUANTUM,
                false, false, false, null);
        }
        if (id == 14700) return new Params(0, 0, 0, 0, StarterEnergyTypes.ELECTRICITY, false, false, false, null);
        if (id == 14701) return new Params(3_200_000L, LegacyVoltages.V[3], 1, LegacyVoltages.V[3],
            StarterEnergyTypes.ELECTRICITY, false, true, true, emptyVariantId());
        throw new IllegalArgumentException("not a passive battery identity: " + id + " (" + entry.legacyClass() + ")");
    }

    private static Params standard(int tier, long multiplier, EnergyTypeId type) {
        long input = LegacyVoltages.V[tier];
        // Legacy readFromNBT2: sizeMin = sizeRec/2, lifted to 1 while it stays <= 8.
        long sizeMin = input / 2 <= 8 ? 1 : input / 2;
        return new Params(input * multiplier, input, sizeMin, input * 2, type, true, false, false, null);
    }

    private static ResourceLocation emptyVariantId() {
        return ResourceLocation.parse("gt6modern:machine/battery_box/14700");
    }

    /** {@code TileEntityBase08Battery.doEnergyInjection}: the complete admission gate. */
    public EnergyReception receive(EnergyPacket packet, boolean simulate) {
        if (!acceptsInjection || sizeRec < 1 || !packet.energyType().equals(type)) {
            return new EnergyReception(0, stored, false);
        }
        long size = packet.absoluteSize();
        long amount = packet.packetCount();
        if (size < sizeMin || size > sizeMax) return new EnergyReception(0, stored, false);
        if (stored >= capacity) return new EnergyReception(0, stored, false);
        long consumed = Math.min(sizeRec, amount);
        while (consumed > 1 && stored + consumed * size > capacity) consumed--;
        // Legacy keeps the single-packet remainder: it injects even when it overshoots.
        if (!simulate && consumed > 0) {
            stored += consumed * size;
            setChanged();
        }
        return new EnergyReception(consumed, stored, false);
    }

    /**
     * Modern push expression of the legacy pull-driven battery: one
     * recommended-size packet per tick toward the front neighbour, exactly when
     * the buffer holds a whole legal packet.
     */
    public static void serverTick(Level level, BlockPos pos, BlockState blockState, PassiveBatteryBlockEntity battery) {
        if (level.isClientSide || battery.inertDeposit || battery.sizeRec < 1 || battery.stored < battery.sizeRec) return;
        Direction facing = blockState.getValue(BlockStateProperties.FACING);
        Gt6EnergyHandler receiver = level.getCapability(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos.relative(facing), facing.getOpposite()
        );
        if (receiver == null || !receiver.acceptsEnergyType(battery.type)) return;
        long accepted = receiver.receive(
            new EnergyPacket(battery.type, battery.sizeRec, 1), false
        ).acceptedPackets();
        if (accepted <= 0) return;
        battery.stored -= accepted * battery.sizeRec;
        battery.setChanged();
        // TileEntityBase09PowerCell: below one full packet the cell collapses to
        // its empty catalog variant (the legacy stack swap for block form).
        if (battery.collapsesWhenEmpty && battery.stored < battery.sizeMax) {
            BlockState collapse = collapseState(battery.emptyVariant, facing);
            if (collapse == null) {
                LOGGER.warn("Passive battery at {} cannot collapse to {}: the variant is not a "
                    + "registered block carrying a six-way facing property", pos, battery.emptyVariant);
            } else {
                level.setBlock(pos, collapse, 3);
            }
        }
    }

    /**
     * Resolves the block state a collapsing Power Cell switches to, or {@code null}
     * when the variant cannot be placed with the cell's facing. An unregistered id
     * resolves to AIR, whose state has no facing; crash surface 3 of issue #395.
     */
    static BlockState collapseState(ResourceLocation emptyVariant, Direction facing) {
        var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(emptyVariant);
        BlockState state = block.defaultBlockState();
        if (!state.hasProperty(BlockStateProperties.FACING)) return null;
        return state.setValue(BlockStateProperties.FACING, facing);
    }

    public long energyStored() {
        return stored;
    }

    /**
     * The cell's real catalog capacity, exposed for drop/clone decoration.
     */
    public long capacity() {
        return capacity;
    }

    /**
     * Applies the BATTERY_ENERGY payload carried by the BlockItem onto this
     * fresh cell. The carrier capacity is not authoritative: the stored value
     * is clamped against the cell's catalog capacity. A persisted zero is
     * honoured exactly.
     */
    public void applyPlacedCharge(long carriedStored) {
        this.stored = Math.max(0, Math.min(carriedStored, capacity));
        setChanged();
    }

    public EnergyTypeId batteryType() {
        return type;
    }

    public Gt6EnergyHandler nativeEnergyHandler(Direction side) {
        if (inertDeposit) return null;
        return new Gt6EnergyHandler() {
            @Override public EnergyTypeId energyType() { return type; }

            @Override public EnergyReception receive(EnergyPacket packet, boolean simulate) {
                // Legacy doInject is side-agnostic: cables pull from every face.
                return PassiveBatteryBlockEntity.this.receive(packet, simulate);
            }
        };
    }

    private String machineId() {
        return ((PassiveBatteryBlock) getBlockState().getBlock()).entry().id().toString();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag data = new CompoundTag();
        data.putInt("schema_version", SCHEMA_VERSION);
        data.putString("machine_id", machineId());
        data.putLong("energy", stored);
        tag.put(DATA, data);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains(DATA)) {
            // Any failed/missing legacy payload leaves the fresh cell empty; the
            // constructed filledOnPlace charge must never survive a persistence load.
            stored = 0;
            if (tag.contains(LegacyMachineEnergyData.ROOT)) {
                LegacyMachineEnergyData legacy = LegacyMachineEnergyData.parse(
                    tag, machineId(), type, capacity);
                if (legacy.valid()) {
                    stored = Math.min(legacy.energy(), capacity);
                    setChanged();
                } else if (legacy.present()) {
                    LOGGER.warn("Discarding unrecognised legacy passive battery payload at {} for {}",
                        worldPosition, machineId());
                }
            }
            return;
        }
        // Wrongtype at the persisted load boundary must fail safe: never keep the
        // freshly constructed (minted) charge.
        if (!tag.contains(DATA, Tag.TAG_COMPOUND)) {
            LOGGER.warn("Discarding incorrectly typed passive battery payload at {} for {}", worldPosition, machineId());
            stored = 0;
            return;
        }
        CompoundTag raw = tag.getCompound(DATA);
        long loaded = parse(raw);
        if (loaded < 0) {
            // Corrupt/unknown payload must not mint a charge into the fresh cell.
            LOGGER.warn("Discarding unrecognised passive battery payload at {} for {}", worldPosition, machineId());
            stored = 0;
            return;
        }
        // Legacy readFromNBT2 clamps the persisted charge into the capacity.
        stored = Math.min(loaded, capacity);
    }

    /**
     * Version-aware, type-strict payload reader. Current payloads carry
     * schema_version=1 with a string machine_id; only a genuinely absent version
     * marker is treated as v0. A wrongly typed/unknown version marker,
     * mismatched machine_id, or missing/mistyped energy fails closed (-1).
     */
    private long parse(CompoundTag raw) {
        if (raw.contains("schema_version")) {
            if (!raw.contains("schema_version", Tag.TAG_INT)
                || raw.getInt("schema_version") != SCHEMA_VERSION) {
                return -1;
            }
            if (!raw.contains("machine_id", Tag.TAG_STRING) || !machineId().equals(raw.getString("machine_id"))) {
                return -1;
            }
        }
        if (!raw.contains("energy", Tag.TAG_LONG)) return -1;
        long energy = raw.getLong("energy");
        return energy < 0 ? -1 : energy;
    }
}
