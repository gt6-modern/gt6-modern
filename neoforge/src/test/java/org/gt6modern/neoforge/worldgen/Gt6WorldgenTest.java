// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class Gt6WorldgenTest {
    @Test
    void everyFeatureHasAStableModernRegistryIdentity() {
        Map<String, net.minecraft.world.level.levelgen.feature.Feature<?>> features =
            new LinkedHashMap<>();
        features.put("large_ore_vein", Gt6Worldgen.LARGE_ORE_VEIN.get());
        features.put("vanilla_noise_vein_cleanup", Gt6Worldgen.VANILLA_NOISE_VEIN_CLEANUP.get());
        features.put("vanilla_clay_pit", Gt6Worldgen.VANILLA_CLAY_PIT.get());
        features.put("overworld_surface_rocks", Gt6Worldgen.OVERWORLD_SURFACE_ROCKS.get());
        features.put("stone_layer", Gt6Worldgen.STONE_LAYER.get());
        features.put("bedrock_ore", Gt6Worldgen.BEDROCK_ORE.get());
        features.put("nether_clay_red", Gt6Worldgen.NETHER_CLAY.get());
        features.put("nether_netherquartz", Gt6Worldgen.NETHER_QUARTZ.get());
        features.put("nether_lava_spring", Gt6Worldgen.NETHER_LAVA_SPRING.get());
        features.put("nether_rocks", Gt6Worldgen.NETHER_RACKS.get());

        features.forEach((path, feature) -> {
            ResourceLocation expected = ResourceLocation.fromNamespaceAndPath(
                "gt6modern", path
            );
            assertEquals(expected, BuiltInRegistries.FEATURE.getKey(feature));
            assertSame(feature, BuiltInRegistries.FEATURE.get(expected));
        });
    }

    @Test
    void starterOverworldCatalogIsRegisteredBeforeDataPackFeatureResolution() {
        assertEquals(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "starter_overworld"),
            Gt6OreVeinCatalogs.starterOverworldId()
        );
        assertSame(
            org.gt6modern.core.worldgen.StarterOverworldOreVeins.catalog(),
            Gt6OreVeinCatalogs.find(Gt6OreVeinCatalogs.starterOverworldId())
                .orElseThrow()
        );
    }

    @Test
    void netherSmallOreCatalogIsRegisteredBeforeDataPackFeatureResolution() {
        assertEquals(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "nether_small_ores"),
            Gt6SmallOreCatalogs.netherSmallOresId()
        );
        assertSame(
            org.gt6modern.core.worldgen.NetherSmallOres.catalog(),
            Gt6SmallOreCatalogs.find(Gt6SmallOreCatalogs.netherSmallOresId())
                .orElseThrow()
        );
    }

    @Test
    void overworldBedrockOreCatalogIsRegisteredBeforeDataPackFeatureResolution() {
        assertEquals(
            ResourceLocation.fromNamespaceAndPath(
                "gt6modern",
                "overworld_bedrock_ores"
            ),
            Gt6BedrockOreCatalogs.overworldBedrockOresId()
        );
        assertSame(
            org.gt6modern.core.worldgen.OverworldBedrockOres.catalog(),
            Gt6BedrockOreCatalogs.find(Gt6BedrockOreCatalogs.overworldBedrockOresId())
                .orElseThrow()
        );
    }

    @Test
    void netherBedrockOreCatalogIsRegisteredBeforeDataPackFeatureResolution() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
            "gt6modern", "nether_bedrock_ores"
        );
        assertEquals(id, Gt6BedrockOreCatalogs.netherBedrockOresId());
        assertSame(
            org.gt6modern.core.worldgen.NetherBedrockOres.catalog(),
            Gt6BedrockOreCatalogs.find(id).orElseThrow()
        );
        assertEquals(
            39,
            Gt6BedrockOreCatalogs.find(id).orElseThrow().definitions().size()
        );
    }
}
