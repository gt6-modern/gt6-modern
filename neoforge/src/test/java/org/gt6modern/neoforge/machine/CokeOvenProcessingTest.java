// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.machine.BasicProcessingConfig;
import org.gt6modern.core.machine.BasicProcessingTickResult;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.machine.ProcessingTickEvent;
import org.gt6modern.core.recipe.FluidRecipeIndex;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIndex;
import org.gt6modern.core.recipe.RecipeItemInput;
import org.gt6modern.core.recipe.StarterProcessingRecipes;
import org.junit.jupiter.api.Test;

/**
 * P12-E09 S4: coke oven (legacy 17000) formed-only processing loop, anchored
 * on the generated {@code processing_recipes/coke_oven} recipe family. The
 * loop is exercised with the coke oven's own recipe map id and a zero-energy
 * recipe; item adapters stand in for the coal/coke form items.
 */
class CokeOvenProcessingTest {

    private static final MaterialFormVariant COPPER =
            StarterProcessingRecipes.COPPER_ORE.input().variant();

    private static MachineCatalogEntry cokeOvenEntry() {
        return MachineCatalog.loadDefault().ofFamily(MachineFamily.MULTIBLOCK_PROCESSOR).stream()
                .filter(entry -> entry.legacyId() == 17000)
                .findFirst()
                .orElseThrow();
    }

    private static BasicProcessingMachineRuntime runtime() {
        return new BasicProcessingMachineRuntime(
                cokeOvenEntry(),
                CokeOvenProcessingTest::toCoreItem,
                CokeOvenProcessingTest::toPlatformItem,
                CokeOvenProcessingTest::toCoreFluid,
                CokeOvenProcessingTest::toPlatformFluid,
                new AtomicInteger()::incrementAndGet,
                bound -> 0
        );
    }

    private static ProcessingRecipe cokeRecipe() {
        MachineCatalogEntry entry = cokeOvenEntry();
        BasicProcessingConfig config = BasicProcessingConfig.fromCatalog(entry);
        return ProcessingRecipe.generalized(
                RecipeId.gt6Modern("test/coke_oven"),
                config.recipeMapId(),
                List.of(new RecipeItemInput(COPPER, 1)),
                List.of(stack(COPPER, 1)),
                List.of(10_000),
                List.of(),
                List.of(),
                2,
                new EnergyRequirement(config.acceptedEnergyType(), 0),
                0,
                RecipeFlags.LEGACY_DEFAULTS
        );
    }

    private static Optional<MaterialFormStack> toCoreItem(ItemStack stack) {
        if (stack.is(Items.COPPER_ORE) || stack.is(Items.RAW_COPPER)) {
            return Optional.of(stack(COPPER, stack.getCount()));
        }
        return Optional.empty();
    }

    private static ItemStack toPlatformItem(MaterialFormStack stack) {
        return new ItemStack(Items.RAW_COPPER, Math.toIntExact(stack.itemCount()));
    }

    private static Optional<FluidVolume> toCoreFluid(FluidStack stack) {
        if (stack.isEmpty()) return Optional.empty();
        return Optional.of(new FluidVolume(FluidId.parse("minecraft:water"), stack.getAmount()));
    }

    private static FluidStack toPlatformFluid(FluidVolume volume) {
        return new FluidStack(Fluids.WATER, Math.toIntExact(volume.amountMb()));
    }

    private static MaterialFormStack stack(MaterialFormVariant variant, long count) {
        return new MaterialFormStack(variant, count);
    }

    @Test
    void cokeOvenEntryResolvesToTheCokeRecipeMap() {
        BasicProcessingConfig config = BasicProcessingConfig.fromCatalog(cokeOvenEntry());
        assertTrue(config.recipeMapId().toString().contains("coke"),
                "coke oven row must resolve to the coke recipe map, got " + config.recipeMapId());
    }

    @Test
    void processingLoopCompletesWithoutEnergyOnTheCokeOvenMap() {
        BasicProcessingMachineRuntime runtime = runtime();
        RecipeIndex recipes = new RecipeIndex(List.of(cokeRecipe()));
        runtime.inventory().inputView().insertItem(0, new ItemStack(Items.COPPER_ORE, 1), false);

        BasicProcessingTickResult started = runtime.tick(recipes, new FluidRecipeIndex(List.of()));
        assertEquals(ProcessingTickEvent.PROGRESSED, started.event());

        BasicProcessingTickResult done = runtime.tick(recipes, new FluidRecipeIndex(List.of()));
        assertEquals(ProcessingTickEvent.COMPLETED, done.event());
        assertEquals(ProcessingPhase.IDLE, done.state().phase());
        assertTrue(runtime.inventory().outputView().getStackInSlot(0).getCount() >= 1,
                "one processed input must yield one output");
        assertTrue(runtime.inventory().getStackInSlot(0).isEmpty(),
                "the consumed input must leave the input slot");
    }

    @Test
    void cokeOvenConfigDrivesAnInventory() {
        BasicProcessingMachineRuntime runtime = runtime();
        assertTrue(runtime.inventory().inputView().getSlots() > 0);
        assertTrue(runtime.inventory().outputView().getSlots() > 0);
    }
}
