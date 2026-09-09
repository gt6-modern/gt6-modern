// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.worldgen.TreeProductRules;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** The three existing PLACEABLE identities specialized into actual tree holes. */
public final class TreeHoleBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty PRODUCT = BooleanProperty.create("product");
    public static final MapCodec<TreeHoleBlock> CODEC = Codec.INT.fieldOf("legacy_id").xmap(
        id -> registered(TreeProductRules.Type.forLegacyId(id)), block -> block.type.legacyId());
    private final TreeProductRules.Type type;

    public TreeHoleBlock(BlockBehaviour.Properties properties, TreeProductRules.Type type) {
        super(properties); this.type = type;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PRODUCT, false));
    }
    public TreeProductRules.Type type() { return type; }
    public static TreeHoleBlock registered(TreeProductRules.Type type) {
        return (TreeHoleBlock) Gt6Blocks.machineBlocks().get(ResourceLocation.parse(
            "gt6modern:machine/placeable/" + type.legacyId())).get();
    }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PRODUCT);
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new TreeHoleBlockEntity(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> beType) {
        return level.isClientSide ? null : createTickerHelper(beType, Gt6BlockEntities.TREE_HOLE.get(), TreeHoleBlockEntity::serverTick);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hit.getDirection() != state.getValue(FACING)
                || stack.getItem() instanceof BlockItem && FluidUtil.getFluidHandler(stack.copyWithCount(1)).isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        collect(state, level, pos, player, hand, hit);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
        if (hit.getDirection() != state.getValue(FACING)) return InteractionResult.PASS;
        collect(state, level, pos, player, InteractionHand.MAIN_HAND, hit);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    private static void collect(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide || !player.mayBuild() || !level.mayInteract(player, pos)) return;
        ItemStack held = player.getItemInHand(hand);
        if (!player.mayUseItemAt(pos, hit.getDirection(), held)) return;
        var handler = held.isEmpty() ? null : FluidUtil.getFluidHandler(held.copyWithCount(1)).orElse(null);
        if (held.getItem() instanceof BlockItem && handler == null || handler != null && held.getCount() != 1) return;
        if (!(level.getBlockEntity(pos) instanceof TreeHoleBlockEntity hole)
                || !hole.available(hit.getDirection())) return;
        ItemStack resin = hole.resinItem();
        ItemStack filled = ItemStack.EMPTY;
        var fluid = hole.resinFluid();
        if (!held.isEmpty() && !fluid.isEmpty()) {
            if (handler != null) {
                if (handler.fill(fluid, IFluidHandler.FluidAction.SIMULATE) != 250
                        || handler.fill(fluid, IFluidHandler.FluidAction.EXECUTE) != 250) return;
                filled = handler.getContainer();
            }
        }
        if ((resin.isEmpty() && filled.isEmpty()) || !hole.extract(hit.getDirection())) return;
        if (!filled.isEmpty()) {
            player.setItemInHand(hand, filled);
        }
        give(level, pos, player, resin);
    }
    private static void give(Level level, BlockPos pos, Player player, ItemStack stack) {
        if (stack.isEmpty()) return;
        player.addItem(stack);
        if (!stack.isEmpty()) Block.popResource(level, pos, stack);
    }
    @Override protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return List.of(new ItemStack(Gt6Blocks.decorBlock(type.species().logBlock())));
    }
}
