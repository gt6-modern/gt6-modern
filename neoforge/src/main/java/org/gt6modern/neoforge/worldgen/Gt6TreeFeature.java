// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.gt6modern.core.worldgen.DecorBiomeGroup;
import org.gt6modern.core.worldgen.OverworldTrees;
import org.gt6modern.core.worldgen.TreeShapePlanner;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * T127G task 10 (D097): NeoForge adapter for the nine legacy tree
 * registrations (Loader_Worldgen.java L607-L615). The tree bodies are
 * the sapling {@code grow} shapes ported into {@link TreeShapePlanner}.
 *
 * <p>Per species the contact gate is the legacy
 * {@code BlocksGT.plantableTrees.contains(contact)} (grass/dirt, CS.java
 * L1693) with {@code WD.easyRep} above; the sky-ray targeting, the
 * amount/probability rolls and the tree-placeable rule
 * ({@code canPlaceTree}: air or replaceable, BlockBaseSapling L138-L140)
 * follow the legacy {@code WorldgenOnSurface}/{@code placeTree}
 * semantics. The coconut exclusion ladder (mountains/frozen/taiga/swamp/
 * woods at the position biome, D097) and the rainbowood 1/8192 fallback
 * roll are carried over. P12-G06 injects the existing rubber tree-hole
 * identity through the same placement selector as player-grown saplings.
 * The existing bluespruce dirt-to-coarse conversion remains unchanged.</p>
 */
public final class Gt6TreeFeature extends Feature<NoneFeatureConfiguration> {
    public Gt6TreeFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        if (level.getLevel().dimension() != Level.OVERWORLD) {
            return false;
        }
        ChunkPos chunk = new ChunkPos(context.origin());
        boolean[] result = {false};
        for (OverworldTrees.Species species : OverworldTrees.SPECIES) {
            Integer amount = speciesAmount(level, species, chunk, context.random());
            if (amount == null || amount <= 0) {
                continue;
            }
            OnSurfaceTargetScan.scan(
                level, chunk, context.random(), amount, species.probability(),
                (pos, state) -> {
                    if (tryGrow(level, species, pos, state, context.random())) {
                        result[0] = true;
                    }
                }
            );
        }
        return result[0];
    }

    /**
     * The species chunk gate: the biome-group membership at the chunk
     * center plus the coconut exclusion ladder and the rainbowood
     * 1/8192 fallback.
     */
    private static Integer speciesAmount(
        WorldGenLevel level, OverworldTrees.Species species, ChunkPos chunk,
        net.minecraft.util.RandomSource random
    ) {
        var biome = level.getBiome(
            new BlockPos(chunk.getMiddleBlockX(), level.getSeaLevel(),
                chunk.getMiddleBlockZ())
        );
        switch (species) {
            case COCONUT -> {
                boolean beach = biome.is(DecorBiomeTags.of(DecorBiomeGroup.BEACH));
                if (!beach) {
                    return 0;
                }
                if (biome.is(DecorBiomeTags.of(DecorBiomeGroup.MOUNTAINS))
                    || biome.is(DecorBiomeTags.of(DecorBiomeGroup.FROZEN))
                    || biome.is(DecorBiomeTags.of(DecorBiomeGroup.TAIGA))
                    || biome.is(DecorBiomeTags.of(DecorBiomeGroup.SWAMP))
                    || biome.is(DecorBiomeTags.of(DecorBiomeGroup.WOODS))) {
                    return 0;
                }
                return species.amount();
            }
            case RAINBOWOOD -> {
                if (biome.is(DecorBiomeTags.of(DecorBiomeGroup.RAINBOWOOD))) {
                    return species.amount();
                }
                return random.nextInt(8192) == 0 ? species.amount() : 0;
            }
            default -> {
                return biome.is(DecorBiomeTags.of(species.biomeGroup()))
                    ? species.amount() : 0;
            }
        }
    }

    private boolean tryGrow(
        WorldGenLevel level, OverworldTrees.Species species,
        BlockPos pos, BlockState state, net.minecraft.util.RandomSource randomSource
    ) {
        // WorldgenTree*.tryPlaceStuff: plantableTrees contact + easyRep
        // above; legacy grow(aWorld, aX, aY+1, aZ) puts the tree base at
        // the sapling cell above the contact (the grass stays).
        if (!state.is(Blocks.GRASS_BLOCK) && !state.is(Blocks.DIRT)) {
            return false;
        }
        BlockPos base = pos.above();
        if (!isReplaceableForTree(level, base)) {
            return false;
        }
        Block logBlock = Gt6Blocks.decorBlock(species.logBlock());
        Block leavesBlock = Gt6Blocks.decorBlock(species.leavesBlock());
        if (logBlock == null || leavesBlock == null) {
            return false;
        }
        // getMaxHeight: count clear cells above the base (checking
        // base+1 .. base+max-1), capped at the species maximum.
        int maxCap = switch (species) {
            case RUBBER -> 9;
            case MAPLE -> 11;
            case WILLOW -> 7;
            case BLUEMAHOE -> 5;
            case HAZEL -> 4;
            case CINNAMON -> 8;
            case COCONUT -> 12;
            case RAINBOWOOD -> 9;
            case BLUESPRUCE -> 16;
        };
        int available = 0;
        while (available < maxCap) {
            BlockPos above = base.above(available + 1);
            if (above.getY() >= level.getMaxBuildHeight()
                || !isReplaceableForTreeAt(level, above)) {
                break;
            }
            available++;
        }
        Random random = new Random(randomSource.nextLong());
        TreeShapePlanner.TreePlan plan =
            TreeShapePlanner.plan(species, available, random);
        if (plan == null) {
            return false;
        }
        // The legacy pre-growth canPlaceTree sweeps.
        for (var precondition : plan.preconditions()) {
            BlockPos target = base.offset(precondition.dx(), precondition.dy(), precondition.dz());
            if (!isReplaceableForTreeAt(level, target)) {
                return false;
            }
        }
        boolean placed = false;
        var hole = species == OverworldTrees.Species.RUBBER
            ? org.gt6modern.neoforge.block.TreeHolePlacement.choose(level.getLevel(), base, plan, randomSource) : null;
        for (var placement : plan.placements()) {
            BlockPos target = base.offset(placement.dx(), placement.dy(), placement.dz());
            if (!isReplaceableForTreeAt(level, target) || !level.ensureCanWrite(target)) {
                continue;
            }
            BlockState stateToPlace = placement.kind() == TreeShapePlanner.Kind.LOG
                ? logBlock.defaultBlockState().setValue(
                    RotatedPillarBlock.AXIS, Direction.Axis.Y)
                : ((org.gt6modern.neoforge.block.Gt6LeavesBlock) leavesBlock).generatedState();
            if (hole != null && placement.kind() == TreeShapePlanner.Kind.LOG
                    && placement.dx() == 0 && placement.dz() == 0 && placement.dy() == hole.dy()) {
                stateToPlace = hole.state();
            }
            level.setBlock(target, stateToPlace, Block.UPDATE_CLIENTS);
            placed = true;
        }
        // The bluespruce podzol skirt: the first non-air cell within four
        // below the base of the proposed columns turns dirt/grass into
        // coarse dirt (CD L82-L88).
        if (species == OverworldTrees.Species.BLUESPRUCE) {
            for (var conversion : plan.dirtConversions()) {
                for (int k = 0; k <= 3; k++) {
                    BlockPos target = base.below(k).offset(conversion.dx(), 0, conversion.dz());
                    BlockState below = level.getBlockState(target);
                    if (below.isAir()) {
                        continue;
                    }
                    if (below.is(Blocks.DIRT) || below.is(Blocks.GRASS_BLOCK)) {
                        if (level.ensureCanWrite(target)) {
                            level.setBlock(
                                target, Blocks.COARSE_DIRT.defaultBlockState(),
                                Block.UPDATE_CLIENTS
                            );
                        }
                    }
                    break;
                }
            }
        }
        return placed;
    }

    /** Legacy easyRep: air or replaceable (the sapling cell). */
    private static boolean isReplaceableForTree(WorldGenLevel level, BlockPos pos) {
        return isReplaceableForTreeAt(level, pos);
    }

    /**
     * Legacy canPlaceTree (BlockBaseSapling L138-L140): air, the
     * replaceable plants (tall grass/snow layer/leaves qualify through
     * {@code canBeReplacedByLeaves} in 1.7; the modern rule is
     * {@code isAir || canBeReplaced}).
     */
    private static boolean isReplaceableForTreeAt(WorldGenLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.canBeReplaced() || state.is(net.minecraft.tags.BlockTags.LEAVES)
            || state.getBlock() instanceof org.gt6modern.neoforge.block.Gt6LeavesBlock;
    }
}
