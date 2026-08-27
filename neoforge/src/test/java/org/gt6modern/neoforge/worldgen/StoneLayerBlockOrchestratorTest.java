// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.worldgen.OverworldStoneLayers;
import org.gt6modern.core.worldgen.RandomSmallGemOres;
import org.gt6modern.core.worldgen.StoneLayerDefinition;
import org.junit.jupiter.api.Test;

/** Call-log tests for the exact production-used stone-layer fallback order. */
class StoneLayerBlockOrchestratorTest {
    private static final StoneLayerDefinition LAYER = OverworldStoneLayers.layers().getFirst();
    private static final MaterialId BASALT = MaterialId.gt6Modern("basalt");
    private static final MaterialId GRANITE = MaterialId.gt6Modern("granite");

    @Test
    void selectorExhaustionRunsBoundaryFallbackThenHostReplacement() {
        List<String> calls = new ArrayList<>();
        StoneLayerBlockOrchestrator.Outcome outcome = StoneLayerBlockOrchestrator.place(
            LAYER,
            window(BASALT, GRANITE),
            12, -40, 7,
            bound -> {
                calls.add("gate:" + bound);
                return 0;
            },
            (x, y, z) -> {
                calls.add("candidate:" + x + "," + y + "," + z);
                return MaterialId.gt6Modern("topaz");
            },
            () -> {
                calls.add("selector");
                return false;
            },
            material -> {
                calls.add("small:" + material.value().path());
                return false;
            },
            () -> {
                calls.add("stone");
                return true;
            }
        );

        assertEquals(StoneLayerBlockOrchestrator.Outcome.STONE_REPLACED, outcome);
        assertEquals(List.of(
            "selector", "gate:100", "candidate:12,-40,7", "small:topaz", "stone"
        ), calls);
    }

    @Test
    void selectorSuccessSuppressesFallbackAndItsWorldgenGateDraw() {
        List<String> calls = new ArrayList<>();
        StoneLayerBlockOrchestrator.Outcome outcome = StoneLayerBlockOrchestrator.place(
            LAYER, window(BASALT, GRANITE), 0, 0, 0,
            bound -> {
                calls.add("gate");
                return 0;
            },
            (x, y, z) -> {
                calls.add("candidate");
                return RandomSmallGemOres.EMERALD;
            },
            () -> {
                calls.add("selector");
                return true;
            },
            material -> {
                calls.add("small");
                return true;
            },
            () -> {
                calls.add("stone");
                return true;
            }
        );

        assertEquals(StoneLayerBlockOrchestrator.Outcome.ORE_PLACED, outcome);
        assertEquals(List.of("selector"), calls);
    }

    @Test
    void equalMinusOnePlusOneStrataSkipFallbackAndReplaceOnlyAfterSelector() {
        List<String> calls = new ArrayList<>();
        StoneLayerBlockOrchestrator.Outcome outcome = StoneLayerBlockOrchestrator.place(
            LAYER, window(BASALT, BASALT), 0, 0, 0,
            bound -> {
                calls.add("gate");
                return 0;
            },
            (x, y, z) -> {
                calls.add("candidate");
                return RandomSmallGemOres.EMERALD;
            },
            () -> {
                calls.add("selector");
                return false;
            },
            material -> {
                calls.add("small");
                return true;
            },
            () -> {
                calls.add("stone");
                return true;
            }
        );

        assertEquals(StoneLayerBlockOrchestrator.Outcome.STONE_REPLACED, outcome);
        assertEquals(List.of("selector", "stone"), calls);
    }

    @Test
    void everyCurrentMigratedLayerExplicitlyDeclaresTheSmallOreCapability() {
        assertTrue(OverworldStoneLayers.layers().stream()
            .allMatch(StoneLayerDefinition::randomSmallGemEligible));
    }

    private static MaterialId[] window(MaterialId minusOne, MaterialId plusOne) {
        // The production condition is exact: window[4] != window[2], i.e.
        // the strata at Y+1 and Y-1, not the selector's Y+/-2 interface pair.
        return new MaterialId[] {
            BASALT, BASALT, minusOne, BASALT, plusOne, BASALT, BASALT
        };
    }
}
