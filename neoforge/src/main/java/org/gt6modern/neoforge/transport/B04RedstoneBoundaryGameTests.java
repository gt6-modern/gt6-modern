// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.lang.reflect.Field;
import java.util.Comparator;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import net.minecraft.util.SortedArraySet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.Ticket;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.minecraft.gametest.framework.GameTestInfo;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04RedstoneBoundaryGameTests {

    private static final long MAX_SIGNAL = 15L * 2147483647L;

    private static final long LOSS = 134217727L;

    private static final long EXPECTED_RAW = MAX_SIGNAL - LOSS;

    private static final TicketType<ChunkPos> B04_TICKET_TYPE =
            TicketType.create("b04_redstone_boundary", Comparator.comparingLong(ChunkPos::toLong));

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", batch = "b04_redstone_boundary", timeoutTicks = 600)
    public static void nativeWireAtEastEdgeWithWestDust(GameTestHelper helper) {
        BlockPos wirePos = new BlockPos(48015, 200, 48008);
        List<BlockPos> dustPositions = new ArrayList<>();
        dustPositions.add(wirePos.west());
        runBoundary(helper, wirePos, dustPositions);
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", batch = "b04_redstone_boundary", timeoutTicks = 600)
    public static void nativeWireSecondToLastWithEastStone(GameTestHelper helper) {
        BlockPos wirePos = new BlockPos(52014, 200, 52008);
        List<BlockPos> dustPositions = new ArrayList<>();
        runBoundary(helper, wirePos, dustPositions);
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", batch = "b04_redstone_boundary", timeoutTicks = 600)
    public static void nativeDustChainWaitsForWholeLoadedCallbackClosure(GameTestHelper helper) {
        BlockPos wirePos = new BlockPos(56012, 200, 56008);
        List<BlockPos> dustPositions = new ArrayList<>();
        dustPositions.add(wirePos.east());
        dustPositions.add(wirePos.east(2));
        dustPositions.add(wirePos.east(3));
        runBoundary(helper, wirePos, dustPositions);
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", batch = "b04_redstone_boundary", timeoutTicks = 600)
    public static void nativeSteppedDustWaitsForWholeLoadedCallbackClosure(GameTestHelper helper) {
        BlockPos wirePos = new BlockPos(60012, 200, 60008);
        List<BlockPos> dustPositions = new ArrayList<>();
        dustPositions.add(wirePos.east());
        dustPositions.add(wirePos.east(2).above());
        dustPositions.add(wirePos.east(3).above());
        runBoundary(helper, wirePos, dustPositions);
    }

    private static java.util.List<BlockPos> fixturePositions(BlockPos wirePos, java.util.List<BlockPos> dustPositions) {
        java.util.List<BlockPos> result = new java.util.ArrayList<BlockPos>();
        result.add(wirePos);
        if (dustPositions.isEmpty()) {
            result.add(wirePos.east());
            return result;
        }
        for (BlockPos dust : dustPositions) {
            BlockPos support = dust.below();
            if (!result.contains(support)) {
                result.add(support);
            }
        }
        for (BlockPos dust : dustPositions) {
            if (!result.contains(dust)) {
                result.add(dust);
            }
        }
        return result;
    }

    private static void runBoundary(GameTestHelper helper, BlockPos wirePos, java.util.List<BlockPos> dustPositions) {
        ServerLevel level = helper.getLevel();
        ChunkPos ownerPos = new ChunkPos(wirePos);
        ChunkPos eastPos = new ChunkPos(ownerPos.x + 1, ownerPos.z);

        if (level.getForcedChunks().contains(ownerPos.toLong())
                || level.getForcedChunks().contains(eastPos.toLong())) {
            throw new GameTestAssertException("Pre-existing forced ticket for owner or east chunk");
        }

        final Owned owned = new Owned(ownerPos);

        final Block wireBlock = BuiltInRegistries.BLOCK.get(
                ResourceLocation.parse("gt6modern:transport/redstone_wire/27000"));

        helper.testInfo.addListener(new GameTestListener() {
            @Override
            public void testStructureLoaded(GameTestInfo info) {
            }

            @Override
            public void testPassed(GameTestInfo info, GameTestRunner runner) {
                restore(level, owned);
            }

            @Override
            public void testFailed(GameTestInfo info, GameTestRunner runner) {
                restore(level, owned);
            }

            @Override
            public void testAddedForRerun(GameTestInfo info, GameTestInfo oldInfo, GameTestRunner runner) {
                restore(level, owned);
            }
        });

        final LevelChunk owner;
        try {
            level.getChunkSource().addRegionTicket(B04_TICKET_TYPE, ownerPos, 0, ownerPos);
            owned.ticketAdded = true;

            LevelChunk ownerChunk = null;
            try {
                ownerChunk = level.getChunk(ownerPos.x, ownerPos.z);
            } catch (RuntimeException | Error e) {
                restore(level, owned);
                throw e;
            }
            owner = ownerChunk;

            List<BlockPos> positions = fixturePositions(wirePos, dustPositions);
            for (BlockPos pos : positions) {
                if (!owner.getBlockState(pos).isAir()) {
                    throw new GameTestAssertException("Expected air at " + pos);
                }
            }
            for (BlockPos pos : positions) {
                owned.positions.add(pos);
                owned.states.add(owner.getBlockState(pos));
            }

            level.setBlock(wirePos, wireBlock.defaultBlockState(), 3);
            if (dustPositions.isEmpty()) {
                level.setBlock(wirePos.east(), Blocks.STONE.defaultBlockState(), 3);
            } else {
                for (BlockPos dust : dustPositions) {
                    level.setBlock(dust.below(), Blocks.STONE.defaultBlockState(), 3);
                }
                for (BlockPos dust : dustPositions) {
                    level.setBlock(dust, Blocks.REDSTONE_WIRE.defaultBlockState(), 3);
                }
            }

            var be = owner.getBlockEntities().get(wirePos);
            if (!(be instanceof CatalogTransportBlockEntity)) {
                throw new GameTestAssertException("Expected CatalogTransportBlockEntity at " + wirePos);
            }
            final CatalogTransportBlockEntity node = (CatalogTransportBlockEntity) be;

            final int[] tick = {0};

            helper.startSequence()
                .thenWaitUntil(() -> assertBoundary(level, owner, ownerPos, eastPos, node))
                .thenExecute(() -> {
                    owner.setUnsaved(false);
                    node.redstoneRuntime().setMode(15);
                    if (!owner.isUnsaved()) {
                        throw new GameTestAssertException("owner chunk did not become unsaved after setMode(15); idx=-1");
                    }
                })
                .thenExecute(() -> assertBoundary(level, owner, ownerPos, eastPos, node))
                .thenExecuteFor(45, () -> {
                    int idx = tick[0]++;
                    assertBoundary(level, owner, ownerPos, eastPos, node);
                    if (idx == 20) {
                        node.redstoneRuntime().setMode(0);
                    } else if (idx == 30) {
                        node.redstoneRuntime().setMode(15);
                    }
                    node.redstoneRuntime().tickServer(level);
                    assertBoundary(level, owner, ownerPos, eastPos, node);
                    long actualRaw = node.redstoneRuntime().rawSignal();
                    long expectedRaw = (idx >= 20 && idx <= 29) ? 0L : EXPECTED_RAW;
                    if (dustPositions.isEmpty() && idx == 20) {
                        // Previous committed wire mode15 signal (14, strong into east STONE) is still
                        // reflected through STONE during this single delay tick; the received EAST face stops emitting,
                        // so that feedback clears on the next probe, so idx21..29 must read raw 0.
                        expectedRaw = 14L * 2147483647L - 134217727L;
                        if (node.redstoneRuntime().receivedSide() != net.minecraft.core.Direction.EAST.ordinal()) {
                            throw new GameTestAssertException("receivedSide at idx20 should be EAST but was " + node.redstoneRuntime().receivedSide());
                        }
                        if (node.redstoneRuntime().outputSignal(CatalogTransportBlockEntity.loadedSignalView(level), net.minecraft.core.Direction.EAST) != 0) {
                            throw new GameTestAssertException("outputSignal toward received EAST at idx20 should be 0");
                        }
                    }
                    if (actualRaw != expectedRaw) {
                        throw new GameTestAssertException("rawSignal mismatch at idx=" + idx + " actual=" + actualRaw + " expected=" + expectedRaw);
                    }
                    for (int i = 0; i < dustPositions.size(); i++) {
                        int actualPower = readDustPower(owner, dustPositions.get(i));
                        if (actualPower != 0) {
                            throw new GameTestAssertException("dust power nonzero during deferred callback at idx=" + idx + " dustIndex=" + i + " actual=" + actualPower + " expected=0");
                        }
                    }
                })
                .thenExecute(() -> {
                    level.getChunkSource().addRegionTicket(B04_TICKET_TYPE, eastPos, 0, eastPos);
                    owned.eastTicketAdded = true;
                    level.getChunk(eastPos.x, eastPos.z);
                })
                .thenExecuteFor(3, () -> {
                    node.redstoneRuntime().tickServer(level);
                })
                .thenExecute(() -> {
                    long actualRaw = node.redstoneRuntime().rawSignal();
                    if (actualRaw != EXPECTED_RAW) {
                        throw new GameTestAssertException("rawSignal mismatch after east load actual=" + actualRaw + " expected=" + EXPECTED_RAW);
                    }
                    for (int i = 0; i < dustPositions.size(); i++) {
                        int actualPower = readDustPower(owner, dustPositions.get(i));
                        int expectedPower = 14 - i;
                        if (actualPower != expectedPower) {
                            throw new GameTestAssertException("dust power mismatch after east load dustIndex=" + i + " actual=" + actualPower + " expected=" + expectedPower);
                        }
                    }
                })
                .thenExecute(() -> {
                    node.redstoneRuntime().setMode(0);
                })
                .thenExecuteFor(20, () -> {
                    node.redstoneRuntime().tickServer(level);
                })
                .thenExecute(() -> {
                    long actualRaw = node.redstoneRuntime().rawSignal();
                    if (actualRaw != 0L) {
                        throw new GameTestAssertException("rawSignal mismatch after power-down actual=" + actualRaw + " expected=0");
                    }
                    for (int i = 0; i < dustPositions.size(); i++) {
                        int actualPower = readDustPower(owner, dustPositions.get(i));
                        if (actualPower != 0) {
                            throw new GameTestAssertException("dust power mismatch after power-down dustIndex=" + i + " actual=" + actualPower + " expected=0");
                        }
                    }
                })
                .thenSucceed();
        } catch (RuntimeException | Error e) {
            restore(level, owned);
            throw e;
        }
    }

    private static void assertEastMissing(ServerLevel level, ChunkPos east) {
        if (level.getChunkSource().getChunkNow(east.x, east.z) != null) {
            throw new GameTestAssertException("Expected east chunk to be missing but it was loaded");
        }
        try {
            ServerChunkCache cache = level.getChunkSource();
            Field dmField = ServerChunkCache.class.getDeclaredField("distanceManager");
            dmField.setAccessible(true);
            DistanceManager dm = (DistanceManager) dmField.get(cache);
            Field ticketsField = DistanceManager.class.getDeclaredField("tickets");
            ticketsField.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<Long, SortedArraySet<Ticket<?>>> tickets =
                    (Map<Long, SortedArraySet<Ticket<?>>>) ticketsField.get(dm);
            SortedArraySet<Ticket<?>> set = tickets.get(east.toLong());
            if (set != null) {
                for (Ticket<?> ticket : set) {
                    if (ticket.getType() == TicketType.UNKNOWN) {
                        throw new GameTestAssertException("Unexpected ticket for missing east chunk");
                    }
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void assertBoundary(ServerLevel level, LevelChunk owner, ChunkPos ownerPos,
                                       ChunkPos east, CatalogTransportBlockEntity node) {
        if (level.getChunkSource().getChunkNow(ownerPos.x, ownerPos.z) != owner) {
            throw new GameTestAssertException("Owner chunk is not the expected chunk");
        }
        if (owner.getBlockEntities().get(node.getBlockPos()) != node) {
            throw new GameTestAssertException("Node block entity not present in owner chunk");
        }
        if (node.isRemoved()) {
            throw new GameTestAssertException("Node is removed");
        }
        assertEastMissing(level, east);
    }

    private static int readDustPower(LevelChunk owner, BlockPos pos) {
        BlockState state = owner.getBlockState(pos);
        if (!state.is(Blocks.REDSTONE_WIRE)) {
            throw new GameTestAssertException("Expected redstone wire at " + pos);
        }
        return state.getValue(RedStoneWireBlock.POWER);
    }

    private static void restore(ServerLevel level, Owned owned) {
        if (owned == null || owned.cleaned) {
            return;
        }
        owned.cleaned = true;
        try {
            level.getChunk(owned.ownerChunk.x, owned.ownerChunk.z);
            for (int i = owned.states.size() - 1; i >= 0; i--) {
                level.setBlock(owned.positions.get(i), owned.states.get(i), 3);
            }
        } finally {
            if (owned.ticketAdded) {
                level.getChunkSource().removeRegionTicket(B04_TICKET_TYPE, owned.ownerChunk, 0, owned.ownerChunk);
            }
            if (owned.eastTicketAdded) {
                level.getChunkSource().removeRegionTicket(B04_TICKET_TYPE, owned.eastChunk, 0, owned.eastChunk);
            }
        }
    }

    private static final class Owned {
        final ChunkPos ownerChunk;
        final ChunkPos eastChunk;
        final List<BlockPos> positions = new ArrayList<>();
        final List<BlockState> states = new ArrayList<>();
        boolean ticketAdded;
        boolean eastTicketAdded;
        boolean cleaned;

        Owned(ChunkPos ownerChunk) {
            this.ownerChunk = ownerChunk;
            this.eastChunk = new ChunkPos(ownerChunk.x + 1, ownerChunk.z);
        }
    }
}
