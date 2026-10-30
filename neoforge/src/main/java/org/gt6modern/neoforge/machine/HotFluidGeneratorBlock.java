// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** HOT top contact plate with five playable orientations in the shared six-facing asset schema. */
public final class HotFluidGeneratorBlock extends CoveredEnergyBlock {
    public static final MapCodec<HotFluidGeneratorBlock> CODEC = simpleCodec(p -> new HotFluidGeneratorBlock(p, null));
    private static final VoxelShape PLATE = Block.box(0, 0, 0, 16, 14, 16);
    private final MachineCatalogEntry entry;
    public HotFluidGeneratorBlock(BlockBehaviour.Properties properties, MachineCatalogEntry entry) {
        super(properties); this.entry = entry;
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.FACING, Direction.NORTH)
            .setValue(MachineBlock.VISUAL_STATE, MachineVisualState.IDLE));
    }
    @Override public MachineCatalogEntry entry() { return entry; }
    @Override protected MapCodec<? extends CoveredEnergyBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.FACING, MachineBlock.VISUAL_STATE);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace().getOpposite();
        return defaultBlockState().setValue(BlockStateProperties.FACING,
            face == Direction.UP ? context.getHorizontalDirection().getOpposite() : face);
    }
    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return PLATE;
    }
    @Override protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!level.isClientSide && entity instanceof net.minecraft.world.entity.LivingEntity living
                && living.isAlive() && !ToolThermalProtection.protects(living, 321)
                && level.getBlockEntity(pos) instanceof HotFluidGeneratorBlockEntity host
                && host.live() && host.generator.activity() > 0)
            living.hurt(level.damageSources().hotFloor(), Math.min(10F, host.generator.definition().rate() / 10F));
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return entry == null ? null : new HotFluidGeneratorBlockEntity(pos, state);
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Gt6BlockEntities.HOT_FLUID_GENERATOR.get(),
            HotFluidGeneratorBlockEntity::serverTick);
    }
    @Override protected CoveredEnergyBlockEntity coverHost(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof HotFluidGeneratorBlockEntity host ? host : null;
    }
    @Override protected boolean allowsInteraction(Level level, BlockPos pos) {
        return !(coverHost(level, pos) instanceof HotFluidGeneratorBlockEntity host) || !host.hasUnreadableState();
    }
    @Override public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player,
            boolean harvest, net.minecraft.world.level.material.FluidState fluid) {
        return allowsInteraction(level, pos) && super.onDestroyedByPlayer(state, level, pos, player, harvest, fluid);
    }
    @Override protected ItemInteractionResult useHostTool(ItemStack stack, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        return coverHost(level, pos) instanceof HotFluidGeneratorBlockEntity host ? host.useTool(stack, player, hand, hit)
            : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
