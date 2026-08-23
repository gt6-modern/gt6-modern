// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
}
