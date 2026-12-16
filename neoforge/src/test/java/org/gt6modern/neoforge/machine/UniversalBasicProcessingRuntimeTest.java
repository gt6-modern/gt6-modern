// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.fluid.*;
import org.gt6modern.core.machine.*;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.junit.jupiter.api.Test;

class UniversalBasicProcessingRuntimeTest {
    private static final RegistryAccess REGISTRIES=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final MachineCatalogEntry MACHINE=MachineCatalog.loadDefault().getByLegacyId(20021).getFirst();
    private static final ItemStackRecipeAdapter ADAPTER=new ItemStackRecipeAdapter();

    @Test void actualRecipeIngredientAdmissionDoesNotAcceptEveryArbitraryItem() {
        var runtime=runtime();
        var recipe=recipe(List.of(ingredient(Items.APPLE,false)),new ItemStack(Items.PAPER),List.of(),1);
        var index=new UniversalRecipeIndex(List.of(recipe));
        runtime.tick(index,REGISTRIES);
        assertTrue(runtime.inventory().inputView().insertItem(0,new ItemStack(Items.APPLE),false).isEmpty());
        assertEquals(1,runtime.inventory().inputView().insertItem(1,new ItemStack(Items.DIAMOND),false).getCount());
        assertEquals(ProcessingTickEvent.COMPLETED,runtime.tick(index,REGISTRIES).event());
        assertTrue(runtime.inventory().getStackInSlot(0).isEmpty());
        assertTrue(runtime.inventory().getStackInSlot(BasicProcessingInventory.OUTPUT_START).is(Items.PAPER));
    }

    @Test void componentBearingPendingSurvivesBlockedOutputAndSchemaFourRestartExactlyOnce() {
        var output=new ItemStack(Items.APPLE);
        output.set(DataComponents.CUSTOM_NAME,Component.literal("Saved result"));
        output.remove(DataComponents.FOOD);
        var index=new UniversalRecipeIndex(List.of(recipe(List.of(ingredient(Items.STICK,false)),output,List.of(),2)));
        var runtime=runtime();
        runtime.inventory().setStackInSlot(0,new ItemStack(Items.STICK));
        assertEquals(ProcessingTickEvent.PROGRESSED,runtime.tick(index,REGISTRIES).event());
        fillOutputs(runtime);
        assertEquals(ProcessingTickEvent.OUTPUT_BLOCKED,runtime.tick(index,REGISTRIES).event());
        var saved=runtime.save(REGISTRIES);
        assertEquals(4,saved.getInt("schema_version"));
        var restored=runtime();
        restored.load(saved,REGISTRIES);
        restored.inventory().outputView().extractItem(0,64,false);
        var noRecipes=new UniversalRecipeIndex(List.of());
        assertEquals(ProcessingTickEvent.COMPLETED,restored.tick(noRecipes,REGISTRIES).event());
        assertTrue(ItemStack.isSameItemSameComponents(output,restored.inventory().getStackInSlot(BasicProcessingInventory.OUTPUT_START)));
        assertEquals(ProcessingTickEvent.IDLE,restored.tick(noRecipes,REGISTRIES).event());
        assertEquals(1,restored.inventory().getStackInSlot(BasicProcessingInventory.OUTPUT_START).getCount());
    }

    @Test void containerRemainderSharesOutputPreflightBeforeAnyItemsOrFluidAreConsumed() {
        var water=new FluidVolume(FluidId.parse("minecraft:water"),100);
        var recipe=recipe(List.of(ingredient(Items.MILK_BUCKET,true)),new ItemStack(Items.PAPER),List.of(water),1);
        var index=new UniversalRecipeIndex(List.of(recipe));
        var runtime=runtime();
        runtime.inventory().setStackInSlot(0,new ItemStack(Items.MILK_BUCKET));
        runtime.fluids().inputView().fill(new FluidStack(Fluids.WATER,100),IFluidHandler.FluidAction.EXECUTE);
        fillOutputs(runtime);
        runtime.inventory().outputView().extractItem(0,64,false);
        assertEquals(ProcessingTickEvent.IDLE,runtime.tick(index,REGISTRIES).event());
        assertTrue(runtime.inventory().getStackInSlot(0).is(Items.MILK_BUCKET));
        assertEquals(100,runtime.fluids().inputView().getFluidInTank(0).getAmount());
        runtime.inventory().outputView().extractItem(1,64,false);
        assertEquals(ProcessingTickEvent.COMPLETED,runtime.tick(index,REGISTRIES).event());
        assertTrue(runtime.inventory().getStackInSlot(0).isEmpty());
        assertEquals(0,runtime.fluids().inputView().getFluidInTank(0).getAmount());
        int buckets=0,papers=0;
        for(int slot=BasicProcessingInventory.OUTPUT_START;slot<BasicProcessingInventory.SLOT_COUNT;slot++) {
            var stack=runtime.inventory().getStackInSlot(slot);
            if(stack.is(Items.BUCKET)) buckets+=stack.getCount();
            if(stack.is(Items.PAPER)) papers+=stack.getCount();
        }
        assertEquals(1,buckets);
        assertEquals(1,papers);
    }

    @Test void legacyTickOverloadCannotDiscardRegistryAwarePendingItems() {
        var runtime=runtime();
        var index=new UniversalRecipeIndex(List.of(recipe(List.of(ingredient(Items.STICK,false)),new ItemStack(Items.PAPER),List.of(),2)));
        runtime.inventory().setStackInSlot(0,new ItemStack(Items.STICK));
        assertEquals(ProcessingTickEvent.PROGRESSED,runtime.tick(index,REGISTRIES).event());
        var before=runtime.state();
        assertThrows(IllegalStateException.class,()->runtime.tick(new RecipeIndex(List.of())));
        assertEquals(before,runtime.state());
        assertEquals(ProcessingTickEvent.COMPLETED,runtime.tick(index,REGISTRIES).event());
        assertTrue(runtime.inventory().getStackInSlot(BasicProcessingInventory.OUTPUT_START).is(Items.PAPER));
    }

    @Test void oldOuterSchemasDoNotRequireTheNewPendingField() {
        for(int schema:List.of(1,2)) {
            var original=runtime();
            original.inventory().setStackInSlot(0,new ItemStack(Items.STICK));
            var saved=original.save(REGISTRIES);
            saved.putInt("schema_version",schema);
            saved.remove("universal_pending_items");
            if(schema==1) saved.remove("recipe_selector");
            var loaded=runtime();
            loaded.load(saved,REGISTRIES);
            assertEquals(ProcessingPhase.IDLE,loaded.state().phase());
            assertTrue(loaded.inventory().getStackInSlot(0).is(Items.STICK));
            assertEquals(0,loaded.recipeSelector());
        }
    }

    @Test void physicalWelderTagPersistsAndNeverBecomesAPaidIngredient() {
        var entry = MachineCatalog.loadDefault().getByLegacyId(20331).getFirst();
        var config = BasicProcessingConfig.fromCatalog(entry);
        var index = new UniversalRecipeIndex(List.of(new UniversalProcessingRecipe(
            RecipeId.gt6Modern("b02/test/physical_welder_selector"), config.recipeMapId(),
            List.of(ingredient(Items.APPLE,false)),List.of(ADAPTER.toRecipeInput(new ItemStack(Items.PAPER),REGISTRIES).orElseThrow()),
            List.of(10000), List.of(), List.of(), 1, new EnergyRequirement(config.acceptedEnergyType(),0),
            0, new RecipeFlags(false,true,true), 10)));
        var runtime = new BasicProcessingMachineRuntime(entry,()->{});
        runtime.tick(index,REGISTRIES);
        var tag = selectorTag(10);
        assertTrue(runtime.inventory().inputView().insertItem(0,tag,false).isEmpty());
        assertTrue(runtime.inventory().inputView().insertItem(1,new ItemStack(Items.APPLE),false).isEmpty());
        var duplicate = selectorTag(9);
        assertTrue(runtime.inventory().inputView().insertItem(2,duplicate,false).isEmpty());
        assertEquals(ProcessingTickEvent.IDLE,runtime.tick(index,REGISTRIES).event());
        assertTrue(runtime.inventory().getStackInSlot(1).is(Items.APPLE));
        assertTrue(ItemStack.matches(duplicate,runtime.inventory().getStackInSlot(2)));
        runtime.inventory().setStackInSlot(2,ItemStack.EMPTY);

        var restored = new BasicProcessingMachineRuntime(entry,()->{});
        restored.load(runtime.save(REGISTRIES),REGISTRIES);
        assertEquals(10,restored.recipeSelector());
        assertEquals(ProcessingTickEvent.COMPLETED,restored.tick(index,REGISTRIES).event());
        assertTrue(ItemStack.matches(tag,restored.inventory().getStackInSlot(0)));
        assertTrue(restored.inventory().getStackInSlot(1).isEmpty(), "paid input slot shifted past tag");
        assertTrue(restored.inventory().getStackInSlot(BasicProcessingInventory.OUTPUT_START).is(Items.PAPER));
        assertEquals(ProcessingTickEvent.IDLE,restored.tick(index,REGISTRIES).event());
        assertEquals(1,restored.inventory().getStackInSlot(BasicProcessingInventory.OUTPUT_START).getCount());
    }

    private static ItemStack selectorTag(int value) {
        var tag = new ItemStack(org.gt6modern.neoforge.registration.Gt6Items.SELECTOR_TAG.get());
        tag.set(org.gt6modern.neoforge.registration.Gt6DataComponents.SELECTOR_CONFIGURATION.get(),value);
        return tag;
    }

    private static BasicProcessingMachineRuntime runtime() {return new BasicProcessingMachineRuntime(MACHINE,()->{});}
    private static RecipeIngredient ingredient(Item item,boolean container) {
        return new RecipeIngredient(new RecipeItemSelector.Item(NamespacedId.parse(BuiltInRegistries.ITEM.getKey(item).toString()),Map.of()),1,container);
    }
    private static UniversalProcessingRecipe recipe(List<RecipeIngredient> inputs,ItemStack output,List<FluidVolume> fluids,long ticks) {
        var config=BasicProcessingConfig.fromCatalog(MACHINE);
        return new UniversalProcessingRecipe(RecipeId.gt6Modern("f08/actual_machine"),config.recipeMapId(),inputs,
            List.of(ADAPTER.toRecipeInput(output,REGISTRIES).orElseThrow()),List.of(10000),fluids,List.of(),ticks,
            new EnergyRequirement(config.acceptedEnergyType(),0),0,new RecipeFlags(false,true,true));
    }
    private static void fillOutputs(BasicProcessingMachineRuntime runtime) {
        for(int slot=BasicProcessingInventory.OUTPUT_START;slot<BasicProcessingInventory.SLOT_COUNT;slot++)
            runtime.inventory().setStackInSlot(slot,new ItemStack(Items.COBBLESTONE,64));
    }
}
