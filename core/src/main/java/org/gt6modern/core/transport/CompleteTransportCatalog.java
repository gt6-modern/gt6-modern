// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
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

    public static CompleteTransportCatalog loadDefault() {
        InputStream input = CompleteTransportCatalog.class.getResourceAsStream(RESOURCE);
        if (input == null) throw new IllegalStateException("Missing transport catalog: " + RESOURCE);
        List<TransportCatalogEntry> values = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
            input, StandardCharsets.UTF_8
        ))) {
            if (!"schemaVersion\t1".equals(reader.readLine())) {
                throw new IllegalStateException("Unsupported transport catalog header");
            }
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] fields = line.split("\\t", -1);
                if (fields.length != 16) {
                    throw new IllegalStateException("Malformed transport catalog row: " + fields.length);
                }
                values.add(parse(fields));
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read transport catalog", exception);
        }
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
        if (value.equals("-")) return "";
        return new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
    }

    private static Set<String> split(String value) {
        return value.isEmpty() ? Set.of() : new LinkedHashSet<>(List.of(value.split(LIST_SEPARATOR, -1)));
    }

    private static String variantKey(TransportKind kind, MaterialId materialId, String variant) {
        return kind + "\u001f" + materialId + "\u001f" + variant;
    }
}
