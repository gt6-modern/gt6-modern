// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

final class NetherCrystalGrowthTest {
    @Test void pinsLegacyFamilyOrder() {
        assertEquals(List.of("arsenopyrite", "chalcopyrite", "cinnabar", "cobaltite", "galena", "kesterite", "molybdenite", "pyrite", "sphalerite", "stannite", "stibnite", "tetrahedrite"), NetherCrystalCatalog.MATERIAL_IDS);
    }
    @Test void consumesExactlyFiveDrawsForEveryAttemptAndUsesLegacyAxisOrder() {
        List<Integer> bounds = new ArrayList<>();
        List<String> placed = new ArrayList<>();
        NetherCrystalGrowth.grow(10, 50, -2, bound -> { bounds.add(bound); return 0; }, new NetherCrystalGrowth.Access() {
            @Override public boolean isAir(int x, int y, int z) { return true; }
            @Override public int crystalNeighbors(int x, int y, int z) { return 1; }
            @Override public void placeCrystal(int x, int y, int z) { placed.add(x + "," + y + "," + z); }
        });
        assertEquals(NetherCrystalCatalog.GROWTH_ATTEMPTS * 5, bounds.size());
        assertEquals(List.of(8, 8, 12, 8, 8), bounds.subList(0, 5));
        assertEquals(NetherCrystalCatalog.GROWTH_ATTEMPTS, placed.size());
        assertEquals("10,50,-2", placed.getFirst());
    }
    @Test void exactOneNeighborAndAirAreBothRequiredWithoutChangingDrawSchedule() {
        int[] placed = {0}; int[] draws = {0};
        NetherCrystalGrowth.grow(0, 50, 0, bound -> { draws[0]++; return 0; }, new NetherCrystalGrowth.Access() {
            @Override public boolean isAir(int x, int y, int z) { return false; }
            @Override public int crystalNeighbors(int x, int y, int z) { return 1; }
            @Override public void placeCrystal(int x, int y, int z) { placed[0]++; }
        });
        assertEquals(0, placed[0]);
        assertEquals(7500, draws[0]);
    }
}
