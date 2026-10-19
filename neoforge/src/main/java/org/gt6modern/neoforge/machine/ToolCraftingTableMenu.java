// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.gt6modern.neoforge.registration.Gt6Menus;

/** Both source GUI views address the same 71 physical slots; holograms cannot be extracted. */
public final class ToolCraftingTableMenu extends AbstractContainerMenu {
    private final ToolCraftingTableBlockEntity table;
    private final boolean storage;
    private final int machineSlots;
    public static final int PREVIOUS_RESULT = 0;
    public static final int NEXT_RESULT = 1;
    public static final int TAKE_RESULT = 2;
    private static final int MAX_REVISION = (1 << 29) - 1;
    // Container data travels as signed shorts; each part stays below 32768.
    private final DataSlot revisionLow = DataSlot.standalone();
    private final DataSlot revisionHigh = DataSlot.standalone();
    private final ItemStackHandler resultPreview = new ItemStackHandler(1);
    private final DataSlot selectedIndex = DataSlot.standalone();
    private final DataSlot resultCount = DataSlot.standalone();
    private Collection<RecipeHolder<?>> recipeGeneration;
    private List<RecipeHolder<CraftingRecipe>> matchingRecipes = List.of();
    private List<ItemStack> validatedGrid = List.of();
    private int validatedWidth;
    private int validatedHeight;

    public ToolCraftingTableMenu(int id, Inventory playerInventory) {
        this(id, playerInventory, null, false);
    }
    public static ToolCraftingTableMenu storage(int id, Inventory playerInventory) {
        return new ToolCraftingTableMenu(id, playerInventory, null, true);
    }
    ToolCraftingTableMenu(int id, Inventory playerInventory, ToolCraftingTableBlockEntity table, boolean storage) {
        super(storage ? Gt6Menus.TOOL_CRAFTING_STORAGE.get() : Gt6Menus.TOOL_CRAFTING_TABLE.get(), id);
        this.table = table;
        this.storage = storage;
        ItemStackHandler inventory = table == null ? new ItemStackHandler(71) : table.inventory();
        if (storage) {
            for (int slot = 35; slot < 71; slot++) addSlot(new SlotItemHandler(inventory, slot,
                8 + (slot - 35) % 9 * 18, 18 + (slot - 35) / 9 * 18));
        } else {
            for (int slot = 0; slot < 16; slot++) addSlot(new SlotItemHandler(inventory, slot,
                7 + slot % 4 * 18, 8 + slot / 4 * 18));
            for (int slot = 16; slot < 21; slot++) addSlot(new SlotItemHandler(inventory, slot,
                80 + (slot - 16) * 18, 8));
            for (int slot = 21; slot < 30; slot++) addSlot(new SlotItemHandler(inventory, slot,
                80 + (slot - 21) % 3 * 18, 28 + (slot - 21) / 3 * 18));
            addSlot(new SlotItemHandler(inventory, 30, 135, 28) {
                @Override public int getMaxStackSize() { return 1; }
                @Override public boolean mayPlace(ItemStack stack) {
                    var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
                    return id.equals(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                        "gt6modern", "standalone_multi_item_random_tools_7010"))
                        || id.equals(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                            "gt6modern", "standalone_multi_item_random_tools_7011"))
                        || id.equals(org.gt6modern.neoforge.registration.Gt6Items.SELECTOR_TAG_ID)
                            && stack.getOrDefault(org.gt6modern.neoforge.registration.Gt6DataComponents
                                .SELECTOR_CONFIGURATION.get(), 0) >= 2
                            && stack.getOrDefault(org.gt6modern.neoforge.registration.Gt6DataComponents
                                .SELECTOR_CONFIGURATION.get(), 0) <= 9;
                }
            });
            addSlot(new SlotItemHandler(inventory, 33, 153, 28));
            addSlot(new SlotItemHandler(inventory, 34, 153, 64));
            addHologram(resultPreview, 0, 135, 64);
            addHologram(inventory, 32, 153, 46);
            addHologram(inventory, 32, 135, 46);
        }
        addDataSlot(selectedIndex);
        addDataSlot(resultCount);
        addDataSlot(revisionLow);
        addDataSlot(revisionHigh);
        machineSlots = slots.size();
        int playerTop = storage ? 104 : 94;
        for (int row = 0; row < 3; row++) for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, 9 + row * 9 + column, 8 + column * 18, playerTop + row * 18));
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(playerInventory, column,
            8 + column * 18, playerTop + 58));
    }
    private void addHologram(ItemStackHandler inventory, int slot, int x, int y) {
        addSlot(new SlotItemHandler(inventory, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean mayPickup(Player player) { return false; }
        });
    }
    public boolean storageView() { return storage; }
    public int selectedResultIndex() { return selectedIndex.get(); }
    public int matchingResultCount() { return resultCount.get(); }

    /** Existing container-button packet, with the displayed revision rather than a recipe supplied by the client. */
    public int resultRequest(int action) {
        if (action < PREVIOUS_RESULT || action > TAKE_RESULT) return -1;
        return (selectionRevision() << 2) | action;
    }
    private int selectionRevision() { return revisionLow.get() | (revisionHigh.get() << 15); }
    private void advanceRevision() {
        int next = Math.min(MAX_REVISION, selectionRevision() + 1);
        revisionLow.set(next & 32767);
        revisionHigh.set(next >>> 15);
    }

    private boolean sameGrid(CraftingInput input) {
        if (input.width() != validatedWidth || input.height() != validatedHeight
            || input.size() != validatedGrid.size()) return false;
        for (int slot = 0; slot < input.size(); slot++) {
            if (!ItemStack.matches(input.getItem(slot), validatedGrid.get(slot))) return false;
        }
        return true;
    }

    /** Cache matching work per menu/input and immutable RecipeManager generation. */
    private boolean refreshSelection() {
        if (storage || table == null || table.getLevel() == null || table.getLevel().isClientSide) return false;
        var level = table.getLevel();
        var manager = level.getRecipeManager();
        var input = ToolCraftingTransaction.selectionInput(table);
        // Pinned RecipeManager replaces its immutable byName map on apply/replaceRecipes;
        // getRecipes exposes that map's stable values view, without scanning every recipe.
        var generation = manager.getRecipes();
        boolean changed = generation != recipeGeneration || !sameGrid(input);
        if (!changed && !matchingRecipes.isEmpty()) {
            var selected = matchingRecipes.get(selectedIndex.get());
            changed = manager.byKey(selected.id()).orElse(null) != selected
                || !selected.value().matches(input, level)
                || !ItemStack.matches(resultPreview.getStackInSlot(0),
                    selected.value().assemble(input, level.registryAccess()));
        }
        if (!changed) return false;
        advanceRevision();
        recipeGeneration = generation;
        validatedWidth = input.width();
        validatedHeight = input.height();
        validatedGrid = input.items().stream().map(ItemStack::copy).toList();
        matchingRecipes = manager.getRecipesFor(RecipeType.CRAFTING, input, level).stream()
            .sorted(Comparator.comparing(holder -> holder.id().toString())).toList();
        int index = 0;
        var nativeDefault = manager.getRecipeFor(RecipeType.CRAFTING, input, level);
        if (nativeDefault.isPresent()) {
            for (int i = 0; i < matchingRecipes.size(); i++) {
                if (matchingRecipes.get(i).id().equals(nativeDefault.get().id())) { index = i; break; }
            }
        }
        selectedIndex.set(index);
        resultCount.set(matchingRecipes.size());
        updateSelectedPreview(input);
        return true;
    }

    private void updateSelectedPreview(CraftingInput input) {
        resultPreview.setStackInSlot(0, matchingRecipes.isEmpty() ? ItemStack.EMPTY
            : matchingRecipes.get(selectedIndex.get()).value().assemble(input, table.getLevel().registryAccess()));
    }

    boolean matchesSelectedOutput(ItemStack output) {
        return ItemStack.matches(output, resultPreview.getStackInSlot(0));
    }

    /** A stale click only refreshes the displayed result; it cannot buy an unseen replacement. */
    Optional<RecipeHolder<CraftingRecipe>> recipeForCraft(CraftingInput input) {
        if (storage || table == null || refreshSelection() || !sameGrid(input) || matchingRecipes.isEmpty())
            return Optional.empty();
        return Optional.of(matchingRecipes.get(selectedIndex.get()));
    }

    @Override public boolean clickMenuButton(Player player, int request) {
        if (storage || table == null || table.getLevel() == null || table.getLevel().isClientSide
            || player.containerMenu != this || !stillValid(player) || player.isSpectator() || request < 0) return false;
        int action = request & 3;
        int revision = request >>> 2;
        boolean refreshed = refreshSelection();
        // Vanilla container-click stateId mismatch does not reject clicked(). Only this
        // revision-bearing path can acquire output, including after an intervening broadcast.
        if (refreshed || revision == 0 || revision == MAX_REVISION || revision != selectionRevision()
            || action > TAKE_RESULT) {
            broadcastChanges();
            return false;
        }
        if (action == TAKE_RESULT) {
            boolean crafted = ToolCraftingTransaction.craft(table, player, this);
            if (crafted) advanceRevision();
            broadcastChanges();
            return crafted;
        }
        if (matchingRecipes.size() < 2) return false;
        selectedIndex.set(Math.floorMod(selectedIndex.get() + (action == NEXT_RESULT ? 1 : -1), matchingRecipes.size()));
        advanceRevision();
        updateSelectedPreview(ToolCraftingTransaction.selectionInput(table));
        broadcastChanges();
        return true;
    }

    @Override public void broadcastChanges() {
        refreshSelection();
        super.broadcastChanges();
    }
    @Override public void clicked(int slot, int button, ClickType click, Player player) {
        if (!storage && table != null && click == ClickType.PICKUP && button == 0 && slot == 34) {
            table.enableFlush();
            broadcastChanges();
            return;
        }
        if (!storage && table != null && click == ClickType.PICKUP && button == 0 && slot == 35) {
            table.sortGridIntoStorage();
            broadcastChanges();
            return;
        }
        if (!storage && table != null && slot >= 0 && slot < machineSlots
            && slots.get(slot).x == 135 && slots.get(slot).y == 64) {
            // Unversioned vanilla slot packets cannot authorize a selected output.
            broadcastChanges();
            return;
        }
        super.clicked(slot, button, click, player);
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (!storage && table != null && index == 30 && table.encodeBlueprint()) {
            broadcastChanges();
            return original;
        }
        boolean moved = index < machineSlots
            ? moveItemStackTo(stack, machineSlots, slots.size(), true)
            : moveItemStackTo(stack, 0, storage ? machineSlots : 21, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
    @Override public boolean stillValid(Player player) {
        return table == null || table.getLevel() != null
            && table.getLevel().getBlockEntity(table.getBlockPos()) == table
            && player.distanceToSqr(table.getBlockPos().getX() + .5, table.getBlockPos().getY() + .5,
                table.getBlockPos().getZ() + .5) <= 64;
    }
}
