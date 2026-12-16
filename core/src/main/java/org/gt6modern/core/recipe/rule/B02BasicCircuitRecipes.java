// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Copper plate, basic board and basic circuit from the pinned MultiItemTechnological source. */
public final class B02BasicCircuitRecipes {
    private static final List<UniversalProcessingRecipe> ALL = List.of(
        press(573, 30000, 30001, 1, 30002),
        press(674, 30002, 30101, 4, 30201),
        solder(720, "molten.lead"),
        solder(721, "molten.tin"),
        solder(722, "molten.solderingalloy"));

    private B02BasicCircuitRecipes() {}

    public static List<UniversalProcessingRecipe> all() {
        return ALL;
    }

    private static UniversalProcessingRecipe press(int line, int first, int second, int count, int result) {
        return recipe(line, StarterRecipeMaps.PRESS, List.of(part(first, 1), part(second, count)),
            result, List.of(), new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16));
    }

    private static UniversalProcessingRecipe solder(int line, String legacyFluid) {
        var fluid = CompleteFluidCatalog.loadDefault().resolveLegacyName(legacyFluid).orElseThrow().id();
        return recipe(line, StarterRecipeMaps.BATH, List.of(part(30201, 1)), 30301,
            List.of(new FluidVolume(fluid, 72)), new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0));
    }

    private static UniversalProcessingRecipe recipe(int line, RecipeMapId map, List<RecipeIngredient> items,
            int result, List<FluidVolume> fluids, EnergyRequirement power) {
        return new UniversalProcessingRecipe(RecipeId.gt6Modern("b02/basic_circuit/source_" + line),
            map, items, List.of(new RecipeItemStack(item(result), 1, Set.of(), Map.of(),
                RecipeComponentPatch.EMPTY, Optional.empty())), null, fluids, List.of(), 64, power, 0,
            new RecipeFlags(false, true, true));
    }

    private static RecipeIngredient part(int meta, int count) {
        return new RecipeIngredient(new RecipeItemSelector.Item(item(meta), Map.of()), count);
    }

    private static NamespacedId item(int meta) {
        return NamespacedId.parse("gt6modern:standalone_multi_item_technological_" + meta);
    }
}
