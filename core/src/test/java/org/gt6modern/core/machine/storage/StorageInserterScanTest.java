// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

class StorageInserterScanTest {
    private record Column(int x, int y, int z) { }

    @Test
    void allSevenFailedDescentProbesReturnWithoutAnEighthOrAnyRay() {
        List<Column> visited = new ArrayList<>();
        StorageInserterScan.scan(10, 30, 20, false, () -> true, (x, y, z) -> {
            visited.add(new Column(x, y, z));
            return true;
        });
        assertEquals(List.of(new Column(10, 29, 20), new Column(10, 28, 20),
                new Column(10, 27, 20), new Column(10, 26, 20), new Column(10, 25, 20),
                new Column(10, 24, 20), new Column(10, 23, 20)), visited);
    }

    @Test
    void seventhSuccessfulProbeStillStartsAllFourRaysAtThatHeight() {
        List<Column> visited = new ArrayList<>();
        StorageInserterScan.scan(10, 30, 20, false, () -> true, (x, y, z) -> {
            visited.add(new Column(x, y, z));
            return visited.size() != 7;
        });
        assertEquals(11, visited.size());
        assertEquals(new Column(10, 23, 20), visited.get(6));
        assertEquals(List.of(new Column(10, 23, 20), new Column(10, 23, 20),
                new Column(10, 23, 20), new Column(10, 23, 20)), visited.subList(7, 11));
    }

    @Test
    void exactOrderIncludesRepeatedCenterAndOffsetsZeroThroughFortyNine() {
        List<Column> visited = new ArrayList<>();
        StorageInserterScan.scan(10, 30, 20, false,
                () -> { throw new AssertionError("Bulk mode must ignore the selected stack"); },
                (x, y, z) -> {
                    visited.add(new Column(x, y, z));
                    return false;
                });
        List<Column> expected = new ArrayList<>();
        expected.add(new Column(10, 29, 20));
        for (int offset = 0; offset <= 49; offset++) {
            expected.add(new Column(10 + offset, 29, 20));
            expected.add(new Column(10 - offset, 29, 20));
            expected.add(new Column(10, 29, 20 + offset));
            expected.add(new Column(10, 29, 20 - offset));
        }
        assertEquals(expected, visited);
        assertEquals(201, visited.size());
        assertFalse(visited.contains(new Column(60, 29, 20)));
        assertFalse(visited.contains(new Column(-40, 29, 20)));
        assertFalse(visited.contains(new Column(10, 29, 70)));
        assertFalse(visited.contains(new Column(10, 29, -30)));
    }

    @Test
    void eachRayStopsIndependentlyAndNeverRestartsAfterItsFirstGap() {
        List<Column> visited = new ArrayList<>();
        StorageInserterScan.scan(0, 10, 0, false, () -> true, (x, y, z) -> {
            visited.add(new Column(x, y, z));
            return x == 1 || x == -2 || z == 3 || z == -4;
        });
        assertEquals(List.of(
                new Column(0, 9, 0),
                new Column(0, 9, 0), new Column(0, 9, 0),
                new Column(0, 9, 0), new Column(0, 9, 0),
                new Column(1, 9, 0), new Column(-1, 9, 0),
                new Column(0, 9, 1), new Column(0, 9, -1),
                new Column(-2, 9, 0), new Column(0, 9, 2), new Column(0, 9, -2),
                new Column(0, 9, 3), new Column(0, 9, -3), new Column(0, 9, -4)), visited);
    }

    @Test
    void heldExhaustionDuringDescentPreventsAllRayCalls() {
        List<Column> visited = new ArrayList<>();
        AtomicBoolean empty = new AtomicBoolean();
        StorageInserterScan.scan(4, 8, 12, true, empty::get, (x, y, z) -> {
            visited.add(new Column(x, y, z));
            empty.set(true);
            return false;
        });
        assertEquals(List.of(new Column(4, 7, 12)), visited);
    }

    @Test
    void heldExhaustionIsCheckedBetweenEachOfTheFourDirections() {
        for (int exhaustedCall = 2; exhaustedCall <= 5; exhaustedCall++) {
            int limit = exhaustedCall;
            List<Column> visited = new ArrayList<>();
            AtomicBoolean empty = new AtomicBoolean();
            StorageInserterScan.scan(0, 10, 0, true, empty::get, (x, y, z) -> {
                visited.add(new Column(x, y, z));
                empty.set(visited.size() == limit);
                return false;
            });
            assertEquals(limit, visited.size());
        }
    }

    @Test
    void failedProbesDoNotChangeTheChosenRayHeightAfterSuccess() {
        List<Column> visited = new ArrayList<>();
        StorageInserterScan.scan(-2, 5, -3, false, () -> true, (x, y, z) -> {
            visited.add(new Column(x, y, z));
            return visited.size() != 3;
        });
        assertEquals(List.of(new Column(-2, 4, -3), new Column(-2, 3, -3),
                new Column(-2, 2, -3), new Column(-2, 2, -3), new Column(-2, 2, -3),
                new Column(-2, 2, -3), new Column(-2, 2, -3)), visited);
    }
}
