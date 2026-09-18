// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

/** Source-specific anvil costs, distinct from held-tool material durability. */
public final class ToolAnvilRules {
    private ToolAnvilRules() { }
    public static long initialDurability(int legacyId) {
        // Loader_MultiTileEntities.java2185–2219. These literal machine parameters
        // are intentionally not derived from the held tool material's durability.
        return switch (legacyId) {
            case 32025 -> 10_000;
            case 32095, 32026, 32027 -> 100_000;
            case 32050 -> 800_000;
            case 32028, 32106 -> 1_000_000;
            case 32107, 32029 -> 2_000_000;
            case 32030 -> 7_500_000;
            case 32031 -> 10_000_000;
            case 32071 -> 12_500_000;
            case 32092 -> 20_000_000;
            case 32032, 32033 -> 25_000_000;
            case 32034 -> 30_000_000;
            case 32035 -> 40_000_000;
            case 32036 -> 50_000_000;
            case 32037 -> 70_000_000;
            case 32038 -> 80_000_000;
            case 32039 -> 90_000_000;
            case 32091, 32040 -> 100_000_000;
            case 32088 -> 150_000_000;
            case 32041 -> 200_000_000;
            case 32042 -> 300_000_000;
            case 32043 -> 400_000_000;
            case 32044 -> 1_000_000_000;
            case 32045 -> 2_000_000_000;
            case 32046 -> 10_000_000_000L;
            case 32047 -> 100_000_000_000L;
            case 32048, 32049 -> 1_000_000_000_000L;
            case 32068 -> 2_000_000_000_000L;
            case 32069 -> 1_000_000_000_000_000L;
            default -> throw new IllegalArgumentException("Not a source anvil: " + legacyId);
        };
    }
    public static long actionWork(long recipeWork, int fatigueFactor, int hasteFactor) {
        long work = Math.max(1, recipeWork);
        long quarter = work / 4 + (work % 4 == 0 ? 0 : 1);
        long fatigued = Math.multiplyExact(Math.max(10_000, quarter), fatigueFactor);
        return fatigued / hasteFactor + (fatigued % hasteFactor == 0 ? 0 : 1);
    }
}
