// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Optional;
import org.gt6modern.core.material.*;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class PrefixRecipeRuleTest {
    private static final MaterialId COPPER = MaterialId.gt6Modern("copper");
    // Loader_Recipes_Handlers.java175 and OP.java165: two independent ingot slots, 2 U output.
    @Test void duplicatePrefixInputsRemainTwoPhysicalSlotsAndUseTotalUnitsForWork() {
        var ingot = form("ingot", 1, 1, 1);
        var rule = rule("anvil", List.of(ingot, ingot), List.of(form("ingot_double", 2, 1, 1)), List.of(), null);
        var recipe = rule.expand(RuleMaterialProfiles.require(COPPER), PrefixRecipeRuleTest::resolve,
            RuleMaterialProfiles::require).orElseThrow();
        assertEquals(2, recipe.itemInputs().size());
        assertEquals(128, recipe.durationTicks());
        assertTrue(UniversalRecipeMatcher.match(recipe, List.of(resolve(COPPER,"ingot",2).orElseThrow()), List.of()).isEmpty());
        assertTrue(UniversalRecipeMatcher.match(recipe, List.of(resolve(COPPER,"ingot",1).orElseThrow(),
            resolve(COPPER,"ingot",1).orElseThrow()), List.of()).isPresent());
    }
    // Handlers213: explicit foil2 + scrap4, not a pulverized material remainder.
    @Test void bendSmallRetainsEmptySlotExplicitScrapChanceAndUnavailableFormRejection() {
        var rule = rule("anvil_bend_small", List.of(form("plate",1,1,1)),
            List.of(form("foil",1,4,2), form("scrap",1,9,4)),
            List.of(new RecipeIngredient(new RecipeItemSelector.EmptySlot(),0)), List.of(10000,9000));
        var recipe = rule.expand(RuleMaterialProfiles.require(COPPER), PrefixRecipeRuleTest::resolve,
            RuleMaterialProfiles::require).orElseThrow();
        assertEquals(64, recipe.durationTicks());
        assertEquals(List.of(2L,4L),recipe.itemOutputs().stream().map(RecipeItemStack::itemCount).toList());
        assertEquals(List.of(10000,9000),recipe.outputChances());
        assertTrue(UniversalRecipeMatcher.match(recipe,List.of(resolve(COPPER,"plate",1).orElseThrow(),
            RecipeItemStack.emptySlot()),List.of()).isPresent());
        assertTrue(rule.expand(RuleMaterialProfiles.require(COPPER), (material,form,count)->Optional.empty(),
            RuleMaterialProfiles::require).isEmpty());
    }
    private static PrefixRecipeRule.FormAmount form(String path,long numerator,long denominator,long count) {
        return new PrefixRecipeRule.FormAmount(path,MaterialAmount.ofWholeFraction(numerator,denominator),count);
    }
    private static PrefixRecipeRule rule(String map,List<PrefixRecipeRule.FormAmount> inputs,
            List<PrefixRecipeRule.FormAmount> outputs,List<RecipeIngredient> extra,List<Integer> chances) {
        return new PrefixRecipeRule(RecipeId.gt6Modern("f08/"+map),RecipeMapId.gt6Modern(map),inputs,outputs,extra,
            List.of(),chances,List.of(),List.of(),0,64,new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH,64),
            false,false,PrefixRecipeRule.Transform.IDENTITY,profile->profile.hasProperty("SMITHABLE"));
    }
    private static Optional<RecipeItemStack> resolve(MaterialId material,String form,long count) {
        var components=Map.of(NamespacedId.parse("gt6modern:material_id"),"\""+material+"\"");
        return Optional.of(new RecipeItemStack(NamespacedId.parse("gt6modern:form_"+form),count,Set.of(),components,
            new RecipeComponentPatch(components,Set.of()),Optional.empty()));
    }
}
