// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.machine.filter.FilterProfile;
import org.gt6modern.neoforge.registration.Gt6Menus;

/** Filter configuration samples are synchronized pictures, never an inventory. */
public final class FilterMenu extends AbstractContainerMenu {
    public static final String DISPLAY_TAG = "gt6modern:filter_display";
    public static final int GRID_SLOTS = 54;
    public static final int PREFIX_SLOTS = 1;
    public static final int WIDTH = 176;
    public static final int GRID_HEIGHT = 222;
    public static final int PREFIX_HEIGHT = 166;
    private final FilterRuntime runtime;
    private final Player owner;
    private final SimpleContainer snapshots;
    private final PrefixDisplayCache prefixDisplay;
    private final int ghostCount;
    private final int[] clientData = new int[4];
    private boolean closed;

    /** Client constructor for the 54-rule item, fluid and combined family. */
    public static FilterMenu new54(int id, Inventory inventory) {
        return new FilterMenu(id, inventory, null, false);
    }

    /** Client constructor for the single representative prefix family. */
    public static FilterMenu prefix1(int id, Inventory inventory) {
        return new FilterMenu(id, inventory, null, true);
    }

    public FilterMenu(int id, Inventory inventory, FilterRuntime runtime) {
        this(id, inventory, Objects.requireNonNull(runtime), runtime.profile().prefix());
    }

    private FilterMenu(int id, Inventory inventory, FilterRuntime runtime, boolean prefix) {
        super(prefix ? Gt6Menus.FILTER_PREFIX.get() : Gt6Menus.FILTER.get(), id);
        this.runtime = runtime;
        this.owner = inventory.player;
        this.ghostCount = prefix ? PREFIX_SLOTS : GRID_SLOTS;
        this.snapshots = new SimpleContainer(ghostCount);
        this.prefixDisplay = prefix && runtime != null
            ? new PrefixDisplayCache(() -> runtime.displayStack(0)) : null;
        this.clientData[1] = Direction.NORTH.get3DDataValue();
        this.clientData[2] = Direction.SOUTH.get3DDataValue();
        this.clientData[3] = (prefix ? FilterProfile.PREFIX : FilterProfile.ITEMS).ordinal();
        for (int i = 0; i < ghostCount; i++) {
            addSlot(new GhostSlot(snapshots, i,
                prefix ? 80 : 8 + i % 9 * 18,
                prefix ? 35 : 18 + i / 9 * 18));
        }
        int inventoryY = prefix ? 84 : 139;
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9,
                    8 + column * 18, inventoryY + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, inventoryY + 58));
        }
        for (int i = 0; i < clientData.length; i++) {
            final int index = i;
            addDataSlot(new DataSlot() {
                @Override public int get() { return synchronizedValue(index); }
                @Override public void set(int value) {
                    // Only vanilla client synchronization writes these values.
                    if (FilterMenu.this.runtime == null) clientData[index] = value;
                }
            });
        }
        refreshSnapshots();
    }

    private int synchronizedValue(int index) {
        if (runtime == null) return clientData[index];
        return switch (index) {
            case 0 -> runtime.state().inverted() ? 1 : 0;
            case 1 -> runtime.front().get3DDataValue();
            case 2 -> runtime.second().get3DDataValue();
            case 3 -> runtime.profile().ordinal();
            default -> throw new IndexOutOfBoundsException(index);
        };
    }

    public int ghostCount() { return ghostCount; }
    public boolean prefixMenu() { return ghostCount == PREFIX_SLOTS; }
    public boolean isGhostSlot(int index) { return index >= 0 && index < ghostCount; }
    public boolean inverted() { return synchronizedValue(0) != 0; }
    public Direction front() { return Direction.from3DDataValue(synchronizedValue(1)); }
    public Direction second() { return Direction.from3DDataValue(synchronizedValue(2)); }
    public FilterProfile profile() {
        int value = synchronizedValue(3);
        FilterProfile[] profiles = FilterProfile.values();
        return value >= 0 && value < profiles.length ? profiles[value]
            : prefixMenu() ? FilterProfile.PREFIX : FilterProfile.ITEMS;
    }

    private boolean canConfigure(Player player) {
        return runtime != null && player != null && player == owner && !closed
            && player.containerMenu == this && runtime.canUse(player);
    }

    @Override
    public boolean stillValid(Player player) {
        return !closed && player == owner
            && (runtime == null || player != null && runtime.canUse(player));
    }

    @Override
    public void clicked(int index, int button, ClickType type, Player player) {
        if (closed || player == null || player != owner || player.containerMenu != this) return;
        if (runtime != null && !canConfigure(player)) return;
        if (index >= slots.size() || index < 0 && index != SLOT_CLICKED_OUTSIDE) return;
        if (isGhostSlot(index)) {
            // Every other click kind is intercepted, including creative clone,
            // hotbar swaps, drop, drag and collect-all. None reaches vanilla.
            if (type != ClickType.QUICK_CRAFT) resetQuickCraft();
            if (runtime != null && type == ClickType.PICKUP && (button == 0 || button == 1)) {
                ItemStack held = getCarried();
                if (!held.isEmpty()) {
                    runtime.setItemRule(index, held.copyWithCount(1));
                } else if (prefixMenu() || button == 0) {
                    runtime.clearRule(index);
                } else {
                    runtime.relaxRule(index);
                }
                broadcastChanges();
            }
            return;
        }
        // Player inventory and outside clicks retain ordinary vanilla behavior.
        // GhostSlot's guards also exclude it from whole-menu drag/collect scans.
        super.clicked(index, button, type, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (!canConfigure(player) || index < ghostCount || index >= slots.size()) {
            return ItemStack.EMPTY;
        }
        // The prefix source has no shift-to-ghost action. Its normal click cycles
        // eligible prefixes, whereas the grid source copies the first missing rule.
        if (!prefixMenu()) {
            ItemStack sample = slots.get(index).getItem();
            if (!sample.isEmpty()) runtime.shiftCopy(sample.copyWithCount(1));
            broadcastChanges();
        }
        // No ownership transfer and no vanilla quick-move retry loop.
        return ItemStack.EMPTY;
    }

    @Override public boolean canDragTo(Slot slot) {
        return !(slot instanceof GhostSlot) && super.canDragTo(slot);
    }

    @Override public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return !(slot instanceof GhostSlot) && super.canTakeItemForPickAll(stack, slot);
    }

    private void refreshSnapshots() {
        if (runtime == null || closed) return;
        for (int i = 0; i < ghostCount; i++) {
            ItemStack current = prefixDisplay == null ? runtime.displayStack(i)
                : prefixDisplay.snapshot(runtime.state().prefix(), runtime.host().getLevel() == null
                    ? 0 : runtime.host().getLevel().getGameTime());
            ItemStack copy = current.isEmpty() ? ItemStack.EMPTY : current.copyWithCount(1);
            if (!ItemStack.matches(snapshots.getItem(i), copy)) snapshots.setItem(i, copy);
        }
    }

    @Override public void broadcastChanges() {
        refreshSnapshots();
        super.broadcastChanges();
    }

    @Override public void broadcastFullState() {
        refreshSnapshots();
        super.broadcastFullState();
    }

    @Override public void removed(Player player) {
        if (player != owner || closed) return;
        closed = true;
        if (prefixDisplay != null) prefixDisplay.clear();
        resetQuickCraft();
        // Vanilla returns only the real carried stack. Never clear/drop snapshots.
        super.removed(player);
    }

    /** One menu's render-only copy; provider changes are sampled each ten-tick cycle. */
    static final class PrefixDisplayCache {
        private final Supplier<ItemStack> display;
        private String prefix;
        private long bucket;
        private long lastTick;
        private ItemStack cached = ItemStack.EMPTY;

        PrefixDisplayCache(Supplier<ItemStack> display) {
            this.display = Objects.requireNonNull(display);
        }

        ItemStack snapshot(String prefix, long gameTime) {
            long currentBucket = Math.floorDiv(gameTime, 10);
            if (!prefix.equals(this.prefix) || bucket != currentBucket || gameTime < lastTick) {
                ItemStack resolved = prefix.isEmpty() ? ItemStack.EMPTY : display.get();
                cached = resolved.isEmpty() ? ItemStack.EMPTY : resolved.copyWithCount(1);
                this.prefix = prefix;
                bucket = currentBucket;
            }
            lastTick = gameTime;
            return cached.copy();
        }

        void clear() {
            prefix = null;
            cached = ItemStack.EMPTY;
        }
    }

    private static final class GhostSlot extends Slot {
        GhostSlot(SimpleContainer container, int index, int x, int y) {
            super(container, index, x, y);
        }
        @Override public boolean mayPlace(ItemStack stack) { return false; }
        @Override public boolean mayPickup(Player player) { return false; }
        @Override public int getMaxStackSize() { return 1; }
        @Override public ItemStack remove(int amount) { return ItemStack.EMPTY; }
        @Override public boolean isFake() { return true; }
    }
}
