// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.worldgen.OverworldTrees;
import org.gt6modern.core.worldgen.TreeGrowthCycle;
import org.gt6modern.neoforge.block.Gt6SaplingBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Real ServerLevel mutation tests for the registered tree-sapling interaction. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class TreeSaplingGameTests {
    private static final String EMPTY_TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos SAPLING = new BlockPos(3, 2, 3);
    private static final Method RANDOM_TICK = randomTickMethod();

    @GameTest(template = EMPTY_TEMPLATE)
    public void everyOwnedSpeciesStillGrowsItsOwnLogsLeavesAndOnlyRubberInjectsAHole(GameTestHelper helper) {
        BlockPos base = new BlockPos(7, 2, 7);
        for (var species : OverworldTrees.SPECIES) {
            for (int x = -6; x <= 6; x++) for (int y = 0; y <= 20; y++) for (int z = -6; z <= 6; z++) helper.setBlock(base.offset(x, y, z), Blocks.AIR);
            helper.setBlock(base.below(), Blocks.DIRT);
            var sapling = sapling(species); helper.setBlock(base, sapling);
            var random = RandomSource.create(6);
            for (int n = 0; n < 2; n++) if (!sapling.advanceTree(helper.getLevel(), helper.absolutePos(base), helper.getBlockState(base), random)) {
                throw new GameTestAssertException("owned species growth regressed: " + species + " trigger=" + n);
            }
            helper.assertBlockPresent(Gt6Blocks.decorBlock(species.logBlock()), base);
            int leaves = 0; int holes = 0;
            for (int x = -6; x <= 6; x++) for (int y = 0; y <= 20; y++) for (int z = -6; z <= 6; z++) {
                var pos = helper.absolutePos(base.offset(x, y, z)); var state = helper.getLevel().getBlockState(pos);
                if (state.is(Gt6Blocks.decorBlock(species.leavesBlock()))) {
                    if (state.getValue(org.gt6modern.neoforge.block.Gt6LeavesBlock.PERSISTENT)) throw new GameTestAssertException("grown leaves incorrectly persistent: " + species);
                    leaves++;
                }
                if (helper.getLevel().getBlockEntity(pos) instanceof org.gt6modern.neoforge.block.TreeHoleBlockEntity) holes++;
            }
            if (leaves == 0 || holes != (species == OverworldTrees.Species.RUBBER ? 1 : 0)) {
                throw new GameTestAssertException("species outputs incomplete or spontaneous drilled hole: " + species + " leaves=" + leaves + " holes=" + holes);
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void acceptedTriggersStageThenConsumeSaplingIntoRegisteredHazelOutputs(
        GameTestHelper helper
    ) {
        Gt6SaplingBlock sapling = sapling(OverworldTrees.Species.HAZEL);
        helper.setBlock(SAPLING.below(), Blocks.DIRT);
        helper.setBlock(SAPLING, sapling);
        BlockPos absolute = helper.absolutePos(SAPLING);

        if (!sapling.advanceTree(
                helper.getLevel(), absolute, helper.getBlockState(SAPLING),
                RandomSource.create(6L)
            )) {
            throw new GameTestAssertException("first accepted trigger did not mature sapling");
        }
        if (!helper.getBlockState(SAPLING).is(sapling)
            || helper.getBlockState(SAPLING).getValue(Gt6SaplingBlock.STAGE)
                != TreeGrowthCycle.MATURE_STAGE) {
            throw new GameTestAssertException("sapling did not retain its registered mature state");
        }
        if (!sapling.advanceTree(
                helper.getLevel(), absolute, helper.getBlockState(SAPLING),
                RandomSource.create(6L)
            )) {
            throw new GameTestAssertException("mature sapling rejected an unobstructed tree");
        }

        Block log = Gt6Blocks.decorBlock(OverworldTrees.Species.HAZEL.logBlock());
        Block leaves = Gt6Blocks.decorBlock(OverworldTrees.Species.HAZEL.leavesBlock());
        helper.assertBlockPresent(log, SAPLING);
        helper.assertBlockPresent(log, SAPLING.above(2));
        helper.assertBlockPresent(leaves, SAPLING.above(4));
        helper.assertBlockNotPresent(sapling, SAPLING);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void canopyObstructionPreservesMatureSaplingAndPlacesNoTreeOutput(
        GameTestHelper helper
    ) {
        Gt6SaplingBlock sapling = sapling(OverworldTrees.Species.HAZEL);
        helper.setBlock(SAPLING.below(), Blocks.DIRT);
        helper.getLevel().setBlock(
            helper.absolutePos(SAPLING),
            sapling.defaultBlockState().setValue(
                Gt6SaplingBlock.STAGE, TreeGrowthCycle.MATURE_STAGE
            ),
            Block.UPDATE_ALL
        );
        BlockPos obstruction = SAPLING.offset(1, 4, 0);
        helper.setBlock(obstruction, Blocks.STONE);

        boolean grew = sapling.advanceTree(
            helper.getLevel(), helper.absolutePos(SAPLING),
            helper.getBlockState(SAPLING), RandomSource.create(6L)
        );
        if (grew) {
            throw new GameTestAssertException("obstructed tree reported a successful commit");
        }
        if (!helper.getBlockState(SAPLING).is(sapling)
            || helper.getBlockState(SAPLING).getValue(Gt6SaplingBlock.STAGE)
                != TreeGrowthCycle.MATURE_STAGE) {
            throw new GameTestAssertException("obstruction consumed or reset the mature sapling");
        }
        helper.assertBlockPresent(Blocks.STONE, obstruction);

        Block log = Gt6Blocks.decorBlock(OverworldTrees.Species.HAZEL.logBlock());
        Block leaves = Gt6Blocks.decorBlock(OverworldTrees.Species.HAZEL.leavesBlock());
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = 0; dy <= 4; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    var state = helper.getBlockState(SAPLING.offset(dx, dy, dz));
                    if (state.is(log) || state.is(leaves)) {
                        throw new GameTestAssertException(
                            "obstructed growth leaked tree output at " + dx + "," + dy + "," + dz
                        );
                    }
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void legacyReplaceableSaplingAndLeavesAreConsumedByAtomicGrowth(
        GameTestHelper helper
    ) {
        Gt6SaplingBlock sapling = sapling(OverworldTrees.Species.HAZEL);
        Block gt6Leaves = Gt6Blocks.decorBlock(OverworldTrees.Species.MAPLE.leavesBlock());
        helper.setBlock(SAPLING.below(), Blocks.DIRT);
        helper.getLevel().setBlock(
            helper.absolutePos(SAPLING),
            sapling.defaultBlockState().setValue(
                Gt6SaplingBlock.STAGE, TreeGrowthCycle.MATURE_STAGE
            ),
            Block.UPDATE_ALL
        );
        // Use UPDATE_CLIENTS so the deliberately unsupported same-species
        // sapling remains present until the synchronous growth preflight.
        helper.getLevel().setBlock(
            helper.absolutePos(SAPLING.above()),
            sapling.defaultBlockState(),
            Block.UPDATE_CLIENTS
        );
        helper.setBlock(SAPLING.above(2), Blocks.OAK_LEAVES);
        helper.setBlock(SAPLING.offset(1, 3, 0), gt6Leaves);

        if (!sapling.advanceTree(
                helper.getLevel(), helper.absolutePos(SAPLING),
                helper.getBlockState(SAPLING), RandomSource.create(6L)
            )) {
            throw new GameTestAssertException(
                "legacy sapling/leaves replaceability rejected an otherwise valid tree"
            );
        }

        Block log = Gt6Blocks.decorBlock(OverworldTrees.Species.HAZEL.logBlock());
        Block leaves = Gt6Blocks.decorBlock(OverworldTrees.Species.HAZEL.leavesBlock());
        helper.assertBlockPresent(log, SAPLING.above());
        helper.assertBlockPresent(log, SAPLING.above(2));
        helper.assertBlockPresent(leaves, SAPLING.offset(1, 3, 0));
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void staleMatureStateCannotGrowAStageZeroSapling(GameTestHelper helper) {
        Gt6SaplingBlock sapling = sapling(OverworldTrees.Species.HAZEL);
        helper.setBlock(SAPLING.below(), Blocks.DIRT);
        helper.getLevel().setBlock(
            helper.absolutePos(SAPLING),
            sapling.defaultBlockState().setValue(
                Gt6SaplingBlock.STAGE, TreeGrowthCycle.MATURE_STAGE
            ),
            Block.UPDATE_ALL
        );
        var staleMatureState = helper.getBlockState(SAPLING);
        helper.setBlock(SAPLING, sapling.defaultBlockState());

        if (sapling.advanceTree(
                helper.getLevel(), helper.absolutePos(SAPLING), staleMatureState,
                RandomSource.create(6L)
            )) {
            throw new GameTestAssertException("stale mature state was accepted");
        }
        var liveState = helper.getBlockState(SAPLING);
        if (!liveState.is(sapling)
            || liveState.getValue(Gt6SaplingBlock.STAGE) != TreeGrowthCycle.NEW_STAGE) {
            throw new GameTestAssertException("stale state mutated the live stage-zero sapling");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void staleSaplingStateCannotOverwriteAnArbitraryLiveBlock(GameTestHelper helper) {
        Gt6SaplingBlock sapling = sapling(OverworldTrees.Species.HAZEL);
        helper.setBlock(SAPLING.below(), Blocks.DIRT);
        helper.setBlock(SAPLING, sapling);
        var staleSaplingState = helper.getBlockState(SAPLING);
        helper.setBlock(SAPLING, Blocks.STONE);

        if (sapling.advanceTree(
                helper.getLevel(), helper.absolutePos(SAPLING), staleSaplingState,
                RandomSource.create(6L)
            )) {
            throw new GameTestAssertException("stale sapling state was accepted over stone");
        }
        helper.assertBlockPresent(Blocks.STONE, SAPLING);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE, timeoutTicks = 120)
    public void realRandomTickHonorsLightAndOneInSevenGate(GameTestHelper helper) {
        Gt6SaplingBlock sapling = sapling(OverworldTrees.Species.HAZEL);
        helper.setBlock(SAPLING.below(), Blocks.DIRT);
        helper.setBlock(SAPLING, sapling);
        BlockPos absolute = helper.absolutePos(SAPLING);
        encloseSaplingLightCell(helper);

        helper.startSequence().thenIdle(2).thenExecute(() -> {
            int darkLight = helper.getLevel().getMaxLocalRawBrightness(absolute.above());
            if (darkLight >= TreeGrowthCycle.REQUIRED_LIGHT) {
                throw new GameTestAssertException(
                    "dark random-tick setup has light " + darkLight
                );
            }
            invokeRandomTick(
                sapling, helper, sapling.defaultBlockState(), randomTickRandom(true)
            );
            assertSaplingStage(helper, sapling, TreeGrowthCycle.NEW_STAGE, "low light");
            helper.setBlock(SAPLING.above(2), Blocks.GLOWSTONE);
        }).thenWaitUntil(() -> {
            int brightLight = helper.getLevel().getMaxLocalRawBrightness(absolute.above());
            if (brightLight < TreeGrowthCycle.REQUIRED_LIGHT) {
                throw new GameTestAssertException(
                    "bright random-tick setup has light " + brightLight
                );
            }
        }).thenExecute(() -> {
            invokeRandomTick(
                sapling, helper, sapling.defaultBlockState(), randomTickRandom(false)
            );
            assertSaplingStage(helper, sapling, TreeGrowthCycle.NEW_STAGE, "rejected roll");
            invokeRandomTick(
                sapling, helper, sapling.defaultBlockState(), randomTickRandom(true)
            );
            assertSaplingStage(
                helper, sapling, TreeGrowthCycle.MATURE_STAGE, "accepted roll"
            );
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public void realBonemealSuccessAndPerformChainStagesThenGrows(GameTestHelper helper) {
        Gt6SaplingBlock sapling = sapling(OverworldTrees.Species.HAZEL);
        helper.setBlock(SAPLING.below(), Blocks.DIRT);
        helper.setBlock(SAPLING, sapling);
        BlockPos absolute = helper.absolutePos(SAPLING);
        var initial = helper.getBlockState(SAPLING);
        if (!sapling.isValidBonemealTarget(helper.getLevel(), absolute, initial)) {
            throw new GameTestAssertException("registered sapling rejected bonemeal target");
        }

        RandomSource rejected = bonemealRandom(false);
        if (sapling.isBonemealSuccess(helper.getLevel(), rejected, absolute, initial)) {
            throw new GameTestAssertException("rejected bonemeal roll was accepted");
        }
        assertSaplingStage(helper, sapling, TreeGrowthCycle.NEW_STAGE, "rejected bonemeal");

        RandomSource stageRandom = bonemealRandom(true);
        if (!sapling.isBonemealSuccess(helper.getLevel(), stageRandom, absolute, initial)) {
            throw new GameTestAssertException("accepted stage bonemeal roll was rejected");
        }
        sapling.performBonemeal(helper.getLevel(), stageRandom, absolute, initial);
        assertSaplingStage(helper, sapling, TreeGrowthCycle.MATURE_STAGE, "accepted bonemeal");

        var mature = helper.getBlockState(SAPLING);
        RandomSource growRandom = bonemealRandom(true);
        if (!sapling.isBonemealSuccess(helper.getLevel(), growRandom, absolute, mature)) {
            throw new GameTestAssertException("accepted growth bonemeal roll was rejected");
        }
        sapling.performBonemeal(helper.getLevel(), growRandom, absolute, mature);

        Block log = Gt6Blocks.decorBlock(OverworldTrees.Species.HAZEL.logBlock());
        Block leaves = Gt6Blocks.decorBlock(OverworldTrees.Species.HAZEL.leavesBlock());
        helper.assertBlockPresent(log, SAPLING);
        helper.assertBlockPresent(log, SAPLING.above(2));
        helper.assertBlockPresent(leaves, SAPLING.above(4));
        helper.assertBlockNotPresent(sapling, SAPLING);
        helper.succeed();
    }

    private static void assertSaplingStage(
        GameTestHelper helper,
        Gt6SaplingBlock sapling,
        int expected,
        String trigger
    ) {
        var state = helper.getBlockState(SAPLING);
        if (!state.is(sapling) || state.getValue(Gt6SaplingBlock.STAGE) != expected) {
            throw new GameTestAssertException(
                trigger + " left sapling in unexpected state " + state
            );
        }
    }

    private static void encloseSaplingLightCell(GameTestHelper helper) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx != 0 || dz != 0) {
                    helper.setBlock(SAPLING.offset(dx, 0, dz), Blocks.STONE);
                    helper.setBlock(SAPLING.offset(dx, 1, dz), Blocks.STONE);
                }
                helper.setBlock(SAPLING.offset(dx, 2, dz), Blocks.STONE);
            }
        }
    }

    private static RandomSource randomTickRandom(boolean accepted) {
        for (long seed = 0; seed < 10_000; seed++) {
            RandomSource probe = RandomSource.create(seed);
            int roll = probe.nextInt(TreeGrowthCycle.RANDOM_TICK_DIVISOR);
            if (TreeGrowthCycle.acceptsRandomTick(TreeGrowthCycle.REQUIRED_LIGHT, roll)
                == accepted) {
                return RandomSource.create(seed);
            }
        }
        throw new IllegalStateException("no deterministic random-tick seed found");
    }

    private static RandomSource bonemealRandom(boolean accepted) {
        for (long seed = 0; seed < 10_000; seed++) {
            RandomSource probe = RandomSource.create(seed);
            if (TreeGrowthCycle.acceptsBonemeal(probe.nextFloat()) == accepted) {
                return RandomSource.create(seed);
            }
        }
        throw new IllegalStateException("no deterministic bonemeal seed found");
    }

    private static void invokeRandomTick(
        Gt6SaplingBlock sapling,
        GameTestHelper helper,
        net.minecraft.world.level.block.state.BlockState state,
        RandomSource random
    ) {
        try {
            RANDOM_TICK.invoke(
                sapling, state, helper.getLevel(), helper.absolutePos(SAPLING), random
            );
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("cannot invoke sapling randomTick", exception);
        } catch (InvocationTargetException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new IllegalStateException("sapling randomTick failed", cause);
        }
    }

    private static Method randomTickMethod() {
        try {
            Method method = Gt6SaplingBlock.class.getDeclaredMethod(
                "randomTick",
                net.minecraft.world.level.block.state.BlockState.class,
                net.minecraft.server.level.ServerLevel.class,
                BlockPos.class,
                RandomSource.class
            );
            method.setAccessible(true);
            return method;
        } catch (ReflectiveOperationException exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }

    private static Gt6SaplingBlock sapling(OverworldTrees.Species species) {
        return (Gt6SaplingBlock) Gt6Blocks.decorBlock(species.saplingBlock());
    }
}
