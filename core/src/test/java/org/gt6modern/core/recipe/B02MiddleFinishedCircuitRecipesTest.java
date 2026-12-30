// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.*;
import static org.gt6modern.core.recipe.B02AdvancedManufacturingRecipesTest.*;

import java.util.List;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.rule.B02AdvancedManufacturingRecipes;
import org.junit.jupiter.api.Test;

class B02MiddleFinishedCircuitRecipesTest {
    @Test void exactFiveFiniteTypedSourceRecipes() {
        var parts = at(613);
        assertShape(613, 30104, 16, true, null, List.of(1L,1L,1L));
        assertEquals(List.of("gt6modern:gold/wire_fine", "gt6modern:signalum/wire_fine",
            "gt6modern:redstone_alloy/plate_gem_tiny"), parts.itemInputs().stream().map(i -> {
                var selector=(RecipeItemSelector.CatalogMaterial)i.selector();
                return selector.materialId()+"/"+selector.formPath();
            }).toList());
        assertShape(689,30204,64,true,null,List.of(1L,4L));
        assertItems(at(689),30006,30104);
        assertShape(730,30303,64,false,"molten_tin",List.of(1L));
        assertShape(731,30304,64,false,"molten_soldering_alloy",List.of(1L));
        assertShape(736,30305,64,false,"molten_tin",List.of(1L));
        assertItems(at(730),30204); assertItems(at(731),30204); assertItems(at(736),30206);
        var newLines=Set.of(613,689,730,731,736);
        assertEquals(5,B02AdvancedManufacturingRecipes.all().stream().filter(r -> newLines.contains(
            Integer.parseInt(r.id().value().path().split("/")[2].substring(7)))).count());
    }

    @Test void lawfulInputsAndIndependentShortAndWrongFormsRetainExactOutcomes() {
        for(int line:List.of(613,689,730,731,736,616,691,737)){
            var recipe=at(line);
            var inputs=recipe.itemInputs().stream().map(B02AdvancedManufacturingRecipesTest::physical).toList();
            var match=UniversalRecipeMatcher.match(recipe,inputs,recipe.fluidInputs()).orElseThrow();
            assertEquals(recipe.itemInputs().stream().mapToLong(RecipeIngredient::itemCount).sum(),
                match.itemAllocations().stream().mapToLong(RecipeItemAllocation::consumedCount).sum());
            assertEquals(recipe.fluidInputs(),match.consumedFluids());
            if(!recipe.fluidInputs().isEmpty()){
                var fluid=recipe.fluidInputs().getFirst();
                assertTrue(UniversalRecipeMatcher.match(recipe,inputs,List.of(new FluidVolume(fluid.fluidId(),71))).isEmpty());
                assertTrue(UniversalRecipeMatcher.match(recipe,inputs,List.of(new FluidVolume(FluidId.gt6Modern(
                    fluid.fluidId().equals(FluidId.gt6Modern("molten_tin"))?"molten_soldering_alloy":"molten_tin"),72))).isEmpty());
                // A different lawful source may match the opposite fluid; do not call that globally invalid.
            } else if(line==689||line==691){
                assertTrue(UniversalRecipeMatcher.match(recipe,List.of(inputs.getFirst(),item(
                    "gt6modern:standalone_multi_item_technological_"+(line==689?30104:30106),3)),List.of()).isEmpty());
            } else {
                assertTrue(UniversalRecipeMatcher.match(recipe,List.of(inputs.get(0),inputs.get(1),
                    item("minecraft:stick",1)),List.of()).isEmpty());
            }
        }
    }

    @Test void sameBoardWithOtherLawfulFluidSelectsItsOwnSource() {
        var index=new UniversalRecipeIndex(B02AdvancedManufacturingRecipes.all());
        for(int line:List.of(730,731,736,737)){
            var recipe=at(line);
            var actual=recipe.itemInputs().stream().map(B02AdvancedManufacturingRecipesTest::physical).toList();
            assertEquals(recipe.id(),index.findMachineDriven(StarterRecipeMaps.BATH,0,actual,recipe.fluidInputs(),0)
                .orElseThrow().recipe().id());
        }
    }

    private static void assertShape(int line,int output,int duration,boolean press,String fluid,List<Long> counts){
        var r=at(line);
        assertEquals(press?StarterRecipeMaps.PRESS:StarterRecipeMaps.BATH,r.recipeMapId());
        assertEquals(new EnergyRequirement(press?StarterEnergyTypes.KINETIC_PUSH:StarterEnergyTypes.ELECTRICITY,
            press?16:0),r.energy());
        assertEquals(duration,r.durationTicks()); assertEquals(0,r.selector()); assertEquals(0,r.specialValue());
        assertEquals(new RecipeFlags(false,true,true),r.flags());
        assertEquals(counts,r.itemInputs().stream().map(RecipeIngredient::itemCount).toList());
        assertEquals(1,r.itemOutputs().size()); assertEquals(1,r.itemOutputs().getFirst().itemCount());
        assertEquals("gt6modern:standalone_multi_item_technological_"+output,r.itemOutputs().getFirst().itemId().toString());
        assertEquals(List.of(10000),r.outputChances()); assertTrue(r.fluidOutputs().isEmpty());
        assertEquals(fluid==null?List.of():List.of(new FluidVolume(FluidId.gt6Modern(fluid),72)),r.fluidInputs());
    }

    private static void assertItems(UniversalProcessingRecipe r,int... ids){
        assertEquals(ids.length,r.itemInputs().size());
        for(int i=0;i<ids.length;i++)assertEquals("gt6modern:standalone_multi_item_technological_"+ids[i],
            ((RecipeItemSelector.Item)r.itemInputs().get(i).selector()).itemId().toString());
    }
}
