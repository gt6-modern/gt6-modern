// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.BatteryBoxEnergyLogic;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/**
 * P12-E06 S3: world endpoint for the legacy battery box
 * ({@code TileEntityBase10EnergyBatBox} + {@code MultiTileEntityBatteryBox[Large]}).
 *
 * <p>Legacy semantics carried over (pinned 3703e403): every non-front side accepts
 * EU packets through {@code doInject} — reception is zero while no chargeable
 * battery exists ({@code mReceivablePower <= 0}), clamped by the buffer ceiling
 * {@code mInput * 320 * invsize()}, shrunk toward the per-tick receivable budget
 * {@code mChargeableCount * mInput * 2}, and an over-voltage packet
 * ({@code size > mInput * 2}) destroys the machine. The per-second battery scan
 * (bands via {@link BatteryBoxEnergyLogic}) drains batteries into the buffer at
 * bands 0-1 (40x / 20x output packets) and recharges them at bands 6-7 (20x / 40x
 * input packets). Every tick an active box ({@code mEnergy >= mOutput}) pushes
 * {@code mode == 0 ? batteryCount : min(mode, batteryCount)} whole output packets
 * to the front neighbour; battery and chargeable counts are re-derived each tick.
 * The catalog carries {@code input = output = V[tier]} from the legacy voltage
 * table and {@code invsize} 4 (small) / 16 (large); the buffer has no additional
 * capacity beyond the legacy ceiling above.</p>
 *
 * <p>P12-E06 S6: the crystal chargers ({@code MultiTileEntityCrystalCharger[Large]},
 * legacy 10130-10149) are pure texture subclasses of the same
 * {@code TileEntityBase10EnergyBatBox} (Loader L969-972, {@code NBT_INPUT = NBT_OUTPUT = V[i]},
 * {@code NBT_ENERGY_EMITTED = LU}, {@code NBT_INV_SIZE} 4/16), so they share this block
 * entity. Because the legacy base falls back {@code mEnergyType} to the emitted type when
 * no {@code NBT_ENERGY_ACCEPTED} is given (TileEntityBase10EnergyBatBox L67-68), the
 * chargers exchange light packets on every side while the battery boxes exchange
 * electricity; the packet family is derived from the legacy id range.</p>
 */
public final class BatteryBoxBlockEntity extends CoveredEnergyBlockEntity {
    private static final String DATA = "gt6modern_battery_box";
    private static final int SCHEMA_VERSION = 1;
    private static final Logger LOGGER = LoggerFactory.getLogger("gt6modern.battery_box");

    private final MachineCatalogEntry entry;
    private final long input;
    private final long output;
    private final EnergyTypeId packetType;
    private final EnergyTypeId emittedType;
    private final boolean zpmDecharger;
    private final int inventorySize;
    private final long bufferMax;
    private final ItemStack[] slots;
    private long energy;
    private int mode;
    private boolean stopped;
    /** Legacy mReceivablePower: per-tick reception budget, re-derived at each tick end. */
    private long receivableBudget;
    private long totalEmittedUnits;

    @Override
    public void setMachineOn(boolean on) {
        if (stopped != !on) {
            stopped = !on;
            setChanged();
        }
    }

    public BatteryBoxBlockEntity(BlockPos pos, BlockState blockState) {
        super(Gt6BlockEntities.BATTERY_BOX.get(), pos, blockState);
        entry = ((BatteryBoxBlock) blockState.getBlock()).entry();
        zpmDecharger = isZpmDecharger(entry);
        int tier = voltageTier(entry.legacyId());
        if (tier < 0) {
            throw new IllegalArgumentException("not a legacy battery box id: " + entry.legacyId());
        }
        input = LegacyVoltages.V[tier];
        output = LegacyVoltages.V[tier];
        // Legacy NBT_ENERGY_ACCEPTED falls back to the NBT_ENERGY_EMITTED value when
        // absent (TileEntityBase10EnergyBatBox L67-68): the crystal chargers register
        // only NBT_ENERGY_EMITTED = LU, so they exchange light packets end to end.
        packetType = zpmDecharger ? StarterEnergyTypes.QUANTUM
            : entry.legacyId() >= 10130 && entry.legacyId() < 10150
                ? StarterEnergyTypes.LIGHT : StarterEnergyTypes.ELECTRICITY;
        emittedType = zpmDecharger && entry.legacyId() == 11171 ? StarterEnergyTypes.ELECTRICITY : packetType;
        // Legacy NBT_INV_SIZE: 10090-10099 and 10140-10149 are the 16-slot large variants.
        inventorySize = zpmDecharger ? 1 : (entry.legacyId() >= 10090 && entry.legacyId() < 10100)
            || (entry.legacyId() >= 10140 && entry.legacyId() < 10150) ? 16 : 4;
        bufferMax = input * 320 * inventorySize;
        slots = new ItemStack[inventorySize];
        Arrays.fill(slots, ItemStack.EMPTY);
    }

    /**
     * Legacy Loader_MultiTileEntities L894: battery tiers 0-9 from 10080 (small) and
     * 10090 (large); L969-972: crystal charger tiers 0-9 from 10130 (small) and 10140
     * (large), same V[i] table.
     */
    public static boolean isZpmDecharger(MachineCatalogEntry entry) {
        return (entry.legacyId() == 11170 && entry.legacyClass().equals("MultiTileEntityZPMDechargerQU"))
            || (entry.legacyId() == 11171 && entry.legacyClass().equals("MultiTileEntityZPMDechargerEU"));
    }

    static int voltageTier(int legacyId) {
        if (legacyId == 11170 || legacyId == 11171) return 7;
        if (legacyId >= 10080 && legacyId < 10090) return legacyId - 10080;
        if (legacyId >= 10090 && legacyId < 10100) return legacyId - 10090;
        if (legacyId >= 10130 && legacyId < 10140) return legacyId - 10130;
        if (legacyId >= 10140 && legacyId < 10150) return legacyId - 10140;
        return -1;
    }

    public long energyStored() {
        return energy;
    }

    public long totalEmittedUnits() {
        return totalEmittedUnits;
    }

    public long inputPerPacket() {
        return input;
    }

    public long outputPerPacket() {
        return output;
    }

    public long bufferMax() {
        return bufferMax;
    }

    /**
     * Native GT packet receiver boundary. The front side emits only (legacy
     * {@code isInput: aSide != mFacing}), so it exposes no reception; null-side
     * probes likewise carry no receiving face.
     */
    public Gt6EnergyHandler nativeEnergyHandler(Direction side) {
        if (side != null && !connectionAllowed(side)) return null;
        return new Gt6EnergyHandler() {
            @Override
            public EnergyTypeId energyType() {
                return packetType;
            }

            @Override
            public EnergyReception receive(EnergyPacket packet, boolean simulate) {
                Direction facing = getBlockState().getValue(BlockStateProperties.FACING);
                if (level == null || level.isClientSide || side == null || side == facing
                    || !connectionAllowed(side)
                    || !packet.energyType().equals(packetType)) {
                    return new EnergyReception(0, energy, false);
                }
                return receiveFromNeighbour(packet, simulate);
            }
        };
    }

    /** Legacy {@code doInject}: the complete reception gate, budget shrink and overcharge. */
    private EnergyReception receiveFromNeighbour(EnergyPacket packet, boolean simulate) {
        if (receivableBudget <= 0) return new EnergyReception(0, energy, false);
        long size = packet.absoluteSize();
        long amount = packet.packetCount();
        if (size > input * 2) {
            // TileEntityBase01Root.overcharge always breaks the source machine when its
            // destructive world effect is enabled; the probe reports the offer consumed.
            if (!simulate) {
                level.destroyBlock(worldPosition, false);
                level.playSound(null, worldPosition, SoundEvents.GENERIC_EXPLODE.value(),
                    SoundSource.BLOCKS, 1, 1);
            }
            return new EnergyReception(amount, energy, true);
        }
        if (energy >= bufferMax) return new EnergyReception(0, energy, false);
        long tInput = Math.min(bufferMax - energy, Math.multiplyExact(size, amount));
        long consumed = Math.min(amount, tInput / size + (tInput % size != 0 ? 1 : 0));
        while (consumed > 1 && (consumed - 1) * size > receivableBudget) consumed--;
        if (!simulate && consumed > 0) {
            energy += consumed * size;
            receivableBudget -= consumed * size;
            setChanged();
        }
        return new EnergyReception(consumed, energy, false);
    }

    /**
     * Legacy onTick2 server section: per-second battery scan, per-tick battery
     * counting and active front emission, per-tick receivable budget reset.
     */
    public static void serverTick(Level level, BlockPos pos, BlockState blockState, BatteryBoxBlockEntity box) {
        if (level.isClientSide) return;
        box.refreshAttachmentHostState(level, pos);
        box.refreshMachineControl();
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            org.gt6modern.neoforge.attachment.ConveyorCoverRuntime.tick(server, box);
            org.gt6modern.neoforge.attachment.RobotArmCoverRuntime.tick(server, box);
        }
        // Do only once per second because the Item Callback can be slightly laggy (legacy comment).
        if (level.getGameTime() % 20 == 1) {
            scanBatteries(box);
        }
        long batteryCount = countBatteries(box, false);
        long chargeableCount = countBatteries(box, true);
        if (box.energy >= box.output && !box.stopped) {
            long packets = box.mode == 0 ? batteryCount : Math.min(box.mode, batteryCount);
            packets = Math.min(packets, box.energy / box.output);
            if (packets > 0) {
                Direction facing = blockState.getValue(BlockStateProperties.FACING);
                Gt6EnergyHandler receiver = box.connectionAllowed(facing) ? level.getCapability(
                    Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos.relative(facing), facing.getOpposite()
                ) : null;
                if (receiver != null && receiver.acceptsEnergyType(box.emittedType)) {
                    EnergyPacket offer = emittedPacket(box.emittedType, box.output, packets);
                    long accepted = receiver.receive(offer, false).acceptedPackets();
                    long emitted = accepted * offer.absoluteSize();
                    if (emitted > 0) {
                        box.energy -= emitted;
                        box.totalEmittedUnits += emitted;
                        box.setChanged();
                    }
                }
            }
        }
        box.receivableBudget = chargeableCount * box.input * 2;
    }

    /** QU is size-irrelevant: the receiver credits accepted unit packets, not the rated packet size. */
    static EnergyPacket emittedPacket(EnergyTypeId type, long ratedSize, long packets) {
        return type.equals(StarterEnergyTypes.QUANTUM)
            ? new EnergyPacket(type, 1, Math.multiplyExact(ratedSize, packets))
            : new EnergyPacket(type, ratedSize, packets);
    }

    /** Legacy per-second scan: band-selected battery drain/recharge through the S1 core. */
    private static void scanBatteries(BatteryBoxBlockEntity box) {
        int band = BatteryBoxEnergyLogic.energyBand(box.energy, box.input, box.inventorySize);
        BatteryBoxEnergyLogic.BatteryAction action = BatteryBoxEnergyLogic.batteryAction(band);
        if (action == BatteryBoxEnergyLogic.BatteryAction.NONE) return;
        long multiplier = switch (band) {
            case 0, 7 -> 40;
            case 1, 6 -> 20;
            default -> 0;
        };
        long delta = BatteryBoxEnergyLogic.scanBatteries(
            batteryCells(box), action, box.input, box.output, multiplier, box.energy
        );
        if (delta != 0) {
            box.energy = Math.max(0, box.energy + delta);
            box.setChanged();
        }
    }

    /**
     * Legacy mBatteryCount/mChargeableCount, re-derived each tick. This is a
     * compatibility-only count (legacy {@code canEnergyInjection}/
     * {@code canEnergyExtraction}): energy family, single stack and packet window.
     * Stored charge and headroom do NOT gate the count, so a full rechargeable
     * cell still grants receiving budget and an empty dischargeable cell still
     * permits emitting the box's existing buffer.
     */
    private static long countBatteries(BatteryBoxBlockEntity box, boolean chargeable) {
        long count = 0;
        for (ItemStack slot : box.slots) {
            if (slot.isEmpty() || (box.zpmDecharger && !box.isBatteryItem(slot))) continue;
            PortableBatteryItem cell = PortableBatteryItem.of(slot);
            if (cell == null) continue;
            boolean capable = chargeable
                ? cell.canInject(slot, box.packetType, box.input)
                : cell.canExtract(slot, box.packetType, box.output);
            if (capable) count++;
        }
        return count;
    }

    private static List<BatteryBoxEnergyLogic.BatteryCell> batteryCells(BatteryBoxBlockEntity box) {
        List<BatteryBoxEnergyLogic.BatteryCell> cells = new ArrayList<>(box.inventorySize);
        for (int i = 0; i < box.slots.length; i++) {
            ItemStack slot = box.slots[i];
            if (!slot.isEmpty() && PortableBatteryItem.of(slot) != null
                && (!box.zpmDecharger || box.isBatteryItem(slot))) {
                cells.add(new ItemBatteryCell(box, i));
            }
        }
        return cells;
    }

    /**
     * Whole-packet battery cell over the actual box slot. Reads the live slot each
     * time so an in-cell collapse can replace the stored stack. Every callback
     * re-enforces the family contract (energy family, single stack, packet window)
     * before consulting charge/headroom, so a persisted incompatible slot can
     * never act even if the count paths raced.
     *
     * <p>Legacy {@code IItemEnergy} exchanges are packet-granular at the box's own
     * packet size, so partial remainders never move.</p>
     */
    private static final class ItemBatteryCell implements BatteryBoxEnergyLogic.BatteryCell {
        private final BatteryBoxBlockEntity box;
        private final int index;

        ItemBatteryCell(BatteryBoxBlockEntity box, int index) {
            this.box = box;
            this.index = index;
        }

        private ItemStack stack() {
            return box.slots[index];
        }

        private PortableBatteryItem cell() {
            return PortableBatteryItem.of(stack());
        }

        @Override
        public boolean canInject() {
            ItemStack stack = stack();
            PortableBatteryItem cell = cell();
            if (cell == null) return false;
            if (!cell.canInject(stack, box.packetType, box.input)) return false;
            return cell.capacity() - cell.storedFor(stack) >= box.input;
        }

        @Override
        public boolean canExtract() {
            ItemStack stack = stack();
            PortableBatteryItem cell = cell();
            if (cell == null) return false;
            if (!cell.canExtract(stack, box.packetType, box.output)) return false;
            return cell.storedFor(stack) >= box.output;
        }

        @Override
        public long inject(long units) {
            ItemStack stack = stack();
            PortableBatteryItem cell = cell();
            if (cell == null || units < box.input) return 0;
            long filled = cell.inject(stack, box.packetType, box.input, units);
            if (filled > 0) box.setChanged();
            return filled;
        }

        @Override
        public long extract(long units) {
            ItemStack stack = stack();
            PortableBatteryItem cell = cell();
            if (cell == null || units < box.output) return 0;
            PortableBatteryItem.Transfer transfer = cell.extract(stack, box.packetType, box.output, units);
            if (transfer.units() > 0) {
                box.slots[index] = transfer.stack();
                box.setChanged();
            }
            return transfer.units();
        }
    }

    /**
     * Battery inventory: every side reaches all slots (legacy
     * {@code getAccessibleSlotsFromSide2}), one stack per slot, energy-family
     * battery items only (legacy {@code canInsertItem2} checks family only, with
     * no voltage or count gate at admission; the slot holds one item at a time).
     */
    public IItemHandler itemHandler(Direction side) {
        return gatedItemHandler(side, rawItemHandler());
    }

    public IItemHandler conveyorSource(Direction side) {
        if (side == null) return null;
        IItemHandler raw = rawItemHandler();
        return org.gt6modern.neoforge.attachment.ConveyorCoverHosts.ownedSource(
            itemHandler(side), (slot, stack) -> raw.insertItem(slot, stack, false));
    }

    private IItemHandler rawItemHandler() {
        return new IItemHandler() {
            @Override
            public int getSlots() {
                return inventorySize;
            }

            @Override
            public ItemStack getStackInSlot(int slot) {
                return slot >= 0 && slot < inventorySize ? slots[slot] : ItemStack.EMPTY;
            }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (slot < 0 || slot >= inventorySize || stack.isEmpty()
                    || !slots[slot].isEmpty() || !isBatteryItem(stack)) {
                    return stack;
                }
                // Family-only admission (legacy canInsertItem2): accept a stacked input
                // one item at a time; a stacked incoming stack keeps the rest as remainder.
                // No voltage gate here; the size window applies only to energy transfer.
                ItemStack remainder = stack.copy();
                remainder.shrink(1);
                if (!simulate) {
                    // Components preserved exactly; helper default semantics handle a
                    // missing component during scans, canonical capacity written only
                    // on actual transfer.
                    slots[slot] = stack.copyWithCount(1);
                    setChanged();
                }
                return remainder;
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (slot < 0 || slot >= inventorySize || amount <= 0 || slots[slot].isEmpty()) {
                    return ItemStack.EMPTY;
                }
                ItemStack extracted = slots[slot].copyWithCount(1);
                if (!simulate) {
                    slots[slot] = ItemStack.EMPTY;
                    setChanged();
                }
                return extracted;
            }

            @Override
            public int getSlotLimit(int slot) {
                return 1;
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return isBatteryItem(stack);
            }
        };
    }

    /**
     * Legacy {@code canInsertItem2}: the item must be a portable battery family
     * member in this box's energy family. Voltage/size is enforced at transfer
     * time, never at admission.
     */
    private boolean isBatteryItem(ItemStack stack) {
        PortableBatteryItem cell = PortableBatteryItem.of(stack);
        if (cell == null || !cell.acceptsFamily(packetType)) return false;
        if (!zpmDecharger) return true;
        return stack.getItem() instanceof net.minecraft.world.item.BlockItem blockItem
            && blockItem.getBlock() instanceof PassiveBatteryBlock battery && battery.entry().legacyId() == 14999;
    }

    @Override
    protected boolean supportsItemAttachment() {
        return true;
    }

    /** Stable namespaced machine identity for the versioned payload. */
    private String machineId() {
        return entry.id().toString();
    }

    /**
     * Removal snapshot for {@code onRemove}: copies each occupied slot exactly
     * once and then clears it, so a removal ejects the whole 4/16 inventory
     * including components and cannot double-drop.
     */
    public List<ItemStack> contentsForRemoval() {
        List<ItemStack> ejected = new ArrayList<>(inventorySize);
        for (int i = 0; i < inventorySize; i++) {
            if (!slots[i].isEmpty()) {
                ejected.add(slots[i].copy());
                slots[i] = ItemStack.EMPTY;
            }
        }
        if (!ejected.isEmpty()) {
            setChanged();
        }
        return ejected;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag data = new CompoundTag();
        data.putInt("schema_version", SCHEMA_VERSION);
        data.putString("machine_id", machineId());
        data.putLong("energy", energy);
        data.putInt("mode", mode);
        data.putBoolean("stopped", stopped);
        data.putLong("total_emitted", totalEmittedUnits);
        ListTag slotList = new ListTag();
        for (ItemStack slot : slots) {
            // ItemStack.save throws on empty stacks; empty slots round-trip as empty tags.
            slotList.add(slot.isEmpty() ? new CompoundTag() : slot.save(registries));
        }
        data.put("slots", slotList);
        tag.put(DATA, data);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        // Machine control must not fire while the payload is still unvalidated. The own
        // current payload is parsed and validated BEFORE super's cover deserialization
        // runs, so an invalid own payload can never let a foreign/missing control payload
        // commit covers or install a switch: only a successful own parse (or a valid
        // legacy migration) permits the cover load to commit, still under the existing
        // suppression guard, alongside the existing valid field commits.
        boolean committed = false;
        suppressMachineControlLoad = true;
        try {
            if (tag.contains(DATA)) {
                if (!tag.contains(DATA, Tag.TAG_COMPOUND)) {
                    // Wrongtype at the persisted load boundary: keep current state, warn.
                    LOGGER.warn("Discarding incorrectly typed battery box payload at {} for {}", worldPosition, machineId());
                    return;
                }
                CompoundTag raw = tag.getCompound(DATA);
                Parsed parsed = parse(raw, registries);
                if (parsed == null) {
                    // Corrupt/unknown payload: fail closed, keep current state.
                    LOGGER.warn("Discarding unrecognised battery box payload at {} for {}", worldPosition, machineId());
                    return;
                }
                // Validated own payload: only now may super's cover load commit.
                super.loadAdditional(tag, registries);
                // Stage validated locals, then commit atomically (no partial mutation).
                energy = parsed.energy;
                mode = parsed.mode;
                stopped = parsed.stopped;
                totalEmittedUnits = parsed.totalEmitted;
                Arrays.fill(slots, ItemStack.EMPTY);
                for (int i = 0; i < parsed.slots.length; i++) {
                    slots[i] = parsed.slots[i];
                }
                committed = true;
                return;
            }
            if (tag.contains(LegacyMachineEnergyData.ROOT)) {
                LegacyMachineEnergyData legacy = LegacyMachineEnergyData.parse(
                    tag, machineId(), packetType, bufferMax);
                if (legacy.valid()) {
                    // Legacy carry has no inventory (generic shell had none); the
                    // dedicated box's own payload is authoritative when present.
                    super.loadAdditional(tag, registries);
                    if (legacy.machine() != null) {
                        loadLegacyCovers(legacy.machine());
                    }
                    energy = legacy.energy();
                    mode = 0;
                    stopped = false;
                    totalEmittedUnits = 0;
                    Arrays.fill(slots, ItemStack.EMPTY);
                    setChanged();
                    committed = true;
                } else if (legacy.present()) {
                    LOGGER.warn("Discarding unrecognised legacy battery box payload at {} for {}",
                        worldPosition, machineId());
                }
            }
            return;
        } finally {
            suppressMachineControlLoad = false;
            // Only after a complete, validated commit: reapply an installed switch. A load
            // with no controller or an invalid payload leaves the stopped value untouched.
            if (committed) refreshMachineControl();
        }
    }
    private record Parsed(long energy, int mode, boolean stopped, long totalEmitted, ItemStack[] slots) {
    }

    /**
     * Version-aware, type-strict payload reader. Current payloads carry
     * schema_version=1 with string machine_id; only a genuinely absent version
     * marker is treated as v0 (pre-versioning layout, all fields present). A
     * wrongly typed or unknown version marker, wrong machine_id, malformed
     * field types, or a slot list whose size/content cannot be validated fails
     * closed (null). No state is mutated here.
     *
     * <p>Slot admission at the persistence boundary rejects only items that are
     * neither a recognised portable battery nor carry a battery component: such
     * an entry cannot be recovered, so the whole payload fails closed. Recognised
     * wrong-family cells, fresh cells without a component, and legacy
     * component-only carriers survive the reload and stay inert behind the
     * transfer guards, without widening the transfer-time family gate.</p>
     */
    private Parsed parse(CompoundTag raw, HolderLookup.Provider registries) {
        int version;
        if (raw.contains("schema_version")) {
            // Marker present must be exactly TAG_INT and the supported version.
            if (!raw.contains("schema_version", Tag.TAG_INT)
                || raw.getInt("schema_version") != SCHEMA_VERSION) {
                return null;
            }
            version = SCHEMA_VERSION;
        } else {
            version = 0;
        }
        if (version == SCHEMA_VERSION) {
            if (!raw.contains("machine_id", Tag.TAG_STRING) || !machineId().equals(raw.getString("machine_id"))) {
                return null;
            }
        }
        // Every owned field must have its exact type (v0 and v1 share the field set).
        if (!raw.contains("energy", Tag.TAG_LONG)
            || !raw.contains("mode", Tag.TAG_INT)
            || !raw.contains("stopped", Tag.TAG_BYTE)
            || !raw.contains("total_emitted", Tag.TAG_LONG)
            || !raw.contains("slots", Tag.TAG_LIST)) {
            return null;
        }
        long storedEnergy = raw.getLong("energy");
        if (storedEnergy < 0) return null;
        int mode = raw.getInt("mode");
        if (mode < 0 || mode > 15) return null;
        long totalEmitted = raw.getLong("total_emitted");
        if (totalEmitted < 0) return null;
        ListTag slotList = raw.getList("slots", Tag.TAG_COMPOUND);
        if (slotList.size() != inventorySize) return null;
        ItemStack[] parsedSlots = new ItemStack[inventorySize];
        for (int i = 0; i < inventorySize; i++) {
            CompoundTag slotTag = slotList.getCompound(i);
            if (slotTag.isEmpty()) {
                parsedSlots[i] = ItemStack.EMPTY;
                continue;
            }
            ItemStack stack = ItemStack.parse(registries, slotTag).orElse(null);
            if (stack == null || stack.isEmpty()) return null;
            // Inventory slot limit is 1; a persisted non-empty slot must obey it.
            if (stack.getCount() != 1 || (zpmDecharger && !isBatteryItem(stack))) return null;
            if (PortableBatteryItem.of(stack) == null
                && !stack.has(Gt6DataComponents.BATTERY_ENERGY.get())) {
                return null;
            }
            parsedSlots[i] = stack;
        }
        return new Parsed(Math.min(storedEnergy, bufferMax), mode,
            raw.getBoolean("stopped"), totalEmitted, parsedSlots);
    }
}
