// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.audit.WorldgenAuditBounds;
import org.gt6modern.core.worldgen.audit.WorldgenAuditMode;
import org.gt6modern.core.worldgen.audit.WorldgenAuditPolicy;
import org.gt6modern.core.worldgen.audit.WorldgenDistributionAccumulator;
import org.gt6modern.core.worldgen.audit.WorldgenDistributionSnapshot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WorldgenAuditReportWriterTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void writerEmitsStableJsonAndCsvWithZeroCountTargets() throws Exception {
        WorldgenDistributionSnapshot snapshot = baselineSnapshot();
        List<String> violations = WorldgenAuditReportWriter.write(
            temporaryDirectory,
            snapshot,
            List.of(new WorldgenChunkTiming(0, 0, 2_000_000L, 1_000_000L)),
            "1.21.1",
            "0.0.1-dev"
        );

        assertTrue(violations.isEmpty());
        JsonObject summary = JsonParser.parseString(Files.readString(
            temporaryDirectory.resolve(WorldgenAuditReportWriter.SUMMARY_FILE)
        )).getAsJsonObject();
        assertEquals("passed", summary.get("status").getAsString());
        assertEquals("vanilla_baseline", summary.get("mode").getAsString());
        assertEquals(
            snapshot.deterministicDigest(),
            summary.get("deterministic_digest").getAsString()
        );
        assertEquals(
            WorldgenAuditPolicy.ALL_TRACKED_ORES.size(),
            summary.getAsJsonArray("block_totals").size()
        );
        assertEquals(
            3.0,
            summary.getAsJsonObject("performance")
                .get("maximum_chunk_elapsed_ms")
                .getAsDouble()
        );
        String counts = Files.readString(
            temporaryDirectory.resolve(WorldgenAuditReportWriter.COUNTS_FILE)
        );
        assertTrue(counts.startsWith("mode,seed,block,minimum_y"));
        assertTrue(counts.contains("minecraft:iron_ore"));
        assertTrue(Files.exists(
            temporaryDirectory.resolve(WorldgenAuditReportWriter.TIMINGS_FILE)
        ));
    }

    @Test
    void baselinePreparationIsEmptyAndScheduleIsFullXz() throws Exception {
        WorldgenAuditReportWriter.write(
            temporaryDirectory,
            baselineSnapshot(),
            List.of(new WorldgenChunkTiming(0, 0, 1_000_000L, 1_000_000L)),
            List.of(),
            "1.21.1",
            "0.0.1-dev"
        );

        JsonObject summary = JsonParser.parseString(Files.readString(
            temporaryDirectory.resolve(WorldgenAuditReportWriter.SUMMARY_FILE)
        )).getAsJsonObject();
        assertEquals(
            "full-xz-v1",
            summary.get("generation_schedule").getAsString()
        );
        assertEquals(
            0,
            summary.getAsJsonArray("preparation_chunk_timings").size()
        );
        assertEquals(
            1.0,
            summary.getAsJsonObject("performance")
                .get("generation_elapsed_ms")
                .getAsDouble()
        );
    }

    @Test
    void preparationTimingsBackTotalGenerationAndMaximumSample() throws Exception {
        WorldgenAuditReportWriter.write(
            temporaryDirectory,
            baselineSnapshot(),
            List.of(new WorldgenChunkTiming(0, 0, 2_000_000L, 1_000_000L)),
            List.of(new WorldgenChunkTiming(-1, -1, 7_000_000L, 0)),
            "1.21.1",
            "0.0.1-dev"
        );

        JsonObject summary = JsonParser.parseString(Files.readString(
            temporaryDirectory.resolve(WorldgenAuditReportWriter.SUMMARY_FILE)
        )).getAsJsonObject();
        JsonObject performance = summary.getAsJsonObject("performance");
        // generation total = 2ms bounded + 7ms preparation
        assertEquals(
            9.0,
            performance.get("generation_elapsed_ms").getAsDouble()
        );
        // max = max(3ms bounded total, 7ms preparation)
        assertEquals(
            7.0,
            performance.get("maximum_chunk_elapsed_ms").getAsDouble()
        );
        assertEquals(
            1,
            summary.getAsJsonArray("preparation_chunk_timings").size()
        );
    }

    @Test
    void sameCoordinatePreparationAndBoundedTimingsAreAddedNotDoubleCounted()
        throws Exception {
        WorldgenAuditReportWriter.write(
            temporaryDirectory,
            baselineSnapshot(),
            List.of(new WorldgenChunkTiming(0, 0, 19_000_000_000L, 1_000_000_000L)),
            List.of(new WorldgenChunkTiming(0, 0, 20_000_000_000L, 0)),
            "1.21.1",
            "0.0.1-dev"
        );

        JsonObject summary = JsonParser.parseString(Files.readString(
            temporaryDirectory.resolve(WorldgenAuditReportWriter.SUMMARY_FILE)
        )).getAsJsonObject();
        JsonObject performance = summary.getAsJsonObject("performance");
        assertEquals(
            39_000.0,
            performance.get("generation_elapsed_ms").getAsDouble()
        );
        assertEquals(1_000.0, performance.get("scan_elapsed_ms").getAsDouble());
        assertEquals(
            40_000.0,
            performance.get("maximum_chunk_elapsed_ms").getAsDouble()
        );
    }

    @Test
    void independentHaloPreparationIsNotSummedIntoMaximum() throws Exception {
        WorldgenAuditReportWriter.write(
            temporaryDirectory,
            baselineSnapshot(),
            List.of(new WorldgenChunkTiming(0, 0, 19_000_000_000L, 1_000_000_000L)),
            List.of(
                new WorldgenChunkTiming(0, 0, 20_000_000_000L, 0),
                new WorldgenChunkTiming(-1, -1, 25_000_000_000L, 0)
            ),
            "1.21.1",
            "0.0.1-dev"
        );

        JsonObject summary = JsonParser.parseString(Files.readString(
            temporaryDirectory.resolve(WorldgenAuditReportWriter.SUMMARY_FILE)
        )).getAsJsonObject();
        JsonObject performance = summary.getAsJsonObject("performance");
        assertEquals(
            40_000.0,
            performance.get("maximum_chunk_elapsed_ms").getAsDouble()
        );
    }

    @Test
    void invalidBoundedTimingIsStillRejectedWithPreparationPresent() {
        assertThrows(
            IllegalArgumentException.class,
            () -> WorldgenAuditReportWriter.write(
                temporaryDirectory,
                baselineSnapshot(),
                List.of(),
                List.of(new WorldgenChunkTiming(-1, -1, 5_000_000L, 0)),
                "1.21.1",
                "0.0.1-dev"
            )
        );
    }

    @Test
    void timingCoverageMustExactlyMatchChunkBounds() {
        assertThrows(
            IllegalArgumentException.class,
            () -> WorldgenAuditReportWriter.write(
                temporaryDirectory,
                baselineSnapshot(),
                List.of(),
                "1.21.1",
                "0.0.1-dev"
            )
        );
    }

    private static WorldgenDistributionSnapshot baselineSnapshot() {
        WorldgenDistributionAccumulator accumulator =
            new WorldgenDistributionAccumulator(
                WorldgenAuditMode.VANILLA_BASELINE,
                602_214_076_000L,
                NamespacedId.parse("minecraft:overworld"),
                "d".repeat(64),
                new WorldgenAuditBounds(0, 0, 0, 0, -64, 320),
                32
            );
        accumulator.recordOre(
            0,
            16,
            0,
            NamespacedId.parse("minecraft:iron_ore"),
            NamespacedId.parse("minecraft:plains")
        );
        return accumulator.snapshot();
    }
}
