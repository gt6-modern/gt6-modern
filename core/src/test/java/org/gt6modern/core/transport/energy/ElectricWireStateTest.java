// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.junit.jupiter.api.Test;

class ElectricWireStateTest {

    private static final long RATING = 32L;
    private static final long BANDWIDTH = 4L;
    private static final long LOSS = 4L;

    private static EnergyPacket eu(long signedSize, long packetCount) {
        return new EnergyPacket(StarterEnergyTypes.ELECTRICITY, signedSize, packetCount);
    }

    private static EnergyPacket kin(long signedSize, long packetCount) {
        return new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, signedSize, packetCount);
    }

    private static ElectricWireState wire() {
        return new ElectricWireState(RATING, BANDWIDTH, LOSS);
    }

    @Test
    void rejectsNonElectricityOffers() {
        ElectricWireState w = wire();
        assertTrue(w.attenuate(kin(64L, 1L)).isEmpty());
        assertEquals(0L, w.packetsThisTick());
        assertEquals(0L, w.wattsThisTick());
    }

    @Test
    void rejectsOfferAtOrBelowLoss() {
        ElectricWireState w = wire();
        assertTrue(w.attenuate(eu(4L, 1L)).isEmpty());
        assertTrue(w.attenuate(eu(-4L, 1L)).isEmpty());
        assertTrue(w.attenuate(eu(-2L, 1L)).isEmpty());
    }

    @Test
    void attenuatePreservesSignAndDeductsLoss() {
        ElectricWireState w = wire();
        Optional<EnergyPacket> positive = w.attenuate(eu(100L, 3L));
        assertTrue(positive.isPresent());
        assertEquals(96L, positive.get().signedSize());
        assertEquals(3L, positive.get().packetCount());

        Optional<EnergyPacket> negative = w.attenuate(eu(-100L, 3L));
        assertTrue(negative.isPresent());
        assertEquals(-96L, negative.get().signedSize());
        assertEquals(3L, negative.get().packetCount());
    }

    @Test
    void partialDownstreamNormalCaseBillsOnlyAccepted() {
        ElectricWireState w = wire();
        // accountAccepted takes the POST-LOSS offer; attenuate raw 34 => 30 (below rating 32).
        EnergyPacket offer = w.attenuate(eu(34L, 3L)).orElseThrow();
        assertEquals(30L, offer.absoluteSize());
        long billed = w.accountAccepted(offer, 2L, false);
        assertEquals(2L, billed);
        assertEquals(2L, w.packetsThisTick());
        assertEquals(30L * 2L, w.wattsThisTick());
        assertFalse(w.shouldBurn());
    }

    @Test
    void zeroAcceptedBillsNothingAndDoesNotTouchState() {
        ElectricWireState w = wire();
        EnergyPacket offer = w.attenuate(eu(34L, 3L)).orElseThrow();
        assertEquals(0L, w.accountAccepted(offer, 0L, false));
        assertEquals(0L, w.packetsThisTick());
        assertEquals(0L, w.wattsThisTick());
        assertEquals(0, w.burnCounter());
        assertFalse(w.shouldBurn());
    }

    @Test
    void overloadUsesPostLossMagnitudeNotBeforeLoss() {
        // Raw 40 attenuates to 36 > rating 32 => overload; bills full packet count.
        ElectricWireState overPostLoss = new ElectricWireState(32L, BANDWIDTH, 4L);
        EnergyPacket over = overPostLoss.attenuate(eu(40L, 5L)).orElseThrow();
        assertEquals(36L, over.absoluteSize());
        assertEquals(5L, overPostLoss.accountAccepted(over, 2L, false));

        // Raw 34 attenuates to 30 <= rating => not overloaded; bills accepted only.
        ElectricWireState notOver = new ElectricWireState(32L, BANDWIDTH, 4L);
        EnergyPacket ok = notOver.attenuate(eu(34L, 5L)).orElseThrow();
        assertEquals(30L, ok.absoluteSize());
        assertEquals(2L, notOver.accountAccepted(ok, 2L, false));
    }

    @Test
    void overAmperageAcrossCallsOverloads() {
        ElectricWireState w = wire();
        // Post-loss magnitude 16, well under rating.
        EnergyPacket offer = w.attenuate(eu(20L, 3L)).orElseThrow();
        assertEquals(3L, w.accountAccepted(offer, 3L, false)); // 3 <= bandwidth 4
        // Accumulated 5 > 4 => overload, bill full offer packetCount.
        assertEquals(3L, w.accountAccepted(offer, 2L, false));
        assertEquals(1, w.burnCounter());
    }

    @Test
    void sixteenBurnsAndStaysDue() {
        ElectricWireState w = new ElectricWireState(1L, BANDWIDTH, 0L); // any magnitude overloads
        w.advanceTick(1000L);
        w.advanceTick(1001L);
        EnergyPacket offer = eu(64L, 1L);
        for (int i = 0; i < 16; i++) {
            w.accountAccepted(offer, 1L, false);
        }
        assertEquals(16, w.burnCounter());
        assertTrue(w.shouldBurn());
        // Loaded ticks 3..514 cross phase 2; last advance must not clear a due counter.
        for (long t = 1002L; t <= 1513L; t++) {
            w.advanceTick(t);
        }
        assertEquals(16, w.burnCounter());
        assertTrue(w.shouldBurn());
    }

    @Test
    void adjacentTickCarriesWattageAndGapZeroes() {
        ElectricWireState w = wire();
        w.advanceTick(100L);
        EnergyPacket offer = w.attenuate(eu(20L, 1L)).orElseThrow(); // 16
        w.accountAccepted(offer, 1L, false);
        w.advanceTick(101L);
        assertEquals(16L, w.lastWattage());
        assertEquals(0L, w.wattsThisTick());
        assertEquals(0L, w.packetsThisTick());

        w.accountAccepted(offer, 1L, false);
        w.advanceTick(105L); // gap
        assertEquals(0L, w.lastWattage());
    }

    @Test
    void adjacentTickAfterLazyFirstAdvanceCarriesWattage() {
        ElectricWireState w = wire();
        w.advanceTick(100L); // lazy, records only
        EnergyPacket offer = w.attenuate(eu(20L, 1L)).orElseThrow(); // 16
        w.accountAccepted(offer, 1L, false);
        w.advanceTick(100L); // same tick, idempotent
        assertEquals(1L, w.packetsThisTick());
        w.advanceTick(101L); // adjacent
        assertEquals(16L, w.lastWattage());
    }

    @Test
    void decayEvery512DistinctAdvancesAtPhase2() {
        ElectricWireState w = new ElectricWireState(1L, BANDWIDTH, 0L);
        w.advanceTick(1000L); // first loaded tick (loadedTicks=1)
        w.advanceTick(1001L); // loadedTicks=2
        w.accountAccepted(eu(64L, 1L), 1L, false);
        assertEquals(1, w.burnCounter());
        // Advance through world 1002..1512 inclusive => loadedTicks reaches 513 => 513 % 512 == 1, no decay.
        for (long t = 1002L; t <= 1512L; t++) {
            w.advanceTick(t);
        }
        assertEquals(1, w.burnCounter());
        w.advanceTick(1513L); // loadedTicks = 514 => 514 % 512 == 2 => decay
        assertEquals(0, w.burnCounter());
    }

    @Test
    void backwardTimeTreatedAsGap() {
        ElectricWireState w = wire();
        w.advanceTick(100L);
        w.accountAccepted(eu(20L, 1L), 1L, false);
        w.advanceTick(90L); // backward, not adjacent
        assertEquals(0L, w.lastWattage());
    }

    @Test
    void sameTimeIsIdempotent() {
        ElectricWireState w = wire();
        w.advanceTick(100L);
        w.accountAccepted(eu(20L, 1L), 1L, false);
        w.advanceTick(100L); // repeated same tick
        assertEquals(1L, w.packetsThisTick());
        w.accountAccepted(eu(20L, 1L), 1L, false);
        w.advanceTick(100L); // same tick again
        assertEquals(2L, w.packetsThisTick());
        assertEquals(0, w.burnCounter());
    }

    @Test
    void copyForTickIsNonMutatingPrediction() {
        ElectricWireState w = wire();
        w.advanceTick(100L);
        w.accountAccepted(w.attenuate(eu(20L, 1L)).orElseThrow(), 1L, false);

        ElectricWireState projected = w.copyForTick(101L);
        assertEquals(16L, projected.lastWattage());
        // Live instance untouched by the projection.
        assertEquals(0L, w.lastWattage());
        assertEquals(1L, w.packetsThisTick());
        assertEquals(16L, w.wattsThisTick());

        // Accounting against the projection must not touch the live instance.
        projected.accountAccepted(w.attenuate(eu(20L, 1L)).orElseThrow(), 1L, false);
        assertEquals(0L, w.lastWattage());
        assertEquals(1L, w.packetsThisTick());
    }

    @Test
    void simulationLeavesSnapshotUnchanged() {
        ElectricWireState w = wire();
        w.accountAccepted(eu(30L, 1L), 1L, false);
        long packetsBefore = w.packetsThisTick();
        long wattsBefore = w.wattsThisTick();
        int burnBefore = w.burnCounter();
        long lastBefore = w.lastWattage();

        EnergyPacket over = w.attenuate(eu(40L, 5L)).orElseThrow();
        long predicted = w.accountAccepted(over, 2L, true);
        assertEquals(packetsBefore, w.packetsThisTick());
        assertEquals(wattsBefore, w.wattsThisTick());
        assertEquals(burnBefore, w.burnCounter());
        assertEquals(lastBefore, w.lastWattage());

        long actual = w.accountAccepted(over, 2L, false);
        assertEquals(predicted, actual);
    }

    @Test
    void overflowTelemetrySaturatesInsteadOfThrowing() {
        ElectricWireState w = new ElectricWireState(Long.MAX_VALUE, Long.MAX_VALUE, 0L);
        EnergyPacket huge = eu(Long.MAX_VALUE, 1L);
        long billed = w.accountAccepted(huge, 1L, false);
        assertEquals(1L, billed);
        assertEquals(Long.MAX_VALUE, w.wattsThisTick());
        assertEquals(1L, w.packetsThisTick());
        // Accumulated watts would overflow; saturate, do not throw.
        w.accountAccepted(huge, 1L, false);
        assertEquals(Long.MAX_VALUE, w.wattsThisTick());
        assertEquals(2L, w.packetsThisTick());
    }

    @Test
    void noReceiverNeverBurnsOrCounts() {
        ElectricWireState w = wire();
        for (int i = 0; i < 100; i++) {
            assertEquals(0L, w.accountAccepted(eu(64L, 1L), 0L, false));
        }
        assertEquals(0L, w.packetsThisTick());
        assertEquals(0L, w.wattsThisTick());
        assertEquals(0, w.burnCounter());
        assertFalse(w.shouldBurn());
    }

    @Test
    void contactDamageFollowsPinnedVoltageTiers() {
        ElectricWireState w = wire();
        assertEquals(0L, w.contactDamage()); // lastWattage 0

        // Equality counts as reaching the next boundary: 8 => tier 0 => 0.
        ElectricWireState t8 = new ElectricWireState(Long.MAX_VALUE, BANDWIDTH, 0L);
        t8.advanceTick(1L);
        t8.accountAccepted(eu(8L, 1L), 1L, false);
        t8.advanceTick(2L);
        assertEquals(0L, t8.contactDamage());

        ElectricWireState t32 = new ElectricWireState(Long.MAX_VALUE, BANDWIDTH, 0L);
        t32.advanceTick(1L);
        t32.accountAccepted(eu(32L, 1L), 1L, false);
        t32.advanceTick(2L);
        assertEquals(4L, t32.contactDamage());

        ElectricWireState t33 = new ElectricWireState(Long.MAX_VALUE, BANDWIDTH, 0L);
        t33.advanceTick(1L);
        t33.accountAccepted(eu(33L, 1L), 1L, false);
        t33.advanceTick(2L);
        assertEquals(8L, t33.contactDamage());

        // Exceeding all tiers => tier 16 => 64.
        ElectricWireState huge = new ElectricWireState(Long.MAX_VALUE, BANDWIDTH, 0L);
        huge.advanceTick(1L);
        huge.accountAccepted(eu(Long.MAX_VALUE, 1L), 1L, false);
        huge.advanceTick(2L);
        assertEquals(64L, huge.contactDamage());
    }

    @Test
    void acceptedPacketsOutOfRangeRejected() {
        ElectricWireState w = wire();
        EnergyPacket offer = eu(20L, 2L);
        assertThrows(IllegalArgumentException.class, () -> w.accountAccepted(offer, 3L, false));
        assertThrows(IllegalArgumentException.class, () -> w.accountAccepted(offer, -1L, false));
    }

    @Test
    void accountAcceptedRejectsNonEuOffers() {
        ElectricWireState w = wire();
        EnergyPacket notEu = kin(20L, 1L);
        assertThrows(IllegalArgumentException.class, () -> w.accountAccepted(notEu, 1L, false));
        assertThrows(IllegalArgumentException.class, () -> w.accountAccepted(notEu, 1L, true));
        assertEquals(0L, w.packetsThisTick());
        assertEquals(0, w.burnCounter());
    }

    @Test
    void constructorRejectsNonPositiveDimensions() {
        assertThrows(IllegalArgumentException.class, () -> new ElectricWireState(0L, BANDWIDTH, LOSS));
        assertThrows(IllegalArgumentException.class, () -> new ElectricWireState(RATING, 0L, LOSS));
        assertThrows(IllegalArgumentException.class, () -> new ElectricWireState(RATING, BANDWIDTH, -1L));
    }
}
