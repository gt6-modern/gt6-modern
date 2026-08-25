// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.BedrockOreCatalog;
import org.gt6modern.core.worldgen.NetherBedrockOres;
import org.gt6modern.core.worldgen.OverworldBedrockOres;

/** Code-owned registry boundary for pure-core bedrock-ore catalogs. */
public final class Gt6BedrockOreCatalogs {
    private static final Map<ResourceLocation, BedrockOreCatalog> CATALOGS =
        new LinkedHashMap<>();

    static {
        register(overworldBedrockOresId(), OverworldBedrockOres.catalog());
        // T127G-W-I2 (D100): Nether dimension slice.
        register(netherBedrockOresId(), NetherBedrockOres.catalog());
    }

    private Gt6BedrockOreCatalogs() {
    }

    public static synchronized void register(
        ResourceLocation id,
        BedrockOreCatalog catalog
    ) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(catalog, "catalog");
        BedrockOreCatalog existing = CATALOGS.putIfAbsent(id, catalog);
        if (existing != null) {
            throw new IllegalArgumentException("Duplicate bedrock-ore catalog ID: " + id);
        }
    }

    public static synchronized Optional<BedrockOreCatalog> find(ResourceLocation id) {
        return Optional.ofNullable(CATALOGS.get(Objects.requireNonNull(id, "id")));
    }

    public static ResourceLocation overworldBedrockOresId() {
        NamespacedId id = OverworldBedrockOres.CATALOG_ID;
        return ResourceLocation.fromNamespaceAndPath(id.namespace(), id.path());
    }

    /** T127G-W-I2 (D100): the Nether catalog registration id. */
    public static ResourceLocation netherBedrockOresId() {
        NamespacedId id = NetherBedrockOres.CATALOG_ID;
        return ResourceLocation.fromNamespaceAndPath(id.namespace(), id.path());
    }
}
