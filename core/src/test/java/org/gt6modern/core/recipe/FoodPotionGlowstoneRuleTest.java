// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.generated.GeneratedReviewedUniversalRecipes;
import org.gt6modern.core.recipe.rule.FoodPotionRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodPotionGlowstoneRuleTest {
    private static final List<String> REVIEWED_MEMBERS = List.of("glowstone", "gloomstone");
    private static final List<String> RULE_ONLY_MEMBERS = List.of(
        "glowstone_ceres", "glowstone_enceladus", "glowstone_io",
        "glowstone_pluto", "glowstone_proteus");
    private static final List<String> FORMS = List.of("dust", "dust_small", "dust_tiny");

    private static long count(String form) {
        return form.equals("dust") ? 1 : form.equals("dust_small") ? 4 : 9;
    }

    private static RecipeItemStack item(String material, String form) {
        var components = Map.of(NamespacedId.parse("gt6modern:material_id"),
            "\"gt6modern:" + material + "\"");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:form_" + form), count(form),
            Set.of(), components, RecipeComponentPatch.EMPTY, Optional.empty());
    }

    @Test
    void ruleCatalogKeepsTheNonReviewedGlowstoneGroupMembers() {
        var index = new UniversalRecipeIndex(FoodPotionRuleCatalog.all());
        for (String material : RULE_ONLY_MEMBERS) {
            for (String form : FORMS) {
                var match = index.find(StarterRecipeMaps.DISTILLERY, List.of(item(material, form)),
                    List.of(new FluidVolume(FluidId.gt6Modern("distilled_water"), 750)),
                    StarterEnergyTypes.HEAT, 16);
                assertTrue(match.isPresent(), material + "/" + form + " has no ordered potion rule");
                assertEquals(48, match.orElseThrow().recipe().durationTicks());
                assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("potion_thick"), 750)),
                    match.orElseThrow().recipe().fluidOutputs());
                assertEquals(count(form), match.orElseThrow().itemAllocations().getFirst().consumedCount());
            }
        }
    }

    @Test
    void ruleCatalogLeavesReviewedGlowstoneAndGloomstoneToTheReviewedBatch() {
        var paths = FoodPotionRuleCatalog.all().stream().map(recipe -> recipe.id().value().path()).toList();
        for (String material : REVIEWED_MEMBERS) {
            for (String form : FORMS) {
                String prefix = "distillery/f05_glowstone_gt6modern_" + material + "_" + form + "_l";
                assertTrue(paths.stream().noneMatch(path -> path.startsWith(prefix)),
                    "rule catalog still duplicates reviewed " + material + "/" + form);
            }
        }
        assertEquals(RULE_ONLY_MEMBERS.size() * FORMS.size() * 52, FoodPotionRuleCatalog.all().size());
    }

    @Test
    void combinedIndexResolvesReviewedGlowstoneRowsAndHasNoRuleCatalogSignatureOverlap() {
        var combined = new ArrayList<UniversalProcessingRecipe>();
        combined.addAll(GeneratedReviewedUniversalRecipes.all());
        combined.addAll(FoodPotionRuleCatalog.all());
        var index = new UniversalRecipeIndex(combined);

        var vanillaDust = new RecipeItemStack(NamespacedId.parse("minecraft:glowstone_dust"), 1,
            Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        var vanillaMatch = index.find(StarterRecipeMaps.DISTILLERY, List.of(vanillaDust),
            List.of(new FluidVolume(FluidId.gt6Modern("distilled_water"), 750)),
            StarterEnergyTypes.HEAT, 16).orElseThrow();
        assertEquals("gt6modern:distillery/potion_thick_from_glowstone_dust_via_distw",
            vanillaMatch.recipe().id().toString());
        assertEquals(48, vanillaMatch.recipe().durationTicks());

        var gloomMatch = index.find(StarterRecipeMaps.DISTILLERY, List.of(item("gloomstone", "dust")),
            List.of(new FluidVolume(FluidId.gt6Modern("distilled_water"), 750)),
            StarterEnergyTypes.HEAT, 16).orElseThrow();
        assertEquals("gt6modern:distillery/potion_thick_from_gloomstone_dust_via_distw",
            gloomMatch.recipe().id().toString());

        var ruleSignatures = new HashSet<String>();
        for (var recipe : FoodPotionRuleCatalog.all()) ruleSignatures.add(signature(recipe));
        long overlap = GeneratedReviewedUniversalRecipes.all().stream()
            .filter(recipe -> ruleSignatures.contains(signature(recipe))).count();
        assertEquals(0, overlap, "rule catalog and reviewed universal batch share recipe signatures");
    }

    private static String signature(UniversalProcessingRecipe recipe) {
        return recipe.itemInputs().stream()
            .map(input -> input.selector() + "x" + input.itemCount()).toList()
            + "|" + recipe.itemOutputs() + "|" + recipe.fluidInputs() + "|" + recipe.fluidOutputs()
            + "|" + recipe.durationTicks() + "|" + recipe.energy() + "|" + recipe.selector();
    }
}
