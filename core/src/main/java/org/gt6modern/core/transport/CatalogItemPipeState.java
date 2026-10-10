// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import java.util.Objects;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.sensor.SensorReading;

/**
 * Pure core-only state for one catalog ITEM_PIPE.
 *
 * <p>Capacity is expressed as successful stack movements per second, tracked per
 * 20-tick window ({@code floorDiv(gameTime, 20)}). A window is established lazily on
 * the first successful movement of that window; on that first movement the transfer
 * count is reset to zero before being incremented, so each new window starts fresh.
 *
 * <p>Input origin uses a settling gate: {@code receivedFrom} is the currently accepted
 * source side, {@code previousReceivedFrom} is the value carried over from the previous
 * 10-tick attempt boundary. A pipe only attempts at 10-tick boundaries and only when
 * both origins match, so a new source must survive one attempt boundary before it is
 * eligible. {@link #finishAttempt(boolean)} is invoked at every 10-tick boundary to
 * clear the origin when the inventory is empty and then promote the current origin to
 * the previous origin.
 *
 * <p>Side masks are explicit stable bits in {@link AttachmentSide#stableOrder()} order
 * (bit 0 = DOWN ... bit 5 = EAST), independent of enum ordinal.
 *
 * <p>This type performs no mutation from any query method. It holds no stacks, no
 * Minecraft types and no NBT; platform code wraps serialized snapshots in a versioned
 * envelope.
 */
public final class CatalogItemPipeState {

    private static final int SIDE_BITS = 6;
    private static final int ALL_SIDES_MASK = (1 << SIDE_BITS) - 1;

    private final int capacity;

    private long counterWindow = Long.MIN_VALUE;
    private int transfers = 0;
    private AttachmentSide receivedFrom = null;
    private AttachmentSide previousReceivedFrom = null;
    private int disabledInputs = 0;
    private int disabledOutputs = 0;

    /**
     * Creates state with the given per-second stack movement capacity.
     *
     * @param capacity positive number of successful stack movements per second
     * @throws IllegalArgumentException if {@code capacity} is not positive
     */
    public CatalogItemPipeState(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive: " + capacity);
        }
        this.capacity = capacity;
    }

    /** The configured per-second movement capacity. */
    public int capacity() {
        return capacity;
    }

    /**
     * Returns whether at least one movement is available in the window containing
     * {@code gameTime}. Pure query; never mutates state.
     */
    public boolean capacityAvailable(long gameTime) {
        return remainingCapacity(gameTime) > 0;
    }

    /**
     * Returns the remaining movement budget in the window containing {@code gameTime}.
     * Pure query; never mutates state. A future (or not-yet-established) window reports
     * the full capacity.
     */
    public long remainingCapacity(long gameTime) {
        long window = windowOf(gameTime);
        if (window != counterWindow) {
            return capacity;
        }
        return capacity - transfers;
    }

    /**
     * Returns the exact pure item progress projection for the window containing
     * {@code gameTime}: the number of stack movements already consumed in that window,
     * scaled by 64, paired with the configured capacity scaled by 64. Pure query;
     * never mutates state. A future (or not-yet-established) window reports zero
     * progress.
     *
     * @param gameTime the game time whose 20-tick window to project
     * @return the projected progress reading
     */
    public SensorReading progressReading(long gameTime) {
        return new SensorReading(
            ((long) capacity - remainingCapacity(gameTime)) * 64L,
            (long) capacity * 64L
        );
    }

    /**
     * Charges exactly one successful stack movement. Atomically rejects when the
     * current window is full. On the first successful movement of a new window the
     * window is established and the transfer count reset before incrementing.
     *
     * @return {@code true} if the movement was charged, {@code false} if full
     */
    public boolean recordTransfer(long gameTime) {
        long window = windowOf(gameTime);
        if (window == counterWindow && transfers >= capacity) {
            return false;
        }
        if (window != counterWindow) {
            counterWindow = window;
            transfers = 0;
        }
        transfers++;
        return true;
    }

    /** The currently accepted input origin, or {@code null} if unset. */
    public AttachmentSide receivedFrom() {
        return receivedFrom;
    }

    /** The origin promoted at the last 10-tick boundary, or {@code null} if unset. */
    public AttachmentSide previousReceivedFrom() {
        return previousReceivedFrom;
    }

    /**
     * Pure admission check for an input side.
     *
     * <p>Admission requires the side bit to be enabled and either the inventory to be
     * empty or the side to equal the current origin. Never mutates state.
     *
     * @param side the candidate input side; must not be {@code null}
     * @param inventoryEmpty whether the receiving inventory is currently empty
     */
    public boolean canAcceptFrom(AttachmentSide side, boolean inventoryEmpty) {
        Objects.requireNonNull(side, "side");
        if (isInputDisabled(side)) {
            return false;
        }
        return inventoryEmpty || side == receivedFrom;
    }

    /**
     * Records an input origin as part of an execution. If the inventory was empty the
     * origin is set to {@code side}; otherwise the origin is left unchanged.
     *
     * @param side the input side; must not be {@code null}
     * @param inventoryWasEmpty whether the inventory was empty before this input
     * @throws NullPointerException if {@code side} is {@code null}
     */
    public void recordInput(AttachmentSide side, boolean inventoryWasEmpty) {
        Objects.requireNonNull(side, "side");
        if (inventoryWasEmpty) {
            receivedFrom = side;
        }
    }

    /**
     * Returns whether {@code gameTime} is an attempt boundary (every 10 ticks).
     */
    public boolean isAttemptTick(long gameTime) {
        return Math.floorMod(gameTime, 10) == 0;
    }

    /**
     * Returns whether an attempt may proceed: an attempt tick, capacity available, and
     * the current origin already promoted to the previous origin (the settling gate).
     * The runtime additionally checks that the inventory is nonempty.
     */
    public boolean mayAttempt(long gameTime) {
        return isAttemptTick(gameTime)
            && capacityAvailable(gameTime)
            && previousReceivedFrom == receivedFrom;
    }

    /**
     * Runs at every 10-tick boundary. Clears the origin when the inventory is empty,
     * then promotes the current origin to the previous origin so it survives to the
     * next boundary.
     *
     * @param inventoryEmpty whether the inventory is empty at this boundary
     */
    public void finishAttempt(boolean inventoryEmpty) {
        if (inventoryEmpty) {
            receivedFrom = null;
        }
        previousReceivedFrom = receivedFrom;
    }

    /**
     * Cycles a side through open -&gt; input-only -&gt; output-only -&gt; closed -&gt; open.
     *
     * @param side the side to cycle; must not be {@code null}
     */
    public void cycleSideConfiguration(AttachmentSide side) {
        Objects.requireNonNull(side, "side");
        int bit = bitOf(side);
        boolean input = (disabledInputs & bit) != 0;
        boolean output = (disabledOutputs & bit) != 0;
        if (!input && !output) {
            // open -> input-only: disable output
            disabledOutputs |= bit;
        } else if (!input) {
            // input-only -> output-only: disable input, enable output
            disabledInputs |= bit;
            disabledOutputs &= ~bit;
        } else if (!output) {
            // output-only -> closed: disable output
            disabledOutputs |= bit;
        } else {
            // closed -> open: enable both
            disabledInputs &= ~bit;
            disabledOutputs &= ~bit;
        }
    }

    /** Returns whether input is disabled on {@code side}. */
    public boolean isInputDisabled(AttachmentSide side) {
        Objects.requireNonNull(side, "side");
        return (disabledInputs & bitOf(side)) != 0;
    }

    /** Returns whether output is disabled on {@code side}. */
    public boolean isOutputDisabled(AttachmentSide side) {
        Objects.requireNonNull(side, "side");
        return (disabledOutputs & bitOf(side)) != 0;
    }

    /** Stable input mask with one bit per side in {@link AttachmentSide#stableOrder()} order. */
    public int disabledInputs() {
        return disabledInputs;
    }

    /** Stable output mask with one bit per side in {@link AttachmentSide#stableOrder()} order. */
    public int disabledOutputs() {
        return disabledOutputs;
    }

    /** Captures an immutable copy of all independent state. */
    public Snapshot snapshot() {
        return new Snapshot(counterWindow, transfers, receivedFrom, previousReceivedFrom,
            disabledInputs, disabledOutputs);
    }

    /**
     * Restores state from a snapshot. Validates atomically: the transfer count must be
     * within {@code [0, capacity]} and masks must fit in six bits. Nothing is mutated
     * when the snapshot is invalid.
     *
     * @param snapshot the state to restore; must not be {@code null}
     * @throws IllegalArgumentException if the snapshot is invalid
     */
    public void restore(Snapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        if (snapshot.transfers() < 0 || snapshot.transfers() > capacity) {
            throw new IllegalArgumentException("transfers out of range: " + snapshot.transfers());
        }
        if ((snapshot.disabledInputs() & ~ALL_SIDES_MASK) != 0
                || (snapshot.disabledOutputs() & ~ALL_SIDES_MASK) != 0) {
            throw new IllegalArgumentException(
                "masks exceed six bits: inputs=" + snapshot.disabledInputs()
                    + " outputs=" + snapshot.disabledOutputs());
        }
        this.counterWindow = snapshot.counterWindow();
        this.transfers = snapshot.transfers();
        this.receivedFrom = snapshot.receivedFrom();
        this.previousReceivedFrom = snapshot.previousReceivedFrom();
        this.disabledInputs = snapshot.disabledInputs();
        this.disabledOutputs = snapshot.disabledOutputs();
    }

    private static long windowOf(long gameTime) {
        return Math.floorDiv(gameTime, 20);
    }

    private static int bitOf(AttachmentSide side) {
        return switch (side) {
            case DOWN -> 1;
            case UP -> 1 << 1;
            case NORTH -> 1 << 2;
            case SOUTH -> 1 << 3;
            case WEST -> 1 << 4;
            case EAST -> 1 << 5;
        };
    }

    /** Immutable snapshot of all independent {@link CatalogItemPipeState} fields. */
    public record Snapshot(
        long counterWindow,
        int transfers,
        AttachmentSide receivedFrom,
        AttachmentSide previousReceivedFrom,
        int disabledInputs,
        int disabledOutputs
    ) {
    }
}
