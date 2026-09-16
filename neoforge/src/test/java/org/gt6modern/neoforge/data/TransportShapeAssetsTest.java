// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * P12-H02 C1-fourth locks: the catalog transport shape replacement covers
 * every pipe and electric/redstone wire with the exact imported legacy
 * METALLIC shape textures (byte-identical to the pinned revision, SHA-256 in
 * the provenance table), while the 54 legacy dynamic-icon connectors (axles,
 * laser fiber, logistics) deliberately keep the iron placeholder.
 */
class TransportShapeAssetsTest {
    private static final String[] SHAPES = {
        "pipe_tiny", "pipe_small", "pipe_medium", "pipe_large", "pipe_huge",
        "pipe_nonuple", "pipe_quadruple", "wire"
    };

    private static Path legacyReferenceRoot;

    @BeforeAll
    static void assumePinnedLegacyCheckout() {
        // Same guard as the other byte-identical asset tests: CI checkouts
        // without the legacy-reference submodule skip instead of failing.
        org.junit.jupiter.api.Assumptions.assumeTrue(findLegacyReferenceRoot() != null);
        legacyReferenceRoot = findLegacyReferenceRoot();
    }

    private static Path findLegacyReferenceRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isDirectory(current.resolve("legacy-reference/src"))) {
                return current.resolve("legacy-reference");
            }
            current = current.getParent();
        }
        return null;
    }

    /** The neoforge module root, robust against shifted test working dirs. */
    private static Path findModuleRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isDirectory(current.resolve("src/generated/resources"))
                    && Files.isRegularFile(current.resolve("build.gradle"))) {
                return current;
            }
            current = current.getParent();
        }
        return Path.of("").toAbsolutePath();
    }

    /** Legacy texture names are CamelCase; modern resource paths are lowercase. */
    private static String legacyFileName(String modernShape) {
        String camel = java.util.Arrays.stream(modernShape.split("_", -1))
            .map(part -> part.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + part.substring(1))
            .reduce("", String::concat);
        return camel.substring(0, 1).toLowerCase(java.util.Locale.ROOT) + camel.substring(1);
    }

    private static byte[] classpathResource(String path) throws IOException {
        try (InputStream input = TransportShapeAssetsTest.class.getResourceAsStream(path)) {
            assertNotNull(input, "missing classpath resource " + path);
            return input.readAllBytes();
        }
    }

    @Test
    void catalogCoversEveryPipeAndElectricWire() {
        var catalog = CompleteTransportCatalog.loadDefault();
        long pipes = catalog.entries().stream()
            .filter(e -> e.kind() == TransportKind.FLUID_PIPE || e.kind() == TransportKind.ITEM_PIPE)
            .filter(e -> TransportShapeCatalog.transportShapeTexture(e.id().path()) != null)
            .count();
        long wires = catalog.entries().stream()
            .filter(e -> e.kind() == TransportKind.ELECTRIC_WIRE
                || e.kind() == TransportKind.ELECTRIC_CABLE
                || e.kind() == TransportKind.REDSTONE_WIRE)
            .filter(e -> TransportShapeCatalog.transportShapeTexture(e.id().path()) != null)
            .count();
        assertEquals(406, pipes, "pipe coverage (280 fluid + 126 item)");
        assertEquals(636, wires, "wire coverage (480 electric wire + 150 cable + 6 redstone)");
        assertEquals(1042, TransportShapeCatalog.coveredCount());
        long uncovered = catalog.entries().stream()
            .filter(e -> TransportShapeCatalog.transportShapeTexture(e.id().path()) == null)
            .count();
        assertEquals(54, uncovered, "deferred dynamic-icon connectors (52 axles + laser + logistics)");
    }

    @Test
    void restrictivePipesShareTheBaseSizeShape() {
        assertEquals(
            TransportShapeCatalog.transportShapeTexture("transport/item_pipe/25006"),
            TransportShapeCatalog.transportShapeTexture("transport/item_pipe/25003"),
            "restrictive variant must share the base-size shape texture"
        );
    }

    @Test
    void importedTexturesAreByteIdenticalToPinnedLegacy() throws IOException {
        for (String shape : SHAPES) {
            byte[] modern = classpathResource(
                "/assets/gt6modern/textures/block/material/metallic/" + shape + ".png"
            );
            byte[] legacy = Files.readAllBytes(
                legacyReferenceRoot.resolve(
                    "src/main/resources/assets/gregtech/textures/blocks/materialicons/METALLIC/"
                        + legacyFileName(shape) + ".png"
                )
            );
            assertTrue(java.util.Arrays.equals(modern, legacy),
                "imported texture drifted from pinned legacy: " + shape);
        }
    }

    @Test
    void generatedTransportModelsUseImportedShapesExceptDeferred() throws IOException {
        var catalog = CompleteTransportCatalog.loadDefault();
        Path modelsRoot = findModuleRoot().resolve(Path.of("src", "generated", "resources",
            "assets", "gt6modern", "models", "block", "transport"));
        assertTrue(Files.isDirectory(modelsRoot), "generated transport models missing; run runData first");
        int checked = 0;
        try (Stream<Path> entries = Files.walk(modelsRoot)) {
            for (Path file : entries.filter(p -> p.toString().endsWith(".json")).toList()) {
                String rel = modelsRoot.relativize(file).toString()
                    .replace('\\', '/');
                String path = "transport/" + rel.substring(0, rel.length() - ".json".length());
                var entry = catalog.get(org.gt6modern.core.registry.NamespacedId
                    .parse("gt6modern:" + path));
                assertTrue(entry.isPresent(), "generated model without catalog entry: " + path);
                String json = Files.readString(file);
                boolean covered = TransportShapeCatalog
                    .transportShapeTexture(path) != null;
                if (covered) {
                    assertTrue(json.contains("gt6modern:block/material/metallic/"),
                        "iron placeholder survived for " + path);
                    assertFalse(json.contains("minecraft:block/iron_block"),
                        "vanilla placeholder survived for " + path);
                } else {
                    assertTrue(json.contains("minecraft:block/iron_block"),
                        "deferred connector must keep the placeholder: " + path);
                }
                checked++;
            }
        }
        assertEquals(1096, checked, "every catalog transport block must have a generated model");
    }
}
