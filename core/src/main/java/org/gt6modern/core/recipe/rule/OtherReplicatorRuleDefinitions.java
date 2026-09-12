// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidCatalogEntry;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Catalog-backed active subset of the 14 Replicator registrations at Other L912-946. */
public final class OtherReplicatorRuleDefinitions {
    public static final String LEGACY_SOURCE = OtherMassfabRuleDefinitions.LEGACY_SOURCE;
    public static final String LEGACY_COMMIT = FormingRuleCatalog.LEGACY_COMMIT;
    private static final CompleteContentCatalog CONTENT = CompleteContentCatalog.loadDefault();
    private static final MaterialCatalog MATERIALS = MaterialCatalog.loadDefault();
    private static final CompleteFluidCatalog FLUIDS = CompleteFluidCatalog.loadDefault();
    private static final RecipeFlags OPTIMIZED = new RecipeFlags(false, true, true);
    private static final Set<Integer> OPTIONAL_TE_LINES = Set.of(912, 934, 935, 936, 937, 938, 939);
    private static final List<UniversalProcessingRecipe> ALL = definitions();

    private OtherReplicatorRuleDefinitions() {}

    public static List<UniversalProcessingRecipe> all() {
        return ALL;
    }

    public static Set<Integer> unavailableOptionalSourceLines() {
        return OPTIONAL_TE_LINES;
    }

    private static List<UniversalProcessingRecipe> definitions() {
        var result = new ArrayList<UniversalProcessingRecipe>(7);
        var ender = legacyFluid("molten.enderpearl");
        result.add(recipe(929, 0, 144, new FluidVolume(ender.id(), 1_000),
            item("minecraft:ender_pearl", 1)));
        String[] forms = {"gemChipped", "gemFlawed", "gem", "gemFlawless", "gemExquisite", "gemLegendary"};
        long[] amounts = {250, 500, 1_000, 2_000, 4_000, 8_000};
        long[] durations = {18, 36, 72, 144, 288, 576};
        var redstoneMaterial = material("MT.Redstone");
        var redstone = legacyFluid("molten.redstone");
        for (int index = 0; index < forms.length; index++) {
            RecipeItemStack output = form(redstoneMaterial, forms[index], 1);
            result.add(recipe(941 + index, index, durations[index],
                new FluidVolume(redstone.id(), amounts[index]), output));
        }
        return List.copyOf(result);
    }

    private static UniversalProcessingRecipe recipe(int line, int selector, long duration,
            FluidVolume input, RecipeItemStack output) {
        return new UniversalProcessingRecipe(RecipeId.gt6Modern(
                "f04/other/replicator/source_%04d".formatted(line)),
            StarterRecipeMaps.REPLICATOR, List.of(), List.of(output), List.of(10_000),
            List.of(input), List.of(), duration,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), 0, OPTIMIZED, selector);
    }

    private static RecipeItemStack form(MaterialId material, String legacyForm, long count) {
        String modern = CONTENT.forms().stream().filter(value -> value.legacyId().equals(legacyForm))
            .findFirst().orElseThrow(() -> new IllegalStateException("Unknown source form " + legacyForm)).path();
        return CatalogRecipeFormResolver.resolve(material, modern, count).orElseThrow(() ->
            new IllegalStateException("Unavailable Replicator output " + material + "/" + modern));
    }

    private static RecipeItemStack item(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static MaterialId material(String symbol) {
        return MATERIALS.resolveLegacySymbol(symbol).orElseThrow().id();
    }

    private static FluidCatalogEntry legacyFluid(String legacyName) {
        return FLUIDS.resolveLegacyName(legacyName).orElseThrow(() ->
            new IllegalStateException("Missing source fluid " + legacyName));
    }
}

