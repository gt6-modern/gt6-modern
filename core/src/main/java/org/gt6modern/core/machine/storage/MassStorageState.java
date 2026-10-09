// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.storage;

import java.util.Objects;

/**
 * Pure generic state for a bounded legacy mass storage unit.
 *
 * <p>Semantics are inspired by the legacy {@code MultiTileEntityMassStorage}: a single logical
 * content keyed by an immutable identity {@code K}, split into a whole-item count
 * ({@code wholeCount}) and retained pending partial units ({@code partialUnits}). Partial units
 * are kept (not discarded) and later normalized into whole items by {@link #normalize()}, mirroring
 * the legacy {@code mPartialUnits} field and {@code updatePartialContent()}.
 *
 * <p>{@code unitsPerItem == 0} means an arbitrary, non-convertible item. Converted insertion
 * requires the caller to declare convertibility, both sides to have positive {@code unitsPerItem},
 * and free partial space before the request ({@code partialUnits < unitsPerItem}). The stored
 * identity {@code K} is authoritative and is never replaced by a converted request.
 *
 * <p>All arithmetic uses exact math; overflow rejects the whole request atomically. Mutating
 * operations validate on locals before assigning so failures never partially mutate state.
 * {@code K} is owned by the caller and must have consistent {@code equals}/{@code hashCode}.
 */
public final class MassStorageState<K> {

    /** Bit: automatically push whole ordinary contents downward (toward output side). */
    public static final int MODE_AUTO_OUTPUT = 1;
    /** Bit: allow clearing the filter when the storage is empty. */
    public static final int MODE_RESET_FILTER = 2;
    /** Bit: emit overflow beyond {@code capacity} to an adjacent inventory. */
    public static final int MODE_OVERFLOW = 4;
    /** Bit: sealed storage — no insertion, no extraction, no output. */
    public static final int MODE_SEALED = 8;

    /** Schema version emitted by {@link #snapshot()} and accepted by {@link #restore(Snapshot)}. */
    public static final int SCHEMA_VERSION = 1;

    /** Legacy headroom above {@code capacity} accepted for {@code wholeCount}. */
    public static final int HEADROOM = 256;

    private static final int MODE_MASK =
            MODE_AUTO_OUTPUT | MODE_RESET_FILTER | MODE_OVERFLOW | MODE_SEALED;

    private final int capacity;

    private K filter;
    private long unitsPerItem;
    private int wholeCount;
    private long partialUnits;
    private int mode;

    /**
     * Creates an empty storage.
     *
     * @param capacity maximum whole-item count; strictly positive and at most {@code Integer.MAX_VALUE - 256}
     */
    public MassStorageState(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be > 0");
        }
        if (capacity > Integer.MAX_VALUE - HEADROOM) {
            throw new IllegalArgumentException("capacity too large");
        }
        this.capacity = capacity;
    }

    /** @return the configured capacity. */
    public int capacity() {
        return capacity;
    }

    /** @return the effective maximum content size: {@code capacity} plus legacy headroom. */
    public int maxContent() {
        return (mode & MODE_OVERFLOW) != 0 ? capacity + HEADROOM : capacity;
    }

    /** @return {@code true} if a content key is currently set. */
    public boolean hasFilter() {
        return filter != null;
    }

    /** @return the current filter key, or {@code null} if none. */
    public K filter() {
        return filter;
    }

    /** @return units per whole item; {@code 0} means arbitrary / non-convertible. */
    public long unitsPerItem() {
        return unitsPerItem;
    }

    /** @return whole-item count. */
    public int wholeCount() {
        return wholeCount;
    }

    /** @return retained pending partial units. */
    public long partialUnits() {
        return partialUnits;
    }

    /** @return the raw mode bit mask. */
    public int mode() {
        return mode;
    }

    // ------------------------------------------------------------------
    // Snapshot / restore
    // ------------------------------------------------------------------

    /**
     * Immutable snapshot of the full state.
     *
     * @param schemaVersion must be {@link #SCHEMA_VERSION} on restore
     * @param capacity      must match the constructor capacity on restore
     * @param filter        nullable content key
     * @param unitsPerItem  units per whole item, {@code 0} if non-convertible
     * @param wholeCount    whole-item count, {@code >= 0}
     * @param partialUnits  retained pending partial units, {@code >= 0}
     * @param mode          mode bit mask
     */
    public record Snapshot<K>(
            int schemaVersion,
            int capacity,
            K filter,
            long unitsPerItem,
            int wholeCount,
            long partialUnits,
            int mode) {
    }

    /** @return an immutable snapshot of the current state. */
    public Snapshot<K> snapshot() {
        return new Snapshot<>(SCHEMA_VERSION, capacity, filter, unitsPerItem, wholeCount, partialUnits, mode);
    }

    /**
     * Validates {@code snapshot} completely, then replaces the current state. State is stored
     * verbatim; restore never normalizes or resets content.
     *
     * @throws IllegalArgumentException if the snapshot is invalid
     */
    public void restore(Snapshot<K> snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        if (snapshot.schemaVersion() != SCHEMA_VERSION) {
            throw new IllegalArgumentException("unknown schema version: " + snapshot.schemaVersion());
        }
        if (snapshot.capacity() != capacity) {
            throw new IllegalArgumentException("capacity mismatch: expected " + capacity
                    + " but was " + snapshot.capacity());
        }
        int restoredMode = snapshot.mode();
        if ((restoredMode & ~MODE_MASK) != 0) {
            throw new IllegalArgumentException("unknown mode bits: " + restoredMode);
        }
        long restoredUnits = snapshot.unitsPerItem();
        int restoredWhole = snapshot.wholeCount();
        long restoredPartial = snapshot.partialUnits();
        K restoredFilter = snapshot.filter();
        if (restoredUnits < 0) {
            throw new IllegalArgumentException("unitsPerItem must be >= 0");
        }
        if (restoredWhole < 0) {
            throw new IllegalArgumentException("wholeCount must be >= 0");
        }
        if (restoredWhole > capacity + HEADROOM) {
            throw new IllegalArgumentException("wholeCount exceeds maxContent");
        }
        if (restoredPartial < 0) {
            throw new IllegalArgumentException("partialUnits must be >= 0");
        }
        if (restoredFilter == null
                && (restoredWhole != 0 || restoredPartial != 0 || restoredUnits != 0)) {
            throw new IllegalArgumentException("null filter with non-empty contents");
        }
        if (restoredUnits == 0 && restoredPartial != 0) {
            throw new IllegalArgumentException("partialUnits without unitsPerItem");
        }
        if (restoredFilter != null && restoredWhole == 0 && restoredPartial == 0
                && (restoredMode & MODE_RESET_FILTER) != 0) {
            throw new IllegalArgumentException("non-canonical empty filter under RESET_FILTER");
        }

        // Validation complete; commit.
        this.filter = restoredFilter;
        this.unitsPerItem = restoredUnits;
        this.wholeCount = restoredWhole;
        this.partialUnits = restoredPartial;
        this.mode = restoredMode;
    }

    // ------------------------------------------------------------------
    // Mode
    // ------------------------------------------------------------------

    /**
     * Sets the mode bit mask, preserving all content. If empty and {@code MODE_RESET_FILTER}
     * is set, the (empty) filter is cleared.
     *
     * @param newMode the mode bit mask
     * @throws IllegalArgumentException if unknown bits are set
     */
    public void setMode(int newMode) {
        if ((newMode & ~MODE_MASK) != 0 || newMode < 0) {
            throw new IllegalArgumentException("unknown mode bits: " + newMode);
        }
        this.mode = newMode;
        resetEmptyFilter();
    }

    private void resetEmptyFilter() {
        if ((mode & MODE_RESET_FILTER) != 0 && wholeCount == 0 && partialUnits == 0) {
            filter = null;
            unitsPerItem = 0;
        }
    }

    // ------------------------------------------------------------------
    // Insertion
    // ------------------------------------------------------------------

    /**
     * Attempts to insert content.
     *
     * <p>An exact key match is always eligible except when sealed or full. The empty case sets
     * the filter and units and accepts {@code min(count, maxContent())} — an intentional modern
     * bound. Converted insertion requires {@code convertible == true}, positive {@code unitsPerItem}
     * on both sides, {@code wholeCount < maxContent()} and {@code partialUnits < unitsPerItem}
     * before the request. Converted input keeps the stored identity; whole units are normalized up
     * to {@code maxContent()} and any excess is preserved as partial units. Exact-key insertion never
     * changes the stored {@code unitsPerItem}.
     *
     * @param key         the content identity
     * @param itemUnits   units per item for this request; {@code 0} if non-convertible
     * @param count       number of whole items requested
     * @param convertible whether the caller declares the request convertible
     * @param simulate    if {@code true}, computes locally and leaves all state unchanged
     * @return the accepted whole-item count ({@code 0} if rejected)
     */
    public int insert(K key, long itemUnits, int count, boolean convertible, boolean simulate) {
        Objects.requireNonNull(key, "key");
        if (count <= 0 || itemUnits < 0 || (mode & MODE_SEALED) != 0) {
            return 0;
        }

        if (filter == null) {
            return applyEmptyInsert(key, itemUnits, count, simulate);
        }
        if (filter.equals(key)) {
            return applyExactInsert(itemUnits, count, simulate);
        }
        return applyConvertedInsert(key, itemUnits, count, convertible, simulate);
    }

    private int applyEmptyInsert(K key, long itemUnits, int count, boolean simulate) {
        int accepted = (int) Math.min((long) count, (long) maxContent());
        if (accepted <= 0) {
            return 0;
        }
        if (!simulate) {
            filter = key;
            unitsPerItem = itemUnits;
            wholeCount = accepted;
            partialUnits = 0;
        }
        return accepted;
    }

    private int applyExactInsert(long itemUnits, int count, boolean simulate) {
        int free = maxContent() - wholeCount;
        if (free <= 0) {
            return 0;
        }
        int accepted = Math.min(count, free);
        if (accepted <= 0) {
            return 0;
        }
        if (!simulate) {
            wholeCount += accepted;
        }
        return accepted;
    }

    private int applyConvertedInsert(K key, long itemUnits, int count, boolean convertible, boolean simulate) {
        if (!convertible || itemUnits <= 0 || unitsPerItem <= 0) {
            return 0;
        }
        if (wholeCount >= maxContent() || partialUnits >= unitsPerItem) {
            return 0;
        }

        long addedUnits;
        long totalPartial;
        long storedUnits = unitsPerItem;
        try {
            addedUnits = Math.multiplyExact(itemUnits, (long) count);
            totalPartial = Math.addExact(partialUnits, addedUnits);
        } catch (ArithmeticException e) {
            return 0;
        }

        int freeWhole = maxContent() - wholeCount;
        if (freeWhole <= 0) {
            return 0;
        }

        long wholeFromPartial = totalPartial / storedUnits;
        int wholeAccepted;
        long partialAccepted;
        if (wholeFromPartial >= freeWhole) {
            wholeAccepted = freeWhole;
            partialAccepted = totalPartial - (long) wholeAccepted * storedUnits;
        } else {
            wholeAccepted = (int) wholeFromPartial;
            partialAccepted = totalPartial % storedUnits;
        }

        if (!simulate) {
            // Identity is authoritative; keep the existing filter.
            wholeCount += wholeAccepted;
            partialUnits = partialAccepted;
        }
        return count;
    }

    // ------------------------------------------------------------------
    // Extraction
    // ------------------------------------------------------------------

    /**
     * Extracts whole items only. Sealed storage blocks extraction. Legacy decrement extraction
     * does not auto-normalize; pending units are left until {@link #normalize()}.
     *
     * @param amount   the requested whole-item count
     * @param simulate if {@code true}, leaves all state unchanged
     * @return the extracted whole-item count
     */
    public int extract(int amount, boolean simulate) {
        if (amount <= 0 || (mode & MODE_SEALED) != 0) {
            return 0;
        }
        int taken = Math.min(amount, wholeCount);
        if (taken <= 0) {
            return 0;
        }
        if (!simulate) {
            wholeCount -= taken;
            resetEmptyFilter();
        }
        return taken;
    }

    // ------------------------------------------------------------------
    // Normalization
    // ------------------------------------------------------------------

    /**
     * Moves accumulated partial units into whole items, bounded by {@link #maxContent()}.
     * Excess beyond capacity is retained as partial units. The host controls when this runs;
     * sealing does not gate it.
     *
     * @return the number of whole items produced
     */
    public int normalize() {
        if (unitsPerItem <= 0 || partialUnits < unitsPerItem) {
            return 0;
        }
        int freeWhole = maxContent() - wholeCount;
        if (freeWhole <= 0) {
            return 0;
        }
        long producible = partialUnits / unitsPerItem;
        int produced = (int) Math.min(producible, (long) freeWhole);
        if (produced <= 0) {
            return 0;
        }
        wholeCount += produced;
        partialUnits -= (long) produced * unitsPerItem;
        return produced;
    }

    // ------------------------------------------------------------------
    // Output helpers
    // ------------------------------------------------------------------

    /**
     * Computes how many whole items may be pushed to an output side. Auto-output takes
     * precedence over overflow; sealed yields {@code 0}.
     *
     * @param stackLimit the output stack limit
     * @return the bounded output amount
     */
    public int outputLimit(int stackLimit) {
        if ((mode & MODE_SEALED) != 0 || stackLimit <= 0) {
            return 0;
        }
        if ((mode & MODE_AUTO_OUTPUT) != 0) {
            return Math.min(wholeCount, stackLimit);
        }
        if ((mode & MODE_OVERFLOW) != 0) {
            int excess = wholeCount - capacity;
            return excess <= 0 ? 0 : Math.min(excess, stackLimit);
        }
        return 0;
    }

    /**
     * @return {@code true} if a bottom-side inventory may insert into this storage.
     *         False only when auto-output or sealed is set.
     */
    public boolean canInsertFromBottom() {
        return (mode & (MODE_AUTO_OUTPUT | MODE_SEALED)) == 0;
    }
    // Partial extraction / filter cleanup
    // ------------------------------------------------------------------

    /**
     * Extracts retained pending partial units only.
     *
     * <p>Nonpositive {@code units} or {@link #MODE_SEALED} yields {@code 0} with no mutation.
     * Simulate computes the bounded take and leaves all state unchanged.
     *
     * @param units    the requested partial units
     * @param simulate if {@code true}, leaves all state unchanged
     * @return the extracted partial units
     */
    public long extractPartial(long units, boolean simulate) {
        if (units <= 0 || (mode & MODE_SEALED) != 0) {
            return 0;
        }
        long taken = Math.min(units, partialUnits);
        if (taken <= 0) {
            return 0;
        }
        if (!simulate) {
            partialUnits -= taken;
            resetEmptyFilter();
        }
        return taken;
    }

    /**
     * Clears the content filter when the storage is fully empty.
     *
     * <p>Independent of {@link #MODE_RESET_FILTER}; mode is unchanged. Returns {@code false}
     * when sealed, when any whole or partial content remains, or when no filter is set.
     *
     * @return {@code true} if the filter was cleared
     */
    public boolean clearFilterIfEmpty() {
        if ((mode & MODE_SEALED) != 0 || wholeCount != 0 || partialUnits != 0 || filter == null) {
            return false;
        }
        filter = null;
        unitsPerItem = 0;
        return true;
    }

    // ------------------------------------------------------------------

}
