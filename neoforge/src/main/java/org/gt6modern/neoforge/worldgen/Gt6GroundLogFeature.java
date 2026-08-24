// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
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
// (no placeholder imports)
import org.gt6modern.core.worldgen.GroundLogShape;
import org.gt6modern.core.worldgen.OverworldGroundLogs;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * T127G task 10 (D097): NeoForge adapter for the four legacy ground-log
 * registrations (Loader_Worldgen.java L603-L606).
 *
 * <p>Per variant the legacy contact gates are: dry - grass/dirt/farmland
 * or sand, with air above; rotten - a water contact shifts the base down
 * one (the surface ladder) or the greens gate with air above; mossy -
 * grass/dirt or sand with air above (plus the three mushroom rolls of
 * the horizontal cases); frozen - grass/dirt/farmland or the snow block
 * with a snow layer above. The formations come from the pure
 * {@link GroundLogShape} planner; the log blocks are
 * {@code RotatedPillarBlock}s oriented per the axis case.</p>
 */
public final class Gt6GroundLogFeature extends Feature<NoneFeatureConfiguration> {
    public Gt6GroundLogFeature() {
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
        for (OverworldGroundLogs.Variant variant : OverworldGroundLogs.VARIANTS) {
            OnSurfaceTargetScan.scan(
                level, chunk, context.random(),
                variant.amount(), variant.probability(),
                (pos, state) -> {
                    if (tryPlace(level, variant, pos, state, context.random())) {
                        result[0] = true;
                    }
                }
            );
        }
        return result[0];
    }

    private boolean tryPlace(
        WorldGenLevel level, OverworldGroundLogs.Variant variant,
        BlockPos pos, BlockState state, net.minecraft.util.RandomSource randomSource
    ) {
        // Legacy checkForMajorWorldgen yield: empty set (D097).
        var biome = level.getBiome(pos);
        if (!variantGroupsOk(variant, biome)) {
            return false;
        }
        Block logBlock = Gt6Blocks.decorBlock(variant.blockId());
        if (logBlock == null) {
            return false;
        }
        int baseY = pos.getY();
        boolean waterContact = !state.getFluidState().isEmpty()
            && state.getFluidState().is(net.minecraft.tags.FluidTags.WATER);
        if (variant == OverworldGroundLogs.Variant.ROTTEN) {
            if (waterContact) {
                baseY = pos.getY() - 1;
            } else {
                if (!isGreen(state) || !level.getBlockState(pos.above()).isAir()) {
                    return false;
                }
            }
        } else {
            if (waterContact) {
                return false;
            }
            boolean airAbove = level.getBlockState(pos.above()).isAir();
            switch (variant) {
                case DRY, MOSSY -> {
                    boolean greensOrSand = variant == OverworldGroundLogs.Variant.DRY
                        ? isGreen(state) || state.is(Blocks.SAND)
                        : isTreeSoil(state) || state.is(Blocks.SAND);
                    if (!greensOrSand || !airAbove) {
                        return false;
                    }
                }
                case FROZEN -> {
                    if ((!isGreen(state) && !state.is(Blocks.SNOW_BLOCK))
                        || !level.getBlockState(pos.above()).is(Blocks.SNOW)) {
                        return false;
                    }
                }
                default -> {
                    return false;
                }
            }
        }
        Random random = new Random(randomSource.nextLong());
        var formation = GroundLogShape.plan(
            variant, random, baseY, level.getSeaLevel()
        );
        boolean placed = false;
        for (var log : formation.logs()) {
            BlockPos target = pos.offset(log.dx(), log.dy() - (pos.getY() - baseY), log.dz());
            if (!level.ensureCanWrite(target)) {
                continue;
            }
            level.setBlock(
                target,
                logBlock.defaultBlockState().setValue(
                    RotatedPillarBlock.AXIS,
                    log.axis() == GroundLogShape.Axis.X ? Direction.Axis.X
                        : log.axis() == GroundLogShape.Axis.Z ? Direction.Axis.Z
                        : Direction.Axis.Y
                ),
                Block.UPDATE_CLIENTS
            );
            placed = true;
        }
        for (var mushroom : formation.mushrooms()) {
            BlockPos target = pos.offset(
                mushroom.dx(), mushroom.dy() - (pos.getY() - baseY), mushroom.dz()
            );
            if (!level.ensureCanWrite(target) || !level.getBlockState(target).isAir()) {
                continue;
            }
            // Legacy setMushroom: nextInt(2) 0 -> red, 1 -> brown
            // (the Harvestcraft third branch is mod-sliced, D097).
            Block mushroomBlock = random.nextInt(2) == 0
                ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM;
            level.setBlock(target, mushroomBlock.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return placed;
    }

    /** Legacy plantableGreens: grass, dirt, farmland (CS.java L1692). */
    private static boolean isGreen(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT)
            || state.is(Blocks.FARMLAND);
    }

    /** Legacy plantableTrees: grass, dirt (CS.java L1693). */
    private static boolean isTreeSoil(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT);
    }

    private static boolean variantGroupsOk(
        OverworldGroundLogs.Variant variant, net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome
    ) {
        return switch (variant) {
            case DRY -> biome.is(DecorBiomeTags.of(DecorBiomeGroup.PLAINS))
                || biome.is(DecorBiomeTags.of(DecorBiomeGroup.WOODS))
                || biome.is(DecorBiomeTags.of(DecorBiomeGroup.SAVANNA))
                || biome.is(DecorBiomeTags.of(DecorBiomeGroup.DESERT))
                || biome.is(DecorBiomeTags.of(DecorBiomeGroup.MESA));
            case ROTTEN -> biome.is(DecorBiomeTags.of(DecorBiomeGroup.SWAMP))
                || biome.is(DecorBiomeTags.of(DecorBiomeGroup.JUNGLE));
            case MOSSY -> biome.is(DecorBiomeTags.of(DecorBiomeGroup.PLAINS))
                || biome.is(DecorBiomeTags.of(DecorBiomeGroup.WOODS))
                || biome.is(DecorBiomeTags.of(DecorBiomeGroup.SWAMP));
            case FROZEN -> biome.is(DecorBiomeTags.of(DecorBiomeGroup.FROZEN));
        };
    }
}
