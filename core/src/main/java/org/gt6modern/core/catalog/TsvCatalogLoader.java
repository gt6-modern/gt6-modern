// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.catalog;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * ISSUE-173: shared loader for the generated catalog TSVs. Unifies the six
 * formerly duplicated {@code loadDefault} skeletons (header validation,
 * blank-line skip, strict field-count check, row parsing) and the Base64
 * field decoder, including the unified {@code -} placeholder ruling:
 * a lone dash decodes to the empty string in every generated catalog.
 */
public final class TsvCatalogLoader {
    private TsvCatalogLoader() {
    }

    /**
     * Reads a generated catalog TSV and parses every non-blank data row.
     *
     * @param context        the class whose module provides the resource
     * @param resource       module-relative resource path of the TSV
     * @param expectedHeader the exact header line (e.g. {@code schemaVersion\t1})
     * @param fieldCount     the exact number of tab-separated fields per row
     * @param rowParser      converts one raw field array into a row record
     */
    public static <T> List<T> loadRows(
        Class<?> context,
        String resource,
        String expectedHeader,
        int fieldCount,
        Function<String[], T> rowParser
    ) {
        InputStream input = context.getResourceAsStream(resource);
        if (input == null) {
            throw new IllegalStateException("Missing generated catalog resource: " + resource);
        }
        List<T> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
            input, StandardCharsets.UTF_8
        ))) {
            if (!expectedHeader.equals(reader.readLine())) {
                throw new IllegalStateException("Unsupported catalog header: " + resource);
            }
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                String[] fields = line.split("\\t", -1);
                if (fields.length != fieldCount) {
                    throw new IllegalStateException(
                        "Malformed catalog row in " + resource + ": " + fields.length
                    );
                }
                rows.add(rowParser.apply(fields));
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read catalog: " + resource, exception);
        }
        return rows;
    }

    /**
     * Unified Base64-url field decoder with the {@code -} empty-placeholder
     * ruling: a lone dash decodes to the empty string in every generated
     * catalog (see DECISIONS for the ISSUE-173 ruling).
     */
    public static String decode(String value) {
        if (value.equals("-")) {
            return "";
        }
        return new String(java.util.Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
    }

    /** Deduplicates entries by key (fail-fast on duplicates) and sorts by that key. */
    public static <T, K extends Comparable<K>> List<T> uniqueSorted(
        Collection<T> values,
        Function<T, K> key,
        String duplicateMessage
    ) {
        Set<K> seen = new LinkedHashSet<>();
        values.forEach(value -> {
            if (!seen.add(key.apply(value))) {
                throw new IllegalArgumentException(duplicateMessage + key.apply(value));
            }
        });
        return values.stream()
            .sorted(Comparator.comparing(key))
            .toList();
    }
}
