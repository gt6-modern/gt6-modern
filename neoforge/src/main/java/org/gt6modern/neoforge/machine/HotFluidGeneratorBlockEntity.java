// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.attachment.*;
import org.gt6modern.core.energy.*;
import org.gt6modern.core.fluid.*;
import org.gt6modern.core.machine.*;
import org.gt6modern.neoforge.attachment.*;
import org.gt6modern.neoforge.energy.*;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** HOT world adapter. The core generator is the only owner of fuel, byproduct and paid heat. */
public final class HotFluidGeneratorBlockEntity extends CoveredEnergyBlockEntity implements FluidFunnelHost, FluidTapHost {
    private static final String DATA = "gt6modern_hot_fluid_generator", COVERS = "gt6modern_energy_covers";
    final HotFluidGeneratorState generator;
    HotFluidGeneratorFluidAccess session;
    private CompoundTag unreadable, legacyShell;
    public HotFluidGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(Gt6BlockEntities.HOT_FLUID_GENERATOR.get(), pos, state);
        generator = new HotFluidGeneratorState(HotFluidGeneratorDefinition.forEntry(((HotFluidGeneratorBlock)state.getBlock()).entry()).orElseThrow());
    }
    public HotFluidGeneratorState.Snapshot state() { return generator.snapshot(); }
    public boolean hasUnreadableState() { return unreadable != null; }
    Direction facing() { return getBlockState().getValue(BlockStateProperties.FACING); }
    private boolean loaded(BlockPos pos) {
        return level instanceof ServerLevel server && server.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null;
    }
    boolean live() {
        return level instanceof ServerLevel server && !isRemoved() && !hasUnreadableState() && facing() != Direction.UP
            && loaded(worldPosition) && server.getChunkSource().getChunkNow(worldPosition.getX() >> 4, worldPosition.getZ() >> 4)
                .getBlockEntities().get(worldPosition) == this;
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
    @Override public boolean supportsMachineControl() { return false; }
    @Override public void setMachineOn(boolean on) { /* Source HOT has no switchable machine interface. */ }
    public boolean emitsEnergyTo(EnergyTypeId type, Direction side) {
        return live() && side == Direction.UP && StarterEnergyTypes.HEAT.equals(type) && portAllowed(side);
    }
    public Gt6EnergyHandler nativeEnergyHandler(Direction side) {
        if (!emitsEnergyTo(StarterEnergyTypes.HEAT, side)) return null;
        return new Gt6EnergyHandler() {
            @Override public EnergyTypeId energyType() { return StarterEnergyTypes.HEAT; }
            @Override public EnergyReception receive(EnergyPacket packet, boolean simulate) { return new EnergyReception(0, 0, false); }
        };
    }
    public IFluidHandler fluidHandler(Direction side) {
        return live() && portAllowed(side) ? new HotFluidGeneratorFluidAccess(this, side, false, false) : null;
    }
    private HotFluidGeneratorFluidAccess transaction(Direction side, boolean tap) {
        if (!live() || !portAllowed(side) || session != null) return null;
        return session = new HotFluidGeneratorFluidAccess(this, side, true, tap);
    }
    @Override public FluidFunnelTransactionalTarget openFluidFunnelTarget(Direction side) { return transaction(side, false); }
    @Override public FluidTapTransactionalSource openFluidTapSource(Direction side) { return transaction(side, true); }

    public static void serverTick(Level level, BlockPos pos, BlockState state, HotFluidGeneratorBlockEntity host) {
        if (!host.live() || host.session != null) return;
        host.refreshAttachmentHostState(level, pos);
        var before = host.state(); var tick = host.generator.tick();
        if (tick.offeredHeat() > 0) {
            if (host.emitsEnergyTo(StarterEnergyTypes.HEAT, Direction.UP) && host.loaded(pos.above())) {
                var consumer = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos.above(), Direction.DOWN);
                if (consumer != null && consumer.acceptsEnergyType(StarterEnergyTypes.HEAT))
                    consumer.receive(new EnergyPacket(StarterEnergyTypes.HEAT, 1, tick.offeredHeat()), false);
            }
            int efficiency = host.generator.definition().efficiency();
            if (efficiency < 1 || level.random.nextInt(efficiency) == 0)
                host.ignite(pos.offset(level.random.nextInt(5) - 2, level.random.nextInt(4) - 1, level.random.nextInt(5) - 2));
        }
        var output = HotFluidGeneratorFluidAccess.stack(host.state().output());
        BlockPos targetPos = pos.relative(host.facing());
        if (!output.isEmpty() && host.loaded(targetPos) && host.allowsFluid(host.facing(), output, false)) {
            var target = level.getCapability(Capabilities.FluidHandler.BLOCK, targetPos, host.facing().getOpposite());
            if (target != null) {
                int moved = target.fill(output.copy(), IFluidHandler.FluidAction.EXECUTE);
                if (moved < 0 || moved > output.getAmount()) throw new IllegalStateException("Invalid HOT byproduct transfer");
                host.generator.drain(1, moved, false);
            }
        }
        var visual = host.generator.activity() == 0 ? MachineVisualState.IDLE : MachineVisualState.ACTIVE;
        if (host.getBlockState().getValue(MachineBlock.VISUAL_STATE) != visual)
            level.setBlock(pos, host.getBlockState().setValue(MachineBlock.VISUAL_STATE, visual), Block.UPDATE_CLIENTS);
        if (!before.equals(host.state())) host.setChanged();
    }
    private void ignite(BlockPos pos) {
        if (!loaded(pos)) return;
        var state = level.getBlockState(pos);
        if (state.is(Blocks.FIRE) || state.getFluidState().is(net.minecraft.tags.FluidTags.LAVA)
                || !(state.getBlock() instanceof CarpetBlock) && !state.getCollisionShape(level, pos).isEmpty()) return;
        for (Direction side : Direction.values()) {
            BlockPos neighbour = pos.relative(side);
            if (state.isFlammable(level, pos, side) || loaded(neighbour)
                    && (level.getBlockState(neighbour).is(Blocks.CHEST) || level.getBlockState(neighbour).is(Blocks.TRAPPED_CHEST)
                        || level.getBlockState(neighbour).isFlammable(level, neighbour, side.getOpposite()))) {
                level.setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState()); return;
            }
        }
    }
    ItemInteractionResult useTool(ItemStack held, Player player, InteractionHand hand, BlockHitResult hit) {
        String action = java.util.stream.Stream.of("wrench", "plunger", "magnifyingglass")
            .filter(a -> ToolItemStateAdapter.supportsAction(held, a)).findFirst().orElse(null);
        if (action == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level == null) return ItemInteractionResult.FAIL;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (!live() || session != null || player.isSpectator() || !player.mayBuild() || player.level() != level
                || !level.mayInteract(player, worldPosition) || !player.mayUseItemAt(worldPosition, hit.getDirection(), held)) return ItemInteractionResult.FAIL;
        var local = hit.getLocation().subtract(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
        Direction target = SensorPanelInteractions.wrenchTarget(hit.getDirection(), local.x, local.y, local.z);
        if (action.equals("wrench") && target == Direction.UP) return ItemInteractionResult.FAIL;
        int tank = state().output() != null ? 1 : 0;
        var fluid = tank == 1 ? state().output() : state().input();
        long work = action.equals("plunger") ? fluid == null ? 0 : fluid.amountMb() : action.equals("wrench") ? 10000 : 1;
        if (work == 0) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        var original = held.copy(); var before = state();
        var result = ToolItemStateAdapter.prepareUse(held, action, work, level.random);
        if (result.isEmpty() || !before.equals(state()) || player.getItemInHand(hand) != held || !ItemStack.matches(original, held)) return ItemInteractionResult.FAIL;
        switch (action) {
            case "plunger" -> generator.drain(tank, work, false);
            case "wrench" -> {
                level.setBlock(worldPosition, getBlockState().setValue(BlockStateProperties.FACING, target), Block.UPDATE_ALL);
                level.invalidateCapabilities(worldPosition);
            }
            default -> {
                for (int index = 0; index < 2; index++) {
                    var volume = index == 0 ? state().input() : state().output();
                    var stack = HotFluidGeneratorFluidAccess.stack(volume);
                    player.displayClientMessage(net.minecraft.network.chat.Component.translatable(index == 0
                        ? "gui.gt6modern.basic_processing.fluid_inputs" : "gui.gt6modern.basic_processing.fluid_outputs"), false);
                    player.displayClientMessage(stack.isEmpty() ? net.minecraft.network.chat.Component.translatable("message.gt6modern.fluid_container.empty")
                        : net.minecraft.network.chat.Component.translatable("message.gt6modern.fluid_container.contents", stack.getHoverName(),
                            volume.amountMb(), index == 0 ? generator.definition().inputCapacity() : Long.MAX_VALUE), false);
                }
            }
        }
        ToolItemStateAdapter.write(held, result.orElseThrow()); player.getInventory().setChanged(); setChanged();
        return ItemInteractionResult.SUCCESS;
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (unreadable != null) {
            tag.merge(unreadable.copy());
            return;
        }
        var data = new CompoundTag();
        data.putInt("schema", 1);
        data.putString("machine_id", generator.definition().id());
        data.putLong("energy", state().energy());
        data.putBoolean("active", state().active());
        data.putLong("history", state().history());
        for (int index = 0; index < 2; index++) {
            FluidVolume fluid = index == 0 ? state().input() : state().output();
            if (fluid == null) continue;
            var tank = new CompoundTag();
            tank.putString("fluid", fluid.fluidId().toString());
            tank.putLong("amount", fluid.amountMb());
            data.put("tank" + index, tank);
        }
        if (legacyShell != null) data.put("legacy_shell", legacyShell.copy());
        tag.put(DATA, data);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        if (unreadable != null && !tag.contains(DATA)) return;
        suppressMachineControlLoad = true;
        try {
            var staged = new HotFluidGeneratorState(generator.definition());
            CompoundTag oldShell = null;
            if (tag.contains(DATA)) {
                expect(tag, DATA, Tag.TAG_COMPOUND);
                var data = tag.getCompound(DATA);
                expect(data, "schema", Tag.TAG_INT);
                expect(data, "machine_id", Tag.TAG_STRING);
                expect(data, "energy", Tag.TAG_LONG);
                expect(data, "history", Tag.TAG_LONG);
                expect(data, "active", Tag.TAG_BYTE);
                if (!generator.definition().id().equals(data.getString("machine_id"))) throw new IllegalArgumentException("Foreign HOT owner");
                staged.restore(new HotFluidGeneratorState.Snapshot(data.getInt("schema"), generator.definition().legacyId(),
                    readTank(data, 0), readTank(data, 1), data.getLong("energy"), data.getBoolean("active"), data.getLong("history")));
                if (data.contains("legacy_shell")) {
                    expect(data, "legacy_shell", Tag.TAG_COMPOUND);
                    oldShell = data.getCompound("legacy_shell").copy();
                }
                expect(tag, COVERS, Tag.TAG_COMPOUND);
            } else {
                var old = LegacyMachineEnergyData.parse(tag, generator.definition().id(), StarterEnergyTypes.HEAT, 4096);
                if (!old.valid()) throw new IllegalArgumentException("Invalid old HOT shell");
                oldShell = old.machine().copy();
            }
            validateCoverPayloads(tag);
            super.loadAdditional(tag, registries);
            if (tag.contains(LegacyMachineEnergyData.ROOT)) loadLegacyCovers(tag.getCompound(LegacyMachineEnergyData.ROOT));
            generator.restore(staged.snapshot());
            legacyShell = oldShell;
            unreadable = null;
        } catch (RuntimeException failure) {
            unreadable = tag.copy();
            org.slf4j.LoggerFactory.getLogger("gt6modern.hot_fluid_generator")
                .warn("Preserving unreadable HOT state at {}: {}", worldPosition, failure.getMessage());
        } finally {
            suppressMachineControlLoad = false;
        }
    }
    private static FluidVolume readTank(CompoundTag data, int index) {
        String key = "tank" + index;
        if (!data.contains(key)) return null;
        expect(data, key, Tag.TAG_COMPOUND);
        var tank = data.getCompound(key);
        expect(tank, "fluid", Tag.TAG_STRING);
        expect(tank, "amount", Tag.TAG_LONG);
        var volume = new FluidVolume(FluidId.parse(tank.getString("fluid")), tank.getLong("amount"));
        // Validate the platform identity without narrowing the source's long-capacity output.
        // Known fluids that cease to be HOT fuel remain readable and follow core clearing rules.
        new org.gt6modern.neoforge.fluid.FluidStackAdapter().toPlatform(volume.withAmount(1));
        return volume;
    }
    /** Validate before the shared loader, whose diagnostic path intentionally skips malformed covers. */
    private void validateCoverPayloads(CompoundTag tag) {
        CompoundTag current = null;
        if (tag.contains(COVERS)) {
            expect(tag, COVERS, Tag.TAG_COMPOUND);
            var envelope = tag.getCompound(COVERS);
            expect(envelope, "schema_version", Tag.TAG_INT);
            expect(envelope, "machine_id", Tag.TAG_STRING);
            expect(envelope, "covers", Tag.TAG_COMPOUND);
            if (envelope.getInt("schema_version") != 1 || !generator.definition().id().equals(envelope.getString("machine_id")))
                throw new IllegalArgumentException("Invalid HOT cover owner");
            current = validatedCovers(envelope.getCompound("covers"));
        }
        var old = tag.getCompound(LegacyMachineEnergyData.ROOT);
        if (!old.contains("covers")) return;
        CompoundTag converted;
        if (old.contains("covers", Tag.TAG_COMPOUND)) {
            converted = validatedCovers(old.getCompound("covers"));
        } else {
            expect(old, "covers", Tag.TAG_LIST);
            var list = (ListTag) old.get("covers");
            if (!list.isEmpty() && list.getElementType() != Tag.TAG_COMPOUND) throw new IllegalArgumentException("Invalid legacy cover list");
            var component = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
            var seen = java.util.EnumSet.noneOf(AttachmentSide.class);
            for (int index = 0; index < list.size(); index++) {
                var entry = list.getCompound(index);
                expect(entry, "side", Tag.TAG_STRING);
                expect(entry, "id", Tag.TAG_STRING);
                var side = AttachmentSide.parse(entry.getString("side"));
                if (!seen.add(side)) throw new IllegalArgumentException("Duplicate legacy cover");
                component.install(side, Gt6Attachments.REGISTRY.require(AttachmentId.parse(entry.getString("id"))).defaultAttachment());
            }
            converted = component.savePersistent();
        }
        if (current != null && !current.equals(converted)) throw new IllegalArgumentException("Conflicting HOT covers");
    }
    private static CompoundTag validatedCovers(CompoundTag data) {
        expect(data, "sides", Tag.TAG_LIST);
        var sides = (ListTag) data.get("sides");
        if (!sides.isEmpty() && sides.getElementType() != Tag.TAG_COMPOUND) throw new IllegalArgumentException("Invalid cover sides");
        if (data.contains("host_state")) expect(data, "host_state", Tag.TAG_COMPOUND);
        var component = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
        component.loadPersistent(data);
        return component.savePersistent();
    }
    private static void expect(CompoundTag data, String key, int type) {
        if (!data.contains(key, type) || type == Tag.TAG_BYTE && data.getByte(key) != 0 && data.getByte(key) != 1)
            throw new IllegalArgumentException("Invalid HOT field " + key);
    }
}
