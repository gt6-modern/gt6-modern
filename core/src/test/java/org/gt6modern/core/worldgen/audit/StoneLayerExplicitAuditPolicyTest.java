// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen.audit;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import java.util.List;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.OreVeinId;
import org.junit.jupiter.api.Test;

class StoneLayerExplicitAuditPolicyTest {
    @Test
    void theEightExplicitStoneLayerBlockIdentitiesDoNotViolateOverworldReplacement() {
        for (String target : List.of("emerald_ore", "diamond_ore", "lapis_ore",
            "redstone_ore", "gold_ore", "iron_ore", "coal_ore", "infested_stone")) {
            assertTrue(WorldgenAuditPolicy.violations(with(target).snapshot()).isEmpty(), target);
        }
    }

    @Test
    void copperAndAllDeepVanillaVariantsRemainForbidden() {
        for (String target : List.of("copper_ore", "deepslate_copper_ore",
            "deepslate_iron_ore", "deepslate_gold_ore", "deepslate_coal_ore",
            "deepslate_diamond_ore", "deepslate_lapis_ore", "deepslate_redstone_ore")) {
            assertFalse(WorldgenAuditPolicy.violations(with(target).snapshot()).isEmpty(), target);
        }
    }

    private static WorldgenDistributionAccumulator with(String vanillaTarget) {
        var result = new WorldgenDistributionAccumulator(WorldgenAuditMode.GT6_REPLACEMENT,
            42, NamespacedId.parse("minecraft:overworld"), "a".repeat(64),
            new WorldgenAuditBounds(0, 0, 0, 0, -64, 320), 32);
        var plains = NamespacedId.parse("minecraft:plains");
        result.recordOre(0, 32, 0, NamespacedId.parse("gt6modern:iron_ore"), plains);
        result.recordOre(1, 32, 0, NamespacedId.parse("minecraft:" + vanillaTarget), plains);
        result.recordVein(new WorldgenVeinIdentity(0, 0, OreVeinId.gt6Modern("starter_iron"), 9));
        return result;
    }
}
