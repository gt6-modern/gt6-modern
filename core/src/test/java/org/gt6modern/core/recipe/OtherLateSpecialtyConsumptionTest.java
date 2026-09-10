// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.OtherLateSpecialtyRuleDefinitions;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.junit.jupiter.api.Test;

class OtherLateSpecialtyConsumptionTest {
    private static final List<Integer> CRYSTALLISATION = List.of(683, 684, 685, 686, 687, 688, 689, 690,
        692, 693, 695, 696, 697, 698, 699, 700, 701, 702, 703, 704, 705, 706);

    @Test
    void allLateFamiliesRetainTheirSourceExpansionAndRecipeMaps() {
        var recipes = OtherLateSpecialtyRuleDefinitions.all();
        var fluids = CompleteFluidCatalog.loadDefault();
        long gases = List.of("helium", "neon", "argon", "krypton", "xenon", "radon").stream()
            .filter(name -> fluids.resolveLegacyName(name).isPresent()).count();
        long waterDyes = fluids.entries().stream()
            .filter(entry -> entry.id().value().path().startsWith("dye_watermixed_")).count();
        long flowerDyes = fluids.entries().stream()
            .filter(entry -> entry.id().value().path().startsWith("dye_flower_")).count();
        long steel = RuleMaterialProfiles.members("Steel").stream()
            .filter(profile -> CatalogRecipeFormResolver.resolve(profile.materialId(), "wire_fine", 4).isPresent()).count();
        long expected = waterDyes + flowerDyes + gases * CRYSTALLISATION.size() + 16 + steel + 10;
        assertEquals(expected, recipes.size());

        assertEquals(waterDyes, atLine(recipes, 673));
        assertEquals(flowerDyes, atLine(recipes, 674));
        for (int line : CRYSTALLISATION) assertEquals(gases, atLine(recipes, line), "source line " + line);
        assertEquals(16, atLine(recipes, 767));
        assertEquals(steel, atLine(recipes, 773));
        for (int line : List.of(638, 677, 678, 680, 768, 769, 770, 771, 913, 930)) {
            assertEquals(1, atLine(recipes, line), "fixed source line " + line);
        }

        var fishOil = atSourceLine(recipes, 677);
        assertEquals("gt6modern:fish_oil", fishOil.fluidInputs().getFirst().fluidId().toString());
        assertEquals(125, fishOil.fluidInputs().getFirst().amountMb());
        assertEquals("gt6modern:mercury", fishOil.fluidOutputs().getFirst().fluidId().toString());
        assertEquals(1, fishOil.fluidOutputs().getFirst().amountMb());
        var whaleOil = atSourceLine(recipes, 678);
        assertEquals("gt6modern:whale_oil", whaleOil.fluidInputs().getFirst().fluidId().toString());
        assertEquals(125, whaleOil.fluidInputs().getFirst().amountMb());
        assertEquals("gt6modern:mercury", whaleOil.fluidOutputs().getFirst().fluidId().toString());
        assertEquals(1, whaleOil.fluidOutputs().getFirst().amountMb());

        var maps = recipes.stream().map(UniversalProcessingRecipe::recipeMapId).collect(Collectors.toSet());
        assertTrue(maps.containsAll(Set.of(StarterRecipeMaps.LIGHTNING, StarterRecipeMaps.DRYING,
            StarterRecipeMaps.CENTRIFUGE, StarterRecipeMaps.COAGULATOR,
            StarterRecipeMaps.CRYSTALLISATION_CRUCIBLE, StarterRecipeMaps.LOOM)));
    }

    private static long atLine(List<UniversalProcessingRecipe> recipes, int line) {
        String marker = "source_%04d".formatted(line);
        return recipes.stream().filter(recipe -> recipe.id().toString().contains(marker)).count();
    }

    private static UniversalProcessingRecipe atSourceLine(List<UniversalProcessingRecipe> recipes, int line) {
        String marker = "source_%04d".formatted(line);
        return recipes.stream().filter(recipe -> recipe.id().toString().contains(marker)).findFirst().orElseThrow();
    }
}
