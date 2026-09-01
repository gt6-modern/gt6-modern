// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Objects;
import java.util.function.IntSupplier;

/**
 * Minecraft-free growth and harvest state for the GT6 berry bush.
 *
 * <p>The pinned {@code MultiTileEntityBush} stores stages 0..3 and an
 * unsigned-by-overflow byte progress counter. Every 256 growth increments
 * advances one stage. Harvest at stage 3 gives {@code 1+rng(2)} berries and
 * resets only the stage; the progress byte is retained.</p>
 */
public record BushGrowthState(int stage, int progress) {
    public static final int MIN_STAGE = 0;
    public static final int MATURE_STAGE = 3;
    public static final int PROGRESS_STEPS_PER_STAGE = 256;
    public static final int LEGACY_LIGHT_THRESHOLD = 9;

    public BushGrowthState {
        if (stage < MIN_STAGE || stage > MATURE_STAGE) {
            throw new IllegalArgumentException("Bush stage must be in [0, 3]");
        }
        if (progress < 0 || progress >= PROGRESS_STEPS_PER_STAGE) {
            throw new IllegalArgumentException("Bush progress must be in [0, 255]");
        }
    }

    /** A newly placed, immature bush. */
    public static BushGrowthState immature() {
        return new BushGrowthState(MIN_STAGE, 0);
    }

    /** A world-generated, immediately harvestable bush. */
    public static BushGrowthState mature() {
        return new BushGrowthState(MATURE_STAGE, 0);
    }

    public boolean isMature() {
        return stage == MATURE_STAGE;
    }

    /**
     * Applies one legacy growth check's increments. The production clean-
     * install speed is one; rain doubles the increments in the same check.
     */
    public BushGrowthState advance(int increments) {
        if (increments < 0) {
            throw new IllegalArgumentException("Growth increments must not be negative");
        }
        if (increments == 0 || isMature()) {
            return this;
        }
        int nextStage = stage;
        int nextProgress = progress;
        for (int index = 0; index < increments; index++) {
            nextProgress = (nextProgress + 1) & 0xff;
            if (nextProgress == 0 && nextStage < MATURE_STAGE) {
                nextStage++;
            }
        }
        return new BushGrowthState(nextStage, nextProgress);
    }

    /**
     * Mirrors {@code MultiTileEntityBush.onTick2}: exposed sky grows at the
     * soil-derived speed and rain adds a second pass; covered bushes require
     * light strictly greater than nine.
     */
    public static int growthIncrements(
        int speed,
        boolean exposedToSky,
        boolean raining,
        int lightLevel
    ) {
        if (speed < 0) {
            throw new IllegalArgumentException("Growth speed must not be negative");
        }
        if (speed == 0) {
            return 0;
        }
        if (exposedToSky) {
            return raining ? Math.multiplyExact(speed, 2) : speed;
        }
        return lightLevel > LEGACY_LIGHT_THRESHOLD ? speed : 0;
    }

    /**
     * Attempts one right-click harvest. Immature bushes neither consume the
     * supplied RNG nor mutate state.
     */
    public HarvestResult harvest(IntSupplier zeroOrOneRoll) {
        Objects.requireNonNull(zeroOrOneRoll, "zeroOrOneRoll");
        if (!isMature()) {
            return new HarvestResult(this, 0, false);
        }
        int roll = zeroOrOneRoll.getAsInt();
        if (roll < 0 || roll >= 2) {
            throw new IllegalArgumentException("Bush harvest roll must be 0 or 1");
        }
        return new HarvestResult(new BushGrowthState(MIN_STAGE, progress), 1 + roll, true);
    }

    /** One atomic harvest decision. */
    public record HarvestResult(BushGrowthState state, int berryCount, boolean harvested) {
        public HarvestResult {
            Objects.requireNonNull(state, "state");
            if (berryCount < 0 || berryCount > 2) {
                throw new IllegalArgumentException("Berry count must be in [0, 2]");
            }
            if (harvested != (berryCount > 0)) {
                throw new IllegalArgumentException("Harvest flag and berry count disagree");
            }
        }
    }
}
