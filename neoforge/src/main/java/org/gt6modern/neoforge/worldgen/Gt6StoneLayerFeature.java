// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.OverworldStoneLayers;
import org.gt6modern.core.worldgen.RandomSmallGemOres;
import org.gt6modern.core.worldgen.StoneLayerBiomeGroup;
import org.gt6modern.core.worldgen.StoneLayerDefinition;
import org.gt6modern.core.worldgen.StoneLayerNoise;
import org.gt6modern.core.worldgen.StoneLayerOreSelector;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * T127G task 7 (D093) + task 8 (D094): NeoForge adapter for the legacy
 * Overworld stone-layer pass ({@code WorldgenStoneLayers.java} L58-199).
 *
 * <p>Legacy semantics carried over: per column, a cellular-noise value at
 * the absolute block coordinates (frequencies X/Z 0.009, Y 0.075 - the
 * ported {@link StoneLayerNoise} is bit-identical, 200k-point diff)
 * selects one entry of the ordered layer list; every replaceable
 * stone-family block in the column is rewritten to that layer's GT stone
 * type. Legacy replaced vanilla {@code Blocks.stone} (which in 1.7.10
 * included the granite/diorite/andesite metadata variants), cobblestone,
 * mossy cobblestone and its 8 vanilla-ore {@code REPLACEABLE_BLOCKS}
 * (StoneLayer.java L134); the modern counterpart is the
 * {@code minecraft:stone_ore_replaceables} / {@code deepslate_ore_replaceables}
 * host tags, while the vanilla-ore swallowing is expressed by the D088/D089
 * feature removals. Host-aware duality: a deepslate-family host resolves
 * to the layer's {@code deepslate_<rock>} block.</p>
 *
 * <p>Task 8 (D095) adds the ore pass: the legacy 7-entry {@code tScan}
 * window (processing-time invariant {@code tScan[k]} = layer(Y+k-3), so
 * strata at Y-3..Y+3) drives the pure {@link StoneLayerOreSelector}:
 * interior strata consult the current
 * layer's inline table (migrated for the task-9 D096 entries; the task-7
 * bare entries keep empty tables),
 * stratum interfaces consult the conversion-ore map, and deepslate-family
 * hosts consult the DEEPSLATE special table first and then fall through
 * to the stratum tables (D095 intentional difference — legacy gated the
 * deepslate table on {@code mNoDeep} layers below Y&lt;24, and none of the
 * migrated layers carries the flag; without the fall-through every
 * low-band interface site would be dead in the modern deepslate zone).
 * Ore blocks resolve host-aware through {@link OreBlockResolver}; a
 * failed resolution falls through to the next site exactly like the
 * legacy {@code placeBlock} failure. Biome groups match through the
 * {@code gt6modern:stone_layer_biomes/<group>} tags.</p>
 *
 * <p>Still deferred: the remaining layer entries (komatiite/kimberlite/
 * schist tails, the null-host Stone-family and mod-hosted entries without
 * migrated rock materials), the mNoDeep substitution itself, the surface
 * indicator rocks (1/128).</p>
 */
public final class Gt6StoneLayerFeature extends Feature<NoneFeatureConfiguration> {
    private static final Map<StoneLayerBiomeGroup, TagKey<Biome>> BIOME_GROUP_TAGS =
        biomeGroupTags();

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
        OreBlockResolver resolver = OreBlockResolver.createDefault();

        ChunkPos chunk = new ChunkPos(context.origin());
        boolean replaced = false;
        BlockPos.MutableBlockPos target = new BlockPos.MutableBlockPos();
        for (int localX = 0; localX < 16; localX++) {
            for (int localZ = 0; localZ < 16; localZ++) {
                int x = chunk.getMinBlockX() + localX;
                int z = chunk.getMinBlockZ() + localZ;
                // The legacy tScan window invariant at processing time of
                // block Y is tScan[k] = L(Y+k-3) (WorldgenStoneLayers.java:
                // L75-78 initialize tScan[k] = L(k-2) before the loop, the
                // loop starts at tY=1, and L193-194's roll injects
                // L(tY+4) — the Y'+3 slot of the NEXT block — so the
                // induction holds): tScan[3] = L(Y), tScan[1] = L(Y-2),
                // tScan[5] = L(Y+2), tScan[0] = L(Y-3), tScan[6] = L(Y+3).
                // Fix-round B-1: the first implementation anchored the
                // window at Y+k-2, shifting every interface/wide-window
                // comparison one block too high.
                int minY = level.getMinBuildHeight();
                MaterialId[] window = new MaterialId[7];
                for (int k = 0; k < 7; k++) {
                    window[k] = layerMaterial(layers, noise.index(x, minY + k - 3, z, layers.size()));
                }
                for (int y = minY; y < level.getMaxBuildHeight(); y++) {
                    target.set(x, y, z);
                    BlockState host = level.getBlockState(target);
                    Boolean deepslateHost = hostFamily(host);
                    if (deepslateHost == null) {
                        rollWindow(layers, noise, window, x, y, z);
                        continue;
                    }
                    Holder<Biome> biome = level.getBiome(target);
                    // The stratum at the block's own Y (legacy tScan[3] =
                    // L(Y) at processing time) owns both the inline ore
                    // table and the replacement block.
                    StoneLayerDefinition layer = layers.get(
                        noise.index(x, y, z, layers.size())
                    );
                    boolean orePlaced = StoneLayerOreSelector.select(
                        deepslateHost,
                        window[0], window[1], window[5], window[6],
                        layer.inlineSites(),
                        y,
                        group -> biome.is(BIOME_GROUP_TAGS.get(group)),
                        // The core selector speaks java.util.Random (the
                        // legacy roll family); the feature-level RandomSource
                        // delegates its two consumed operations.
                        new java.util.Random() {
                            @Override
                            public int nextInt(int bound) {
                                return context.random().nextInt(bound);
                            }

                            @Override
                            public boolean nextBoolean() {
                                return context.random().nextBoolean();
                            }
                        },
                        (material, small) -> placeOre(
                            resolver, level, target, host, material, small
                        )
                    ).isPresent();
                    // Legacy WorldgenStoneLayers.java L112-L116/L165-L169:
                    // only after every normal/interface site failed, only at
                    // the local (Y-1,Y+1) stratum boundary, and only when
                    // this host has the small-ore carrier, consume the 1/100
                    // random-small-gem gate before ordinary stone fallback.
                    if (!orePlaced) {
                        var hostRock = OreBlockResolver.classifyHost(host).orElse(null);
                        boolean hasSmallOreCarrier = hostRock != null
                            && resolver.resolveSmall(RandomSmallGemOres.EMERALD, hostRock).isPresent();
                        orePlaced = RandomSmallGemOres.tryPlace(
                            false,
                            !window[4].equals(window[2]),
                            hasSmallOreCarrier,
                            new java.util.Random() {
                                @Override
                                public int nextInt(int bound) {
                                    return context.random().nextInt(bound);
                                }
                            },
                            material -> placeOre(resolver, level, target, host, material, true)
                        );
                    }
                    if (!orePlaced) {
                        NamespacedId blockId = deepslateHost
                            ? layer.deepslateBlock()
                            : layer.stoneBlock();
                        Block block = lookupBlock(blockId);
                        if (block != null && host.getBlock() != block) {
                            if (level.ensureCanWrite(target)
                                && level.setBlock(
                                    target, block.defaultBlockState(), Block.UPDATE_CLIENTS
                                )) {
                                replaced = true;
                            }
                        }
                    }
                    rollWindow(layers, noise, window, x, y, z);
                }
            }
        }
        return replaced;
    }

    /**
     * Rolls the 7-slot stratum window past the processed Y (legacy
     * L193-194): the fresh last slot is the layer at Y+4, which is the
     * Y'+3 slot of the NEXT block (Y' = Y+1) under the processing-time
     * invariant tScan[k] = L(Y+k-3).
     */
    private static void rollWindow(
        java.util.List<StoneLayerDefinition> layers,
        StoneLayerNoise noise,
        MaterialId[] window,
        int x,
        int y,
        int z
    ) {
        // Legacy L193-196: after processing tY, tScan[t] = tScan[t+1] and
        // the fresh slot is the layer at (tY-2+6) = tY+4, which is the
        // Y+4 of the *next* block (tY+1).
        System.arraycopy(window, 1, window, 0, 6);
        window[6] = layerMaterial(layers, noise.index(x, y + 4, z, layers.size()));
    }

    private static boolean placeOre(
        OreBlockResolver resolver,
        WorldGenLevel level,
        BlockPos target,
        BlockState host,
        MaterialId material,
        boolean small
    ) {
        var hostRock = OreBlockResolver.classifyHost(host).orElse(null);
        if (hostRock == null) {
            return false;
        }
        var state = small
            ? resolver.resolveSmall(material, hostRock)
            : resolver.resolve(material, hostRock);
        if (state.isEmpty() || state.get().getBlock() == host.getBlock()) {
            // Legacy placeBlock failure (missing (stone, material) ore
            // family): fall through to the next site.
            return false;
        }
        return level.ensureCanWrite(target)
            && level.setBlock(target, state.get(), Block.UPDATE_CLIENTS);
    }

    private static MaterialId layerMaterial(
        java.util.List<StoneLayerDefinition> layers,
        int index
    ) {
        return layers.get(index).material();
    }

    private static Map<StoneLayerBiomeGroup, TagKey<Biome>> biomeGroupTags() {
        Map<StoneLayerBiomeGroup, TagKey<Biome>> tags =
            new EnumMap<>(StoneLayerBiomeGroup.class);
        for (StoneLayerBiomeGroup group : StoneLayerBiomeGroup.values()) {
            NamespacedId tagId = group.tagId();
            tags.put(
                group,
                TagKey.create(
                    Registries.BIOME,
                    ResourceLocation.fromNamespaceAndPath(
                        tagId.namespace(), tagId.path()
                    )
                )
            );
        }
        return java.util.Collections.unmodifiableMap(tags);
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
