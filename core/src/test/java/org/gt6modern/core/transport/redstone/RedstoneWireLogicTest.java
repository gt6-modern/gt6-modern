// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport.redstone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.gt6modern.core.transport.redstone.RedstoneWireLogic.Node;
import org.gt6modern.core.transport.redstone.RedstoneWireLogic.Result;
import org.junit.jupiter.api.Test;

class RedstoneWireLogicTest {

    private static final long MAX = RedstoneWireLogic.MAX_RANGE;

    private static Node node(long loss, int mode, int previous, int[] vanilla, int[] neighbours) {
        return new Node(loss, mode, previous, vanilla, neighbours);
    }

    private static Node noNeighbourNode(long loss, int mode, int previous, int[] vanilla) {
        return node(loss, mode, previous, vanilla, new int[]{-1, -1, -1, -1, -1, -1});
    }

    private static int[] zeros6() {
        return new int[]{0, 0, 0, 0, 0, 0};
    }

    private static int[] minus1s6() {
        return new int[]{-1, -1, -1, -1, -1, -1};
    }

    @Test
    void lossForLegacyIdMatchesPinnedFractions() {
        long sixteenth = MAX / 16;
        long sixtyFourth = MAX / 64;
        assertEquals(134217727L, sixteenth);
        assertEquals(33554431L, sixtyFourth);
        assertEquals(sixteenth, RedstoneWireLogic.lossForLegacyId(27000));
        assertEquals(sixteenth, RedstoneWireLogic.lossForLegacyId(27006));
        assertEquals(sixteenth, RedstoneWireLogic.lossForLegacyId(27500));
        assertEquals(sixteenth, RedstoneWireLogic.lossForLegacyId(27506));
        assertEquals(sixtyFourth, RedstoneWireLogic.lossForLegacyId(27050));
        assertEquals(sixtyFourth, RedstoneWireLogic.lossForLegacyId(27056));
    }

    @Test
    void invalidLegacyIdThrows() {
        assertThrows(IllegalArgumentException.class, () -> RedstoneWireLogic.lossForLegacyId(27001));
        assertThrows(IllegalArgumentException.class, () -> RedstoneWireLogic.lossForLegacyId(0));
        assertThrows(IllegalArgumentException.class, () -> RedstoneWireLogic.lossForLegacyId(-1));
    }

    @Test
    void sourceLevel15FirstRawIsMaxMinusLoss() {
        long loss = 134217727L;
        int[] vanilla = new int[]{0, 0, 0, 0, 15, 0};
        List<Result> r = RedstoneWireLogic.solve(List.of(noNeighbourNode(loss, 0, -1, vanilla)));
        assertEquals(15L * MAX - loss, r.get(0).value());
        assertEquals(4, r.get(0).receivedSide());
    }

    @Test
    void secondLegDecaysBySourceLoss() {
        long loss = 134217727L;
        int[] sourceLevels = new int[]{0, 0, 0, 0, 15, 0};
        Node a = node(loss, 0, -1, sourceLevels, new int[]{-1, -1, -1, -1, -1, 1});
        Node b = node(loss, 0, -1, zeros6(), new int[]{-1, -1, -1, -1, 0, -1});
        List<Result> r = RedstoneWireLogic.solve(List.of(a, b));
        assertEquals(15L * MAX - loss, r.get(0).value());
        assertEquals(15L * MAX - 2L * loss, r.get(1).value());
        assertEquals(4, r.get(0).receivedSide());
        assertEquals(4, r.get(1).receivedSide());
    }

    @Test
    void asymmetricReceiverLossUsesSourceLossPerHop() {
        long loss16 = 134217727L;
        long loss64 = 33554431L;
        int[] v15 = new int[]{0, 0, 0, 0, 15, 0};
        Node a = node(loss16, 0, -1, v15, new int[]{-1, -1, -1, -1, -1, 1});
        Node b = node(loss64, 0, -1, zeros6(), new int[]{-1, -1, -1, -1, 0, 2});
        Node c = node(loss64, 0, -1, zeros6(), new int[]{-1, -1, -1, -1, 1, -1});
        List<Result> r = RedstoneWireLogic.solve(List.of(a, b, c));
        assertEquals(15L * MAX - loss16, r.get(0).value());
        assertEquals(15L * MAX - 2L * loss16, r.get(1).value());
        assertEquals(15L * MAX - 2L * loss16 - loss64, r.get(2).value());
        assertEquals(4, r.get(0).receivedSide());
        assertEquals(4, r.get(1).receivedSide());
        assertEquals(4, r.get(2).receivedSide());
    }

    @Test
    void asymmetricLossReceiverDirectionRegression() {
        long loss64 = 33554431L;
        long loss16 = 134217727L;
        int[] v15 = new int[]{0, 0, 0, 0, 15, 0};
        Node a = node(loss64, 0, -1, v15, new int[]{-1, -1, -1, -1, -1, 1});
        Node b = node(loss16, 0, -1, zeros6(), new int[]{-1, -1, -1, -1, 0, 2});
        Node c = node(loss16, 0, -1, zeros6(), new int[]{-1, -1, -1, -1, 1, -1});
        List<Result> r = RedstoneWireLogic.solve(List.of(a, b, c));
        assertEquals(15L * MAX - loss64, r.get(0).value());
        assertEquals(15L * MAX - 2L * loss64, r.get(1).value());
        assertEquals(15L * MAX - 2L * loss64 - loss16, r.get(2).value());
        assertEquals(4, r.get(0).receivedSide());
        assertEquals(4, r.get(1).receivedSide());
        assertEquals(4, r.get(2).receivedSide());
    }


    @Test
    void precisionBoundaryRealChainLoss16() {
        long loss = 134217727L;
        int length = 20;
        List<Node> nodes = new ArrayList<>(length);
        for (int i = 0; i < length; i++) {
            int[] neighbours = minus1s6();
            if (i > 0) {
                neighbours[0] = i - 1;
            }
            if (i + 1 < length) {
                neighbours[1] = i + 1;
            }
            int[] vanilla = (i == 0) ? new int[]{1, 0, 0, 0, 0, 0} : zeros6();
            nodes.add(node(loss, 0, -1, vanilla, neighbours));
        }
        List<Result> r = RedstoneWireLogic.solve(nodes);
        assertEquals(MAX - loss, r.get(0).value());
        assertEquals(15L, r.get(15).value());
        assertEquals(0L, r.get(16).value());
        assertEquals(1, RedstoneWireLogic.visualSignal(r.get(15).value()));
        assertEquals(0, RedstoneWireLogic.visualSignal(r.get(16).value()));
    }

    @Test
    void precisionBoundaryRealChainLoss64() {
        long loss = 33554431L;
        int length = 70;
        List<Node> nodes = new ArrayList<>(length);
        for (int i = 0; i < length; i++) {
            int[] neighbours = minus1s6();
            if (i > 0) {
                neighbours[0] = i - 1;
            }
            if (i + 1 < length) {
                neighbours[1] = i + 1;
            }
            int[] vanilla = (i == 0) ? new int[]{1, 0, 0, 0, 0, 0} : zeros6();
            nodes.add(node(loss, 0, -1, vanilla, neighbours));
        }
        List<Result> r = RedstoneWireLogic.solve(nodes);
        assertEquals(MAX - loss, r.get(0).value());
        assertEquals(63L, r.get(63).value());
        assertEquals(0L, r.get(64).value());
    }

    @Test
    void modeActsAsLocalSource() {
        long loss = MAX / 16;
        List<Result> r = RedstoneWireLogic.solve(List.of(noNeighbourNode(loss, 7, -1, zeros6())));
        assertEquals(7L * MAX - loss, r.get(0).value());
        assertEquals(-1, r.get(0).receivedSide());
    }

    @Test
    void tieBreaksByLowestIndexExcludingPreviouslyReceived() {
        long loss = MAX / 16;
        // WEST face 4 and EAST face 5 both level 12
        int[] vanilla = new int[]{0, 0, 0, 0, 12, 12};
        Node a = noNeighbourNode(loss, 0, 5, vanilla);
        List<Result> r = RedstoneWireLogic.solve(List.of(a));
        assertEquals(12L * MAX - loss, r.get(0).value());
        // previous EAST=5, its candidate ties baseline? candidate = 12*MAX - loss = value
        // baseline mode 0 -> 0-loss clamped 0. candidate EAST = 12*MAX-loss > 0, kept as previous first.
        // Then WEST face4 candidate equal, not strictly greater, WEST scan face4 < 5 comparison?
        // scan order 0..5: faces 0..3 zero candidate; face4 WEST candidate equals best -> not updated.
        // Result: previous EAST=5 retained.
        assertEquals(5, r.get(0).receivedSide());
    }

    @Test
    void tieDefaultChoosesLowestIndexWithoutPrevious() {
        long loss = MAX / 16;
        int[] vanilla = new int[]{0, 0, 0, 0, 12, 12};
        Node a = noNeighbourNode(loss, 0, -1, vanilla);
        List<Result> r = RedstoneWireLogic.solve(List.of(a));
        assertEquals(12L * MAX - loss, r.get(0).value());
        assertEquals(4, r.get(0).receivedSide());
    }

    @Test
    void modeEqualInputTieIsUndirected() {
        long loss = MAX / 16;
        int[] vanilla = new int[]{0, 0, 0, 0, 0, 12};
        Node a = noNeighbourNode(loss, 12, -1, vanilla);
        List<Result> r = RedstoneWireLogic.solve(List.of(a));
        // baseline mode 12: 12*MAX - loss; EAST face5 vanilla 12 candidate equal, not strictly greater.
        assertEquals(12L * MAX - loss, r.get(0).value());
        assertEquals(-1, r.get(0).receivedSide());
    }

    @Test
    void strongestExternalWinsAcrossFaces() {
        long loss = MAX / 16;
        int[] vanilla = new int[]{0, 15, 0, 0, 0, 3};
        Node a = noNeighbourNode(loss, 2, -1, vanilla);
        List<Result> r = RedstoneWireLogic.solve(List.of(a));
        assertEquals(15L * MAX - loss, r.get(0).value());
        assertEquals(1, r.get(0).receivedSide());
    }

    @Test
    void weakAndDirectOutputParityWhenNoDeduction() {
        long loss = MAX / 16;
        int[] vanilla = new int[]{15, 0, 0, 0, 0, 0};
        List<Result> r = RedstoneWireLogic.solve(List.of(noNeighbourNode(loss, 0, -1, vanilla)));
        long raw = r.get(0).value();
        assertEquals(15, RedstoneWireLogic.outputSignal(raw, -1, 0, true, false, false));
        assertEquals(15, RedstoneWireLogic.outputSignal(raw, -1, 1, true, false, false));
    }

    @Test
    void comparatorIsFloorAndVisualIsCeil() {
        assertEquals(1, RedstoneWireLogic.comparatorSignal(MAX));
        assertEquals(1, RedstoneWireLogic.visualSignal(MAX));
        assertEquals(0, RedstoneWireLogic.comparatorSignal(MAX - 1L));
        assertEquals(1, RedstoneWireLogic.visualSignal(MAX - 1L));
        assertEquals(1, RedstoneWireLogic.comparatorSignal(MAX + 1L));
        assertEquals(2, RedstoneWireLogic.visualSignal(MAX + 1L));
        assertEquals(0, RedstoneWireLogic.comparatorSignal(0L));
        assertEquals(0, RedstoneWireLogic.visualSignal(0L));
        assertEquals(15, RedstoneWireLogic.comparatorSignal(15L * MAX));
        assertEquals(15, RedstoneWireLogic.visualSignal(15L * MAX));
    }

    @Test
    void dustOrSolidDeductsOneVisualLevel() {
        long raw = 15L * MAX;
        assertEquals(15, RedstoneWireLogic.outputSignal(raw, -1, 0, true, false, false));
        assertEquals(14, RedstoneWireLogic.outputSignal(raw, -1, 0, true, false, true));
    }

    @Test
    void allSixReceivedFacesAreSuppressed() {
        long raw = 15L * MAX;
        for (int side = 0; side < 6; side++) {
            assertEquals(0, RedstoneWireLogic.outputSignal(raw, side, side, true, false, false),
                    "received face " + side + " must be suppressed");
        }
    }

    @Test
    void closedOrWireTargetGivesZero() {
        long raw = 15L * MAX;
        assertEquals(0, RedstoneWireLogic.outputSignal(raw, -1, 0, false, false, false));
        assertEquals(0, RedstoneWireLogic.outputSignal(raw, -1, 0, true, true, false));
    }

    @Test
    void disconnectedEdgesAreIgnored() {
        long loss = MAX / 16;
        int[] source = new int[]{15, 0, 0, 0, 0, 0};
        Node a = node(loss, 0, -1, source, minus1s6());
        Node b = noNeighbourNode(loss, 0, -1, zeros6());
        List<Result> r = RedstoneWireLogic.solve(List.of(a, b));
        assertEquals(15L * MAX - loss, r.get(0).value());
        assertEquals(0L, r.get(1).value());
    }

    @Test
    void persistentEdgeCycleSourceRemovalClearsAll() {
        long loss = MAX / 16;
        int[] source = new int[]{15, 0, 0, 0, 0, 0};
        // triangle: 0-1 (EAST5/WEST4), 1-2 (EAST5/WEST4), 2-0 (EAST5/WEST4)
        Node a = node(loss, 0, -1, source, new int[]{-1, -1, -1, -1, 2, 1});
        Node b = node(loss, 0, -1, zeros6(), new int[]{-1, -1, -1, -1, 0, 2});
        Node c = node(loss, 0, -1, zeros6(), new int[]{-1, -1, -1, -1, 1, 0});
        List<Result> withSource = RedstoneWireLogic.solve(List.of(a, b, c));
        assertEquals(15L * MAX - loss, withSource.get(0).value());
        assertEquals(15L * MAX - 2L * loss, withSource.get(1).value());
        assertEquals(15L * MAX - 2L * loss, withSource.get(2).value());

        // keep triangle edges, only zero the source vanilla
        Node aNo = node(loss, 0, -1, zeros6(), new int[]{-1, -1, -1, -1, 2, 1});
        Node bNo = node(loss, 0, -1, zeros6(), new int[]{-1, -1, -1, -1, 0, 2});
        Node cNo = node(loss, 0, -1, zeros6(), new int[]{-1, -1, -1, -1, 1, 0});
        List<Result> cleared = RedstoneWireLogic.solve(List.of(aNo, bNo, cNo));
        assertEquals(0L, cleared.get(0).value());
        assertEquals(0L, cleared.get(1).value());
        assertEquals(0L, cleared.get(2).value());
        assertEquals(-1, cleared.get(0).receivedSide());
        assertEquals(-1, cleared.get(1).receivedSide());
        assertEquals(-1, cleared.get(2).receivedSide());
    }

    @Test
    void longChainLossOneExercisesAllNodesWithoutRecursion() {
        int length = 5000;
        long loss = 1L;
        List<Node> nodes = new ArrayList<>(length);
        for (int i = 0; i < length; i++) {
            int[] neighbours = minus1s6();
            if (i > 0) {
                neighbours[0] = i - 1;
            }
            if (i + 1 < length) {
                neighbours[1] = i + 1;
            }
            int[] vanilla = (i == 0) ? new int[]{15, 0, 0, 0, 0, 0} : zeros6();
            nodes.add(node(loss, 0, -1, vanilla, neighbours));
        }
        List<Result> r = RedstoneWireLogic.solve(nodes);
        assertEquals(length, r.size());
        assertEquals(15L * MAX - 1L, r.get(0).value());
        assertEquals(15L * MAX - 5000L, r.get(length - 1).value());
        assertEquals(0, r.get(1).receivedSide());
        assertEquals(0, r.get(length - 1).receivedSide());
    }

    @Test
    void malformedArraysThrow() {
        assertThrows(IllegalArgumentException.class,
                () -> new Node(1L, 0, -1, new int[]{0, 0, 0}, minus1s6()));
        assertThrows(IllegalArgumentException.class,
                () -> new Node(1L, 0, -1, zeros6(), new int[]{0, 0, 0}));
        assertThrows(IllegalArgumentException.class,
                () -> new Node(1L, 0, -1, new int[]{16, 0, 0, 0, 0, 0}, minus1s6()));
    }

    @Test
    void malformedNeighbourIdsThrow() {
        Node bad = node(1L, 0, -1, zeros6(), new int[]{5, -1, -1, -1, -1, -1});
        assertThrows(IllegalArgumentException.class, () -> RedstoneWireLogic.solve(List.of(bad)));
        Node negative = node(1L, 0, -1, zeros6(), new int[]{-2, -1, -1, -1, -1, -1});
        assertThrows(IllegalArgumentException.class, () -> RedstoneWireLogic.solve(List.of(negative)));
    }

    @Test
    void propertyArraysAreCopied() {
        int[] vanilla = new int[]{15, 0, 0, 0, 0, 0};
        int[] neighbours = new int[]{1, -1, -1, -1, -1, -1};
        Node n = new Node(MAX / 16, 0, -1, vanilla, neighbours);
        vanilla[0] = 0;
        neighbours[0] = -1;
        assertEquals(15, n.vanillaLevels()[0]);
        assertEquals(1, n.neighbours()[0]);
    }

    @Test
    void progressScalesTo16000() {
        assertEquals(0L, RedstoneWireLogic.progress(0L));
        assertEquals(16000L, RedstoneWireLogic.progress(16L * MAX));
    }

    @Test
    void emptyGraphYieldsNoResults() {
        List<Result> r = RedstoneWireLogic.solve(List.of());
        assertEquals(0, r.size());
    }

    @Test
    void maxRangeLiteralMatchesIntegerMaxValue() {
        assertEquals(2147483647L, MAX);
    }

    @Test
    void wireNeighbourFaceDoesNotSeedVanillaExternal() {
        long loss = MAX / 16;
        // node has neighbours on face5 and a vanilla value on that face; vanilla must be ignored
        Node a = node(loss, 0, -1, new int[]{0, 0, 0, 0, 0, 15}, new int[]{-1, -1, -1, -1, -1, 1});
        Node b = noNeighbourNode(loss, 0, -1, zeros6());
        List<Result> r = RedstoneWireLogic.solve(List.of(a, b));
        assertEquals(0L, r.get(0).value());
        assertEquals(0L, r.get(1).value());
    }
}
