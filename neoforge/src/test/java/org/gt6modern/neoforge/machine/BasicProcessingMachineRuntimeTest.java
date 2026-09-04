// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.machine.BasicProcessingSnapshot;
import org.gt6modern.core.machine.BasicProcessingTickResult;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.machine.ProcessingTickEvent;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.FluidProcessingRecipe;
import org.gt6modern.core.recipe.FluidRecipeIndex;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIndex;
import org.gt6modern.core.recipe.RecipeItemInput;
import org.gt6modern.core.recipe.StarterProcessingRecipes;
import org.junit.jupiter.api.Test;

class BasicProcessingMachineRuntimeTest {
    private static final MaterialFormVariant COPPER =
        StarterProcessingRecipes.COPPER_ORE.input().variant();
    private static final MaterialFormVariant IRON =
        StarterProcessingRecipes.IRON_ORE.input().variant();
    private static final FluidId WATER = FluidId.parse("minecraft:water");
    private static final FluidId LAVA = FluidId.parse("minecraft:lava");

    @Test
    void crusherCatalogRuntimeUsesParallelDurationKuAndRetriesBlockedOutput() {
        MachineCatalogEntry crusher = MachineCatalog.loadDefault().getByLegacyId(20021).getFirst();
        BasicProcessingMachineRuntime runtime = runtime(crusher, bound -> 0);
        runtime.inventory().inputView().insertItem(
            0, new ItemStack(Items.COPPER_ORE, 4), false
        );
        runtime.energyBuffer().receive(
            new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, -36, 1), false
        );
        RecipeIndex recipes = new RecipeIndex(List.of(recipe(
            crusher, List.of(new RecipeItemInput(COPPER, 1)), List.of(),
            List.of(stack(COPPER, 1)), List.of(), 2, 4, List.of(10_000)
        )));

        BasicProcessingTickResult first = runtime.tick(recipes);
        assertEquals(4, first.state().batchCount());
        assertEquals(8, first.state().durationTicks(), "parallel-duration scales time");
        assertEquals(4, first.state().energyUnitsPerTick());
        assertTrue(runtime.inventory().getStackInSlot(0).isEmpty());
        for (int tick = 1; tick < 7; tick++) {
            runtime.tick(recipes);
        }
        for (int slot = BasicProcessingInventory.OUTPUT_START;
             slot < BasicProcessingInventory.SLOT_COUNT; slot++) {
            runtime.inventory().setStackInSlot(slot, new ItemStack(Items.RAW_COPPER, 64));
        }

        assertEquals(ProcessingTickEvent.OUTPUT_BLOCKED, runtime.tick(recipes).event());
        assertEquals(4, runtime.energyBuffer().storedUnits());
        runtime.inventory().outputView().extractItem(0, 64, false);
        assertEquals(ProcessingTickEvent.COMPLETED, runtime.tick(recipes).event());
        assertEquals(4, runtime.inventory().getStackInSlot(
            BasicProcessingInventory.OUTPUT_START
        ).getCount());
        assertEquals(4, runtime.energyBuffer().storedUnits(), "blocked retry consumes no KU");
    }

    @Test
    void zeroPowerAutoclaveConsumesMultipleInputsAndPersistsBufferedFluidAndChanceOutput() {
        MachineCatalogEntry autoclave = MachineCatalog.loadDefault().getByLegacyId(22004).getFirst();
        BasicProcessingMachineRuntime runtime = runtime(autoclave, bound -> 4_999);
        runtime.inventory().inputView().insertItem(
            0, new ItemStack(Items.COPPER_ORE, 2), false
        );
        runtime.inventory().inputView().insertItem(
            1, new ItemStack(Items.IRON_ORE), false
        );
        runtime.fluids().inputView().fill(
            new FluidStack(Fluids.WATER, 500), IFluidHandler.FluidAction.EXECUTE
        );
        RecipeIndex recipes = new RecipeIndex(List.of(recipe(
            autoclave,
            List.of(new RecipeItemInput(COPPER, 2), new RecipeItemInput(IRON, 1)),
            List.of(new FluidVolume(WATER, 500)),
            List.of(stack(COPPER, 1)),
            List.of(new FluidVolume(LAVA, 250)),
            1,
            0,
            List.of(5_000)
        )));

        BasicProcessingTickResult completed = runtime.tick(recipes);

        assertEquals(ProcessingTickEvent.COMPLETED, completed.event());
        assertEquals(1, runtime.inventory().getStackInSlot(
            BasicProcessingInventory.OUTPUT_START
        ).getCount());
        assertEquals(250, runtime.fluids().outputView().getFluidInTank(0).getAmount());
        assertEquals(0, runtime.energyBuffer().storedUnits());

        BasicProcessingSnapshot active = new BasicProcessingSnapshot(
            ProcessingPhase.OUTPUT_BLOCKED,
            Optional.of(RecipeId.gt6Modern("test/persisted")),
            1,
            List.of(stack(COPPER, 1)),
            List.of(new FluidVolume(LAVA, 250)),
            1,
            1,
            0
        );
        assertEquals(active, BasicProcessingSnapshotNbt.read(
            BasicProcessingSnapshotNbt.write(active)
        ));
    }

    @Test
    void fluidOnlyIndexRunsTheSelectedMixerRecipe() {
        MachineCatalogEntry mixer = MachineCatalog.loadDefault().getByLegacyId(20181).getFirst();
        BasicProcessingMachineRuntime runtime = runtime(mixer, bound -> 0);
        runtime.fluids().inputView().fill(
            new FluidStack(Fluids.WATER, 100), IFluidHandler.FluidAction.EXECUTE
        );
        runtime.fluids().inputView().fill(
            new FluidStack(Fluids.LAVA, 50), IFluidHandler.FluidAction.EXECUTE
        );
        runtime.energyBuffer().receive(
            new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, 16, 4), false
        );
        FluidProcessingRecipe recipe = new FluidProcessingRecipe(
            RecipeId.gt6Modern("test/fluid_mixer"),
            runtime.config().recipeMapId(),
            2,
            List.of(new FluidVolume(WATER, 100), new FluidVolume(LAVA, 50)),
            List.of(new FluidVolume(LAVA, 150)),
            4,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION, 16)
        );
        RecipeIndex noItemRecipes = new RecipeIndex(List.of());
        FluidRecipeIndex fluidRecipes = new FluidRecipeIndex(List.of(recipe));

        assertEquals(ProcessingPhase.IDLE,
            runtime.tick(noItemRecipes, fluidRecipes).state().phase());
        runtime.setRecipeSelector(2);
        net.minecraft.nbt.CompoundTag selected = runtime.save(registries());
        runtime.setRecipeSelector(0);
        runtime.load(selected, registries());
        assertEquals(2, runtime.recipeSelector(), "fluid selector must survive reload");
        for (int tick = 0; tick < 3; tick++) {
            assertEquals(ProcessingPhase.PROCESSING,
                runtime.tick(noItemRecipes, fluidRecipes).state().phase());
        }
        assertEquals(ProcessingTickEvent.COMPLETED,
            runtime.tick(noItemRecipes, fluidRecipes).event());
        assertEquals(150, runtime.fluids().outputView().getFluidInTank(0).getAmount());
        assertEquals(0, runtime.energyBuffer().storedUnits());
    }

    @Test
    void supplementalPacketFamiliesKeepPinnedTdTraits() {
        assertFamily("CU", false, true, false);
        assertFamily("LU", false, false, true);
        assertFamily("MU", true, false, true);
        assertFamily("QU", true, true, true);
        assertFamily("TU", false, true, false);
    }

    private static void assertFamily(
        String symbol,
        boolean negativeSize,
        boolean sizeIrrelevant,
        boolean exploding
    ) {
        MachineCatalogEntry entry = MachineCatalog.loadDefault()
            .ofFamily(org.gt6modern.core.machine.MachineFamily.BASIC_PROCESSING).stream()
            .filter(candidate -> candidate.energyAccepted().equals(symbol))
            .findFirst()
            .orElseThrow();
        org.gt6modern.core.energy.EnergyFamilyDefinition family =
            runtime(entry, bound -> 0).energyBuffer().family();
        assertEquals(negativeSize, family.negativeSizeAllowed(), symbol);
        assertEquals(sizeIrrelevant, family.sizeIrrelevant(), symbol);
        assertEquals(exploding, family.exploding(), symbol);
    }

    private static BasicProcessingMachineRuntime runtime(
        MachineCatalogEntry entry,
        java.util.function.IntUnaryOperator chanceRoll
    ) {
        AtomicInteger changes = new AtomicInteger();
        return new BasicProcessingMachineRuntime(
            entry,
            BasicProcessingMachineRuntimeTest::toCoreItem,
            BasicProcessingMachineRuntimeTest::toPlatformItem,
            BasicProcessingMachineRuntimeTest::toCoreFluid,
            BasicProcessingMachineRuntimeTest::toPlatformFluid,
            changes::incrementAndGet,
            chanceRoll
        );
    }

    private static ProcessingRecipe recipe(
        MachineCatalogEntry entry,
        List<RecipeItemInput> inputs,
        List<FluidVolume> fluidInputs,
        List<MaterialFormStack> outputs,
        List<FluidVolume> fluidOutputs,
        long duration,
        long energy,
        List<Integer> chances
    ) {
        return ProcessingRecipe.generalized(
            RecipeId.gt6Modern("test/" + entry.legacyId()),
            org.gt6modern.core.machine.BasicProcessingConfig.fromCatalog(entry).recipeMapId(),
            inputs,
            outputs,
            chances,
            fluidInputs,
            fluidOutputs,
            duration,
            new EnergyRequirement(
                org.gt6modern.core.machine.BasicProcessingConfig.fromCatalog(entry).acceptedEnergyType(),
                energy
            ),
            0,
            RecipeFlags.LEGACY_DEFAULTS
        );
    }

    private static Optional<MaterialFormStack> toCoreItem(ItemStack stack) {
        if (stack.is(Items.COPPER_ORE) || stack.is(Items.RAW_COPPER)) {
            return Optional.of(stack(COPPER, stack.getCount()));
        }
        if (stack.is(Items.IRON_ORE)) {
            return Optional.of(stack(IRON, stack.getCount()));
        }
        return Optional.empty();
    }

    private static ItemStack toPlatformItem(MaterialFormStack stack) {
        return new ItemStack(Items.RAW_COPPER, Math.toIntExact(stack.itemCount()));
    }

    private static Optional<FluidVolume> toCoreFluid(FluidStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        FluidId id = stack.getFluid().isSame(Fluids.WATER) ? WATER
            : stack.getFluid().isSame(Fluids.LAVA) ? LAVA : null;
        return id == null ? Optional.empty() : Optional.of(new FluidVolume(id, stack.getAmount()));
    }

    private static FluidStack toPlatformFluid(FluidVolume volume) {
        return new FluidStack(
            volume.fluidId().equals(WATER) ? Fluids.WATER : Fluids.LAVA,
            Math.toIntExact(volume.amountMb())
        );
    }

    private static MaterialFormStack stack(MaterialFormVariant variant, long count) {
        return new MaterialFormStack(variant, count);
    }

    private static net.minecraft.core.RegistryAccess registries() {
        return net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(
            net.minecraft.core.registries.BuiltInRegistries.REGISTRY
        );
    }
}
