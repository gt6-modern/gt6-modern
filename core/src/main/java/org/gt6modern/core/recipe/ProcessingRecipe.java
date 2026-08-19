// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import java.util.List;
import java.util.Objects;
import org.gt6modern.core.form.MaterialFormStack;

/**
 * Immutable item-only processing recipe for the first GT6 Crusher slice.
 *
 * <p>The model intentionally has one material/form input, no fluids and no chance outputs. Those
 * concepts are added only when an inspected recipe requires them.</p>
 */
public record ProcessingRecipe(
    RecipeId id,
    RecipeMapId recipeMapId,
    MaterialFormStack input,
    List<MaterialFormStack> outputs,
    long durationTicks,
    KineticPowerRequirement requiredPower
) {
    public ProcessingRecipe {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(recipeMapId, "recipeMapId");
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(outputs, "outputs");
        Objects.requireNonNull(requiredPower, "requiredPower");
        outputs = List.copyOf(outputs);
        if (outputs.isEmpty()) {
            throw new IllegalArgumentException("Processing recipe must have at least one output");
        }
        if (outputs.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Processing recipe outputs must not contain null");
        }
        if (durationTicks <= 0) {
            throw new IllegalArgumentException("Processing duration must be positive");
        }
    }
}
