// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.StoneLayerOreMaterials;
import org.gt6modern.core.worldgen.OverworldStoneLayers;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.core.worldgen.StoneLayerNoDeepSubstitution;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * T127G task 7 (D093): the replaceable-host decision of the stone-layer
 * pass. Legacy replaced vanilla {@code Blocks.stone} - which in 1.7.10
 * included the granite/diorite/andesite metadata variants - plus cobble and
 * its 8 vanilla-ore {@code REPLACEABLE_BLOCKS} (StoneLayer.java L134); the
 * modern counterpart is the vanilla stone/deepslate ore-replaceable host
 * tags, while the vanilla-ore swallowing is expressed by the D088/D089
 * feature removals (kept vanilla ores like emerald are NOT replaced).
 *
 * <p>The unit-test registry has no datapack tag binding, so the two vanilla
 * host tags are bound here with their vanilla 1.21.1 member lists (verified
 * against the pinned client-extra jar:
 * stone_ore_replaceables = stone/granite/diorite/andesite,
 * deepslate_ore_replaceables = deepslate/tuff).</p>
 */
class Gt6StoneLayerFeatureTest {
    @BeforeAll
    static void bindVanillaHostTags() {
        Map<TagKey<Block>, List<Holder<Block>>> tags = new java.util.HashMap<>();
        tags.put(BlockTags.STONE_ORE_REPLACEABLES, holders(
            Blocks.STONE, Blocks.GRANITE, Blocks.DIORITE, Blocks.ANDESITE
        ));
        tags.put(BlockTags.DEEPSLATE_ORE_REPLACEABLES, holders(
            Blocks.DEEPSLATE, Blocks.TUFF
        ));
        BuiltInRegistries.BLOCK.bindTags(tags);
    }

    /** Restores the shared test registry to its pre-test (empty) tag state. */
    @AfterAll
    static void unbindVanillaHostTags() {
        BuiltInRegistries.BLOCK.bindTags(Map.of());
    }

    private static List<Holder<Block>> holders(Block... blocks) {
        List<Holder<Block>> list = new java.util.ArrayList<>();
        for (Block block : blocks) {
            list.add(BuiltInRegistries.BLOCK
                .getHolder(BuiltInRegistries.BLOCK.getKey(block))
                .orElseThrow());
        }
        return java.util.List.copyOf(list);
    }

    @Test
    void stoneFamilyHostsClassifyAsStoneOrDeepslate() {
        assertEquals(Boolean.FALSE, Gt6StoneLayerFeature.hostFamily(
            Blocks.STONE.defaultBlockState()
        ));
        // 1.7.10 Blocks.stone metadata variants are separate 1.21.1 blocks
        // inside the same replaceable tag.
        assertEquals(Boolean.FALSE, Gt6StoneLayerFeature.hostFamily(
            Blocks.GRANITE.defaultBlockState()
        ));
        assertEquals(Boolean.FALSE, Gt6StoneLayerFeature.hostFamily(
            Blocks.DIORITE.defaultBlockState()
        ));
        assertEquals(Boolean.FALSE, Gt6StoneLayerFeature.hostFamily(
            Blocks.ANDESITE.defaultBlockState()
        ));
        assertEquals(Boolean.TRUE, Gt6StoneLayerFeature.hostFamily(
            Blocks.DEEPSLATE.defaultBlockState()
        ));
        assertEquals(Boolean.TRUE, Gt6StoneLayerFeature.hostFamily(
            Blocks.TUFF.defaultBlockState()
        ));
    }

    @Test
    void oresDirtAndAirAreNotLayerHosts() {
        // Legacy REPLACEABLE_BLOCKS swallowed 8 vanilla ore blocks, but the
        // modern port expresses that by removing those features (D088/D089);
        // ore blocks that remain (emerald) survive the layer pass.
        assertNull(Gt6StoneLayerFeature.hostFamily(
            Blocks.EMERALD_ORE.defaultBlockState()
        ));
        assertNull(Gt6StoneLayerFeature.hostFamily(
            Blocks.DEEPSLATE_EMERALD_ORE.defaultBlockState()
        ));
        // Cobble/mossy replacement is deferred with the layer cobble block
        // forms (D093 intentional difference).
        assertNull(Gt6StoneLayerFeature.hostFamily(
            Blocks.COBBLESTONE.defaultBlockState()
        ));
        assertNull(Gt6StoneLayerFeature.hostFamily(
            Blocks.MOSSY_COBBLESTONE.defaultBlockState()
        ));
        assertNull(Gt6StoneLayerFeature.hostFamily(
            Blocks.DIRT.defaultBlockState()
        ));
        assertNull(Gt6StoneLayerFeature.hostFamily(
            Blocks.GRAVEL.defaultBlockState()
        ));
        assertNull(Gt6StoneLayerFeature.hostFamily(
            Blocks.WATER.defaultBlockState()
        ));
        assertNull(Gt6StoneLayerFeature.hostFamily(
            Blocks.AIR.defaultBlockState()
        ));
    }

    @Test
    void productionWindowSeamUsesInitialAndRollingNoDeepRules() {
        var layers = OverworldStoneLayers.layers();
        int sulfur = indexOf(layers, "granite_sulfur");
        int lignite = indexOf(layers, "granite_lignite");

        // The feature calls these helpers for its real tScan initialization
        // and roll. Initial replacement is unconditional; rolling y=24 is not.
        assertEquals(
            StoneLayerNoDeepSubstitution.DEEPSLATE,
            Gt6StoneLayerFeature.initialWindowMaterial(layers, sulfur)
        );
        assertEquals(
            StoneLayerNoDeepSubstitution.DEEPSLATE,
            Gt6StoneLayerFeature.rollingWindowMaterial(layers, lignite, 23)
        );
        assertEquals(
            MaterialId.gt6Modern("lignite"),
            Gt6StoneLayerFeature.rollingWindowMaterial(layers, lignite, 24)
        );
    }

    @Test
    void productionNoDeepSeamsSelectTheSpecialOreTableAndVanillaDeepslateTarget() {
        var layers = OverworldStoneLayers.layers();
        var sulfur = layers.get(indexOf(layers, "granite_sulfur"));
        var granite = layers.get(indexOf(layers, "granite_topaz"));
        MaterialId sentinel = StoneLayerNoDeepSubstitution.DEEPSLATE;

        // Legacy tScan[3] == StoneLayer.DEEPSLATE consults that layer's
        // special ore table even while the physical host is ordinary Stone.
        assertTrue(Gt6StoneLayerFeature.usesDeepslateOreSites(false, sentinel));
        // D095's modern host-aware generalization remains active for ordinary
        // layers inside the physical deepslate family.
        assertTrue(Gt6StoneLayerFeature.usesDeepslateOreSites(true, granite.material()));

        assertSame(
            Blocks.DEEPSLATE,
            Gt6StoneLayerFeature.resolveLayerTargetBlock(sulfur, false, sentinel)
        );
        assertEquals(
            "gt6modern:granite",
            BuiltInRegistries.BLOCK.getKey(
                Gt6StoneLayerFeature.resolveLayerTargetBlock(
                    sulfur, false, sulfur.material()
                )
            ).toString()
        );
        assertEquals(
            "gt6modern:deepslate_granite",
            BuiltInRegistries.BLOCK.getKey(
                Gt6StoneLayerFeature.resolveLayerTargetBlock(
                    sulfur, true, sulfur.material()
                )
            ).toString()
        );
    }

    @Test
    void dolomiteSemanticLayerUsesTheRegisteredLimestoneFallbackBlocks() {
        var layers = OverworldStoneLayers.layers();
        var dolomite = layers.get(indexOf(layers, "limestone_sedimentary_5"));

        assertEquals(MaterialId.gt6Modern("dolomite"), dolomite.material());
        assertEquals(
            "gt6modern:limestone",
            BuiltInRegistries.BLOCK.getKey(
                Gt6StoneLayerFeature.resolveLayerTargetBlock(
                    dolomite, false, dolomite.material()
                )
            ).toString()
        );
        assertEquals(
            "gt6modern:deepslate_limestone",
            BuiltInRegistries.BLOCK.getKey(
                Gt6StoneLayerFeature.resolveLayerTargetBlock(
                    dolomite, true, dolomite.material()
                )
            ).toString()
        );
    }

    @Test
    void productionOreTargetSeamUsesSmallCarriersForAllMaterialReadySites() {
        OreBlockResolver resolver = OreBlockResolver.createDefault();
        for (var material : new org.gt6modern.core.material.Material[] {
            StoneLayerOreMaterials.BROMARGYRITE,
            StoneLayerOreMaterials.DIOPTASE,
            StoneLayerOreMaterials.DOLOMITE,
            StoneLayerOreMaterials.PHOSPHORITE,
            StoneLayerOreMaterials.RED_PHOSPHORUS,
            StoneLayerOreMaterials.ALEXANDRITE
        }) {
            String path = material.id().value().path();
            assertSame(
                Gt6Blocks.oreBlocks().get(net.minecraft.resources.ResourceLocation
                    .fromNamespaceAndPath("gt6modern", "small_" + path + "_ore")).get(),
                Gt6StoneLayerFeature.resolveOreTarget(
                    resolver, Blocks.STONE.defaultBlockState(), material.id(), true
                ).orElseThrow().getBlock()
            );
            assertSame(
                Gt6Blocks.oreBlocks().get(net.minecraft.resources.ResourceLocation
                    .fromNamespaceAndPath(
                        "gt6modern", "deepslate_small_" + path + "_ore"
                    )).get(),
                Gt6StoneLayerFeature.resolveOreTarget(
                    resolver, Blocks.DEEPSLATE.defaultBlockState(), material.id(), true
                ).orElseThrow().getBlock()
            );
        }
    }

    private static int indexOf(
        java.util.List<org.gt6modern.core.worldgen.StoneLayerDefinition> layers,
        String id
    ) {
        for (int index = 0; index < layers.size(); index++) {
            if (layers.get(index).layerId().equals(id)) {
                return index;
            }
        }
        throw new AssertionError("Missing layer: " + id);
    }
}
