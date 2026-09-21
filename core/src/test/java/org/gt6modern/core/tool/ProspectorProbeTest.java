// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

/** Focused locks for the ported legacy prospector probe semantics. */
class ProspectorProbeTest {
    private static final MaterialId COPPER = MaterialId.gt6Modern("copper");

    @Test
    void qualityBindingMatchesLegacy() {
        assertEquals(4, ProspectorProbe.effectiveQuality(0));
        assertEquals(1, ProspectorProbe.effectiveQuality(-10));
        assertEquals(20, ProspectorProbe.effectiveQuality(100));
        assertEquals(5, ProspectorProbe.effectiveQuality(1));
    }

    @Test
    void frontScanWalksIntoTheRockAlongTheNegativeNormal() {
        // Solid uniform stone for 4+ steps, so no finding.
        ProspectorProbe.Finding none = ProspectorProbe.scanFront(0, 10, 64, 10, 0, 1, 0,
            (x, y, z) -> new ProspectorProbe.Sample(false, false, false, true));
        assertEquals(ProspectorProbe.Finding.NONE, none);
    }

    @Test
    void frontScanFindsLavaFluidAirPocketInOrder() {
        Map<String, ProspectorProbe.Sample> world = new HashMap<>();
        world.put("10|60|10", new ProspectorProbe.Sample(false, true, false, false));
        assertEquals(ProspectorProbe.Finding.FLUID, ProspectorProbe.scanFront(0, 10, 64, 10,
            0, 1, 0, (x, y, z) -> world.getOrDefault(x + "|" + y + "|" + z,
                new ProspectorProbe.Sample(false, false, false, true))));

        world.clear();
        world.put("10|60|10", new ProspectorProbe.Sample(true, true, false, false));
        assertEquals(ProspectorProbe.Finding.LAVA, ProspectorProbe.scanFront(0, 10, 64, 10,
            0, 1, 0, (x, y, z) -> world.getOrDefault(x + "|" + y + "|" + z,
                new ProspectorProbe.Sample(false, false, false, true))));

        world.clear();
        world.put("10|60|10", new ProspectorProbe.Sample(false, false, true, false));
        assertEquals(ProspectorProbe.Finding.AIR_POCKET, ProspectorProbe.scanFront(0, 10, 64, 10,
            0, 1, 0, (x, y, z) -> world.getOrDefault(x + "|" + y + "|" + z,
                new ProspectorProbe.Sample(false, false, false, true))));
    }

    @Test
    void materialChangeIsOnlyReportedWithinTheFirstFourSteps() {
        // First step differs -> MATERIAL_CHANGING.
        ProspectorProbe.Finding early = ProspectorProbe.scanFront(0, 0, 0, 0, 1, 0, 0,
            (x, y, z) -> new ProspectorProbe.Sample(false, false, false, false));
        assertEquals(ProspectorProbe.Finding.MATERIAL_CHANGING, early);

        // The first four steps are uniform, the fifth differs -> no finding
        // from the material check (quality 4 never reaches it anyway).
        ProspectorProbe.Finding late = ProspectorProbe.scanFront(0, 0, 0, 0, 1, 0, 0,
            (x, y, z) -> Math.abs(x) <= 4 && y == 0 && z == 0
                ? new ProspectorProbe.Sample(false, false, false, true)
                : new ProspectorProbe.Sample(false, false, false, false));
        // step 5 differs, but the material check window is only i < 4 and no
        // other condition trips -> NONE.
        assertEquals(ProspectorProbe.Finding.NONE, late);
    }

    @Test
    void traceScanIsDeterministicAndSeededLikeLegacy() {
        // Replicate the legacy seed contract to plant an ore on the first
        // sampled position, then verify the probe finds it deterministically.
        int x = 10, y = 64, z = 10, side = 1;
        int q = ProspectorProbe.effectiveQuality(0);
        java.util.Random random = new java.util.Random(x ^ y ^ z ^ side);
        int firstX = x - q + random.nextInt(1 + 2 * q);
        int firstY = y - q + random.nextInt(1 + 2 * q);
        int firstZ = z - q + random.nextInt(1 + 2 * q);

        Map<String, MaterialId> world = new HashMap<>();
        world.put(firstX + "|" + firstY + "|" + firstZ, COPPER);
        ProspectorProbe.TraceSampler sampler =
            (sx, sy, sz) -> world.get(sx + "|" + sy + "|" + sz);

        Optional<MaterialId> first = ProspectorProbe.scanTraces(0, x, y, z, side, sampler);
        Optional<MaterialId> second = ProspectorProbe.scanTraces(0, x, y, z, side, sampler);
        assertEquals(first, second);
        assertEquals(Optional.of(COPPER), first);

        // A different side ordinal re-seeds the draw and may differ.
        Optional<MaterialId> otherSide = ProspectorProbe.scanTraces(0, x, y, z, 2, sampler);
        assertTrue(otherSide.isEmpty() || world.containsValue(otherSide.get()));
    }

    @Test
    void traceScanWithoutOreFindsNothing() {
        Optional<MaterialId> none = ProspectorProbe.scanTraces(0, 0, 0, 0, 3,
            (x, y, z) -> null);
        assertTrue(none.isEmpty());
    }

    @Test
    void traceScanCubeCoversExactlyQualityRange() {
        // With quality q all samples lie in [x-q, x+q].
        int q = ProspectorProbe.effectiveQuality(0);
        for (int i = 0; i < 100; i++) {
            int fx = i, fy = i, fz = i;
            Optional<MaterialId> hit = ProspectorProbe.scanTraces(0, fx, fy, fz, 0, (x, y, z) -> {
                assertTrue(x >= fx - q && x <= fx + q);
                assertTrue(y >= fy - q && y <= fy + q);
                assertTrue(z >= fz - q && z <= fz + q);
                return null;
            });
            assertTrue(hit.isEmpty());
        }
    }
}
