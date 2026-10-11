// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.portal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * P12-E08 S3b: the staged/committed/debounce relay semantics ported from
 * MultiTileEntityMiniPortal L111-181 (onTickStart receiver phase) and
 * L176-179 (paired sampling with UT.Code.bind_ max-latch).
 */
class PortalRedstoneRelayTest {

    private static final int NORTH = 2;

    @Test
    void stagedSamplesCommitOnTheNextTickPerFace() {
        PortalRedstoneRelay relay = new PortalRedstoneRelay();
        assertFalse(relay.commitTick(), "an idle relay never reports changes");
        assertFalse(relay.commitTick());

        relay.stage(NORTH, 7, 13);
        assertTrue(relay.commitTick(), "fresh sample commits");
        assertEquals(7, relay.redstoneOut(NORTH));
        assertEquals(13, relay.comparatorOut(NORTH));
        assertEquals(0, relay.redstoneOut(NORTH + 1), "other faces stay zero");
    }

    @Test
    void faceMappingIsPreservingEndToEnd() {
        // The paired portal writes the sampled face index directly; the emit
        // face carries the same index (legacy double OPOS flip nets out).
        PortalRedstoneRelay target = new PortalRedstoneRelay();
        target.stage(NORTH, 9, 4);
        target.commitTick();
        assertEquals(9, target.redstoneOut(NORTH), "signal entering face F leaves face F");
    }

    @Test
    void repeatedStagesMaxLatchWhilePending() {
        PortalRedstoneRelay relay = new PortalRedstoneRelay();
        relay.stage(NORTH, 9, 1);
        relay.stage(NORTH, 5, 12);
        relay.commitTick();
        assertEquals(9, relay.redstoneOut(NORTH));
        assertEquals(12, relay.comparatorOut(NORTH));
    }

    @Test
    void samplesClampToTheLegacyZeroToFifteenBand() {
        PortalRedstoneRelay relay = new PortalRedstoneRelay();
        relay.stage(NORTH, 99, -4);
        relay.commitTick();
        assertEquals(15, relay.redstoneOut(NORTH));
        assertEquals(0, relay.comparatorOut(NORTH));
    }

    @Test
    void missingSamplesDropAfterExactlyTwentyTicks() {
        PortalRedstoneRelay relay = new PortalRedstoneRelay();
        relay.stage(NORTH, 7, 7);
        relay.commitTick();
        for (int tick = 0; tick < PortalRedstoneRelay.DROP_DEBOUNCE_TICKS; tick++) {
            assertFalse(relay.commitTick(), "the debounce holds the value for 20 ticks");
            assertEquals(7, relay.redstoneOut(NORTH));
        }
        assertTrue(relay.commitTick(), "tick 21 without samples drops the face");
        assertEquals(0, relay.redstoneOut(NORTH));
        assertEquals(0, relay.comparatorOut(NORTH));
    }

    @Test
    void stageFreshZeroOverwritesEveryPendingFaceAndKeepsCommittedIntact() {
        PortalRedstoneRelay relay = new PortalRedstoneRelay();
        for (int face = 0; face < PortalRedstoneRelay.FACES; face++) {
            relay.stage(face, 15, 15);
        }
        relay.commitTick();
        for (int face = 0; face < PortalRedstoneRelay.FACES; face++) {
            assertEquals(15, relay.redstoneOut(face), "committed current stays nonzero before disconnect");
            assertEquals(15, relay.comparatorOut(face));
        }
        // New nonzero pending samples plus the disconnect zero-fill.
        for (int face = 0; face < PortalRedstoneRelay.FACES; face++) {
            relay.stage(face, 15, 15);
        }
        relay.stageFreshZero();
        for (int face = 0; face < PortalRedstoneRelay.FACES; face++) {
            assertEquals(15, relay.redstoneOut(face), "stageFreshZero leaves current intact");
            assertEquals(15, relay.comparatorOut(face));
        }
        // First next commit consumes the staged zeros.
        relay.commitTick();
        for (int face = 0; face < PortalRedstoneRelay.FACES; face++) {
            assertEquals(0, relay.redstoneOut(face), "first next commit drops every face to zero");
            assertEquals(0, relay.comparatorOut(face));
        }
    }

    @Test
    void aFreshSampleResetsTheDebounce() {
        PortalRedstoneRelay relay = new PortalRedstoneRelay();
        relay.stage(NORTH, 7, 0);
        relay.commitTick();
        relay.commitTick();
        relay.commitTick();
        relay.stage(NORTH, 8, 3);
        assertTrue(relay.commitTick());
        assertEquals(8, relay.redstoneOut(NORTH));
        assertEquals(3, relay.comparatorOut(NORTH));
        // The refreshed face holds; an untouched face stays zero throughout.
        assertEquals(0, relay.redstoneOut(NORTH + 1));
        relay.stage(NORTH, 8, 3);
        relay.commitTick();
        relay.commitTick();
        assertEquals(8, relay.redstoneOut(NORTH));
    }

    @Test
    void disableZerosImmediatelyAndStagesAFreshZeroSample() {
        PortalRedstoneRelay relay = new PortalRedstoneRelay();
        relay.stage(NORTH, 7, 13);
        relay.commitTick();
        relay.disable();
        assertEquals(0, relay.redstoneOut(NORTH), "legacy disableThisPortal zeroes emitted values");
        assertFalse(relay.commitTick(), "the staged zero commits without another change");
        assertEquals(0, relay.redstoneOut(NORTH));
    }

    @Test
    void invalidFacesAreRejected() {
        PortalRedstoneRelay relay = new PortalRedstoneRelay();
        assertThrows(IllegalArgumentException.class, () -> relay.stage(-1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> relay.stage(PortalRedstoneRelay.FACES, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> relay.redstoneOut(-1));
        assertThrows(IllegalArgumentException.class, () -> relay.comparatorOut(PortalRedstoneRelay.FACES));
    }
}
