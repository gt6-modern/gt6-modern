// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.stream.Collectors;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class VanillaNativeRecoveryCompositionTest {
    @Test
    void reversibleSourceOutputsKeepTheirExactMaterialComposition() {
        assertEquals(Map.of("ANY.Wood", 5_189_184_000L, "ANY.Fe", 3_243_240_000L),
            amounts("minecraft:chest_minecart", 0, 0));
        assertEquals(Map.of("MT.Stone", 5_189_184_000L, "ANY.Fe", 3_243_240_000L),
            amounts("minecraft:furnace_minecart", 0, 0));
        assertEquals(Map.of("ANY.Fe", 6_486_480_000L, "ANY.Wood", 2_594_592_000L),
            amounts("minecraft:hopper_minecart", 0, 0));
        assertEquals(Map.of("ANY.Fe", 3_243_240_000L), amounts("minecraft:tnt_minecart", 0, 0));
        assertEquals(Map.of("ANY.Steel", 810_810_000L), amounts("minecraft:chainmail_helmet", 0, 100));
        assertEquals(Map.of("ANY.Steel", 1_297_296_000L), amounts("minecraft:chainmail_chestplate", 0, 100));
        assertEquals(Map.of("ANY.Steel", 1_135_134_000L), amounts("minecraft:chainmail_leggings", 0, 100));
        assertEquals(Map.of("ANY.Steel", 648_648_000L), amounts("minecraft:chainmail_boots", 0, 100));
    }

    @Test
    void chainmailCompositionScalesByRemainingDurabilityOnly() {
        assertEquals(Map.of("ANY.Steel", 405_405_000L),
            amounts("minecraft:chainmail_helmet", 50, 100));
        assertTrue(VanillaNativeRecoveryCompositions.forItem(
            NamespacedId.parse("minecraft:chainmail_helmet"), 100, 100).orElseThrow().components().isEmpty());
        assertTrue(VanillaNativeRecoveryCompositions.forItem(
            NamespacedId.parse("minecraft:diamond_helmet"), 0, 100).isEmpty());
    }

    private static Map<String, Long> amounts(String id, int damage, int maxDamage) {
        return VanillaNativeRecoveryCompositions.forItem(NamespacedId.parse(id), damage, maxDamage)
            .orElseThrow().components().stream().collect(Collectors.toMap(
                VanillaNativeRecoveryCompositions.Component::materialGroup,
                VanillaNativeRecoveryCompositions.Component::materialUnits));
    }
}
