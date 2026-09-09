// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.worldgen.StarterOverworldOreVeins;
import org.gt6modern.neoforge.block.StoneLayerIndicatorRockDrops;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.junit.jupiter.api.Test;

class LargeOreVeinIndicatorPayloadTest {
    @Test
    void legacyRockContactIncludesExposedOreAndNaturalCobblestoneButNotMetal() {
        // WorldgenOresLarge L103 permits Material.rock, not merely raw host
        // stone: exposed ore and dungeon cobblestone were eligible too.
        for (var block : java.util.List.of(net.minecraft.world.level.block.Blocks.COBBLESTONE,
            net.minecraft.world.level.block.Blocks.COPPER_ORE,
            net.minecraft.world.level.block.Blocks.OBSIDIAN)) {
            assertTrue(LargeOreVeinIndicators.eligibleGround(block.defaultBlockState()),
                "Legacy rock contact rejected " + block);
        }
        assertFalse(LargeOreVeinIndicators.eligibleGround(
            net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState()));
    }
    @Test
    void everyActiveVeinRoleProducesItsActualSingleRockItemPayload() {
        for (var vein : StarterOverworldOreVeins.catalog().definitions()) {
            for (var material : vein.materials().distinctMaterials()) {
                var stack = StoneLayerIndicatorRockDrops.single(material);
                assertEquals(1, stack.getCount());
                assertEquals(material, MaterialFormStacks.material(stack), vein.id().toString());
                assertSame(Gt6Items.catalogFormItems().get(
                    ResourceLocation.fromNamespaceAndPath("gt6modern", "form_rock_gt")).get(), stack.getItem());
            }
        }
    }
}
