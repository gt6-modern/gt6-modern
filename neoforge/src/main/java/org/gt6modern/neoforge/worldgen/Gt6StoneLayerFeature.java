// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.OverworldStoneLayers;
import org.gt6modern.core.worldgen.RandomSmallGemOres;
import org.gt6modern.core.worldgen.StoneLayerBiomeGroup;
import org.gt6modern.core.worldgen.StoneLayerDefinition;
import org.gt6modern.core.worldgen.StoneLayerIndicatorRocks;
import org.gt6modern.core.worldgen.StoneLayerNoDeepSubstitution;
import org.gt6modern.core.worldgen.StoneLayerNoise;
import org.gt6modern.core.worldgen.StoneLayerOreSelector;
import org.gt6modern.core.worldgen.StoneLayerOreSite;
import org.gt6modern.core.worldgen.StoneLayerWindow;
import org.gt6modern.core.worldgen.StoneLayerFallbackTargets;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.block.StoneLayerIndicatorRockBlockEntity;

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
 * to the stratum tables (D095 intentional difference). D118 additionally
 * restores the legacy trigger when the current window slot is an
 * {@code mNoDeep}-derived DEEPSLATE sentinel on an ordinary stone host;
 * without D095's fall-through every low-band interface site would be dead
 * in the modern deepslate zone.
 * Ore blocks resolve host-aware through {@link OreBlockResolver}; a
 * failed resolution falls through to the next site exactly like the
 * legacy {@code placeBlock} failure. Biome groups match through the
 * {@code gt6modern:stone_layer_biomes/<group>} tags.</p>
 *
 * <p>T127G-W-D3 first activated the runtime-material-ready sulfur and lignite
 * {@code mNoDeep} entries. The initial seven stratum-window slots substitute
 * them with vanilla Deepslate unconditionally; rolling slots substitute only
 * when their candidate Y is below 24. The KNO3 runtime-material batch adds the
 * intervening potassium-nitrate entry with the same clean-install Granite host
 * and substitution path. Still deferred: the remaining layer entries
 * (komatiite/kimberlite/schist tails, the null-host Stone-family and
 * mod-hosted entries without migrated rock materials), the remaining layer
 * tails, and config gating. The 1/128 surface indicator-rock
 * lane is active: one per-column state tracks the latest fallback rock and
 * indicator-enabled ore, then writes a material-backed low marker at the
 * first dry replaceable surface.</p>
 */
public final class Gt6StoneLayerFeature extends Feature<StoneLayerConfiguration> {
    private static final Map<StoneLayerBiomeGroup, TagKey<Biome>> BIOME_GROUP_TAGS =
        biomeGroupTags();

    public Gt6StoneLayerFeature() {
        super(StoneLayerConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<StoneLayerConfiguration> context) {
        if (!context.config().settings().enabled()) {
            return false;
        }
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
        // One bridge and one separate candidate selector per feature placement:
        // the gate keeps its legacy feature-RNG ownership while candidate
        // selection intentionally replaces legacy global RNGSUS without
        // allocating or advancing feature RNG for every eligible block.
        java.util.Random featureRandom = new FeatureRandomBridge(context.random());
        RandomSmallGemOres.GateRollSource randomSmallGemGate = featureRandom::nextInt;
        RandomSmallGemOres.CandidateSelector randomSmallGemCandidates =
            new StoneLayerRandomSmallGemSelector(level.getSeed());

        ChunkPos chunk = new ChunkPos(context.origin());
        boolean replaced = false;
        BlockPos.MutableBlockPos target = new BlockPos.MutableBlockPos();
        for (int localX = 0; localX < 16; localX++) {
            for (int localZ = 0; localZ < 16; localZ++) {
                int x = chunk.getMinBlockX() + localX;
                int z = chunk.getMinBlockZ() + localZ;
                StoneLayerIndicatorRocks.ColumnState indicatorRocks =
                    new StoneLayerIndicatorRocks.ColumnState();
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
                StoneLayerWindow.Slot[] window = new StoneLayerWindow.Slot[7];
                for (int k = 0; k < 7; k++) {
                    int index = noise.index(x, minY + k - 3, z, layers.size());
                    window[k] = new StoneLayerWindow.Slot(layers.get(index),
                        initialWindowMaterial(layers, index));
                }
                for (int y = minY; y < level.getMaxBuildHeight(); y++) {
                    target.set(x, y, z);
                    BlockState host = level.getBlockState(target);
                    if (host.is(net.minecraft.world.level.block.Blocks.BEDROCK)) {
                        indicatorRocks.markEligibleHost();
                        rollWindow(layers, noise, window, x, y, z);
                        continue;
                    }
                    if (StoneLayerIndicatorRockPlacement.isSurfaceCandidate(host)) {
                        if (indicatorRocks.trySurface(
                            host.getFluidState().isEmpty(),
                            featureRandom,
                            material -> placeIndicatorRock(
                                level, target, host, material
                            )
                        )) {
                            replaced = true;
                        }
                        rollWindow(layers, noise, window, x, y, z);
                        continue;
                    }
                    // The current legacy tScan[3] owns both fallback stone
                    // replacement and cobble/mossy surface-rock identity.
                    StoneLayerDefinition layer = window[3].layer();
                    MaterialId currentWindowMaterial = window[3].material();
                    Boolean deepslateHost = hostFamily(host);
                    if (deepslateHost == null) {
                        if (host.is(net.minecraft.world.level.block.Blocks.COBBLESTONE)
                            || host.is(net.minecraft.world.level.block.Blocks.MOSSY_COBBLESTONE)) {
                            indicatorRocks.markEligibleHost();
                            indicatorRocks.recordLayerRock(
                                StoneLayerIndicatorRockPlacement.surfaceMaterial(
                                    layer, currentWindowMaterial
                                )
                            );
                            var kind = host.is(net.minecraft.world.level.block.Blocks.MOSSY_COBBLESTONE)
                                ? StoneLayerFallbackTargets.Kind.MOSSY : StoneLayerFallbackTargets.Kind.COBBLE;
                            Block replacement = resolveLayerFallbackBlock(window[3], false, kind);
                            if (replacement != null && replacement != host.getBlock()
                                && level.ensureCanWrite(target)
                                && level.setBlock(target, replacement.defaultBlockState(), Block.UPDATE_CLIENTS)) {
                                replaced = true;
                            }
                        } else if (host.isSolidRender(level, target)) {
                            indicatorRocks.markOpaqueGround(
                                StoneLayerIndicatorRockPlacement.isEligibleOpaqueGround(host)
                            );
                        } else {
                            indicatorRocks.markNonOpaqueBarrier();
                        }
                        rollWindow(layers, noise, window, x, y, z);
                        continue;
                    }
                    indicatorRocks.markEligibleHost();
                    Holder<Biome> biome = level.getBiome(target);
                    // The stratum at the block's own Y (legacy tScan[3] =
                    // L(Y) at processing time) owns both the inline ore
                    // table and the replacement block.
                    boolean deepslateOreSites = usesDeepslateOreSites(
                        deepslateHost, currentWindowMaterial
                    );
                    int blockY = y;
                    StoneLayerBlockOrchestrator.Outcome outcome =
                        StoneLayerBlockOrchestrator.placeWindow(
                            layer,
                            window,
                            x, blockY, z,
                            randomSmallGemGate,
                            randomSmallGemCandidates,
                            () -> StoneLayerOreSelector.selectWindow(
                                deepslateOreSites,
                                window,
                                context.config().settings().inlineSites(layer),
                                blockY,
                                group -> biome.is(BIOME_GROUP_TAGS.get(group)),
                                featureRandom,
                                new StoneLayerOreSelector.OrePlacement() {
                                    @Override
                                    public boolean place(MaterialId material, boolean small) {
                                        return placeOre(level, target, window[3], deepslateHost, material, small);
                                    }

                                    @Override
                                    public boolean place(StoneLayerOreSite site, boolean small) {
                                        if (site.explicitBlock().isPresent()) {
                                            return placeExplicitOre(level, target, site.explicitBlock().get());
                                        }
                                        return place(site.material(), small);
                                    }
                                },
                                context.config().settings()
                            ).map(choice -> {
                                if (choice.generateIndicators()) {
                                    // Modern material ids are already canonical; they
                                    // are the mTargetCrushing identity carried by this
                                    // migration slice.
                                    indicatorRocks.recordIndicatorOre(choice.material());
                                }
                                return true;
                            }).orElse(false),
                            material -> placeOre(
                                level, target, window[3], deepslateHost, material, true
                            ),
                            () -> {
                                indicatorRocks.recordLayerRock(
                                    StoneLayerIndicatorRockPlacement.surfaceMaterial(
                                        layer, currentWindowMaterial
                                    )
                                );
                                return replaceLayerStone(
                                    level, target, host, layer, deepslateHost,
                                    currentWindowMaterial
                                );
                            }
                        );
                    if (outcome.changed()) {
                        replaced = true;
                    }
                    rollWindow(layers, noise, window, x, y, z);
                }
            }
        }
        return replaced;
    }

    private static boolean placeIndicatorRock(
        WorldGenLevel level,
        BlockPos target,
        BlockState expectedSurface,
        MaterialId material
    ) {
        BlockState indicator = Gt6Blocks.STONE_LAYER_INDICATOR_ROCK.get()
            .defaultBlockState();
        if (!level.ensureCanWrite(target)
            || !level.getBlockState(target).equals(expectedSurface)
            || !expectedSurface.getFluidState().isEmpty()
            || !indicator.canSurvive(level, target)) {
            return false;
        }
        return StoneLayerIndicatorRockPlacement.placeInitialized(
            new StoneLayerIndicatorRockPlacement.WorldAccess() {
                @Override
                public BlockState blockState() {
                    return level.getBlockState(target);
                }

                @Override
                public boolean setBlock(BlockState state) {
                    return level.setBlock(target, state, Block.UPDATE_CLIENTS);
                }

                @Override
                public StoneLayerIndicatorRockBlockEntity blockEntity() {
                    return level.getBlockEntity(target)
                        instanceof StoneLayerIndicatorRockBlockEntity indicatorRock
                        ? indicatorRock
                        : null;
                }
            },
            indicator,
            material
        );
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
        StoneLayerWindow.Slot[] window,
        int x,
        int y,
        int z
    ) {
        // Legacy L193-196: after processing tY, tScan[t] = tScan[t+1] and
        // the fresh slot is the layer at (tY-2+6) = tY+4, which is the
        // Y+4 of the *next* block (tY+1).
        System.arraycopy(window, 1, window, 0, 6);
        int candidateY = y + 4;
        int index = noise.index(x, candidateY, z, layers.size());
        window[6] = new StoneLayerWindow.Slot(layers.get(index),
            rollingWindowMaterial(layers, index, candidateY));
    }

    private static boolean placeOre(
        WorldGenLevel level,
        BlockPos target,
        StoneLayerWindow.Slot current,
        boolean deep,
        MaterialId material,
        boolean small
    ) {
        Optional<BlockState> state = StoneLayerOreBlockResolver.resolve(current, deep, material, small);
        if (state.isEmpty()) {
            // Legacy placeBlock failure (missing (stone, material) ore
            // family): fall through to the next site.
            return false;
        }
        return level.ensureCanWrite(target)
            && level.setBlock(target, state.get(), Block.UPDATE_CLIENTS);
    }

    private static boolean placeExplicitOre(WorldGenLevel level, BlockPos target, NamespacedId id) {
        if (!org.gt6modern.core.worldgen.audit.WorldgenAuditPolicy.STONE_LAYER_EXPLICIT_TARGETS.contains(id)) {
            return false;
        }
        Block block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
            ResourceLocation.fromNamespaceAndPath(id.namespace(), id.path()));
        return level.ensureCanWrite(target)
            && level.setBlock(target, block.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private static boolean replaceLayerStone(
        WorldGenLevel level,
        BlockPos target,
        BlockState host,
        StoneLayerDefinition layer,
        boolean deepslateHost,
        MaterialId currentWindowMaterial
    ) {
        Block block = resolveLayerTargetBlock(layer, deepslateHost, currentWindowMaterial);
        return block != null
            && host.getBlock() != block
            && level.ensureCanWrite(target)
            && level.setBlock(target, block.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    /**
     * D095 keeps the host-aware 1.21.1 deepslate-table generalization; D118
     * additionally restores the legacy current-layer {@code mNoDeep}
     * sentinel trigger on ordinary stone-family hosts.
     */
    static boolean usesDeepslateOreSites(
        boolean deepslateHost,
        MaterialId currentWindowMaterial
    ) {
        return deepslateHost || StoneLayerNoDeepSubstitution.isDeepslate(currentWindowMaterial);
    }

    /** Production-used target resolver for ordinary and mNoDeep layers. */
    static Block resolveLayerFallbackBlock(
        org.gt6modern.core.worldgen.StoneLayerWindow.Slot current,
        boolean deep, org.gt6modern.core.worldgen.StoneLayerFallbackTargets.Kind kind
    ) {
        return lookupBlock(org.gt6modern.core.worldgen.StoneLayerFallbackTargets.target(current, deep, kind));
    }

    /** Production-used target resolver for ordinary and mNoDeep layers. */
    static Block resolveLayerTargetBlock(
        StoneLayerDefinition layer,
        boolean deepslateHost,
        MaterialId currentWindowMaterial
    ) {
        if (StoneLayerNoDeepSubstitution.isDeepslate(currentWindowMaterial)) {
            return net.minecraft.world.level.block.Blocks.DEEPSLATE;
        }
        NamespacedId blockId = deepslateHost ? layer.deepslateBlock() : layer.stoneBlock();
        return lookupBlock(blockId);
    }

    static MaterialId initialWindowMaterial(
        java.util.List<StoneLayerDefinition> layers,
        int index
    ) {
        return StoneLayerNoDeepSubstitution.initialMaterial(layers.get(index));
    }

    static MaterialId rollingWindowMaterial(
        java.util.List<StoneLayerDefinition> layers,
        int index,
        int candidateY
    ) {
        return StoneLayerNoDeepSubstitution.rollingMaterial(layers.get(index), candidateY);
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
        if (id.toString().equals("minecraft:stone")) {
            return net.minecraft.world.level.block.Blocks.STONE;
        }
        if (id.toString().equals("minecraft:deepslate")) {
            return net.minecraft.world.level.block.Blocks.DEEPSLATE;
        }
        if (id.toString().equals("minecraft:cobblestone")) {
            return net.minecraft.world.level.block.Blocks.COBBLESTONE;
        }
        if (id.toString().equals("minecraft:mossy_cobblestone")) {
            return net.minecraft.world.level.block.Blocks.MOSSY_COBBLESTONE;
        }
        ResourceLocation location = ResourceLocation.fromNamespaceAndPath(
            id.namespace(), id.path()
        );
        var supplier = Gt6Blocks.stoneLayerBlocks().get(location);
        return supplier == null ? null : supplier.get();
    }

    /** Reusable bridge for the pure selector's legacy {@link java.util.Random} API. */
    private static final class FeatureRandomBridge extends java.util.Random {
        private final RandomSource delegate;

        FeatureRandomBridge(RandomSource delegate) {
            this.delegate = delegate;
        }

        @Override
        public int nextInt(int bound) {
            return delegate.nextInt(bound);
        }

        @Override
        public boolean nextBoolean() {
            return delegate.nextBoolean();
        }
    }
}
