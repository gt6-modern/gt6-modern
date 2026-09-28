// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.catalog.TsvCatalogLoader;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;

/** Complete data-driven catalog for every expanded GT6-owned transport definition. */
public final class CompleteTransportCatalog {
    public static final String RESOURCE =
        "/org/gt6modern/core/transport/generated/transport-catalog.tsv";
    private static final String LIST_SEPARATOR = "\u001f";

    private final List<TransportCatalogEntry> entries;
    private final Map<NamespacedId, TransportCatalogEntry> byId;
    private final Map<Integer, TransportCatalogEntry> byLegacyId;
    private final Map<TransportKind, List<TransportCatalogEntry>> byKind;
    private final Map<String, TransportCatalogEntry> byVariant;

    public CompleteTransportCatalog(List<TransportCatalogEntry> definitions) {
        LinkedHashMap<NamespacedId, TransportCatalogEntry> ids = new LinkedHashMap<>();
        LinkedHashMap<Integer, TransportCatalogEntry> legacyIds = new LinkedHashMap<>();
        EnumMap<TransportKind, List<TransportCatalogEntry>> kinds = new EnumMap<>(TransportKind.class);
        LinkedHashMap<String, TransportCatalogEntry> variants = new LinkedHashMap<>();
        definitions.stream().sorted().forEach(entry -> {
            if (ids.putIfAbsent(entry.id(), entry) != null) {
                throw new IllegalArgumentException("Duplicate transport ID: " + entry.id());
            }
            if (legacyIds.putIfAbsent(entry.legacyId(), entry) != null) {
                throw new IllegalArgumentException("Duplicate legacy transport ID: " + entry.legacyId());
            }
            kinds.computeIfAbsent(entry.kind(), ignored -> new ArrayList<>()).add(entry);
            String variantKey = variantKey(entry.kind(), entry.materialId(), entry.variant());
            if (variants.putIfAbsent(variantKey, entry) != null) {
                throw new IllegalArgumentException("Duplicate transport variant: " + variantKey);
            }
        });
        entries = List.copyOf(ids.values());
        byId = Collections.unmodifiableMap(ids);
        byLegacyId = Collections.unmodifiableMap(legacyIds);
        EnumMap<TransportKind, List<TransportCatalogEntry>> immutable = new EnumMap<>(TransportKind.class);
        kinds.forEach((kind, values) -> immutable.put(kind, List.copyOf(values)));
        byKind = Collections.unmodifiableMap(immutable);
        byVariant = Collections.unmodifiableMap(variants);
    }

    private static CompleteTransportCatalog defaultCatalog;

    /** ISSUE-173: memoized like the other generated catalogs (the TSV is parsed once). */
    public static CompleteTransportCatalog loadDefault() {
        CompleteTransportCatalog catalog = defaultCatalog;
        if (catalog == null) {
            synchronized (CompleteTransportCatalog.class) {
                catalog = defaultCatalog;
                if (catalog == null) {
                    catalog = parseResource();
                    defaultCatalog = catalog;
                }
            }
        }
        return catalog;
    }

    private static CompleteTransportCatalog parseResource() {
        List<TransportCatalogEntry> values = TsvCatalogLoader.loadRows(
            CompleteTransportCatalog.class, RESOURCE, "schemaVersion\t1", 16,
            CompleteTransportCatalog::parse
        );
        return new CompleteTransportCatalog(values);
    }

    public List<TransportCatalogEntry> entries() { return entries; }
    public Optional<TransportCatalogEntry> get(NamespacedId id) {
        return Optional.ofNullable(byId.get(Objects.requireNonNull(id, "id")));
    }
    public Optional<TransportCatalogEntry> byLegacyId(int legacyId) {
        return Optional.ofNullable(byLegacyId.get(legacyId));
    }
    public List<TransportCatalogEntry> entries(TransportKind kind) {
        return byKind.getOrDefault(Objects.requireNonNull(kind, "kind"), List.of());
    }

    public Optional<TransportCatalogEntry> find(
        TransportKind kind,
        MaterialId materialId,
        String variant
    ) {
        return Optional.ofNullable(byVariant.get(variantKey(
            Objects.requireNonNull(kind, "kind"),
            Objects.requireNonNull(materialId, "materialId"),
            Objects.requireNonNull(variant, "variant")
        )));
    }

    private static TransportCatalogEntry parse(String[] fields) {
        return new TransportCatalogEntry(
            NamespacedId.parse(decode(fields[0])), TransportKind.valueOf(decode(fields[1])),
            MaterialId.parse(decode(fields[2])), Integer.parseInt(decode(fields[3])),
            decode(fields[4]), Long.parseLong(decode(fields[5])),
            Long.parseLong(decode(fields[6])), Long.parseLong(decode(fields[7])),
            Long.parseLong(decode(fields[8])), Long.parseLong(decode(fields[9])),
            Integer.parseInt(decode(fields[10])), Long.parseLong(decode(fields[11])),
            Integer.parseInt(decode(fields[12])), split(decode(fields[13])),
            decode(fields[14]), Integer.parseInt(decode(fields[15]))
        );
    }

    private static String decode(String value) {
        return TsvCatalogLoader.decode(value);
    }

    private static Set<String> split(String value) {
        return value.isEmpty() ? Set.of() : new LinkedHashSet<>(List.of(value.split(LIST_SEPARATOR, -1)));
    }

    private static String variantKey(TransportKind kind, MaterialId materialId, String variant) {
        return kind + "\u001f" + materialId + "\u001f" + variant;
    }
}
