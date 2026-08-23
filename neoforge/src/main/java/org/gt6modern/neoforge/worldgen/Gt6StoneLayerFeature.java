// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.OverworldStoneLayers;
import org.gt6modern.core.worldgen.StoneLayerDefinition;
import org.gt6modern.core.worldgen.StoneLayerNoise;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * T127G task 7 (D093): NeoForge adapter for the legacy Overworld stone-layer
 * pass ({@code WorldgenStoneLayers.java} L58-199).
 *
 * <p>Legacy semantics carried over: per column, a cellular-noise value at the
 * absolute block coordinates (frequencies X/Z 0.009, Y 0.075 - the ported
 * {@link StoneLayerNoise} is bit-identical, 200k-point diff) selects one entry
 * of the ordered layer list; every replaceable stone-family block in the
 * column is rewritten to that layer's GT stone type. Legacy replaced vanilla
 * {@code Blocks.stone} (which in 1.7.10 included the granite/diorite/andesite
 * metadata variants), cobblestone, mossy cobblestone and its 8 vanilla-ore
 * {@code REPLACEABLE_BLOCKS} (StoneLayer.java L134); the modern counterpart is
 * the {@code minecraft:stone_ore_replaceables} / {@code deepslate_ore_replaceables}
 * host tags (which cover stone, granite, diorite, andesite, tuff and
 * deepslate), while the vanilla-ore swallowing is expressed by the D088/D089
 * feature removals. Host-aware duality: a deepslate-family host resolves to
 * the layer's {@code deepslate_<rock>} block (the 1.21.1 generalization of
 * legacy's Y&lt;24 DEEPSLATE special case).</p>
 *
 * <p>Deferred with task 8: the inline {@code StoneLayerOres} table, the
 * layer-interface conversion ores ({@code StoneLayer.MAP}), the mNoDeep
 * substitution and the surface indicator rocks / random small gems.</p>
 */
public final class Gt6StoneLayerFeature extends Feature<NoneFeatureConfiguration> {
    public Gt6StoneLayerFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        if (level.getLevel().dimension() != net.minecraft.world.level.Level.OVERWORLD) {
            // Legacy registered the layer pass per overworld-shaped dimension
            // list only; the modern slice is Overworld-only.
            return false;
        }
        var layers = OverworldStoneLayers.layers();
        // NoiseGenerator(World): seed = (int) worldSeed, offsetY = 512 * dimId
        // (0 for the Overworld).
        StoneLayerNoise noise = new StoneLayerNoise(level.getSeed(), 0);

        ChunkPos chunk = new ChunkPos(context.origin());
        boolean replaced = false;
        BlockPos.MutableBlockPos target = new BlockPos.MutableBlockPos();
        for (int localX = 0; localX < 16; localX++) {
            for (int localZ = 0; localZ < 16; localZ++) {
                int x = chunk.getMinBlockX() + localX;
                int z = chunk.getMinBlockZ() + localZ;
                for (int y = level.getMinBuildHeight();
                     y < level.getMaxBuildHeight();
                     y++) {
                    target.set(x, y, z);
                    BlockState host = level.getBlockState(target);
                    Boolean deepslateHost = hostFamily(host);
                    if (deepslateHost == null) {
                        continue;
                    }
                    StoneLayerDefinition layer = layers.get(
                        noise.index(x, y, z, layers.size())
                    );
                    NamespacedId blockId = deepslateHost
                        ? layer.deepslateBlock()
                        : layer.stoneBlock();
                    Block block = lookupBlock(blockId);
                    if (block == null || host.getBlock() == block) {
                        continue;
                    }
                    if (level.ensureCanWrite(target)
                        && level.setBlock(
                            target, block.defaultBlockState(), Block.UPDATE_CLIENTS
                        )) {
                        replaced = true;
                    }
                }
            }
        }
        return replaced;
    }

    /**
     * The replaceable-host decision of the legacy pass: {@code null} = not a
     * stone-family host (legacy kept every other block, including ores, air
     * and fluids); {@code false} = stone family; {@code true} = deepslate
     * family.
     */
    static Boolean hostFamily(BlockState host) {
        if (host.is(net.minecraft.tags.BlockTags.DEEPSLATE_ORE_REPLACEABLES)) {
            return Boolean.TRUE;
        }
        if (host.is(net.minecraft.tags.BlockTags.STONE_ORE_REPLACEABLES)) {
            return Boolean.FALSE;
        }
        return null;
    }

    private static Block lookupBlock(NamespacedId id) {
        ResourceLocation location = ResourceLocation.fromNamespaceAndPath(
            id.namespace(), id.path()
        );
        var supplier = Gt6Blocks.stoneLayerBlocks().get(location);
        return supplier == null ? null : supplier.get();
    }
}
