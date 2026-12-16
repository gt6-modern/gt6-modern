// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03AxleLifecycleGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String PROCESS = UUID.randomUUID().toString();
    private static final BlockPos RESTART = new BlockPos(45216, 200, 45216);
    private static final BlockPos MARKER = RESTART.south(3);
    private static final EnergyPacket PACKET = new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, -16, 1);
    private static void require(boolean okay, String message) {
        if (!okay) throw new GameTestAssertException(message);
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 650, batch = "b03_axle_lifecycle")
    public void physicalUnloadRestoresConnectionsButRevokesOldHandler(GameTestHelper helper) {
        var level = helper.getLevel(); var cache = level.getChunkSource();
        BlockPos far = new BlockPos(45184, 200, 45184); ChunkPos chunk = new ChunkPos(far);
        require(!level.getForcedChunks().contains(chunk.toLong()), "fixture already forced");
        cache.getChunk(chunk.x, chunk.z, ChunkStatus.FULL, true);
        require(level.isEmptyBlock(far), "fixture occupied");
        AtomicBoolean cleaned = new AtomicBoolean();
        helper.testInfo.addListener(new GameTestListener() {
            private void cleanup() {
                if (!cleaned.compareAndSet(false, true)) return;
                cache.getChunk(chunk.x, chunk.z, ChunkStatus.FULL, true);
                level.setBlockAndUpdate(far, Blocks.AIR.defaultBlockState());
                level.setChunkForced(chunk.x, chunk.z, false);
            }
            @Override public void testStructureLoaded(GameTestInfo info) {}
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { cleanup(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { cleanup(); }
            @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) { cleanup(); }
        });
        level.setBlockAndUpdate(far, B03AxleTransferGameTests.axle(24810, Direction.EAST));
        var old = (CatalogTransportBlockEntity) level.getBlockEntity(far);
        var cached = old.nativeEnergyHandler(Direction.WEST);
        CompoundTag saved = old.saveWithoutMetadata(level.registryAccess());
        require(saved.getCompound("gt6modern_axle").getInt("connections") == 48, "explicit east-west mask missing");
        cache.save(true);
        helper.startSequence().thenWaitUntil(() -> {
            require(cache.getChunkNow(chunk.x, chunk.z) == null && old.isRemoved(), "waiting for physical eviction");
        }).thenExecute(() -> {
            require(cached.receive(PACKET, false).acceptedPackets() == 0, "stale unloaded handle accepted");
            require(cache.getChunkNow(chunk.x, chunk.z) == null, "stale access loaded chunk");
        }).thenIdle(25).thenExecute(() -> {
            cache.getChunk(chunk.x, chunk.z, ChunkStatus.FULL, true);
            require(level.getBlockEntity(far) instanceof CatalogTransportBlockEntity fresh && fresh != old,
                "reload reused stale owner");
            var fresh = (CatalogTransportBlockEntity) level.getBlockEntity(far);
            require(fresh.axleRuntime().connections() == 48, "configured mask lost on reload");
            require(GameTestAssertions.present(fresh.axleRotationReading(), "B03AxleLifecycleGameTests.java:74: fresh.axleRotationReading()").value() == 0, "reload invented telemetry");
            require(cached.receive(PACKET, true).acceptedPackets() == 0, "stale handle reattached");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void futureAxleSavePreservesPaidCoversAndBlocksDestruction(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 2, 3);
        helper.setBlock(pos, B03AxleTransferGameTests.axle(24810, Direction.NORTH));
        var owner = (CatalogTransportBlockEntity) helper.getBlockEntity(pos);
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(helper.absolutePos(pos).getCenter().add(2, 0, 0));
        var coverItem = org.gt6modern.neoforge.registration.Gt6Items.REDSTONE_EMITTER_COVER.get();
        var paid = new ItemStack(coverItem);
        var hit = new net.minecraft.world.phys.BlockHitResult(helper.absolutePos(pos).getCenter().add(0, .5, 0),
            Direction.UP, helper.absolutePos(pos), false);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, paid);
        owner.getBlockState().useItemOn(paid, helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        require(paid.isEmpty() && owner.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.UP).isPresent(),
            "real paid cover installation failed");
        var installed = owner.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.UP).orElseThrow();
        CompoundTag valid = owner.saveWithoutMetadata(helper.getLevel().registryAccess());
        CompoundTag raw = valid.copy();
        raw.getCompound("gt6modern_axle").putInt("schema", 900);
        owner.loadWithComponents(raw, helper.getLevel().registryAccess());
        require(owner.hasUnreadableAxleState(), "future axle schema not quarantined");
        CompoundTag kept = owner.saveWithoutMetadata(helper.getLevel().registryAccess());
        require(raw.get("gt6modern_axle").equals(kept.get("gt6modern_axle"))
            && raw.get("gt6modern_attachments").equals(kept.get("gt6modern_attachments")), "opaque state or paid covers lost");
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        require(owner.getBlockState().useWithoutItem(helper.getLevel(), player, hit) == net.minecraft.world.InteractionResult.FAIL,
            "opaque empty-hand cover removal allowed");
        require(player.getInventory().countItem(coverItem) == 0
            && owner.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.UP).isPresent(),
            "quarantine returned a duplicate paid cover");
        player.setShiftKeyDown(false);
        require(owner.getBlockState().useWithoutItem(helper.getLevel(), player, hit) == net.minecraft.world.InteractionResult.FAIL,
            "opaque empty-hand cover configuration allowed");
        var another = new ItemStack(coverItem);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, another);
        var downHit = new net.minecraft.world.phys.BlockHitResult(helper.absolutePos(pos).getCenter().add(0, -.5, 0),
            Direction.DOWN, helper.absolutePos(pos), false);
        require(owner.getBlockState().useItemOn(another, helper.getLevel(), player,
            net.minecraft.world.InteractionHand.MAIN_HAND, downHit) == net.minecraft.world.ItemInteractionResult.FAIL,
            "opaque item cover installation allowed");
        require(another.getCount() == 1 && owner.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.DOWN).isEmpty(),
            "quarantine consumed or installed another paid cover");
        require(owner.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.UP).orElseThrow().equals(installed),
            "interaction changed live paid cover state");
        require(kept.equals(owner.saveWithoutMetadata(helper.getLevel().registryAccess())),
            "interaction changed opaque snapshot");
        require(!owner.getBlockState().getBlock().onDestroyedByPlayer(owner.getBlockState(), helper.getLevel(),
            helper.absolutePos(pos), player, true, owner.getBlockState().getFluidState()), "opaque player break allowed");
        require(owner.nativeEnergyHandler(Direction.NORTH).receive(PACKET, false).acceptedPackets() == 0,
            "opaque axle accepted RU");
        // A partial incoming owner must not swallow the paid live cover or become valid legacy on reload.
        for (boolean marked : new boolean[]{false, true}) {
            owner.loadWithComponents(valid, helper.getLevel().registryAccess());
            require(!owner.hasUnreadableAxleState(), "complete replacement failed to recover paid owner");
            CompoundTag partial = valid.copy();
            partial.remove("gt6modern_axle"); partial.remove("gt6modern_attachments");
            if (marked) partial.putString("gt6modern_axle_quarantined", "opaque future rejection marker");
            owner.loadWithComponents(partial, helper.getLevel().registryAccess());
            require(owner.hasUnreadableAxleState(), "missing paid owner fields were accepted");
            CompoundTag rejected = owner.saveWithoutMetadata(helper.getLevel().registryAccess());
            require(rejected.contains("gt6modern_axle_quarantined")
                && valid.get("gt6modern_attachments").equals(rejected.get("gt6modern_attachments")),
                "partial rejection swallowed paid attachment ownership");
            if (marked) require(partial.get("gt6modern_axle_quarantined").equals(rejected.get("gt6modern_axle_quarantined")),
                "incoming marker value or type changed");
            var fresh = new CatalogTransportBlockEntity(helper.absolutePos(pos), owner.getBlockState());
            fresh.loadWithComponents(rejected, helper.getLevel().registryAccess());
            require(fresh.hasUnreadableAxleState()
                && rejected.equals(fresh.saveWithoutMetadata(helper.getLevel().registryAccess())),
                "fresh owner legitimized or changed opaque paid fallback");
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setShiftKeyDown(true);
            require(owner.getBlockState().useWithoutItem(helper.getLevel(), player, hit) == net.minecraft.world.InteractionResult.FAIL
                && player.getInventory().countItem(coverItem) == 0, "partial quarantine returned a duplicate cover");
            fresh.loadWithComponents(valid, helper.getLevel().registryAccess());
            require(!fresh.hasUnreadableAxleState()
                && !fresh.saveWithoutMetadata(helper.getLevel().registryAccess()).contains("gt6modern_axle_quarantined")
                && fresh.attachments().attachment(org.gt6modern.core.attachment.AttachmentSide.UP).orElseThrow().equals(installed),
                "full valid replacement did not recover the original paid cover");
        }
        helper.succeed();
    }

    /** Invoke separately in process A, save-all flush, stop; methods below require distinct processes B and C. */
    @GameTest(template = TEMPLATE, manualOnly = true, timeoutTicks = 80)
    public void prepareAxleRestart(GameTestHelper helper) {
        ServerLevel level = helper.getLevel(); retain(level);
        require(level.isEmptyBlock(RESTART) && level.isEmptyBlock(MARKER), "restart fixture requires fresh disposable world");
        level.setBlockAndUpdate(MARKER, Blocks.CHEST.defaultBlockState());
        level.setBlockAndUpdate(RESTART, B03AxleTransferGameTests.axle(24810, Direction.EAST));
        CompoundTag marker = new CompoundTag(); marker.putString("phase", "prepared");
        marker.putString("prepare", PROCESS); marker.putString("run", UUID.randomUUID().toString());
        writeMarker(level, marker);
        helper.startSequence().thenWaitUntil(() -> {
            require(level.areEntitiesLoaded(ChunkPos.asLong(RESTART)) && level.isPositionEntityTicking(RESTART),
                "waiting for restart chunk entity tracking");
            require(level.getBlockEntity(RESTART) instanceof CatalogTransportBlockEntity owner && owner.observedServerTicks() > 0,
                "waiting for a natural axle tick");
        }).thenExecute(() -> {
            var owner = (CatalogTransportBlockEntity) level.getBlockEntity(RESTART);
            var receipt = owner.nativeEnergyHandler(Direction.WEST).receive(PACKET, false);
            require(receipt.acceptedPackets() == 1,
                "restart setup spin-up not consumed: ticks=" + owner.observedServerTicks()
                    + " owner=" + (level.getBlockEntity(RESTART) == owner) + " removed=" + owner.isRemoved()
                    + " connected=" + owner.axleRuntime().connected(Direction.WEST)
                    + " allowed=" + owner.axleRuntime().allows(Direction.WEST)
                    + " loaded=" + level.areEntitiesLoaded(ChunkPos.asLong(RESTART))
                    + " ticking=" + level.isPositionEntityTicking(RESTART));
        }).thenIdle(1).thenExecute(() -> {
            var owner = (CatalogTransportBlockEntity) level.getBlockEntity(RESTART);
            require(GameTestAssertions.present(owner.axleRotationReading(), "B03AxleLifecycleGameTests.java:190: owner.axleRotationReading()").value() == 16, "actual prepare transfer missing");
            level.getChunkSource().save(true);
            com.mojang.logging.LogUtils.getLogger().info("B03_AXLE_RESTART_PREPARED process={} run={}", PROCESS, marker.getString("run"));
        }).thenSucceed();
    }
    @GameTest(template = TEMPLATE, manualOnly = true, timeoutTicks = 80)
    public void verifyAxleRestartAndRemove(GameTestHelper helper) {
        ServerLevel level = helper.getLevel(); retain(level); CompoundTag marker = readMarker(level);
        require(marker.getString("phase").equals("prepared") && !marker.getString("prepare").isEmpty()
            && !marker.getString("prepare").equals(PROCESS), "restart needs independent process A/B");
        // Loaded block data is not yet an accessible entity section after a cold restart.
        helper.startSequence().thenWaitUntil(() -> require(
            level.areEntitiesLoaded(ChunkPos.asLong(RESTART)) && level.isPositionEntityTicking(RESTART),
            "waiting for restart chunk entity tracking")).thenExecute(() -> {
            var owner = (CatalogTransportBlockEntity) level.getBlockEntity(RESTART);
            require(owner != null && owner.axleRuntime().connections() == 48, "restart lost connection mask");
            require(GameTestAssertions.present(owner.axleRotationReading(), "B03AxleLifecycleGameTests.java:206: owner.axleRotationReading()").value() == 0, "restart restored transient energy counter");
            var cached = owner.nativeEnergyHandler(Direction.WEST);
            var item = owner.getBlockState().getBlock().asItem();
            level.destroyBlock(RESTART, true);
            require(cached.receive(PACKET, false).acceptedPackets() == 0, "removed restart handle still live");
            var drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(RESTART).inflate(2));
            long count = drops.stream().filter(drop -> drop.getItem().is(item)).mapToLong(drop -> drop.getItem().getCount()).sum();
            com.mojang.logging.LogUtils.getLogger().info(
                "B03_AXLE_RESTART_DROP count={} entities={} source={} loaded={} ticking={}", count,
                drops.stream().map(drop -> drop.getItem() + " at " + drop.position()).toList(), RESTART,
                level.areEntitiesLoaded(ChunkPos.asLong(RESTART)), level.isPositionEntityTicking(RESTART));
            require(count == 1, "restart destruction must yield one axle; observed " + count);
            ((Container) level.getBlockEntity(MARKER)).setItem(1, new ItemStack(item));
            drops.forEach(net.minecraft.world.entity.item.ItemEntity::discard);
            marker.putString("remove", PROCESS); marker.putString("phase", "removed"); writeMarker(level, marker);
        }).thenIdle(10).thenExecute(() -> {
            require(level.isEmptyBlock(RESTART), "removed axle reappeared");
            level.getChunkSource().save(true);
            com.mojang.logging.LogUtils.getLogger().info("B03_AXLE_RESTART_REMOVED process={} run={}", PROCESS, marker.getString("run"));
        }).thenSucceed();
    }
    @GameTest(template = TEMPLATE, manualOnly = true, timeoutTicks = 50)
    public void verifySecondAxleRestartNoReplay(GameTestHelper helper) {
        ServerLevel level = helper.getLevel(); retain(level); CompoundTag marker = readMarker(level);
        require(marker.getString("phase").equals("removed") && !marker.getString("remove").isEmpty()
            && !marker.getString("remove").equals(PROCESS) && !marker.getString("prepare").equals(PROCESS),
            "restart verification needs independent process C");
        helper.startSequence().thenWaitUntil(() -> require(
            level.areEntitiesLoaded(ChunkPos.asLong(RESTART)) && level.isPositionEntityTicking(RESTART),
            "waiting for second-restart entity tracking")).thenIdle(15).thenExecute(() -> {
            require(level.isEmptyBlock(RESTART), "removed axle restored after second restart");
            require(((Container) level.getBlockEntity(MARKER)).getItem(1).getCount() == 1, "recovered axle lost or duplicated");
            require(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(RESTART).inflate(2)).isEmpty(),
                "second restart replayed axle drops");
            com.mojang.logging.LogUtils.getLogger().info("B03_AXLE_RESTART_COMPLETE process={} run={}", PROCESS, marker.getString("run"));
        }).thenSucceed();
    }
    private static void retain(ServerLevel level) {
        ChunkPos chunk = new ChunkPos(RESTART); level.setChunkForced(chunk.x, chunk.z, true);
        level.getChunk(chunk.x, chunk.z);
    }
    private static void writeMarker(ServerLevel level, CompoundTag data) {
        ItemStack token = new ItemStack(Items.PAPER); token.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        ((Container) level.getBlockEntity(MARKER)).setItem(0, token);
    }
    private static CompoundTag readMarker(ServerLevel level) {
        require(level.getBlockEntity(MARKER) instanceof Container, "restart marker missing");
        return ((Container) level.getBlockEntity(MARKER)).getItem(0).getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }
}
