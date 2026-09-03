// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.FluidProcessingRecipe;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeItemInput;
import org.gt6modern.core.recipe.StarterProcessingRecipes;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.junit.jupiter.api.Test;

class BasicProcessingPlannerTest {
    private static final MaterialFormStack COPPER = StarterProcessingRecipes.COPPER_ORE.input();
    private static final MaterialFormStack IRON = StarterProcessingRecipes.IRON_ORE.input();
    private static final MaterialFormStack TIN = StarterProcessingRecipes.TIN_ORE.input();
    private static final MaterialFormStack COPPER_OUTPUT =
        StarterProcessingRecipes.COPPER_ORE.outputs().getFirst();
    private static final MaterialFormStack IRON_OUTPUT =
        StarterProcessingRecipes.IRON_ORE.outputs().getFirst();

    @Test
    void maximumBatchHonorsAllConsumedInputsTemplateFluidAndNormalPower() {
        ProcessingRecipe recipe = generalizedRecipe(128, 16);
        BasicProcessingConfig config = config(4, false, 10_000, 32, 64);
        List<MaterialFormStack> items = List.of(
            stack(COPPER, 8), stack(IRON, 3), stack(TIN, 1)
        );

        assertEquals(2, BasicProcessingPlanner.maximumBatch(
            config, recipe, items, List.of(new FluidVolume(StarterFluids.STEAM, 2_000))
        ));
        assertEquals(0, BasicProcessingPlanner.maximumBatch(
            config, recipe, List.of(stack(COPPER, 8), stack(IRON, 3)),
            List.of(new FluidVolume(StarterFluids.STEAM, 2_000))
        ), "template input must be present even though it is not consumed");
    }

    @Test
    void normalParallelScalesPowerWhileParallelDurationScalesTime() {
        ProcessingRecipe recipe = generalizedRecipe(128, 16);
        List<MaterialFormStack> items = List.of(
            stack(COPPER, 8), stack(IRON, 4), stack(TIN, 1)
        );
        List<FluidVolume> fluids = List.of(new FluidVolume(StarterFluids.STEAM, 2_000));

        BasicProcessingPlan normal = BasicProcessingPlanner.plan(
            config(4, false, 10_000, 64, 128), recipe, items, fluids, 4, bound -> 0
        );
        BasicProcessingPlan duration = BasicProcessingPlanner.plan(
            config(4, true, 10_000, 64, 128), recipe, items, fluids, 4, bound -> 0
        );

        assertEquals(64, normal.energyUnitsPerTick());
        assertEquals(128, normal.durationTicks());
        assertEquals(16, duration.energyUnitsPerTick());
        assertEquals(512, duration.durationTicks());
    }

    @Test
    void parallelDurationCapsChainWorkAtSixHundredMaximumInputTicks() {
        ProcessingRecipe longRecipe = generalizedRecipe(1_000, 64);
        List<MaterialFormStack> items = List.of(
            stack(COPPER, 8), stack(IRON, 4), stack(TIN, 1)
        );
        List<FluidVolume> fluids = List.of(new FluidVolume(StarterFluids.STEAM, 2_000));

        assertEquals(1, BasicProcessingPlanner.maximumBatch(
            config(4, true, 10_000, 32, 64), longRecipe, items, fluids
        ));
    }

    @Test
    void chanceOutputsRollOncePerOutputUnitAfterWorstCaseIsKnown() {
        ProcessingRecipe recipe = generalizedRecipe(128, 16);
        List<MaterialFormStack> items = List.of(
            stack(COPPER, 4), stack(IRON, 2), stack(TIN, 1)
        );
        List<FluidVolume> fluids = List.of(new FluidVolume(StarterFluids.STEAM, 1_000));
        int[] rolls = {4_999, 5_000};
        AtomicInteger index = new AtomicInteger();

        BasicProcessingPlan plan = BasicProcessingPlanner.plan(
            config(2, false, 10_000, 64, 128), recipe, items, fluids, 2,
            bound -> {
                assertEquals(10_000, bound);
                return rolls[index.getAndIncrement()];
            }
        );

        assertEquals(2, index.get(), "50% output with two units must consume two rolls");
        assertEquals(List.of(stack(COPPER_OUTPUT, 4), stack(IRON_OUTPUT, 1)),
            plan.pendingItemOutputs());
        assertEquals(List.of(new FluidVolume(StarterFluids.DISTILLED_WATER, 500)),
            plan.pendingFluidOutputs());
        assertEquals(List.of(stack(COPPER, 4), stack(IRON, 2)), plan.consumedItemInputs());
        assertEquals(List.of(new FluidVolume(StarterFluids.STEAM, 1_000)),
            plan.consumedFluidInputs());
        assertEquals(List.of(stack(COPPER_OUTPUT, 4), stack(IRON_OUTPUT, 2)),
            BasicProcessingPlanner.potentialItemOutputs(recipe, 2));
    }

    @Test
    void zeroPowerRecipeConsumesNoPacketAndEfficiencyRoundsDurationUp() {
        ProcessingRecipe zeroPower = generalizedRecipe(3, 0);
        List<MaterialFormStack> items = List.of(
            stack(COPPER, 2), stack(IRON, 1), stack(TIN, 1)
        );
        BasicProcessingPlan plan = BasicProcessingPlanner.plan(
            config(1, false, 6_000, 1, 2), zeroPower, items,
            List.of(new FluidVolume(StarterFluids.STEAM, 500)), 1, bound -> 9_999
        );

        assertEquals(0, plan.energyUnitsPerTick());
        assertEquals(5, plan.durationTicks());
    }

    @Test
    void rejectsOutOfRangeChanceRolls() {
        ProcessingRecipe recipe = generalizedRecipe(8, 1);
        List<MaterialFormStack> items = List.of(
            stack(COPPER, 2), stack(IRON, 1), stack(TIN, 1)
        );
        assertThrows(IllegalArgumentException.class, () -> BasicProcessingPlanner.plan(
            config(1, false, 10_000, 4, 8), recipe, items,
            List.of(new FluidVolume(StarterFluids.STEAM, 500)), 1, bound -> bound
        ));
    }

    @Test
    void rejectsANonzeroRecipeFromTheWrongEnergyFamily() {
        ProcessingRecipe kineticRecipe = generalizedRecipe(8, 1);
        ProcessingRecipe electricRecipe = ProcessingRecipe.generalized(
            kineticRecipe.id(),
            kineticRecipe.recipeMapId(),
            kineticRecipe.itemInputs(),
            kineticRecipe.outputs(),
            kineticRecipe.outputChances(),
            kineticRecipe.fluidInputs(),
            kineticRecipe.fluidOutputs(),
            kineticRecipe.durationTicks(),
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 1),
            kineticRecipe.specialValue(),
            kineticRecipe.flags()
        );
        List<MaterialFormStack> items = List.of(
            stack(COPPER, 2), stack(IRON, 1), stack(TIN, 1)
        );

        assertEquals(0, BasicProcessingPlanner.maximumBatch(
            config(1, false, 10_000, 4, 8), electricRecipe, items,
            List.of(new FluidVolume(StarterFluids.STEAM, 500))
        ));
    }

    @Test
    void fluidOnlyRecipeUsesTheSameParallelDurationAndTransactionalPlan() {
        FluidProcessingRecipe recipe = new FluidProcessingRecipe(
            RecipeId.gt6Modern("test/fluid_only"),
            StarterRecipeMaps.CRUSHER,
            2,
            List.of(new FluidVolume(StarterFluids.STEAM, 500)),
            List.of(new FluidVolume(StarterFluids.DISTILLED_WATER, 250)),
            40,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 8)
        );
        List<FluidVolume> available = List.of(
            new FluidVolume(StarterFluids.STEAM, 1_000)
        );

        assertEquals(2, BasicProcessingPlanner.maximumBatch(
            config(4, true, 10_000, 32, 64), recipe, available
        ));
        BasicProcessingPlan plan = BasicProcessingPlanner.plan(
            config(4, true, 10_000, 32, 64), recipe, available, 2
        );
        assertEquals(List.of(), plan.consumedItemInputs());
        assertEquals(List.of(new FluidVolume(StarterFluids.STEAM, 1_000)),
            plan.consumedFluidInputs());
        assertEquals(List.of(new FluidVolume(StarterFluids.DISTILLED_WATER, 500)),
            plan.pendingFluidOutputs());
        assertEquals(80, plan.durationTicks());
        assertEquals(8, plan.energyUnitsPerTick());
    }

    private static BasicProcessingConfig config(
        int parallel,
        boolean parallelDuration,
        long efficiency,
        long recommended,
        long maximum
    ) {
        return new BasicProcessingConfig(
            StarterRecipeMaps.CRUSHER,
            StarterEnergyTypes.KINETIC_PUSH,
            Math.max(1, recommended / 2),
            recommended,
            maximum,
            efficiency,
            parallel,
            parallelDuration,
            false
        );
    }

    private static ProcessingRecipe generalizedRecipe(long duration, long energyRate) {
        return ProcessingRecipe.generalized(
            RecipeId.gt6Modern("test/basic_processing"),
            StarterRecipeMaps.CRUSHER,
            List.of(
                new RecipeItemInput(COPPER.variant(), 2),
                new RecipeItemInput(IRON.variant(), 1),
                new RecipeItemInput(TIN.variant(), 0)
            ),
            List.of(stack(COPPER_OUTPUT, 2), stack(IRON_OUTPUT, 1)),
            List.of(10_000, 5_000),
            List.of(new FluidVolume(StarterFluids.STEAM, 500)),
            List.of(new FluidVolume(StarterFluids.DISTILLED_WATER, 250)),
            duration,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, energyRate),
            0,
            RecipeFlags.LEGACY_DEFAULTS
        );
    }

    private static MaterialFormStack stack(MaterialFormStack template, long count) {
        return new MaterialFormStack(template.variant(), count);
    }
}
