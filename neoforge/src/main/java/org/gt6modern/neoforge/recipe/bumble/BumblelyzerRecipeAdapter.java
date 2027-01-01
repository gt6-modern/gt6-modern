// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe.bumble;

import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.bee.BumbleItemState;
import org.gt6modern.core.bee.BumbleSpeciesCatalog;
import org.gt6modern.core.bee.BumblelyzerLogic;
import org.gt6modern.neoforge.item.bumble.BumbleBeeItem;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/**
 * ItemStack-level bridge for the core Bumblelyzer recipe semantics
 * (legacy {@code RecipeMapBumblelyzer.findRecipe} dynamic branch): reads species,
 * caste (from the item) and scan state from the bee's Data Components, resolves the
 * core {@link BumblelyzerLogic.Analysis}, and produces the scanned output stack with
 * the gene payload carried over untouched.
 */
public final class BumblelyzerRecipeAdapter {

    /** Resolved stack-level recipe; {@code output} equals the input on pass-through. */
    public record StackAnalysis(
        ItemStack output,
        boolean passThrough,
        long honeyDropsMb,
        long paperTinyPlates,
        long durationTicks,
        long energyUnitsPerTick
    ) {
    }

    /**
     * Resolves the analyzer recipe for one bee stack. Empty for non-bee stacks and
     * stacks without a valid species component (the legacy "No Genetic Data" state,
     * which the analyzer ignores).
     */
    public Optional<StackAnalysis> analyze(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof BumbleBeeItem bee)) {
            return Optional.empty();
        }
        Integer speciesId = stack.get(Gt6DataComponents.BUMBLE_SPECIES.get());
        Boolean scanned = stack.get(Gt6DataComponents.BUMBLE_SCANNED.get());
        if (speciesId == null || !BumbleSpeciesCatalog.exists(speciesId)) {
            return Optional.empty();
        }
        BumbleItemState state = new BumbleItemState(speciesId, bee.caste(), scanned == Boolean.TRUE);
        BumblelyzerLogic.Analysis analysis = BumblelyzerLogic.analyze(state).orElseThrow();
        // The resolved recipe is per one bee; batch sizing belongs to the machine shell.
        ItemStack unitInput = stack.copyWithCount(1);
        ItemStack output = analysis.passThrough()
            ? unitInput : scannedStack(unitInput, analysis.output());
        return Optional.of(new StackAnalysis(
            output,
            analysis.passThrough(),
            analysis.honeyDropsMb(),
            analysis.paperTinyPlates(),
            analysis.durationTicks(),
            analysis.energyUnitsPerTick()
        ));
    }

    private static ItemStack scannedStack(ItemStack source, BumbleItemState target) {
        ItemStack output = source.copy();
        output.set(Gt6DataComponents.BUMBLE_SPECIES.get(), target.speciesId());
        output.set(Gt6DataComponents.BUMBLE_SCANNED.get(), target.scanned());
        return output;
    }
}
