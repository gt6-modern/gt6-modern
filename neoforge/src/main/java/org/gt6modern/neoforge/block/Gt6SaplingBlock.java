// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import com.mojang.serialization.MapCodec;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.gt6modern.core.worldgen.OverworldTrees;
import org.gt6modern.core.worldgen.TreeGrowthCycle;
import org.gt6modern.core.worldgen.TreeShapePlanner;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * One dedicated modern identity for one legacy GT6 sapling meta.
 *
 * <p>Legacy metadata bit 3 is represented by {@link #STAGE}. Random ticks
 * and bonemeal can only enter the authoritative mutation path through a
 * {@link ServerLevel}. Before a mature sapling is consumed, the complete
 * planned tree is checked; an obstruction therefore leaves the sapling and
 * surrounding world unchanged instead of producing a partial tree.</p>
 */
public final class Gt6SaplingBlock extends BushBlock implements BonemealableBlock {
    public static final IntegerProperty STAGE = BlockStateProperties.STAGE;
    private static final VoxelShape SHAPE = Block.box(1.6, 0.0, 1.6, 14.4, 12.8, 14.4);

    private final OverworldTrees.Species species;
    private final MapCodec<Gt6SaplingBlock> codec;

    public Gt6SaplingBlock(
        OverworldTrees.Species species,
        BlockBehaviour.Properties properties
    ) {
        super(properties);
        this.species = java.util.Objects.requireNonNull(species, "species");
        this.codec = MapCodec.unit(this);
        registerDefaultState(stateDefinition.any().setValue(STAGE, TreeGrowthCycle.NEW_STAGE));
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return codec;
    }

    public OverworldTrees.Species species() {
        return species;
    }

    @Override
    protected VoxelShape getShape(
        BlockState state,
        BlockGetter level,
        BlockPos pos,
        CollisionContext context
    ) {
        return SHAPE;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        // BlockTreeSaplingAB L71-L76: coconut additionally accepts the
        // vanilla sand block (both its 1.7 metadata variants).
        return super.mayPlaceOn(state, level, pos)
            || species == OverworldTrees.Species.COCONUT && state.is(BlockTags.SAND);
    }

    @Override
    protected void randomTick(
        BlockState state,
        ServerLevel level,
        BlockPos pos,
        RandomSource random
    ) {
        if (!level.isAreaLoaded(pos, 1)) {
            return;
        }
        // BlockBaseSapling L100-L103: keep the short-circuit RNG order.
        int light = level.getMaxLocalRawBrightness(pos.above());
        if (light < TreeGrowthCycle.REQUIRED_LIGHT) {
            return;
        }
        int roll = random.nextInt(TreeGrowthCycle.RANDOM_TICK_DIVISOR);
        if (TreeGrowthCycle.acceptsRandomTick(light, roll)) {
            advanceTree(level, pos, state, random);
        }
    }

    /** Applies one accepted server-side growth trigger. */
    public boolean advanceTree(
        ServerLevel level,
        BlockPos pos,
        BlockState state,
        RandomSource random
    ) {
        BlockState liveState = level.getBlockState(pos);
        if (!liveState.is(this) || !liveState.equals(state)) {
            return false;
        }
        return switch (TreeGrowthCycle.actionForStage(liveState.getValue(STAGE))) {
            case ADVANCE_STAGE -> level.setBlock(
                pos,
                liveState.setValue(STAGE, TreeGrowthCycle.MATURE_STAGE),
                Block.UPDATE_CLIENTS
            );
            case GROW_TREE -> growTree(level, pos, random);
        };
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public boolean isBonemealSuccess(
        Level level,
        RandomSource random,
        BlockPos pos,
        BlockState state
    ) {
        return TreeGrowthCycle.acceptsBonemeal(random.nextFloat());
    }

    @Override
    public void performBonemeal(
        ServerLevel level,
        RandomSource random,
        BlockPos pos,
        BlockState state
    ) {
        advanceTree(level, pos, state, random);
    }

    @Override
    protected void createBlockStateDefinition(
        StateDefinition.Builder<Block, BlockState> builder
    ) {
        builder.add(STAGE);
    }

    private boolean growTree(ServerLevel level, BlockPos base, RandomSource randomSource) {
        int availableHeight = availableHeight(level, base, maximumHeight(species));
        TreeShapePlanner.TreePlan plan = TreeShapePlanner.plan(
            species,
            availableHeight,
            directRandom(randomSource)
        );
        if (plan == null) {
            return false;
        }
        Block log = Gt6Blocks.decorBlock(species.logBlock());
        Block leaves = Gt6Blocks.decorBlock(species.leavesBlock());
        if (log == null || leaves == null) {
            return false;
        }

        // The legacy ring checks remain explicit, then the modern interaction
        // preflights every output cell so an obstruction cannot consume the
        // sapling and leave a partial tree.
        for (TreeShapePlanner.Precondition precondition : plan.preconditions()) {
            BlockPos target = base.offset(
                precondition.dx(), precondition.dy(), precondition.dz()
            );
            if (!isWritableTreeCell(level, base, target)) {
                return false;
            }
        }
        for (TreeShapePlanner.Placement placement : plan.placements()) {
            BlockPos target = base.offset(placement.dx(), placement.dy(), placement.dz());
            if (!isWritableTreeCell(level, base, target)) {
                return false;
            }
        }

        TreeHolePlacement.Hole hole = species == OverworldTrees.Species.RUBBER
            ? TreeHolePlacement.choose(level, base, plan, randomSource) : null;
        for (TreeShapePlanner.Placement placement : plan.placements()) {
            BlockPos target = base.offset(placement.dx(), placement.dy(), placement.dz());
            BlockState output = placement.kind() == TreeShapePlanner.Kind.LOG
                ? log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y)
                : ((Gt6LeavesBlock) leaves).generatedState();
            if (hole != null && placement.kind() == TreeShapePlanner.Kind.LOG
                    && placement.dx() == 0 && placement.dz() == 0 && placement.dy() == hole.dy()) {
                output = hole.state();
            }
            level.setBlock(target, output, Block.UPDATE_ALL);
        }
        applyBlueSpruceDirtConversions(level, base, plan);
        return true;
    }

    private boolean isWritableTreeCell(ServerLevel level, BlockPos base, BlockPos target) {
        if (!level.isInWorldBounds(target)) {
            return false;
        }
        BlockState current = level.getBlockState(target);
        return current.is(this)
            || current.is(BlockTags.LEAVES)
            || isGt6TreeLeaves(current)
            || current.canBeReplaced();
    }

    private int availableHeight(ServerLevel level, BlockPos base, int maximumHeight) {
        // BlockBaseSapling.getMaxHeight L117-L121 checks base+1 through
        // base+(max-1), returning max when all are clear.
        for (int dy = 1; dy < maximumHeight; dy++) {
            BlockPos target = base.above(dy);
            if (!isWritableTreeCell(level, base, target)) {
                return dy - 1;
            }
        }
        return maximumHeight;
    }

    private static boolean isGt6TreeLeaves(BlockState state) {
        for (OverworldTrees.Species treeSpecies : OverworldTrees.SPECIES) {
            Block treeLeaves = Gt6Blocks.decorBlock(treeSpecies.leavesBlock());
            if (treeLeaves != null && state.is(treeLeaves)) {
                return true;
            }
        }
        return false;
    }

    private static int maximumHeight(OverworldTrees.Species species) {
        return switch (species) {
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
    }

    private static Random directRandom(RandomSource source) {
        return new Random(0L) {
            @Override
            public int nextInt(int bound) {
                return source.nextInt(bound);
            }
        };
    }

    private static void applyBlueSpruceDirtConversions(
        ServerLevel level,
        BlockPos base,
        TreeShapePlanner.TreePlan plan
    ) {
        for (TreeShapePlanner.DirtConversion conversion : plan.dirtConversions()) {
            for (int below = 0; below <= 3; below++) {
                BlockPos target = base.below(below).offset(
                    conversion.dx(), 0, conversion.dz()
                );
                BlockState current = level.getBlockState(target);
                if (current.isAir()) {
                    continue;
                }
                if (current.is(Blocks.DIRT) || current.is(Blocks.GRASS_BLOCK)) {
                    level.setBlock(target, Blocks.COARSE_DIRT.defaultBlockState(), Block.UPDATE_ALL);
                }
                break;
            }
        }
    }
}
