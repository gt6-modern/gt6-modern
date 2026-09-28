// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.fluid;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.catalog.TsvCatalogLoader;
import org.gt6modern.core.material.RgbaColor;
import org.gt6modern.core.registry.NamespacedId;

/** Complete pure-core T127C fluid, alias and fixed-container catalog. */
public final class CompleteFluidCatalog {
    public static final String RESOURCE =
        "/org/gt6modern/core/fluid/generated/fluid-catalog.tsv";
    private static final String LIST_SEPARATOR = "\u001f";

    private final List<FluidCatalogEntry> entries;
    private final Map<FluidId, FluidCatalogEntry> byId;
    private final Map<String, FluidCatalogEntry> byLegacyName;
    private final List<FixedFluidContainerDefinition> fixedContainers;
    private final Map<NamespacedId, FixedFluidContainerDefinition> containersByItem;

    public CompleteFluidCatalog(
        List<FluidCatalogEntry> entries,
        List<FixedFluidContainerDefinition> fixedContainers
    ) {
        LinkedHashMap<FluidId, FluidCatalogEntry> ids = new LinkedHashMap<>();
        HashMap<String, FluidCatalogEntry> aliases = new HashMap<>();
        entries.stream().sorted(java.util.Comparator.comparing(FluidCatalogEntry::id))
            .forEach(entry -> {
                if (ids.putIfAbsent(entry.id(), entry) != null) {
                    throw new IllegalArgumentException("Duplicate fluid ID: " + entry.id());
                }
                entry.legacyNames().forEach(name -> {
                    FluidCatalogEntry previous = aliases.putIfAbsent(
                        name.toLowerCase(Locale.ROOT), entry
                    );
                    if (previous != null && !previous.id().equals(entry.id())) {
                        throw new IllegalArgumentException("Ambiguous legacy fluid alias: " + name);
                    }
                });
            });
        LinkedHashMap<NamespacedId, FixedFluidContainerDefinition> containers =
            new LinkedHashMap<>();
        fixedContainers.stream()
            .sorted(java.util.Comparator.comparing(FixedFluidContainerDefinition::fullItemId))
            .forEach(container -> {
                if (!ids.containsKey(container.contents().fluidId())) {
                    throw new IllegalArgumentException(
                        "Container references unknown fluid: " + container.contents().fluidId()
                    );
                }
                if (containers.putIfAbsent(container.fullItemId(), container) != null) {
                    throw new IllegalArgumentException(
                        "Duplicate fixed fluid container: " + container.fullItemId()
                    );
                }
            });
        this.entries = List.copyOf(ids.values());
        this.byId = Collections.unmodifiableMap(ids);
        this.byLegacyName = Collections.unmodifiableMap(aliases);
        this.fixedContainers = List.copyOf(containers.values());
        this.containersByItem = Collections.unmodifiableMap(containers);
    }

    public static CompleteFluidCatalog loadDefault() {
        return DefaultHolder.INSTANCE;
    }

    private static final class DefaultHolder {
        private static final CompleteFluidCatalog INSTANCE = loadFromResource();
    }

    private static CompleteFluidCatalog loadFromResource() {
        InputStream input = CompleteFluidCatalog.class.getResourceAsStream(RESOURCE);
        if (input == null) {
            throw new IllegalStateException("Missing generated fluid catalog: " + RESOURCE);
        }
        List<FluidCatalogEntry> fluids = new ArrayList<>();
        List<ContainerRow> containers = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
            input, StandardCharsets.UTF_8
        ))) {
            if (!"schemaVersion\t1".equals(reader.readLine())) {
                throw new IllegalStateException("Unsupported generated fluid catalog header");
            }
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] fields = line.split("\\t", -1);
                switch (fields[0]) {
                    case "fluid" -> fluids.add(parseFluid(fields));
                    case "container" -> containers.add(parseContainer(fields));
                    default -> throw new IllegalStateException(
                        "Unknown generated fluid catalog row: " + fields[0]
                    );
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read generated fluid catalog", exception);
        }
        Map<FluidId, FluidCatalogEntry> byId = new HashMap<>();
        fluids.forEach(fluid -> byId.put(fluid.id(), fluid));
        List<FixedFluidContainerDefinition> resolvedContainers = containers.stream()
            .map(container -> new FixedFluidContainerDefinition(
                NamespacedId.parse(container.itemId()),
                container.legacyIdentity(),
                new FluidVolume(FluidId.parse(container.fluidId()), container.amountMb()),
                NamespacedId.parse(container.emptyItemId()),
                container.sourceEntryKey(),
                container.sourceLine()
            ))
            .toList();
        return new CompleteFluidCatalog(fluids, resolvedContainers);
    }

    public List<FluidCatalogEntry> entries() {
        return entries;
    }

    public Optional<FluidCatalogEntry> get(FluidId id) {
        return Optional.ofNullable(byId.get(Objects.requireNonNull(id, "id")));
    }

    public Optional<FluidCatalogEntry> resolveLegacyName(String name) {
        return Optional.ofNullable(byLegacyName.get(
            Objects.requireNonNull(name, "name").toLowerCase(Locale.ROOT)
        ));
    }

    public List<FixedFluidContainerDefinition> fixedContainers() {
        return fixedContainers;
    }

    public Optional<FixedFluidContainerDefinition> fixedContainer(NamespacedId itemId) {
        return Optional.ofNullable(containersByItem.get(Objects.requireNonNull(itemId, "itemId")));
    }

    /** Deterministic registry view of every cataloged fluid definition. */
    public org.gt6modern.core.registry.DomainRegistry<FluidId, FluidDefinition> registry() {
        org.gt6modern.core.registry.DomainRegistry<FluidId, FluidDefinition> registry =
            new org.gt6modern.core.registry.DomainRegistry<>(FluidDefinition::id);
        for (FluidCatalogEntry entry : entries) {
            registry.register(entry.definition());
        }
        return registry;
    }

    private static FluidCatalogEntry parseFluid(String[] fields) {
        if (fields.length != 22) {
            throw new IllegalStateException("Malformed fluid catalog row: " + fields.length);
        }
        FluidId id = FluidId.parse(decode(fields[1]));
        int legacyState = Integer.parseInt(decode(fields[5]));
        Set<FluidTag> tags = new LinkedHashSet<>();
        split(decode(fields[11])).forEach(tag -> tags.add(fluidTag(tag)));
        FluidDefinition definition = new FluidDefinition(
            id,
            FluidPhase.valueOf(decode(fields[4])),
            Long.parseLong(decode(fields[6])),
            catalogColor(id),
            tags,
            new LinkedHashSet<>(split(decode(fields[12])))
        );
        return new FluidCatalogEntry(
            definition,
            decode(fields[2]),
            decode(fields[3]),
            legacyState,
            Long.parseLong(decode(fields[7])),
            Integer.parseInt(decode(fields[8])),
            Integer.parseInt(decode(fields[9])),
            Integer.parseInt(decode(fields[10])),
            split(decode(fields[13])),
            decode(fields[14]),
            decode(fields[15]),
            decode(fields[16]),
            Integer.parseInt(decode(fields[17])),
            Integer.parseInt(decode(fields[18])),
            decode(fields[19]),
            decode(fields[20]),
            Long.parseLong(decode(fields[21]))
        );
    }

    private static ContainerRow parseContainer(String[] fields) {
        if (fields.length != 8) {
            throw new IllegalStateException("Malformed fixed-container catalog row: " + fields.length);
        }
        return new ContainerRow(
            decode(fields[1]),
            decode(fields[2]),
            decode(fields[3]),
            Long.parseLong(decode(fields[4])),
            decode(fields[5]),
            decode(fields[6]),
            Integer.parseInt(decode(fields[7]))
        );
    }

    private static FluidTag fluidTag(String legacyTag) {
        return switch (legacyTag) {
            case "WATER" -> FluidTags.WATER;
            case "STEAM" -> FluidTags.STEAM;
            case "MOLTEN" -> FluidTags.MOLTEN;
            default -> FluidTag.gt6Modern(
                "legacy/" + legacyTag.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]+", "_")
            );
        };
    }

    private static RgbaColor catalogColor(FluidId id) {
        int hash = id.toString().hashCode();
        return new RgbaColor(
            64 + (hash & 0x7f),
            64 + ((hash >>> 8) & 0x7f),
            64 + ((hash >>> 16) & 0x7f),
            255
        );
    }

    private static String decode(String value) {
        return TsvCatalogLoader.decode(value);
    }

    private static List<String> split(String value) {
        return value.isEmpty() ? List.of() : List.of(value.split(LIST_SEPARATOR, -1));
    }

    private record ContainerRow(
        String itemId,
        String legacyIdentity,
        String fluidId,
        long amountMb,
        String emptyItemId,
        String sourceEntryKey,
        int sourceLine
    ) {
    }
}
