// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.List;
import java.util.Optional;
import java.util.function.IntUnaryOperator;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.UniversalRecipeMatcher;
import org.gt6modern.core.recipe.UniversalRecipeMatch;

/** Pure universal counterpart of the existing basic-machine batch planner. */
public final class UniversalProcessingPlanner {
    private UniversalProcessingPlanner() {}
    public static int maximumBatchMachineDriven(BasicProcessingConfig config, UniversalProcessingRecipe recipe,
            List<RecipeItemStack> items, List<FluidVolume> fluids) {
        return maximumBatch(config,forMachine(config,recipe),items,fluids);
    }
    public static Optional<UniversalProcessingPlan> planMachineDriven(BasicProcessingConfig config,
            UniversalProcessingRecipe recipe, List<RecipeItemStack> items, List<FluidVolume> fluids,
            int batchCount, IntUnaryOperator chanceRoll) {
        return plan(config,forMachine(config,recipe),items,fluids,batchCount,chanceRoll);
    }
    private static UniversalProcessingRecipe forMachine(BasicProcessingConfig config, UniversalProcessingRecipe recipe) {
        // The source map has numeric work; this ephemeral planning view is not another registration.
        return new UniversalProcessingRecipe(recipe.id(),recipe.recipeMapId(),recipe.itemInputs(),recipe.itemOutputs(),
            recipe.outputChances(),recipe.fluidInputs(),recipe.fluidOutputs(),recipe.durationTicks(),
            new org.gt6modern.core.recipe.EnergyRequirement(config.acceptedEnergyType(),recipe.energy().unitsPerTick()),
            recipe.specialValue(),recipe.flags(),recipe.selector(),recipe.energyProfile());
    }
    public static int maximumBatch(BasicProcessingConfig config, UniversalProcessingRecipe recipe,
            List<RecipeItemStack> items, List<FluidVolume> fluids) {
        java.util.Objects.requireNonNull(config);
        java.util.Objects.requireNonNull(recipe);
        java.util.Objects.requireNonNull(items);
        java.util.Objects.requireNonNull(fluids);
        if (!config.recipeMapId().equals(recipe.recipeMapId())) throw new IllegalArgumentException("Wrong recipe map");
        if (!recipe.energyProfile().isStandard()) return 0;
        long rate=recipe.energy().unitsPerTick();
        if (rate>0 && !recipe.energy().energyType().equals(config.acceptedEnergyType())) return 0;
        if (!config.timeUnit() && rate>config.maximumInputUnits()) return 0;
        int upper=BasicProcessingPlanner.constrainBatch(config,recipe.durationTicks(),rate,config.parallelLimit());
        int low=0,high=upper;
        while(low<high) {
            int candidate=low+(high-low)/2+1;
            if (matchBatch(recipe,items,fluids,candidate).isPresent()) low=candidate;
            else high=candidate-1;
        }
        return low;
    }
    public static Optional<UniversalProcessingPlan> plan(BasicProcessingConfig config,
            UniversalProcessingRecipe recipe, List<RecipeItemStack> items, List<FluidVolume> fluids,
            int batchCount, IntUnaryOperator chanceRoll) {
        java.util.Objects.requireNonNull(chanceRoll);
        if(batchCount<=0) throw new IllegalArgumentException("Nonpositive batch");
        if(batchCount>maximumBatch(config,recipe,items,fluids)) return Optional.empty();
        var allocation=matchBatch(recipe,items,fluids,batchCount).orElseThrow();
        var pending=new java.util.ArrayList<RecipeItemStack>();
        for(int index=0;index<recipe.itemOutputs().size();index++) {
            var output=recipe.itemOutputs().get(index);
            long units=Math.multiplyExact(output.itemCount(),batchCount);
            int chance=recipe.outputChances().get(index);
            long hits=units;
            if(chance<10000) {
                hits=0;
                for(long item=0;item<units;item++) {
                    int roll=chanceRoll.applyAsInt(10000);
                    if(roll<0||roll>=10000) throw new IllegalArgumentException("Chance roll outside [0,10000)");
                    if(roll<chance) hits++;
                }
            }
            if(hits>0) pending.add(withCount(output,hits));
        }
        long ticks=config.parallelDuration()?Math.multiplyExact(recipe.durationTicks(),batchCount):recipe.durationTicks();
        ticks=BasicProcessingPlanner.applyEfficiency(ticks,config.efficiencyBasisPoints());
        long rate=config.parallelDuration()?recipe.energy().unitsPerTick():Math.multiplyExact(recipe.energy().unitsPerTick(),batchCount);
        var work=new BasicProcessingPlan(recipe.id(),batchCount,List.of(),allocation.consumedFluids(),List.of(),
            scaleFluids(recipe.fluidOutputs(),batchCount),ticks,rate,recipe.flags().needsEmptyOutput());
        return Optional.of(new UniversalProcessingPlan(work,allocation.itemAllocations(),pending));
    }
    public static List<RecipeItemStack> potentialItemOutputs(UniversalProcessingRecipe recipe,
            int batchCount) {
        if(batchCount<=0) throw new IllegalArgumentException("Nonpositive batch");
        return recipe.itemOutputs().stream().map(output->withCount(output,Math.multiplyExact(output.itemCount(),batchCount))).toList();
    }
    public static Optional<UniversalRecipeMatch> matchBatch(UniversalProcessingRecipe recipe,
            List<RecipeItemStack> items,List<FluidVolume> fluids,int batch) {
        if(batch<=0) throw new IllegalArgumentException("Nonpositive batch");
        var scaledInputs=recipe.itemInputs().stream().map(input->new RecipeIngredient(input.selector(),
            Math.multiplyExact(input.itemCount(),batch),input.returnContainer())).toList();
        var scaled=new UniversalProcessingRecipe(recipe.id(),recipe.recipeMapId(),scaledInputs,recipe.itemOutputs(),
            recipe.outputChances(),scaleFluids(recipe.fluidInputs(),batch),recipe.fluidOutputs(),recipe.durationTicks(),
            recipe.energy(),recipe.specialValue(),recipe.flags(),recipe.selector(),recipe.energyProfile());
        return UniversalRecipeMatcher.match(scaled,items,fluids);
    }
    private static List<FluidVolume> scaleFluids(List<FluidVolume> fluids,int batch) {
        return fluids.stream().map(fluid->new FluidVolume(fluid.fluidId(),Math.multiplyExact(fluid.amountMb(),batch))).toList();
    }
    private static RecipeItemStack withCount(RecipeItemStack stack,long count) {
        return new RecipeItemStack(stack.itemId(),count,stack.tags(),stack.components(),stack.componentPatch(),stack.materialForm());
    }
}
