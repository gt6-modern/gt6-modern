// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.logging.LogUtils;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.energy.CompleteEnergyCatalog;
import org.gt6modern.core.energy.EnergyFamilyDefinition;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.PacketEnergyBuffer;
import org.gt6modern.core.energy.PacketEnergySnapshot;
import org.gt6modern.core.machine.EnergyMachinePhase;
import org.gt6modern.core.machine.EnergyMachineSnapshot;
import org.gt6modern.core.machine.EnergyMachineState;
import org.gt6modern.core.machine.EnergyTickResult;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.machine.SolarPanelEnvironment;
import org.gt6modern.core.machine.SolarPanelSnapshot;
import org.gt6modern.core.machine.SolarPanelState;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.energy.PacketEnergyCapabilityAdapter;
import org.gt6modern.neoforge.energy.PacketEnergyNbt;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.slf4j.Logger;

/** Server-authoritative platform shell for energy-producing/converting catalog machines. */
public final class MachineBlockEntity extends BlockEntity {
    private static final String MACHINE_DATA = "gt6modern_machine";
    private static final String SCHEMA = "schema_version";
    private static final String MACHINE_ID = "machine_id";
    private static final String ENERGY = "energy";
    private static final String SOLAR = "solar";
    static final int PERSISTENCE_SCHEMA_VERSION = 1;
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final long PROBE_PACKET_COUNT = Long.MAX_VALUE / 2;

    private final MachineCatalogEntry entry;
    private final EnergyMachineState energy;
    private final PacketEnergyBuffer buffer;
    private final Gt6EnergyHandler nativeHandler;
    private long observedServerTicks;
    private long lastEmittedUnits;
    private SolarPanelState solar;

    public MachineBlockEntity(BlockPos pos, BlockState state) {
        this(
            Gt6BlockEntities.familyType(entryOf((MachineBlock) state.getBlock()).family()),
            pos,
            state,
            entryOf((MachineBlock) state.getBlock())
        );
    }

    public MachineBlockEntity(BlockPos pos, BlockState state, NamespacedId machineId) {
        this(
            Gt6BlockEntities.familyType(entryOf(machineId).family()),
            pos,
            state,
            entryOf(machineId)
        );
    }

    private static MachineCatalogEntry entryOf(MachineBlock block) {
        return entryOf(block.machineId());
    }

    private static MachineCatalogEntry entryOf(NamespacedId machineId) {
        return MachineCatalog.loadDefault().get(machineId).orElseThrow(
            () -> new IllegalArgumentException("Unknown machine id " + machineId)
        );
    }


    @SuppressWarnings("unchecked")
    MachineBlockEntity(
        BlockEntityType<?> type,
        BlockPos pos,
        BlockState state,
        MachineCatalogEntry entry
    ) {
        super((BlockEntityType<MachineBlockEntity>) type, pos, state);
        this.entry = entry;
        EnergyTypeId accepted = energyType(entry.energyAccepted());
        EnergyTypeId emitted = energyType(entry.energyEmitted());
        long capacity = entry.capacity() > 0 ? entry.capacity() : 4096;
        long production = entry.input() > 0 ? entry.input() : 16;
        EnergyFamilyDefinition family = CompleteEnergyCatalog.loadDefault().require(emitted);
        this.buffer = new PacketEnergyBuffer(
            family, 1, capacity, capacity, capacity
        );
        this.nativeHandler = new PacketEnergyCapabilityAdapter(buffer, this::setChanged);
        this.energy = new EnergyMachineState(new EnergyMachineSnapshot(
            accepted, emitted, 0, capacity, production,
            entry.efficiency() > 0 ? entry.efficiency() : 10000, 0, 0, 0, 1
        ));
        this.solar = isElectricSolarPanel(entry) ? new SolarPanelState(Long.parseLong(entry.output())) : null;
    }

    public MachineCatalogEntry entry() {
        return entry;
    }

    public EnergyMachineSnapshot energyState() {
        return energy.snapshot();
    }

    public long observedServerTicks() {
        return observedServerTicks;
    }

    public long lastEmittedUnits() {
        return lastEmittedUnits;
    }

    /**
     * Native GT packet boundary for energy families. {@code side} is currently ignored:
     * a single family-wide handler is exposed on every face (placeholder semantics;
     * sided routing is not wired to catalog entries yet).
     */
    public Gt6EnergyHandler nativeEnergyHandler(Direction side) {
        if (!isEnergyFamily(entry.family())) return null;
        if (solar != null && side != null && side != facing()) return null;
        return nativeHandler;
    }

    /** Server-authoritative on/off state; retained across restart for electric solar panels. */
    public boolean setSolarStopped(boolean stopped) {
        if (solar == null) return false;
        solar.setStopped(stopped);
        setChanged();
        return true;
    }

    public SolarPanelSnapshot solarState() {
        return solar == null ? null : solar.snapshot();
    }

    public static void serverTick(
        Level level,
        BlockPos pos,
        BlockState state,
        MachineBlockEntity blockEntity
    ) {
        blockEntity.tickServer(level);
    }

    private void tickServer(Level level) {
        observedServerTicks++;
        if (solar != null) {
            tickSolar(level);
            return;
        }
        EnergyMachineSnapshot before = energy.snapshot();
        // fuelAvailable is intentionally constant: catalog machines have no fuel inventory
        // wired yet, so every tick is treated as fueled (placeholder semantics).
        java.util.List<Gt6EnergyHandler> neighbors = receivers(level);
        long demand = probeDemand(neighbors, energyType(entry.energyEmitted()));
        EnergyTickResult result = energy.tick(true, demand);
        lastEmittedUnits = 0;
        if (result.phase() == EnergyMachinePhase.EMITTED && result.emittedUnits() > 0) {
            long emitted = emitToReceivers(neighbors, result.emittedType(), result.emittedUnits());
            lastEmittedUnits = emitted;
            if (emitted < result.emittedUnits()) {
                // Probe/commit race: neighbours accepted less than the probed demand.
                energy.returnUndelivered(result.emittedUnits() - emitted);
            }
        }
        if (!energy.snapshot().equals(before)) {
            setChanged();
        }
    }

    private void tickSolar(Level level) {
        SolarPanelSnapshot before = solar.snapshot();
        boolean refreshSky = !before.skyKnown() || observedServerTicks % 600 == 5;
        SolarPanelEnvironment environment = new SolarPanelEnvironment(
            level.canSeeSky(getBlockPos().above()), level.isThundering(),
            level.dimension().location().getNamespace().equals("twilightforest"),
            level.isDay(), level.isRaining(),
            level.getBiome(getBlockPos()).value().getModifiedClimateSettings().downfall() > 0
        );
        // The legacy panel offers its freshly generated amount in one packet only to front.
        long offered = SolarPanelState.generated(environment,
            refreshSky ? environment.skyVisible() : before.skyVisible(), before.outputPerTick());
        boolean emitted = false;
        if (!before.stopped() && offered >= before.minimumOutput()) {
            Gt6EnergyHandler receiver = level.getCapability(
                Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, getBlockPos().relative(facing()), facing().getOpposite()
            );
            if (receiver != null && receiver.energyType().equals(energyType(entry.energyEmitted()))) {
                emitted = receiver.receive(new EnergyPacket(energyType(entry.energyEmitted()), offered, 1), false)
                    .acceptedPackets() > 0;
            }
        }
        solar.tick(environment, refreshSky, emitted);
        lastEmittedUnits = emitted ? offered : 0;
        if (!solar.snapshot().equals(before)) setChanged();
    }

    private Direction facing() {
        return getBlockState().hasProperty(HorizontalDirectionalBlock.FACING)
            ? getBlockState().getValue(HorizontalDirectionalBlock.FACING) : Direction.NORTH;
    }

    private static boolean isElectricSolarPanel(MachineCatalogEntry entry) {
        return entry.legacyId() == 10050 || entry.legacyId() == 10051;
    }

    private java.util.List<Gt6EnergyHandler> receivers(Level level) {
        java.util.List<Gt6EnergyHandler> receivers =
            new java.util.ArrayList<>(Direction.values().length);
        for (Direction side : Direction.values()) {
            Gt6EnergyHandler receiver = level.getCapability(
                Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                getBlockPos().relative(side),
                side.getOpposite()
            );
            if (receiver != null) {
                receivers.add(receiver);
            }
        }
        return receivers;
    }

    /**
     * Sums how many units the given receivers would accept right now, using simulated
     * (non-mutating) reception; type-mismatched receivers are skipped.
     */
    static long probeDemand(java.util.List<Gt6EnergyHandler> receivers, EnergyTypeId emitted) {
        long demand = 0;
        for (Gt6EnergyHandler receiver : receivers) {
            if (receiver == null || !receiver.energyType().equals(emitted)) continue;
            demand += receiver.receive(
                new EnergyPacket(emitted, 1, PROBE_PACKET_COUNT), true
            ).acceptedPackets();
        }
        return demand;
    }

    /**
     * Distributes {@code units} as whole one-unit packets across receivers in order,
     * skipping type mismatches; returns the total units actually accepted.
     */
    static long emitToReceivers(
        java.util.List<Gt6EnergyHandler> receivers,
        EnergyTypeId emitted,
        long units
    ) {
        long remaining = units;
        for (Gt6EnergyHandler receiver : receivers) {
            if (remaining <= 0) break;
            if (receiver == null || !receiver.energyType().equals(emitted)) continue;
            long accepted = receiver.receive(
                new EnergyPacket(emitted, 1, remaining), false
            ).acceptedPackets();
            remaining -= accepted;
        }
        return units - remaining;
    }

    private static boolean isEnergyFamily(MachineFamily family) {
        return switch (family) {
            case BURNING_BOX_GENERATOR, BOILER_TANK, STEAM_ENGINE, ENERGY_CONVERTER,
                 BATTERY_BOX, CRYSTAL_CHARGER, LASER_CHAIN, GEAR_BOX,
                 MULTIBLOCK_ENERGY, NUCLEAR_REACTOR -> true;
            default -> false;
        };
    }

    private static final java.util.Map<String, EnergyTypeId> ENERGY_SYMBOLS = buildEnergySymbols();

    private static java.util.Map<String, EnergyTypeId> buildEnergySymbols() {
        java.util.Map<String, EnergyTypeId> result = new java.util.HashMap<>();
        for (EnergyFamilyDefinition family : CompleteEnergyCatalog.loadDefault().entries()) {
            result.put(family.legacySymbol().toUpperCase(Locale.ROOT), family.id());
        }
        return java.util.Map.copyOf(result);
    }

    private static EnergyTypeId energyType(String raw) {
        if (raw == null || raw.isBlank()) return EnergyTypeId.gt6Modern("heat");
        EnergyTypeId mapped = ENERGY_SYMBOLS.get(raw.toUpperCase(Locale.ROOT));
        return mapped != null ? mapped : EnergyTypeId.gt6Modern(raw.toLowerCase(Locale.ROOT));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag machine = new CompoundTag();
        machine.putInt(SCHEMA, PERSISTENCE_SCHEMA_VERSION);
        machine.putString(MACHINE_ID, entry.id().toString());
        machine.put(ENERGY, PacketEnergyNbt.write(buffer.snapshot()));
        if (solar != null) {
            SolarPanelSnapshot state = solar.snapshot();
            CompoundTag solarTag = new CompoundTag();
            solarTag.putInt(SCHEMA, state.schemaVersion());
            solarTag.putLong("output", state.outputPerTick());
            solarTag.putLong(ENERGY, state.storedEnergy());
            solarTag.putBoolean("stopped", state.stopped());
            solarTag.putBoolean("active", state.active());
            solarTag.putBoolean("emitted", state.emittedEnergy());
            solarTag.putBoolean("sky_known", state.skyKnown());
            solarTag.putBoolean("sky_visible", state.skyVisible());
            machine.put(SOLAR, solarTag);
        }
        tag.put(MACHINE_DATA, machine);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains(MACHINE_DATA, Tag.TAG_COMPOUND)) return;
        CompoundTag machine = tag.getCompound(MACHINE_DATA);
        if (machine.getInt(SCHEMA) != PERSISTENCE_SCHEMA_VERSION) {
            LOGGER.warn(
                "Skipping machine {} save data: unsupported schema version {} (expected {})",
                entry.id(), machine.getInt(SCHEMA), PERSISTENCE_SCHEMA_VERSION
            );
            return;
        }
        if (machine.contains(ENERGY, Tag.TAG_COMPOUND)) {
            PacketEnergySnapshot snapshot = PacketEnergyNbt.read(machine.getCompound(ENERGY));
            buffer.restore(snapshot);
        }
        if (solar != null && machine.contains(SOLAR, Tag.TAG_COMPOUND)) {
            CompoundTag solarTag = machine.getCompound(SOLAR);
            solar = new SolarPanelState(new SolarPanelSnapshot(
                solarTag.getInt(SCHEMA), solarTag.getLong("output"), solarTag.getLong(ENERGY),
                solarTag.getBoolean("stopped"), solarTag.getBoolean("active"), solarTag.getBoolean("emitted"),
                solarTag.getBoolean("sky_known"), solarTag.getBoolean("sky_visible")
            ));
        }
    }
}
