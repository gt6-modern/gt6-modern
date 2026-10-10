package org.gt6modern.neoforge.machine;

import java.util.Objects;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;


import org.gt6modern.core.machine.storage.MassStorageState;

/**
 * Immutable client-side projection of a {@link CatalogMassStorageRuntime}.
 *
 * <p>This type is used exclusively for client rendering and network sync.
 * It never performs authoritative writes and never mutates the runtime it is
 * captured from.</p>
 */
public final class MassStorageDisplayState {

    /** NBT schema version for serialization. */
    public static final int SCHEMA = 1;

    private static final String KEY_SCHEMA = "schema";
    private static final String KEY_WHOLE = "whole";
    private static final String KEY_SEALED = "sealed";
    private static final String KEY_FILTER = "filter";

    private final ItemStack filter;
    private final int whole;
    private final boolean sealed;

    /**
     * Constructor taking the runtime's mode directly as a boolean sealed flag.
     *
     * @param filter the filter stack; may be empty but must not be null
     * @param whole  the whole count; must be {@code >= 0}
     * @param sealed whether the storage is in the sealed mode
     */
    public MassStorageDisplayState(ItemStack filter, int whole, boolean sealed) {
        ItemStack normalized = normalizeFilter(filter);
        if (whole < 0) {
            throw new IllegalArgumentException("whole must be >= 0, got " + whole);
        }
        if (normalized.isEmpty() && whole != 0) {
            throw new IllegalArgumentException("empty filter requires whole == 0, got " + whole);
        }
        this.filter = normalized;
        this.whole = whole;
        this.sealed = sealed;
    }

    private static ItemStack normalizeFilter(ItemStack filter) {
        Objects.requireNonNull(filter, "filter");
        if (filter.isEmpty()) {
            return ItemStack.EMPTY;
        }
        return filter.copyWithCount(1);
    }

    /** @return a defensive copy of the filter stack; never null, may be empty. */
    public ItemStack filterStack() {
        return filter.isEmpty() ? ItemStack.EMPTY : filter.copyWithCount(1);
    }

    /** @return the whole count, always {@code >= 0}. */
    public int whole() {
        return whole;
    }

    /** @return whether the storage is sealed (equivalent to {@link MassStorageState#MODE_SEALED}). */
    public boolean sealed() {
        return sealed;
    }

    /**
     * Captures the current client-visible projection of the given runtime.
     *
     * @param runtime the runtime to capture; must not be null
     * @return an immutable projection
     */
    public static MassStorageDisplayState capture(CatalogMassStorageRuntime runtime) {
        Objects.requireNonNull(runtime, "runtime");
        ItemStack filter = runtime.filterStack();
        int whole = runtime.wholeCount();
        boolean sealed = (runtime.mode() & MassStorageState.MODE_SEALED) != 0;
        return new MassStorageDisplayState(filter, whole, sealed);
    }

    /**
     * Serializes this projection.
     *
     * <p>Schema is written as an int value. The filter compound is only written
     * when the filter is non-empty.</p>
     */
    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(KEY_SCHEMA, SCHEMA);
        tag.putInt(KEY_WHOLE, whole);
        tag.putBoolean(KEY_SEALED, sealed);
        if (!filter.isEmpty()) {
            tag.put(KEY_FILTER, filter.save(registries));
        }
        return tag;
    }

    /**
     * Deserializes a projection.
     *
     * <p>Required fields (schema, whole, sealed) are validated for presence and
     * type. Supported schema is {@code 1}. A present filter must be a compound
     * that parses to a non-empty stack. A missing filter yields an empty filter.</p>
     *
     * @throws IllegalArgumentException if required fields are missing, have the
     *         wrong type, the schema is unsupported, or the present filter is malformed
     */
    public static MassStorageDisplayState load(CompoundTag tag, HolderLookup.Provider registries) {
        Objects.requireNonNull(tag, "tag");
        Objects.requireNonNull(registries, "registries");

        if (!tag.contains(KEY_SCHEMA, Tag.TAG_INT)) {
            throw new IllegalArgumentException("missing or invalid schema");
        }
        int schema = tag.getInt(KEY_SCHEMA);
        if (schema != SCHEMA) {
            throw new IllegalArgumentException("unsupported schema: " + schema);
        }

        if (!tag.contains(KEY_WHOLE, Tag.TAG_INT)) {
            throw new IllegalArgumentException("missing or invalid whole");
        }
        int whole = tag.getInt(KEY_WHOLE);

        if (!tag.contains(KEY_SEALED, Tag.TAG_BYTE)) {
            throw new IllegalArgumentException("missing or invalid sealed");
        }
        boolean sealed = tag.getBoolean(KEY_SEALED);

        ItemStack filter = ItemStack.EMPTY;
        if (tag.contains(KEY_FILTER)) {
            if (!tag.contains(KEY_FILTER, Tag.TAG_COMPOUND)) {
                throw new IllegalArgumentException("filter is not a compound");
            }
            CompoundTag filterTag = tag.getCompound(KEY_FILTER);
            ItemStack parsed = ItemStack.parseOptional(registries, filterTag);
            if (parsed.isEmpty()) {
                throw new IllegalArgumentException("filter compound did not parse to a valid stack");
            }
            filter = parsed;
        }

        return new MassStorageDisplayState(filter, whole, sealed);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof MassStorageDisplayState other)) {
            return false;
        }
        return whole == other.whole
                && sealed == other.sealed
                && sameFilter(other.filter);
    }

    private boolean sameFilter(ItemStack other) {
        if (filter.isEmpty() && other.isEmpty()) {
            return true;
        }
        if (filter.isEmpty() || other.isEmpty()) {
            return false;
        }
        return ItemStack.isSameItemSameComponents(filter, other);
    }

    @Override
    public int hashCode() {
        int result = whole;
        result = 31 * result + Boolean.hashCode(sealed);
        result = 31 * result + (filter.isEmpty() ? 0 : ItemStack.hashItemAndComponents(filter));
        return result;
    }

    @Override
    public String toString() {
        return "MassStorageDisplayState[filter=" + filter
                + ", whole=" + whole
                + ", sealed=" + sealed + ']';
    }
}
