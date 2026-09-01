// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Objects;
import java.util.Random;
import org.gt6modern.core.material.MaterialId;

/**
 * Pure per-column state for the legacy stone-layer surface indicator rocks.
 *
 * <p>{@code WorldgenStoneLayers.java} L80-L94/L177-L190 scans a column from
 * bottom to top. Bedrock, layer hosts, cobble and the clay/sand/grass/ground
 * families arm the next surface. The first air/easy-replaceable block then
 * consumes exactly one {@code nextInt(128)} roll; a hit consumes exactly one
 * {@code nextBoolean()} and chooses the most recent indicator-enabled ore when
 * true, otherwise the most recent surface-rock material. Encountering that
 * surface always clears the arm and remembered ore, even when the roll misses
 * or platform placement fails.</p>
 */
public final class StoneLayerIndicatorRocks {
    public static final int CHANCE_DIVISOR = 128;
    public static final MaterialId INITIAL_ROCK = MaterialId.gt6Modern("deepslate");

    @FunctionalInterface
    public interface Placement {
        boolean place(MaterialId material);
    }

    /** Mutable state belongs to one X/Z column and must never be shared. */
    public static final class ColumnState {
        private MaterialId lastRock = INITIAL_ROCK;
        private MaterialId lastIndicatorOre;
        private boolean canPlaceRock;

        /** Bedrock, a layer host, cobble or eligible opaque ground arms a surface. */
        public void markEligibleHost() {
            canPlaceRock = true;
        }

        /**
         * Mirrors the legacy opaque-other branch. An ineligible opaque block
         * disarms placement but deliberately retains the remembered ore.
         */
        public void markOpaqueGround(boolean eligible) {
            canPlaceRock = eligible;
        }

        /** Non-opaque, non-replaceable barriers clear both eligibility and ore. */
        public void markNonOpaqueBarrier() {
            canPlaceRock = false;
            lastIndicatorOre = null;
        }

        /** Called only on the legacy fallback-to-layer-rock path. */
        public void recordLayerRock(MaterialId material) {
            lastRock = Objects.requireNonNull(material, "material");
        }

        /** Called only after an indicator-enabled ore site successfully places. */
        public void recordIndicatorOre(MaterialId material) {
            lastIndicatorOre = Objects.requireNonNull(material, "material");
        }

        /**
         * Handles the first air/easy-replaceable surface after the scanned body.
         * A liquid surface resets the column but consumes no random value, matching
         * the legacy {@code !material.isLiquid() && nextInt(128)} short-circuit.
         */
        public boolean trySurface(
            boolean dry,
            Random random,
            Placement placement
        ) {
            Objects.requireNonNull(random, "random");
            Objects.requireNonNull(placement, "placement");
            try {
                if (!canPlaceRock || !dry || random.nextInt(CHANCE_DIVISOR) != 0) {
                    return false;
                }
                boolean preferOre = random.nextBoolean();
                MaterialId payload = preferOre && lastIndicatorOre != null
                    ? lastIndicatorOre
                    : lastRock;
                return placement.place(payload);
            } finally {
                // WorldgenStoneLayers L93-94/L180-181: every encountered
                // surface consumes the accumulated column state.
                lastIndicatorOre = null;
                canPlaceRock = false;
            }
        }

        MaterialId lastRock() {
            return lastRock;
        }

        MaterialId lastIndicatorOre() {
            return lastIndicatorOre;
        }

        boolean canPlaceRock() {
            return canPlaceRock;
        }
    }

    private StoneLayerIndicatorRocks() {
    }
}
