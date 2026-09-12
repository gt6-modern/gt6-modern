// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.IntUnaryOperator;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.recipe.FluidProcessingRecipe;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.gt6modern.core.recipe.RecipeItemInput;

/** Pure planner for basic-machine input, parallel, energy and buffered-output semantics. */
public final class BasicProcessingPlanner {
    private static final long PARALLEL_DURATION_MAX_TICKS = 600;

    private BasicProcessingPlanner() {
    }

    public static int maximumBatch(
        BasicProcessingConfig config,
        ProcessingRecipe recipe,
        List<MaterialFormStack> availableItems,
        List<FluidVolume> availableFluids
    ) {
        validateInputs(config, recipe, availableItems, availableFluids);
        long rate = recipe.energy().unitsPerTick();
        if (rate > 0 && !recipe.energy().energyType().equals(config.acceptedEnergyType())) {
            return 0;
        }
        if (!config.timeUnit() && rate > config.maximumInputUnits()) {
            return 0;
        }

        int maximum = config.parallelLimit();
        for (RecipeItemInput required : recipe.itemInputs()) {
            long available = availableItems.stream()
                .filter(stack -> stack.variant().equals(required.variant()))
                .mapToLong(MaterialFormStack::itemCount)
                .sum();
            if (required.isTemplate()) {
                if (available == 0) {
                    return 0;
                }
            } else {
                maximum = Math.min(maximum, safeBatchCount(available, required.itemCount()));
            }
        }
        for (FluidVolume required : recipe.fluidInputs()) {
            long available = availableFluids.stream()
                .filter(volume -> volume.fluidId().equals(required.fluidId()))
                .mapToLong(FluidVolume::amountMb)
                .sum();
            maximum = Math.min(maximum, safeBatchCount(available, required.amountMb()));
        }
        return constrainBatch(config, recipe.durationTicks(), rate, maximum);
    }

    public static int maximumBatch(
        BasicProcessingConfig config,
        FluidProcessingRecipe recipe,
        List<FluidVolume> availableFluids
    ) {
        validateInputs(config, recipe, availableFluids);
        long rate = recipe.requiredEnergy().unitsPerTick();
        if (rate > 0 && !recipe.requiredEnergy().energyType().equals(config.acceptedEnergyType())) {
            return 0;
        }
        if (!config.timeUnit() && rate > config.maximumInputUnits()) {
            return 0;
        }
        int maximum = config.parallelLimit();
        for (FluidVolume required : recipe.fluidInputs()) {
            long available = availableFluids.stream()
                .filter(volume -> volume.fluidId().equals(required.fluidId()))
                .mapToLong(FluidVolume::amountMb)
                .sum();
            maximum = Math.min(maximum, safeBatchCount(available, required.amountMb()));
        }
        return constrainBatch(config, recipe.durationTicks(), rate, maximum);
    }

    private static int constrainBatch(
        BasicProcessingConfig config,
        long durationTicks,
        long rate,
        int maximum
    ) {
        if (maximum == 0) return 0;
        if (!config.parallelDuration() && !config.timeUnit() && rate > 0 && maximum > 1) {
            long powered = Math.max(1, config.recommendedInputUnits() / rate);
            maximum = Math.min(maximum, Math.toIntExact(Math.min(Integer.MAX_VALUE, powered)));
        }
        if (config.parallelDuration() && rate > 0) {
            long workPerBatch = Math.multiplyExact(rate, durationTicks);
            long workLimit = Math.multiplyExact(
                config.maximumInputUnits(), PARALLEL_DURATION_MAX_TICKS
            );
            while (maximum > 1 && Math.multiplyExact(workPerBatch, maximum) > workLimit) {
                maximum--;
            }
        }
        return maximum;
    }

    public static BasicProcessingPlan plan(
        BasicProcessingConfig config,
        ProcessingRecipe recipe,
        List<MaterialFormStack> availableItems,
        List<FluidVolume> availableFluids,
        int batchCount,
        IntUnaryOperator chanceRoll
    ) {
        Objects.requireNonNull(chanceRoll, "chanceRoll");
        int maximum = maximumBatch(config, recipe, availableItems, availableFluids);
        if (batchCount <= 0 || batchCount > maximum) {
            throw new IllegalArgumentException(
                "Batch count " + batchCount + " exceeds available maximum " + maximum
            );
        }

        List<MaterialFormStack> consumedItems = recipe.itemInputs().stream()
            .filter(RecipeItemInput::isConsumed)
            .map(input -> new MaterialFormStack(
                input.variant(), Math.multiplyExact(input.itemCount(), batchCount)
            ))
            .toList();
        List<FluidVolume> consumedFluids = scaleFluids(recipe.fluidInputs(), batchCount);
        List<MaterialFormStack> pendingItems = rollItemOutputs(recipe, batchCount, chanceRoll);
        List<FluidVolume> pendingFluids = scaleFluids(recipe.fluidOutputs(), batchCount);

        long duration = config.parallelDuration()
            ? Math.multiplyExact(recipe.durationTicks(), batchCount)
            : recipe.durationTicks();
        duration = applyEfficiency(duration, config.efficiencyBasisPoints());
        long energyRate = recipe.energy().unitsPerTick();
        if (!config.parallelDuration()) {
            energyRate = Math.multiplyExact(energyRate, batchCount);
        }
        return new BasicProcessingPlan(
            recipe.id(),
            batchCount,
            consumedItems,
            consumedFluids,
            pendingItems,
            pendingFluids,
            duration,
            energyRate,
            recipe.flags().needsEmptyOutput()
        );
    }

    public static List<MaterialFormStack> potentialItemOutputs(
        ProcessingRecipe recipe,
        int batchCount
    ) {
        Objects.requireNonNull(recipe, "recipe");
        requireBatch(batchCount);
        return recipe.outputs().stream()
            .map(output -> new MaterialFormStack(
                output.variant(), Math.multiplyExact(output.itemCount(), batchCount)
            ))
            .toList();
    }

    public static BasicProcessingPlan plan(
        BasicProcessingConfig config,
        FluidProcessingRecipe recipe,
        List<FluidVolume> availableFluids,
        int batchCount
    ) {
        return plan(
            config, recipe, availableFluids, batchCount, roll -> ProcessingRecipe.FULL_CHANCE
        );
    }

    /** P12-F03: fluid plans may carry chance-bearing item outputs. */
    public static BasicProcessingPlan plan(
        BasicProcessingConfig config,
        FluidProcessingRecipe recipe,
        List<FluidVolume> availableFluids,
        int batchCount,
        IntUnaryOperator chanceRoll
    ) {
        Objects.requireNonNull(chanceRoll, "chanceRoll");
        int maximum = maximumBatch(config, recipe, availableFluids);
        if (batchCount <= 0 || batchCount > maximum) {
            throw new IllegalArgumentException(
                "Batch count " + batchCount + " exceeds available maximum " + maximum
            );
        }
        long duration = config.parallelDuration()
            ? Math.multiplyExact(recipe.durationTicks(), batchCount)
            : recipe.durationTicks();
        duration = applyEfficiency(duration, config.efficiencyBasisPoints());
        long energyRate = recipe.requiredEnergy().unitsPerTick();
        if (!config.parallelDuration()) {
            energyRate = Math.multiplyExact(energyRate, batchCount);
        }
        List<MaterialFormStack> pendingItems = new java.util.ArrayList<>();
        for (int index = 0; index < recipe.itemOutputs().size(); index++) {
            MaterialFormStack output = recipe.itemOutputs().get(index);
            int chance = recipe.itemOutputChanceBasisPoints(index);
            for (int unit = 0; unit < batchCount; unit++) {
                if (chanceRoll.applyAsInt(index) < chance) {
                    pendingItems.add(output);
                }
            }
        }
        return new BasicProcessingPlan(
            recipe.id(),
            batchCount,
            List.of(),
            scaleFluids(recipe.fluidInputs(), batchCount),
            List.copyOf(pendingItems),
            scaleFluids(recipe.fluidOutputs(), batchCount),
            duration,
            energyRate,
            false
        );
    }

    /** P12-F03: worst-case item outputs of a fluid recipe for capacity checks. */
    public static List<MaterialFormStack> potentialItemOutputs(
        FluidProcessingRecipe recipe,
        int batchCount
    ) {
        Objects.requireNonNull(recipe, "recipe");
        requireBatch(batchCount);
        return recipe.itemOutputs().stream()
            .map(output -> new MaterialFormStack(
                output.variant(), Math.multiplyExact(output.itemCount(), batchCount)
            ))
            .toList();
    }

    public static List<FluidVolume> potentialFluidOutputs(
        ProcessingRecipe recipe,
        int batchCount
    ) {
        Objects.requireNonNull(recipe, "recipe");
        requireBatch(batchCount);
        return scaleFluids(recipe.fluidOutputs(), batchCount);
    }

    public static List<FluidVolume> potentialFluidOutputs(
        FluidProcessingRecipe recipe,
        int batchCount
    ) {
        Objects.requireNonNull(recipe, "recipe");
        requireBatch(batchCount);
        return scaleFluids(recipe.fluidOutputs(), batchCount);
    }

    private static List<MaterialFormStack> rollItemOutputs(
        ProcessingRecipe recipe,
        int batchCount,
        IntUnaryOperator chanceRoll
    ) {
        List<MaterialFormStack> result = new ArrayList<>();
        for (int index = 0; index < recipe.outputs().size(); index++) {
            MaterialFormStack output = recipe.outputs().get(index);
            long units = Math.multiplyExact(output.itemCount(), batchCount);
            int chance = recipe.outputChanceBasisPoints(index);
            long hits = units;
            if (chance < ProcessingRecipe.FULL_CHANCE) {
                hits = 0;
                for (long unit = 0; unit < units; unit++) {
                    int roll = chanceRoll.applyAsInt(ProcessingRecipe.MAX_CHANCE_BASIS_POINTS);
                    if (roll < 0 || roll >= ProcessingRecipe.MAX_CHANCE_BASIS_POINTS) {
                        throw new IllegalArgumentException("Chance roll outside [0, 10000): " + roll);
                    }
                    if (roll < chance) {
                        hits++;
                    }
                }
            }
            if (hits > 0) {
                result.add(new MaterialFormStack(output.variant(), hits));
            }
        }
        return List.copyOf(result);
    }

    private static List<FluidVolume> scaleFluids(List<FluidVolume> fluids, int batchCount) {
        return fluids.stream()
            .map(volume -> volume.withAmount(Math.multiplyExact(volume.amountMb(), batchCount)))
            .toList();
    }

    private static long applyEfficiency(long duration, long efficiency) {
        long numerator = Math.multiplyExact(duration, BasicProcessingConfig.FULL_EFFICIENCY);
        return Math.floorDiv(Math.addExact(numerator, efficiency - 1), efficiency);
    }

    private static int safeBatchCount(long available, long required) {
        return Math.toIntExact(Math.min(Integer.MAX_VALUE, available / required));
    }

    private static void validateInputs(
        BasicProcessingConfig config,
        ProcessingRecipe recipe,
        List<MaterialFormStack> items,
        List<FluidVolume> fluids
    ) {
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(recipe, "recipe");
        Objects.requireNonNull(items, "availableItems");
        Objects.requireNonNull(fluids, "availableFluids");
        if (!recipe.recipeMapId().equals(config.recipeMapId())) {
            throw new IllegalArgumentException(
                "Recipe map " + recipe.recipeMapId() + " does not match " + config.recipeMapId()
            );
        }
        if (items.stream().anyMatch(Objects::isNull) || fluids.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Available inputs must not contain null");
        }
    }

    private static void validateInputs(
        BasicProcessingConfig config,
        FluidProcessingRecipe recipe,
        List<FluidVolume> fluids
    ) {
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(recipe, "recipe");
        Objects.requireNonNull(fluids, "availableFluids");
        if (!recipe.recipeMapId().equals(config.recipeMapId())) {
            throw new IllegalArgumentException(
                "Recipe map " + recipe.recipeMapId() + " does not match " + config.recipeMapId()
            );
        }
        if (fluids.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Available inputs must not contain null");
        }
    }

    private static void requireBatch(int batchCount) {
        if (batchCount <= 0) {
            throw new IllegalArgumentException("Batch count must be positive");
        }
    }
}
