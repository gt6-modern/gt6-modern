// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.*;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import java.util.stream.Stream;

class UniversalProcessingPlannerTest {
    private static final NamespacedId APPLE=NamespacedId.parse("minecraft:apple");
    private static final NamespacedId TAG=NamespacedId.parse("gt6modern:test_fruit");
    private static final FluidId WATER=FluidId.parse("gt6modern:distilled_water");
    private static final FluidId JUICE=FluidId.parse("gt6modern:apple_juice");
    private static final RecipeMapId MAP=RecipeMapId.gt6Modern("juicer");

    @Test void parallelBatchReturnsCompleteScaledSlotAllocationAndKeepsCatalyst() {
        var recipe=recipe(List.of(new RecipeIngredient(new RecipeItemSelector.Tag(TAG,Map.of()),1),
            new RecipeIngredient(new RecipeItemSelector.Item(APPLE,Map.of()),0)),10000);
        var items=List.of(stack(APPLE,1,Set.of(TAG)),stack(NamespacedId.parse("minecraft:carrot"),4,Set.of(TAG)));
        var fluids=List.of(new FluidVolume(WATER,100));
        assertEquals(2,UniversalProcessingPlanner.maximumBatch(config(false,10000),recipe,items,fluids));
        var plan=UniversalProcessingPlanner.plan(config(false,10000),recipe,items,fluids,2,bound->0).orElseThrow();
        assertEquals(List.of(new RecipeItemAllocation(0,1,2),new RecipeItemAllocation(1,0,0)),plan.itemAllocations());
        assertEquals(32,plan.work().energyUnitsPerTick());
        assertEquals(48,plan.work().durationTicks());
        assertEquals(100,plan.work().consumedFluidInputs().getFirst().amountMb());
    }

    @Test void perItemChanceRollsOnceAndPotentialOutputsRemainConservative() {
        // Recipe749-764 rolls each output item for each parallel process, not one whole-stack roll.
        var recipe=recipe(List.of(new RecipeIngredient(new RecipeItemSelector.Item(APPLE,Map.of()),1)),5000);
        var roll=new AtomicInteger();
        var plan=UniversalProcessingPlanner.plan(config(false,10000),recipe,List.of(stack(APPLE,2,Set.of())),
            List.of(new FluidVolume(WATER,100)),2,bound->roll.getAndIncrement()%2==0?0:9999).orElseThrow();
        assertEquals(4,roll.get());
        assertEquals(2,plan.pendingItems().getFirst().itemCount());
        assertEquals(4,UniversalProcessingPlanner.potentialItemOutputs(recipe,2).getFirst().itemCount());
        assertEquals(150,plan.work().pendingFluidOutputs().getFirst().amountMb());
        assertEquals(recipe.itemOutputs().getFirst().componentPatch(),plan.pendingItems().getFirst().componentPatch());
    }

    @Test void universalZeroChanceNormalizesToLegacyGuaranteedSemantics() {
        // Legacy ProcessingRecipe#outputChanceBasisPoints treats a stored 0 as an
        // unset chance (guaranteed output, see ProcessingRecipeTest
        // #unsetChanceBehavesAsGuaranteedLikeLegacy). The universal model must
        // share that semantic at construction, otherwise a converted recipe
        // silently produces nothing (issue #311).
        var recipe=recipe(List.of(new RecipeIngredient(new RecipeItemSelector.Item(APPLE,Map.of()),1)),0);
        assertEquals(List.of(10000),recipe.outputChances());
        var mixed=new UniversalProcessingRecipe(recipe.id(),MAP,recipe.itemInputs(),
            List.of(recipe.itemOutputs().getFirst(),
                stack(NamespacedId.parse("minecraft:clay_ball"),1,Set.of())),
            List.of(0,5000),recipe.fluidInputs(),recipe.fluidOutputs(),
            recipe.durationTicks(),recipe.energy(),recipe.specialValue(),recipe.flags());
        assertEquals(List.of(10000,5000),mixed.outputChances(),
            "only the unset 0 normalizes; explicit chances stay untouched");
    }

    @Test void normalizedZeroChanceOutputSurvivesAnAllMissRoll() {
        // Roll provider always returns 9999 (a guaranteed miss for any real roll):
        // a normalized unset 0-chance output must bypass the roll path entirely,
        // be produced in full and consume no roll, exactly like the legacy
        // unset-chance semantic. Before the #311 normalization this plan
        // produced nothing because roll < 0 was always false.
        var recipe=recipe(List.of(new RecipeIngredient(new RecipeItemSelector.Item(APPLE,Map.of()),1)),0);
        var rolls=new AtomicInteger();
        var plan=UniversalProcessingPlanner.plan(config(false,10000),recipe,
            List.of(stack(APPLE,2,Set.of())),List.of(new FluidVolume(WATER,100)),2,
            bound->{rolls.getAndIncrement();return 9999;}).orElseThrow();
        assertEquals(0,rolls.get(),"a guaranteed output must not consume any roll");
        assertEquals(4,plan.pendingItems().getFirst().itemCount());
    }

    @Test void parallelDurationEfficiencyAndInsufficientFluidAreNotBypassed() {
        var recipe=recipe(List.of(new RecipeIngredient(new RecipeItemSelector.Item(APPLE,Map.of()),1)),10000);
        var items=List.of(stack(APPLE,8,Set.of()));
        assertEquals(0,UniversalProcessingPlanner.maximumBatch(config(true,5000),recipe,items,List.of(new FluidVolume(WATER,49))));
        var plan=UniversalProcessingPlanner.plan(config(true,5000),recipe,items,List.of(new FluidVolume(WATER,200)),
            4,bound->0).orElseThrow();
        assertEquals(384,plan.work().durationTicks());
        assertEquals(16,plan.work().energyUnitsPerTick());
    }

    @ParameterizedTest
    @MethodSource("specializedProfiles")
    void genericPlannerCannotExecuteStartupOrProductionEnergyRecipesForFree(
            RecipeEnergyProfile profile, long specialValue) {
        var ordinary = recipe(List.of(new RecipeIngredient(
            new RecipeItemSelector.Item(APPLE, Map.of()), 1)), 10000);
        var fusion = new UniversalProcessingRecipe(ordinary.id(), MAP, ordinary.itemInputs(),
            ordinary.itemOutputs(), ordinary.outputChances(), ordinary.fluidInputs(),
            ordinary.fluidOutputs(), ordinary.durationTicks(),
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0), specialValue,
            ordinary.flags(), ordinary.selector(), profile);
        var items = List.of(stack(APPLE, 1, Set.of()));
        var fluids = List.of(new FluidVolume(WATER, 50));
        assertEquals(0, UniversalProcessingPlanner.maximumBatch(
            config(false, 10000), fusion, items, fluids));
        assertTrue(UniversalProcessingPlanner.plan(
            config(false, 10000), fusion, items, fluids, 1, bound -> 0).isEmpty());
        assertEquals(0, UniversalProcessingPlanner.maximumBatchMachineDriven(
            config(false, 10000), fusion, items, fluids));
        assertTrue(UniversalProcessingPlanner.planMachineDriven(
            config(false, 10000), fusion, items, fluids, 1, bound -> 0).isEmpty());
    }

    private static Stream<Arguments> specializedProfiles() {
        var production = new RecipeEnergyProfile.Production(
            StarterEnergyTypes.ELECTRICITY, 8192);
        return Stream.of(
            Arguments.of(new RecipeEnergyProfile(Optional.empty(), true), 1024L),
            Arguments.of(new RecipeEnergyProfile(Optional.of(production), false), 0L),
            Arguments.of(new RecipeEnergyProfile(Optional.of(production), true), 1024L));
    }

    private static BasicProcessingConfig config(boolean duration,long efficiency) {
        return new BasicProcessingConfig(MAP,StarterEnergyTypes.KINETIC_PUSH,16,32,64,efficiency,4,duration,false);
    }
    private static UniversalProcessingRecipe recipe(List<RecipeIngredient> inputs,int chance) {
        return new UniversalProcessingRecipe(RecipeId.gt6Modern("f08/universal_planner"),MAP,inputs,
            List.of(stack(NamespacedId.parse("minecraft:paper"),2,Set.of())),List.of(chance),
            List.of(new FluidVolume(WATER,50)),List.of(new FluidVolume(JUICE,75)),48,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH,16),0,new RecipeFlags(false,true,true));
    }
    private static RecipeItemStack stack(NamespacedId id,long count,Set<NamespacedId> tags) {
        return new RecipeItemStack(id,count,tags,Map.of(),new RecipeComponentPatch(Map.of(),Set.of()),Optional.empty());
    }
}
