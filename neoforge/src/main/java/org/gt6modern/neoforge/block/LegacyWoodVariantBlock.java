// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;

/** Four-species beam families: source low two bits are identity, upper bits are orientation. */
public final class LegacyWoodVariantBlock extends RotatedPillarBlock {
    public static final IntegerProperty VARIANT = IntegerProperty.create("variant", 0, 3);
    private static final Set<String> IDS = Set.of("beam_1", "beam_1_fireproof",
        "beam_2", "beam_2_fireproof", "beam_3", "beam_3_fireproof");
    private final boolean fireproof;

    public LegacyWoodVariantBlock(boolean fireproof, BlockBehaviour.Properties properties) {
        super(properties);
        this.fireproof = fireproof;
        registerDefaultState(defaultBlockState().setValue(VARIANT, 0).setValue(AXIS, Direction.Axis.Y));
    }

    public static boolean handles(String registryPath) {
        return IDS.contains(registryPath);
    }

    public static BlockItemStateProperties defaultItemState() {
        return new BlockItemStateProperties(Map.of("variant", "0"));
    }

    public static BlockBehaviour.Properties properties(String registryPath) {
        var properties = BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
            .strength(1.0F, 2.0F).sound(SoundType.WOOD);
        return registryPath.endsWith("_fireproof") ? properties : properties.ignitedByLava();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(VARIANT);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        List<ItemStack> drops = super.getDrops(state, builder);
        var species = variantProperties(state);
        for (ItemStack drop : drops) {
            if (drop.is(asItem())) drop.set(DataComponents.BLOCK_STATE, species);
        }
        return drops;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        ItemStack stack = super.getCloneItemStack(level, pos, state);
        stack.set(DataComponents.BLOCK_STATE, variantProperties(state));
        return stack;
    }

    private BlockItemStateProperties variantProperties(BlockState state) {
        return new BlockItemStateProperties(Map.of("variant", Integer.toString(state.getValue(VARIANT))));
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos position, Direction face) {
        return fireproof ? 0 : 5;
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos position, Direction face) {
        return fireproof ? 0 : 5;
    }
}
