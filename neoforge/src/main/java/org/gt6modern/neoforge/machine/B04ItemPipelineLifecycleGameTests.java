// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04ItemPipelineTestSupport.*;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.Ticket;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.SortedArraySet;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import org.gt6modern.core.machine.LongDistancePipelineNetwork.Medium;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04ItemPipelineLifecycleGameTests {
    @GameTest(template = TEMPLATE)
    public void heldItemFacadeTracksOutputReplacementReceiverRotationAndSourceReplacement(GameTestHelper helper) {
        var fixture = line(helper);
        var held = cap(helper, fixture.source(), Direction.DOWN);
        var oldChest = (ChestBlockEntity) helper.getBlockEntity(fixture.output());
        require(held.insertItem(0, new ItemStack(Items.STONE, 2), false).isEmpty(), "Initial route failed");
        helper.setBlock(fixture.output(), Blocks.AIR);
        require(held.getSlots() == 0 && held.insertItem(0, new ItemStack(Items.STONE), false).getCount() == 1,
            "Held facade retained removed output capability");
        helper.setBlock(fixture.output(), Blocks.CHEST);
        var newChest = (ChestBlockEntity) helper.getBlockEntity(fixture.output());
        require(newChest != oldChest && oldChest.isRemoved(), "Output fixture did not replace the BE");
        require(held.insertItem(0, new ItemStack(Items.STONE, 3), false).isEmpty()
            && newChest.getItem(0).getCount() == 3, "Held facade did not bind new output capability");
        helper.setBlock(fixture.target(), endpoint().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        require(held.getSlots() == 0, "Receiver rotation left stale route active");
        helper.setBlock(fixture.target(), endpoint().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        require(held.getSlots() == 27, "Restored receiver facing was not rediscovered");
        var oldSource = endpoint(helper, fixture.source());
        helper.setBlock(fixture.source(), Blocks.AIR);
        helper.setBlock(fixture.source(), endpoint().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        require(oldSource.isRemoved() && endpoint(helper, fixture.source()) != oldSource, "Source fixture did not replace the BE");
        require(held.getSlots() == 0 && held.insertItem(0, new ItemStack(Items.STONE), false).getCount() == 1,
            "Old source facade wrote through a replacement host");
        require(cap(helper, fixture.source(), Direction.UP).insertItem(0, new ItemStack(Items.STONE), false).isEmpty()
            && newChest.getItem(0).getCount() == 4, "Fresh source failed to reconstruct exclusive claim");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void savedItemHintAndStopRebuildOnlyAgainstCurrentSegmentAndEntities(GameTestHelper helper) {
        var fixture = line(helper);
        var source = endpoint(helper, fixture.source());
        var held = cap(helper, fixture.source(), Direction.NORTH);
        require(held.insertItem(0, new ItemStack(Items.IRON_INGOT, 2), false).isEmpty(), "Initial route failed");
        source.setStopped(true);
        var registries = helper.getLevel().registryAccess();
        var saved = source.saveWithFullMetadata(registries);
        require(source.targetHint().orElseThrow().equals(helper.absolutePos(fixture.target())), "Real route never produced its target hint");
        var decoded = BlockEntity.loadStatic(source.getBlockPos(), source.getBlockState(), saved, registries);
        require(decoded instanceof LongDistanceItemPipelineBlockEntity, "Registered world save did not decode dedicated endpoint");
        require(((LongDistanceItemPipelineBlockEntity) decoded).stopped(), "World save lost stopped state");
        helper.setBlock(fixture.source(), Blocks.AIR);
        helper.setBlock(fixture.segment(), Blocks.AIR);
        helper.setBlock(fixture.source(), endpoint().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        var restored = endpoint(helper, fixture.source()); restored.loadWithComponents(saved, registries);
        require(restored != source && restored.stopped() && restored.targetHint().equals(source.targetHint()), "Fresh BE lost world stop/hint");
        var fresh = cap(helper, fixture.source(), Direction.NORTH);
        require(fresh.getSlots() == 0 && held.getSlots() == 0, "Restored stop or removed source was bypassed");
        restored.setStopped(false);
        require(fresh.getSlots() == 0, "Saved hint granted a route through a missing segment");
        helper.setBlock(fixture.segment(), segment());
        require(fresh.insertItem(0, new ItemStack(Items.IRON_INGOT, 3), false).isEmpty(), "Current loaded graph did not rebuild the claim");
        require(((ChestBlockEntity) helper.getBlockEntity(fixture.output())).getItem(0).getCount() == 5,
            "World roundtrip duplicated or lost remote contents");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void breakingItemEndpointDropsOnlyItsBlockAndNeverTheRemoteInventory(GameTestHelper helper) {
        var fixture = line(helper);
        var held = cap(helper, fixture.source(), Direction.UP);
        require(held.insertItem(0, new ItemStack(Items.ENDER_PEARL, 9), false).isEmpty(), "Initial route failed");
        BlockPos source = helper.absolutePos(fixture.source());
        require(helper.getLevel().destroyBlock(source, true), "Actual source destruction failed");
        int blocks = 0;
        for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(source).inflate(2))) {
            require(!item.getItem().is(Items.ENDER_PEARL), "Endpoint destruction cloned remote contents into drops");
            if (item.getItem().is(endpoint().asItem())) blocks += item.getItem().getCount();
        }
        require(blocks == 1, "Endpoint did not retain its ordinary single self drop");
        require(((ChestBlockEntity) helper.getBlockEntity(fixture.output())).getItem(0).getCount() == 9,
            "Endpoint destruction changed remote inventory");
        require(held.extractItem(0, 9, false).isEmpty() && held.getSlots() == 0, "Destroyed endpoint retained remote access");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void cyclicItemPipelineOutputsTerminateWithoutInventingInventoryOrAcceptance(GameTestHelper helper) {
        for (int x : new int[]{1, 2, 5, 6}) helper.setBlock(new BlockPos(x, 2, 2),
            endpoint().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.setBlock(new BlockPos(3, 2, 2), segment()); helper.setBlock(new BlockPos(4, 2, 2), segment());
        for (int x = 0; x <= 7; x++) helper.setBlock(new BlockPos(x, 2, 4), segment());
        for (int x : new int[]{0, 7}) {
            helper.setBlock(new BlockPos(x, 2, 2), segment()); helper.setBlock(new BlockPos(x, 2, 3), segment());
        }
        var handler = cap(helper, new BlockPos(2, 2, 2), Direction.UP);
        ItemStack offered = new ItemStack(Items.DIAMOND, 5);
        require(handler.getSlots() == 0 && handler.getStackInSlot(0).isEmpty(), "Cyclic route fabricated inventory");
        require(handler.insertItem(0, offered, false).getCount() == 5 && offered.getCount() == 5,
            "Cyclic route fabricated item acceptance");
        require(handler.extractItem(0, 5, false).isEmpty(), "Cyclic endpoint extracted items");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void initiallyUnavailableItemFrontierRecoversWithoutPhysicalChunkReload(GameTestHelper helper) {
        var level = helper.getLevel();
        var cache = level.getChunkSource();
        var origin = helper.absolutePos(BlockPos.ZERO);
        var near = new ChunkPos((origin.getX() >> 4) + 2048, (origin.getZ() >> 4) + 2048);
        var far = new ChunkPos(near.x + 1, near.z);
        var sourcePos = new BlockPos(near.getMinBlockX() + 13, level.getMaxBuildHeight() - 12, near.getMinBlockZ() + 8);
        var frontierPos = sourcePos.east(3);
        var targetPos = frontierPos.east();
        var outputPos = targetPos.east();
        var ticket = TicketType.create("gt6modern_item_pipeline_frontier_test", Comparator.comparingLong(ChunkPos::toLong));
        var events = new FrontierChunkEvents(level, far);
        var placed = new ArrayList<BlockPos>();
        var cleaned = new AtomicBoolean();
        Runnable cleanup = () -> {
            if (!cleaned.compareAndSet(false, true)) return;
            NeoForge.EVENT_BUS.unregister(events);
            try {
                // Cleanup can load chunks after the observation window, including on a failed assertion.
                for (var pos : placed) {
                    level.getChunkAt(pos);
                    if (level.getBlockEntity(pos) instanceof Container inventory) inventory.clearContent();
                    level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                }
            } finally {
                cache.removeRegionTicket(ticket, near, 0, near);
                cache.removeRegionTicket(ticket, far, 0, far);
            }
        };
        helper.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) { }
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { cleanup.run(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { cleanup.run(); }
            @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo next, GameTestRunner runner) { cleanup.run(); }
        });
        require(!level.getForcedChunks().contains(near.toLong()) && !level.getForcedChunks().contains(far.toLong()),
            "Frontier fixture must not overlap existing forced chunks");
        NeoForge.EVENT_BUS.register(events);
        cache.addRegionTicket(ticket, near, 0, near);
        cache.addRegionTicket(ticket, far, 0, far);
        level.getChunk(near.x, near.z);
        level.getChunk(far.x, far.z);
        var state = endpoint().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST);
        for (var pos : new BlockPos[]{sourcePos, sourcePos.east(), sourcePos.east(2), frontierPos, targetPos, outputPos}) {
            require(level.getBlockState(pos).isAir(), "Frontier fixture would overwrite non-air at " + pos);
            placed.add(pos);
            level.setBlockAndUpdate(pos, pos.equals(sourcePos) || pos.equals(targetPos) ? state
                : pos.equals(outputPos) ? Blocks.CHEST.defaultBlockState() : segment().defaultBlockState());
        }
        var originalNear = cache.getChunkNow(near.x, near.z);
        var originalFar = cache.getChunkNow(far.x, far.z);
        var originalSource = (LongDistanceItemPipelineBlockEntity) level.getBlockEntity(sourcePos);
        var originalTarget = (LongDistanceItemPipelineBlockEntity) level.getBlockEntity(targetPos);
        var chest = (ChestBlockEntity) level.getBlockEntity(outputPos);
        require(originalNear != null && originalFar != null && originalSource != null && originalTarget != null && chest != null,
            "Frontier fixture did not create actual chunks and block entities");
        chest.setItem(0, new ItemStack(Items.IRON_INGOT, 5));
        var held = level.getCapability(Capabilities.ItemHandler.BLOCK, sourcePos, Direction.UP);
        require(held != null && originalSource.targetHint().isEmpty(), "Fixture queried its route before the unavailable frontier");
        int initialLoads = events.loads;
        int initialUnloads = events.unloads;
        // A neighboring radius-zero ticket retains the physical far chunk, but does not make it FULL.
        cache.removeRegionTicket(ticket, far, 0, far);
        var cached = new Discovery[1];
        long[] started = {-1};
        int[] observations = {0};
        helper.startSequence().thenWaitUntil(() -> {
            require(!level.hasChunkAt(frontierPos) && cache.getChunkNow(far.x, far.z) == null,
                "Far chunk has not naturally lost FULL ticket accessibility");
            assertNoFrontierTickets(level, far);
        }).thenExecute(() -> {
            require(!originalTarget.isRemoved() && originalFar.getBlockEntities().get(targetPos) == originalTarget,
                "Adjacent ticket did not retain the physical target BE");
            require(events.loads == initialLoads && events.unloads == initialUnloads, "Non-FULL transition physically reloaded the chunk");
            require(originalSource.targetHint().isEmpty(), "Source performed a route query before this first scan");
            require(held.getSlots() == 0, "First real scan crossed an unavailable frontier");
            cached[0] = discovery(level, sourcePos);
            require(cached[0].scanned() != null && cached[0].unavailable() != null
                && cached[0].unavailable().contains(frontierPos), "First discovery did not record the actual unavailable frontier");
            require(!cached[0].unloadedChunks().contains(far.toLong()), "Fixture used a physical-unload marker instead of ticket accessibility");
            started[0] = level.getGameTime();
        }).thenExecuteFor(45, () -> {
            require(!level.hasChunkAt(frontierPos) && cache.getChunkNow(far.x, far.z) == null,
                "Held item query made the unavailable chunk FULL");
            require(cache.getChunkNow(near.x, near.z) == originalNear && !originalSource.isRemoved(),
                "Source fixture changed during the unavailable window");
            require(!originalTarget.isRemoved() && originalFar.getBlockEntities().get(targetPos) == originalTarget
                && originalFar.getBlockEntities().get(outputPos) == chest, "Physical far chunk or entities changed during ticket-only outage");
            require(events.loads == initialLoads && events.unloads == initialUnloads, "Unexpected physical chunk event during unavailable window");
            var sample = new ItemStack(Items.IRON_INGOT, 7);
            require(held.getSlots() == 0 && held.getStackInSlot(0).isEmpty(), "Unavailable route exposed inventory");
            require(ItemStack.matches(held.insertItem(0, sample, true), sample)
                && ItemStack.matches(held.insertItem(0, sample, false), sample)
                && sample.getCount() == 7 && chest.getItem(0).getCount() == 5, "Unavailable route accepted, lost or duplicated items");
            var current = discovery(level, sourcePos);
            require(current.scanned() == cached[0].scanned() && current.unavailable() == cached[0].unavailable(),
                "Unchanged unavailable frontier rescanned each query");
            require(!level.hasChunkAt(frontierPos) && !level.getForcedChunks().contains(far.toLong()),
                "Item query force-loaded the frontier");
            assertNoFrontierTickets(level, far);
            observations[0]++;
        }).thenExecute(() -> {
            require(observations[0] >= 45 && level.getGameTime() - started[0] >= 45,
                "Required 45 observations over 45 natural world ticks");
            cache.addRegionTicket(ticket, far, 0, far);
        }).thenWaitUntil(() -> {
            require(level.hasChunkAt(frontierPos) && cache.getChunkNow(far.x, far.z) == originalFar,
                "Ticket recovery did not make the same physical chunk accessible");
        }).thenExecute(() -> {
            require(originalFar.getBlockEntities().get(targetPos) == originalTarget && !originalTarget.isRemoved()
                && originalFar.getBlockEntities().get(outputPos) == chest, "Ticket recovery replaced the original entities");
            require(events.loads == initialLoads && events.unloads == initialUnloads, "Recovery relied on a fresh physical ChunkEvent.Load");
            var before = discovery(level, sourcePos);
            require(before.scanned() == cached[0].scanned() && before.unavailable() == cached[0].unavailable()
                && before.unavailable().contains(frontierPos), "An event or endpoint change invalidated the cache before its frontier recheck");
            var current = level.getCapability(Capabilities.ItemHandler.BLOCK, sourcePos, Direction.UP);
            require(current == held && current.getSlots() == 27, "Current held capability did not recover from the cached unavailable frontier");
            var refreshed = discovery(level, sourcePos);
            require(refreshed.scanned() != before.scanned() && refreshed.unavailable() != before.unavailable()
                && !refreshed.unavailable().contains(frontierPos), "refreshDiscovery did not replace the now-accessible frontier scan");
            var sample = new ItemStack(Items.IRON_INGOT, 7);
            require(current.insertItem(0, sample, true).isEmpty() && chest.getItem(0).getCount() == 5,
                "Recovered simulation changed real inventory");
            require(current.insertItem(0, sample, false).isEmpty() && sample.getCount() == 7
                && chest.getItem(0).getCount() == 12, "Recovered route failed exact 5 + 7 item conservation");
            require(events.loads == initialLoads && events.unloads == initialUnloads
                && cache.getChunkNow(far.x, far.z) == originalFar, "Transfer secretly reloaded the physical chunk");
        }).thenSucceed();
    }

    private record Discovery(Set<BlockPos> scanned, Set<BlockPos> unavailable, Set<Long> unloadedChunks) { }

    @SuppressWarnings("unchecked")
    private static Discovery discovery(ServerLevel level, BlockPos source) {
        try {
            Field all = LongDistancePipelines.class.getDeclaredField("NETWORKS");
            all.setAccessible(true);
            var media = (Map<?, ?>) ((Map<?, ?>) all.get(null)).get(level);
            require(media != null && media.get(Medium.ITEM) != null, "Real query did not create the item loaded-network state");
            Object loaded = media.get(Medium.ITEM);
            Field scanned = loaded.getClass().getDeclaredField("scanned"); scanned.setAccessible(true);
            Field unavailable = loaded.getClass().getDeclaredField("unavailable"); unavailable.setAccessible(true);
            Field unloaded = loaded.getClass().getDeclaredField("unloadedChunks"); unloaded.setAccessible(true);
            return new Discovery(((Map<BlockPos, Set<BlockPos>>) scanned.get(loaded)).get(source),
                ((Map<BlockPos, Set<BlockPos>>) unavailable.get(loaded)).get(source), (Set<Long>) unloaded.get(loaded));
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not inspect actual pipeline discovery state", exception);
        }
    }

    @SuppressWarnings("unchecked")
    private static void assertNoFrontierTickets(ServerLevel level, ChunkPos chunk) {
        try {
            Field managerField = ServerChunkCache.class.getDeclaredField("distanceManager");
            managerField.setAccessible(true);
            DistanceManager manager = (DistanceManager) managerField.get(level.getChunkSource());
            Field ticketsField = DistanceManager.class.getDeclaredField("tickets"); ticketsField.setAccessible(true);
            Map<Long, SortedArraySet<Ticket<?>>> tickets = (Map<Long, SortedArraySet<Ticket<?>>>) ticketsField.get(manager);
            SortedArraySet<Ticket<?>> found = tickets.get(chunk.toLong());
            require(found == null || found.isEmpty(), "Unavailable frontier acquired a direct ticket: " + found);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not inspect actual frontier tickets", exception);
        }
    }

    public static final class FrontierChunkEvents {
        private final ServerLevel level;
        private final ChunkPos chunk;
        private int loads;
        private int unloads;
        private FrontierChunkEvents(ServerLevel level, ChunkPos chunk) { this.level = level; this.chunk = chunk; }
        @SubscribeEvent public void loaded(ChunkEvent.Load event) {
            if (event.getLevel() == level && event.getChunk().getPos().equals(chunk)) loads++;
        }
        @SubscribeEvent public void unloaded(ChunkEvent.Unload event) {
            if (event.getLevel() == level && event.getChunk().getPos().equals(chunk)) unloads++;
        }
    }
}
