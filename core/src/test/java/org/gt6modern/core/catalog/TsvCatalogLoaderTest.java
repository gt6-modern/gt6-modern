// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import org.gt6modern.core.material.MaterialCatalog;
import org.junit.jupiter.api.Test;

/**
 * ISSUE-173/ISSUE-310: locks the shared generated-catalog loader contract — the unified
 * {@code -} placeholder ruling, strict header/field-count validation and the memoized
 * {@code loadDefault}.
 */
class TsvCatalogLoaderTest {
    private static final String RESOURCE = "tsv-catalog-loader-test.tsv";
    private static final String HEADER = "schemaVersion\t1";

    @Test
    void dashPlaceholderDecodesToEmptyString() {
        assertEquals("", TsvCatalogLoader.decode("-"));
    }

    @Test
    void base64UrlFieldRoundTrips() {
        String value = "gt6modern:steel";
        String encoded = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(value.getBytes(StandardCharsets.UTF_8));
        assertEquals(value, TsvCatalogLoader.decode(encoded));
    }

    @Test
    void loadRowsSkipsBlankLinesAndDecodesEveryRow() {
        List<String[]> rows = TsvCatalogLoader.loadRows(
            TsvCatalogLoaderTest.class, RESOURCE, HEADER, 2,
            fields -> new String[] {fields[0], TsvCatalogLoader.decode(fields[1])}
        );
        assertEquals(2, rows.size());
        assertEquals("alpha", rows.get(0)[0]);
        assertEquals("", rows.get(0)[1]);
        assertEquals("beta", rows.get(1)[0]);
        assertEquals("gamma", rows.get(1)[1]);
    }

    @Test
    void loadRowsRejectsWrongFieldCount() {
        IllegalStateException failure = assertThrows(IllegalStateException.class, () ->
            TsvCatalogLoader.loadRows(TsvCatalogLoaderTest.class, RESOURCE, HEADER, 3, fields -> fields)
        );
        assertTrue(failure.getMessage().contains(RESOURCE));
    }

    @Test
    void loadRowsRejectsUnexpectedHeader() {
        assertThrows(IllegalStateException.class, () ->
            TsvCatalogLoader.loadRows(TsvCatalogLoaderTest.class, RESOURCE, "schemaVersion\t2", 2, f -> f)
        );
    }

    @Test
    void loadRowsRejectsMissingResource() {
        assertThrows(IllegalStateException.class, () ->
            TsvCatalogLoader.loadRows(TsvCatalogLoaderTest.class, "absent.tsv", HEADER, 2, f -> f)
        );
    }

    @Test
    void uniqueSortedDeduplicatesAndOrdersByKey() {
        assertEquals(
            List.of("a", "b", "c"),
            TsvCatalogLoader.uniqueSorted(List.of("b", "a", "c"), value -> value, "duplicate: ")
        );
    }

    @Test
    void uniqueSortedFailsFastOnDuplicateKey() {
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class, () ->
            TsvCatalogLoader.uniqueSorted(List.of("a", "a"), value -> value, "duplicate: ")
        );
        assertTrue(failure.getMessage().startsWith("duplicate: "));
    }

    @Test
    void generatedCatalogLoadDefaultIsMemoized() {
        assertSame(MaterialCatalog.loadDefault(), MaterialCatalog.loadDefault());
    }
}
