// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Complete Phase 12 material identity catalog loaded from deterministic generated data. */
public final class MaterialCatalog {
    public static final String RESOURCE =
        "/org/gt6modern/core/material/generated/material-catalog.tsv";
    public static final String FACTORY_PROFILES_RESOURCE =
        "/org/gt6modern/core/material/generated/material-factory-profiles.tsv";
    private static final String LIST_SEPARATOR = "\u001f";

    private final List<MaterialCatalogEntry> entries;
    private final Map<MaterialId, MaterialCatalogEntry> byId;
    private final Map<String, MaterialCatalogEntry> byLegacySymbol;
    private final Map<String, List<MaterialFactoryProfile>> factoryProfiles;

    public MaterialCatalog(
        List<MaterialCatalogEntry> entries,
        List<MaterialFactoryProfile> factoryProfiles
    ) {
        List<MaterialCatalogEntry> ordered = entries.stream()
            .sorted(java.util.Comparator.comparing(MaterialCatalogEntry::id))
            .toList();
        LinkedHashMap<MaterialId, MaterialCatalogEntry> ids = new LinkedHashMap<>();
        LinkedHashMap<String, MaterialCatalogEntry> symbols = new LinkedHashMap<>();
        for (MaterialCatalogEntry entry : ordered) {
            if (ids.put(entry.id(), entry) != null) {
                throw new IllegalArgumentException("Duplicate material catalog ID: " + entry.id());
            }
            putSymbol(symbols, entry.legacySymbol(), entry);
            entry.aliases().forEach(alias -> putSymbol(symbols, alias, entry));
        }
        this.entries = List.copyOf(ordered);
        this.byId = Collections.unmodifiableMap(ids);
        this.byLegacySymbol = Collections.unmodifiableMap(symbols);
        LinkedHashMap<String, List<MaterialFactoryProfile>> profiles = new LinkedHashMap<>();
        factoryProfiles.stream()
            .sorted(java.util.Comparator.comparing(MaterialFactoryProfile::factory)
                .thenComparingInt(MaterialFactoryProfile::sourceLine))
            .forEach(profile -> profiles.computeIfAbsent(profile.factory(), ignored -> new ArrayList<>())
                .add(profile));
        profiles.replaceAll((ignored, values) -> List.copyOf(values));
        ordered.forEach(entry -> {
            if (!profiles.containsKey(entry.factory())) {
                throw new IllegalArgumentException(
                    "Material factory has no semantic profile: " + entry.factory()
                );
            }
        });
        this.factoryProfiles = Collections.unmodifiableMap(profiles);
    }

    public static MaterialCatalog loadDefault() {
        InputStream input = MaterialCatalog.class.getResourceAsStream(RESOURCE);
        if (input == null) {
            throw new IllegalStateException("Missing generated material catalog: " + RESOURCE);
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
            input, StandardCharsets.UTF_8
        ))) {
            String header = reader.readLine();
            if (!"schemaVersion\t1".equals(header)) {
                throw new IllegalStateException("Unsupported generated material catalog header");
            }
            List<MaterialCatalogEntry> entries = new ArrayList<>();
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                String[] fields = line.split("\\t", -1);
                if (fields.length != 14) {
                    throw new IllegalStateException("Malformed material catalog row");
                }
                entries.add(new MaterialCatalogEntry(
                    MaterialId.parse(decode(fields[0])),
                    decode(fields[1]),
                    decode(fields[2]),
                    decode(fields[3]),
                    decode(fields[4]),
                    MaterialCatalogFamily.valueOf(decode(fields[5])),
                    MaterialCatalogOwnership.valueOf(decode(fields[6])),
                    decode(fields[7]),
                    decode(fields[8]),
                    decodeList(fields[9]),
                    decodeList(fields[10]),
                    decodeList(fields[11]),
                    decode(fields[12]),
                    Integer.parseInt(decode(fields[13]))
                ));
            }
            return new MaterialCatalog(entries, loadFactoryProfiles());
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read generated material catalog", exception);
        }
    }

    public List<MaterialCatalogEntry> entries() {
        return entries;
    }

    public Optional<MaterialCatalogEntry> get(MaterialId id) {
        return Optional.ofNullable(byId.get(Objects.requireNonNull(id, "id")));
    }

    public Optional<MaterialCatalogEntry> resolveLegacySymbol(String symbol) {
        return Optional.ofNullable(byLegacySymbol.get(Objects.requireNonNull(symbol, "symbol")));
    }

    public List<MaterialFactoryProfile> factoryProfiles(String factory) {
        return factoryProfiles.getOrDefault(Objects.requireNonNull(factory, "factory"), List.of());
    }

    public int factoryProfileCount() {
        return factoryProfiles.values().stream().mapToInt(List::size).sum();
    }

    private static void putSymbol(
        Map<String, MaterialCatalogEntry> symbols,
        String symbol,
        MaterialCatalogEntry entry
    ) {
        MaterialCatalogEntry previous = symbols.put(symbol, entry);
        if (previous != null && !previous.id().equals(entry.id())) {
            throw new IllegalArgumentException("Ambiguous legacy material symbol: " + symbol);
        }
    }

    private static String decode(String encoded) {
        return new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8);
    }

    private static List<String> decodeList(String encoded) {
        String joined = decode(encoded);
        return joined.isEmpty() ? List.of() : List.of(joined.split(LIST_SEPARATOR, -1));
    }

    private static List<MaterialFactoryProfile> loadFactoryProfiles() {
        InputStream input = MaterialCatalog.class.getResourceAsStream(FACTORY_PROFILES_RESOURCE);
        if (input == null) {
            throw new IllegalStateException(
                "Missing generated material factory profiles: " + FACTORY_PROFILES_RESOURCE
            );
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
            input, StandardCharsets.UTF_8
        ))) {
            if (!"schemaVersion\t1".equals(reader.readLine())) {
                throw new IllegalStateException("Unsupported material factory profile header");
            }
            List<MaterialFactoryProfile> profiles = new ArrayList<>();
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                String[] fields = line.split("\\t", -1);
                if (fields.length != 4) {
                    throw new IllegalStateException("Malformed material factory profile row");
                }
                profiles.add(new MaterialFactoryProfile(
                    decode(fields[0]),
                    Integer.parseInt(decode(fields[1])),
                    decode(fields[2]),
                    decode(fields[3])
                ));
            }
            return List.copyOf(profiles);
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read generated material factory profiles", exception);
        }
    }
}
