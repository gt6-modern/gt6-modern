// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.worldgen.EndLargeOreVeins;
import org.gt6modern.core.worldgen.OreVeinCatalog;
import org.gt6modern.core.worldgen.StarterOverworldOreVeins;

/** Code-owned catalog boundary; T103 supplies the first real catalog. */
public final class Gt6OreVeinCatalogs {
    private static final Map<ResourceLocation, OreVeinCatalog> CATALOGS =
        new LinkedHashMap<>();

    static {
        register(starterOverworldId(), StarterOverworldOreVeins.catalog());
        // T127G-W-END (D122; renumbers the void predeclared D103): the
        // ORE_END membership slice.
        register(endLargeOreVeinsId(), EndLargeOreVeins.catalog());
    }

    private Gt6OreVeinCatalogs() {
    }

    public static synchronized void register(
        ResourceLocation id,
        OreVeinCatalog catalog
    ) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(catalog, "catalog");
        OreVeinCatalog existing = CATALOGS.putIfAbsent(id, catalog);
        if (existing != null) {
            throw new IllegalArgumentException("Duplicate ore-vein catalog ID: " + id);
        }
    }

    public static synchronized Optional<OreVeinCatalog> find(ResourceLocation id) {
        var catalog = CATALOGS.get(Objects.requireNonNull(id, "id"));
        return Optional.ofNullable(catalog == null ? null : id.equals(starterOverworldId())
            ? CustomWorldgenRuntime.instance().largeVeins(catalog) : catalog);
    }

    /** T127G-W-END (D122; renumbers the void predeclared D103). */
    public static ResourceLocation endLargeOreVeinsId() {
        var id = EndLargeOreVeins.CATALOG_ID;
        return ResourceLocation.fromNamespaceAndPath(id.namespace(), id.path());
    }

    public static ResourceLocation starterOverworldId() {
        var id = StarterOverworldOreVeins.CATALOG_ID;
        return ResourceLocation.fromNamespaceAndPath(id.namespace(), id.path());
    }
}
