// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class MachineDrivenRecipeQueryTest {
    @Test void mapDrivenLookupPreservesSelectorRateInputsAndExplicitFamilyLookup() {
        var mixer=RecipeMapId.gt6Modern("mixer");
        var input=stack("minecraft:stick");
        var recipe=new UniversalProcessingRecipe(RecipeId.gt6Modern("f08/machine_driven_fixture"),mixer,
            List.of(new RecipeIngredient(new RecipeItemSelector.Item(input.itemId(),Map.of()),1)),
            List.of(stack("minecraft:paper")),List.of(10000),List.of(),List.of(),16,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION,16),0,RecipeFlags.LEGACY_DEFAULTS,2);
        var index=new UniversalRecipeIndex(List.of(recipe));
        assertEquals(recipe.id(),index.findMachineDriven(mixer,2,List.of(input),List.of(),16).orElseThrow().recipe().id());
        assertTrue(index.findMachineDriven(mixer,2,List.of(input),List.of(),15).isEmpty());
        assertTrue(index.findMachineDriven(mixer,1,List.of(input),List.of(),16).isEmpty());
        assertTrue(index.findMachineDriven(RecipeMapId.gt6Modern("press"),2,List.of(input),List.of(),16).isEmpty());
        assertTrue(index.findMachineDriven(mixer,2,List.of(stack("minecraft:apple")),List.of(),16).isEmpty());
        assertTrue(index.find(mixer,2,List.of(input),List.of(),StarterEnergyTypes.ELECTRICITY,16).isEmpty());
    }
    private static RecipeItemStack stack(String id) {
        return new RecipeItemStack(NamespacedId.parse(id),1,Set.of(),Map.of(),RecipeComponentPatch.EMPTY,Optional.empty());
    }
}
