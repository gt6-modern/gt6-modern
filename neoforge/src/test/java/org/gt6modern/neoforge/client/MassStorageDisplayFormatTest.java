package org.gt6modern.neoforge.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MassStorageDisplayFormatTest {

    private static final int FULL = 4096;

    private static MassStorageDisplayFormat.Display fmt(int id, int whole, int capacity) {
        return MassStorageDisplayFormat.format(id, whole, capacity);
    }

    @Test
    void boxIdsUseFourColumnsNormalColorAndRedOnFull() {
        int[] boxIds = {
                6993, 6994, 6995, 6996,
                6983, 6984, 6985, 6986, 6987, 6988, 6989, 6990, 6991, 6992,
                6997, 6998, 6999
        };
        assertEquals(17, boxIds.length);

        for (int id : boxIds) {
            boolean box = id >= 6993 && id <= 6996;
            MassStorageDisplayFormat.Display empty = fmt(id, 0, FULL);
            assertEquals("   0", empty.cells(), "id=" + id);
            assertEquals(box ? 0xFFFFFF : 0x202020, empty.rgb(), "id=" + id);
            assertEquals(4, empty.columns(), "id=" + id);

            MassStorageDisplayFormat.Display full = fmt(id, FULL, FULL);
            assertEquals(box ? "4096" : "100%", full.cells(), "id=" + id);
            assertEquals(0xFF0000, full.rgb(), "id=" + id);
            assertEquals(4, full.columns(), "id=" + id);
        }
    }

    @Test
    void standardAndLogisticsFormattingAndScaling() {
        MassStorageDisplayFormat.Display std = fmt(6000186, 12345, 1_000_000);
        assertEquals(" 12345", std.cells());
        assertEquals(0xFFFFFF, std.rgb());
        assertEquals(6, std.columns());

        MassStorageDisplayFormat.Display log = fmt(6200187, 12345, 1_000_000);
        assertEquals(" 12345", log.cells());
        assertEquals(0x00FFFF, log.rgb());
        assertEquals(6, log.columns());

        MassStorageDisplayFormat.Display stdFull = fmt(6000186, 1_000_000, 1_000_000);
        assertEquals(" 100% ", stdFull.cells());
        assertEquals(0xFF0000, stdFull.rgb());

        MassStorageDisplayFormat.Display logFull = fmt(6200187, 1_000_000, 1_000_000);
        assertEquals(" 100% ", logFull.cells());
        assertEquals(0xFF0000, logFull.rgb());
    }

    @Test
    void overflowTruncatesLeadingDigitsAndPercentBoundaries() {
        assertEquals("0001", fmt(6993, 10001, FULL).cells());
        assertEquals("3647", fmt(6993, Integer.MAX_VALUE, FULL).cells());

        MassStorageDisplayFormat.Display stdMax =
                fmt(6000186, Integer.MAX_VALUE, Integer.MAX_VALUE);
        assertEquals(" 100% ", stdMax.cells());
        assertEquals(0xFF0000, stdMax.rgb());

        assertEquals("   9", fmt(6983, 9, FULL).cells());
        assertEquals("  10", fmt(6983, 10, FULL).cells());
        assertEquals("  99", fmt(6983, 99, FULL).cells());
        assertEquals(" 100", fmt(6983, 100, FULL).cells());
    }

    @Test
    void invalidArgumentsThrowAndGeometryIsExact() {
        assertThrows(IllegalArgumentException.class, () -> fmt(42, 0, FULL));
        assertThrows(IllegalArgumentException.class, () -> fmt(6000186, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> fmt(6993, -1, FULL));
        assertThrows(IllegalArgumentException.class, () -> fmt(6993, 0, -5));

        MassStorageDisplayFormat.Display four = fmt(6993, 0, FULL);
        assertEquals(0.25, four.xStart(), 1e-9);
        assertEquals(0.75, four.xEnd(), 1e-9);
        assertEquals(0.75, four.yStart(), 1e-9);
        assertEquals(0.875, four.yEnd(), 1e-9);

        MassStorageDisplayFormat.Display six = fmt(6000186, 0, 1_000_000);
        assertEquals(0.125, six.xStart(), 1e-9);
        assertEquals(0.875, six.xEnd(), 1e-9);
        assertEquals(0.75, six.yStart(), 1e-9);
        assertEquals(0.875, six.yEnd(), 1e-9);
    }
    @Test
    void displayPlaneClearsNonOpaqueCover() {
        assertEquals(0.502f, MassStorageDisplayFormat.frontDepth(false));
        assertEquals(0.508f, MassStorageDisplayFormat.frontDepth(true));
        org.junit.jupiter.api.Assertions.assertTrue(
            MassStorageDisplayFormat.frontDepth(true) - 0.0005f > 0.506f);
    }
}
