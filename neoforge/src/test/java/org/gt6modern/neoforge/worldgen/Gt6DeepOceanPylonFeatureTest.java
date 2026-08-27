// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import org.gt6modern.core.worldgen.DeepOceanPylonPlanner;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class Gt6DeepOceanPylonFeatureTest {
    @Test
    void lightPylonRollsResolveToTheRegisteredPyrolusiteOre() {
        var target = Gt6DeepOceanPylonFeature.resolveOreTarget(false);

        assertNotNull(target);
        assertSame(
            Gt6Blocks.oreBlocks().get(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    "gt6modern", "pyrolusite_ore"
                )
            ).get(),
            target.getBlock()
        );
        assertEquals(
            "gt6modern:pyrolusite_ore",
            BuiltInRegistries.BLOCK.getKey(target.getBlock()).toString()
        );
    }

    @Test
    void darkPylonTargetRemainsTheRegisteredGarnieriteOre() {
        var target = Gt6DeepOceanPylonFeature.resolveOreTarget(true);

        assertNotNull(target);
        assertEquals(
            "gt6modern:garnierite_ore",
            BuiltInRegistries.BLOCK.getKey(target.getBlock()).toString()
        );
    }

    @Test
    void mirroredBodyWritesOreAfterBothPrismarineCellsIncludingZeroHeight() {
        var upper = new DeepOceanPylonPlanner.Placement(2, 0, -1, false, true);
        var lower = new DeepOceanPylonPlanner.Placement(2, 0, -1, false, false);
        List<String> writes = new ArrayList<>();

        boolean placed = Gt6DeepOceanPylonFeature.applyMirroredBodies(
            List.of(upper, lower),
            (placement, ore) -> {
                writes.add((ore ? "ore" : "body") + ":" + placement.dy());
                return true;
            }
        );

        assertTrue(placed);
        assertEquals(List.of("body:0", "body:0", "ore:0"), writes);
    }
}
