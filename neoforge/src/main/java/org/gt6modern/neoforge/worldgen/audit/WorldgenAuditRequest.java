// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen.audit;

import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.audit.WorldgenAuditBounds;
import org.gt6modern.core.worldgen.audit.WorldgenAuditMode;

/** Strict environment-owned request for the isolated dedicated-server audit lane. */
public record WorldgenAuditRequest(
    WorldgenAuditMode mode,
    NamespacedId dimension,
    Path outputDirectory,
    String configurationDigest,
    int minimumChunkX,
    int maximumChunkX,
    int minimumChunkZ,
    int maximumChunkZ,
    int yBandWidth,
    Optional<ResourceLocation> catalogId,
    int gridSpacingChunks
) {
    public static final String MODE_ENV = "GT6_WORLDGEN_AUDIT_MODE";
    /** T127G-W-I2 (D100): audit window dimension (default minecraft:overworld). */
    public static final String DIMENSION_ENV = "GT6_WORLDGEN_AUDIT_DIMENSION";
    public static final String OUTPUT_ENV = "GT6_WORLDGEN_AUDIT_OUTPUT";
    public static final String CONFIG_DIGEST_ENV = "GT6_WORLDGEN_AUDIT_CONFIG_DIGEST";
    public static final String MINIMUM_CHUNK_X_ENV = "GT6_WORLDGEN_AUDIT_MIN_CHUNK_X";
    public static final String MAXIMUM_CHUNK_X_ENV = "GT6_WORLDGEN_AUDIT_MAX_CHUNK_X";
    public static final String MINIMUM_CHUNK_Z_ENV = "GT6_WORLDGEN_AUDIT_MIN_CHUNK_Z";
    public static final String MAXIMUM_CHUNK_Z_ENV = "GT6_WORLDGEN_AUDIT_MAX_CHUNK_Z";
    public static final String Y_BAND_WIDTH_ENV = "GT6_WORLDGEN_AUDIT_Y_BAND_WIDTH";
    public static final String CATALOG_ENV = "GT6_WORLDGEN_AUDIT_CATALOG";
    public static final String GRID_SPACING_ENV = "GT6_WORLDGEN_AUDIT_GRID_SPACING";

    public WorldgenAuditRequest {
        Objects.requireNonNull(mode, "mode");
        dimension = Objects.requireNonNull(dimension, "dimension");
        if (!org.gt6modern.core.worldgen.audit.WorldgenAuditPolicy
                .AUDITED_DIMENSIONS.contains(dimension)) {
            throw new IllegalArgumentException(
                "Worldgen audit dimension is not audited: " + dimension
            );
        }
        outputDirectory = Objects.requireNonNull(
            outputDirectory,
            "outputDirectory"
        ).toAbsolutePath().normalize();
        Objects.requireNonNull(configurationDigest, "configurationDigest");
        Objects.requireNonNull(catalogId, "catalogId");
        if (!configurationDigest.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException(
                "Worldgen audit configuration digest must be lowercase SHA-256"
            );
        }
        if (yBandWidth <= 0 || yBandWidth > 128) {
            throw new IllegalArgumentException("Worldgen audit Y-band width must be 1-128");
        }
        if (gridSpacingChunks <= 0 || gridSpacingChunks > 64) {
            throw new IllegalArgumentException("Worldgen audit grid spacing must be 1-64");
        }
        new WorldgenAuditBounds(
            minimumChunkX,
            maximumChunkX,
            minimumChunkZ,
            maximumChunkZ,
            -64,
            320
        );
        if (mode == WorldgenAuditMode.VANILLA_BASELINE && catalogId.isPresent()) {
            throw new IllegalArgumentException(
                "Vanilla baseline audit must not name a GT6 catalog"
            );
        }
        if (mode == WorldgenAuditMode.GT6_REPLACEMENT && catalogId.isEmpty()) {
            throw new IllegalArgumentException(
                "GT6 replacement audit requires a catalog ID"
            );
        }
    }

    public static Optional<WorldgenAuditRequest> fromEnvironment(
        Map<String, String> environment
    ) {
        Objects.requireNonNull(environment, "environment");
        String modeValue = environment.get(MODE_ENV);
        if (modeValue == null || modeValue.isBlank()) {
            return Optional.empty();
        }
        WorldgenAuditMode mode = WorldgenAuditMode.parse(modeValue);
        String output = required(environment, OUTPUT_ENV);
        String configurationDigest = required(environment, CONFIG_DIGEST_ENV);
        Optional<ResourceLocation> catalog = Optional.ofNullable(environment.get(CATALOG_ENV))
            .filter(value -> !value.isBlank())
            .map(NamespacedId::parse)
            .map(id -> ResourceLocation.fromNamespaceAndPath(id.namespace(), id.path()));
        return Optional.of(new WorldgenAuditRequest(
            mode,
            NamespacedId.parse(environment.getOrDefault(DIMENSION_ENV, "minecraft:overworld")),
            Path.of(output),
            configurationDigest,
            integer(environment, MINIMUM_CHUNK_X_ENV, -6),
            integer(environment, MAXIMUM_CHUNK_X_ENV, 6),
            integer(environment, MINIMUM_CHUNK_Z_ENV, -6),
            integer(environment, MAXIMUM_CHUNK_Z_ENV, 6),
            integer(environment, Y_BAND_WIDTH_ENV, 32),
            catalog,
            integer(environment, GRID_SPACING_ENV, 3)
        ));
    }

    public WorldgenAuditBounds bounds(int minimumBuildY, int maximumBuildYExclusive) {
        return new WorldgenAuditBounds(
            minimumChunkX,
            maximumChunkX,
            minimumChunkZ,
            maximumChunkZ,
            minimumBuildY,
            maximumBuildYExclusive
        );
    }

    private static String required(Map<String, String> environment, String key) {
        String value = environment.get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing worldgen audit environment: " + key);
        }
        return value;
    }

    private static int integer(
        Map<String, String> environment,
        String key,
        int defaultValue
    ) {
        String value = environment.get(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                "Invalid integer worldgen audit environment " + key + ": " + value,
                exception
            );
        }
    }
}
