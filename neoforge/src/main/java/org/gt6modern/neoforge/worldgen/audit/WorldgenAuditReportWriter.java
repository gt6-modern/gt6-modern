// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen.audit;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.gt6modern.core.worldgen.audit.WorldgenAuditPolicy;
import org.gt6modern.core.worldgen.audit.WorldgenDistributionSnapshot;
import org.gt6modern.core.worldgen.audit.WorldgenOreCount;
import org.gt6modern.core.worldgen.audit.WorldgenVeinIdentity;

/** Deterministic JSON/CSV projection for one authoritative server scan. */
public final class WorldgenAuditReportWriter {
    public static final String SUMMARY_FILE = "summary.json";
    public static final String COUNTS_FILE = "counts.csv";
    public static final String TIMINGS_FILE = "chunk-timings.csv";
    private static final Gson GSON = new GsonBuilder()
        .disableHtmlEscaping()
        .setPrettyPrinting()
        .create();

    private WorldgenAuditReportWriter() {
    }

    public static List<String> write(
        Path outputDirectory,
        WorldgenDistributionSnapshot snapshot,
        List<WorldgenChunkTiming> timings,
        String minecraftVersion,
        String gt6ModernVersion
    ) throws IOException {
        return write(
            outputDirectory,
            snapshot,
            timings,
            List.of(),
            minecraftVersion,
            gt6ModernVersion
        );
    }

    public static List<String> write(
        Path outputDirectory,
        WorldgenDistributionSnapshot snapshot,
        List<WorldgenChunkTiming> timings,
        List<WorldgenChunkTiming> preparationTimings,
        String minecraftVersion,
        String gt6ModernVersion
    ) throws IOException {
        Objects.requireNonNull(outputDirectory, "outputDirectory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(timings, "timings");
        Objects.requireNonNull(preparationTimings, "preparationTimings");
        requireVersion(minecraftVersion, "minecraftVersion");
        requireVersion(gt6ModernVersion, "gt6ModernVersion");
        List<WorldgenChunkTiming> orderedTimings = timings.stream().sorted().toList();
        List<WorldgenChunkTiming> orderedPreparationTimings =
            preparationTimings.stream().sorted().toList();
        validateTimings(snapshot, orderedTimings);
        List<String> violations = WorldgenAuditPolicy.violations(snapshot);

        Files.createDirectories(outputDirectory);
        Files.writeString(
            outputDirectory.resolve(SUMMARY_FILE),
            GSON.toJson(summary(
                snapshot,
                orderedTimings,
                orderedPreparationTimings,
                minecraftVersion,
                gt6ModernVersion,
                violations
            )) + System.lineSeparator(),
            StandardCharsets.UTF_8
        );
        Files.writeString(
            outputDirectory.resolve(COUNTS_FILE),
            countsCsv(snapshot),
            StandardCharsets.UTF_8
        );
        Files.writeString(
            outputDirectory.resolve(TIMINGS_FILE),
            timingsCsv(orderedTimings),
            StandardCharsets.UTF_8
        );
        return violations;
    }

    private static JsonObject summary(
        WorldgenDistributionSnapshot snapshot,
        List<WorldgenChunkTiming> timings,
        List<WorldgenChunkTiming> preparationTimings,
        String minecraftVersion,
        String gt6ModernVersion,
        List<String> violations
    ) {
        JsonObject root = new JsonObject();
        root.addProperty("schema_version", snapshot.schemaVersion());
        root.addProperty("status", violations.isEmpty() ? "passed" : "failed");
        root.addProperty("mode", snapshot.mode().serializedName());
        root.addProperty("minecraft_version", minecraftVersion);
        root.addProperty("gt6modern_version", gt6ModernVersion);
        root.addProperty(
            "generation_schedule",
            snapshot.mode()
                == org.gt6modern.core.worldgen.audit.WorldgenAuditMode.GT6_REPLACEMENT
                ? "features-halo1-xz-v1"
                : "full-xz-v1"
        );
        root.addProperty("seed", snapshot.seed());
        root.addProperty("dimension", snapshot.dimensionId().toString());
        root.addProperty("configuration_digest", snapshot.configurationDigest());
        root.addProperty("deterministic_digest", snapshot.deterministicDigest());
        root.addProperty("y_band_width", snapshot.yBandWidth());
        root.addProperty("observed_ore_blocks", snapshot.observedOreBlocks());

        JsonObject bounds = new JsonObject();
        bounds.addProperty("minimum_chunk_x", snapshot.bounds().minimumChunkX());
        bounds.addProperty("maximum_chunk_x", snapshot.bounds().maximumChunkX());
        bounds.addProperty("minimum_chunk_z", snapshot.bounds().minimumChunkZ());
        bounds.addProperty("maximum_chunk_z", snapshot.bounds().maximumChunkZ());
        bounds.addProperty("minimum_build_y", snapshot.bounds().minimumBuildY());
        bounds.addProperty(
            "maximum_build_y_exclusive",
            snapshot.bounds().maximumBuildYExclusive()
        );
        bounds.addProperty("chunk_count", snapshot.bounds().chunkCount());
        root.add("bounds", bounds);

        long generationNanos = timings.stream()
            .mapToLong(WorldgenChunkTiming::generationNanos)
            .sum()
            + preparationTimings.stream()
                .mapToLong(WorldgenChunkTiming::generationNanos)
                .sum();
        long scanNanos = timings.stream().mapToLong(WorldgenChunkTiming::scanNanos).sum();
        Map<Long, Long> maximumByCoordinate = new HashMap<>();
        for (WorldgenChunkTiming timing : timings) {
            long key = packCoordinate(timing.chunkX(), timing.chunkZ());
            maximumByCoordinate.merge(
                key,
                timing.totalNanos(),
                Math::addExact
            );
        }
        for (WorldgenChunkTiming timing : preparationTimings) {
            long key = packCoordinate(timing.chunkX(), timing.chunkZ());
            maximumByCoordinate.merge(
                key,
                Math.addExact(timing.generationNanos(), timing.scanNanos()),
                Math::addExact
            );
        }
        long maximumChunkNanos = maximumByCoordinate.values().stream()
            .mapToLong(Long::longValue)
            .max()
            .orElse(0);
        JsonObject performance = new JsonObject();
        performance.addProperty("generation_elapsed_ms", nanosToMillis(generationNanos));
        performance.addProperty("scan_elapsed_ms", nanosToMillis(scanNanos));
        performance.addProperty(
            "maximum_chunk_elapsed_ms",
            nanosToMillis(maximumChunkNanos)
        );
        root.add("performance", performance);

        JsonArray violationArray = new JsonArray();
        violations.forEach(violationArray::add);
        root.add("invariant_violations", violationArray);

        JsonArray totals = new JsonArray();
        WorldgenAuditPolicy.ALL_TRACKED_ORES.stream().sorted().forEach(blockId -> {
            JsonObject total = new JsonObject();
            total.addProperty("block", blockId.toString());
            total.addProperty("count", snapshot.blockTotal(blockId));
            totals.add(total);
        });
        root.add("block_totals", totals);

        JsonArray counts = new JsonArray();
        snapshot.counts().forEach(count -> counts.add(countJson(count)));
        root.add("counts", counts);

        JsonArray veins = new JsonArray();
        snapshot.veins().forEach(vein -> veins.add(veinJson(vein)));
        root.add("veins", veins);

        JsonArray timingSamples = new JsonArray();
        timings.forEach(timing -> {
            JsonObject sample = new JsonObject();
            sample.addProperty("chunk_x", timing.chunkX());
            sample.addProperty("chunk_z", timing.chunkZ());
            sample.addProperty(
                "generation_elapsed_ms",
                nanosToMillis(timing.generationNanos())
            );
            sample.addProperty("scan_elapsed_ms", nanosToMillis(timing.scanNanos()));
            timingSamples.add(sample);
        });
        root.add("chunk_timings", timingSamples);

        JsonArray preparationSamples = new JsonArray();
        preparationTimings.forEach(timing -> {
            JsonObject sample = new JsonObject();
            sample.addProperty("chunk_x", timing.chunkX());
            sample.addProperty("chunk_z", timing.chunkZ());
            sample.addProperty(
                "preparation_elapsed_ms",
                nanosToMillis(timing.generationNanos())
            );
            preparationSamples.add(sample);
        });
        root.add("preparation_chunk_timings", preparationSamples);
        return root;
    }

    private static JsonObject countJson(WorldgenOreCount count) {
        JsonObject value = new JsonObject();
        value.addProperty("block", count.blockId().toString());
        value.addProperty("minimum_y", count.yBand().minimumY());
        value.addProperty("maximum_y_exclusive", count.yBand().maximumYExclusive());
        value.addProperty("biome", count.biomeId().toString());
        value.addProperty("count", count.count());
        return value;
    }

    private static JsonObject veinJson(WorldgenVeinIdentity vein) {
        JsonObject value = new JsonObject();
        value.addProperty("region_x", vein.regionX());
        value.addProperty("region_z", vein.regionZ());
        value.addProperty("definition", vein.definitionId().toString());
        value.addProperty("identity_seed", Long.toUnsignedString(vein.identitySeed()));
        return value;
    }

    private static String countsCsv(WorldgenDistributionSnapshot snapshot) {
        StringBuilder csv = new StringBuilder(
            "mode,seed,block,minimum_y,maximum_y_exclusive,biome,count\n"
        );
        for (WorldgenOreCount count : snapshot.counts()) {
            csv.append(snapshot.mode().serializedName()).append(',')
                .append(snapshot.seed()).append(',')
                .append(count.blockId()).append(',')
                .append(count.yBand().minimumY()).append(',')
                .append(count.yBand().maximumYExclusive()).append(',')
                .append(count.biomeId()).append(',')
                .append(count.count()).append('\n');
        }
        return csv.toString();
    }

    private static String timingsCsv(List<WorldgenChunkTiming> timings) {
        StringBuilder csv = new StringBuilder(
            "chunk_x,chunk_z,generation_elapsed_ms,scan_elapsed_ms\n"
        );
        for (WorldgenChunkTiming timing : timings) {
            csv.append(timing.chunkX()).append(',')
                .append(timing.chunkZ()).append(',')
                .append(nanosToMillis(timing.generationNanos())).append(',')
                .append(nanosToMillis(timing.scanNanos())).append('\n');
        }
        return csv.toString();
    }

    private static double nanosToMillis(long nanos) {
        return nanos / 1_000_000.0;
    }

    private static void validateTimings(
        WorldgenDistributionSnapshot snapshot,
        List<WorldgenChunkTiming> timings
    ) {
        if (timings.size() != snapshot.bounds().chunkCount()) {
            throw new IllegalArgumentException(
                "Worldgen chunk timing count does not match declared bounds"
            );
        }
        Set<Long> coordinates = new HashSet<>();
        for (WorldgenChunkTiming timing : timings) {
            if (timing.chunkX() < snapshot.bounds().minimumChunkX()
                || timing.chunkX() > snapshot.bounds().maximumChunkX()
                || timing.chunkZ() < snapshot.bounds().minimumChunkZ()
                || timing.chunkZ() > snapshot.bounds().maximumChunkZ()) {
                throw new IllegalArgumentException(
                    "Worldgen chunk timing is outside declared bounds"
                );
            }
            long key = packCoordinate(timing.chunkX(), timing.chunkZ());
            if (!coordinates.add(key)) {
                throw new IllegalArgumentException("Duplicate worldgen chunk timing");
            }
        }
    }

    private static long packCoordinate(int chunkX, int chunkZ) {
        return (long) chunkX << 32 ^ Integer.toUnsignedLong(chunkZ);
    }

    private static void requireVersion(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
