// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.EndSmallOres;
import org.gt6modern.core.worldgen.NetherSmallOres;
import org.gt6modern.core.worldgen.OverworldSmallOres;
import org.gt6modern.core.worldgen.SmallOreCatalog;

/** Code-owned registry boundary for pure-core small-ore catalogs. */
public final class Gt6SmallOreCatalogs {
    private static final Map<ResourceLocation, SmallOreCatalog> CATALOGS =
        new LinkedHashMap<>();

    static {
        register(overworldSmallOresId(), OverworldSmallOres.catalog());
        register(netherSmallOresId(), NetherSmallOres.catalog());
        // T127G-W-END (D122; renumbers the void predeclared D103): the
        // GEN_END membership slice.
        register(endSmallOresId(), EndSmallOres.catalog());
    }

    private Gt6SmallOreCatalogs() {
    }

    public static synchronized void register(
        ResourceLocation id,
        SmallOreCatalog catalog
    ) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(catalog, "catalog");
        SmallOreCatalog existing = CATALOGS.putIfAbsent(id, catalog);
        if (existing != null) {
            throw new IllegalArgumentException("Duplicate small-ore catalog ID: " + id);
        }
    }

    public static synchronized Optional<SmallOreCatalog> find(ResourceLocation id) {
        var catalog = CATALOGS.get(Objects.requireNonNull(id, "id"));
        return Optional.ofNullable(catalog == null ? null : id.equals(overworldSmallOresId())
            ? CustomWorldgenRuntime.instance().smallOres(catalog) : catalog);
    }

    public static ResourceLocation overworldSmallOresId() {
        NamespacedId id = OverworldSmallOres.CATALOG_ID;
        return ResourceLocation.fromNamespaceAndPath(id.namespace(), id.path());
    }

    /** T127G-W-END (D122; renumbers the void predeclared D103). */
    public static ResourceLocation endSmallOresId() {
        NamespacedId id = EndSmallOres.CATALOG_ID;
        return ResourceLocation.fromNamespaceAndPath(id.namespace(), id.path());
    }

    public static ResourceLocation netherSmallOresId() {
        NamespacedId id = NetherSmallOres.CATALOG_ID;
        return ResourceLocation.fromNamespaceAndPath(id.namespace(), id.path());
    }
}
