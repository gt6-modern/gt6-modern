// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04ItemPipelineTestSupport.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Actual eviction and fresh objects, separately for sender, middle segment and receiver chunks. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04ItemPipelinePhysicalUnloadGameTests {
    private static final TicketType<ChunkPos> TICKET = TicketType.create("gt6modern_item_pipeline_eviction_test",
        Comparator.comparingLong(ChunkPos::toLong));
    private enum Part { SOURCE, MIDDLE, RECEIVER }

    @GameTest(template = TEMPLATE, timeoutTicks = 600)
    public void physicallyEvictedItemSenderRejectsHeldFacadeAndFreshEntityRestores(GameTestHelper helper) { verify(helper, Part.SOURCE); }
    @GameTest(template = TEMPLATE, timeoutTicks = 600)
    public void physicallyEvictedItemMiddleCannotBeTraversedAndFreshRouteRestores(GameTestHelper helper) { verify(helper, Part.MIDDLE); }
    @GameTest(template = TEMPLATE, timeoutTicks = 600)
    public void physicallyEvictedItemReceiverRejectsRemoteWritesAndFreshEntityRestores(GameTestHelper helper) { verify(helper, Part.RECEIVER); }

    private static void verify(GameTestHelper helper, Part part) {
        var level = helper.getLevel(); var cache = level.getChunkSource();
        int gap = ChunkLevel.RADIUS_AROUND_FULL_CHUNK + 2;
        var origin = helper.absolutePos(BlockPos.ZERO);
        int offset = 1536 + part.ordinal() * 128;
        var first = new ChunkPos((origin.getX() >> 4) + offset, (origin.getZ() >> 4) + offset);
        var middle = new ChunkPos(first.x + gap, first.z);
        var last = new ChunkPos(first.x + 2 * gap, first.z);
        var sourcePos = new BlockPos(first.getMinBlockX() + 2, level.getMaxBuildHeight() - 12, first.getMinBlockZ() + 2);
        var receiverPos = new BlockPos(last.getMinBlockX() + 2, sourcePos.getY(), sourcePos.getZ());
        var witnessPos = new BlockPos(middle.getMinBlockX() + 2, sourcePos.getY(), sourcePos.getZ() + 2);
        var placed = new ArrayList<BlockPos>(); var cleaned = new AtomicBoolean();
        Runnable cleanup = () -> {
            if (!cleaned.compareAndSet(false, true)) return;
            try { for (var pos : placed) level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()); }
            finally {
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
        cache.addRegionTicket(TICKET, first, 0, first); cache.addRegionTicket(TICKET, last, 0, last);
        for (int x = first.x; x <= last.x; x++) cache.getChunk(x, first.z, ChunkStatus.FULL, true);
        var state = endpoint().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST);
        java.util.function.BiConsumer<BlockPos, BlockState> place = (pos, blockState) -> {
            require(level.getBlockState(pos).isAir(), "Physical fixture would overwrite non-air at " + pos);
            placed.add(pos); level.setBlockAndUpdate(pos, blockState);
        };
        place.accept(sourcePos, state);
        for (int x = sourcePos.getX() + 1; x < receiverPos.getX(); x++)
            place.accept(new BlockPos(x, sourcePos.getY(), sourcePos.getZ()), segment().defaultBlockState());
        place.accept(receiverPos, state); place.accept(receiverPos.east(), Blocks.CHEST.defaultBlockState());
        place.accept(witnessPos, state);
        var oldSource = (LongDistanceItemPipelineBlockEntity) level.getBlockEntity(sourcePos);
        var oldReceiver = (LongDistanceItemPipelineBlockEntity) level.getBlockEntity(receiverPos);
        var oldWitness = (LongDistanceItemPipelineBlockEntity) level.getBlockEntity(witnessPos);
        oldReceiver.setStopped(true); oldWitness.setStopped(true);
        var held = level.getCapability(Capabilities.ItemHandler.BLOCK, sourcePos, Direction.UP);
        require(held != null && held.insertItem(0, new ItemStack(Items.IRON_INGOT, 10), false).isEmpty(), "Initial physical item route failed");
        ChunkPos evict = part == Part.SOURCE ? first : part == Part.RECEIVER ? last : middle;
        var oldChunk = cache.getChunkNow(evict.x, evict.z);
        var oldEndpoint = part == Part.SOURCE ? oldSource : part == Part.RECEIVER ? oldReceiver : oldWitness;
        cache.save(true);
        if (part == Part.SOURCE) cache.removeRegionTicket(TICKET, first, 0, first);
        if (part == Part.RECEIVER) cache.removeRegionTicket(TICKET, last, 0, last);
        // No block/capability reads of the evicting chunk until getChunkNow proves physical eviction.
        helper.startSequence().thenWaitUntil(() -> {
            require(level.getServer().isSameThread(), "Eviction probe left server thread");
            require(cache.getChunkNow(evict.x, evict.z) == null, "Selected pipeline chunk was not physically evicted");
            require(oldEndpoint.isRemoved(), "Old pipeline BE was not removed on physical unload");
        }).thenExecute(() -> {
            ItemStack offered = new ItemStack(Items.IRON_INGOT, 10);
            require(held.insertItem(0, offered, false).getCount() == 10 && offered.getCount() == 10,
                "Held facade wrote through physical " + part + " unload");
            require(cache.getChunkNow(evict.x, evict.z) == null, "Item query force-loaded its missing chunk");
            for (int x = first.x; x <= last.x; x++) cache.getChunk(x, first.z, ChunkStatus.FULL, true);
            require(cache.getChunkNow(evict.x, evict.z) != oldChunk, "Physical reload reused the old chunk");
            var freshEndpoint = (LongDistanceItemPipelineBlockEntity) level.getBlockEntity(oldEndpoint.getBlockPos());
            require(freshEndpoint != null && freshEndpoint != oldEndpoint && freshEndpoint.stopped() == (part != Part.SOURCE),
                "Fresh entity failed to retain its persisted running state at " + part);
            var output = level.getCapability(Capabilities.ItemHandler.BLOCK, receiverPos.east(), Direction.WEST);
            require(output != null && output.getStackInSlot(0).getCount() == 10, "Physical unload changed saved item amount");
            var current = held;
            if (part == Part.SOURCE) {
                require(held.getSlots() == 0, "Old source object became usable after a fresh BE loaded");
                current = level.getCapability(Capabilities.ItemHandler.BLOCK, sourcePos, Direction.UP);
                require(current != null && current.getSlots() == 27, "Fresh running source did not rebuild its saved route");
                require(!oldSource.stopped(), "Old-source guard must not be masked by a stopped fixture");
                require(held.insertItem(0, new ItemStack(Items.IRON_INGOT, 10), false).getCount() == 10
                    && output.getStackInSlot(0).getCount() == 10, "Old running facade revived after fresh source acquired its route");
            }
            require(current.insertItem(0, new ItemStack(Items.IRON_INGOT, 10), false).isEmpty(),
                "Fresh loaded route did not reconstruct after " + part + " eviction");
            require(output.getStackInSlot(0).getCount() == 20, "Restored insertion duplicated or lost items");
        }).thenSucceed();
    }
}
