// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;

/** The two source bales: low two metadata bits are variety; placement determines the pillar axis. */
public final class CatalogBaleBlock extends RotatedPillarBlock {
    public static final IntegerProperty VARIANT = IntegerProperty.create("variant", 0, 3);

    public CatalogBaleBlock() {
        super(BlockBehaviour.Properties.ofFullCopy(Blocks.HAY_BLOCK));
        registerDefaultState(defaultBlockState().setValue(VARIANT, 0).setValue(AXIS, Direction.Axis.Y));
    }

    public static boolean handles(String path) { return path.equals("bale_crop") || path.equals("bale_grass"); }

    public static BlockItemStateProperties itemState(int variant) {
        if (variant < 0 || variant > 3) throw new IllegalArgumentException("Bale variety outside source palette");
        return new BlockItemStateProperties(Map.of("variant", Integer.toString(variant)));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(VARIANT);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return List.of(varietyStack(state));
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos position, BlockState state) {
        return varietyStack(state);
    }

    private ItemStack varietyStack(BlockState state) {
        var stack = new ItemStack(this);
        // BlockBaseBale.damageDropped/getDamageValue mask with3: source never carries the old axis.
        stack.set(DataComponents.BLOCK_STATE, itemState(state.getValue(VARIANT)));
        return stack;
    }
}
