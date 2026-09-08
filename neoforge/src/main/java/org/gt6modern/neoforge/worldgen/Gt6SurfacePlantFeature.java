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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.gt6modern.core.worldgen.DecorBiomeGroup;
import org.gt6modern.core.worldgen.OverworldSurfacePlants;
import org.gt6modern.neoforge.block.GlowtusBlock;
import org.gt6modern.neoforge.block.BushBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * T127G task 10 (D097): NeoForge adapter for the three legacy surface
 * plant registrations (Loader_Worldgen.java L630-L633).
 *
 * <ul>
 * <li>sticks - the biome multiplier ladder
 *      ({@link OverworldSurfacePlants#sticksMultiplier}); grass/dirt
 *      contact (legacy Material.grass/ground); one sticks block above
 *      (the MTE 32756 stand-in, dropping the vanilla stick).</li>
 * <li>glowtus - jungle-gated; water contact with air above; the flower
 *      lands one above the water with a random 0-15 variant (the legacy
 *      16 metas).</li>
 * <li>bush - not-frozen and plains/woods; the core above a greens
 *      contact (grass converts to dirt, legacy L75) plus the random
 *      4-direction spread and the side blocks (L65-L83); the berry is
 *      selected from String and the eight owned BushesGT berry registrations;
 *      each cluster shares its selected identity and starts mature.</li>
 * </ul>
 */
public final class Gt6SurfacePlantFeature extends Feature<NoneFeatureConfiguration> {
    public Gt6SurfacePlantFeature() {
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
        for (OverworldSurfacePlants.Kind plant : OverworldSurfacePlants.PLANTS) {
            Integer amount = plantAmount(level, plant, chunk, context.random());
            if (amount == null || amount <= 0) {
                continue;
            }
            OnSurfaceTargetScan.scan(
                level, chunk, context.random(), amount, plant.probability(),
                (pos, state) -> {
                    if (tryPlace(level, plant, pos, state, context.random())) {
                        result[0] = true;
                    }
                }
            );
        }
        return result[0];
    }

    private static Integer plantAmount(
        WorldGenLevel level, OverworldSurfacePlants.Kind plant, ChunkPos chunk,
        net.minecraft.util.RandomSource random
    ) {
        var biome = level.getBiome(
            new BlockPos(chunk.getMiddleBlockX(), level.getSeaLevel(),
                chunk.getMiddleBlockZ())
        );
        return switch (plant) {
            case STICKS -> plant.amount() * OverworldSurfacePlants.sticksMultiplier(
                biome.is(DecorBiomeTags.of(DecorBiomeGroup.WOODS))
                    || biome.is(DecorBiomeTags.of(DecorBiomeGroup.SWAMP)),
                biome.is(DecorBiomeTags.of(DecorBiomeGroup.RIVER))
                    || biome.is(DecorBiomeTags.of(DecorBiomeGroup.PLAINS))
                    || biome.is(DecorBiomeTags.of(DecorBiomeGroup.SAVANNA)),
                biome.is(DecorBiomeTags.of(DecorBiomeGroup.TAIGA))
                    || biome.is(DecorBiomeTags.of(DecorBiomeGroup.MESA))
            );
            case GLOWTUS -> biome.is(DecorBiomeTags.of(DecorBiomeGroup.JUNGLE))
                ? plant.amount() : 0;
            case BUSH -> biome.is(DecorBiomeTags.of(DecorBiomeGroup.PLAINS))
                || biome.is(DecorBiomeTags.of(DecorBiomeGroup.WOODS))
                ? plant.amount() : 0;
        };
    }

    private boolean tryPlace(
        WorldGenLevel level, OverworldSurfacePlants.Kind plant,
        BlockPos pos, BlockState state, net.minecraft.util.RandomSource randomSource
    ) {
        return switch (plant) {
            case STICKS -> placeSticks(level, pos, state);
            case GLOWTUS -> placeGlowtus(level, pos, state, randomSource);
            case BUSH -> placeBush(level, pos, state, randomSource);
        };
    }

    private boolean placeSticks(WorldGenLevel level, BlockPos pos, BlockState state) {
        // WorldgenSticks L57-L61: Material.grass or Material.ground
        // contact with the cell above replaceable.
        if (!state.is(Blocks.GRASS_BLOCK) && !state.is(Blocks.DIRT)) {
            return false;
        }
        BlockPos target = pos.above();
        if (!level.getBlockState(target).canBeReplaced() || !level.ensureCanWrite(target)) {
            return false;
        }
        Block sticks = Gt6Blocks.decorBlock(OverworldSurfacePlants.Kind.STICKS.blockId());
        if (sticks == null) {
            return false;
        }
        // WorldGenRegion writes proto-chunks without Block.onPlace; persist the source geometry here.
        level.setBlock(target, ((org.gt6modern.neoforge.block.SurfaceStickBlock) sticks).stateAt(target), Block.UPDATE_CLIENTS);
        return true;
    }

    private boolean placeGlowtus(
        WorldGenLevel level, BlockPos pos, BlockState state,
        net.minecraft.util.RandomSource randomSource
    ) {
        // WorldgenGlowtus L57-L58: water contact, air above, the flower
        // one above the water with meta = rnd(16).
        if (!state.getFluidState().is(net.minecraft.tags.FluidTags.WATER)) {
            return false;
        }
        BlockPos target = pos.above();
        if (!level.getBlockState(target).isAir() || !level.ensureCanWrite(target)) {
            return false;
        }
        Block glowtus = Gt6Blocks.decorBlock(
            OverworldSurfacePlants.Kind.GLOWTUS.blockId()
        );
        if (glowtus == null) {
            return false;
        }
        level.setBlock(
            target,
            glowtus.defaultBlockState().setValue(
                GlowtusBlock.VARIANT, randomSource.nextInt(16)
            ),
            Block.UPDATE_CLIENTS
        );
        return true;
    }

    private boolean placeBush(
        WorldGenLevel level, BlockPos pos, BlockState state,
        net.minecraft.util.RandomSource randomSource
    ) {
        // WorldgenBushes L59-L83: greens contact, grass converts to dirt.
        if (!state.is(Blocks.GRASS_BLOCK) && !state.is(Blocks.DIRT)
            && !state.is(Blocks.FARMLAND)) {
            return false;
        }
        Block bush = Gt6Blocks.decorBlock(OverworldSurfacePlants.Kind.BUSH.blockId());
        if (bush == null) {
            return false;
        }
        Random random = new Random(randomSource.nextLong());
        var berry = org.gt6modern.neoforge.block.BushBerry.valueOf(
            org.gt6modern.core.worldgen.BushBerryCatalog.at(level.getSeed(), pos.getX(), pos.getZ())
                .id().toUpperCase(java.util.Locale.ROOT));
        if (!placeBushCore(level, pos, bush, berry)) {
            return false;
        }
        // The random 4-direction spread (each 50%, cardinal order), each
        // successful cardinal placing its own side blocks.
        for (Direction direction : new Direction[] {
            Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH
        }) {
            if (random.nextBoolean()
                && placeBushCore(level, pos.relative(direction), bush, berry)) {
                placeBushSides(level, pos.relative(direction), bush);
            }
        }
        placeBushSides(level, pos, bush);
        return true;
    }

    /**
     * Legacy placeBushCore (L74-L77): greens ground, replaceable above,
     * grass becomes dirt; the bush block lands above (the MTE 32759
     * stand-in).
     */
    boolean placeBushCore(WorldGenLevel level, BlockPos ground, Block bush) {
        return placeBushCore(level, ground, bush, org.gt6modern.neoforge.block.BushBerry.valueOf(
            org.gt6modern.core.worldgen.BushBerryCatalog.at(level.getSeed(), ground.getX(), ground.getZ())
                .id().toUpperCase(java.util.Locale.ROOT)));
    }

    private boolean placeBushCore(WorldGenLevel level, BlockPos ground, Block bush,
            org.gt6modern.neoforge.block.BushBerry berry) {
        BlockState soil = level.getBlockState(ground);
        if (!soil.is(Blocks.GRASS_BLOCK) && !soil.is(Blocks.DIRT)
            && !soil.is(Blocks.FARMLAND)) {
            return false;
        }
        BlockPos target = ground.above();
        if (!level.getBlockState(target).canBeReplaced() || !level.ensureCanWrite(target)) {
            return false;
        }
        if (soil.is(Blocks.GRASS_BLOCK) && level.ensureCanWrite(ground)) {
            level.setBlock(ground, Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        level.setBlock(
            target,
            matureBushState(bush).setValue(BushBlock.BERRY, berry),
            Block.UPDATE_CLIENTS
        );
        return true;
    }

    /**
     * Legacy placeBushSides (L79-L86): the four cardinal cells beside the
     * bush and the cell above it (all replace-gated, never failing).
     */
    private void placeBushSides(WorldGenLevel level, BlockPos ground, Block bush) {
        BlockPos core = ground.above();
        BlockState parent = level.getBlockState(core);
        for (Direction direction : new Direction[] {Direction.EAST, Direction.WEST,
                Direction.SOUTH, Direction.NORTH, Direction.UP}) {
            BlockPos side = core.relative(direction);
            if (level.getBlockState(side).canBeReplaced() && level.ensureCanWrite(side)) {
                level.setBlock(
                    side,
                    ((BushBlock) bush).attachedState(direction.getOpposite(), 3)
                        .setValue(BushBlock.BERRY, parent.getValue(BushBlock.BERRY)),
                    Block.UPDATE_CLIENTS
                );
            }
        }
    }

    static BlockState matureBushState(Block bush) {
        if (!(bush instanceof BushBlock berryBush)) {
            throw new IllegalArgumentException("Surface bush must use BushBlock");
        }
        return berryBush.matureState();
    }
}
