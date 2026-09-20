// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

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
import net.minecraft.world.level.storage.loot.LootParams;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.block.CatalogColoredBlock;

/** Exact 16-color state carrier for the three legacy panel MTE families. */
public final class LegacyColoredPanelMachineBlock extends MachineBlock {
    private static final java.util.Set<Integer> LEGACY_IDS = java.util.Set.of(32452, 32468, 32484);

    public LegacyColoredPanelMachineBlock(BlockBehaviour.Properties properties, MachineCatalogEntry entry) {
        super(properties, entry);
        if (!handles(entry)) throw new IllegalArgumentException("Unsupported colored panel MTE " + entry.legacyId());
        registerDefaultState(defaultBlockState().setValue(CatalogColoredBlock.COLOR, 0));
    }

    public static boolean handles(MachineCatalogEntry entry) {
        return LEGACY_IDS.contains(entry.legacyId());
    }

    public static BlockItemStateProperties defaultItemState() {
        return new BlockItemStateProperties(Map.of("color", "0"));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(CatalogColoredBlock.COLOR);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return stackForState(state);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return List.of(stackForState(state));
    }

    private ItemStack stackForState(BlockState state) {
        ItemStack stack = new ItemStack(this);
        stack.set(DataComponents.BLOCK_STATE, new BlockItemStateProperties(Map.of(
            "color", Integer.toString(state.getValue(CatalogColoredBlock.COLOR))
        )));
        return stack;
    }
}

