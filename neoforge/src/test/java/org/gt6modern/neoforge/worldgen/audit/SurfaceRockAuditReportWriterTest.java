// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.gt6modern.core.worldgen.SurfaceRockPayload;
import org.gt6modern.core.worldgen.SurfaceRockPlacement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SurfaceRockAuditReportWriterTest {
    @Test
    void reportSortsCoordinatesCountsPayloadsAndFreezesTheDigest() {
        var report = SurfaceRockAuditReportWriter.report(List.of(
            rock(8, 70, -2, SurfaceRockPayload.FLINT),
            rock(-4, 82, 19, SurfaceRockPayload.METEORIC_IRON_RAW_ORE),
            rock(8, 71, -3, SurfaceRockPayload.FLINT),
            rock(1, 64, 1, SurfaceRockPayload.STONE_ROCK)
        ));

        assertEquals(4, report.get("observed_surface_rocks").getAsInt());
        assertEquals(
            "8a1ed2641c8c581d85e9351a6683fe011026241fdd24becc7ffc2608485b354b",
            report.get("deterministic_digest").getAsString()
        );
        var totals = report.getAsJsonArray("payload_totals");
        assertEquals("stone_rock", totals.get(0).getAsJsonObject()
            .get("payload").getAsString());
        assertEquals(1, totals.get(0).getAsJsonObject().get("count").getAsInt());
        assertEquals(2, totals.get(1).getAsJsonObject().get("count").getAsInt());
        assertEquals(0, totals.get(2).getAsJsonObject().get("count").getAsInt());
        assertEquals(1, totals.get(3).getAsJsonObject().get("count").getAsInt());
        assertEquals(-4, report.getAsJsonArray("rocks").get(0).getAsJsonObject()
            .get("x").getAsInt());
    }

    @Test
    void duplicateCoordinatesFailClosedEvenWhenPayloadsDiffer() {
        assertThrows(IllegalArgumentException.class, () ->
            SurfaceRockAuditReportWriter.report(List.of(
                rock(3, 72, 9, SurfaceRockPayload.FLINT),
                rock(3, 72, 9, SurfaceRockPayload.STONE_ROCK)
            ))
        );
    }

    @Test
    void writeUsesCanonicalLfOnEveryHost(@TempDir Path temporaryDirectory)
            throws IOException {
        SurfaceRockAuditReportWriter.write(
            temporaryDirectory,
            List.of(rock(1, 64, 1, SurfaceRockPayload.STONE_ROCK))
        );

        String json = Files.readString(
            temporaryDirectory.resolve(SurfaceRockAuditReportWriter.REPORT_FILE)
        );
        assertTrue(json.endsWith("\n"));
        assertFalse(json.contains("\r"));
    }

    private static SurfaceRockPlacement rock(
        int x,
        int y,
        int z,
        SurfaceRockPayload payload
    ) {
        return new SurfaceRockPlacement(x, y, z, payload);
    }
}
