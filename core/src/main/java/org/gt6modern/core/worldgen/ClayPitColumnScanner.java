// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

/** Pure per-block decisions for the legacy clay-pit downward column scan. */
public final class ClayPitColumnScanner {
    private ClayPitColumnScanner() {
    }

    public static Decision decide(BlockKind block, int generatedLayers, boolean coveredDirt) {
        if (generatedLayers < 0) {
            throw new IllegalArgumentException("Generated layer count must not be negative");
        }
        return switch (block) {
            case TARGET_CLAY -> Decision.COUNT_EXISTING;
            case NON_SOLID -> generatedLayers == 0 ? Decision.SKIP : Decision.STOP;
            case DIRT -> generatedLayers == 0 && coveredDirt
                ? Decision.SKIP
                : Decision.PLACE;
            case SAND, VANILLA_CLAY -> Decision.PLACE;
            case ROCK_OR_GRAVEL -> generatedLayers == 0 ? Decision.SKIP : Decision.PLACE;
            case OTHER_SOLID -> generatedLayers == 0 ? Decision.SKIP : Decision.STOP;
        };
    }

    public enum BlockKind {
        TARGET_CLAY,
        VANILLA_CLAY,
        DIRT,
        SAND,
        ROCK_OR_GRAVEL,
        NON_SOLID,
        OTHER_SOLID
    }

    public enum Decision {
        COUNT_EXISTING,
        PLACE,
        SKIP,
        STOP
    }
}
