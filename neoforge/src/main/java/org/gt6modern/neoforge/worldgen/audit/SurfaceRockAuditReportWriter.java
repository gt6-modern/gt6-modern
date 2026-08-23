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
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.gt6modern.core.worldgen.SurfaceRockPayload;
import org.gt6modern.core.worldgen.SurfaceRockPlacement;

/** Deterministic runtime projection of every observed surface-rock state. */
public final class SurfaceRockAuditReportWriter {
    public static final String REPORT_FILE = "surface-rocks.json";
    private static final Gson GSON = new GsonBuilder()
        .disableHtmlEscaping()
        .setPrettyPrinting()
        .create();

    private SurfaceRockAuditReportWriter() {
    }

    public static void write(
        Path outputDirectory,
        List<SurfaceRockPlacement> observations
    ) throws IOException {
        Objects.requireNonNull(outputDirectory, "outputDirectory");
        Files.createDirectories(outputDirectory);
        Files.writeString(
            outputDirectory.resolve(REPORT_FILE),
            GSON.toJson(report(observations)) + System.lineSeparator(),
            StandardCharsets.UTF_8
        );
    }

    static JsonObject report(List<SurfaceRockPlacement> observations) {
        Objects.requireNonNull(observations, "observations");
        List<SurfaceRockPlacement> ordered = observations.stream().sorted().toList();
        requireUniqueCoordinates(ordered);

        Map<SurfaceRockPayload, Integer> counts = new EnumMap<>(SurfaceRockPayload.class);
        SurfaceRockPayload[] payloads = SurfaceRockPayload.values();
        for (SurfaceRockPayload payload : payloads) {
            counts.put(payload, 0);
        }
        ordered.forEach(observation -> counts.compute(
            observation.payload(),
            (ignored, value) -> Math.addExact(value, 1)
        ));

        JsonObject root = new JsonObject();
        root.addProperty("schema_version", 1);
        root.addProperty("observed_surface_rocks", ordered.size());
        root.addProperty("deterministic_digest", digest(ordered));

        JsonArray totals = new JsonArray();
        for (SurfaceRockPayload payload : payloads) {
            JsonObject total = new JsonObject();
            total.addProperty("payload", payload.serializedName());
            total.addProperty("count", counts.get(payload));
            totals.add(total);
        }
        root.add("payload_totals", totals);

        JsonArray rocks = new JsonArray();
        for (SurfaceRockPlacement observation : ordered) {
            JsonObject rock = new JsonObject();
            rock.addProperty("x", observation.x());
            rock.addProperty("y", observation.y());
            rock.addProperty("z", observation.z());
            rock.addProperty("payload", observation.payload().serializedName());
            rocks.add(rock);
        }
        root.add("rocks", rocks);
        return root;
    }

    private static String digest(List<SurfaceRockPlacement> observations) {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
        for (SurfaceRockPlacement observation : observations) {
            digest.update((observation.x() + "," + observation.y() + ","
                + observation.z() + "," + observation.payload().serializedName() + "\n")
                .getBytes(StandardCharsets.UTF_8));
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private static void requireUniqueCoordinates(
        List<SurfaceRockPlacement> observations
    ) {
        Set<String> coordinates = new HashSet<>();
        for (SurfaceRockPlacement observation : observations) {
            String coordinate = observation.x() + "," + observation.y() + ","
                + observation.z();
            if (!coordinates.add(coordinate)) {
                throw new IllegalArgumentException(
                    "Duplicate observed surface-rock coordinate: " + coordinate
                );
            }
        }
    }
}
