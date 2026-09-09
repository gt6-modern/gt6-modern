// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.worldgen.OverworldSmallOres;
import org.gt6modern.core.worldgen.StarterOverworldOreVeins;
import org.junit.jupiter.api.Test;

class OverworldOreCarrierCompletenessTest {
    @Test
    void everyOverworldLargeRoleCanActuallyRegisterOnEveryReviewedHost() {
        // WD.setOre handles exact gravel/sand as well as stone; checking the
        // registered producer output catches missing carriers even when the
        // resolver already knows how to construct their names.
        for (var vein : StarterOverworldOreVeins.catalog().definitions()) {
            for (var material : vein.materials().distinctMaterials()) {
                for (String host : List.of("", "deepslate_", "gravel_", "sand_")) {
                    ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                        "gt6modern", host + material.value().path() + "_ore");
                    assertTrue(Gt6Blocks.oreBlocks().containsKey(id),
                        () -> "Missing registered carrier " + id + " required by " + vein.id());
                }
            }
        }
    }

    @Test
    void everyOverworldSmallPrimaryCanActuallyRegisterOnEveryReviewedHost() {
        for (var ore : OverworldSmallOres.catalog().definitions()) {
            for (String host : List.of("", "deepslate_", "gravel_", "sand_")) {
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                    "gt6modern", host + "small_" + ore.primaryMaterial().value().path() + "_ore");
                assertTrue(Gt6Blocks.oreBlocks().containsKey(id),
                    () -> "Missing registered small carrier " + id + " required by " + ore.id());
            }
        }
    }
}
