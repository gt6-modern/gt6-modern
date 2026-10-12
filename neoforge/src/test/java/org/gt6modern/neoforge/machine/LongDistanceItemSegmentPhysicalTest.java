// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.PushReaction;
import org.junit.jupiter.api.Test;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

class LongDistanceItemSegmentPhysicalTest {
    @Test void uniqueOldIdentityIsStatelessItemSegmentWithSourceMetalProperties() {
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:longdistpipe_01"));
        assertInstanceOf(LongDistanceItemPipelineSegmentBlock.class, block);
        assertEquals(1, block.getStateDefinition().getPossibleStates().size());
        assertEquals(5.0F, block.defaultBlockState().getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
        assertEquals(20.0F, block.getExplosionResistance());
        assertEquals(PushReaction.BLOCK, block.defaultBlockState().getPistonPushReaction());
        assertEquals(SoundType.METAL, block.defaultBlockState().getSoundType());
        assertFalse(block.defaultBlockState().hasBlockEntity());
        assertTrue(block.defaultBlockState().requiresCorrectToolForDrops());
        assertNotEquals(net.minecraft.world.item.Items.AIR, block.asItem());
    }
    @Test void fourFluidSegmentsRemainDistinctFromItemIdentity() {
        for (String material : new String[] {"stainless_steel", "tungsten", "adamantium", "draconium"}) {
            Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:long_distance_fluid_pipeline/" + material));
            assertInstanceOf(LongDistanceFluidPipelineSegmentBlock.class, block);
            assertFalse(block instanceof LongDistanceItemPipelineSegmentBlock);
        }
    }
    @Test void harvestGateUsesEightExactMiningRolesAndSourceTierBonusesWithoutChangingState() {
        for (String family : new String[] {"wrench", "monkey_wrench"}) {
            for (String tier : new String[] {"", "_lv", "_mv", "_hv"}) {
                ItemStack stack = stack(family + tier, "steel", 100_000, 17, 10_000, "default");
                ItemStack before = stack.copy();
                assertEquals(tier.equals("_mv") || tier.equals("_hv"),
                    LongDistanceItemPipelineSegmentBlock.canHarvestWith(stack), family + tier);
                assertTrue(ItemStack.matches(before, stack), "qualification changed tool state");
                assertTrue(LongDistanceItemPipelineSegmentBlock.canHarvestWith(
                    stack(family + tier, "tungstensteel", 100_000, 17, 10_000, "default")));
            }
        }
    }
    @Test void harvestGateRejectsUnpayableBrokenWrongModeAndForeignToolsButAllowsFinalDurabilityUse() {
        assertFalse(LongDistanceItemPipelineSegmentBlock.canHarvestWith(ItemStack.EMPTY));
        assertFalse(LongDistanceItemPipelineSegmentBlock.canHarvestWith(new ItemStack(Items.DIAMOND_PICKAXE)));
        assertFalse(LongDistanceItemPipelineSegmentBlock.canHarvestWith(stack("wrench", "tungsten_steel", 1000, 0, 0, "default")), "Unknown material aliases must not gain harvest permission");
        assertFalse(LongDistanceItemPipelineSegmentBlock.canHarvestWith(stack("wrench_mv", "steel", 100_000, 0, 999, "default")));
        assertFalse(LongDistanceItemPipelineSegmentBlock.canHarvestWith(stack("wrench_hv", "steel", 100_000, 0, 3999, "default")));
        assertTrue(LongDistanceItemPipelineSegmentBlock.canHarvestWith(stack("wrench_mv", "steel", 100_000, 0, 1000, "default")));
        assertTrue(LongDistanceItemPipelineSegmentBlock.canHarvestWith(stack("wrench_hv", "steel", 100_000, 0, 4000, "default")));
        assertFalse(LongDistanceItemPipelineSegmentBlock.canHarvestWith(stack("wrench", "tungstensteel", 250, 250, 0, "default")));
        assertTrue(LongDistanceItemPipelineSegmentBlock.canHarvestWith(stack("wrench", "tungstensteel", 250, 249, 0, "default")));
        assertFalse(LongDistanceItemPipelineSegmentBlock.canHarvestWith(stack("wrench", "tungstensteel", 1000, 0, 0, "screwdriver")));
        var forged = new ItemStack(Items.STICK);
        ToolItemStateAdapter.write(forged, ToolItemStateAdapter.read(stack("wrench", "tungstensteel", 1000, 0, 0, "default")).orElseThrow());
        assertFalse(LongDistanceItemPipelineSegmentBlock.canHarvestWith(forged));
        var fakeElectric = stack("wrench_mv", "steel", 1000, 0, 1000, "default");
        ToolItemStateAdapter.write(fakeElectric, ToolItemStateAdapter.read(stack("wrench", "steel", 1000, 0, 0, "default")).orElseThrow());
        assertFalse(LongDistanceItemPipelineSegmentBlock.canHarvestWith(fakeElectric));
        var fakeManual = stack("wrench", "tungstensteel", 1000, 0, 0, "default");
        ToolItemStateAdapter.write(fakeManual, ToolItemStateAdapter.read(stack("wrench_mv", "tungstensteel", 1000, 0, 1000, "default")).orElseThrow());
        assertFalse(LongDistanceItemPipelineSegmentBlock.canHarvestWith(fakeManual));
    }
    private static ItemStack stack(String suffix, String material, long maximum, long damage, long energy, String mode) {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_" + suffix)));
        boolean electric = suffix.endsWith("_lv") || suffix.endsWith("_mv") || suffix.endsWith("_hv");
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern(material), MaterialId.gt6Modern("steel"),
            maximum, damage, electric ? energy : 0, electric ? 10_000 : 0, electric ? 32 : 0, mode));
        return stack;
    }
}
