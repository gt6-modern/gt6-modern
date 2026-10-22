// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CustomGearboxStateTest {
    private static final CustomGearboxState.Output REFUSE = (side, speed, packets) -> 0;
    private static final CustomGearboxState.Output ACCEPT = (side, speed, packets) -> packets;
    private static CustomGearboxState state(int configuration) {
        var state = new CustomGearboxState(CustomGearboxDefinition.byLegacyId(24779).orElseThrow());
        state.configure(configuration);
        return state;
    }
    private static long inject(CustomGearboxState state, int side, long speed, long packets) {
        return state.inject(side, speed, packets, false, REFUSE).acceptedPackets();
    }

    @Test void all256ConfigurationsMatchPinnedInterlockTable() {
        // Explicit checkGears truth table; rows are none, X, Y, Z, values are six-face gear masks.
        int[][] valid = {
            {0,1,2,4,5,6,7,8,9,10,11,13,14,15,16,17,18,19,20,24,28,32,33,34,35,36,40,44,49,50,51,52,56,60},
            {0,1,2,4,5,6,7,8,9,10,11,13,14,15,16,17,18,19,20,24,28,32,33,34,35,36,40,44,48},
            {0,1,2,3,4,5,6,8,9,10,13,14,16,17,18,20,24,28,32,33,34,36,40,44,49,50,52,56,60},
            {0,1,2,4,5,6,7,8,9,10,11,12,16,17,18,19,20,24,32,33,34,35,36,40,49,50,51,52,56}
        };
        for (int axis = 0; axis < 4; axis++) {
            Set<Integer> allowed = new HashSet<>();
            for (int mask : valid[axis]) allowed.add(mask);
            for (int mask = 0; mask < 64; mask++) {
                int configuration = mask | axis << 6;
                var state = state(configuration);
                assertEquals(configuration, state.configuration());
                assertEquals(mask, state.gearMask());
                assertEquals(axis, state.axleAxis());
                assertEquals(allowed.contains(mask), state.gearsWork(), "config=" + configuration);
                assertEquals(allowed.contains(mask), CustomGearboxState.validGeometry(configuration));
            }
        }
    }

    @Test void everyConfigurationFaceAndSignHasSourceDirectionAndAtMostThreeGearOutputs() {
        for (int configuration = 0; configuration < 256; configuration++) {
            for (int input = 0; input < 6; input++) {
                for (long sign : new long[]{-1, 1}) {
                    var state = state(configuration);
                    int mask = configuration & 63;
                    int axis = configuration >>> 6;
                    boolean axial = onAxis(axis, input);
                    boolean inputGear = (mask & 1 << input) != 0;
                    boolean oppositeGear = (mask & 1 << (input ^ 1)) != 0;
                    boolean free = axial && !inputGear && !oppositeGear;
                    int entry = input;
                    Set<Integer> outputs = new HashSet<>();
                    AtomicLong delivered = new AtomicLong();
                    CustomGearboxState.Output receiver = (side, speed, packets) -> {
                        assertNotEquals(entry, side);
                        outputs.add(side);
                        if (free) {
                            assertEquals(entry ^ 1, side);
                            assertEquals(sign * 16, speed);
                        } else {
                            boolean sideGear = (mask & 1 << side) != 0;
                            assertTrue(sideGear || (onAxis(axis, side) && (mask & 1 << (side ^ 1)) != 0));
                            assertEquals(expectedOutputSpeed(mask, axis, entry, side, sign), speed,
                                "assembly=" + configurationFor(mask, axis) + ", in=" + entry + ", out=" + side);
                        }
                        delivered.addAndGet(packets);
                        return packets;
                    };
                    assertEquals(inputGear || axial, state.connected(input));
                    long accepted = state.inject(input, sign * 16, 9, false, receiver).acceptedPackets();
                    assertEquals(inputGear || axial ? 9 : 0, accepted);
                    state.tick(receiver);
                    assertTrue(outputs.size() <= 3);
                    if (free) {
                        assertEquals(9, delivered.get());
                        assertEquals(0, state.transferredLast());
                    } else {
                        assertEquals(delivered.get() * 16, state.transferredLast());
                        if (!state.gearsWork()) assertEquals(0, delivered.get());
                    }
                }
            }
        }
    }

    @Test void simulationIsPureForFreeAxleOverspeedAndRetainedPower() {
        var state = state(64);
        CustomGearboxState.Output forbidden = (side, speed, packets) -> { fail("Simulation called receiver"); return 0; };
        assertEquals(5, state.inject(4, 65, 5, true, forbidden).acceptedPackets());
        assertEquals(64, state.configuration());
        assertEquals(0, state.currentPower());
        state.configure(5);
        assertEquals(4, inject(state, 0, 16, 4));
        state.tick(REFUSE);
        int rotation = state.rotationData();
        assertEquals(2, state.inject(0, 16, 2, true, forbidden).acceptedPackets());
        assertEquals(4, state.currentPower());
        assertEquals(rotation, state.rotationData());
        assertEquals(0, inject(state, 0, 16, 2));
        assertEquals(0, state.inject(0, 16, 2, true, forbidden).acceptedPackets());
        state.tick(ACCEPT);
        assertEquals(64, state.transferredLast());
    }

    @Test void sameRotationUsesLowestSpeedAndConflictJamsThenDiscardsAtTick() {
        var state = state(21); // down/north/west is a triangle: source voids submitted power.
        assertFalse(state.gearsWork());
        assertEquals(9, inject(state, 0, 16, 9));
        assertEquals(0, state.currentPower());
        state.configure(7); // down/up/north; no axle, three working gears in two axes.
        assertEquals(3, inject(state, 0, 32, 3));
        assertEquals(2, inject(state, 1, 16, 2));
        assertEquals(16, state.currentSpeed());
        assertEquals(5, state.currentPower());
        state.tick(ACCEPT);
        assertEquals(80, state.transferredLast()); // 128 RU offered, 48 RU source-defined loss.
        assertEquals(3, state.lastInputSides());
        state.configure(5);
        assertEquals(3, inject(state, 0, 32, 3));
        assertEquals(2, inject(state, 0, -32, 2));
        assertTrue(state.jammed());
        assertEquals(0, state.rotationData());
        assertEquals(0, inject(state, 0, 32, 1));
        state.tick(ACCEPT);
        assertEquals(0, state.currentPower());
        assertEquals(0, state.transferredLast());
        state.setJammed(false);
        assertEquals(1, inject(state, 0, 16, 1));
    }

    @Test void wholePacketsSplitAcrossThreeOutputsWithoutFractionsOrReacceptingLeftovers() {
        var state = state(15); // four gears on the Y/Z plane; down is input, other three outputs.
        assertEquals(10, inject(state, 0, 16, 10));
        long[] received = new long[6];
        state.tick((side, speed, packets) -> { received[side] += packets; return packets; });
        assertEquals(0, received[0]);
        assertEquals(10, received[1] + received[2] + received[3]);
        assertTrue(received[1] > 0 && received[2] > 0 && received[3] > 0);
        assertEquals(160, state.transferredLast());
        state.configure(5);
        assertEquals(10, inject(state, 0, 16, 10));
        AtomicInteger calls = new AtomicInteger();
        state.tick((side, speed, packets) -> calls.getAndIncrement() == 0 ? 1 : 0);
        assertEquals(9, state.currentPower());
        assertEquals(16, state.transferredLast());
        state.tick(ACCEPT); // no new input, source keeps dormant residue rather than replaying it.
        assertEquals(9, state.currentPower());
        assertEquals(0, state.transferredLast());
        assertEquals(0, inject(state, 0, 16, 20));
        state.tick(ACCEPT);
        assertEquals(144, state.transferredLast());
        assertEquals(0, state.currentPower());
        assertEquals(2, inject(state, 0, 16, 2));
    }

    @Test void onePacketPerCallDefersItsFaceAndRetainsLongLimitResidueUntilFreshInputWakesIt() {
        for (long sign : new long[]{-1, 1}) {
            var state = state(5);
            assertEquals(Long.MAX_VALUE, inject(state, 0, sign, Long.MAX_VALUE));
            var calls = new AtomicInteger();
            state.tick((side, speed, packets) -> {
                assertEquals(2, side);
                assertEquals(1, Math.abs(speed));
                assertTrue(calls.incrementAndGet() <= 1, "short acceptor must not be retried this tick");
                return 1;
            });
            assertEquals(1, calls.get());
            assertEquals(1, state.transferredLast());
            assertEquals(Long.MAX_VALUE - 1, state.currentPower());
            state.tick((side, speed, packets) -> { fail("dormant residue needs fresh input"); return 0; });
            assertEquals(0, state.transferredLast());
            assertEquals(Long.MAX_VALUE - 1, state.currentPower());
            assertEquals(0, inject(state, 0, sign, 1));
            calls.set(0);
            state.tick((side, speed, packets) -> {
                assertTrue(calls.incrementAndGet() <= 109);
                return packets;
            });
            assertEquals(109, calls.get());
            assertEquals(Long.MAX_VALUE - 1, state.transferredLast());
            assertEquals(0, state.currentPower());
            assertEquals(1, inject(state, 0, sign, 1));
        }
    }

    @Test void fullAcceptorsKeepGeometricWholePacketDrainIncludingTheLastTwoPackets() {
        long[] amounts = {1, 2, 3, Long.MAX_VALUE};
        int[] expectedCalls = {1, 2, 3, 109};
        for (int i = 0; i < amounts.length; i++) {
            var state = state(5);
            assertEquals(amounts[i], inject(state, 0, 1, amounts[i]));
            var calls = new AtomicInteger();
            var delivered = new AtomicLong();
            state.tick((side, speed, packets) -> {
                assertTrue(calls.incrementAndGet() <= 109);
                delivered.addAndGet(packets);
                return packets;
            });
            assertEquals(expectedCalls[i], calls.get());
            assertEquals(amounts[i], delivered.get());
            assertEquals(amounts[i], state.transferredLast());
            assertEquals(0, state.currentPower());
        }
    }

    @Test void partialAndRefusingFacesDoNotThrottleAFullAcceptorOrLoseWholePackets() {
        var state = state(15);
        assertEquals(Long.MAX_VALUE, inject(state, 0, -1, Long.MAX_VALUE));
        int[] calls = new int[6];
        long[] delivered = new long[6];
        state.tick((side, speed, packets) -> {
            assertTrue(++calls[side] <= (side == 3 ? 109 : 1));
            long accepted = side == 1 ? 1 : side == 2 ? 0 : packets;
            delivered[side] += accepted;
            return accepted;
        });
        assertEquals(1, calls[1]);
        assertEquals(1, calls[2]);
        assertTrue(calls[3] > 0 && calls[3] <= 109);
        assertEquals(1, delivered[1]);
        assertEquals(0, delivered[2]);
        assertEquals(Long.MAX_VALUE - 1, delivered[3]);
        assertEquals(Long.MAX_VALUE, state.transferredLast());
        assertEquals(0, state.currentPower());
    }

    @Test void noConsumerDoesNotSpinAndOrderRotatesBetweenRounds() {
        var state = state(15);
        inject(state, 0, 16, 12);
        AtomicInteger calls = new AtomicInteger();
        state.tick((side, speed, packets) -> { calls.incrementAndGet(); return 0; });
        assertEquals(3, calls.get());
        assertEquals(12, state.currentPower());
        assertEquals(0, state.transferredLast());
        inject(state, 0, 16, 1); // refused, wakes output.
        long[] counts = new long[6];
        state.tick((side, speed, packets) -> { counts[side] += packets; return packets; });
        assertEquals(4, counts[1]); assertEquals(4, counts[2]); assertEquals(4, counts[3]);
    }

    @Test void overspeedGraceEndsAtTickTenAndOnlyDestroysInstalledComponentsOnce() {
        var state = state(5 | 64);
        for (int i = 0; i < 10; i++) {
            var result = state.inject(0, 65, 2, false, REFUSE);
            assertEquals(2, result.acceptedPackets());
            assertFalse(result.overspeedBreak());
            assertEquals(69, state.configuration());
            state.tick(REFUSE);
        }
        var result = state.inject(0, -65, 2, false, REFUSE);
        assertTrue(result.overspeedBreak());
        assertEquals(2, result.brokenGearCount());
        assertEquals(2, result.acceptedPackets());
        assertEquals(0, state.configuration());
        assertEquals(0, state.currentPower());
        assertEquals(0, state.inject(0, 65, 2, false, REFUSE).acceptedPackets());
        assertTrue(state.gearsWork()); // The box itself still exists, now empty.
        state.configure(64);
        var axleOnly = state.inject(4, 65, 2, false, REFUSE);
        assertTrue(axleOnly.overspeedBreak());
        assertEquals(0, axleOnly.brokenGearCount());
    }

    @Test void restoreAndAssemblyChangesClearTransientStateButWorldJamPersists() {
        var state = state(5);
        inject(state, 0, 16, 9);
        state.tick(ACCEPT);
        assertEquals(144, state.transferredLast());
        inject(state, 0, 16, 3);
        state.restore(69, true);
        assertEquals(69, state.configuration());
        assertTrue(state.jammed());
        assertEquals(0, state.currentSpeed());
        assertEquals(0, state.currentPower());
        assertEquals(0, state.transferredLast());
        assertEquals(0, state.lastInputSides());
        assertEquals(0, state.rotationData());
        state.tick(ACCEPT);
        assertEquals(0, state.transferredLast());
        state.configure(5);
        assertFalse(state.jammed());
        assertFalse(state.inject(0, 65, 1, false, REFUSE).overspeedBreak());
        inject(state, 0, 16, 2);
        state.setJammed(true);
        state.tick(ACCEPT);
        assertEquals(0, state.currentPower());
    }

    @Test void legalOffersAtLongLimitPartiallyMergeAndRejectWithoutChangingInputOrRotation() {
        var state = state(5);
        assertEquals(Long.MAX_VALUE - 2, inject(state, 0, 1, Long.MAX_VALUE - 2));
        assertEquals(2, inject(state, 0, 1, 3));
        int rotations = state.rotationData();
        // Adjacent side with opposite sign drives the same rotation.
        assertEquals(0, inject(state, 2, -1, 1));
        assertEquals(Long.MAX_VALUE, state.currentPower());
        assertEquals(1, state.currentSpeed());
        assertEquals(rotations, state.rotationData());
        state.tick(REFUSE);
        assertEquals(1, state.lastInputSides());
        assertEquals(0, state.transferredLast());
    }

    @Test void lowerSpeedLossCreatesExactMergeRoomAtLongBoundary() {
        // Down and north are both real inputs; the up gear remains an output.
        var state = state(7);
        long initial = Long.MAX_VALUE / 4;
        assertEquals(initial, inject(state, 0, 4, initial));
        long offer = Long.MAX_VALUE / 2;
        long room = offer - initial;
        assertEquals(room, inject(state, 2, -2, offer));
        assertEquals(2, state.currentSpeed());
        assertEquals(offer, state.currentPower());
        state.tick(ACCEPT);
        assertEquals(Long.MAX_VALUE - 1, state.transferredLast());
        assertEquals(0, state.currentPower());
    }

    @Test void longBoundarySimulationQuotesExactRoomWithoutMutation() {
        var state = state(5);
        inject(state, 0, 2, Long.MAX_VALUE / 2);
        long power = state.currentPower();
        int rotations = state.rotationData();
        assertEquals(Long.MAX_VALUE - power,
            state.inject(2, -1, Long.MAX_VALUE, true, null).acceptedPackets());
        assertEquals(0, state.inject(2, -2, 1, true, null).acceptedPackets());
        assertEquals(power, state.currentPower());
        assertEquals(2, state.currentSpeed());
        assertEquals(rotations, state.rotationData());
        assertFalse(state.jammed());
        state.tick(REFUSE);
        assertEquals(1, state.lastInputSides());
    }

    @Test void synchronousGearedPortalReturnIsRefusedAndRetainedPacketsResumeNextTick() {
        var state = state(100); // North/east gears, X axle: east output can return via west axle.
        inject(state, 2, -16, 9);
        var callbacks = new AtomicInteger();
        state.tick((side, speed, packets) -> {
            callbacks.incrementAndGet();
            if (side != 5) return 0;
            return state.inject(4, speed, packets, false, REFUSE).acceptedPackets();
        });
        assertEquals(2, callbacks.get());
        assertEquals(9, state.currentPower());
        assertEquals(0, state.transferredLast());
        assertEquals(1 << 2, state.lastInputSides());
        assertFalse(state.jammed());
        assertEquals(0, inject(state, 2, -16, 1)); // Wakes the unchanged remainder.
        state.tick(ACCEPT);
        assertEquals(0, state.currentPower());
        assertEquals(144, state.transferredLast());
        assertEquals(1, inject(state, 2, -16, 1)); // Accepted callback also released the guard.
    }

    @Test void synchronousFreeAxleReturnIsRefusedWithoutRecursiveOutputOrCharging() {
        var state = state(64);
        var callbacks = new AtomicInteger();
        var result = state.inject(4, 16, 3, false, (side, speed, packets) -> {
            callbacks.incrementAndGet();
            assertEquals(0, state.inject(4, speed, packets, true, null).acceptedPackets());
            return state.inject(4, speed, packets, false, ACCEPT).acceptedPackets();
        });
        assertEquals(0, result.acceptedPackets());
        assertEquals(1, callbacks.get());
        assertEquals(0, state.currentPower());
        assertEquals(3, state.inject(4, 16, 3, false, ACCEPT).acceptedPackets());
        assertEquals(3, state.inject(4, 16, 3, false, ACCEPT).acceptedPackets());
    }

    @Test void receiverExceptionReleasesEmissionGuardForGearedAndFreeAxleOwners() {
        var state = state(5);
        inject(state, 0, 16, 3);
        assertThrows(IllegalStateException.class, () -> state.tick((side, speed, packets) -> {
            throw new IllegalStateException("receiver failed");
        }));
        assertEquals(2, inject(state, 0, 16, 2));
        assertEquals(5, state.currentPower());
        state.tick(ACCEPT);
        assertEquals(80, state.transferredLast());
        state.configure(64);
        assertThrows(IllegalStateException.class, () -> state.inject(4, 16, 2, false, (s, v, p) -> {
            throw new IllegalStateException("free axle receiver failed");
        }));
        assertEquals(2, state.inject(4, 16, 2, false, ACCEPT).acceptedPackets());
    }

    @Test void retainedPowerSurvivesByteCounterBoundariesAndResumesWithoutReplacement() {
        var state = state(5);
        inject(state, 0, 16, 9);
        state.tick(REFUSE);
        // Source mIgnorePower is a byte: its 256th increment would wrap and replace
        // the retained buffer. The modern boolean deliberately never does that.
        for (int round = 1; round <= 257; round++) {
            assertEquals(0, inject(state, 0, 1, 1), "retained rejection round " + round);
            state.tick(REFUSE);
            assertEquals(9, state.currentPower(), "retained packets round " + round);
            assertEquals(16, state.currentSpeed(), "retained speed round " + round);
            assertEquals(0, state.transferredLast());
        }
        assertEquals(0, inject(state, 0, 1, 1));
        state.tick(ACCEPT);
        assertEquals(144, state.transferredLast());
        assertEquals(0, state.currentPower());
        assertEquals(1, inject(state, 0, 1, 1));
        state.tick(ACCEPT);
        assertEquals(1, state.transferredLast());
        assertEquals(0, state.currentPower());
    }

    @Test void malformedOffersAndReceiverCountsCannotCreatePower() {
        var state = state(5);
        assertThrows(IllegalArgumentException.class, () -> state.inject(6, 16, 1, false, REFUSE));
        assertThrows(IllegalArgumentException.class, () -> inject(state, 0, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> inject(state, 0, Long.MIN_VALUE, 1));
        assertThrows(IllegalArgumentException.class, () -> inject(state, 0, 16, 0));
        assertThrows(ArithmeticException.class, () -> inject(state, 0, Long.MAX_VALUE, 2));
        assertThrows(IllegalArgumentException.class, () -> state.configure(256));
        assertThrows(IllegalArgumentException.class, () -> state.restore(-1, false));
        assertThrows(IllegalArgumentException.class, () -> CustomGearboxState.validGeometry(-1));
        assertEquals(0, state.currentPower());
        inject(state, 0, 16, 2);
        assertThrows(IllegalArgumentException.class, () -> state.tick((side, speed, packets) -> packets + 1));
        assertEquals(2, state.currentPower());
        assertThrows(IllegalArgumentException.class, () -> state.tick((side, speed, packets) -> -1));
        assertEquals(2, state.currentPower());
        state.configure(64);
        assertThrows(IllegalArgumentException.class, () -> state.inject(4, 16, 2, false, (s,v,p) -> p+1));
        assertEquals(0, state.currentPower());
    }

    private static int configurationFor(int mask, int axis) { return mask | axis << 6; }
    private static boolean onAxis(int axis, int side) {
        return axis == 1 ? side >= 4 : axis == 2 ? side <= 1 : axis == 3 && side >= 2 && side <= 3;
    }
    private static long expectedOutputSpeed(int mask, int axis, int input, int output, long inputSign) {
        // Source receiver-relative sign rules, independent of production rotation bit packing.
        boolean inputGear = (mask & 1 << input) != 0;
        int drivenGear = inputGear ? input : input ^ 1;
        long gearInputSign = inputGear ? inputSign : -inputSign;
        int outputGear = (mask & 1 << output) != 0 ? output : output ^ 1;
        long sign;
        if (outputGear == drivenGear) sign = -gearInputSign;
        else if (outputGear == (drivenGear ^ 1))
            sign = onAxis(axis, drivenGear) ? gearInputSign : -gearInputSign;
        else sign = gearInputSign;
        if (outputGear != output) sign = -sign;
        return sign * 16;
    }
}
