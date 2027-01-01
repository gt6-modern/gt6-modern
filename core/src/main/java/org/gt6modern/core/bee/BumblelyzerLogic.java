// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Pure recipe semantics of the Bumblelyzer (bee analyzer).
 *
 * <p>Behavioral port of {@code gregapi/recipes/maps/RecipeMapBumblelyzer.findRecipe}
 * (pinned legacy {@code 3703e403}), dynamic-recipe branch:</p>
 *
 * <ul>
 *   <li>An unscanned bumble stack (any caste, dead included: {@code bumbleType < 5})
 *       with honey/honeydew available consumes 10 mB of the fluid and one tiny paper
 *       plate per bee and produces the scanned counterpart of the same species/caste
 *       in 64 ticks at 16 units/tick.</li>
 *   <li>An already-scanned bumble passes through unchanged in 1 tick at 16 units/tick
 *       with no fluid or plate consumption.</li>
 *   <li>The Forestry bee-analysis branch is an addon compat path and is intentionally
 *       not carried over (see the G08 gap plan).</li>
 * </ul>
 *
 * <p>Fluid identity is matched by stable fluid id path, never by localized name.
 * The legacy accepted set {@code FluidsGT.HONEY} plus {@code FL.Honeydew} maps to the
 * canonical GT6 honey and honeydew fluid ids.</p>
 */
public final class BumblelyzerLogic {
    /** Legacy duration of the scanning recipe ({@code 64} ticks). */
    public static final long SCAN_DURATION_TICKS = 64;
    /** Legacy pass-through duration for already-scanned bees ({@code 1} tick). */
    public static final long PASS_THROUGH_DURATION_TICKS = 1;
    /** Legacy energy rate of both recipe branches ({@code 16} units/tick). */
    public static final long ENERGY_UNITS_PER_TICK = 16;
    /** Legacy honey/honeydew cost of the scanning branch ({@code 10} mB). */
    public static final long HONEY_DROPS_MB = 10;
    /** Legacy {@code OP.plateTiny.mat(MT.Paper, 1)} per scanned bee. */
    public static final long PAPER_TINY_PLATES_PER_BEE = 1;
    /** Legacy {@code NBT_PARALLEL} carried by all five Bumblelyzer tiers. */
    public static final int PARALLEL_LIMIT = 64;

    /** Stable fluid-id paths accepted as the scanning reagent (GT6 honey and honeydew). */
    public static final Set<String> ACCEPTED_FLUID_PATHS = Set.of("honey", "honeydew");

    private BumblelyzerLogic() {
    }

    /** True when the fluid id path is a legacy honey/honeydew scanning reagent. */
    public static boolean acceptsFluidPath(String fluidPath) {
        return fluidPath != null && ACCEPTED_FLUID_PATHS.contains(fluidPath.toLowerCase(Locale.ROOT));
    }

    /**
     * Resolves the analyzer recipe for one bumble state. Empty only when the state is
     * invalid; every valid state has either the scanning or the pass-through branch.
     */
    public static Optional<Analysis> analyze(BumbleItemState input) {
        return input.scan()
            .<Analysis>map(scanned -> new Analysis(
                input, scanned, false,
                HONEY_DROPS_MB, PAPER_TINY_PLATES_PER_BEE,
                SCAN_DURATION_TICKS, ENERGY_UNITS_PER_TICK))
            .or(() -> Optional.of(new Analysis(
                input, input, true,
                0, 0,
                PASS_THROUGH_DURATION_TICKS, ENERGY_UNITS_PER_TICK)));
    }

    /**
     * One resolved analyzer recipe. {@code passThrough} marks the already-scanned
     * branch whose output equals the input and which consumes nothing.
     */
    public record Analysis(
        BumbleItemState input,
        BumbleItemState output,
        boolean passThrough,
        long honeyDropsMb,
        long paperTinyPlates,
        long durationTicks,
        long energyUnitsPerTick
    ) {
        public Analysis {
            if (honeyDropsMb < 0 || paperTinyPlates < 0) {
                throw new IllegalArgumentException("Negative analyzer consumption");
            }
            if (durationTicks <= 0 || energyUnitsPerTick < 0) {
                throw new IllegalArgumentException("Invalid analyzer processing cost");
            }
            if (passThrough != output.equals(input)) {
                throw new IllegalArgumentException("Pass-through flag must match output identity");
            }
        }
    }
}
