// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.transport.CatalogItemPipeState.Snapshot;
import org.junit.jupiter.api.Test;

class CatalogItemPipeStateTest {

    private static int bit(AttachmentSide side) {
        return 1 << AttachmentSide.stableOrder().indexOf(side);
    }

    @Test
    void constructorRejectsZeroAndNegativeCapacity() {
        assertThrows(IllegalArgumentException.class, () -> new CatalogItemPipeState(0));
        assertThrows(IllegalArgumentException.class, () -> new CatalogItemPipeState(-1));
        assertThrows(IllegalArgumentException.class, () -> new CatalogItemPipeState(Integer.MIN_VALUE));
    }

    @Test
    void capacityOneSaturatesExactWindow() {
        CatalogItemPipeState state = new CatalogItemPipeState(1);
        assertEquals(1, state.capacity());
        assertTrue(state.capacityAvailable(0));
        assertEquals(1, state.remainingCapacity(0));
        assertTrue(state.recordTransfer(0));
        assertFalse(state.capacityAvailable(0));
        assertEquals(0, state.remainingCapacity(0));
        assertFalse(state.recordTransfer(0));
        assertEquals(0, state.remainingCapacity(0));
    }

    @Test
    void higherCapacitiesSaturateAndAccountPartialSuccess() {
        for (int cap : new int[] {2, 4, 2048}) {
            CatalogItemPipeState state = new CatalogItemPipeState(cap);
            for (int i = 0; i < cap; i++) {
                assertTrue(state.recordTransfer(0), "cap=" + cap + " i=" + i);
            }
            assertEquals(0, state.remainingCapacity(0), "cap=" + cap);
            assertFalse(state.recordTransfer(0), "cap=" + cap);
            // partial success: capacity was consumed but saturated
            assertEquals(0, state.remainingCapacity(0), "cap=" + cap);
        }
    }

    @Test
    void successiveWindowsResetBudget() {
        CatalogItemPipeState state = new CatalogItemPipeState(2);
        assertTrue(state.recordTransfer(0));
        assertTrue(state.recordTransfer(0));
        assertFalse(state.recordTransfer(0));
        // window 0 full; window 1 is a new window and resets on first movement
        assertEquals(2, state.remainingCapacity(20));
        assertTrue(state.recordTransfer(20));
        assertEquals(1, state.remainingCapacity(20));
        assertEquals(1, state.remainingCapacity(25));
        assertTrue(state.recordTransfer(25));
        assertFalse(state.recordTransfer(25));
    }

    @Test
    void queriesAcrossFutureWindowsDoNotMutateSnapshots() {
        CatalogItemPipeState state = new CatalogItemPipeState(4);
        assertTrue(state.recordTransfer(0));
        Snapshot partialBefore = state.snapshot();
        assertTrue(state.capacityAvailable(0));
        assertEquals(3, state.remainingCapacity(0));
        assertTrue(state.capacityAvailable(1000));
        assertEquals(4, state.remainingCapacity(1000));
        assertTrue(state.capacityAvailable(123456));
        assertEquals(4, state.remainingCapacity(123456));
        assertEquals(partialBefore, state.snapshot());
        assertEquals(3, state.remainingCapacity(0));

        CatalogItemPipeState saturated = new CatalogItemPipeState(1);
        assertTrue(saturated.recordTransfer(0));
        Snapshot saturatedBefore = saturated.snapshot();
        assertFalse(saturated.capacityAvailable(0));
        assertEquals(0, saturated.remainingCapacity(0));
        assertTrue(saturated.capacityAvailable(1000));
        assertEquals(1, saturated.remainingCapacity(1000));
        assertEquals(saturatedBefore, saturated.snapshot());
        assertEquals(0, saturated.remainingCapacity(0));
    }

    @Test
    void recordTransferEstablishesNewWindowAndResetsCount() {
        CatalogItemPipeState state = new CatalogItemPipeState(3);
        assertTrue(state.recordTransfer(0));
        assertTrue(state.recordTransfer(1));
        assertEquals(1, state.remainingCapacity(5));
        // new window established lazily
        assertEquals(3, state.remainingCapacity(20));
        assertTrue(state.recordTransfer(20));
        assertEquals(2, state.remainingCapacity(20));
    }

    @Test
    void canAcceptFromHonorsEmptyAndSameSide() {
        CatalogItemPipeState state = new CatalogItemPipeState(4);
        assertTrue(state.canAcceptFrom(AttachmentSide.UP, true));
        assertTrue(state.canAcceptFrom(AttachmentSide.DOWN, true));
        // non-empty with no origin set yet: only matches when side == receivedFrom (null) -> false
        assertFalse(state.canAcceptFrom(AttachmentSide.UP, false));
        state.recordInput(AttachmentSide.UP, true);
        assertTrue(state.canAcceptFrom(AttachmentSide.UP, false));
        assertFalse(state.canAcceptFrom(AttachmentSide.DOWN, false));
        assertTrue(state.canAcceptFrom(AttachmentSide.DOWN, true));
    }

    @Test
    void canAcceptFromRespectsInputMask() {
        CatalogItemPipeState state = new CatalogItemPipeState(4);
        state.recordInput(AttachmentSide.UP, true);

        // Open: UP accepts for both empty and nonempty.
        assertTrue(state.canAcceptFrom(AttachmentSide.UP, true));
        assertTrue(state.canAcceptFrom(AttachmentSide.UP, false));
        assertFalse(state.isInputDisabled(AttachmentSide.UP));
        assertFalse(state.isInputDisabled(AttachmentSide.DOWN));
        assertTrue(state.canAcceptFrom(AttachmentSide.DOWN, true));
        assertFalse(state.canAcceptFrom(AttachmentSide.DOWN, false));

        // Input-only: UP still accepts for both empty and nonempty.
        state.cycleSideConfiguration(AttachmentSide.UP);
        assertTrue(state.canAcceptFrom(AttachmentSide.UP, true));
        assertTrue(state.canAcceptFrom(AttachmentSide.UP, false));
        assertFalse(state.isInputDisabled(AttachmentSide.UP));
        assertFalse(state.isInputDisabled(AttachmentSide.DOWN));
        assertTrue(state.canAcceptFrom(AttachmentSide.DOWN, true));
        assertFalse(state.canAcceptFrom(AttachmentSide.DOWN, false));

        // Output-only: UP input denied for both empty and nonempty.
        state.cycleSideConfiguration(AttachmentSide.UP);
        assertFalse(state.canAcceptFrom(AttachmentSide.UP, true));
        assertFalse(state.canAcceptFrom(AttachmentSide.UP, false));
        assertTrue(state.isInputDisabled(AttachmentSide.UP));
        assertFalse(state.isInputDisabled(AttachmentSide.DOWN));
        assertTrue(state.canAcceptFrom(AttachmentSide.DOWN, true));
        assertFalse(state.canAcceptFrom(AttachmentSide.DOWN, false));

        // Closed: UP input still denied for both empty and nonempty.
        state.cycleSideConfiguration(AttachmentSide.UP);
        assertFalse(state.canAcceptFrom(AttachmentSide.UP, true));
        assertFalse(state.canAcceptFrom(AttachmentSide.UP, false));
        assertTrue(state.isInputDisabled(AttachmentSide.UP));
        assertFalse(state.isInputDisabled(AttachmentSide.DOWN));
        assertTrue(state.canAcceptFrom(AttachmentSide.DOWN, true));
        assertFalse(state.canAcceptFrom(AttachmentSide.DOWN, false));

        // Reopened: UP accepts for both empty and nonempty again.
        state.cycleSideConfiguration(AttachmentSide.UP);
        assertTrue(state.canAcceptFrom(AttachmentSide.UP, true));
        assertTrue(state.canAcceptFrom(AttachmentSide.UP, false));
        assertFalse(state.isInputDisabled(AttachmentSide.UP));
        assertFalse(state.isInputDisabled(AttachmentSide.DOWN));
        assertTrue(state.canAcceptFrom(AttachmentSide.DOWN, true));
        assertFalse(state.canAcceptFrom(AttachmentSide.DOWN, false));
    }

    @Test
    void recordInputRejectsNullAndOnlyUpdatesWhenEmpty() {
        CatalogItemPipeState state = new CatalogItemPipeState(4);
        assertThrows(NullPointerException.class, () -> state.recordInput(null, true));
        assertThrows(NullPointerException.class, () -> state.recordInput(null, false));
        state.recordInput(AttachmentSide.UP, true);
        assertEquals(AttachmentSide.UP, state.receivedFrom());
        state.recordInput(AttachmentSide.DOWN, false);
        assertEquals(AttachmentSide.UP, state.receivedFrom());
        state.recordInput(AttachmentSide.DOWN, true);
        assertEquals(AttachmentSide.DOWN, state.receivedFrom());
    }

    @Test
    void attemptTickIsEveryTenTicks() {
        CatalogItemPipeState state = new CatalogItemPipeState(4);
        assertTrue(state.isAttemptTick(0));
        assertTrue(state.isAttemptTick(10));
        assertTrue(state.isAttemptTick(20));
        assertFalse(state.isAttemptTick(1));
        assertFalse(state.isAttemptTick(9));
        assertFalse(state.isAttemptTick(11));
        assertTrue(state.isAttemptTick(-10));
    }

    @Test
    void newSourceWaitsOneAttemptToSettle() {
        CatalogItemPipeState state = new CatalogItemPipeState(10);
        // At t=0 both origins null: mayAttempt true (origin equality)
        assertTrue(state.mayAttempt(0));
        // A new source arrives,
        state.recordInput(AttachmentSide.UP, true);
        // receivedFrom=UP, previous=null -> settling gate blocks
        assertFalse(state.mayAttempt(10));
        // boundary promotes
        state.finishAttempt(false);
        assertEquals(AttachmentSide.UP, state.previousReceivedFrom());
        assertTrue(state.mayAttempt(20));
    }

    @Test
    void emptyResetPreventsAndThenAllowsNextSource() {
        CatalogItemPipeState state = new CatalogItemPipeState(10);
        state.recordInput(AttachmentSide.UP, true);
        state.finishAttempt(false);
        assertTrue(state.mayAttempt(10));
        // inventory empties; boundary clears
        state.finishAttempt(true);
        assertNull(state.receivedFrom());
        assertNull(state.previousReceivedFrom());
        // next source accepted
        assertTrue(state.canAcceptFrom(AttachmentSide.DOWN, true));
        state.recordInput(AttachmentSide.DOWN, true);
        assertEquals(AttachmentSide.DOWN, state.receivedFrom());
    }

    @Test
    void attemptCanProceedWithZeroMovementsAndFullCapacity() {
        CatalogItemPipeState state = new CatalogItemPipeState(2);
        assertTrue(state.mayAttempt(0));
        assertTrue(state.recordTransfer(0));
        assertTrue(state.recordTransfer(0));
        assertFalse(state.capacityAvailable(0));
        // settled but no capacity -> cannot attempt
        assertFalse(state.mayAttempt(10));
    }

    @Test
    void nonAttemptTickRejectsEvenIfSettled() {
        CatalogItemPipeState state = new CatalogItemPipeState(4);
        state.recordInput(AttachmentSide.UP, true);
        state.finishAttempt(false);
        assertFalse(state.mayAttempt(11));
        assertFalse(state.mayAttempt(1));
        assertTrue(state.mayAttempt(10));
    }

    @Test
    void sideCycleFollowsOpenInputOutputClosed() {
        CatalogItemPipeState state = new CatalogItemPipeState(4);
        AttachmentSide side = AttachmentSide.NORTH;
        // open
        assertFalse(state.isInputDisabled(side));
        assertFalse(state.isOutputDisabled(side));
        // open -> input-only (output disabled)
        state.cycleSideConfiguration(side);
        assertFalse(state.isInputDisabled(side));
        assertTrue(state.isOutputDisabled(side));
        // input-only -> output-only
        state.cycleSideConfiguration(side);
        assertTrue(state.isInputDisabled(side));
        assertFalse(state.isOutputDisabled(side));
        // output-only -> closed
        state.cycleSideConfiguration(side);
        assertTrue(state.isInputDisabled(side));
        assertTrue(state.isOutputDisabled(side));
        // closed -> open
        state.cycleSideConfiguration(side);
        assertFalse(state.isInputDisabled(side));
        assertFalse(state.isOutputDisabled(side));
    }

    @Test
    void allSixSideMasksAreIndependentAndRecoverable() {
        CatalogItemPipeState state = new CatalogItemPipeState(4);
        for (AttachmentSide side : AttachmentSide.stableOrder()) {
            // every side starts open
            assertFalse(state.isInputDisabled(side), side.name());
            assertFalse(state.isOutputDisabled(side), side.name());
            state.cycleSideConfiguration(side); // to input-only
        }
        // each side now has output disabled and input enabled, independently
        for (AttachmentSide side : AttachmentSide.stableOrder()) {
            assertFalse(state.isInputDisabled(side), side.name());
            assertTrue(state.isOutputDisabled(side), side.name());
        }
        int expectedOutputs = 0;
        for (AttachmentSide side : AttachmentSide.stableOrder()) {
            expectedOutputs |= bit(side);
        }
        assertEquals(expectedOutputs, state.disabledOutputs());
        assertEquals(0, state.disabledInputs());

        // cycle each back to open
        for (AttachmentSide side : AttachmentSide.stableOrder()) {
            state.cycleSideConfiguration(side); // output-only
            state.cycleSideConfiguration(side); // closed
            state.cycleSideConfiguration(side); // open
        }
        assertEquals(0, state.disabledInputs());
        assertEquals(0, state.disabledOutputs());
    }

    @Test
    void sideMaskBitsAreStableNotOrdinalBound() {
        CatalogItemPipeState state = new CatalogItemPipeState(4);
        // DOWN is bit 0 regardless of enum ordinal
        assertEquals(1, bit(AttachmentSide.DOWN));
        assertEquals(1 << 5, bit(AttachmentSide.EAST));
        state.cycleSideConfiguration(AttachmentSide.DOWN); // input-only: output disabled on bit0
        assertEquals(1, state.disabledOutputs());
        state.cycleSideConfiguration(AttachmentSide.EAST); // input-only: output disabled on bit5
        assertEquals(1 | (1 << 5), state.disabledOutputs());
    }

    @Test
    void snapshotRoundTripPreservesPendingOriginAndBudget() {
        CatalogItemPipeState source = new CatalogItemPipeState(4);
        // Settle UP at a boundary so previous == received == UP.
        source.recordInput(AttachmentSide.UP, true);
        source.finishAttempt(false);
        assertTrue(source.mayAttempt(0));
        // Inventory empties and refills from WEST before the next boundary:
        // receivedFrom becomes WEST while previousReceivedFrom is still UP (pending).
        source.recordInput(AttachmentSide.WEST, true);
        source.recordTransfer(20);
        source.cycleSideConfiguration(AttachmentSide.NORTH);
        assertNotEquals(source.receivedFrom(), source.previousReceivedFrom());
        assertFalse(source.mayAttempt(20));
        Snapshot snap = source.snapshot();

        CatalogItemPipeState target = new CatalogItemPipeState(4);
        target.restore(snap);
        assertEquals(source.remainingCapacity(20), target.remainingCapacity(20));
        assertEquals(source.receivedFrom(), target.receivedFrom());
        assertEquals(source.previousReceivedFrom(), target.previousReceivedFrom());
        assertEquals(source.disabledInputs(), target.disabledInputs());
        assertEquals(source.disabledOutputs(), target.disabledOutputs());
        assertEquals(snap, target.snapshot());
        assertEquals(AttachmentSide.WEST, target.receivedFrom());
        assertEquals(AttachmentSide.UP, target.previousReceivedFrom());
        // Pending origin is preserved: still settling before a boundary.
        assertFalse(target.mayAttempt(20));
        target.finishAttempt(false);
        assertTrue(target.mayAttempt(30));
    }

    @Test
    void initialSnapshotMatchesDocumentedDefaults() {
        CatalogItemPipeState state = new CatalogItemPipeState(5);
        Snapshot snap = state.snapshot();
        assertEquals(Long.MIN_VALUE, snap.counterWindow());
        assertEquals(0, snap.transfers());
        assertNull(snap.receivedFrom());
        assertNull(snap.previousReceivedFrom());
        assertEquals(0, snap.disabledInputs());
        assertEquals(0, snap.disabledOutputs());
    }

    @Test
    void restoreRejectsInvalidTransfersAtomically() {
        CatalogItemPipeState state = new CatalogItemPipeState(2);
        state.recordTransfer(0);
        Snapshot before = state.snapshot();
        Snapshot tooMany = new Snapshot(0, 3, null, null, 0, 0);
        assertThrows(IllegalArgumentException.class, () -> state.restore(tooMany));
        Snapshot negative = new Snapshot(0, -1, null, null, 0, 0);
        assertThrows(IllegalArgumentException.class, () -> state.restore(negative));
        assertEquals(before, state.snapshot());
        assertEquals(1, state.remainingCapacity(0));
    }

    @Test
    void restoreRejectsInvalidMasksAtomically() {
        CatalogItemPipeState state = new CatalogItemPipeState(2);
        state.cycleSideConfiguration(AttachmentSide.UP);
        Snapshot before = state.snapshot();
        Snapshot badInputs = new Snapshot(0, 0, null, null, 1 << 6, 0);
        assertThrows(IllegalArgumentException.class, () -> state.restore(badInputs));
        Snapshot badOutputs = new Snapshot(0, 0, null, null, 0, 1 << 7);
        assertThrows(IllegalArgumentException.class, () -> state.restore(badOutputs));
        Snapshot negativeMask = new Snapshot(0, 0, null, null, -1, 0);
        assertThrows(IllegalArgumentException.class, () -> state.restore(negativeMask));
        assertEquals(before, state.snapshot());
    }

    @Test
    void restoreAcceptsBoundaryValues() {
        CatalogItemPipeState state = new CatalogItemPipeState(2);
        Snapshot full = new Snapshot(5, 2, AttachmentSide.UP, AttachmentSide.UP,
            (1 << 6) - 1, (1 << 6) - 1);
        state.restore(full);
        assertEquals(0, state.remainingCapacity(100));
        assertFalse(state.recordTransfer(100));
        assertTrue(state.isInputDisabled(AttachmentSide.DOWN));
        assertTrue(state.isOutputDisabled(AttachmentSide.EAST));
    }
}
