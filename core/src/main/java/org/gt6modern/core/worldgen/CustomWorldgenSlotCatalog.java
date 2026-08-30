// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.gt6modern.core.registry.NamespacedId;

/**
 * Immutable catalog produced from explicitly configured custom worldgen slots.
 *
 * <p>The legacy loader allocated numbered placeholder objects in loop order.
 * The modern surface has no placeholder objects: an empty input creates an
 * empty catalog, while explicit definitions are ordered by stable ID before
 * they reach the existing family-specific catalogs. This intentionally
 * replaces legacy numeric-slot order: future adapters must consume the lists
 * unchanged so shared-random execution is independent of input row order.
 * Renaming an ID can therefore change that execution order.</p>
 */
public final class CustomWorldgenSlotCatalog {
    private final BedrockOreCatalog bedrockOres;
    private final SmallOreCatalog smallOres;
    private final OreVeinCatalog largeVeins;

    public CustomWorldgenSlotCatalog(
        Collection<BedrockOreDefinition> bedrockOres,
        Collection<SmallOreDefinition> smallOres,
        Collection<OreVeinDefinition> largeVeins
    ) {
        List<BedrockOreDefinition> orderedBedrock = sorted(
            bedrockOres,
            Comparator.comparing(BedrockOreDefinition::id),
            "bedrockOres"
        );
        List<SmallOreDefinition> orderedSmall = sorted(
            smallOres,
            Comparator.comparing(SmallOreDefinition::id),
            "smallOres"
        );
        List<OreVeinDefinition> orderedLarge = sorted(
            largeVeins,
            Comparator.comparing(OreVeinDefinition::id),
            "largeVeins"
        );

        rejectCrossFamilyDuplicates(orderedBedrock, orderedSmall, orderedLarge);
        this.bedrockOres = new BedrockOreCatalog(orderedBedrock);
        this.smallOres = new SmallOreCatalog(orderedSmall);
        this.largeVeins = new OreVeinCatalog(orderedLarge);
    }

    public static CustomWorldgenSlotCatalog empty() {
        return new CustomWorldgenSlotCatalog(List.of(), List.of(), List.of());
    }

    public BedrockOreCatalog bedrockOres() {
        return bedrockOres;
    }

    public SmallOreCatalog smallOres() {
        return smallOres;
    }

    public OreVeinCatalog largeVeins() {
        return largeVeins;
    }

    /** Stable per-family order that a future runtime adapter must preserve. */
    public List<NamespacedId> executionOrder(CustomWorldgenSlotFamily family) {
        Objects.requireNonNull(family, "family");
        return switch (family) {
            case BEDROCK -> bedrockOres.definitions().stream()
                .map(BedrockOreDefinition::id)
                .toList();
            case SMALL_ORE -> smallOres.definitions().stream()
                .map(SmallOreDefinition::id)
                .toList();
            case LARGE_VEIN -> largeVeins.definitions().stream()
                .map(definition -> definition.id().value())
                .toList();
        };
    }

    public int size() {
        return bedrockOres.definitions().size()
            + smallOres.definitions().size()
            + largeVeins.definitions().size();
    }

    public boolean isEmpty() {
        return size() == 0;
    }

    private static <T> List<T> sorted(
        Collection<T> values,
        Comparator<? super T> comparator,
        String name
    ) {
        Objects.requireNonNull(values, name);
        if (values.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(name + " must not contain null");
        }
        return values.stream().sorted(comparator).toList();
    }

    private static void rejectCrossFamilyDuplicates(
        List<BedrockOreDefinition> bedrock,
        List<SmallOreDefinition> small,
        List<OreVeinDefinition> large
    ) {
        Set<NamespacedId> ids = new HashSet<>();
        bedrock.forEach(definition -> addId(ids, definition.id()));
        small.forEach(definition -> addId(ids, definition.id()));
        large.forEach(definition -> addId(ids, definition.id().value()));
    }

    private static void addId(Set<NamespacedId> ids, NamespacedId id) {
        if (!ids.add(id)) {
            throw new IllegalArgumentException("Duplicate custom worldgen ID: " + id);
        }
    }
}
