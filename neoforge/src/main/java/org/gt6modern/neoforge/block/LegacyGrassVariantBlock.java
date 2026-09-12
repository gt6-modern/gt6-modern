// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;

/** The six reachable metadata colors of the pinned source {@code BlockGrass}. */
public final class LegacyGrassVariantBlock extends Block {
    public static final IntegerProperty VARIANT = IntegerProperty.create("variant", 0, 5);

    private LegacyGrassVariantBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(VARIANT, 0));
    }

    public static boolean handles(String registryPath) {
        return "grass".equals(registryPath);
    }

    public static LegacyGrassVariantBlock create() {
        return new LegacyGrassVariantBlock(grassProperties());
    }

    public static BlockItemStateProperties defaultItemState() {
        return new BlockItemStateProperties(Map.of("variant", "0"));
    }

    private static BlockBehaviour.Properties grassProperties() {
        // Plain Block deliberately keeps the source's non-spreading behavior.
        return BlockBehaviour.Properties.of().mapColor(MapColor.GRASS)
            .strength(0.6F).sound(SoundType.GRASS);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(VARIANT);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        ItemStack result = new ItemStack(this);
        result.set(DataComponents.BLOCK_STATE, new BlockItemStateProperties(Map.of(
            "variant", Integer.toString(state.getValue(VARIANT))
        )));
        return result;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return List.of(new ItemStack(Blocks.DIRT));
    }
}

