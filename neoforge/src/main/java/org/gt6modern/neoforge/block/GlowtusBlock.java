// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * T127G task 10 (D097): the Glowtus aquatic flower block
 * ({@code BlocksGT.Glowtus}, legacy 16 metas; WorldgenGlowtus.java L58
 * places {@code meta = rnd(16)}).
 *
 * <p>The 16 visual variants survive as the {@code variant} blockstate
 * property so the worldgen RNG draw stays observable in the blockstate.
 * D109 maps every legacy colour to its exact imported cross-model texture;
 * light emission is supplied by the registered block properties.</p>
 */
public class GlowtusBlock extends Block {
    /** The legacy meta range 0-15. */
    public static final IntegerProperty VARIANT =
        IntegerProperty.create("variant", 0, 15);

    public GlowtusBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(VARIANT, 0));
    }

    public static int itemVariant(ItemStack stack) {
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!data.contains("gt6modern_glowtus")) return 0;
        if (!data.contains("gt6modern_glowtus", Tag.TAG_COMPOUND)) return -1;
        var payload = data.getCompound("gt6modern_glowtus");
        if (!payload.contains("schema", Tag.TAG_INT) || payload.getInt("schema") != 1
                || !payload.contains("variant", Tag.TAG_INT)) return -1;
        int value = payload.getInt("variant"); return value >= 0 && value < 16 ? value : -1;
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        int color = itemVariant(context.getItemInHand());
        return color < 0 ? null : defaultBlockState().setValue(VARIANT, color);
    }
    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        var fluid = level.getFluidState(pos.below()); return fluid.is(FluidTags.WATER) && fluid.isSource();
    }
    @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos from, boolean moving) {
        if (!level.isClientSide && level.hasChunkAt(pos.below()) && !canSurvive(state, level, pos)) level.destroyBlock(pos, true);
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Block.box(0, 0, 0, 16, 0.25, 16);
    }
    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return context instanceof net.minecraft.world.phys.shapes.EntityCollisionContext entity
                && entity.getEntity() instanceof net.minecraft.world.entity.vehicle.Boat
            ? net.minecraft.world.phys.shapes.Shapes.empty() : getShape(state, level, pos, context);
    }
    @Override protected java.util.List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        var item = new ItemStack(this); var data = new CompoundTag(); var payload = new CompoundTag();
        payload.putInt("schema", 1); payload.putInt("variant", state.getValue(VARIANT));
        data.put("gt6modern_glowtus", payload); item.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        item.set(DataComponents.CUSTOM_MODEL_DATA, new net.minecraft.world.item.component.CustomModelData(state.getValue(VARIANT)));
        return java.util.List.of(item);
    }

    @Override
    protected void createBlockStateDefinition(
        StateDefinition.Builder<Block, BlockState> builder
    ) {
        builder.add(VARIANT);
    }
}
