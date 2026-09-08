// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.*;
import org.gt6modern.core.material.*;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class PrefixRecipeRuleFamilyTest {
    private static final long U=MaterialAmount.UNITS_PER_WHOLE;
    @Test void sourceOreRawNegativeAmountIsNotReplacedByItsTwoUnitWeight() {
        // Handlers166; OP133 setOreStats(2U) leaves mAmount=-1, while outputs total 5U/3.
        var rule=rule(List.of(form("ore_raw",-1,1)),
            List.of(form("crushed",U,1),form("crushed_tiny",U/9,6)),16,0,16,false,false,
            PrefixRecipeRule.Transform.PULVERIZING,List.of(),List.of());
        var recipe=expand(rule,"copper");
        assertEquals(27,recipe.durationTicks());
        assertEquals(List.of(1L,6L),recipe.itemOutputs().stream().map(RecipeItemStack::itemCount).toList());
    }
    @Test void forgingUsesThermalWeightCostAndHonorsExplicitDurationOverride() {
        // PrefixForging52 formula; Handlers820 normal96 and821 explicit simple-duration override.
        var input=List.of(form("ingot",U,1));
        var output=List.of(form("plate",U,1));
        assertEquals(148,expand(rule(input,output,96,0,0,false,false,PrefixRecipeRule.Transform.FORGING,
            List.of(),List.of()),"copper").durationTicks());
        assertEquals(64,expand(rule(input,output,16,64,0,false,false,PrefixRecipeRule.Transform.FORGING,
            List.of(),List.of()),"copper").durationTicks());
    }
    @Test void flatFluidBypassesQualityScalingWithoutChangingExplicitDuration() {
        // Prefix218; Steel MT1713 qual's LAST argument is quality2 (first is tool types).
        var in=List.of(new FluidVolume(FluidId.parse("gt6modern:steam"),25600));
        var out=List.of(new FluidVolume(FluidId.parse("gt6modern:distilled_water"),120));
        for(boolean flat:List.of(false,true)) {
            var recipe=expand(rule(List.of(form("dust_small",U/4,1)),List.of(form("gem_chipped",U/4,1)),
                0,800,0,flat,false,PrefixRecipeRule.Transform.IDENTITY,in,out),"steel");
            assertEquals(flat?25600:76800,recipe.fluidInputs().getFirst().amountMb());
            assertEquals(flat?120:360,recipe.fluidOutputs().getFirst().amountMb());
            assertEquals(800,recipe.durationTicks());
        }
    }
    @Test void pulverizedResidualChangesTargetButExplicitOutputsDoNotUseTargetAmountScaling() {
        // Handlers376 gem -> stick with pulverized remains; MT1565 ChargedCertusQuartz -> CertusQuartz.
        var rule=rule(List.of(form("gem",U,1)),List.of(form("stick",U/2,1)),16,0,64,false,true,
            PrefixRecipeRule.Transform.IDENTITY,List.of(),List.of());
        var recipe=expand(rule,"charged_certus_quartz");
        assertEquals(2,recipe.itemOutputs().size());
        assertEquals("\"gt6modern:charged_certus_quartz\"",recipe.itemOutputs().getFirst().components().get(materialKey()));
        assertEquals(NamespacedId.parse("gt6modern:form_dust_small"),recipe.itemOutputs().get(1).itemId());
        assertEquals(2,recipe.itemOutputs().get(1).itemCount());
        assertEquals("\"gt6modern:certus_quartz\"",recipe.itemOutputs().get(1).components().get(materialKey()));
    }
    private static UniversalProcessingRecipe expand(PrefixRecipeRule rule,String material) {
        return rule.expand(RuleMaterialProfiles.require(MaterialId.gt6Modern(material)),PrefixRecipeRuleFamilyTest::resolve,
            RuleMaterialProfiles::require).orElseThrow();
    }
    private static PrefixRecipeRule.FormAmount form(String path,long units,long count) {
        return new PrefixRecipeRule.FormAmount(path,units,count);
    }
    private static PrefixRecipeRule rule(List<PrefixRecipeRule.FormAmount> inputs,List<PrefixRecipeRule.FormAmount> outputs,
            long rate,long ticks,long multiplier,boolean flat,boolean residual,PrefixRecipeRule.Transform transform,
            List<FluidVolume> fluidsIn,List<FluidVolume> fluidsOut) {
        return new PrefixRecipeRule(RecipeId.gt6Modern("f08/family"),StarterRecipeMaps.MORTAR,inputs,outputs,List.of(),List.of(),
            null,fluidsIn,fluidsOut,ticks,multiplier,new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH,rate),flat,residual,
            transform,profile->true);
    }
    private static NamespacedId materialKey() {return NamespacedId.parse("gt6modern:material_id");}
    private static Optional<RecipeItemStack> resolve(MaterialId material,String form,long count) {
        var components=Map.of(materialKey(),"\""+material+"\"");
        return Optional.of(new RecipeItemStack(NamespacedId.parse("gt6modern:form_"+form),count,Set.of(),components,
            new RecipeComponentPatch(components,Set.of()),Optional.empty()));
    }
}
