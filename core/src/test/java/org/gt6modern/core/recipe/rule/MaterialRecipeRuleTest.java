// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.*;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class MaterialRecipeRuleTest {
    private static final MaterialId WOOD = MaterialId.gt6Modern("wood");
    private static final MaterialId TREATED = MaterialId.gt6Modern("wood_treated");
    private static final FluidId OIL = FluidId.parse("gt6modern:seed_oil");

    @Test void samePrefixMaterialConversionScalesByUnitsWithoutToolQuality() {
        // Handlers661: wood -> treated wood, 100 mB oil/U, 144 ticks/U.
        // HandlerMaterial140-147 rounds input up, output down and work up independently.
        var form = CompleteContentCatalog.loadDefault().form("dust_tiny").orElseThrow();
        var rule = rule(List.of(), List.of(new FluidVolume(OIL, 100)));
        var recipe = rule.expand(form, MaterialRecipeRuleTest::resolve).orElseThrow();
        assertEquals(16, recipe.durationTicks());
        assertEquals(12, recipe.fluidInputs().getFirst().amountMb());
        // Output-side rounding is a method-contract fixture, not an extra source registration.
        assertEquals(11, recipe.fluidOutputs().getFirst().amountMb());
        assertEquals(resolve(TREATED, "dust_tiny", 1).orElseThrow(), recipe.itemOutputs().getFirst());
        assertTrue(UniversalRecipeMatcher.match(recipe, List.of(resolve(WOOD,"dust_tiny",1).orElseThrow()),
            List.of(new FluidVolume(OIL,12))).isPresent());
    }

    @Test void positiveAmountAvailabilityAndAdditionalPhysicalSlotRemainRequired() {
        var catalyst = new RecipeIngredient(new RecipeItemSelector.Item(NamespacedId.parse("minecraft:stick"),Map.of()),0);
        var rule = rule(List.of(catalyst), List.of());
        var form = CompleteContentCatalog.loadDefault().form("dust_tiny").orElseThrow();
        var recipe = rule.expand(form,MaterialRecipeRuleTest::resolve).orElseThrow();
        assertEquals(2,recipe.itemInputs().size());
        assertTrue(UniversalRecipeMatcher.match(recipe,List.of(resolve(WOOD,"dust_tiny",1).orElseThrow()),
            List.of(new FluidVolume(OIL,12))).isEmpty());
        assertTrue(rule.expand(form,(material,path,count)->material.equals(TREATED)?Optional.empty():resolve(material,path,count)).isEmpty());
        assertTrue(rule.expand(CompleteContentCatalog.loadDefault().form("ore_raw").orElseThrow(),MaterialRecipeRuleTest::resolve).isEmpty());
    }

    private static MaterialRecipeRule rule(List<RecipeIngredient> extra,List<FluidVolume> outputs) {
        return new MaterialRecipeRule(RecipeId.gt6Modern("f08/wood_treatment"),RecipeMapId.gt6Modern("bath"),
            WOOD,TREATED,extra,List.of(new FluidVolume(OIL,100)),outputs,144,
            new EnergyRequirement(StarterEnergyTypes.HEAT,0),form->true);
    }

    private static Optional<RecipeItemStack> resolve(MaterialId material,String form,long count) {
        var components=Map.of(NamespacedId.parse("gt6modern:material_id"),"\""+material+"\"");
        return Optional.of(new RecipeItemStack(NamespacedId.parse("gt6modern:form_"+form),count,Set.of(),components,
            new RecipeComponentPatch(components,Set.of()),Optional.empty()));
    }
}
