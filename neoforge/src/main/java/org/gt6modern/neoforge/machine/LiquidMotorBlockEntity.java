// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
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
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.energy.*;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.machine.LiquidMotorDefinition;
import org.gt6modern.core.machine.LiquidMotorState;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Platform host; fuel, exhaust and stored energy belong exclusively to LiquidMotorState. */
public final class LiquidMotorBlockEntity extends CoveredEnergyBlockEntity implements FluidFunnelHost, FluidTapHost {
    private static final String DATA = "gt6modern_liquid_motor";
    final LiquidMotorState motor;
    LiquidMotorFluidAccess session;
    private CompoundTag unreadable, legacyPacket;

    public LiquidMotorBlockEntity(BlockPos pos, BlockState state) {
        super(Gt6BlockEntities.LIQUID_MOTOR.get(), pos, state);
        motor = new LiquidMotorState(LiquidMotorDefinition.forEntry(((LiquidMotorBlock) state.getBlock()).entry()).orElseThrow());
    }
    public LiquidMotorState.Snapshot state() { return motor.snapshot(); }
    public boolean hasUnreadableState() { return unreadable != null; }
    Direction facing() { return getBlockState().getValue(BlockStateProperties.FACING); }
    boolean live() {
        if (!(level instanceof ServerLevel server) || isRemoved() || hasUnreadableState()) return false;
        var chunk = server.getChunkSource().getChunkNow(worldPosition.getX() >> 4, worldPosition.getZ() >> 4);
        return chunk != null && chunk.getBlockEntities().get(worldPosition) == this;
    }
    boolean portAllowed(Direction side) { return side != null && connectionAllowed(side); }
    boolean allowsFluid(Direction side, FluidStack stack, boolean fill) {
        return portAllowed(side) && (fill ? attachments.allowsFluidFill(attachmentSide(side), stack)
            : attachments.allowsFluidDrain(attachmentSide(side), stack));
    }
    @Override public boolean supportsAttachment(AttachmentHostRequirement requirement) {
        return requirement == AttachmentHostRequirement.FLUID || super.supportsAttachment(requirement);
    }
    @Override public boolean canInstallAttachment(AttachmentSide side) { return !hasUnreadableState(); }
    @Override public void setMachineOn(boolean on) {
        if (!hasUnreadableState() && state().stopped() == on) { motor.setStopped(!on); setChanged(); }
    }
    public boolean emitsEnergyTo(EnergyTypeId type, Direction side) {
        return live() && side == facing() && StarterEnergyTypes.KINETIC_ROTATION.equals(type) && portAllowed(side);
    }
    public Gt6EnergyHandler nativeEnergyHandler(Direction side) {
        if (!emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION, side)) return null;
        return new Gt6EnergyHandler() {
            @Override public EnergyTypeId energyType() { return StarterEnergyTypes.KINETIC_ROTATION; }
            @Override public EnergyReception receive(EnergyPacket packet, boolean simulate) { return new EnergyReception(0, 0, false); }
        };
    }
    public IFluidHandler fluidHandler(Direction side) {
        return live() && portAllowed(side) ? new LiquidMotorFluidAccess(this, side, false, false) : null;
    }
    private LiquidMotorFluidAccess open(Direction side, boolean tap) {
        if (!live() || !portAllowed(side) || session != null) return null;
        return session = new LiquidMotorFluidAccess(this, side, true, tap);
    }
    @Override public FluidFunnelTransactionalTarget openFluidFunnelTarget(Direction side) { return open(side, false); }
    @Override public FluidTapTransactionalSource openFluidTapSource(Direction side) { return open(side, true); }

    public static void serverTick(Level level, BlockPos pos, BlockState state, LiquidMotorBlockEntity host) {
        if (!host.live() || host.session != null) return;
        host.refreshAttachmentHostState(level, pos); host.refreshMachineControl();
        var before = host.state();
        var tick = host.motor.tick();
        Direction front = host.facing();
        if (tick.emission().isPresent() && host.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION, front)
                && host.loaded(pos.relative(front))) {
            var target = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos.relative(front), front.getOpposite());
            if (target != null && target.acceptsEnergyType(StarterEnergyTypes.KINETIC_ROTATION))
                target.receive(tick.emission().orElseThrow(), false);
        }
        host.exhaust();
        var visual = host.motor.activity() == 0 ? MachineVisualState.IDLE : MachineVisualState.ACTIVE;
        if (host.getBlockState().getValue(MachineBlock.VISUAL_STATE) != visual)
            level.setBlock(pos, host.getBlockState().setValue(MachineBlock.VISUAL_STATE, visual), Block.UPDATE_CLIENTS);
        if (!before.equals(host.state())) host.setChanged();
    }
    private boolean loaded(BlockPos pos) {
        return level instanceof ServerLevel server && server.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null;
    }
    private void exhaust() {
        Direction rear = facing().getOpposite(); BlockPos targetPos = worldPosition.relative(rear);
        var fluid = LiquidMotorFluidAccess.stack(state().output());
        if (fluid.isEmpty() || !loaded(targetPos) || !allowsFluid(rear, fluid, false)) return;
        var target = level.getCapability(Capabilities.FluidHandler.BLOCK, targetPos, facing());
        if (target != null) {
            int moved = target.fill(fluid.copy(), IFluidHandler.FluidAction.EXECUTE);
            if (moved < 0 || moved > fluid.getAmount()) throw new IllegalStateException("Invalid motor exhaust acceptance");
            motor.drainOutput(moved, false);
        }
        var remaining = state().output();
        if (remaining != null && org.gt6modern.neoforge.fluid.Gt6Fluids.catalog().get(remaining.fluidId())
                .map(entry -> entry.phase() == org.gt6modern.core.fluid.FluidPhase.GAS).orElse(false)
                && level.getBlockState(targetPos).getCollisionShape(level, targetPos).isEmpty()) motor.ventOutput(true);
    }
    ItemInteractionResult useTool(ItemStack held, Player player, InteractionHand hand, BlockHitResult hit) {
        String action = java.util.stream.Stream.of("wrench", "plunger", "magnifyingglass")
            .filter(value -> ToolItemStateAdapter.supportsAction(held, value)).findFirst().orElse(null);
        if (action == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level == null) return ItemInteractionResult.FAIL;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (!live() || session != null || player.isSpectator() || !player.mayBuild()
                || !level.mayInteract(player, worldPosition) || !player.mayUseItemAt(worldPosition, hit.getDirection(), held))
            return ItemInteractionResult.FAIL;
        long work = action.equals("plunger") ? motor.plunge(true).map(FluidVolume::amountMb).orElse(0L)
            : action.equals("wrench") ? 10000 : 1;
        if (work == 0) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        var before = state(); var original = held.copy();
        var use = ToolItemStateAdapter.prepareUse(held, action, work, level.random);
        if (use.isEmpty() || !live() || !before.equals(state()) || player.getItemInHand(hand) != held
                || !ItemStack.matches(held, original)) return ItemInteractionResult.FAIL;
        if (action.equals("plunger")) motor.plunge(false);
        if (action.equals("wrench")) {
            var local = hit.getLocation().subtract(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
            var face = SensorPanelInteractions.wrenchTarget(hit.getDirection(), local.x, local.y, local.z);
            level.setBlock(worldPosition, getBlockState().setValue(BlockStateProperties.FACING, face), Block.UPDATE_ALL);
            level.invalidateCapabilities(worldPosition);
        }
        if (action.equals("magnifyingglass")) {
            showTank(player, "gui.gt6modern.basic_processing.fluid_inputs", state().input());
            showTank(player, "gui.gt6modern.basic_processing.fluid_outputs", state().output());
        }
        ToolItemStateAdapter.write(held, use.orElseThrow()); player.getInventory().setChanged(); setChanged();
        return ItemInteractionResult.SUCCESS;
    }
    private void showTank(Player player, String label, FluidVolume volume) {
        var stack = LiquidMotorFluidAccess.stack(volume);
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable(label), false);
        player.displayClientMessage(stack.isEmpty() ? net.minecraft.network.chat.Component.translatable("message.gt6modern.fluid_container.empty")
            : net.minecraft.network.chat.Component.translatable("message.gt6modern.fluid_container.contents",
                stack.getHoverName(), stack.getAmount(), motor.definition().tankCapacity()), false);
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (unreadable != null) { tag.merge(unreadable.copy()); return; }
        var data = new CompoundTag(); var s = state();
        data.putInt("schema", 1); data.putString("machine_id", motor.definition().id());
        data.putLong("energy", s.energy()); data.putLong("activity_history", s.activityHistory());
        data.putBoolean("stopped", s.stopped()); data.putBoolean("active", s.active());
        writeFluid(data, "input", s.input()); writeFluid(data, "output", s.output());
        if (legacyPacket != null) data.put("legacy_packet", legacyPacket.copy());
        tag.put(DATA, data);
    }
    private static void writeFluid(CompoundTag data, String key, FluidVolume fluid) {
        if (fluid == null) return;
        var tank = new CompoundTag(); tank.putString("fluid", fluid.fluidId().toString()); tank.putLong("amount", fluid.amountMb()); data.put(key, tank);
    }
    private static FluidVolume readFluid(CompoundTag data, String key) {
        if (!data.contains(key)) return null;
        require(data, key, Tag.TAG_COMPOUND); var tank = data.getCompound(key);
        require(tank, "fluid", Tag.TAG_STRING); require(tank, "amount", Tag.TAG_LONG);
        return new FluidVolume(FluidId.parse(tank.getString("fluid")), tank.getLong("amount"));
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        if (unreadable != null && !tag.contains(DATA)) return;
        suppressMachineControlLoad = true;
        try {
            LiquidMotorState.Snapshot staged; CompoundTag packet = null;
            if (tag.contains(DATA)) {
                require(tag, DATA, Tag.TAG_COMPOUND); var data = tag.getCompound(DATA);
                require(data, "schema", Tag.TAG_INT); require(data, "machine_id", Tag.TAG_STRING);
                require(data, "energy", Tag.TAG_LONG); require(data, "activity_history", Tag.TAG_LONG);
                require(data, "stopped", Tag.TAG_BYTE); require(data, "active", Tag.TAG_BYTE);
                if (!motor.definition().id().equals(data.getString("machine_id"))) throw new IllegalArgumentException("Foreign motor");
                staged = new LiquidMotorState.Snapshot(data.getInt("schema"), motor.definition().legacyId(),
                    readFluid(data, "input"), readFluid(data, "output"), data.getLong("energy"),
                    data.getBoolean("stopped"), data.getBoolean("active"), data.getLong("activity_history"));
                if (data.contains("legacy_packet")) { require(data, "legacy_packet", Tag.TAG_COMPOUND); packet = data.getCompound("legacy_packet").copy(); }
            } else {
                var old = LegacyMachineEnergyData.parse(tag, motor.definition().id(), StarterEnergyTypes.KINETIC_ROTATION, 4096);
                if (!old.valid()) throw new IllegalArgumentException("Missing or invalid old motor owner");
                packet = old.machine().getCompound("energy").copy();
                staged = new LiquidMotorState(motor.definition()).snapshot();
            }
            var check = new LiquidMotorState(motor.definition()); check.restore(staged);
            validateCovers(tag);
            super.loadAdditional(tag, registries);
            if (tag.contains(LegacyMachineEnergyData.ROOT)) loadLegacyCovers(tag.getCompound(LegacyMachineEnergyData.ROOT));
            motor.restore(staged); legacyPacket = packet; unreadable = null;
        } catch (RuntimeException failure) {
            unreadable = tag.copy();
            org.slf4j.LoggerFactory.getLogger("gt6modern.liquid_motor").warn("Preserving unreadable motor at {}: {}", worldPosition, failure.getMessage());
        } finally {
            suppressMachineControlLoad = false;
            if (unreadable == null) refreshMachineControl();
        }
    }
    private void validateCovers(CompoundTag tag) {
        CompoundTag modern = null, old = null;
        if (tag.contains("gt6modern_energy_covers")) {
            require(tag, "gt6modern_energy_covers", Tag.TAG_COMPOUND);
            var envelope = tag.getCompound("gt6modern_energy_covers");
            require(envelope, "schema_version", Tag.TAG_INT); require(envelope, "machine_id", Tag.TAG_STRING);
            require(envelope, "covers", Tag.TAG_COMPOUND);
            if (envelope.getInt("schema_version") != 1 || !motor.definition().id().equals(envelope.getString("machine_id")))
                throw new IllegalArgumentException("Invalid motor cover owner");
            modern = checkedCoverComponent(envelope.getCompound("covers"));
        } else if (tag.contains(DATA)) throw new IllegalArgumentException("Missing motor covers");
        if (tag.contains(LegacyMachineEnergyData.ROOT)) {
            var machine = tag.getCompound(LegacyMachineEnergyData.ROOT);
            if (machine.contains("covers", Tag.TAG_COMPOUND)) old = checkedCoverComponent(machine.getCompound("covers"));
            else if (machine.contains("covers")) {
                require(machine, "covers", Tag.TAG_LIST);
                var list = (net.minecraft.nbt.ListTag) machine.get("covers");
                if (!list.isEmpty() && list.getElementType() != Tag.TAG_COMPOUND) throw new IllegalArgumentException("Invalid old cover list");
                var staged = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(
                    org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, () -> {});
                var seen = java.util.EnumSet.noneOf(AttachmentSide.class);
                for (int i = 0; i < list.size(); i++) {
                    var cover = list.getCompound(i); require(cover, "side", Tag.TAG_STRING); require(cover, "id", Tag.TAG_STRING);
                    var side = AttachmentSide.parse(cover.getString("side"));
                    if (!seen.add(side)) throw new IllegalArgumentException("Duplicate old motor cover");
                    staged.install(side, org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY.require(
                        org.gt6modern.core.attachment.AttachmentId.parse(cover.getString("id"))).defaultAttachment());
                }
                old = staged.savePersistent();
            }
        }
        if (modern != null && old != null && !modern.equals(old)) throw new IllegalArgumentException("Conflicting motor cover envelopes");
    }
    private static CompoundTag checkedCoverComponent(CompoundTag component) {
        require(component, "sides", Tag.TAG_LIST);
        var sides = (net.minecraft.nbt.ListTag) component.get("sides");
        if (!sides.isEmpty() && sides.getElementType() != Tag.TAG_COMPOUND) throw new IllegalArgumentException("Invalid motor cover sides");
        if (component.contains("host_state")) require(component, "host_state", Tag.TAG_COMPOUND);
        var staged = new org.gt6modern.neoforge.attachment.SideAttachmentComponent(
            org.gt6modern.neoforge.attachment.Gt6Attachments.REGISTRY, () -> {});
        staged.loadPersistent(component); return staged.savePersistent();
    }
    private static void require(CompoundTag tag, String key, int type) {
        if (!tag.contains(key, type) || type == Tag.TAG_BYTE && tag.getByte(key) != 0 && tag.getByte(key) != 1)
            throw new IllegalArgumentException("Invalid motor field " + key);
    }
}
