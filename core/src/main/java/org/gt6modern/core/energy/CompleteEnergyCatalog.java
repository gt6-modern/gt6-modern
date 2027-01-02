// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

import org.gt6modern.core.catalog.TsvCatalogLoader;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Supported source EU, RU, KU, HU, CU, LU, QU and Ignis milliVis energy semantics. */
public final class CompleteEnergyCatalog {
    public static final String RESOURCE =
        "/org/gt6modern/core/energy/generated/energy-family-catalog.tsv";
    private static final String HEADER = "schemaVersion\t1";
    private static final int FIELD_COUNT = 10;

    private final List<EnergyFamilyDefinition> entries;
    private final Map<EnergyTypeId, EnergyFamilyDefinition> byId;

    public CompleteEnergyCatalog(List<EnergyFamilyDefinition> definitions) {
        LinkedHashMap<EnergyTypeId, EnergyFamilyDefinition> values = new LinkedHashMap<>();
        definitions.stream().sorted().forEach(definition -> {
            if (values.putIfAbsent(definition.id(), definition) != null) {
                throw new IllegalArgumentException("Duplicate energy family: " + definition.id());
            }
        });
        entries = List.copyOf(values.values());
        byId = Collections.unmodifiableMap(values);
    }

    /** ISSUE-173: memoized like the other generated catalogs (the TSV is parsed once). */
    public static CompleteEnergyCatalog loadDefault() {
        return DefaultHolder.INSTANCE;
    }

    private static final class DefaultHolder {
        private static final CompleteEnergyCatalog INSTANCE = loadFromResource();
    }

    private static CompleteEnergyCatalog loadFromResource() {
        List<EnergyFamilyDefinition> values = TsvCatalogLoader.loadRows(
            CompleteEnergyCatalog.class, RESOURCE, HEADER, FIELD_COUNT, CompleteEnergyCatalog::parse
        );
        return new CompleteEnergyCatalog(values);
    }

    private static EnergyFamilyDefinition parse(String[] f) {
        return new EnergyFamilyDefinition(
            EnergyTypeId.parse(TsvCatalogLoader.decode(f[0])),
            TsvCatalogLoader.decode(f[1]),
            EnergySizeMeaning.valueOf(TsvCatalogLoader.decode(f[2])),
            EnergyAmountMeaning.valueOf(TsvCatalogLoader.decode(f[3])),
            Boolean.parseBoolean(TsvCatalogLoader.decode(f[4])),
            Boolean.parseBoolean(TsvCatalogLoader.decode(f[5])),
            Boolean.parseBoolean(TsvCatalogLoader.decode(f[6])),
            Boolean.parseBoolean(TsvCatalogLoader.decode(f[7])),
            Boolean.parseBoolean(TsvCatalogLoader.decode(f[8])),
            Integer.parseInt(TsvCatalogLoader.decode(f[9]))
        );
    }

    public List<EnergyFamilyDefinition> entries() {
        return entries;
    }

    public Optional<EnergyFamilyDefinition> get(EnergyTypeId id) {
        return Optional.ofNullable(byId.get(Objects.requireNonNull(id, "id")));
    }

    public EnergyFamilyDefinition require(EnergyTypeId id) {
        return get(id).orElseThrow(() -> new IllegalArgumentException("Unknown energy family: " + id));
    }
}
