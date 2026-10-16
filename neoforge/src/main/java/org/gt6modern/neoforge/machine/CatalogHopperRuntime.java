// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

import org.gt6modern.core.machine.storage.HopperTransferPolicy;

/**
 * Hopper-like container backed by {@link HopperTransferPolicy}, exposing only
 * active-gated item handlers and strict inventory ownership.
 */
public class CatalogHopperRuntime extends SimpleContainer {

    private static final int SCHEMA_VERSION = 1;
    private static final String TAG_SCHEMA = "schema_version";
    private static final String TAG_SIZE = "size";
    private static final String TAG_ITEMS = "Items";
    private static final String TAG_SLOT = "Slot";



    private final HopperTransferPolicy policy;
    private final Runnable changed;
    private final Predicate<Player> validPlayer;
    private final Supplier<Direction> facing;
    private final BooleanSupplier active;

    private final EnumMap<Direction, IItemHandler> sideHandlers = new EnumMap<>(Direction.class);
    private IItemHandler unsidedHandler;
    private IItemHandler internalHandler;

    private boolean explosionApplied;
    private boolean inventoryChanged = false;
    private boolean blockUpdated = false;

    public CatalogHopperRuntime(boolean queue, int slots, Runnable changed,
                                Predicate<Player> validPlayer, Supplier<Direction> facing,
                                BooleanSupplier active) {
        super(slots);
        this.policy = new HopperTransferPolicy(queue, slots);
        this.changed = Objects.requireNonNull(changed, "changed");
        this.validPlayer = Objects.requireNonNull(validPlayer, "validPlayer");
        this.facing = Objects.requireNonNull(facing, "facing");
        this.active = Objects.requireNonNull(active, "active");

        this.unsidedHandler = new HopperItemHandler(this, this.policy, null,
                this.facing, this.active, false);
        this.internalHandler = new HopperItemHandler(this, this.policy, null,
                this.facing, this.active, true);
    }

    public final HopperTransferPolicy policy() {
        return this.policy;
    }

    public final IItemHandler itemHandler(Direction side) {
        if (side == null) {
            return this.unsidedHandler;
        }
        return this.sideHandlers.computeIfAbsent(side, s -> new HopperItemHandler(
                this, this.policy, s, this.facing, this.active, false));
    }

    public final IItemHandler internalItemHandler() {
        return this.internalHandler;
    }

    public final int getMode() {
        return this.policy.mode();
    }

    public final void setMode(int value) {
        if (value != this.policy.mode()) {
            this.policy.setMode(value);
            this.setChanged();
        }
    }

    public final void stepMode(boolean reverse) {
        this.policy.stepMode(reverse);
        this.setChanged();
    }

    public final void toggleExactMode() {
        this.policy.toggleExactMode();
        this.setChanged();
    }

    @Override
    public int getMaxStackSize() {
        return this.policy.slotLimit();
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        Objects.requireNonNull(stack);
        if (slot < 0 || slot >= this.getContainerSize()) {
            throw new IndexOutOfBoundsException("slot " + slot + " out of bounds");
        }
        int max = Math.min(64, stack.getMaxStackSize());
        if (stack.isEmpty()) {
            this.getItems().set(slot, ItemStack.EMPTY);
        } else if (stack.getCount() <= max) {
            this.getItems().set(slot, stack.copy());
        } else {
            throw new IllegalArgumentException("oversize stack for slot " + slot);
        }
        this.setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return this.validPlayer.test(player);
    }

    @Override
    public void setChanged() {
        this.inventoryChanged = true;
        super.setChanged();
        this.changed.run();
    }

    public final void blockUpdated() {
        this.blockUpdated = true;
    }

    public final void adjacentInventoryChanged(Direction access) {
        this.policy.adjacentChanged(
                access == null ? null
                        : org.gt6modern.core.attachment.AttachmentSide.valueOf(access.name()),
                org.gt6modern.core.attachment.AttachmentSide.valueOf(this.facing.get().name()));
    }

    public final int tick(boolean redstoneLocked, boolean syncSecond,
                          java.util.function.IntSupplier transfer) {
        Objects.requireNonNull(transfer, "transfer");
        if (!this.active.getAsBoolean()) {
            return 0;
        }
        int total = 0;
        try {
            boolean attempt = this.policy.shouldAttempt(
                    this.inventoryChanged, this.blockUpdated, syncSecond, redstoneLocked);
            if (attempt) {
                int transferred = transfer.getAsInt();
                if (transferred < 0) {
                    throw new IllegalArgumentException("negative transfer count");
                }
                this.policy.afterAttempt(transferred);
                total = transferred;
            }
            if (this.inventoryChanged && (this.policy.queue() || attempt)) {
                total += this.compact();
            }
            return total;
        } finally {
            this.inventoryChanged = false;
            this.blockUpdated = false;
        }
    }

    /** Source Base05Inventories: draw once per slot, including empty slots; trash selected
     * whole stacks into the existing global pool before ordinary removal scatters survivors.
     * This guard belongs to a single removal and is deliberately not persisted. */
    public final void applyExplosionLoss(net.minecraft.util.RandomSource random, EnderGarbageItemPool pool) {
        Objects.requireNonNull(random, "random");
        Objects.requireNonNull(pool, "pool");
        if (explosionApplied) return;
        explosionApplied = true;
        boolean any = false;
        for (int slot = 0; slot < getContainerSize(); slot++) {
            if (random.nextInt(3) != 0 && !getItems().get(slot).isEmpty()) {
                ItemStack stack = getItems().get(slot);
                pool.deposit(stack, stack.getCount());
                // Blacklisted items and saturated pool entries are still cleared by the source.
                getItems().set(slot, ItemStack.EMPTY);
                any = true;
            }
        }
        if (any) setChanged();
    }

    public final List<ItemStack> takeContentsForRemoval() {
        List<ItemStack> collected = new ArrayList<>();
        for (int i = 0; i < this.getContainerSize(); i++) {
            ItemStack stack = this.getItems().get(i);
            if (!stack.isEmpty()) {
                collected.add(stack);
                this.getItems().set(i, ItemStack.EMPTY);
            }
        }
        if (!collected.isEmpty()) {
            this.setChanged();
        }
        return collected;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        ListTag items = new ListTag();
        for (int slot = 0; slot < getContainerSize(); slot++) {
            ItemStack stack = getItems().get(slot);
            if (!stack.isEmpty()) {
                CompoundTag entry = new CompoundTag();
                entry.putInt(TAG_SLOT, slot);
                items.add(stack.save(registries, entry));
            }
        }
        CompoundTag tag = new CompoundTag();
        tag.putInt(TAG_SCHEMA, SCHEMA_VERSION);
        tag.putInt(TAG_SIZE, getContainerSize());
        tag.putBoolean("queue", policy.queue());
        tag.putInt("mode", policy.mode());
        tag.putBoolean("exact", policy.exactMode());
        tag.put(TAG_ITEMS, items);
        return tag;
    }

    /**
     * Loads versioned schema {@code 1} atomically. Any parse or validation
     * failure throws {@link IllegalArgumentException} and leaves the live
     * inventory, and the dirty callback, untouched. {@code Items} must be
     * present and a list; a nonempty list must be a list of compounds.
     */
    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        if (tag == null) {
            throw new IllegalArgumentException("Missing catalog hopper tag");
        }
        if (!tag.contains(TAG_SCHEMA, Tag.TAG_INT) || tag.getInt(TAG_SCHEMA) != SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported catalog hopper schema version");
        }
        if (!tag.contains(TAG_SIZE, Tag.TAG_INT) || tag.getInt(TAG_SIZE) != getContainerSize()) {
            throw new IllegalArgumentException("Unexpected catalog hopper slot count");
        }
        if (!tag.contains(TAG_ITEMS, Tag.TAG_LIST)) {
            throw new IllegalArgumentException("Missing or wrongly typed catalog hopper item list");
        }
        if (!tag.contains("queue", Tag.TAG_BYTE)) {
            throw new IllegalArgumentException("Missing or wrongly typed catalog hopper queue flag");
        }
        if (!tag.contains("mode", Tag.TAG_INT)) {
            throw new IllegalArgumentException("Missing or wrongly typed catalog hopper mode");
        }
        if (!tag.contains("exact", Tag.TAG_BYTE)) {
            throw new IllegalArgumentException("Missing or wrongly typed catalog hopper exact flag");
        }
        HopperTransferPolicy draftPolicy = new HopperTransferPolicy(policy.queue(), policy.slots());
        draftPolicy.restore(new HopperTransferPolicy.Snapshot(1, tag.getBoolean("queue"), getContainerSize(), tag.getInt("mode"), tag.getBoolean("exact")));

        Tag rawItems = tag.get(TAG_ITEMS);
        if (!(rawItems instanceof ListTag items)) {
            throw new IllegalArgumentException("Missing or wrongly typed catalog hopper item list");
        }
        // Reject nonempty lists whose element type is not compound. CompoundTag.getList
        // silently returns an empty list in that case, hiding malformed payloads.
        if (!items.isEmpty() && items.getElementType() != Tag.TAG_COMPOUND) {
            throw new IllegalArgumentException("Catalog hopper item list is not compound-typed");
        }

        NonNullList<ItemStack> draft = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < items.size(); i++) {
            Tag element = items.get(i);
            if (!(element instanceof CompoundTag entry)) {
                throw new IllegalArgumentException("Non-compound entry in catalog hopper item list");
            }
            if (!entry.contains(TAG_SLOT, Tag.TAG_INT)) {
                throw new IllegalArgumentException("Missing slot index in catalog hopper entry");
            }
            int slot = entry.getInt(TAG_SLOT);
            if (slot < 0 || slot >= getContainerSize()) {
                throw new IllegalArgumentException("Slot index out of range: " + slot);
            }
            if (!draft.get(slot).isEmpty()) {
                throw new IllegalArgumentException("Duplicate slot index in catalog hopper: " + slot);
            }
            ItemStack parsed = ItemStack.parse(registries, entry).orElseThrow(
                    () -> new IllegalArgumentException("Invalid item stack in catalog hopper slot " + slot));
            if (parsed.isEmpty()) {
                throw new IllegalArgumentException("Empty item stack in catalog hopper slot " + slot);
            }
            int limit = Math.min(64, parsed.getMaxStackSize());
            if (parsed.getCount() > limit) {
                throw new IllegalArgumentException(
                        "Stack count " + parsed.getCount() + " exceeds slot limit " + limit + " at slot " + slot);
            }
            draft.set(slot, parsed);
        }

        policy.restore(draftPolicy.snapshot());
        for (int i = 0; i < getContainerSize(); i++) {
            getItems().set(i, draft.get(i));
        }
        setChanged();
    }


    public int compact() {
        int n = getContainerSize();
        if (n < 2) return 0;
        int moved = 0;
        if (policy.queue()) {
            int passMoved;
            do {
                passMoved = 0;
                for (int i = 1; i < n; i++) {
                    passMoved += moveInside(i - 1, i);
                }
                moved += passMoved;
            } while (passMoved > 0);
        } else {
            for (int i = 0; i < n - 1; i++) {
                for (int j = i + 1; j < n; j++) {
                    ItemStack source = getItems().get(j);
                    if (source.isEmpty()) continue;
                    int threshold = Math.min(policy.slotLimit(), source.getMaxStackSize());
                    ItemStack dest = getItems().get(i);
                    if (dest.isEmpty() || (dest.getCount() < threshold
                            && ItemStack.isSameItemSameComponents(dest, source))) {
                        moved += moveInside(j, i);
                        ItemStack updated = getItems().get(i);
                        if (!updated.isEmpty() && updated.getCount() >= threshold) break;
                    }
                }
            }
        }
        if (moved > 0) setChanged();
        return moved;
    }

    private int moveInside(int from, int to) {
        NonNullList<ItemStack> items = getItems();
        ItemStack source = items.get(from);
        if (source.isEmpty()) return 0;
        ItemStack dest = items.get(to);
        if (!dest.isEmpty() && !ItemStack.isSameItemSameComponents(source, dest)) return 0;
        int itemLimit = Math.min(64, source.getMaxStackSize());
        int room = itemLimit - (dest.isEmpty() ? 0 : dest.getCount());
        int moved = Math.min(source.getCount(), Math.min(policy.slotLimit(), Math.max(0, room)));
        if (moved <= 0) return 0;
        ItemStack newSource = source.getCount() == moved ? ItemStack.EMPTY : source.copyWithCount(source.getCount() - moved);
        ItemStack newDest = dest.isEmpty() ? source.copyWithCount(moved) : dest.copyWithCount(dest.getCount() + moved);
        items.set(from, newSource);
        items.set(to, newDest);
        return moved;
    }

public int addSnowball() {
    if (!active.getAsBoolean()) {
        return 0;
    }
    ItemStack snow = new ItemStack(net.minecraft.world.item.Items.SNOWBALL);
    int last = getContainerSize() - 1;
    for (int slot = last; slot >= (policy.queue() ? last : 0); slot--) {
        ItemStack existing = getItem(slot);
        if (existing.isEmpty()) {
            setItem(slot, snow);
            return 1;
        }
        if (ItemStack.isSameItemSameComponents(existing, snow) && existing.getCount() < Math.min(policy.slotLimit(), snow.getMaxStackSize())) {
            setItem(slot, existing.copyWithCount(existing.getCount() + 1));
            return 1;
        }
    }
    return 0;
}
}
