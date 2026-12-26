// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.machine.BasicProcessingConfig;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineEnergySides;
import org.gt6modern.core.machine.UniversalProcessingPlan;
import org.gt6modern.core.machine.UniversalProcessingPlanner;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.B02MagneticSeparatorRecipes;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.junit.jupiter.api.Test;

class B02MagneticSeparatorRecipesTest {
    private static final EnergyTypeId MU=EnergyTypeId.gt6Modern("mu");
    private static final RecipeId ID=RecipeId.gt6Modern("b02/magnetic_separator/source_0051/sluice_sand_tiny");

    @Test void tinySluiceSandRecipeAndFiveSourceMachineBindingsAreExact(){
        var recipes=B02MagneticSeparatorRecipes.all();
        assertEquals(1,recipes.size());
        var recipe=recipes.getFirst();var input=form("sluice_sand","dust_tiny",1);
        assertEquals(ID,recipe.id());
        assertEquals(StarterRecipeMaps.MAGNETIC_SEPARATOR,recipe.recipeMapId());
        assertEquals(0,recipe.selector());assertEquals(0,recipe.specialValue());
        assertEquals(List.of(new RecipeIngredient(new RecipeItemSelector.Item(input.itemId(),input.components()),1)),recipe.itemInputs());
        assertEquals(List.of(form("stone","dust_tiny",1),form("iron","dust_tiny",2),form("neodymium","dust_tiny",1),
            form("nickel","dust_tiny",1),form("cobalt","dust_tiny",1),form("manganese","dust_tiny",1)),recipe.itemOutputs());
        assertEquals(List.of(9640,72,72,72,72,72),recipe.outputChances());
        assertTrue(recipe.fluidInputs().isEmpty());assertTrue(recipe.fluidOutputs().isEmpty());
        assertEquals(16,recipe.durationTicks());assertEquals(new EnergyRequirement(MU,16),recipe.energy());
        assertEquals(new RecipeFlags(false,true,true),recipe.flags());
        var index=new UniversalRecipeIndex(recipes);
        var materials=List.of("steel_galvanized","aluminium","stainless_steel","chromium","titanium");
        long[] nominal={32,128,512,2048,8192};
        for(int i=0;i<nominal.length;i++){
            var entry=MachineCatalog.loadDefault().getByLegacyId(20301+i).getFirst();
            var config=BasicProcessingConfig.fromCatalog(entry);
            assertEquals("gt6modern:"+materials.get(i),entry.materialId());
            assertEquals("gt6modern:recipe_map/magneticseparator",entry.recipeMapId());
            assertEquals(StarterRecipeMaps.MAGNETIC_SEPARATOR,config.recipeMapId());
            assertEquals(MU,config.acceptedEnergyType());assertEquals(nominal[i]/2,config.minimumInputUnits());
            assertEquals(nominal[i],config.recommendedInputUnits());assertEquals(nominal[i]*2,config.maximumInputUnits());
            assertEquals(10000,config.efficiencyBasisPoints());assertEquals(1,config.parallelLimit());assertFalse(config.parallelDuration());
            assertEquals("SBIT_U",entry.energyAcceptedSides());
            int mask=MachineEnergySides.parseLegacyMask(entry.energyAcceptedSides());
            for(int facing=2;facing<6;facing++)for(int side=0;side<6;side++)
                assertEquals(side==1,MachineEnergySides.sideAllowed(mask,facing,side));
            assertTrue(index.containsInput(config.recipeMapId(),input));
            assertEquals(recipe,index.findMachineDriven(config.recipeMapId(),0,List.of(input),List.of(),config.maximumInputUnits()).orElseThrow().recipe());
            assertTrue(index.findMachineDriven(config.recipeMapId(),0,List.of(form("sluice_sand","dust_small",1)),List.of(),config.maximumInputUnits()).isEmpty());
            assertTrue(index.findMachineDriven(config.recipeMapId(),0,List.of(form("stone","dust_tiny",1)),List.of(),config.maximumInputUnits()).isEmpty());
            assertTrue(index.findMachineDriven(config.recipeMapId(),0,List.of(),List.of(),config.maximumInputUnits()).isEmpty());
            assertTrue(index.findMachineDriven(config.recipeMapId(),1,List.of(input),List.of(),config.maximumInputUnits()).isEmpty());
            assertTrue(index.findMachineDriven(config.recipeMapId(),0,List.of(input),List.of(),15).isEmpty());
        }
    }

    @Test void independentPerUnitSourceChancesPermitPartialIronAndAllMiss(){
        var recipe=B02MagneticSeparatorRecipes.all().getFirst();
        var all=plan(recipe,0,0,0,0,0,0,0);
        assertEquals(recipe.itemOutputs(),all.pendingItems());
        var none=plan(recipe,9999,9999,9999,9999,9999,9999,9999);
        assertTrue(none.pendingItems().isEmpty());
        // Iron's two units use separate draws. Both source thresholds are exclusive.
        var partial=plan(recipe,9999,71,72,9999,9999,9999,9999);
        assertEquals(List.of(form("iron","dust_tiny",1)),partial.pendingItems());
        var coexist=plan(recipe,9639,72,72,71,72,71,72);
        assertEquals(List.of(form("stone","dust_tiny",1),form("neodymium","dust_tiny",1),form("cobalt","dust_tiny",1)),coexist.pendingItems());
        var exactMiss=plan(recipe,9640,72,72,72,72,72,72);
        assertTrue(exactMiss.pendingItems().isEmpty());
    }

    private static UniversalProcessingPlan plan(UniversalProcessingRecipe recipe,int... rolls){
        var config=BasicProcessingConfig.fromCatalog(MachineCatalog.loadDefault().getByLegacyId(20301).getFirst());
        var next=new AtomicInteger();
        var plan=UniversalProcessingPlanner.planMachineDriven(config,recipe,List.of(form("sluice_sand","dust_tiny",1)),List.of(),
            1,bound->{assertEquals(10000,bound);return rolls[next.getAndIncrement()];}).orElseThrow();
        assertEquals(7,next.get());
        assertEquals(List.of(new RecipeItemAllocation(0,0,1)),plan.itemAllocations());
        assertEquals(16,plan.work().durationTicks());assertEquals(16,plan.work().energyUnitsPerTick());
        return plan;
    }

    private static RecipeItemStack form(String material,String form,int count){
        return CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(material),form,count).orElseThrow();
    }
}
