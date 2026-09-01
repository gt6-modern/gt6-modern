// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

/**
 * Pure two-stage sapling transition from {@code BlockBaseSapling.tryGrow}
 * (legacy L106-L114). Legacy metadata bit 3 becomes the modern stage value.
 */
public final class TreeGrowthCycle {
    public static final int NEW_STAGE = 0;
    public static final int MATURE_STAGE = 1;
    public static final int REQUIRED_LIGHT = 9;
    public static final int RANDOM_TICK_DIVISOR = 7;
    public static final float BONEMEAL_SUCCESS_CHANCE = 0.45F;

    /** The mutation requested by one accepted growth trigger. */
    public enum Action {
        ADVANCE_STAGE,
        GROW_TREE
    }

    /** First accepted trigger matures the sapling; the next tries the tree. */
    public static Action actionForStage(int stage) {
        return switch (stage) {
            case NEW_STAGE -> Action.ADVANCE_STAGE;
            case MATURE_STAGE -> Action.GROW_TREE;
            default -> throw new IllegalArgumentException("Unknown sapling stage: " + stage);
        };
    }

    /** Legacy random-tick gate: light at least 9 and an exact 1-in-7 roll. */
    public static boolean acceptsRandomTick(int light, int roll) {
        if (roll < 0 || roll >= RANDOM_TICK_DIVISOR) {
            throw new IllegalArgumentException("Random tick roll outside 0..6: " + roll);
        }
        return light >= REQUIRED_LIGHT && roll == 0;
    }

    /** Legacy Forge bonemeal success gate. */
    public static boolean acceptsBonemeal(float roll) {
        if (!(roll >= 0.0F && roll < 1.0F)) {
            throw new IllegalArgumentException("Bonemeal roll outside [0,1): " + roll);
        }
        return roll < BONEMEAL_SUCCESS_CHANCE;
    }

    private TreeGrowthCycle() {
    }
}
