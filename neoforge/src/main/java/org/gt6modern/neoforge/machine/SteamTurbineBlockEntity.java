// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.attachment.AttachmentHostRequirement;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.SteamTurbine;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.slf4j.LoggerFactory;

/** Source-specific fluid turbine. No packet input can create steam or deferred energy. */
public final class SteamTurbineBlockEntity extends CoveredEnergyBlockEntity {
    private static final String DATA = "gt6modern_steam_turbine";
    private final SteamTurbine turbine;
    private CompoundTag unreadable;
    private CompoundTag legacyPacket;
    private long consumedSteam;
    private long emittedUnits;

    public SteamTurbineBlockEntity(BlockPos pos, BlockState state) {
        super(Gt6BlockEntities.STEAM_TURBINE.get(), pos, state);
        var entry = ((SteamTurbineBlock) state.getBlock()).entry();
        turbine = new SteamTurbine(entry.input(), Long.parseLong(entry.output()));
    }
    public SteamTurbine.Snapshot state() { return turbine.snapshot(); }
    public long consumedSteam() { return consumedSteam; }
    public long totalEmittedUnits() { return emittedUnits; }
    public boolean hasUnreadableState() { return unreadable != null; }
    public int tankCapacity() { return turbine.tankCapacity(); }
    private String machineId() { return ((SteamTurbineBlock) getBlockState().getBlock()).entry().id().toString(); }
    private Direction facing() { return getBlockState().getValue(BlockStateProperties.FACING); }

    /** Resolve a loaded, current owner; retained capabilities never load chunks or revive old hosts. */
    private boolean live() {
        if (!(level instanceof ServerLevel server) || isRemoved() || unreadable != null) return false;
        var chunk = server.getChunkSource().getChunkNow(worldPosition.getX() >> 4, worldPosition.getZ() >> 4);
        return chunk != null && chunk.getBlockEntities().get(worldPosition) == this;
    }
    @Override public boolean supportsAttachment(AttachmentHostRequirement requirement) {
        return requirement == AttachmentHostRequirement.FLUID || requirement == AttachmentHostRequirement.SWITCHABLE_MODE
            || super.supportsAttachment(requirement);
    }
    @Override public boolean canInstallAttachment(AttachmentSide side) { return unreadable == null; }
    @Override public void setMachineOn(boolean on) {
        if (unreadable != null) return;
        if (state().stopped() == on) { turbine.setStopped(!on); setChanged(); }
    }
    @Override public int attachmentMode() { return state().mode(); }
    @Override public void setAttachmentMode(int mode) {
        if (unreadable == null && mode != state().mode()) { turbine.setMode(mode); setChanged(); }
    }
    public boolean emitsEnergyTo(EnergyTypeId type, Direction side) {
        return live() && side != null && side == facing() && StarterEnergyTypes.KINETIC_ROTATION.equals(type)
            && connectionAllowed(side);
    }
    /** Emission-only capability advertises RU but never receives synthetic steam or RU packets. */
    public Gt6EnergyHandler nativeEnergyHandler(Direction side) {
        if (!emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION, side)) return null;
        return new Gt6EnergyHandler() {
            @Override public EnergyTypeId energyType() { return StarterEnergyTypes.KINETIC_ROTATION; }
            @Override public EnergyReception receive(EnergyPacket packet, boolean simulate) {
                return new EnergyReception(0, 0, false);
            }
        };
    }
    private boolean fillAllowed(Direction side, FluidStack fluid) {
        return live() && side == facing().getOpposite() && !state().stopped() && connectionAllowed(side)
            && fluid.is(Gt6Fluids.STEAM.get()) && attachments.allowsFluidFill(attachmentSide(side), fluid);
    }
    public IFluidHandler fluidHandler(Direction side) {
        if (side == null || side == facing() || !live() || !connectionAllowed(side)) return null;
        return new IFluidHandler() {
            private void tank(int tank) { if (tank != 0) throw new IllegalArgumentException("tank"); }
            @Override public int getTanks() { return 1; }
            @Override public int getTankCapacity(int tank) { tank(tank); return tankCapacity(); }
            @Override public FluidStack getFluidInTank(int tank) {
                tank(tank);
                return !live() || !connectionAllowed(side) || side == facing() || state().steam() == 0
                    ? FluidStack.EMPTY : new FluidStack(Gt6Fluids.STEAM.get(), state().steam());
            }
            @Override public boolean isFluidValid(int tank, FluidStack fluid) { tank(tank); return fillAllowed(side, fluid); }
            @Override public int fill(FluidStack fluid, FluidAction action) {
                if (!fillAllowed(side, fluid)) return 0;
                int accepted = turbine.fill(fluid.getAmount(), action.simulate());
                if (accepted > 0 && action.execute()) setChanged();
                return accepted;
            }
            @Override public FluidStack drain(int amount, FluidAction action) { return FluidStack.EMPTY; }
            @Override public FluidStack drain(FluidStack fluid, FluidAction action) { return FluidStack.EMPTY; }
        };
    }
    public static void serverTick(Level level, BlockPos pos, BlockState state, SteamTurbineBlockEntity host) {
        if (!host.live()) return;
        host.refreshAttachmentHostState(level, pos);
        host.refreshMachineControl();
        var before = host.state();
        SteamTurbine.Tick result = host.turbine.tick();
        host.consumedSteam += result.consumedSteam();
        host.dischargeWater(result.distilledWater());
        Direction front = host.facing();
        if (result.signedOutput() != 0 && host.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION, front)
                && host.loaded(pos.relative(front))) {
            Gt6EnergyHandler receiver = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                pos.relative(front), front.getOpposite());
            if (receiver != null && receiver.acceptsEnergyType(StarterEnergyTypes.KINETIC_ROTATION)) {
                long accepted = receiver.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,
                    result.signedOutput(), 1), false).acceptedPackets();
                if (accepted < 0 || accepted > 1) throw new IllegalStateException("Invalid turbine packet acceptance");
                host.emittedUnits += accepted * Math.abs(result.signedOutput());
            }
        }
        MachineVisualState visual = result.active() && !host.state().stopped()
            ? MachineVisualState.ACTIVE : MachineVisualState.IDLE;
        BlockState current = host.getBlockState();
        if (current.getValue(MachineBlock.VISUAL_STATE) != visual)
            level.setBlock(pos, current.setValue(MachineBlock.VISUAL_STATE, visual), Block.UPDATE_CLIENTS);
        if (!before.equals(host.state()) || result.signedOutput() != 0) host.setChanged();
    }
    private boolean loaded(BlockPos pos) {
        return level instanceof ServerLevel server && server.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null;
    }
    /** CS.FACING_SIDES order: DOWN, UP, NORTH, SOUTH, WEST, EAST with the axis omitted. */
    static Direction[] waterSides(Direction facing) {
        return switch (facing.getAxis()) {
            case X -> new Direction[]{Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH};
            case Y -> new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
            case Z -> new Direction[]{Direction.DOWN, Direction.UP, Direction.WEST, Direction.EAST};
        };
    }
    private void dischargeWater(int amount) {
        for (Direction side : waterSides(facing())) {
            if (amount <= 0) break;
            FluidStack water = new FluidStack(Gt6Fluids.DISTILLED_WATER.get(), amount);
            if (!connectionAllowed(side) || !attachments.allowsFluidDrain(attachmentSide(side), water)
                    || !loaded(worldPosition.relative(side))) continue;
            IFluidHandler tank = level.getCapability(Capabilities.FluidHandler.BLOCK,
                worldPosition.relative(side), side.getOpposite());
            if (tank != null) amount -= Math.max(0, Math.min(amount, tank.fill(water, IFluidHandler.FluidAction.EXECUTE)));
        }
        // Pinned source deliberately trashes unaccepted condensate; there is no output tank.
    }
    ItemInteractionResult useTool(ItemStack held, Player player, InteractionHand hand, BlockHitResult hit) {
        String action = null;
        for (String candidate : new String[]{"wrench", "monkeywrench", "plunger", "magnifyingglass"})
            if (ToolItemStateAdapter.supportsAction(held, candidate)) { action = candidate; break; }
        if (action == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level == null) return ItemInteractionResult.FAIL;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (!live() || player.isSpectator() || !player.mayBuild() || !level.mayInteract(player, worldPosition)
                || !player.mayUseItemAt(worldPosition, hit.getDirection(), held)) return ItemInteractionResult.FAIL;
        long work = action.equals("plunger") ? state().steam() : action.equals("magnifyingglass") ? 1 : 10000;
        if (work <= 0) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        ItemStack beforeItem = held.copy(); var before = state();
        var prepared = ToolItemStateAdapter.prepareUse(held, action, work, level.random);
        if (prepared.isEmpty() || !live() || player.getItemInHand(hand) != held || held.getCount() != beforeItem.getCount()
                || !ItemStack.isSameItemSameComponents(held, beforeItem) || !before.equals(state())) return ItemInteractionResult.FAIL;
        switch (action) {
            case "wrench" -> {
                var raw = hit.getLocation().subtract(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
                Direction target = SensorPanelInteractions.wrenchTarget(hit.getDirection(), raw.x, raw.y, raw.z);
                level.setBlock(worldPosition, getBlockState().setValue(BlockStateProperties.FACING, target), Block.UPDATE_ALL);
                level.invalidateCapabilities(worldPosition);
            }
            case "monkeywrench" -> turbine.reverse();
            case "plunger" -> turbine.plunge();
            default -> { }
        }
        if (action.equals("monkeywrench") || action.equals("magnifyingglass"))
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                "message.gt6modern.steam_turbine." + (state().reversed() ? "counterclockwise" : "clockwise")), false);
        ToolItemStateAdapter.write(held, prepared.orElseThrow());
        player.getInventory().setChanged(); setChanged();
        return ItemInteractionResult.SUCCESS;
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (unreadable != null) { tag.merge(unreadable.copy()); return; }
        var s = state(); CompoundTag data = new CompoundTag();
        data.putInt("schema_version", 1); data.putString("machine_id", machineId());
        data.putInt("steam", s.steam()); data.putLong("storage", s.storage()); data.putLong("pending", s.pending());
        data.putInt("remainder", s.remainder()); data.putInt("mode", s.mode());
        data.putBoolean("stopped", s.stopped()); data.putBoolean("reversed", s.reversed());
        data.putLong("consumed_steam", consumedSteam); data.putLong("emitted_units", emittedUnits);
        if (legacyPacket != null) data.put("legacy_packet", legacyPacket.copy());
        tag.put(DATA, data);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        if (unreadable != null && !tag.contains(DATA)) return;
        suppressMachineControlLoad = true;
        boolean committed = false;
        try {
            if (tag.contains(DATA)) {
                require(tag, DATA, Tag.TAG_COMPOUND); CompoundTag data = tag.getCompound(DATA);
                require(data, "schema_version", Tag.TAG_INT); require(data, "machine_id", Tag.TAG_STRING);
                if (data.getInt("schema_version") != 1 || !machineId().equals(data.getString("machine_id")))
                    throw new IllegalArgumentException("Unknown turbine schema/identity");
                for (String key : new String[]{"steam", "remainder", "mode"}) require(data, key, Tag.TAG_INT);
                for (String key : new String[]{"storage", "pending", "consumed_steam", "emitted_units"}) require(data, key, Tag.TAG_LONG);
                for (String key : new String[]{"stopped", "reversed"}) require(data, key, Tag.TAG_BYTE);
                if (data.getLong("consumed_steam") < 0 || data.getLong("emitted_units") < 0)
                    throw new IllegalArgumentException("Invalid turbine totals");
                if (data.contains("legacy_packet")) require(data, "legacy_packet", Tag.TAG_COMPOUND);
                var staged = new SteamTurbine(turbine.inputRecommended(), turbine.outputRecommended());
                staged.restore(new SteamTurbine.Snapshot(1, data.getInt("steam"), data.getLong("storage"), data.getLong("pending"),
                    data.getInt("remainder"), data.getInt("mode"), data.getBoolean("stopped"), data.getBoolean("reversed")));
                validateCoverEnvelope(tag, true);
                super.loadAdditional(tag, registries);
                legacyPacket = data.contains("legacy_packet") ? data.getCompound("legacy_packet").copy() : null;
                turbine.restore(staged.snapshot()); consumedSteam = data.getLong("consumed_steam"); emittedUnits = data.getLong("emitted_units");
            } else if (tag.contains(LegacyMachineEnergyData.ROOT)) {
                // Generic shells stored RU, not steam. Validate the old owner and retain paid covers;
                // unbacked shell energy is retained opaquely, never converted into new fuel/storage.
                var legacy = LegacyMachineEnergyData.parse(tag, machineId(), StarterEnergyTypes.KINETIC_ROTATION, 4096);
                if (!legacy.valid()) throw new IllegalArgumentException("Invalid legacy turbine owner");
                CompoundTag envelopeCovers = validateCoverEnvelope(tag, false);
                CompoundTag legacyCovers = validateLegacyCovers(legacy.machine());
                if (envelopeCovers != null && legacyCovers != null && !envelopeCovers.equals(legacyCovers))
                    throw new IllegalArgumentException("Conflicting turbine cover payloads");
                super.loadAdditional(tag, registries); loadLegacyCovers(legacy.machine());
                legacyPacket = legacy.machine().getCompound("energy").copy();
                turbine.restore(new SteamTurbine.Snapshot(1, 0, 0, 0, 0, 0, false, false));
                consumedSteam = 0; emittedUnits = 0;
            } else {
                throw new IllegalArgumentException("Missing turbine owner payload");
            }
            unreadable = null; committed = true;
        } catch (RuntimeException exception) {
            unreadable = tag.copy();
            LoggerFactory.getLogger("gt6modern.steam_turbine").warn("Preserving unreadable turbine data at {}: {}", worldPosition, exception.getMessage());
        } finally {
            suppressMachineControlLoad = false;
            if (committed) refreshMachineControl();
        }
    }
    /** Validate before the shared reader, whose compatibility policy intentionally logs and skips errors. */
    private CompoundTag validateCoverEnvelope(CompoundTag tag, boolean required) {
        String key = "gt6modern_energy_covers";
        if (!required && !tag.contains(key)) return null;
        require(tag, key, Tag.TAG_COMPOUND);
        CompoundTag envelope = tag.getCompound(key);
        require(envelope, "schema_version", Tag.TAG_INT); require(envelope, "machine_id", Tag.TAG_STRING);
        require(envelope, "covers", Tag.TAG_COMPOUND);
        if (envelope.getInt("schema_version") != 1 || !machineId().equals(envelope.getString("machine_id")))
            throw new IllegalArgumentException("Unknown turbine cover schema/identity");
        return validateCoverComponent(envelope.getCompound("covers"));
    }
    private static CompoundTag validateCoverComponent(CompoundTag covers) {
        require(covers, "sides", Tag.TAG_LIST);
        ListTag sides = (ListTag) covers.get("sides");
        // CompoundTag#getList otherwise silently turns a wrong element type into an empty list.
        if (!sides.isEmpty() && sides.getElementType() != Tag.TAG_COMPOUND)
            throw new IllegalArgumentException("Wrong turbine cover side-list type");
        if (covers.contains("host_state")) require(covers, "host_state", Tag.TAG_COMPOUND);
        var staged = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
        staged.loadPersistent(covers);
        return staged.savePersistent();
    }
    private static CompoundTag validateLegacyCovers(CompoundTag machine) {
        if (!machine.contains("covers")) return null;
        if (machine.contains("covers", Tag.TAG_COMPOUND))
            return validateCoverComponent(machine.getCompound("covers"));
        require(machine, "covers", Tag.TAG_LIST);
        ListTag covers = (ListTag) machine.get("covers");
        if (!covers.isEmpty() && covers.getElementType() != Tag.TAG_COMPOUND)
            throw new IllegalArgumentException("Wrong legacy turbine cover list type");
        var staged = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
        var seen = java.util.EnumSet.noneOf(AttachmentSide.class);
        for (int index = 0; index < covers.size(); index++) {
            CompoundTag cover = covers.getCompound(index);
            require(cover, "side", Tag.TAG_STRING); require(cover, "id", Tag.TAG_STRING);
            AttachmentSide side = AttachmentSide.parse(cover.getString("side"));
            if (!seen.add(side)) throw new IllegalArgumentException("Duplicate legacy turbine cover side");
            staged.install(side, Gt6Attachments.REGISTRY.require(AttachmentId.parse(cover.getString("id"))).defaultAttachment());
        }
        return staged.savePersistent();
    }
    private static void require(CompoundTag tag, String key, int type) {
        if (!tag.contains(key, type) || type == Tag.TAG_BYTE && tag.getByte(key) != 0 && tag.getByte(key) != 1)
            throw new IllegalArgumentException("Invalid turbine field " + key);
    }
}
