// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04CatalogFluidLifecycleGameTests {

    private static final String TEMPLATE =
            "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_catalog_fluid_lifecycle";

    private static final int CATALOG_PIPE_ID = 26125;
    private static final int DRUM_ID = 32102;

    private static final int FAR_X = 32004;
    private static final int FAR_Y = 200;
    private static final int FAR_Z = 32004;

    private static final String ALPHA_NAME = "alpha";
    private static final String BETA_NAME = "beta";

    private B04CatalogFluidLifecycleGameTests() {
    }

    // ------------------------------------------------------------------
    // Test 1: end-to-end transfer onto a real machine drum, manual tick
    // idempotence, and single onRemove flush through the real capability.
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 600)
    public static void catalogPipeFillsRealDrumThenFlushesOnRemove(GameTestHelper helper) {
        BlockPos sourceRel = new BlockPos(2, 2, 3);
        BlockPos drumRel = sourceRel.east(1);

        helper.setBlock(sourceRel, pipe());
        helper.setBlock(drumRel, drum());

        BlockPos sourceAbs = helper.absolutePos(sourceRel);
        BlockPos drumAbs = helper.absolutePos(drumRel);
        BlockState sourceState = helper.getBlockState(sourceRel);

        CatalogTransportBlockEntity catalog = node(helper, sourceRel);
        IFluidHandler source = catalog.fluidHandler(Direction.UP);
        IFluidHandler drum = helper.getLevel().getCapability(
                Capabilities.FluidHandler.BLOCK, drumAbs, Direction.UP);
        require(source != null && drum != null, "missing fluid handlers");

        require(source.fill(water(ALPHA_NAME, 900), IFluidHandler.FluidAction.EXECUTE) == 900, "alpha fill");

        // One manual production tick: 450 moves source -> drum.
        CatalogTransportBlockEntity.serverTick(helper.getLevel(), sourceAbs, sourceState, catalog);

        assertTransfer(source, 0, water(ALPHA_NAME, 450));
        assertTransfer(drum, 0, water(ALPHA_NAME, 450));
        require(total(source) + total(drum) == 900, "expected total 900");

        // Same game time, tick again: must not move anything.
        CatalogTransportBlockEntity.serverTick(helper.getLevel(), sourceAbs, sourceState, catalog);

        assertTransfer(source, 0, water(ALPHA_NAME, 450));
        assertTransfer(drum, 0, water(ALPHA_NAME, 450));
        require(total(source) + total(drum) == 900, "expected total 900 after repeat tick");

        // Remove the pipe: onRemove must flush the remaining 450 into the drum,
        // exactly once, through the still-registered capability.
        helper.setBlock(sourceRel, Blocks.AIR.defaultBlockState());

        require(source.getFluidInTank(0).isEmpty(), "source tank 0 not empty after flush");
        assertTransfer(drum, 0, water(ALPHA_NAME, 900));
        require(total(drum) == 900, "expected drum 900 after flush");

        // Stale old capability must no longer accept or provide fluid.
        require(source.drain(1, IFluidHandler.FluidAction.EXECUTE).isEmpty(),
                "stale capability drained after remove");
        require(source.fill(water(BETA_NAME, 100), IFluidHandler.FluidAction.EXECUTE) == 0,
                "stale capability accepted fill after remove");

        // Repeating AIR placement must not duplicate the flush.
        helper.setBlock(sourceRel, Blocks.AIR.defaultBlockState());
        assertTransfer(drum, 0, water(ALPHA_NAME, 900));
        require(total(drum) == 900, "drum duplicated after repeated AIR");

        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Test 2: physical chunk unload/reload evicts the old BE/capability and
    // rebuilds a fresh BE with full named-fluid identity restored.
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 600)
    public static void catalogPipeSurvivesPhysicalChunkUnloadReload(GameTestHelper helper) {
        var level = helper.getLevel();

        BlockPos pipePos = new BlockPos(FAR_X, FAR_Y, FAR_Z);
        int cx = pipePos.getX() >> 4;
        int cz = pipePos.getZ() >> 4;
        long chunkKey = ChunkPos.asLong(cx, cz);

        if (level.getForcedChunks().contains(chunkKey)) {
            throw new GameTestAssertException("fixture chunk already force-loaded");
        }

        final BlockState[] originalPipe = new BlockState[1];
        final boolean[] ownedPipe = new boolean[1];
        final boolean[] cleaned = new boolean[1];

        Runnable cleanup = () -> {
            if (cleaned[0]) {
                return;
            }
            cleaned[0] = true;
            try {
                level.getChunk(cx, cz);
                if (ownedPipe[0]) {
                    var be = level.getBlockEntity(pipePos);
                    if (be instanceof CatalogTransportBlockEntity node) {
                        drainFluid(node);
                    }
                    if (originalPipe[0] != null) {
                        level.setBlockAndUpdate(pipePos, originalPipe[0]);
                    } else {
                        level.setBlockAndUpdate(pipePos, Blocks.AIR.defaultBlockState());
                    }
                }
            } finally {
                level.setChunkForced(cx, cz, false);
            }
        };

        helper.testInfo.addListener(new net.minecraft.gametest.framework.GameTestListener() {
            @Override
            public void testStructureLoaded(net.minecraft.gametest.framework.GameTestInfo info) {
            }

            @Override
            public void testPassed(net.minecraft.gametest.framework.GameTestInfo info,
                    net.minecraft.gametest.framework.GameTestRunner runner) {
                cleanup.run();
            }

            @Override
            public void testFailed(net.minecraft.gametest.framework.GameTestInfo info,
                    net.minecraft.gametest.framework.GameTestRunner runner) {
                cleanup.run();
            }

            @Override
            public void testAddedForRerun(net.minecraft.gametest.framework.GameTestInfo oldInfo,
                    net.minecraft.gametest.framework.GameTestInfo newInfo,
                    net.minecraft.gametest.framework.GameTestRunner runner) {
                cleanup.run();
            }
        });

        final CatalogTransportBlockEntity[] oldNode = new CatalogTransportBlockEntity[1];
        final IFluidHandler[] oldCap = new IFluidHandler[1];
        final net.minecraft.world.level.chunk.LevelChunk[] oldChunk = new net.minecraft.world.level.chunk.LevelChunk[1];

        try {
            level.setChunkForced(cx, cz, true);
            if (!level.getForcedChunks().contains(chunkKey)) {
                throw new GameTestAssertException("force ticket not registered");
            }
            oldChunk[0] = level.getChunk(cx, cz);

            originalPipe[0] = level.getBlockState(pipePos);
            if (!originalPipe[0].isAir()) {
                throw new GameTestAssertException("fixture position not air; refusing to overwrite");
            }

            level.setBlock(pipePos, pipe(), 3);
            ownedPipe[0] = true;

            if (!(level.getBlockEntity(pipePos) instanceof CatalogTransportBlockEntity node)) {
                throw new GameTestAssertException("no catalog BE after placement");
            }
            oldNode[0] = node;

            IFluidHandler cap = level.getCapability(
                    Capabilities.FluidHandler.BLOCK, pipePos, Direction.UP);
            if (cap == null) {
                throw new GameTestAssertException("no UP fluid capability on catalog pipe");
            }
            oldCap[0] = cap;

            // Fill two named fluids onto distinct channels.
            if (cap.fill(water(ALPHA_NAME, 600), IFluidHandler.FluidAction.EXECUTE) != 600) {
                throw new GameTestAssertException("alpha fill failed");
            }
            if (cap.fill(water(BETA_NAME, 400), IFluidHandler.FluidAction.EXECUTE) != 400) {
                throw new GameTestAssertException("beta fill failed");
            }

            assertTransfer(cap, 0, water(ALPHA_NAME, 600));
            assertTransfer(cap, 1, water(BETA_NAME, 400));
            require(node.fluidPipeRuntime().storedAmount(0) == 600, "channel 0 stored amount");
            require(node.fluidPipeRuntime().storedAmount(1) == 400, "channel 1 stored amount");
        } catch (RuntimeException e) {
            cleanup.run();
            throw e;
        }

        helper.startSequence()
                // Nothing connected around the isolated pipe: no output.
                .thenExecute(() -> {
                    try {
                        require(oldNode[0] != null && oldCap[0] != null, "old node/cap missing");
                        assertTransfer(oldCap[0], 0, water(ALPHA_NAME, 600));
                        assertTransfer(oldCap[0], 1, water(BETA_NAME, 400));
                    } catch (RuntimeException e) {
                        cleanup.run();
                        throw e;
                    }
                })
                // Capture the real old capability, then physically evict the
                // chunk by dropping the force ticket.
                .thenExecute(() -> {
                    try {
                        level.getChunkSource().save(true);
                        level.setChunkForced(cx, cz, false);
                    } catch (RuntimeException e) {
                        cleanup.run();
                        throw e;
                    }
                })
                // No-load unload wait: only getChunkNow + BE.isRemoved, no
                // getChunk/getBlockEntity/getCapability/getBlockState.
                .thenWaitUntil(() -> {
                    if (level.getChunkSource().getChunkNow(cx, cz) != null) {
                        throw new GameTestAssertException("chunk still loaded");
                    }
                    if (!oldNode[0].isRemoved()) {
                        throw new GameTestAssertException("old BE not removed after unload");
                    }
                })
                .thenExecute(() -> {
                    try {
                        if (level.getChunkSource().getChunkNow(cx, cz) != null) {
                            throw new GameTestAssertException("chunk still loaded at stale check");
                        }
                        require(oldCap[0].drain(1, IFluidHandler.FluidAction.EXECUTE).isEmpty(),
                                "stale capability drained after unload");
                        require(oldCap[0].fill(water(ALPHA_NAME, 500), IFluidHandler.FluidAction.EXECUTE) == 0,
                                "stale capability accepted fill after unload");
                    } catch (RuntimeException e) {
                        cleanup.run();
                        throw e;
                    }
                })
                // Long unloaded window; still no load APIs.
                .thenIdle(45)
                .thenExecute(() -> {
                    try {
                        if (level.getChunkSource().getChunkNow(cx, cz) != null) {
                            throw new GameTestAssertException("chunk reloaded unexpectedly");
                        }
                        require(oldCap[0].drain(1, IFluidHandler.FluidAction.EXECUTE).isEmpty(),
                                "stale capability drained after idle window");
                        require(oldCap[0].fill(water(BETA_NAME, 500), IFluidHandler.FluidAction.EXECUTE) == 0,
                                "stale capability accepted fill after idle window");
                    } catch (RuntimeException e) {
                        cleanup.run();
                        throw e;
                    }
                })
                // Explicit reload: force ticket + getChunk.
                .thenExecute(() -> {
                    try {
                        level.setChunkForced(cx, cz, true);
                        level.getChunk(cx, cz);
                    } catch (RuntimeException e) {
                        cleanup.run();
                        throw e;
                    }
                })
                .thenWaitUntil(() -> {
                    var chunkNow = level.getChunkSource().getChunkNow(cx, cz);
                    if (chunkNow == null) {
                        throw new GameTestAssertException("chunk not loaded yet");
                    }
                    if (chunkNow == oldChunk[0]) {
                        throw new GameTestAssertException("old chunk identity retained after reload");
                    }
                    var be = chunkNow.getBlockEntities().get(pipePos);
                    if (!(be instanceof CatalogTransportBlockEntity fresh)) {
                        throw new GameTestAssertException("fresh catalog BE not present after reload");
                    }
                    if (fresh == oldNode[0]) {
                        throw new GameTestAssertException("old BE identity retained after reload");
                    }
                })
                .thenExecute(() -> {
                    try {
                        CatalogTransportBlockEntity fresh = node(level, pipePos);
                        if (fresh == oldNode[0]) {
                            throw new GameTestAssertException("old BE identity retained");
                        }
                        if (fresh.isRemoved()) {
                            throw new GameTestAssertException("fresh BE already removed");
                        }

                        IFluidHandler cap = level.getCapability(
                                Capabilities.FluidHandler.BLOCK, pipePos, Direction.UP);
                        if (cap == null) {
                            throw new GameTestAssertException("no fresh UP fluid capability");
                        }
                        assertTransfer(cap, 0, water(ALPHA_NAME, 600));
                        assertTransfer(cap, 1, water(BETA_NAME, 400));
                        require(fresh.fluidPipeRuntime().storedAmount(0) == 600, "fresh channel 0 stored amount");
                        require(fresh.fluidPipeRuntime().storedAmount(1) == 400, "fresh channel 1 stored amount");
                        require(total(cap) == 1000, "expected total 1000 after reload");

                        // Old capability stays permanently inert.
                        require(oldCap[0].drain(1, IFluidHandler.FluidAction.EXECUTE).isEmpty(),
                                "stale capability drained after reload");
                        require(oldCap[0].fill(water(BETA_NAME, 100), IFluidHandler.FluidAction.EXECUTE) == 0,
                                "stale capability accepted fill after reload");
                    } catch (RuntimeException e) {
                        cleanup.run();
                        throw e;
                    }
                })
                .thenExecute(cleanup)
                .thenSucceed();
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static void drainFluid(CatalogTransportBlockEntity node) {
        IFluidHandler handler = node.fluidHandler(Direction.UP);
        if (handler == null) {
            return;
        }
        for (int tank = 0; tank < handler.getTanks(); tank++) {
            int amount = handler.getFluidInTank(tank).getAmount();
            if (amount > 0) {
                handler.drain(amount, IFluidHandler.FluidAction.EXECUTE);
            }
        }
    }

    private static BlockState pipe() {
        return BuiltInRegistries.BLOCK
                .get(ResourceLocation.parse("gt6modern:transport/fluid_pipe/" + CATALOG_PIPE_ID))
                .defaultBlockState();
    }

    private static BlockState drum() {
        return Gt6Blocks.machineBlocks()
                .get(ResourceLocation.parse("gt6modern:machine/fluid_tank/" + DRUM_ID))
                .get()
                .defaultBlockState();
    }

    private static CatalogTransportBlockEntity node(GameTestHelper helper, BlockPos rel) {
        Object be = helper.getBlockEntity(rel);
        require(be instanceof CatalogTransportBlockEntity,
                "expected CatalogTransportBlockEntity at " + rel + " but was " + be);
        return (CatalogTransportBlockEntity) be;
    }

    private static CatalogTransportBlockEntity node(net.minecraft.world.level.Level level, BlockPos pos) {
        Object be = level.getBlockEntity(pos);
        require(be instanceof CatalogTransportBlockEntity,
                "expected CatalogTransportBlockEntity at " + pos + " but was " + be);
        return (CatalogTransportBlockEntity) be;
    }

    private static int total(IFluidHandler handler) {
        int sum = 0;
        for (int tank = 0; tank < handler.getTanks(); tank++) {
            sum += handler.getFluidInTank(tank).getAmount();
        }
        return sum;
    }

    private static void assertTransfer(IFluidHandler handler, int tank, FluidStack expected) {
        FluidStack actual = handler.getFluidInTank(tank);
        require(actual.getAmount() == expected.getAmount(),
                "tank " + tank + " amount expected " + expected.getAmount() + " but was " + actual.getAmount());
        require(FluidStack.isSameFluidSameComponents(actual, expected),
                "tank " + tank + " fluid mismatch: expected " + expected + " but was " + actual);
    }

    private static FluidStack water(String name, int amount) {
        FluidStack stack = new FluidStack(Fluids.WATER, amount);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }
}
