// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Objects;
import java.util.Random;

/** Production sequencing boundary: legacy body draws complete before indicators share its RNG. */
final class FluidSpringPlacementOrchestrator {
    static void place(Random random, java.util.function.Consumer<Random> body,
                      java.util.function.Consumer<Random> indicator) {
        Objects.requireNonNull(random, "random");
        body.accept(random);
        indicator.accept(random);
    }
    private FluidSpringPlacementOrchestrator() { }
}
