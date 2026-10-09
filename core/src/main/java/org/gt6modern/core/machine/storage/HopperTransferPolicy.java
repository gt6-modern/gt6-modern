// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.storage;

import java.util.Objects;

import org.gt6modern.core.attachment.AttachmentSide;


/**
 * Pure-Java encoding of the pinned ordinary Hopper and Queue Hopper behaviour.
 * Owns mode, side permissions and scheduling decisions only; ItemStacks and
 * actual transfers belong to the platform.
 */
public final class HopperTransferPolicy {

    private static final int SCHEMA_VERSION = 1;
    private static final int COOLDOWN_AFTER_TRANSFER = 3;
    private static final int COOLDOWN_NO_TRANSFER = -1;

    private final boolean queue;
    private final int slots;

    private int mode;
    private boolean exactMode;
    private int cooldown;

    public HopperTransferPolicy(boolean queue, int slots) {
        if (queue ? slots < 2 : slots < 1) {
            throw new IllegalArgumentException("slots=" + slots + " for queue=" + queue);
        }
        this.queue = queue;
        this.slots = slots;
        this.mode = queue ? 64 : 0;
        this.exactMode = false;
        this.cooldown = COOLDOWN_AFTER_TRANSFER;
    }

    public boolean queue() {
        return queue;
    }

    public int slots() {
        return slots;
    }

    public int mode() {
        return mode;
    }

    public boolean exactMode() {
        return exactMode;
    }

    public void setMode(int mode) {
        int minimum = queue ? 1 : 0;
        if (mode < minimum || mode > 64) {
            throw new IllegalArgumentException("mode=" + mode);
        }
        this.mode = mode;
    }

    public void stepMode(boolean reverse) {
        int minimum = queue ? 1 : 0;
        mode = reverse ? (mode <= minimum ? 64 : mode - 1) : (mode >= 64 ? minimum : mode + 1);
    }

    public void toggleExactMode() {
        if (queue) {
            throw new IllegalStateException("queue hopper has no exact mode");
        }
        exactMode = !exactMode;
    }

    public int slotLimit() {
        if (queue) {
            return mode;
        }
        return mode <= 0 ? 64 : mode * Math.max(1, 64 / mode);
    }

    public int exportBudget() {
        return queue ? mode : 64;
    }

    public int minimumBatch() {
        if (queue) {
            return 1;
        }
        return mode > 0 ? mode : 1;
    }

    public int maximumBatch(int movedSoFar) {
        if (movedSoFar < 0) {
            throw new IllegalArgumentException("movedSoFar=" + movedSoFar);
        }
        int remaining = exportBudget() - movedSoFar;
        if (remaining <= 0) {
            return 0;
        }
        if (queue || mode == 0) {
            return remaining;
        }
        return remaining < mode ? 0 : mode;
    }

    public boolean stopAfterFirstTransfer() {
        return !queue && exactMode;
    }

    public int accessibleSlotCount() {
        return queue ? 2 : slots;
    }

    public int globalSlot(int viewSlot) {
        requireViewSlot(viewSlot);
        if (queue) {
            return viewSlot == 0 ? 0 : slots - 1;
        }
        return viewSlot;
    }

    private void requireGlobalSlot(int globalSlot) {
        if (globalSlot < 0 || globalSlot >= slots) {
            throw new IllegalArgumentException("globalSlot=" + globalSlot);
        }
    }

    private void requireViewSlot(int viewSlot) {
        if (viewSlot < 0 || viewSlot >= accessibleSlotCount()) {
            throw new IllegalArgumentException("viewSlot=" + viewSlot);
        }
    }

    public boolean canInsert(int globalSlot, AttachmentSide access, AttachmentSide facing) {
        requireGlobalSlot(globalSlot);
        Objects.requireNonNull(facing, "facing");
        if (queue) {
            return globalSlot == 0;
        }
        return !sameFace(access, facing);
    }

    public boolean canExtract(int globalSlot, AttachmentSide access, AttachmentSide facing, boolean internalLock) {
        requireGlobalSlot(globalSlot);
        Objects.requireNonNull(facing, "facing");
        if (queue) {
            return globalSlot == slots - 1 && (internalLock || !sameFace(access, facing));
        }
        return internalLock || !sameFace(access, facing);
    }

    private static boolean sameFace(AttachmentSide access, AttachmentSide facing) {
        return access != null && access == facing;
    }

    public boolean shouldAttempt(boolean inventoryChanged, boolean blockUpdated, boolean syncSecond,
            boolean redstoneLocked) {
        if (cooldown > 0) {
            cooldown--;
            return false;
        }
        if (redstoneLocked) {
            return false;
        }
        return cooldown == 0 || inventoryChanged || blockUpdated || syncSecond;
    }

    public void afterAttempt(int moved) {
        if (moved < 0) {
            throw new IllegalArgumentException("moved=" + moved);
        }
        cooldown = moved > 0 ? COOLDOWN_AFTER_TRANSFER : COOLDOWN_NO_TRANSFER;
    }

    public void adjacentChanged(AttachmentSide access, AttachmentSide facing) {
        Objects.requireNonNull(facing, "facing");
        if (access == AttachmentSide.UP) {
            if (cooldown < 0) {
                cooldown = 0;
            }
            return;
        }
        if (sameFace(access, facing) && cooldown < 0) {
            cooldown = 0;
        }
    }

    public Snapshot snapshot() {
        return new Snapshot(SCHEMA_VERSION, queue, slots, mode, exactMode);
    }

    public void restore(Snapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        if (snapshot.schemaVersion() != SCHEMA_VERSION) {
            throw new IllegalArgumentException("schemaVersion=" + snapshot.schemaVersion());
        }
        if (snapshot.queue() != queue) {
            throw new IllegalArgumentException("queue mismatch");
        }
        if (snapshot.slots() != slots) {
            throw new IllegalArgumentException("slots mismatch");
        }
        int restoredMode = snapshot.mode();
        int minimum = queue ? 1 : 0;
        if (restoredMode < minimum || restoredMode > 64) {
            throw new IllegalArgumentException("mode=" + restoredMode);
        }
        boolean restoredExact = snapshot.exactMode();
        if (queue && restoredExact) {
            throw new IllegalArgumentException("queue hopper has no exact mode");
        }
        this.mode = restoredMode;
        this.exactMode = restoredExact;
        this.cooldown = COOLDOWN_AFTER_TRANSFER;
    }

    public record Snapshot(int schemaVersion, boolean queue, int slots, int mode, boolean exactMode) {
    }
}
