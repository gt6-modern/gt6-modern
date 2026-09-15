// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Objects;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.worldgen.RandomSmallGemOres;
import org.gt6modern.core.worldgen.StoneLayerDefinition;

/**
 * Production-used per-block stone-layer ordering seam. It owns the legacy
 * normal/interface -> random-small-gem -> host-replacement order so focused
 * call-log tests exercise the exact feature boundary.
 */
final class StoneLayerBlockOrchestrator {
    enum Outcome {
        ORE_PLACED,
        STONE_REPLACED,
        UNCHANGED
    }

    @FunctionalInterface
    interface Attempt {
        boolean tryPlace();
    }

    private StoneLayerBlockOrchestrator() {
    }

    static Outcome place(
        StoneLayerDefinition currentLayer,
        MaterialId[] window,
        int x,
        int y,
        int z,
        RandomSmallGemOres.GateRollSource gateRolls,
        RandomSmallGemOres.CandidateSelector candidateSelector,
        Attempt normalOrInterfaceAttempt,
        RandomSmallGemOres.SmallGemPlacement randomSmallGemAttempt,
        Attempt hostReplacement
    ) {
        Objects.requireNonNull(currentLayer, "currentLayer");
        Objects.requireNonNull(window, "window");
        Objects.requireNonNull(gateRolls, "gateRolls");
        Objects.requireNonNull(candidateSelector, "candidateSelector");
        Objects.requireNonNull(normalOrInterfaceAttempt, "normalOrInterfaceAttempt");
        Objects.requireNonNull(randomSmallGemAttempt, "randomSmallGemAttempt");
        Objects.requireNonNull(hostReplacement, "hostReplacement");
        if (window.length != 7) {
            throw new IllegalArgumentException("Stone-layer window must have seven slots");
        }

        if (normalOrInterfaceAttempt.tryPlace()) {
            return Outcome.ORE_PLACED;
        }
        if (RandomSmallGemOres.tryPlace(
            !window[4].equals(window[2]),
            currentLayer.randomSmallGemEligible(),
            x, y, z,
            gateRolls,
            candidateSelector,
            randomSmallGemAttempt
        )) {
            return Outcome.ORE_PLACED;
        }
        return hostReplacement.tryPlace() ? Outcome.STONE_REPLACED : Outcome.UNCHANGED;
    }
}
