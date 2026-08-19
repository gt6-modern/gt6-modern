// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.WorldgenLocation;
import org.junit.jupiter.api.Test;

class WorldgenLocationAdapterTest {
    @Test
    void registryKeysAndTagsBecomeStableCoreIdentities() {
        WorldgenLocation location = WorldgenLocationAdapter.fromRegistryIdentities(
            id("minecraft", "overworld"),
            List.of(id("example", "natural_dimensions")),
            id("minecraft", "plains"),
            List.of(id("minecraft", "is_overworld"), id("example", "temperate"))
        );

        assertEquals(new NamespacedId("minecraft", "overworld"), location.dimensionId());
        assertEquals(
            Set.of(new NamespacedId("example", "natural_dimensions")),
            location.dimensionTags()
        );
        assertEquals(new NamespacedId("minecraft", "plains"), location.biomeId());
        assertEquals(
            Set.of(
                new NamespacedId("minecraft", "is_overworld"),
                new NamespacedId("example", "temperate")
            ),
            location.biomeTags()
        );
    }

    private static ResourceLocation id(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }
}
