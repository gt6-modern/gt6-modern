// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.LongDistanceFluidPipelineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FluidPipelinePhysicalUnloadGameTests {
    private static final TicketType<ChunkPos> TICKET = TicketType.create("gt6modern_pipeline_eviction_test",
        Comparator.comparingLong(ChunkPos::toLong));

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 600)
    public void physicallyEvictedMiddleCannotBeTraversedAndFreshLoadedRouteRestores(GameTestHelper helper) {
        var level = helper.getLevel();
        var cache = level.getChunkSource();
        int gap = ChunkLevel.RADIUS_AROUND_FULL_CHUNK + 2;
        var origin = helper.absolutePos(BlockPos.ZERO);
        var first = new ChunkPos((origin.getX() >> 4) + 512, (origin.getZ() >> 4) + 512);
        var middle = new ChunkPos(first.x + gap, first.z);
        var last = new ChunkPos(first.x + 2 * gap, first.z);
        var sourcePos = new BlockPos(first.getMinBlockX() + 2, level.getMaxBuildHeight() - 12, first.getMinBlockZ() + 2);
        var receiverPos = new BlockPos(last.getMinBlockX() + 2, sourcePos.getY(), sourcePos.getZ());
        var witnessPos = new BlockPos(middle.getMinBlockX() + 2, sourcePos.getY(), sourcePos.getZ() + 2);
        var placed = new ArrayList<BlockPos>();
        var cleaned = new AtomicBoolean();
        Runnable cleanup = () -> {
            if (!cleaned.compareAndSet(false, true)) return;
            try {
                for (var pos : placed) level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            } finally {
                cache.removeRegionTicket(TICKET, first, 0, first);
                cache.removeRegionTicket(TICKET, last, 0, last);
            }
        };
        helper.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) { }
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { cleanup.run(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { cleanup.run(); }
            @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) { cleanup.run(); }
        });
        cache.addRegionTicket(TICKET, first, 0, first);
        cache.addRegionTicket(TICKET, last, 0, last);
        for (int x = first.x; x <= last.x; x++) cache.getChunk(x, first.z, ChunkStatus.FULL, true);
        var endpoint = block(10061).defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST);
        var segment = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(
            "gt6modern:long_distance_fluid_pipeline/stainless_steel")).defaultBlockState();
        java.util.function.BiConsumer<BlockPos, BlockState> place = (pos, state) -> {
            require(level.getBlockState(pos).isAir(), "Physical unload fixture would overwrite non-air at " + pos);
            placed.add(pos);
            level.setBlockAndUpdate(pos, state);
        };
        place.accept(sourcePos, endpoint);
        for (int x = sourcePos.getX() + 1; x < receiverPos.getX(); x++) place.accept(new BlockPos(x, sourcePos.getY(), sourcePos.getZ()), segment);
        place.accept(receiverPos, endpoint);
        place.accept(receiverPos.east(), block(32102).defaultBlockState());
        place.accept(witnessPos, endpoint);
        var oldWitness = (LongDistanceFluidPipelineBlockEntity) level.getBlockEntity(witnessPos);
        oldWitness.setStopped(true);
        var oldMiddle = cache.getChunkNow(middle.x, middle.z);
        require(oldMiddle != null, "Middle fixture did not load");
        var originalSource = level.getBlockEntity(sourcePos);
        var source = level.getCapability(Capabilities.FluidHandler.BLOCK, sourcePos, Direction.UP);
        var output = level.getCapability(Capabilities.FluidHandler.BLOCK, receiverPos.east(), Direction.UP);
        require(source != null && output != null, "Physical route fixture lacks actual capabilities");
        require(source.fill(new FluidStack(Fluids.WATER, 100), IFluidHandler.FluidAction.EXECUTE) == 100, "Initial long route failed");
        cache.save(true);
        // No middle-world reads during this wait: they would introduce UNKNOWN chunk tickets.
        helper.startSequence().thenWaitUntil(() -> {
            require(level.getServer().isSameThread(), "Chunk probe must run on the server thread");
            require(cache.getChunkNow(middle.x, middle.z) == null, "Middle chunk was not physically evicted");
            require(oldWitness.isRemoved(), "Middle block entities have not been unloaded");
        }).thenExecute(() -> {
            require(source.fill(new FluidStack(Fluids.WATER, 100), IFluidHandler.FluidAction.EXECUTE) == 0,
                "Cached endpoint traversed a physically unloaded middle");
            require(output.getFluidInTank(0).getAmount() == 100, "Unloaded traversal changed receiver amount");
            require(cache.getChunkNow(middle.x, middle.z) == null, "Pipeline force-loaded its unloaded middle");
            for (int x = first.x; x <= last.x; x++) cache.getChunk(x, first.z, ChunkStatus.FULL, true);
            require(cache.getChunkNow(middle.x, middle.z) != oldMiddle, "Reload reused old chunk object");
            var newWitness = (LongDistanceFluidPipelineBlockEntity) level.getBlockEntity(witnessPos);
            require(newWitness != null && newWitness != oldWitness && newWitness.stopped(), "Fresh middle witness did not restore saved stop state");
            try {
                var field = org.gt6modern.neoforge.machine.LongDistancePipelines.class.getDeclaredField("NETWORKS");
                field.setAccessible(true);
                var media = (java.util.Map<?, ?>) ((java.util.Map<?, ?>) field.get(null)).get(level);
                var network = media.get(org.gt6modern.core.machine.LongDistancePipelineNetwork.Medium.FLUID);
                var unloaded = network.getClass().getDeclaredField("unloadedChunks"); unloaded.setAccessible(true);
                var blocked = (java.util.Set<?>) unloaded.get(network);
                var active = network.getClass().getDeclaredField("active"); active.setAccessible(true);
                var scanned = network.getClass().getDeclaredField("scanned"); scanned.setAccessible(true);
                var seen = (java.util.Set<BlockPos>) ((java.util.Map<?, ?>) scanned.get(network)).get(sourcePos);
                var coreField = network.getClass().getDeclaredField("network"); coreField.setAccessible(true);
                var core = coreField.get(network);
                var scansField = core.getClass().getDeclaredField("scans"); scansField.setAccessible(true);
                var sendersField = core.getClass().getDeclaredField("senders"); sendersField.setAccessible(true);
                var sourceKey = new org.gt6modern.core.machine.LongDistancePipelineNetwork.Position(
                    sourcePos.getX(), sourcePos.getY(), sourcePos.getZ());
                var diagnostic = new StringBuilder("PIPELINE_PHYSICAL_DIAG sourceSame=")
                    .append(level.getBlockEntity(sourcePos) == originalSource)
                    .append(" oldSourceRemoved=").append(originalSource.isRemoved())
                    .append(" active=").append(active.get(network))
                    .append(" scannedSource=").append(((java.util.Map<?, ?>) scanned.get(network)).containsKey(sourcePos))
                    .append(" seenSize=").append(seen == null ? -1 : seen.size())
                    .append(" seenMaxX=").append(seen == null ? -1 : seen.stream().mapToInt(BlockPos::getX).max().orElse(-1))
                    .append(" receiverX=").append(receiverPos.getX())
                    .append(" coreScan=").append(((java.util.Map<?, ?>) scansField.get(core)).get(sourceKey))
                    .append(" coreSenders=").append(sendersField.get(core));
                for (int x = first.x; x <= last.x; x++) {
                    boolean full = cache.hasChunk(x, first.z);
                    diagnostic.append(" chunk[").append(x).append(',').append(first.z).append("]=now:")
                        .append(cache.getChunkNow(x, first.z) != null).append("/full:").append(full)
                        .append("/blocked:").append(blocked.contains(ChunkPos.asLong(x, first.z)));
                }
                for (int x = sourcePos.getX() + 1; x < receiverPos.getX(); x++) {
                    var pos = new BlockPos(x, sourcePos.getY(), sourcePos.getZ());
                    if (!cache.hasChunk(x >> 4, first.z)) continue;
                    if (level.getBlockState(pos).getBlock() != segment.getBlock()) {
                        diagnostic.append(" firstWrongSegment=").append(pos).append(':').append(level.getBlockState(pos)); break;
                    }
                }
                System.out.println(diagnostic);
            } catch (ReflectiveOperationException exception) {
                throw new GameTestAssertException("Diagnostic reflection failed: " + exception);
            }
            require(source.fill(new FluidStack(Fluids.WATER, 100), IFluidHandler.FluidAction.EXECUTE) == 100,
                "Loaded corridor failed to rediscover the route");
            require(output.getFluidInTank(0).getAmount() == 200, "Reloaded transfer was not exactly conserved");
        }).thenSucceed();
    }
    private static Block block(int id) {
        return Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/" + id)).get();
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
