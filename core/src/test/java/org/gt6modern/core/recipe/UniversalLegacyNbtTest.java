// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Optional;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class UniversalLegacyNbtTest {
    private static final NamespacedId ITEM=NamespacedId.parse("minecraft:stone");
    private static final NamespacedId NBT=NamespacedId.parse("minecraft:custom_data");
    private static final NamespacedId MATERIAL=NamespacedId.parse("gt6modern:material_id");

    // Recipe.java780 + ST.java94: a present old compound is whole equality, never a subset.
    @Test void exactLegacyCompoundRejectsAdditionalKeysButNoConstraintIgnoresThem() {
        var constrained=new RecipeItemSelector.Item(ITEM,Map.of(),Optional.of("{\"x\":1}"));
        assertTrue(constrained.matches(stack(Map.of(NBT,"{\"x\":1}")),false));
        assertFalse(constrained.matches(stack(Map.of(NBT,"{\"x\":1,\"y\":2}")),false));
        assertTrue(new RecipeItemSelector.Item(ITEM,Map.of()).matches(stack(Map.of(NBT,"{\"x\":1,\"y\":2}")),false));
    }
    @Test void sourceIgnoreFlagSkipsOnlyLegacyCompoundAndNeverMaterialIdentity() {
        var identity=Map.of(MATERIAL,"\"gt6modern:copper\"");
        var input=new RecipeItemSelector.Item(ITEM,identity,Optional.of("{\"x\":1}"));
        var actual=stack(Map.of(MATERIAL,"\"gt6modern:copper\"",NBT,"{\"x\":2}"));
        assertTrue(UniversalRecipeMatcher.match(recipe(input,false),List.of(actual),List.of()).isEmpty());
        assertTrue(UniversalRecipeMatcher.match(recipe(input,true),List.of(actual),List.of()).isPresent());
        assertTrue(UniversalRecipeMatcher.match(recipe(input,true),List.of(stack(
            Map.of(MATERIAL,"\"gt6modern:tin\"",NBT,"{\"x\":2}"))),List.of()).isEmpty());
    }
    @Test void explicitlyPresentEmptyLegacyCompoundIsNotAnAbsentCompound() {
        var input=new RecipeItemSelector.Tag(NamespacedId.parse("gt6modern:test"),Map.of(),Optional.of("{}"));
        assertTrue(input.matches(stack(Map.of(NBT,"{}")),false));
        assertFalse(input.matches(stack(Map.of()),false));
        assertTrue(input.matches(stack(Map.of()),true));
    }
    private static RecipeItemStack stack(Map<NamespacedId,String> components) {
        return new RecipeItemStack(ITEM,1,Set.of(NamespacedId.parse("gt6modern:test")),components,
            new RecipeComponentPatch(components,Set.of()),Optional.empty());
    }
    private static UniversalProcessingRecipe recipe(RecipeItemSelector input,boolean ignore) {
        return new UniversalProcessingRecipe(RecipeId.gt6Modern("f08/nbt"),StarterRecipeMaps.MORTAR,
            List.of(new RecipeIngredient(input,1)),List.of(stack(Map.of())),null,List.of(),List.of(),16,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH,16),0,new RecipeFlags(false,ignore,true));
    }
}
