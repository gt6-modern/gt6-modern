// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.storage;

import org.gt6modern.core.attachment.AttachmentSide;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HopperTransferPolicyTest {

    @Test
    void defaultsAndBounds() {
        HopperTransferPolicy normal = new HopperTransferPolicy(false, 64);
        assertEquals(0, normal.mode());
        assertFalse(normal.exactMode());
        assertTrue(normal.queue() == false);
        assertEquals(64, normal.slots());

        HopperTransferPolicy queue = new HopperTransferPolicy(true, 2);
        assertTrue(queue.queue());
        assertEquals(2, queue.slots());

        assertThrows(IllegalArgumentException.class, () -> new HopperTransferPolicy(false, 0));
        assertThrows(IllegalArgumentException.class, () -> new HopperTransferPolicy(true, 1));
        assertThrows(IllegalArgumentException.class, () -> new HopperTransferPolicy(false, -1));
        assertThrows(IllegalArgumentException.class, () -> new HopperTransferPolicy(true, 0));
    }

    @Test
    void wrapModes() {
        HopperTransferPolicy normal = new HopperTransferPolicy(false, 64);
        normal.setMode(0);
        normal.stepMode(true); // reverse wraps 0 -> 64
        assertEquals(64, normal.mode());
        normal.stepMode(false); // forward wraps 64 -> minimum
        assertEquals(0, normal.mode());

        HopperTransferPolicy queue = new HopperTransferPolicy(true, 64);
        queue.setMode(1);
        queue.stepMode(true); // reverse wraps 1 -> 64
        assertEquals(64, queue.mode());
        queue.stepMode(false); // forward wraps 64 -> minimum
        assertEquals(1, queue.mode());

        assertThrows(IllegalArgumentException.class, () -> normal.setMode(65));
        assertThrows(IllegalArgumentException.class, () -> queue.setMode(0));
        assertThrows(IllegalArgumentException.class, () -> queue.setMode(65));
    }

    @Test
    void slotLimitRounding() {
        HopperTransferPolicy normal = new HopperTransferPolicy(false, 64);
        normal.setMode(0);
        assertEquals(64, normal.slotLimit());
        normal.setMode(3);
        assertEquals(63, normal.slotLimit());
        normal.setMode(33);
        assertEquals(33, normal.slotLimit());

        HopperTransferPolicy queue = new HopperTransferPolicy(true, 64);
        queue.setMode(5);
        assertEquals(5, queue.slotLimit());
    }

    @Test
    void queueSlotViewMapping() {
        HopperTransferPolicy normal = new HopperTransferPolicy(false, 12);
        assertEquals(12, normal.accessibleSlotCount());
        assertEquals(0, normal.globalSlot(0));
        assertEquals(5, normal.globalSlot(5));

        HopperTransferPolicy queue = new HopperTransferPolicy(true, 12);
        assertEquals(2, queue.accessibleSlotCount());
        assertEquals(0, queue.globalSlot(0));
        assertEquals(11, queue.globalSlot(1));

        assertThrows(IllegalArgumentException.class, () -> queue.globalSlot(2));
        assertThrows(IllegalArgumentException.class, () -> queue.globalSlot(-1));
        assertThrows(IllegalArgumentException.class, () -> normal.globalSlot(12));
    }

    @Test
    void sidePermissions() {
        HopperTransferPolicy normal = new HopperTransferPolicy(false, 64);
        AttachmentSide access = AttachmentSide.DOWN;
        AttachmentSide facing = AttachmentSide.UP;
        assertTrue(normal.canInsert(0, access, facing));
        assertTrue(normal.canInsert(0, null, facing));
        assertTrue(normal.canExtract(0, access, facing, false));
        assertTrue(normal.canExtract(0, null, facing, false));
        assertFalse(normal.canInsert(0, access, access));
        assertFalse(normal.canExtract(0, access, access, false));
        assertTrue(normal.canExtract(0, access, access, true)); // internalLock bypasses side
        assertThrows(NullPointerException.class, () -> normal.canInsert(0, access, null));
        assertThrows(NullPointerException.class, () -> normal.canExtract(0, access, null, false));

        HopperTransferPolicy queue = new HopperTransferPolicy(true, 8);
        assertTrue(queue.canInsert(0, AttachmentSide.NORTH, AttachmentSide.SOUTH));
        assertFalse(queue.canInsert(1, AttachmentSide.NORTH, AttachmentSide.SOUTH));
        assertTrue(queue.canExtract(7, AttachmentSide.NORTH, AttachmentSide.SOUTH, false));
        assertFalse(queue.canExtract(0, AttachmentSide.NORTH, AttachmentSide.SOUTH, false));
        assertFalse(queue.canExtract(7, AttachmentSide.NORTH, AttachmentSide.NORTH, false));
        assertTrue(queue.canExtract(7, AttachmentSide.NORTH, AttachmentSide.NORTH, true)); // lock bypass
    }

    @Test
    void internalLockBypass() {
        HopperTransferPolicy queue = new HopperTransferPolicy(true, 8);
        AttachmentSide access = AttachmentSide.WEST;
        AttachmentSide facing = AttachmentSide.EAST;
        assertFalse(queue.canExtract(7, access, access, false));
        assertTrue(queue.canExtract(7, access, access, true));

        HopperTransferPolicy normal = new HopperTransferPolicy(false, 64);
        assertFalse(normal.canExtract(0, access, access, false));
        assertTrue(normal.canExtract(0, access, access, true));
        // lock does not affect insertion
        assertFalse(normal.canInsert(0, access, access));
    }

    @Test
    void budgetAndBatches() {
        HopperTransferPolicy normal = new HopperTransferPolicy(false, 4);
        normal.setMode(0);
        assertEquals(64, normal.exportBudget());
        assertEquals(1, normal.minimumBatch());
        assertEquals(64, normal.maximumBatch(0));
        assertEquals(1, normal.maximumBatch(63));
        assertEquals(0, normal.maximumBatch(64));
        assertThrows(IllegalArgumentException.class, () -> normal.maximumBatch(-1));

        HopperTransferPolicy mode10 = new HopperTransferPolicy(false, 4);
        mode10.setMode(10);
        assertEquals(64, mode10.exportBudget());
        assertEquals(10, mode10.minimumBatch());
        assertEquals(10, mode10.maximumBatch(0));
        assertEquals(10, mode10.maximumBatch(50));
        assertEquals(0, mode10.maximumBatch(60));

        HopperTransferPolicy queue = new HopperTransferPolicy(true, 4);
        queue.setMode(20);
        assertEquals(20, queue.exportBudget());
        assertEquals(1, queue.minimumBatch());
        assertEquals(20, queue.maximumBatch(0));
        assertEquals(15, queue.maximumBatch(5));
        assertEquals(0, queue.maximumBatch(20));
    }

    @Test
    void exactModeAndStopAfterFirst() {
        HopperTransferPolicy normal = new HopperTransferPolicy(false, 64);
        normal.setMode(10);
        assertFalse(normal.exactMode());
        assertFalse(normal.stopAfterFirstTransfer());
        normal.toggleExactMode();
        assertTrue(normal.exactMode());
        assertTrue(normal.stopAfterFirstTransfer());
        normal.toggleExactMode();
        assertFalse(normal.exactMode());
        assertFalse(normal.stopAfterFirstTransfer());

        HopperTransferPolicy queue = new HopperTransferPolicy(true, 8);
        assertThrows(IllegalStateException.class, queue::toggleExactMode);
    }

    @Test
    void cooldownThreeAndScheduler() {
        HopperTransferPolicy normal = new HopperTransferPolicy(false, 64);
        // first three shouldAttempt calls return false while decrementing cooldown
        assertFalse(normal.shouldAttempt(false, false, false, false));
        assertFalse(normal.shouldAttempt(false, false, false, false));
        assertFalse(normal.shouldAttempt(false, false, false, false));
        // 4th eligible if not redstone locked
        assertTrue(normal.shouldAttempt(false, false, false, false));

        // afterAttempt(1) resets cooldown to 3
        normal.afterAttempt(1);
        assertFalse(normal.shouldAttempt(false, false, false, false));
        assertFalse(normal.shouldAttempt(false, false, false, false));
        assertFalse(normal.shouldAttempt(false, false, false, false));
        assertTrue(normal.shouldAttempt(false, false, false, false));

        // afterAttempt(0) sets -1, no events => false
        normal.afterAttempt(0);
        assertFalse(normal.shouldAttempt(false, false, false, false));
        // waking events
        assertTrue(normal.shouldAttempt(true, false, false, false));
        normal.afterAttempt(0);
        assertTrue(normal.shouldAttempt(false, true, false, false));
        normal.afterAttempt(0);
        assertTrue(normal.shouldAttempt(false, false, true, false));
        // redstone blocks wake
        normal.afterAttempt(0);
        assertFalse(normal.shouldAttempt(true, false, false, true));
    }

    @Test
    void idleEventsAndAdjacentChange() {
        HopperTransferPolicy policy = new HopperTransferPolicy(false, 4);
        policy.afterAttempt(0);
        assertFalse(policy.shouldAttempt(false, false, false, false));

        policy.adjacentChanged(AttachmentSide.UP, AttachmentSide.NORTH);
        assertTrue(policy.shouldAttempt(false, false, false, false));

        policy.afterAttempt(0);
        assertFalse(policy.shouldAttempt(false, false, false, false));

        policy.adjacentChanged(AttachmentSide.NORTH, AttachmentSide.NORTH);
        assertTrue(policy.shouldAttempt(false, false, false, false));

        policy.afterAttempt(0);
        policy.adjacentChanged(AttachmentSide.SOUTH, AttachmentSide.NORTH);
        assertFalse(policy.shouldAttempt(false, false, false, false));
    }


    @Test
    void snapshotRoundTripResetsTransientCooldown() {
        HopperTransferPolicy policy = new HopperTransferPolicy(false, 8);
        policy.setMode(12);
        policy.toggleExactMode();
        var saved = policy.snapshot();
        policy.setMode(2);
        policy.toggleExactMode();
        policy.restore(saved);
        assertEquals(saved, policy.snapshot());
        for (int i = 0; i < 3; i++) {
            assertFalse(policy.shouldAttempt(false, false, false, false));
        }
        assertTrue(policy.shouldAttempt(false, false, false, false));
    }

    @Test
    void invalidQueueSnapshotsAreAtomic() {
        HopperTransferPolicy policy = new HopperTransferPolicy(true, 8);
        var before = policy.snapshot();
        HopperTransferPolicy.Snapshot[] bad = new HopperTransferPolicy.Snapshot[] {
            new HopperTransferPolicy.Snapshot(2, true, 8, 64, false),
            new HopperTransferPolicy.Snapshot(1, false, 8, 64, false),
            new HopperTransferPolicy.Snapshot(1, true, 7, 64, false),
            new HopperTransferPolicy.Snapshot(1, true, 8, 0, false),
            new HopperTransferPolicy.Snapshot(1, true, 8, 65, false),
            new HopperTransferPolicy.Snapshot(1, true, 8, 64, true)
        };
        for (HopperTransferPolicy.Snapshot b : bad) {
            assertThrows(IllegalArgumentException.class, () -> policy.restore(b));
            assertEquals(before, policy.snapshot());
        }
    }
}
