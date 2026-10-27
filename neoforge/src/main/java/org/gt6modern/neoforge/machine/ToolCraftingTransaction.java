// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Actual RecipeManager crafting with all owned inputs, remainders and cursor space preflighted. */
public final class ToolCraftingTransaction {
    private ToolCraftingTransaction() { }
    private static List<ItemStack> snapshot(ToolCraftingTableBlockEntity table) {
        var stacks = new ArrayList<ItemStack>(71);
        for (int slot = 0; slot < 71; slot++) stacks.add(table.inventory().getStackInSlot(slot).copy());
        return stacks;
    }
    private static List<ItemStack> recipeGrid(ToolCraftingTableBlockEntity table, List<ItemStack> owned) {
        organizeSelectorGrid(owned);
        List<ItemStack> grid = new ArrayList<>(9);
        List<ItemStack> blueprint = table.blueprintGrid(owned);
        for (int slot = 0; slot < 9; slot++) {
            ItemStack physical = owned.get(21 + slot);
            grid.add(physical.isEmpty() ? blueprint.get(slot).copy() : physical.copy());
        }
        return grid;
    }
    static CraftingInput selectionInput(ToolCraftingTableBlockEntity table) {
        return CraftingInput.of(3, 3, recipeGrid(table, snapshot(table)));
    }
    public static ItemStack preview(ToolCraftingTableBlockEntity table) {
        var level = table.getLevel();
        if (level == null || level.isClientSide) return ItemStack.EMPTY;
        var input = CraftingInput.of(3, 3, recipeGrid(table, snapshot(table)));
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
            .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
    }
    public static boolean craft(ToolCraftingTableBlockEntity table, Player player, ToolCraftingTableMenu menu) {
        var level = table.getLevel();
        if (level == null || level.isClientSide || player.containerMenu != menu || !menu.stillValid(player) || player.isSpectator()) return false;
        List<ItemStack> original = snapshot(table);
        List<ItemStack> working = original.stream().map(ItemStack::copy)
            .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        var positioned = CraftingInput.ofPositioned(3, 3, recipeGrid(table, working));
        var input = positioned.input();
        var found = menu.recipeForCraft(input);
        if (found.isEmpty()) return false;
        ItemStack output = found.get().value().assemble(input, level.registryAccess());
        if (output.isEmpty() || !menu.matchesSelectedOutput(output)) return false;
        ItemStack cursor = menu.getCarried().copy();
        if (!cursor.isEmpty() && !ItemStack.isSameItemSameComponents(cursor, output)) return false;
        if ((long) cursor.getCount() + output.getCount() > output.getMaxStackSize()) return false;
        // The displayed grid selects the recipe, but stored tools may have different wear.
        // Preserve source per-slot supply/remainder order; an earlier remainder may supply a later slot.
        List<ItemStack> effective = input.items().stream().map(ItemStack::copy)
            .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        List<ItemStack> next = working.stream().map(ItemStack::copy)
            .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        List<ItemStack> playerOriginal = player.getInventory().items.stream().map(ItemStack::copy).toList();
        List<ItemStack> playerNext = playerOriginal.stream().map(ItemStack::copy)
            .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        List<ItemPlan> itemPlans = new ArrayList<>();
        List<FluidPlan> fluidPlans = new ArrayList<>();
        for (int row = 0; row < input.height(); row++) for (int column = 0; column < input.width(); column++) {
            int recipeSlot = column + row * input.width();
            int physicalSlot = 21 + column + positioned.left() + (row + positioned.top()) * 3;
            ItemStack remaining = ItemStack.EMPTY;
            int consumedSlot = physicalSlot;
            if (!input.getItem(recipeSlot).isEmpty()) {
                consumedSlot = supplyingSlot(next, physicalSlot, input.getItem(recipeSlot), candidate -> {
                    ItemStack previous = effective.set(recipeSlot, candidate.copyWithCount(1));
                    boolean valid = found.get().value().matches(
                        effectiveInput(positioned, effective), level);
                    effective.set(recipeSlot, previous);
                    return valid;
                });
                if (consumedSlot < 0) return false;
                ItemStack supplied = next.get(consumedSlot).copyWithCount(1);
                effective.set(recipeSlot, supplied);
                var actualInput = effectiveInput(positioned, effective);
                var remainders = found.get().value().getRemainingItems(actualInput);
                if (remainders.size() != input.size()) return false;
                remaining = remainders.get(recipeSlot).copy();
                FluidPlan refill = planFluidRefill(table, supplied, fluidPlans);
                if (refill != null) {
                    remaining = ItemStack.EMPTY;
                } else {
                    next.get(consumedSlot).shrink(1);
                }
            }
            if (!remaining.isEmpty()) {
                ItemPlan route = planAdjacentItem(table, remaining, itemPlans);
                if (route != null) {
                    remaining = ItemStack.EMPTY;
                }
            }
            insertSlot(next, consumedSlot, remaining);
            for (int slot = 70; slot >= 35 && !remaining.isEmpty(); slot--) insertSlot(next, slot, remaining);
            for (int slot = 20; slot >= 0 && !remaining.isEmpty(); slot--) insertSlot(next, slot, remaining);
            for (int slot = 0; slot < playerNext.size() && !remaining.isEmpty(); slot++) insertSlot(playerNext, slot, remaining);
            if (!remaining.isEmpty()) return false;
        }
        var actualInput = effectiveInput(positioned, effective);
        if (!found.get().value().matches(actualInput, level)
            || !ItemStack.matches(output, found.get().value().assemble(actualInput, level.registryAccess()))) return false;
        if (!ItemStack.matches(cursor, menu.getCarried())) return false;
        for (int slot = 0; slot < 71; slot++) {
            if (!ItemStack.matches(original.get(slot), table.inventory().getStackInSlot(slot))) return false;
        }
        for (int slot = 0; slot < playerOriginal.size(); slot++) {
            if (!ItemStack.matches(playerOriginal.get(slot), player.getInventory().items.get(slot))) return false;
        }
        for (FluidPlan plan : fluidPlans) {
            FluidStack simulated = plan.handler().drain(plan.stack(), IFluidHandler.FluidAction.SIMULATE);
            if (simulated.getAmount() != plan.stack().getAmount()
                || !FluidStack.isSameFluidSameComponents(simulated, plan.stack())) return false;
        }
        for (ItemPlan plan : itemPlans) {
            if (!plan.matchesHandler()) return false;
        }
        for (FluidPlan plan : fluidPlans) {
            FluidStack drained = plan.handler().drain(plan.stack(), IFluidHandler.FluidAction.EXECUTE);
            if (drained.getAmount() != plan.stack().getAmount()
                || !FluidStack.isSameFluidSameComponents(drained, plan.stack())) return false;
        }
        for (ItemPlan plan : itemPlans) {
            if (!plan.execute()) return false;
        }
        ItemStack nextCursor = output.copyWithCount(cursor.getCount() + output.getCount());
        for (int slot = 0; slot < 71; slot++) {
            if (slot != 31 && slot != 32) table.inventory().setStackInSlot(slot, next.get(slot));
        }
        for (int slot = 0; slot < playerNext.size(); slot++) player.getInventory().items.set(slot, playerNext.get(slot));
        menu.setCarried(nextCursor);
        player.getInventory().setChanged();
        table.setChanged();
        return true;
    }

    /** Rebuilds actual-supplier inputs without changing the physical source mould. */
    static CraftingInput effectiveInput(CraftingInput.Positioned positioned, List<ItemStack> effective) {
        var input = positioned.input();
        var physical = new ArrayList<ItemStack>(java.util.Collections.nCopies(9, ItemStack.EMPTY));
        for (int row = 0; row < input.height(); row++) for (int column = 0; column < input.width(); column++) {
            physical.set(column + positioned.left() + (row + positioned.top()) * 3,
                effective.get(column + row * input.width()));
        }
        return CraftingInput.of(3, 3, physical);
    }

    private static FluidPlan planFluidRefill(ToolCraftingTableBlockEntity table, ItemStack container,
                                             List<FluidPlan> plans) {
        var level = table.getLevel();
        if (level == null) return null;
        FluidStack request = FluidUtil.getFluidContained(container).orElse(FluidStack.EMPTY);
        if (request.isEmpty()) return null;
        for (Direction direction : Direction.values()) {
            Endpoint endpoint = new Endpoint(table.getBlockPos().relative(direction), direction.getOpposite());
            IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK,
                endpoint.pos(), endpoint.side());
            if (handler == null) continue;
            FluidPlan existing = findFluidPlan(plans, endpoint);
            if (existing != null) {
                if (!FluidStack.isSameFluidSameComponents(existing.stack(), request)) {
                    continue;
                }
                FluidStack combined = existing.stack().copyWithAmount(existing.stack().getAmount() + request.getAmount());
                FluidStack simulated = handler.drain(combined, IFluidHandler.FluidAction.SIMULATE);
                if (simulated.getAmount() == combined.getAmount()
                    && FluidStack.isSameFluidSameComponents(simulated, combined)) {
                    existing.setStack(combined);
                    return existing;
                }
                continue;
            }
            FluidStack simulated = handler.drain(request, IFluidHandler.FluidAction.SIMULATE);
            if (simulated.getAmount() == request.getAmount()
                && FluidStack.isSameFluidSameComponents(simulated, request)) {
                FluidPlan plan = new FluidPlan(endpoint, handler, request.copy());
                plans.add(plan);
                return plan;
            }
        }
        return null;
    }

    private static FluidPlan findFluidPlan(List<FluidPlan> plans, Endpoint endpoint) {
        for (FluidPlan plan : plans) if (plan.endpoint().equals(endpoint)) return plan;
        return null;
    }

    private static ItemPlan planAdjacentItem(ToolCraftingTableBlockEntity table, ItemStack stack,
                                             List<ItemPlan> plans) {
        var level = table.getLevel();
        if (level == null) return null;
        for (Direction direction : Direction.values()) {
            Endpoint endpoint = new Endpoint(table.getBlockPos().relative(direction), direction.getOpposite());
            IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK,
                endpoint.pos(), endpoint.side());
            if (handler == null) continue;
            ItemPlan plan = findItemPlan(plans, endpoint);
            boolean created = plan == null;
            if (created) plan = new ItemPlan(endpoint, handler);
            if (plan.reserve(stack)) {
                if (created) plans.add(plan);
                return plan;
            }
        }
        return null;
    }

    private static ItemPlan findItemPlan(List<ItemPlan> plans, Endpoint endpoint) {
        for (ItemPlan plan : plans) if (plan.endpoint().equals(endpoint)) return plan;
        return null;
    }

    private static final class ItemPlan {
        private final IItemHandler handler;
        private final Endpoint endpoint;
        private final List<ItemStack> expected = new ArrayList<>();
        private final List<ItemStack> planned = new ArrayList<>();
        private final List<SlotInsert> inserts = new ArrayList<>();

        private ItemPlan(Endpoint endpoint, IItemHandler handler) {
            this.endpoint = endpoint;
            this.handler = handler;
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack present = handler.getStackInSlot(slot).copy();
                expected.add(present);
                planned.add(present.copy());
            }
        }

        private IItemHandler handler() {
            return handler;
        }

        private Endpoint endpoint() {
            return endpoint;
        }

        private boolean reserve(ItemStack offered) {
            List<ItemStack> trial = planned.stream().map(ItemStack::copy)
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
            List<SlotInsert> additions = new ArrayList<>();
            ItemStack remaining = offered.copy();
            for (int slot = 0; slot < handler.getSlots() && !remaining.isEmpty(); slot++) {
                ItemStack virtual = trial.get(slot);
                if (!virtual.isEmpty() && !ItemStack.isSameItemSameComponents(virtual, remaining)) continue;
                ItemStack rejected = handler.insertItem(slot, remaining, true);
                int acceptedByHandler = remaining.getCount() - rejected.getCount();
                int limit = Math.min(handler.getSlotLimit(slot), remaining.getMaxStackSize());
                int room = limit - virtual.getCount();
                int accepted = Math.min(acceptedByHandler, room);
                if (accepted <= 0) continue;
                ItemStack inserted = remaining.copyWithCount(accepted);
                additions.add(new SlotInsert(slot, inserted));
                if (virtual.isEmpty()) trial.set(slot, inserted.copy()); else virtual.grow(accepted);
                remaining.shrink(accepted);
            }
            if (!remaining.isEmpty()) return false;
            planned.clear();
            planned.addAll(trial);
            inserts.addAll(additions);
            return true;
        }

        private boolean matchesHandler() {
            if (handler.getSlots() != expected.size()) return false;
            for (int slot = 0; slot < expected.size(); slot++) {
                if (!ItemStack.matches(expected.get(slot), handler.getStackInSlot(slot))) return false;
            }
            return true;
        }

        private boolean execute() {
            for (SlotInsert insert : inserts) {
                ItemStack remaining = handler.insertItem(insert.slot(), insert.stack(), false);
                if (!remaining.isEmpty()) return false;
            }
            return true;
        }
    }

    private record SlotInsert(int slot, ItemStack stack) { }
    private record Endpoint(BlockPos pos, Direction side) { }

    private static final class FluidPlan {
        private final IFluidHandler handler;
        private final Endpoint endpoint;
        private FluidStack stack;

        private FluidPlan(Endpoint endpoint, IFluidHandler handler, FluidStack stack) {
            this.endpoint = endpoint;
            this.handler = handler;
            this.stack = stack;
        }

        private IFluidHandler handler() {
            return handler;
        }

        private Endpoint endpoint() {
            return endpoint;
        }

        private FluidStack stack() {
            return stack;
        }

        private void setStack(FluidStack stack) {
            this.stack = stack;
        }
    }

    /** Source 213-222: transactionally consolidate the real grid before selector ghost expansion. */
    private static void organizeSelectorGrid(List<ItemStack> inventory) {
        ItemStack selector = inventory.get(30);
        if (!net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(selector.getItem()).equals(
            org.gt6modern.neoforge.registration.Gt6Items.SELECTOR_TAG_ID)) return;
        int configuration = selector.getOrDefault(
            org.gt6modern.neoforge.registration.Gt6DataComponents.SELECTOR_CONFIGURATION.get(), 0);
        if (configuration < 2 || configuration > 9) return;
        for (int source = 21; source <= 29; source++) {
            if (source == 24 || inventory.get(source).isEmpty()) continue;
            move(inventory, source, 24);
            for (int destination = 0; destination <= 15 && !inventory.get(source).isEmpty(); destination++) {
                if (ItemStack.isSameItemSameComponents(inventory.get(source), inventory.get(destination))) {
                    move(inventory, source, destination);
                }
            }
            for (int destination = 35; destination <= 70 && !inventory.get(source).isEmpty(); destination++) {
                if (ItemStack.isSameItemSameComponents(inventory.get(source), inventory.get(destination))) {
                    move(inventory, source, destination);
                }
            }
            for (int destination = 0; destination <= 15 && !inventory.get(source).isEmpty(); destination++) {
                if (inventory.get(destination).isEmpty()) move(inventory, source, destination);
            }
            for (int destination = 35; destination <= 70 && !inventory.get(source).isEmpty(); destination++) {
                if (inventory.get(destination).isEmpty()) move(inventory, source, destination);
            }
        }
    }

    private static void move(List<ItemStack> inventory, int source, int destination) {
        ItemStack moving = inventory.get(source);
        if (moving.isEmpty()) return;
        ItemStack present = inventory.get(destination);
        if (!present.isEmpty() && !ItemStack.isSameItemSameComponents(present, moving)) return;
        int room = moving.getMaxStackSize() - present.getCount();
        int amount = Math.min(room, moving.getCount());
        if (amount <= 0) return;
        if (present.isEmpty()) inventory.set(destination, moving.copyWithCount(amount)); else present.grow(amount);
        moving.shrink(amount);
        if (moving.isEmpty()) inventory.set(source, ItemStack.EMPTY);
    }
    /** Source 407-413: retain the last grid item while a matching supply exists. */
    private static int supplyingSlot(List<ItemStack> inventory, int ownGridSlot, ItemStack required,
                                     java.util.function.Predicate<ItemStack> accepts) {
        if (matchesSupply(inventory.get(ownGridSlot), required, 2) && accepts.test(inventory.get(ownGridSlot))) return ownGridSlot;
        for (int slot = 21; slot <= 29; slot++) {
            if (matchesSupply(inventory.get(slot), required, 2) && accepts.test(inventory.get(slot))) return slot;
        }
        for (int slot = 70; slot >= 35; slot--) {
            if (matchesSupply(inventory.get(slot), required, 1) && accepts.test(inventory.get(slot))) return slot;
        }
        for (int slot = 20; slot >= 0; slot--) {
            if (matchesSupply(inventory.get(slot), required, 1) && accepts.test(inventory.get(slot))) return slot;
        }
        for (int slot = 21; slot <= 29; slot++) {
            if (matchesSupply(inventory.get(slot), required, 1) && accepts.test(inventory.get(slot))) return slot;
        }
        return -1;
    }
    private static boolean matchesSupply(ItemStack available, ItemStack required, int minimum) {
        if (available.getCount() < minimum || !available.is(required.getItem())) return false;
        var requiredTool = ToolItemStateAdapter.read(required);
        var availableTool = ToolItemStateAdapter.read(available);
        if (requiredTool.isEmpty() || availableTool.isEmpty()) {
            return requiredTool.isEmpty() && availableTool.isEmpty()
                && ItemStack.isSameItemSameComponents(available, required);
        }
        var expected = requiredTool.orElseThrow();
        var actual = availableTool.orElseThrow();
        return expected.schemaVersion() == actual.schemaVersion()
            && expected.primaryMaterialId().equals(actual.primaryMaterialId())
            && expected.secondaryMaterialId().equals(actual.secondaryMaterialId())
            && expected.maximumDurability() == actual.maximumDurability()
            && expected.energyCapacity() == actual.energyCapacity()
            && expected.voltage() == actual.voltage()
            && expected.mode().equals(actual.mode());
    }
    private static void insertSlot(List<ItemStack> inventory, int slot, ItemStack incoming) {
        if (incoming.isEmpty()) return;
        ItemStack existing = inventory.get(slot);
        if (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(existing, incoming)) return;
        int amount = Math.min(incoming.getCount(), incoming.getMaxStackSize() - existing.getCount());
        if (amount <= 0) return;
        if (existing.isEmpty()) inventory.set(slot, incoming.copyWithCount(amount)); else existing.grow(amount);
        incoming.shrink(amount);
    }
}
