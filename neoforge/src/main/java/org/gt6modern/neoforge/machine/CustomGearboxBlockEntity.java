// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.CustomGearboxDefinition;
import org.gt6modern.core.machine.CustomGearboxState;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Server-authoritative custom gear routing; only configuration and jam survive a reload. */
public final class CustomGearboxBlockEntity extends CoveredEnergyBlockEntity {
    static final String DATA = "gt6modern_custom_gearbox";
    private final CustomGearboxDefinition definition;
    private final CustomGearboxState gearbox;
    private CompoundTag unreadable;
    private CompoundTag legacyPacket;
    private int clientConfiguration;
    private int clientRotations;

    public CustomGearboxBlockEntity(BlockPos pos, BlockState state) {
        super(Gt6BlockEntities.CUSTOM_GEARBOX.get(), pos, state);
        definition = CustomGearboxDefinition.forEntry(((CustomGearboxBlock) state.getBlock()).entry()).orElseThrow();
        gearbox = new CustomGearboxState(definition);
    }
    public CustomGearboxDefinition definition() { return definition; }
    CustomGearboxState state() { return gearbox; }
    public int configuration() { return level != null && level.isClientSide ? clientConfiguration : gearbox.configuration(); }
    public int rotationData() { return level != null && level.isClientSide ? clientRotations : gearbox.rotationData(); }
    public boolean hasUnreadableState() { return unreadable != null; }
    private String machineId() { return ((CustomGearboxBlock) getBlockState().getBlock()).entry().id().toString(); }
    boolean live() {
        if (!(level instanceof ServerLevel server) || isRemoved() || unreadable != null) return false;
        var chunk = server.getChunkSource().getChunkNow(worldPosition.getX() >> 4, worldPosition.getZ() >> 4);
        return chunk != null && chunk.getBlockEntities().get(worldPosition) == this;
    }
    @Override public boolean canInstallAttachment(AttachmentSide side) { return unreadable == null; }
    @Override public void setMachineOn(boolean on) {
        if (unreadable == null && gearbox.jammed() == on) { gearbox.setJammed(!on); changedConfiguration(); }
    }
    public SensorReading rotationReading() {
        return unreadable != null ? SensorReading.ZERO : new SensorReading(gearbox.transferredLast(), definition.maximumSpeed() * 16);
    }
    void configure(int configuration) {
        if (unreadable != null) return;
        gearbox.configure(configuration); changedConfiguration();
    }
    void toggleJam() { boolean jam = !gearbox.jammed(); gearbox.configure(configuration()); gearbox.setJammed(jam); changedConfiguration(); }
    // Geometry is computed from the current assembly, not cached: inspection must not reset accepted RU.
    boolean recheckGears() { return gearbox.gearsWork(); }
    private boolean connected(Direction side) {
        if (side == null) return false;
        int axis = gearbox.axleAxis();
        return (gearbox.gearMask() & (1 << side.ordinal())) != 0
            || axis == switch (side.getAxis()) { case X -> 1; case Y -> 2; case Z -> 3; };
    }
    public Gt6EnergyHandler nativeEnergyHandler(Direction side) {
        if (!live() || !connected(side) || !connectionAllowed(side)) return null;
        return new Gt6EnergyHandler() {
            @Override public EnergyTypeId energyType() { return StarterEnergyTypes.KINETIC_ROTATION; }
            @Override public EnergyReception receive(EnergyPacket packet, boolean simulate) {
                if (!live() || !connected(side) || !connectionAllowed(side)
                    || !packet.energyType().equals(energyType())) return new EnergyReception(0, 0, false);
                int config = configuration(), rotations = rotationData();
                var result = gearbox.inject(side.ordinal(), packet.signedSize(), packet.packetCount(), simulate,
                    CustomGearboxBlockEntity.this::emit);
                if (!simulate) {
                    if (result.overspeedBreak() && result.brokenGearCount() > 0) {
                        Block.popResource(level, worldPosition, materialStack("scrap_gt", 9 + level.random.nextInt(27)));
                        if (result.brokenGearCount() > 1)
                            Block.popResource(level, worldPosition, materialStack("gear_gt", result.brokenGearCount() - 1));
                    }
                    if (config != configuration()) changedConfiguration();
                    else if (rotations != rotationData()) syncVisuals();
                    if (result.acceptedPackets() > 0) setChanged();
                }
                return new EnergyReception(result.acceptedPackets(), 0, false);
            }
        };
    }
    private long emit(int ordinal, long speed, long packets) {
        Direction side = Direction.from3DDataValue(ordinal);
        if (!live() || !connectionAllowed(side) || packets <= 0) return 0;
        BlockPos target = worldPosition.relative(side);
        var server = (ServerLevel) level;
        var chunk = server.getChunkSource().getChunkNow(target.getX() >> 4, target.getZ() >> 4);
        if (chunk == null) return 0;
        var receiver = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, target, side.getOpposite());
        if (receiver == null || !receiver.acceptsEnergyType(StarterEnergyTypes.KINETIC_ROTATION)) return 0;
        long used = receiver.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, speed, packets), false).acceptedPackets();
        if (used < 0 || used > packets) throw new IllegalStateException("Invalid gearbox packet acceptance");
        return used;
    }
    public static void serverTick(Level level, BlockPos pos, BlockState state, CustomGearboxBlockEntity host) {
        if (!host.live()) return;
        host.refreshAttachmentHostState(level, pos); host.refreshMachineControl();
        int before = host.rotationData();
        host.gearbox.tick(host::emit);
        if (before != host.rotationData()) host.syncVisuals();
    }
    ItemStack materialStack(String form, int count) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:form_" + form)), count);
        stack.set(Gt6DataComponents.MATERIAL_ID.get(), definition.materialId()); return stack;
    }
    void changedConfiguration() {
        setChanged(); syncVisuals();
        if (level != null && !level.isClientSide) {
            level.invalidateCapabilities(worldPosition);
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        }
    }
    private void syncVisuals() {
        requestModelDataUpdate();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }
    public void writeItem(ItemStack stack) {
        if (unreadable != null) return;
        CompoundTag root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag data = new CompoundTag(); data.putInt("Version", 1); data.putInt("Configuration", configuration());
        root.put("CustomGearbox", data); stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }
    public void readItem(ItemStack stack) {
        CompoundTag root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!root.contains("CustomGearbox")) return;
        if (!root.contains("CustomGearbox", Tag.TAG_COMPOUND)) return;
        CompoundTag data = root.getCompound("CustomGearbox");
        if (data.contains("Version", Tag.TAG_INT) && data.getInt("Version") == 1
            && data.contains("Configuration", Tag.TAG_INT) && data.getInt("Configuration") >= 0 && data.getInt("Configuration") < 256)
            configure(data.getInt("Configuration"));
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putInt("gear_configuration", configuration()); tag.putInt("gear_rotations", rotationData()); return tag;
    }
    @Override public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.handleUpdateTag(tag, registries);
        if (tag.contains("gear_configuration", Tag.TAG_INT) && tag.contains("gear_rotations", Tag.TAG_INT)) {
            int config = tag.getInt("gear_configuration"), rotations = tag.getInt("gear_rotations");
            if (config >= 0 && config < 256 && rotations >= 0 && rotations < 128) {
                clientConfiguration = config; clientRotations = rotations; requestModelDataUpdate();
            }
        }
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        if (unreadable != null) { tag.merge(unreadable.copy()); return; }
        super.saveAdditional(tag, registries);
        CompoundTag data = new CompoundTag(); data.putInt("schema_version", 1); data.putString("machine_id", machineId());
        data.putInt("configuration", configuration()); data.putBoolean("jammed", gearbox.jammed());
        if (legacyPacket != null) data.put("legacy_packet", legacyPacket.copy());
        tag.put(DATA, data);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        if (unreadable != null && !tag.contains(DATA)) return;
        suppressMachineControlLoad = true;
        boolean committed = false;
        try {
            int config = 0; boolean jam = false; CompoundTag retained = null, legacy = null;
            if (tag.contains(DATA)) {
                require(tag, DATA, Tag.TAG_COMPOUND); CompoundTag data = tag.getCompound(DATA);
                require(data, "schema_version", Tag.TAG_INT); require(data, "machine_id", Tag.TAG_STRING);
                require(data, "configuration", Tag.TAG_INT); require(data, "jammed", Tag.TAG_BYTE);
                if (data.getInt("schema_version") != 1 || !machineId().equals(data.getString("machine_id"))
                    || data.getInt("configuration") < 0 || data.getInt("configuration") > 255
                    || data.getByte("jammed") < 0 || data.getByte("jammed") > 1) throw new IllegalArgumentException("Gearbox identity/schema");
                config = data.getInt("configuration"); jam = data.getBoolean("jammed");
                if (data.contains("legacy_packet")) { require(data, "legacy_packet", Tag.TAG_COMPOUND); retained = data.getCompound("legacy_packet").copy(); }
                validateCovers(tag, true);
            } else {
                // These old catalog shells had empty accepted/emitted IDs: their real fallback buffer is HEAT, not RU.
                var old = LegacyMachineEnergyData.parse(tag, machineId(), StarterEnergyTypes.HEAT, Long.MAX_VALUE);
                if (!old.valid()) throw new IllegalArgumentException("Missing or invalid gearbox owner");
                legacy = old.machine(); retained = legacy.getCompound("energy").copy();
                CompoundTag modern = validateCovers(tag, false);
                if (legacy.contains("covers")) {
                    CompoundTag normalized = validatedLegacyCovers(legacy);
                    if (modern != null && !modern.equals(normalized)) throw new IllegalArgumentException("Conflicting gearbox covers");
                }
            }
            super.loadAdditional(tag, registries);
            if (legacy != null) loadLegacyCovers(legacy);
            gearbox.restore(config, jam); legacyPacket = retained; unreadable = null; committed = true;
        } catch (RuntimeException exception) {
            unreadable = tag.copy();
            org.slf4j.LoggerFactory.getLogger("gt6modern.custom_gearbox").warn("Preserving unreadable gearbox at {}: {}", worldPosition, exception.getMessage());
        } finally {
            suppressMachineControlLoad = false;
            if (committed) refreshMachineControl();
        }
    }
    private CompoundTag validateCovers(CompoundTag tag, boolean required) {
        String key = "gt6modern_energy_covers";
        if (!required && !tag.contains(key)) return null;
        require(tag, key, Tag.TAG_COMPOUND); CompoundTag covers = tag.getCompound(key);
        require(covers, "schema_version", Tag.TAG_INT); require(covers, "machine_id", Tag.TAG_STRING); require(covers, "covers", Tag.TAG_COMPOUND);
        if (covers.getInt("schema_version") != 1 || !machineId().equals(covers.getString("machine_id"))) throw new IllegalArgumentException("Gearbox cover identity/schema");
        return validatedCovers(covers.getCompound("covers"));
    }
    private static CompoundTag validatedCovers(CompoundTag covers) {
        require(covers, "sides", Tag.TAG_LIST);
        ListTag sides = (ListTag) covers.get("sides");
        if (!sides.isEmpty() && sides.getElementType() != Tag.TAG_COMPOUND) throw new IllegalArgumentException("Gearbox cover side type");
        if (covers.contains("host_state")) require(covers, "host_state", Tag.TAG_COMPOUND);
        var staged = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {}); staged.loadPersistent(covers);
        return staged.savePersistent();
    }
    private static CompoundTag validatedLegacyCovers(CompoundTag machine) {
        if (machine.contains("covers", Tag.TAG_COMPOUND)) return validatedCovers(machine.getCompound("covers"));
        require(machine, "covers", Tag.TAG_LIST);
        var sides = (ListTag) machine.get("covers");
        if (!sides.isEmpty() && sides.getElementType() != Tag.TAG_COMPOUND) throw new IllegalArgumentException("Legacy cover side type");
        var staged = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
        var seen = java.util.EnumSet.noneOf(AttachmentSide.class);
        for (int i = 0; i < sides.size(); i++) {
            var side = sides.getCompound(i); require(side, "side", Tag.TAG_STRING); require(side, "id", Tag.TAG_STRING);
            var face = AttachmentSide.parse(side.getString("side"));
            if (!seen.add(face)) throw new IllegalArgumentException("Duplicate legacy cover side");
            staged.install(face, Gt6Attachments.REGISTRY.require(org.gt6modern.core.attachment.AttachmentId.parse(side.getString("id"))).defaultAttachment());
        }
        return staged.savePersistent();
    }
    private static void require(CompoundTag tag, String key, int type) {
        if (!tag.contains(key, type)) throw new IllegalArgumentException("Invalid gearbox field " + key);
    }
}
