// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.gt6modern.core.machine.tool.ToolWork;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;

/** Inventory snapshots are validated in full before any input or exhaustion is committed. */
public final class ToolRecipeTransaction {
    private ToolRecipeTransaction() { }

    public static boolean mortar(Level level, BlockPos pos, Player player, InteractionHand hand) {
        return handRecipe(level, pos, player, hand, StarterRecipeMaps.MORTAR, 250.0F, false, () -> true, () -> { });
    }

    public static boolean sharpening(Level level, BlockPos pos, Player player, InteractionHand hand,
        java.util.function.BooleanSupplier machineUnchanged, Runnable commitMachineState) {
        return handRecipe(level, pos, player, hand, org.gt6modern.core.recipe.RecipeMapId.gt6Modern("sharpening"),
            10_000.0F, player.getAbilities().instabuild, machineUnchanged, commitMachineState);
    }

    private static boolean handRecipe(Level level, BlockPos pos, Player player, InteractionHand hand,
        org.gt6modern.core.recipe.RecipeMapId map, float exhaustionDivisor, boolean creative,
        java.util.function.BooleanSupplier machineUnchanged, Runnable commitMachineState) {
        if (level.isClientSide || !machineUnchanged.getAsBoolean()) return false;
        ItemStack held = player.getItemInHand(hand).copy();
        var adapter = new ItemStackRecipeAdapter();
        var input = adapter.toRecipeInput(held, level.registryAccess());
        if (input.isEmpty()) return false;
        var found = UniversalProcessingRecipeManager.instance().index(level.registryAccess()).findManual(
            map, List.of(input.get()), List.of(), 32
        );
        if (found.isEmpty()) return false;
        var match = found.get();
        var recipe = match.recipe();
        // A mortar has no tank; such a recipe cannot lose its fluid side through this consumer.
        if (!recipe.fluidInputs().isEmpty() || !recipe.fluidOutputs().isEmpty()) return false;
        long work;
        try {
            work = ToolWork.total(recipe.durationTicks(), recipe.energy().unitsPerTick());
        } catch (ArithmeticException invalidWork) {
            return false;
        }
        long consumed = 0;
        List<ItemStack> outputs = new ArrayList<>();
        for (var allocation : match.itemAllocations()) {
            if (allocation.slotIndex() != 0) return false;
            consumed = Math.addExact(consumed, allocation.consumedCount());
            if (!creative && recipe.itemInputs().get(allocation.ingredientIndex()).returnContainer()) {
                for (long n = 0; n < allocation.consumedCount(); n++) {
                    ItemStack remainder = held.copyWithCount(1).getCraftingRemainingItem();
                    if (!remainder.isEmpty()) outputs.add(remainder);
                }
            }
        }
        if (consumed > held.getCount()) return false;
        List<ItemStack> resolvedOutputs = new ArrayList<>();
        for (int i = 0; i < recipe.itemOutputs().size(); i++) {
            // Resolve every output before rolling or consuming; invalid registry/component data cannot half-commit.
            resolvedOutputs.add(adapter.toMinecraftOutput(recipe.itemOutputs().get(i), level.registryAccess()));
        }
        for (int i = 0; i < resolvedOutputs.size(); i++) {
            int chance = recipe.outputChances().get(i);
            if (chance >= 10_000) {
                outputs.add(resolvedOutputs.get(i));
            } else if (chance > 0) {
                // Recipe749–766 rolls each item, so a probabilistic stack may
                // yield a partial count; guaranteed outputs never advance RNG.
                int produced = 0;
                for (int item = 0; item < resolvedOutputs.get(i).getCount(); item++) {
                    if (level.random.nextInt(10_000) < chance) produced++;
                }
                if (produced > 0) outputs.add(resolvedOutputs.get(i).copyWithCount(produced));
            }
        }
        List<ItemStack> original = player.getInventory().items.stream().map(ItemStack::copy).toList();
        List<ItemStack> next = original.stream().map(ItemStack::copy).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        ItemStack nextHand = held.copy();
        if (!creative) nextHand.shrink(Math.toIntExact(consumed));
        if (hand == InteractionHand.MAIN_HAND) next.set(player.getInventory().selected, nextHand);
        List<ItemStack> overflow = new ArrayList<>();
        for (ItemStack output : outputs) {
            ItemStack remaining = output.copy();
            insert(next, remaining);
            if (!remaining.isEmpty()) overflow.add(remaining);
        }
        if (!ItemStack.matches(held, player.getItemInHand(hand))) return false;
        for (int i = 0; i < original.size(); i++) {
            if (!ItemStack.matches(original.get(i), player.getInventory().items.get(i))) return false;
        }
        // Legacy ST.give(..., true) drops overflow. If a world hook refuses one drop, undo all prepared drops.
        List<ItemEntity> spawned = new ArrayList<>();
        for (ItemStack stack : overflow) {
            ItemEntity entity = new ItemEntity(level, player.getX(), player.getY() + 0.5, player.getZ(), stack);
            entity.setNoPickUpDelay();
            if (!level.addFreshEntity(entity)) {
                spawned.forEach(ItemEntity::discard);
                return false;
            }
            spawned.add(entity);
        }
        // Entity hooks may have changed the inventory while preparing overflow.
        if (!ItemStack.matches(held, player.getItemInHand(hand))) {
            spawned.forEach(ItemEntity::discard);
            return false;
        }
        for (int i = 0; i < original.size(); i++) {
            if (!ItemStack.matches(original.get(i), player.getInventory().items.get(i))) {
                spawned.forEach(ItemEntity::discard);
                return false;
            }
        }
        if (!machineUnchanged.getAsBoolean()) {
            spawned.forEach(ItemEntity::discard);
            return false;
        }
        for (int i = 0; i < next.size(); i++) player.getInventory().items.set(i, next.get(i));
        if (hand == InteractionHand.OFF_HAND) player.setItemInHand(hand, nextHand);
        player.getInventory().setChanged();
        commitMachineState.run();
        if (!creative) player.causeFoodExhaustion(work / exhaustionDivisor);
        if (map.equals(StarterRecipeMaps.MORTAR)) level.playSound(null, pos, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
        return true;
    }

    private static void insert(List<ItemStack> inventory, ItemStack incoming) {
        for (ItemStack target : inventory) {
            if (!target.isEmpty() && ItemStack.isSameItemSameComponents(target, incoming)) {
                int amount = Math.min(incoming.getCount(), Math.max(0, target.getMaxStackSize() - target.getCount()));
                target.grow(amount);
                incoming.shrink(amount);
                if (incoming.isEmpty()) return;
            }
        }
        for (int i = 0; i < inventory.size(); i++) {
            if (inventory.get(i).isEmpty()) {
                int amount = Math.min(incoming.getCount(), incoming.getMaxStackSize());
                inventory.set(i, incoming.copyWithCount(amount));
                incoming.shrink(amount);
                if (incoming.isEmpty()) return;
            }
        }
    }
}
