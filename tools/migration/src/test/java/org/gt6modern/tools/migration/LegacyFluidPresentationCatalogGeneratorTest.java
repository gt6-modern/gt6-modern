// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LegacyFluidPresentationCatalogGeneratorTest {
    private static final String CATALOG = "migration/generated/fluid-catalog.json";
    private static final String LOADER =
        "legacy-reference/src/main/java/gregtech/loaders/a/Loader_Fluids.java";
    private static final String MATERIALS =
        "legacy-reference/src/main/java/gregapi/data/MT.java";

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }

    @Test
    void emitsOneDeterministicSourcePresentationForEveryFluidIdentity() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        String first = LegacyFluidPresentationCatalogGenerator.generate(root);
        String second = LegacyFluidPresentationCatalogGenerator.generate(root);
        assertEquals(first, second);

        List<String> rows = first.lines().skip(1).toList();
        assertEquals(681, rows.size());
        assertEquals(681, rows.stream().map(row -> decode(row, 1)).distinct().count());
        assertTrue(rows.stream().anyMatch(row -> fields(row).equals(List.of(
            "gt6modern:molten_copper", "MATERIAL", "gt6modern:copper", "LIQUID", "", "00000000"
        ))));
        assertTrue(rows.stream().anyMatch(row -> fields(row).equals(List.of(
            "gt6modern:dye_watermixed_black", "EXPLICIT", "", "",
            "gt6modern:block/fluid/source/dyes.water", "ff202020"
        ))));
        assertTrue(rows.stream().anyMatch(row -> fields(row).equals(List.of(
            "gt6modern:dragonbreath", "EXPLICIT", "", "",
            "gt6modern:block/fluid/source/dragonbreath", "ffffffff"
        ))));
        assertTrue(rows.stream().anyMatch(row -> fields(row).equals(List.of(
            "gt6modern:molten_alumina", "MATERIAL", "gt6modern:alumina", "LIQUID", "", "00000000"
        ))));
        assertTrue(rows.stream().anyMatch(row -> fields(row).equals(List.of(
            "gt6modern:molten_cheese", "MATERIAL", "gt6modern:cheese", "LIQUID", "FLUID", "00000000"
        ))));
        assertTrue(rows.stream().anyMatch(row -> fields(row).equals(List.of(
            "gt6modern:potion_jump", "EXPLICIT", "", "",
            "gt6modern:block/fluid/source/potion", "ff786297"
        ))));
    }

    @Test
    void rejectsFluidIdentityCountDrift(@TempDir Path temporaryRoot) throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        Path catalog = copy(root, temporaryRoot, CATALOG);
        String invalid = Files.readString(catalog, StandardCharsets.UTF_8)
            .replaceFirst("\\\"ownedFluidCount\\\"\\s*:\\s*681", "\"ownedFluidCount\": 680");
        Files.writeString(catalog, invalid, StandardCharsets.UTF_8);

        IllegalStateException failure = assertThrows(IllegalStateException.class,
            () -> LegacyFluidPresentationCatalogGenerator.generate(temporaryRoot));
        assertTrue(failure.getMessage().contains("Expected 681 fluid identities"));
    }

    @Test
    void rejectsMissingPinnedExplicitSourceTexture(@TempDir Path temporaryRoot) throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        copy(root, temporaryRoot, CATALOG);
        copy(root, temporaryRoot, LOADER);
        copy(root, temporaryRoot, MATERIALS);

        IllegalStateException failure = assertThrows(IllegalStateException.class,
            () -> LegacyFluidPresentationCatalogGenerator.generate(temporaryRoot));
        assertTrue(failure.getMessage().contains("Missing pinned source fluid texture"));
    }

    private static Path copy(Path sourceRoot, Path targetRoot, String relative) throws IOException {
        Path target = targetRoot.resolve(relative);
        Files.createDirectories(target.getParent());
        return Files.copy(sourceRoot.resolve(relative), target);
    }

    private static List<String> fields(String row) {
        String[] encoded = row.split("\\t", -1);
        return java.util.stream.IntStream.range(1, encoded.length)
            .mapToObj(index -> decode(row, index)).toList();
    }

    private static String decode(String row, int index) {
        String encoded = row.split("\\t", -1)[index];
        return new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8);
    }
}
