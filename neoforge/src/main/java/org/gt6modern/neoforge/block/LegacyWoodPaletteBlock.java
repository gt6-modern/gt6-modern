// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;

/** Source wood palette identity. Half-block geometry is a separate, not-yet-implemented behavior. */
public class LegacyWoodPaletteBlock extends Block {
    private static final Set<String> PATHS = Set.of("planks", "planks_fireproof", "planks2", "planks2_fireproof",
        "planks_slab", "planks_fireproof_slab", "planks2_slab", "planks2_fireproof_slab");
    public static final IntegerProperty VARIANT = IntegerProperty.create("variant", 0, 15);

    protected LegacyWoodPaletteBlock(BlockBehaviour.Properties properties) { super(properties); }
    public static boolean handles(String path) { return PATHS.contains(path); }
    public static LegacyWoodPaletteBlock create(String path) {
        var properties = BlockBehaviour.Properties.of().strength(2.0F, 5.0F).sound(SoundType.WOOD);
        if (path.endsWith("_slab")) return LegacyWoodSlabBlock.createSlab(path.startsWith("planks2"), properties);
        return path.startsWith("planks2") ? new SinglePalette(properties) : new LegacyWoodPaletteBlock(properties);
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(VARIANT);
    }
    @Override protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        List<ItemStack> drops = super.getDrops(state, builder);
        if (!state.hasProperty(VARIANT)) return drops; // SinglePalette has no VARIANT: its ID is its identity.
        var species = variantProperties(state);
        for (ItemStack drop : drops) {
            if (drop.is(asItem())) drop.set(DataComponents.BLOCK_STATE, species);
        }
        return drops;
    }
    @Override public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        ItemStack stack = super.getCloneItemStack(level, pos, state);
        if (state.hasProperty(VARIANT)) stack.set(DataComponents.BLOCK_STATE, variantProperties(state));
        return stack;
    }
    private BlockItemStateProperties variantProperties(BlockState state) {
        return new BlockItemStateProperties(Map.of("variant", Integer.toString(state.getValue(VARIANT))));
    }
    private static final class SinglePalette extends LegacyWoodPaletteBlock {
        private SinglePalette(BlockBehaviour.Properties properties) { super(properties); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            // This source palette only has BlueSpruce0. StateDefinition forbids singleton properties;
            // the independent block/item ID is its complete species identity.
        }
    }
}
