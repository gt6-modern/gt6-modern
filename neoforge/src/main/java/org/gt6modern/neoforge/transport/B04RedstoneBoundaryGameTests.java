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

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace",
            batch = "b04_redstone_boundary", timeoutTicks = 600)
    public static void nativeWireAtEastEdgeWithWestDust(GameTestHelper helper) {

        runBoundary(helper, new BlockPos(48015, 200, 48008), true);
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace",
            batch = "b04_redstone_boundary", timeoutTicks = 600)
    public static void nativeWireSecondToLastWithEastStone(GameTestHelper helper) {

        runBoundary(helper, new BlockPos(52014, 200, 52008), false);
    }

    private static void runBoundary(GameTestHelper helper, BlockPos wirePos, boolean withDust) {
        ServerLevel level = helper.getLevel();
        ChunkPos ownerPos = new ChunkPos(wirePos);
        ChunkPos eastPos = new ChunkPos(ownerPos.x + 1, ownerPos.z);

        if (level.getForcedChunks().contains(ownerPos.toLong())
                || level.getForcedChunks().contains(eastPos.toLong())) {
            throw new GameTestAssertException("Pre-existing forced ticket for owner or east chunk");
        }

        final Owned owned = new Owned(ownerPos);
        final BlockPos dustPos = wirePos.west();
        final BlockPos supportPos = dustPos.below();
        final BlockPos stonePos = wirePos.east();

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

            if (withDust) {
                owned.positions.add(wirePos);
                owned.positions.add(supportPos);
                owned.positions.add(dustPos);
            } else {
                owned.positions.add(wirePos);
                owned.positions.add(stonePos);
            }

            for (BlockPos pos : owned.positions) {
                BlockState state = owner.getBlockState(pos);
                if (!state.isAir()) {
                    throw new GameTestAssertException("Expected air at " + pos);
                }
            }
            for (BlockPos pos : owned.positions) {
                owned.states.add(owner.getBlockState(pos));
            }

            level.setBlock(wirePos, wireBlock.defaultBlockState(), 3);
            if (withDust) {
                level.setBlock(supportPos, Blocks.STONE.defaultBlockState(), 3);
                level.setBlock(dustPos, Blocks.REDSTONE_WIRE.defaultBlockState(), 3);
            } else {
                level.setBlock(stonePos, Blocks.STONE.defaultBlockState(), 3);
            }

            var be = owner.getBlockEntities().get(wirePos);
            if (!(be instanceof CatalogTransportBlockEntity)) {
                throw new GameTestAssertException("Expected CatalogTransportBlockEntity at " + wirePos);
            }
            final CatalogTransportBlockEntity node = (CatalogTransportBlockEntity) be;

            final int[] tick = {0};

            helper.startSequence()
                    .thenWaitUntil(() -> assertBoundary(level, owner, ownerPos, eastPos, node))
                    .thenExecute(() -> node.redstoneRuntime().setMode(15))
                    .thenExecuteFor(45, () -> {
                        int idx = tick[0]++;
                        assertBoundary(level, owner, ownerPos, eastPos, node);
                        if (idx == 20) {
                            node.redstoneRuntime().setMode(0);
                        }
                        node.redstoneRuntime().tickServer(level);
                        assertBoundary(level, owner, ownerPos, eastPos, node);
                        if (idx == 0) {
                            if (node.redstoneRuntime().rawSignal() != EXPECTED_RAW) {
                                throw new GameTestAssertException("Unexpected raw signal at tick 0");
                            }
                            if (withDust) {
                                if (readDustPower(owner, dustPos) != 14) {
                                    throw new GameTestAssertException("Expected dust power 14 at tick 0");
                                }
                            }
                        }
                        if (idx >= 35) {
                            if (node.redstoneRuntime().rawSignal() != 0) {
                                throw new GameTestAssertException("Expected raw signal 0 at tick " + idx);
                            }
                            if (withDust) {
                                if (readDustPower(owner, dustPos) != 0) {
                                    throw new GameTestAssertException("Expected dust power 0 at tick " + idx);
                                }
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
                level.getChunkSource().removeRegionTicket(
                        B04_TICKET_TYPE, owned.ownerChunk, 0, owned.ownerChunk);
            }
        }
    }

    private static final class Owned {
        final ChunkPos ownerChunk;
        final List<BlockPos> positions = new ArrayList<>();
        final List<BlockState> states = new ArrayList<>();
        boolean ticketAdded;
        boolean cleaned;

        Owned(ChunkPos ownerChunk) {
            this.ownerChunk = ownerChunk;
        }
    }
}
