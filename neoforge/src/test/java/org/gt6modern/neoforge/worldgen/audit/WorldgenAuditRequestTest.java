// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.gt6modern.core.worldgen.audit.WorldgenAuditMode;
import org.junit.jupiter.api.Test;

class WorldgenAuditRequestTest {
    @Test
    void missingModeLeavesNormalGameLaunchCompletelyDisabled() {
        assertEquals(Optional.empty(), WorldgenAuditRequest.fromEnvironment(Map.of()));
    }

    @Test
    void baselineRequestUsesBoundedDefaultsWithoutCatalog() {
        Map<String, String> environment = baselineEnvironment();

        WorldgenAuditRequest request = WorldgenAuditRequest.fromEnvironment(environment)
            .orElseThrow();

        assertEquals(WorldgenAuditMode.VANILLA_BASELINE, request.mode());
        assertEquals(-6, request.minimumChunkX());
        assertEquals(6, request.maximumChunkX());
        assertEquals(169, request.bounds(-64, 320).chunkCount());
        assertEquals(32, request.yBandWidth());
        assertTrue(request.catalogId().isEmpty());
    }

    @Test
    void replacementRequiresCatalogAndValidSpacing() {
        Map<String, String> environment = baselineEnvironment();
        environment.put(WorldgenAuditRequest.MODE_ENV, "gt6_replacement");

        assertThrows(
            IllegalArgumentException.class,
            () -> WorldgenAuditRequest.fromEnvironment(environment)
        );

        environment.put(WorldgenAuditRequest.CATALOG_ENV, "gt6modern:starter_overworld");
        environment.put(WorldgenAuditRequest.GRID_SPACING_ENV, "5");
        WorldgenAuditRequest request = WorldgenAuditRequest.fromEnvironment(environment)
            .orElseThrow();
        assertEquals(5, request.gridSpacingChunks());
        assertEquals("gt6modern:starter_overworld", request.catalogId().orElseThrow().toString());

        environment.put(WorldgenAuditRequest.GRID_SPACING_ENV, "65");
        assertThrows(
            IllegalArgumentException.class,
            () -> WorldgenAuditRequest.fromEnvironment(environment)
        );
    }

    @Test
    void oversizedOrMalformedRequestsFailBeforeServerStartup() {
        Map<String, String> oversized = baselineEnvironment();
        oversized.put(WorldgenAuditRequest.MAXIMUM_CHUNK_X_ENV, "5000");
        assertThrows(
            IllegalArgumentException.class,
            () -> WorldgenAuditRequest.fromEnvironment(oversized)
        );

        Map<String, String> malformed = baselineEnvironment();
        malformed.put(WorldgenAuditRequest.CONFIG_DIGEST_ENV, "not-a-digest");
        assertThrows(
            IllegalArgumentException.class,
            () -> WorldgenAuditRequest.fromEnvironment(malformed)
        );
    }

    /**
     * T127G-W-I2 (D100): the audit window dimension is request-owned and
     * fails closed for unaudited dimensions; the default stays Overworld.
     */
    @Test
    void dimensionIsRequestOwnedAndFailsClosed() {
        WorldgenAuditRequest request = WorldgenAuditRequest
            .fromEnvironment(baselineEnvironment()).orElseThrow();
        assertEquals(
            org.gt6modern.core.registry.NamespacedId.parse("minecraft:overworld"),
            request.dimension()
        );

        Map<String, String> nether = baselineEnvironment();
        nether.put(WorldgenAuditRequest.DIMENSION_ENV, "minecraft:the_nether");
        assertEquals(
            org.gt6modern.core.registry.NamespacedId.parse("minecraft:the_nether"),
            WorldgenAuditRequest.fromEnvironment(nether).orElseThrow().dimension()
        );

        Map<String, String> end = baselineEnvironment();
        // D122 made the_end audited; the fail-closed env example uses a
        // genuinely unsupported dimension instead.
        end.put(WorldgenAuditRequest.DIMENSION_ENV, "minecraft:the_moon");
        assertThrows(
            IllegalArgumentException.class,
            () -> WorldgenAuditRequest.fromEnvironment(end)
        );
    }

    private static Map<String, String> baselineEnvironment() {
        Map<String, String> environment = new HashMap<>();
        environment.put(WorldgenAuditRequest.MODE_ENV, "vanilla_baseline");
        environment.put(WorldgenAuditRequest.OUTPUT_ENV, "build/worldgen-audit/report");
        environment.put(WorldgenAuditRequest.CONFIG_DIGEST_ENV, "c".repeat(64));
        return environment;
    }
}
