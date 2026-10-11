// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.function.BooleanSupplier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Equipable;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.machine.MachineCatalogEntry;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

public final class CatalogLockerRuntime implements Container {

    public static final int SLOT_COUNT = 4;
    public static final int SLOT_LIMIT = 64;

    private static final int SCHEMA_VERSION = 1;
    private static final String TAG_SCHEMA = "schema_version";
    private static final String TAG_SIZE = "size";
    private static final String TAG_ITEMS = "Items";
    private static final String TAG_SLOT = "Slot";

    private final NonNullList<ItemStack> stacks = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private final Runnable changed;
    private final Predicate<Player> validPlayer;
    private final BooleanSupplier active;
    private IItemHandler wrapper;
    private static final EquipmentSlot[] SLOTS = {
        EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
    };

    private final ItemStackHandler internal4 = new ItemStackHandler(stacks) {
        @Override
        protected void validateSlotIndex(int slot) {
            CatalogLockerRuntime.validateSlotIndex(slot);
        }

        @Override
        public int getSlotLimit(int slot) {
            validateSlotIndex(slot);
            return SLOT_LIMIT;
        }

        @Override
        protected int getStackLimit(int slot, ItemStack stack) {
            Objects.requireNonNull(stack, "stack");
            return Math.min(SLOT_LIMIT, stack.getMaxStackSize());
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            validateSlotIndex(slot);
            return isValidForSlot(slot, stack);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            Objects.requireNonNull(stack, "stack");
            validateSlotIndex(slot);
            if (stack.isEmpty()) {
                return ItemStack.EMPTY;
            }
            // Work on an owned copy so the caller stack is never aliased or mutated.
            return super.insertItem(slot, stack.copy(), simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            validateSlotIndex(slot);
            if (amount <= 0) {
                return ItemStack.EMPTY;
            }
            return super.extractItem(slot, amount, simulate);
        }

        @Override
        protected void onContentsChanged(int slot) {
            CatalogLockerRuntime.this.setChanged();
        }

        @Override
        public void setSize(int size) {
            throw new UnsupportedOperationException("CatalogLockerRuntime has a fixed size of " + SLOT_COUNT);
        }

        @Override
        public void setStackInSlot(int slot, ItemStack stack) {
            // Route through the bounded Container setter so oversize or
            // caller-owned stacks are validated, copied and never aliased.
            CatalogLockerRuntime.this.setItem(slot, stack);
        }
    };

    public CatalogLockerRuntime(Runnable changed, Predicate<Player> validPlayer, BooleanSupplier active) {
        this.changed = Objects.requireNonNull(changed, "changed");
        this.validPlayer = Objects.requireNonNull(validPlayer, "validPlayer");
        this.active = Objects.requireNonNull(active, "active");
    }

    public IItemHandler itemHandler() {
		IItemHandler cached = wrapper;
		if (cached != null) return cached;
		wrapper = cached = new IItemHandler() {
			@Override
			public int getSlots() {
				return SLOT_COUNT;
			}

			@Override
			public ItemStack getStackInSlot(int slot) {
				validateSlotIndex(slot);
				if (!active.getAsBoolean()) return ItemStack.EMPTY;
				return stacks.get(slot).copy();
			}

			@Override
			public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                Objects.requireNonNull(stack, "stack");
				validateSlotIndex(slot);
				if (!active.getAsBoolean() || stack.isEmpty() || !isValidForSlot(slot, stack)) return stack;
				return internal4.insertItem(slot, stack, simulate);
			}

			@Override
			public ItemStack extractItem(int slot, int amount, boolean simulate) {
				validateSlotIndex(slot);
				if (!active.getAsBoolean() || amount <= 0) return ItemStack.EMPTY;
				return internal4.extractItem(slot, amount, simulate);
			}

			@Override
			public int getSlotLimit(int slot) {
				validateSlotIndex(slot);
				return 64;
			}

			@Override
			public boolean isItemValid(int slot, ItemStack stack) {
				validateSlotIndex(slot);
				if (!active.getAsBoolean()) return false;
				return isValidForSlot(slot, stack);
			}
		};
		return cached;
	}

    public static boolean handles(MachineCatalogEntry entry) {
        return entry != null && "MultiTileEntityLocker".equals(entry.legacyClass());
    }

    // ------------------------------------------------------------------
    // Container view
    // ------------------------------------------------------------------

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (!stacks.get(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        validateSlotIndex(slot);
        return stacks.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        validateSlotIndex(slot);
        ItemStack present = stacks.get(slot);
        if (present.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack removed = present.split(amount);
        if (present.isEmpty()) {
            stacks.set(slot, ItemStack.EMPTY);
        }
        if (!removed.isEmpty()) {
            setChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        validateSlotIndex(slot);
        ItemStack present = stacks.get(slot);
        if (present.isEmpty()) {
            return ItemStack.EMPTY;
        }
        stacks.set(slot, ItemStack.EMPTY);
        return present;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        validateSlotIndex(slot);
        Objects.requireNonNull(stack, "stack");
        if (stack.isEmpty()) {
            stacks.set(slot, ItemStack.EMPTY);
            setChanged();
            return;
        }
        int limit = Math.min(SLOT_LIMIT, stack.getMaxStackSize());
        if (stack.getCount() > limit) {
            throw new IllegalArgumentException(
                    "Stack count " + stack.getCount() + " exceeds slot limit " + limit + " at slot " + slot);
        }
        stacks.set(slot, stack.copy());
        setChanged();
    }

    @Override
    public int getMaxStackSize() {
        return SLOT_LIMIT;
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        return Math.min(SLOT_LIMIT, stack.getMaxStackSize());
    }

    @Override
    public void setChanged() {
        changed.run();
    }

    @Override
    public boolean stillValid(Player player) {
        return validPlayer.test(player);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        validateSlotIndex(slot);
        return isValidForSlot(slot, stack);
    }

    @Override
    public void clearContent() {
        boolean any = false;
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (!stacks.get(i).isEmpty()) {
                stacks.set(i, ItemStack.EMPTY);
                any = true;
            }
        }
        if (any) {
            setChanged();
        }
    }

    // ------------------------------------------------------------------
    // Persistence (versioned schema 1)
    // ------------------------------------------------------------------

    public CompoundTag save(HolderLookup.Provider registries) {
        ListTag items = new ListTag();
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack stack = stacks.get(slot);
            if (!stack.isEmpty()) {
                CompoundTag entry = new CompoundTag();
                entry.putInt(TAG_SLOT, slot);
                items.add(stack.save(registries, entry));
            }
        }
        CompoundTag tag = new CompoundTag();
        tag.putInt(TAG_SCHEMA, SCHEMA_VERSION);
        tag.putInt(TAG_SIZE, SLOT_COUNT);
        tag.put(TAG_ITEMS, items);
        return tag;
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        if (tag == null) {
            throw new IllegalArgumentException("Missing catalog locker tag");
        }
        if (!tag.contains(TAG_SCHEMA, Tag.TAG_INT) || tag.getInt(TAG_SCHEMA) != SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported catalog locker schema version");
        }
        if (!tag.contains(TAG_SIZE, Tag.TAG_INT) || tag.getInt(TAG_SIZE) != SLOT_COUNT) {
            throw new IllegalArgumentException("Unexpected catalog locker slot count");
        }
        if (!tag.contains(TAG_ITEMS, Tag.TAG_LIST)) {
            throw new IllegalArgumentException("Missing or wrongly typed catalog locker item list");
        }

        Tag rawItems = tag.get(TAG_ITEMS);
        if (!(rawItems instanceof ListTag items)) {
            throw new IllegalArgumentException("Missing or wrongly typed catalog locker item list");
        }
        // Reject nonempty lists whose element type is not compound. CompoundTag.getList
        // silently returns an empty list in that case, hiding malformed payloads.
        if (!items.isEmpty() && items.getElementType() != Tag.TAG_COMPOUND) {
            throw new IllegalArgumentException("Catalog chest item list is not compound-typed");
        }

        NonNullList<ItemStack> draft = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
        for (int i = 0; i < items.size(); i++) {
            Tag element = items.get(i);
            if (!(element instanceof CompoundTag entry)) {
                throw new IllegalArgumentException("Non-compound entry in catalog locker item list");
            }
            if (!entry.contains(TAG_SLOT, Tag.TAG_INT)) {
                throw new IllegalArgumentException("Missing slot index in catalog locker entry");
            }
            int slot = entry.getInt(TAG_SLOT);
            if (slot < 0 || slot >= SLOT_COUNT) {
                throw new IllegalArgumentException("Slot index out of range: " + slot);
            }
            if (!draft.get(slot).isEmpty()) {
                throw new IllegalArgumentException("Duplicate slot index in catalog locker: " + slot);
            }
            ItemStack parsed = ItemStack.parse(registries, entry).orElseThrow(
                    () -> new IllegalArgumentException("Invalid item stack in catalog locker slot " + slot));
            if (parsed.isEmpty()) {
                throw new IllegalArgumentException("Empty item stack in catalog locker slot " + slot);
            }
            int limit = Math.min(SLOT_LIMIT, parsed.getMaxStackSize());
            if (parsed.getCount() > limit) {
                throw new IllegalArgumentException(
                        "Stack count " + parsed.getCount() + " exceeds slot limit " + limit + " at slot " + slot);
            }
            draft.set(slot, parsed);
        }

        for (int i = 0; i < SLOT_COUNT; i++) {
            stacks.set(i, draft.get(i));
        }
        setChanged();
    }

    // ------------------------------------------------------------------
    // Removal handoff
    // ------------------------------------------------------------------

    public List<ItemStack> takeContentsForRemoval() {
        List<ItemStack> taken = new ArrayList<>();
        boolean any = false;
        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack present = stacks.get(i);
            if (!present.isEmpty()) {
                taken.add(present);
                stacks.set(i, ItemStack.EMPTY);
                any = true;
            }
        }
        if (any) {
            setChanged();
        }
        return taken;
    }

    // ------------------------------------------------------------------
    // Internals
    // ------------------------------------------------------------------

    private static void validateSlotIndex(int slot) {
        if (slot < 0 || slot >= SLOT_COUNT) {
            throw new IndexOutOfBoundsException("Slot " + slot + " not in range [0," + SLOT_COUNT + ")");
        }
    }

	static boolean isValidForSlot(int slot, ItemStack stack) {
		if (stack == null || stack.isEmpty()) return false;
		EquipmentSlot declared = SLOTS[slot];
		EquipmentSlot actual = stack.getEquipmentSlot();
		if (actual != null) return actual == declared;
		Equipable equipable = Equipable.get(stack);
		return equipable != null && equipable.getEquipmentSlot() == declared;
	}

	public boolean swapWith(Player player) {
		if (!active.getAsBoolean()) return false;
		if (player == null) return false;
		if (validPlayer != null && !validPlayer.test(player)) return false;
		if (player.level().isClientSide) return false;

		boolean any = false;
		for (int i = 0; i < SLOT_COUNT; i++) {
			EquipmentSlot equipment = SLOTS[i];
			ItemStack worn = player.getItemBySlot(equipment);
			ItemStack stored = stacks.get(i);
			if (!stored.isEmpty() && !stored.canEquip(equipment, player)) continue;

			ItemStack newStored = worn.copy();
			player.setItemSlot(equipment, stored.copy());
			stacks.set(i, newStored);
			any = true;
		}
		if (any) changed.run();
		return any;
	}
}
