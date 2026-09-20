// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.Optional;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeItemStack;

/** Source helper output selection using actual form availability, including native overrides. */
public final class RecipeMaterialOutputs {
    @FunctionalInterface
    public interface FormResolver {
        Optional<RecipeItemStack> resolve(MaterialId material, String formPath, long count);
    }
    private RecipeMaterialOutputs() {}
    public static Optional<RecipeItemStack> dust(MaterialId material, MaterialAmount amount, FormResolver resolver) {
        java.util.Objects.requireNonNull(material);
        java.util.Objects.requireNonNull(amount);
        java.util.Objects.requireNonNull(resolver);
        long units = amount.units(), whole = MaterialAmount.UNITS_PER_WHOLE;
        long small = whole / 4, tiny = whole / 9, div72 = whole / 72;
        if (units < div72) return Optional.empty();
        if (units >= 72 * whole) {
            var result = resolve(resolver, material, "block_dust", units / (9 * whole));
            if (result.isPresent()) return result;
        }
        if (units >= whole && (units >= 16 * whole || units % whole == 0)) {
            var result = resolve(resolver, material, "dust", units / whole);
            if (result.isPresent()) return result;
        }
        if (units >= small && (units >= 8 * whole || units % small <= units % tiny)) {
            var result = resolve(resolver, material, "dust_small", units / small);
            if (result.isPresent()) return result;
        }
        if (units >= tiny && (units >= whole || units % tiny <= units % div72)) {
            var result = resolve(resolver, material, "dust_tiny", units / tiny);
            if (result.isPresent()) return result;
        }
        return resolve(resolver, material, "dust_div72", units / div72);
    }
    private static Optional<RecipeItemStack> resolve(FormResolver resolver, MaterialId material,
            String form, long count) {
        return resolver.resolve(material, form, Math.max(1, Math.min(64, count)));
    }
}
