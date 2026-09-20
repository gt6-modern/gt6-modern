// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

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

/** Supported source EU, RU, KU, HU, CU, LU and Ignis milliVis energy semantics. */
public final class CompleteEnergyCatalog {
    public static final String RESOURCE =
        "/org/gt6modern/core/energy/generated/energy-family-catalog.tsv";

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

    public static CompleteEnergyCatalog loadDefault() {
        InputStream input = CompleteEnergyCatalog.class.getResourceAsStream(RESOURCE);
        if (input == null) throw new IllegalStateException("Missing energy catalog: " + RESOURCE);
        List<EnergyFamilyDefinition> values = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
            input, StandardCharsets.UTF_8
        ))) {
            if (!"schemaVersion\t1".equals(reader.readLine())) {
                throw new IllegalStateException("Unsupported energy catalog header");
            }
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] fields = line.split("\\t", -1);
                if (fields.length != 10) {
                    throw new IllegalStateException("Malformed energy catalog row: " + fields.length);
                }
                values.add(new EnergyFamilyDefinition(
                    EnergyTypeId.parse(decode(fields[0])), decode(fields[1]),
                    EnergySizeMeaning.valueOf(decode(fields[2])),
                    EnergyAmountMeaning.valueOf(decode(fields[3])),
                    Boolean.parseBoolean(decode(fields[4])),
                    Boolean.parseBoolean(decode(fields[5])),
                    Boolean.parseBoolean(decode(fields[6])),
                    Boolean.parseBoolean(decode(fields[7])),
                    Boolean.parseBoolean(decode(fields[8])),
                    Integer.parseInt(decode(fields[9]))
                ));
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read energy catalog", exception);
        }
        return new CompleteEnergyCatalog(values);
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

    private static String decode(String value) {
        return new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
    }
}
