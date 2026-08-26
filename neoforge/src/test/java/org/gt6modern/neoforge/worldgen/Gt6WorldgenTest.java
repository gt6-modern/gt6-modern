// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class Gt6WorldgenTest {
    @Test
    void largeOreVeinFeatureHasAStableModernRegistryIdentity() {
        ResourceLocation expected = ResourceLocation.fromNamespaceAndPath(
            "gt6modern",
            "large_ore_vein"
        );

        assertEquals(expected, Gt6Worldgen.LARGE_ORE_VEIN.getId());
        assertSame(
            Gt6Worldgen.LARGE_ORE_VEIN.get(),
            BuiltInRegistries.FEATURE.get(expected)
        );
    }

    @Test
    void vanillaNoiseVeinCleanupHasAStableModernRegistryIdentity() {
        ResourceLocation expected = ResourceLocation.fromNamespaceAndPath(
            "gt6modern",
            "vanilla_noise_vein_cleanup"
        );

        assertEquals(expected, Gt6Worldgen.VANILLA_NOISE_VEIN_CLEANUP.getId());
        assertSame(
            Gt6Worldgen.VANILLA_NOISE_VEIN_CLEANUP.get(),
            BuiltInRegistries.FEATURE.get(expected)
        );
    }

    @Test
    void vanillaClayPitHasAStableModernRegistryIdentity() {
        ResourceLocation expected = ResourceLocation.fromNamespaceAndPath(
            "gt6modern",
            "vanilla_clay_pit"
        );

        assertEquals(expected, Gt6Worldgen.VANILLA_CLAY_PIT.getId());
        assertSame(
            Gt6Worldgen.VANILLA_CLAY_PIT.get(),
            BuiltInRegistries.FEATURE.get(expected)
        );
    }

    @Test
    void overworldSurfaceRocksHaveAStableModernRegistryIdentity() {
        ResourceLocation expected = ResourceLocation.fromNamespaceAndPath(
            "gt6modern",
            "overworld_surface_rocks"
        );

        assertEquals(expected, Gt6Worldgen.OVERWORLD_SURFACE_ROCKS.getId());
        assertSame(
            Gt6Worldgen.OVERWORLD_SURFACE_ROCKS.get(),
            BuiltInRegistries.FEATURE.get(expected)
        );
    }

    @Test
    void stoneLayerFeatureHasAStableModernRegistryIdentity() {
        ResourceLocation expected = ResourceLocation.fromNamespaceAndPath(
            "gt6modern",
            "stone_layer"
        );

        assertEquals(expected, Gt6Worldgen.STONE_LAYER.getId());
        assertSame(
            Gt6Worldgen.STONE_LAYER.get(),
            BuiltInRegistries.FEATURE.get(expected)
        );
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
    void bedrockOreFeatureHasAStableModernRegistryIdentity() {
        ResourceLocation expected = ResourceLocation.fromNamespaceAndPath(
            "gt6modern",
            "bedrock_ore"
        );

        assertEquals(expected, Gt6Worldgen.BEDROCK_ORE.getId());
        assertSame(
            Gt6Worldgen.BEDROCK_ORE.get(),
            BuiltInRegistries.FEATURE.get(expected)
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

    @Test
    void netherClayFeatureHasAStableModernRegistryIdentity() {
        assertFeatureIdentity("nether_clay_red", Gt6Worldgen.NETHER_CLAY.get());
    }

    @Test
    void netherQuartzFeatureHasAStableModernRegistryIdentity() {
        assertFeatureIdentity("nether_netherquartz", Gt6Worldgen.NETHER_QUARTZ.get());
    }

    @Test
    void netherLavaSpringFeatureHasAStableModernRegistryIdentity() {
        assertFeatureIdentity(
            "nether_lava_spring", Gt6Worldgen.NETHER_LAVA_SPRING.get()
        );
    }

    @Test
    void netherRackFeatureHasAStableModernRegistryIdentity() {
        assertFeatureIdentity("nether_rocks", Gt6Worldgen.NETHER_RACKS.get());
    }

    private static void assertFeatureIdentity(
        String path,
        net.minecraft.world.level.levelgen.feature.Feature<?> feature
    ) {
        ResourceLocation expected = ResourceLocation.fromNamespaceAndPath(
            "gt6modern", path
        );
        assertSame(feature, BuiltInRegistries.FEATURE.get(expected));
        assertEquals(expected, BuiltInRegistries.FEATURE.getKey(feature));
    }
}
