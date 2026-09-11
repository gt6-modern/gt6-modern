// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.machine.tool.AutoToolState;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

public final class AutoToolBlockEntity extends BlockEntity {
    private static final String DATA = "gt6modern_auto_tool";
    private final AutoToolState state;
    private final boolean hammer;
    private final String machineId;
    public AutoToolBlockEntity(BlockPos pos, BlockState blockState) {
        super(Gt6BlockEntities.AUTO_TOOL.get(), pos, blockState);
        var entry = ((AutoToolBlock) blockState.getBlock()).entry();
        hammer = entry.legacyClass().equals("MultiTileEntityAutoToolHammer");
        machineId = entry.id().toString();
        state = new AutoToolState(hammer, entry.input());
    }

    public Gt6EnergyHandler nativeEnergyHandler(Direction side) {
        return new Gt6EnergyHandler() {
            @Override public EnergyTypeId energyType() { return state.energyType(); }
            @Override public EnergyReception receive(EnergyPacket packet, boolean simulate) {
                Direction facing = getBlockState().getValue(BlockStateProperties.FACING);
                if (level == null || level.isClientSide || side == null
                    || (hammer ? side != facing.getOpposite() : side == facing)) {
                    return new EnergyReception(0, state.energy(), false);
                }
                EnergyReception result = state.receive(packet, simulate);
                if (!simulate && result.overcharged()) {
                    // TileEntityBase01Root.overcharge always breaks the source machine when its
                    // destructive world effect is enabled; the overload sound remains observable.
                    level.destroyBlock(worldPosition, false);
                    level.playSound(null, worldPosition, SoundEvents.GENERIC_EXPLODE.value(),
                        SoundSource.BLOCKS, 1, 1);
                } else if (!simulate && result.acceptedPackets() > 0) {
                    setChanged();
                }
                return result;
            }
        };
    }

    public static void serverTick(Level level, BlockPos pos, BlockState blockState, AutoToolBlockEntity machine) {
        if (level.isClientSide) return;
        if (machine.hammer) {
            machine.tickHammer();
            return;
        }
        var before = machine.state.snapshot();
        long energy = machine.state.tickIgniter(level.getGameTime());
        if (!before.equals(machine.state.snapshot())) machine.setChanged();
        if (energy == 0) return;
        BlockPos target = pos.relative(blockState.getValue(BlockStateProperties.FACING));
        if (!level.hasChunkAt(target) || !level.getWorldBorder().isWithinBounds(target)) return;
        BlockState old = level.getBlockState(target);
        if (old.is(Blocks.FIRE) || old.is(Blocks.SOUL_FIRE) || old.getFluidState().is(FluidTags.LAVA)) return;
        // WD.fire(..., false) replaces carpet and collision-free space, never solid blocks.
        if ((old.is(BlockTags.WOOL_CARPETS) || old.getCollisionShape(level, target).isEmpty())
            && level.setBlock(target, BaseFireBlock.getState(level, target), 3)) {
            level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1, 1);
        }
    }
    private void tickHammer() {
        var snapshot = state.snapshot();
        if (!snapshot.pullingBack() || snapshot.energy() <= 0 || !(level instanceof net.minecraft.server.level.ServerLevel server)) return;
        // The source spends this stroke even when the target cannot be worked.
        state.restore(new AutoToolState.Snapshot(snapshot.version(), snapshot.hammer(), snapshot.input(),
            0, snapshot.pullingBack(), snapshot.stopped(), snapshot.cooldown()));
        setChanged();
        BlockPos target = worldPosition.relative(getBlockState().getValue(BlockStateProperties.FACING));
        if (!server.hasChunkAt(target) || !server.getWorldBorder().isWithinBounds(target)) return;
        BlockState old = server.getBlockState(target);
        if (old.getBlock() instanceof ToolAnvilBlock) {
            long availableWork;
            try { availableWork = Math.multiplyExact(snapshot.energy(), 10); }
            catch (ArithmeticException unrepresentableWork) { return; }
            if (server.getBlockEntity(target) instanceof ToolAnvilBlockEntity anvil
                && anvil.hammerAutomatically(availableWork,
                    getBlockState().getValue(BlockStateProperties.FACING).getOpposite(), 0.5, 0.5) > 0) {
                server.playSound(null, worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1, 1);
            }
            return; // Tool callback owns anvils, never mining fallback.
        }
        boolean mineable = old.is(BlockTags.MINEABLE_WITH_PICKAXE) || old.is(BlockTags.IMPERMEABLE)
            || old.is(Blocks.GLASS) || old.is(Blocks.ICE) || old.is(Blocks.PACKED_ICE) || old.is(Blocks.SPAWNER);
        if (!mineable) return;
        int quality = ((AutoToolBlock) getBlockState().getBlock()).entry().legacyId() - 15000;
        if (quality < 3 && old.is(BlockTags.NEEDS_DIAMOND_TOOL)
            || quality < 2 && old.is(BlockTags.NEEDS_IRON_TOOL)
            || quality < 1 && old.is(BlockTags.NEEDS_STONE_TOOL)) return;
        float hardness = old.getDestroySpeed(server, target);
        if (hardness < 0 || hardness * 50 > snapshot.energy()) return;
        var actor = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(server);
        if (!server.mayInteract(actor, target)) return;
        var event = new net.neoforged.neoforge.event.level.BlockEvent.BreakEvent(server, target, old, actor);
        if (net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event).isCanceled()) return;
        var drops = net.minecraft.world.level.block.Block.getDrops(old, server, target,
            server.getBlockEntity(target), actor, net.minecraft.world.item.ItemStack.EMPTY);
        if (!server.getBlockState(target).equals(old) || !server.destroyBlock(target, false, actor)) return;
        for (var drop : drops) net.minecraft.world.level.block.Block.popResource(server, target, drop);
        server.playSound(null, worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1, 1);
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        var snapshot = state.snapshot();
        CompoundTag data = new CompoundTag();
        data.putInt("version", snapshot.version());
        data.putString("machine_id", machineId);
        data.putBoolean("hammer", snapshot.hammer());
        data.putLong("input", snapshot.input());
        data.putLong("energy", snapshot.energy());
        data.putBoolean("pulling_back", snapshot.pullingBack());
        data.putBoolean("stopped", snapshot.stopped());
        data.putInt("cooldown", snapshot.cooldown());
        tag.put(DATA, data);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains(DATA, Tag.TAG_COMPOUND)) return;
        CompoundTag data = tag.getCompound(DATA);
        if (!machineId.equals(data.getString("machine_id"))) return;
        try {
            state.restore(new AutoToolState.Snapshot(data.getInt("version"), data.getBoolean("hammer"),
                data.getLong("input"), data.getLong("energy"), data.getBoolean("pulling_back"),
                data.getBoolean("stopped"), data.getInt("cooldown")));
        } catch (IllegalArgumentException invalidState) {
            // Reject the complete candidate; no field has been applied.
        }
    }
}
