// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.recipe.*;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;

/** Off-side actual-stack inventory planning; all physical slot identities remain stable. */
final class UniversalProcessingInventory {
    private static final ItemStackRecipeAdapter ADAPTER=new ItemStackRecipeAdapter();
    private UniversalProcessingInventory() {}
    static List<ItemStack> inputs(BasicProcessingInventory inventory) {
        var result=new ArrayList<ItemStack>();
        for(int slot=0;slot<BasicProcessingInventory.INPUT_SLOTS;slot++) result.add(inventory.getStackInSlot(slot).copy());
        return List.copyOf(result);
    }
    static List<RecipeItemStack> semantic(List<ItemStack> items,HolderLookup.Provider registries) {
        return items.stream().map(stack->ADAPTER.toRecipeInput(stack,registries).orElseGet(RecipeItemStack::emptySlot)).toList();
    }
    static List<RecipeItemStack> remainders(UniversalProcessingRecipe recipe,List<RecipeItemAllocation> allocations,
            List<ItemStack> inputs,HolderLookup.Provider registries) {
        var result=new ArrayList<RecipeItemStack>();
        for(var allocation:allocations) {
            if(allocation.consumedCount()==0 || !recipe.itemInputs().get(allocation.ingredientIndex()).returnContainer()) continue;
            var remaining=inputs.get(allocation.slotIndex()).copyWithCount(1).getCraftingRemainingItem();
            if(remaining.isEmpty()) continue;
            var descriptor=ADAPTER.toRecipeInput(remaining,registries).orElseThrow();
            result.add(withCount(descriptor,Math.multiplyExact(descriptor.itemCount(),allocation.consumedCount())));
        }
        return List.copyOf(result);
    }
    static Optional<List<ItemStack>> outputs(BasicProcessingInventory inventory,List<RecipeItemStack> outputs,
            HolderLookup.Provider registries) {
        var planned=new ArrayList<ItemStack>();
        for(int slot=BasicProcessingInventory.OUTPUT_START;slot<BasicProcessingInventory.SLOT_COUNT;slot++)
            planned.add(inventory.getStackInSlot(slot).copy());
        for(var output:outputs) {
            var prototype=ADAPTER.toMinecraftOutput(withCount(output,1),registries);
            long remaining=output.itemCount();
            for(int slot=0;slot<planned.size() && remaining>0;slot++) {
                var current=planned.get(slot);
                if(current.isEmpty() || !ItemStack.isSameItemSameComponents(current,prototype)) continue;
                int room=Math.max(0,Math.min(inventory.getSlotLimit(slot+BasicProcessingInventory.OUTPUT_START),current.getMaxStackSize())-current.getCount());
                int count=Math.toIntExact(Math.min(remaining,room));
                current.grow(count);
                remaining-=count;
            }
            for(int slot=0;slot<planned.size() && remaining>0;slot++) {
                if(!planned.get(slot).isEmpty()) continue;
                int count=Math.toIntExact(Math.min(remaining,Math.min(prototype.getMaxStackSize(),inventory.getSlotLimit(slot+BasicProcessingInventory.OUTPUT_START))));
                planned.set(slot,prototype.copyWithCount(count));
                remaining-=count;
            }
            if(remaining>0) return Optional.empty();
        }
        return Optional.of(List.copyOf(planned));
    }
    static boolean inputsUnchanged(BasicProcessingInventory inventory,List<ItemStack> expected) {
        for(int slot=0;slot<expected.size();slot++) {
            var actual=inventory.getStackInSlot(slot);
            if(actual.getCount()!=expected.get(slot).getCount() || !ItemStack.isSameItemSameComponents(actual,expected.get(slot))) return false;
        }
        return true;
    }
    static void consume(BasicProcessingInventory inventory,List<ItemStack> expected,List<RecipeItemAllocation> allocations) {
        if(!inputsUnchanged(inventory,expected)) throw new IllegalStateException("Universal inputs changed after preflight");
        for(var allocation:allocations) {
            if(allocation.consumedCount()==0) continue;
            var stack=expected.get(allocation.slotIndex()).copy();
            stack.shrink(Math.toIntExact(allocation.consumedCount()));
            inventory.setStackInSlot(allocation.slotIndex(),stack);
        }
    }
    static void publishOutputs(BasicProcessingInventory inventory,List<ItemStack> planned) {
        for(int slot=0;slot<planned.size();slot++) inventory.setStackInSlot(slot+BasicProcessingInventory.OUTPUT_START,planned.get(slot));
    }
    static RecipeItemStack withCount(RecipeItemStack stack,long count) {
        return new RecipeItemStack(stack.itemId(),count,stack.tags(),stack.components(),stack.componentPatch(),stack.materialForm());
    }
}
