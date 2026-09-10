// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;

/** Source dye metadata only: no dye recipes or foam hardening behavior. */
public final class CatalogColoredBlock extends Block {
    public static final MapCodec<CatalogColoredBlock> CODEC = simpleCodec(CatalogColoredBlock::new);
    public static final IntegerProperty COLOR = IntegerProperty.create("color", 0, 15);

    public CatalogColoredBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(COLOR, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COLOR);
    }

    private ItemStack coloredStack(BlockState state) {
        ItemStack stack = new ItemStack(this);
        stack.set(DataComponents.BLOCK_STATE,
            new BlockItemStateProperties(Map.of("color", Integer.toString(state.getValue(COLOR)))));
        return stack;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return coloredStack(state);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        List<ItemStack> drops = super.getDrops(state, builder);
        var color = coloredStack(state).get(DataComponents.BLOCK_STATE);
        for (ItemStack drop : drops) {
            if (drop.is(asItem())) drop.set(DataComponents.BLOCK_STATE, color);
        }
        return drops;
    }
}
