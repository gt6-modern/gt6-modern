// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.*;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.junit.jupiter.api.Test;

class B04MachineSwitchRuntimeTest {
    private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final MachineCatalogEntry MACHINE = MachineCatalog.loadDefault().getByLegacyId(20021).getFirst();
    private static final ItemStackRecipeAdapter ADAPTER = new ItemStackRecipeAdapter();
    private static final int VALID_KU = -36;

    private static BasicProcessingMachineRuntime runtime() {
        return new BasicProcessingMachineRuntime(MACHINE, () -> {});
    }

    /** Zero-cost recipe: no energy required. */
    private static UniversalProcessingRecipe recipe(ItemStack output) {
        return recipe(output, 0L);
    }

    /** Recipe whose energy requirement is the given amount. */
    private static UniversalProcessingRecipe recipe(ItemStack output, long energy) {
        var config = BasicProcessingConfig.fromCatalog(MACHINE);
        return new UniversalProcessingRecipe(RecipeId.gt6Modern("b04/switch"), config.recipeMapId(),
            List.of(ingredient(Items.STICK, false)),
            List.of(ADAPTER.toRecipeInput(output, REGISTRIES).orElseThrow()),
            List.of(10000), List.of(), List.of(), 2,
            new EnergyRequirement(config.acceptedEnergyType(), energy), 0,
            new RecipeFlags(false, true, true));
    }

    private static RecipeIngredient ingredient(net.minecraft.world.item.Item item, boolean container) {
        return new RecipeIngredient(new RecipeItemSelector.Item(
            NamespacedId.parse(BuiltInRegistries.ITEM.getKey(item).toString()), Map.of()), 1, container);
    }

    private static void fillOutputs(BasicProcessingMachineRuntime runtime) {
        for (int slot = BasicProcessingInventory.OUTPUT_START; slot < BasicProcessingInventory.SLOT_COUNT; slot++) {
            runtime.inventory().setStackInSlot(slot, new ItemStack(Items.COBBLESTONE, 64));
        }
    }

    @Test void stoppedRuntimeBlocksNewZeroCostRecipeWithoutConsumingInputs() {
        var runtime = runtime();
        runtime.setMachineOn(false);
        runtime.inventory().setStackInSlot(0, new ItemStack(Items.STICK));
        var index = new UniversalRecipeIndex(List.of(recipe(new ItemStack(Items.PAPER))));
        assertEquals(ProcessingTickEvent.IDLE, runtime.tick(index, REGISTRIES).event());
        assertTrue(runtime.inventory().getStackInSlot(0).is(Items.STICK));
        assertEquals(1, runtime.inventory().getStackInSlot(0).getCount());
    }

    @Test void stoppedRuntimeBlocksEnergizedRecipeThenResumesOnCommand() {
        var runtime = runtime();
        runtime.inventory().setStackInSlot(0, new ItemStack(Items.STICK));
        runtime.energyBuffer().receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, VALID_KU, 1), false);
        long seeded = runtime.energyBuffer().storedUnits();
        assertEquals(36, seeded);
        runtime.setMachineOn(false);
        var index = new UniversalRecipeIndex(List.of(recipe(new ItemStack(Items.PAPER), 4L)));
        assertEquals(ProcessingTickEvent.IDLE, runtime.tick(index, REGISTRIES).event());
        assertTrue(runtime.inventory().getStackInSlot(0).is(Items.STICK));
        assertEquals(seeded, runtime.energyBuffer().storedUnits());
        runtime.setMachineOn(true);
        assertEquals(ProcessingTickEvent.PROGRESSED, runtime.tick(index, REGISTRIES).event());
        assertEquals(32, runtime.energyBuffer().storedUnits());
    }

    @Test void stoppedRuntimeBlocksFluidBackedRecipeWithoutConsumingInventoryFluidOrEnergy() {
        var runtime = runtime();
        runtime.inventory().setStackInSlot(0, new ItemStack(Items.STICK));
        var water = new org.gt6modern.core.fluid.FluidVolume(
            org.gt6modern.core.fluid.FluidId.parse("minecraft:water"), 100);
        var config = BasicProcessingConfig.fromCatalog(MACHINE);
        var fluidRecipe = new UniversalProcessingRecipe(RecipeId.gt6Modern("b04/switch/fluid"),
            config.recipeMapId(), List.of(ingredient(Items.STICK, false)),
            List.of(ADAPTER.toRecipeInput(new ItemStack(Items.PAPER), REGISTRIES).orElseThrow()),
            List.of(10000), List.of(water), List.of(), 2,
            new EnergyRequirement(config.acceptedEnergyType(), 0L), 0,
            new RecipeFlags(false, true, true));
        var index = new UniversalRecipeIndex(List.of(fluidRecipe));
        runtime.fluids().inputView().fill(
            new net.neoforged.neoforge.fluids.FluidStack(
                net.minecraft.world.level.material.Fluids.WATER, 100),
            net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        long seededEnergy = runtime.energyBuffer().storedUnits();
        runtime.setMachineOn(false);
        assertEquals(ProcessingTickEvent.IDLE, runtime.tick(index, REGISTRIES).event());
        assertTrue(runtime.inventory().getStackInSlot(0).is(Items.STICK));
        assertEquals(1, runtime.inventory().getStackInSlot(0).getCount());
        assertEquals(100, runtime.fluids().inputView().getFluidInTank(0).getAmount());
        assertEquals(seededEnergy, runtime.energyBuffer().storedUnits());
        runtime.setMachineOn(true);
        assertEquals(ProcessingTickEvent.PROGRESSED, runtime.tick(index, REGISTRIES).event());
        assertTrue(runtime.inventory().getStackInSlot(0).isEmpty());
        assertEquals(0, runtime.fluids().inputView().getFluidInTank(0).getAmount());
        assertEquals(seededEnergy, runtime.energyBuffer().storedUnits());
        assertEquals(ProcessingTickEvent.COMPLETED, runtime.tick(index, REGISTRIES).event());
        assertTrue(runtime.inventory().getStackInSlot(BasicProcessingInventory.OUTPUT_START).is(Items.PAPER));
        assertEquals(1, runtime.inventory().getStackInSlot(BasicProcessingInventory.OUTPUT_START).getCount());
        assertEquals(seededEnergy, runtime.energyBuffer().storedUnits());
    }

    @Test void recipeStartedBeforeStopContinuesFromResidualEnergyAndCompletesOnce() {
        var runtime = runtime();
        runtime.inventory().setStackInSlot(0, new ItemStack(Items.STICK));
        var seedResult = runtime.energyBuffer().receive(
            new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, VALID_KU, 1), false);
        assertEquals(1, seedResult.acceptedPackets());
        long seeded = runtime.energyBuffer().storedUnits();
        assertEquals(36, seeded);
        var index = new UniversalRecipeIndex(List.of(recipe(new ItemStack(Items.PAPER), 4L)));
        assertEquals(ProcessingTickEvent.PROGRESSED, runtime.tick(index, REGISTRIES).event());
        long afterFirst = runtime.energyBuffer().storedUnits();
        assertEquals(32, afterFirst);
        runtime.setMachineOn(false);
        assertEquals(ProcessingTickEvent.COMPLETED, runtime.tick(index, REGISTRIES).event());
        assertEquals(28, runtime.energyBuffer().storedUnits());
        assertTrue(runtime.inventory().getStackInSlot(BasicProcessingInventory.OUTPUT_START).is(Items.PAPER));
        assertEquals(ProcessingTickEvent.IDLE, runtime.tick(index, REGISTRIES).event());
        assertEquals(1, runtime.inventory().getStackInSlot(BasicProcessingInventory.OUTPUT_START).getCount());
    }

    @Test void blockedOutputPendingPublishesOnceAfterStop() {
        var runtime = runtime();
        runtime.inventory().setStackInSlot(0, new ItemStack(Items.STICK));
        var index = new UniversalRecipeIndex(List.of(recipe(new ItemStack(Items.PAPER))));
        assertEquals(ProcessingTickEvent.PROGRESSED, runtime.tick(index, REGISTRIES).event());
        fillOutputs(runtime);
        assertEquals(ProcessingTickEvent.OUTPUT_BLOCKED, runtime.tick(index, REGISTRIES).event());
        runtime.setMachineOn(false);
        runtime.inventory().outputView().extractItem(0, 64, false);
        assertEquals(ProcessingTickEvent.COMPLETED, runtime.tick(index, REGISTRIES).event());
        assertTrue(runtime.inventory().getStackInSlot(BasicProcessingInventory.OUTPUT_START).is(Items.PAPER));
        assertEquals(1, runtime.inventory().getStackInSlot(BasicProcessingInventory.OUTPUT_START).getCount());
        assertEquals(ProcessingTickEvent.IDLE, runtime.tick(index, REGISTRIES).event());
        assertEquals(1, runtime.inventory().getStackInSlot(BasicProcessingInventory.OUTPUT_START).getCount());
    }

    @Test void cachedNativeHandlerRejectsWhileStoppedAndResumes() {
        var runtime = runtime();
        var handler = runtime.nativeEnergyHandler();
        runtime.setMachineOn(false);
        long before = runtime.energyBuffer().storedUnits();
        var sim = handler.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, VALID_KU, 1), true);
        assertEquals(0, sim.acceptedPackets());
        assertEquals(before, runtime.energyBuffer().storedUnits());
        var exec = handler.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, VALID_KU, 1), false);
        assertEquals(0, exec.acceptedPackets());
        assertEquals(before, runtime.energyBuffer().storedUnits());
        runtime.setMachineOn(true);
        var resumed = handler.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, VALID_KU, 1), false);
        assertEquals(1, resumed.acceptedPackets());
        assertTrue(runtime.energyBuffer().storedUnits() > before);
    }

    @Test void schemaFourStopRoundTripsAndOldSchemasDefaultOn() {
        var runtime = runtime();
        runtime.setMachineOn(false);
        var saved = runtime.save(REGISTRIES);
        assertEquals(4, saved.getInt("schema_version"));
        assertTrue(saved.contains("stopped"));
        assertTrue(saved.getBoolean("stopped"));
        var restored = runtime();
        restored.load(saved, REGISTRIES);
        assertFalse(restored.machineOn());
        for (int schema : List.of(1, 2, 3)) {
            var original = runtime();
            var oldSave = original.save(REGISTRIES);
            oldSave.putInt("schema_version", schema);
            oldSave.remove("stopped");
            var loaded = runtime();
            loaded.load(oldSave, REGISTRIES);
            assertTrue(loaded.machineOn(), "schema " + schema + " defaults running");
        }
    }

    @Test void schemaFourWrongTypeOrMissingStoppedLeavesLiveSnapshotUntouched() {
        var live = runtime();
        live.inventory().setStackInSlot(0, new ItemStack(Items.STICK, 5));
        live.setMachineOn(false);
        var before = live.save(REGISTRIES);

        var missing = runtime().save(REGISTRIES);
        missing.putInt("schema_version", 4);
        missing.remove("stopped");
        assertThrows(IllegalArgumentException.class, () -> live.load(missing, REGISTRIES));
        assertEquals(before, live.save(REGISTRIES));
        assertFalse(live.machineOn());

        var wrongType = runtime().save(REGISTRIES);
        wrongType.putInt("schema_version", 4);
        wrongType.putString("stopped", "yes");
        assertThrows(IllegalArgumentException.class, () -> live.load(wrongType, REGISTRIES));
        assertEquals(before, live.save(REGISTRIES));
        assertFalse(live.machineOn());
    }

    @Test void unsupportedSchemaLeavesLiveSnapshotUntouched() {
        var live = runtime();
        live.inventory().setStackInSlot(0, new ItemStack(Items.STICK, 5));
        var before = live.save(REGISTRIES);
        var bad = runtime().save(REGISTRIES);
        bad.putInt("schema_version", 99);
        assertThrows(IllegalArgumentException.class, () -> live.load(bad, REGISTRIES));
        assertEquals(before, live.save(REGISTRIES));
    }

    @Test void schemaThreePendingCompatibilityStillRoundTrips() {
        var runtime = runtime();
        runtime.inventory().setStackInSlot(0, new ItemStack(Items.STICK));
        var index = new UniversalRecipeIndex(List.of(recipe(new ItemStack(Items.PAPER))));
        assertEquals(ProcessingTickEvent.PROGRESSED, runtime.tick(index, REGISTRIES).event());
        fillOutputs(runtime);
        assertEquals(ProcessingTickEvent.OUTPUT_BLOCKED, runtime.tick(index, REGISTRIES).event());
        var saved = runtime.save(REGISTRIES);
        saved.putInt("schema_version", 3);
        saved.remove("stopped");
        var restored = runtime();
        restored.load(saved, REGISTRIES);
        assertTrue(restored.machineOn());
        restored.inventory().outputView().extractItem(0, 64, false);
        assertEquals(ProcessingTickEvent.COMPLETED, restored.tick(index, REGISTRIES).event());
        assertEquals(1, restored.inventory().getStackInSlot(BasicProcessingInventory.OUTPUT_START).getCount());
    }

    private static org.gt6modern.core.attachment.SideAttachment switchAttachment() {
        return Gt6Attachments.REGISTRY.require(AttachmentId.parse("gt6modern:cover_controller_redstone"))
            .defaultAttachment();
    }

    private static org.gt6modern.core.attachment.SideAttachment coverControllerAttachment() {
        return Gt6Attachments.COVER_CONTROLLER.defaultAttachment();
    }

    @Test void sideAttachmentComponentLifecycleRespectsMachineControl() {
        var component = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});

        // No switch attached: no command ever.
        var none = new ArrayList<Boolean>();
        component.refreshMachineControl(side -> 0, none::add);
        assertTrue(none.isEmpty());

        // Cover controller only (1025): still no machine switch command.
        var coverOnly = new ArrayList<Boolean>();
        component.install(AttachmentSide.NORTH, coverControllerAttachment());
        component.refreshMachineControl(side -> 0, coverOnly::add);
        assertTrue(coverOnly.isEmpty());
        component.remove(AttachmentSide.NORTH);

        // 1005 switch at input side 0 with signal 0 => command false.
        component.install(AttachmentSide.NORTH, switchAttachment());
        var oneSwitch = new ArrayList<Boolean>();
        component.refreshMachineControl(side -> 0, oneSwitch::add);
        assertEquals(List.of(false), oneSwitch);

        // Two switches then remove one => first removal forces ON once, survivor then false.
        component.install(AttachmentSide.SOUTH, switchAttachment());
        var twoSwitches = new ArrayList<Boolean>();
        component.refreshMachineControl(side -> 0, twoSwitches::add);
        assertEquals(List.of(false), twoSwitches);
        component.remove(AttachmentSide.NORTH);
        var afterFirstRemoval = new ArrayList<Boolean>();
        component.refreshMachineControl(side -> 0, afterFirstRemoval::add);
        assertEquals(List.of(true), afterFirstRemoval);
        var survivor = new ArrayList<Boolean>();
        component.refreshMachineControl(side -> 0, survivor::add);
        assertEquals(List.of(false), survivor);

        // Duplicate absent removal does not force ON.
        assertTrue(component.remove(AttachmentSide.NORTH).isEmpty());
        var afterDupRemoval = new ArrayList<Boolean>();
        component.refreshMachineControl(side -> 0, afterDupRemoval::add);
        assertEquals(List.of(false), afterDupRemoval);

        // Removing a cover controller does not force ON.
        component.install(AttachmentSide.EAST, coverControllerAttachment());
        component.remove(AttachmentSide.EAST);
        var afterCoverRemoval = new ArrayList<Boolean>();
        component.refreshMachineControl(side -> 0, afterCoverRemoval::add);
        assertEquals(List.of(false), afterCoverRemoval);

        // Remove the last switch => exactly one forced ON, then no more commands.
        component.remove(AttachmentSide.SOUTH);
        var lastRemoval = new ArrayList<Boolean>();
        component.refreshMachineControl(side -> 0, lastRemoval::add);
        assertEquals(List.of(true), lastRemoval);
        var afterLastRemoval = new ArrayList<Boolean>();
        component.refreshMachineControl(side -> 0, afterLastRemoval::add);
        assertTrue(afterLastRemoval.isEmpty());

        // Successful persistent load resets pending-removal state on the very same component.
        component.install(AttachmentSide.NORTH, switchAttachment());
        component.remove(AttachmentSide.NORTH);
        var emptySnapshot = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {}).savePersistent();
        component.loadPersistent(emptySnapshot);
        var afterLoad = new ArrayList<Boolean>();
        component.refreshMachineControl(side -> 0, afterLoad::add);
        assertTrue(afterLoad.isEmpty());
    }

@Test
void legacyTickGuardPreservesInputsWhileStoppedAndStartsWhenOn() {
    org.gt6modern.core.form.MaterialFormVariant copperVariant =
        StarterProcessingRecipes.COPPER_ORE.input().variant();
    java.util.concurrent.atomic.AtomicInteger changes = new java.util.concurrent.atomic.AtomicInteger();
    BasicProcessingMachineRuntime runtime = new BasicProcessingMachineRuntime(
        MACHINE,
        stack -> {
            if (stack.is(Items.COPPER_ORE) || stack.is(Items.RAW_COPPER)) {
                return java.util.Optional.of(
                    new org.gt6modern.core.form.MaterialFormStack(copperVariant, stack.getCount()));
            }
            return java.util.Optional.empty();
        },
        form -> new ItemStack(Items.RAW_COPPER, Math.toIntExact(form.itemCount())),
        fluidStack -> java.util.Optional.empty(),
        volume -> net.neoforged.neoforge.fluids.FluidStack.EMPTY,
        changes::incrementAndGet,
        value -> 0
    );
    ProcessingRecipe recipe = ProcessingRecipe.generalized(
        RecipeId.gt6Modern("b04/legacy/switch"),
        org.gt6modern.core.machine.BasicProcessingConfig.fromCatalog(MACHINE).recipeMapId(),
        java.util.List.of(new RecipeItemInput(copperVariant, 1)),
        java.util.List.of(new org.gt6modern.core.form.MaterialFormStack(copperVariant, 1)),
        java.util.List.of(10000),
        java.util.List.of(),
        java.util.List.of(),
        2,
        new EnergyRequirement(
            org.gt6modern.core.machine.BasicProcessingConfig.fromCatalog(MACHINE).acceptedEnergyType(),
            4),
        0,
        RecipeFlags.LEGACY_DEFAULTS
    );
    RecipeIndex recipeIndex = new RecipeIndex(java.util.List.of(recipe));
    runtime.inventory().setStackInSlot(0, new ItemStack(Items.COPPER_ORE, 1));
    org.gt6modern.core.energy.EnergyPacket seed =
        new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, -36, 1);
    org.gt6modern.core.energy.EnergyReception accepted = runtime.energyBuffer().receive(seed, false);
    assertEquals(1, accepted.acceptedPackets());
    assertEquals(36, runtime.energyBuffer().storedUnits());
    runtime.setMachineOn(false);
    assertEquals(ProcessingTickEvent.IDLE, runtime.tick(recipeIndex).event());
    assertTrue(runtime.inventory().getStackInSlot(0).is(Items.COPPER_ORE));
    assertEquals(1, runtime.inventory().getStackInSlot(0).getCount());
    assertEquals(36, runtime.energyBuffer().storedUnits());
    runtime.setMachineOn(true);
    assertEquals(ProcessingTickEvent.PROGRESSED, runtime.tick(recipeIndex).event());
    assertTrue(runtime.inventory().getStackInSlot(0).isEmpty());
    assertEquals(32, runtime.energyBuffer().storedUnits());
    assertEquals(ProcessingTickEvent.COMPLETED, runtime.tick(recipeIndex).event());
    assertEquals(28, runtime.energyBuffer().storedUnits());
    assertTrue(runtime.inventory().getStackInSlot(BasicProcessingInventory.OUTPUT_START).is(Items.RAW_COPPER));
    assertEquals(1, runtime.inventory().getStackInSlot(BasicProcessingInventory.OUTPUT_START).getCount());
}


    @Test void machineControlRemovalCallbackReentryForcesOnOnlyOnce() {
        var commands = new ArrayList<Boolean>();
        var holder = new SideAttachmentComponent[1];
        var component = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {
            holder[0].refreshMachineControl(side -> 0, command -> {
                commands.add(command);
                if (command) {
                    holder[0].refreshMachineControl(side -> 0, commands::add);
                }
            });
        });
        holder[0] = component;

        component.install(AttachmentSide.NORTH, switchAttachment());
        component.install(AttachmentSide.SOUTH, switchAttachment());

        commands.clear();
        component.remove(AttachmentSide.NORTH);
        assertEquals(List.of(true, false), commands,
            "removal forces ON then reentrant refresh commands current surviving OFF");

        commands.clear();
        component.remove(AttachmentSide.SOUTH);
        assertEquals(List.of(true), commands,
            "final removal forces ON once and reentry with no switch emits nothing");

        commands.clear();
        component.remove(AttachmentSide.SOUTH);
        assertTrue(commands.isEmpty(), "removing absent side must not change machine control");
    }

}
