// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Optional;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

class OreVeinIndicatorPlannerTest {
    @Test
    void everyShippedOverworldVeinActuallyPlansItsLegacyDefaultIndicators() {
        // Loader_Worldgen L886-916 explicitly passes T for IndicatorRocks
        // in every Overworld registration. Exercise the shipped definitions,
        // not a fixture that turns the flag on for the implementation.
        for (var definition : StarterOverworldOreVeins.catalog().definitions()) {
            int baseY = definition.heightRange().minimumBaseYInclusive();
            var vein = new OreVeinPlacement(new OreVeinRegion(0, 0), definition,
                7L, baseY, 0, 16, 0, 16);
            assertFalse(OreVeinIndicatorPlanner.plan(vein, 0, 0, -64, 320,
                bound -> 0, surface(baseY + 10, false)).isEmpty(),
                "Shipped vein still disables its discoverable indicator: " + definition.id());
        }
    }
    @Test
    void legacyThreeAttemptsCarryFourEquallySelectedRolesOrDefaultStone() {
        // L97: 1 + roll(3); L98 x/z; L105 roll(3)!=0 selects one of FOUR
        // roles. UT.Code.select first parameter is fallback, not a fifth role.
        var rolls = new ArrayDeque<>(List.of(2, 0, 1, 1, 0, 2, 3, 2, 3, 4, 5, 0));
        var result = OreVeinIndicatorPlanner.plan(placement(true), 0, 0, -64, 320,
            bound -> { int value = rolls.removeFirst(); assertTrue(value < bound); return value; },
            surface(15, false));
        assertEquals(List.of(
            new OreVeinIndicatorPlanner.Indicator(0, 16, 1, Optional.of(MaterialId.gt6Modern("copper"))),
            new OreVeinIndicatorPlanner.Indicator(2, 16, 3, Optional.of(MaterialId.gt6Modern("gold"))),
            new OreVeinIndicatorPlanner.Indicator(4, 16, 5, Optional.empty())), result);
        assertTrue(rolls.isEmpty());
    }

    @Test
    void disabledIndicatorsConsumeNoRollsAndLiquidPreventsUnderlyingRockContact() {
        assertTrue(OreVeinIndicatorPlanner.plan(placement(false), 0, 0, -64, 320,
            bound -> fail("disabled indicator consumed RNG"), surface(15, false)).isEmpty());
        assertTrue(OreVeinIndicatorPlanner.plan(placement(true), 0, 0, -64, 320,
            bound -> 0, surface(15, true)).isEmpty());
    }

    @Test
    void scanStaysInsideLegacyBandAndRepeatedSeedIsStable() {
        var first = OreVeinIndicatorPlanner.plan(placement(true), 0, 0, -64, 320, surface(15, false));
        assertFalse(first.isEmpty());
        assertEquals(first, OreVeinIndicatorPlanner.plan(placement(true), 0, 0, -64, 320, surface(15, false)));
        assertTrue(OreVeinIndicatorPlanner.plan(placement(true), 0, 0, -64, 320, surface(-1, false)).isEmpty());
    }

    private static OreVeinIndicatorPlanner.Surface surface(int groundY, boolean liquid) {
        return new OreVeinIndicatorPlanner.Surface() {
            public OreVeinIndicatorPlanner.Contact contact(int x, int y, int z) {
                if (liquid && y == groundY + 1) return OreVeinIndicatorPlanner.Contact.LIQUID;
                return y <= groundY ? OreVeinIndicatorPlanner.Contact.GROUND
                    : OreVeinIndicatorPlanner.Contact.TRANSPARENT;
            }
            public boolean replaceable(int x, int y, int z) { return y > groundY; }
        };
    }

    private static OreVeinPlacement placement(boolean indicators) {
        var definition = new OreVeinDefinition(OreVeinId.gt6Modern("test"), true,
            new OreVeinHeightRange(10, 16), 1, 1, 1, 0, indicators,
            OreVeinMaterials.of(MaterialId.gt6Modern("copper"), MaterialId.gt6Modern("tin"),
                MaterialId.gt6Modern("iron"), MaterialId.gt6Modern("gold")),
            WorldgenPlacementScope.dimensions(java.util.Set.of(
                org.gt6modern.core.registry.NamespacedId.parse("minecraft:overworld"))));
        return new OreVeinPlacement(new OreVeinRegion(0, 0), definition, 7L, 10, 0, 16, 0, 16);
    }
}
