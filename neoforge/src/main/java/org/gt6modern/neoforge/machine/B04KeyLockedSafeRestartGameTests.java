// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04KeyLockedSafeGameTests.*;
import java.util.Comparator;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Three opt-in distinct dedicated-server processes, never registered in the ordinary pool. */
@EventBusSubscriber(modid = "gt6modern", bus = EventBusSubscriber.Bus.MOD)
@PrefixGameTestTemplate(false)
public final class B04KeyLockedSafeRestartGameTests {
    private static final String PROCESS = UUID.randomUUID().toString();
    private static final BlockPos BASE = new BlockPos(12800, 100, 12800), MARKER = BASE.south(4);
    private static final ChunkPos CHUNK = new ChunkPos(BASE);
    // FULL-only in process A: migration recovery must reach disk before its first ticking refund.
    private static final BlockPos COVER_POS = BASE.east(128);
    private static final ChunkPos COVER_CHUNK = new ChunkPos(COVER_POS);
    private static final AABB COVER_AREA = new AABB(COVER_POS).inflate(3);
    private static final long COVER_KEY = -992771L;
    private static final TicketType<ChunkPos> TICKET = TicketType.create("b04_key_locked_safe_restart", Comparator.comparingLong(ChunkPos::toLong));
    private static final AABB AREA = new AABB(BASE).expandTowards(12, 3, 5).inflate(3);
    private static String id(int i) { return i == 0 ? LEAD : "gt6modern:machine/storage_item/" + (3000 + i); }
    private static BlockPos pos(int i) { return BASE.east(i * 2); }
    @SubscribeEvent public static void register(RegisterGameTestsEvent event) {
        if (Boolean.getBoolean("gt6modern.keyLockedSafeRestartTests")) event.register(B04KeyLockedSafeRestartGameTests.class);
    }
    private static void retain(ServerLevel level) {
        require(!level.getForcedChunks().contains(CHUNK.toLong()), "restart chunk already force-loaded");
        level.getChunkSource().addRegionTicket(TICKET, CHUNK, 2, CHUNK); level.getChunk(CHUNK.x, CHUNK.z);
    }
    private static void retainCover(ServerLevel level, int distance) {
        require(!level.getForcedChunks().contains(COVER_CHUNK.toLong()), "migration chunk already force-loaded");
        level.getChunkSource().addRegionTicket(TICKET, COVER_CHUNK, distance, COVER_CHUNK);
        level.getChunk(COVER_CHUNK.x, COVER_CHUNK.z);
    }
    private static Container box(ServerLevel level) { return (Container) level.getBlockEntity(MARKER); }
    private static void marker(ServerLevel level, CompoundTag tag) {
        var stack = new ItemStack(Items.PAPER); stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag)); box(level).setItem(0, stack);
    }
    private static CompoundTag marker(ServerLevel level) {
        require(level.getBlockEntity(MARKER) instanceof Container, "restart marker missing");
        var data = box(level).getItem(0).get(DataComponents.CUSTOM_DATA); require(data != null, "restart data missing"); return data.copyTag();
    }
    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 150)
    public static void prepareKeyLockedSafesForRestart(GameTestHelper helper) {
        var level = helper.getLevel(); retain(level); require(level.isEmptyBlock(MARKER), "fresh restart world required");
        String run = UUID.randomUUID().toString(); var actor = player(level, BASE);
        try {
            for (int i = 0; i < 6; i++) {
                require(level.isEmptyBlock(pos(i)), "restart fixture occupied"); var host = place(level, pos(i), id(i), Direction.values()[i]);
                actor.setPos(Vec3.atCenterOf(pos(i)).add(0, 0, 2)); unlock(actor, pos(i), Direction.values()[i], 9100L + i);
                if (i % 2 == 0) unlock(actor, pos(i), Direction.values()[i], 9100L + i);
                host.keyLockedSafe().setItem(0, new ItemStack(Items.DIAMOND, i + 1));
                host.keyLockedSafe().setItem(14, B04BookshelfLifecycleGameTests.writtenBook(run + i)); host.setChanged();
            }
        } finally { close(actor); }
        level.setBlockAndUpdate(MARKER, Blocks.CHEST.defaultBlockState()); var marker = new CompoundTag();
        marker.putString("run", run); marker.putString("prepare_process", PROCESS); marker.putString("phase", "prepared"); marker(level, marker);
        verifySafes(level, marker);
        retainCover(level, 0);
        require(!level.isPositionEntityTicking(COVER_POS) && level.isEmptyBlock(COVER_POS), "migration fixture must be fresh and non-ticking");
        var legacy = place(level, COVER_POS, LEAD, Direction.NORTH);
        legacy.loadAdditional(legacyKeyedLeadCoverSave(legacy, level), level.registryAccess());
        require(legacy.keyLockedSafe().keyId() == 0 && !legacy.keyLockedSafe().opened(), "old keyed shell migration must stay closed/unbound");
        var binder = player(level, COVER_POS);
        try { unlock(binder, COVER_POS, Direction.NORTH, COVER_KEY); unlock(binder, COVER_POS, Direction.NORTH, COVER_KEY); }
        finally { close(binder); }
        requireFiveLegalKeyedCovers(legacy, Direction.NORTH);
        var pending = new CompoundTag(); legacy.saveAdditional(pending, level.registryAccess());
        require(pending.getCompound("gt6modern_machine").contains("key_locked_safe_displaced_covers", 10), "pre-restart keyed refund not pending");
        require(legacy.keyLockedSafe().keyId() == COVER_KEY && !legacy.keyLockedSafe().opened(), "binding fixture must be locked before restart");
        legacy.setChanged(); level.getChunkSource().save(true);
        com.mojang.logging.LogUtils.getLogger().info("B04_KEY_LOCKED_SAFE_RESTART_PREPARED process={} run={} safes=6; save-all flush and stop required", PROCESS, run);
        helper.succeed();
    }
    private static void verifySafes(ServerLevel level, CompoundTag marker) {
        for (int i = 0; i < 6; i++) {
            require(level.getBlockEntity(pos(i)) instanceof MachineBlockEntity, "persisted safe absent");
            var host = (MachineBlockEntity) level.getBlockEntity(pos(i));
            require(host.entry().id().toString().equals(id(i)) && host.getBlockState().getValue(KeyLockedSafeBlock.FACING) == Direction.values()[i], "identity/facing lost");
            require(host.keyLockedSafe().keyId() == 9100L + i && host.keyLockedSafe().opened() == (i % 2 != 0), "key or opened state lost");
            require(host.keyLockedSafe().getItem(0).getCount() == i + 1 && host.keyLockedSafe().getItem(0).is(Items.DIAMOND), "stored count lost");
            require(ItemStack.isSameItemSameComponents(host.keyLockedSafe().getItem(14), B04BookshelfLifecycleGameTests.writtenBook(marker.getString("run") + i)), "authored pages lost");
        }
    }
    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 150)
    public static void verifySharedLocksAfterRestartThenHarvestExactlyOnce(GameTestHelper helper) {
        var level = helper.getLevel(); retain(level); retainCover(level, 2);
        helper.startSequence().thenWaitUntil(() -> require(level.areEntitiesLoaded(CHUNK.toLong()) && level.isPositionEntityTicking(BASE)
            && level.areEntitiesLoaded(COVER_CHUNK.toLong()) && level.isPositionEntityTicking(COVER_POS)
            && looseKeyedShutters(level, COVER_POS) == 1,
            "waiting for actual restart entity accessibility and keyed cover refund")).thenExecute(() -> verifyAndHarvest(level)).thenSucceed();
    }
    private static void verifyAndHarvest(ServerLevel level) {
        var marker = marker(level);
        require(marker.getString("phase").equals("prepared") && !PROCESS.equals(marker.getString("prepare_process")), "distinct second process required");
        verifySafes(level, marker); recoverMigratedKeyedCover(level); var actor = player(level, BASE); var stranger = player(level, BASE); int slot = 1;
        try {
            var tool = wrench("wrench", "tungsten");
            for (int i = 0; i < 6; i++) {
                actor.setPos(Vec3.atCenterOf(pos(i)).add(0, 0, 2)); stranger.setPos(actor.position());
                if (i % 2 == 0) {
                    require(!click(stranger, pos(i), Direction.values()[i]).consumesAction(), "restart unlocked closed safe");
                    var protectedHost = level.getBlockEntity(pos(i)); stranger.gameMode.destroyBlock(pos(i));
                    require(level.getBlockEntity(pos(i)) == protectedHost, "restart permitted locked removal");
                    unlock(actor, pos(i), Direction.values()[i], 9100L + i);
                } else {
                    require(click(stranger, pos(i), Direction.values()[i]).consumesAction()
                        && stranger.containerMenu instanceof MechanicalSafeMenu, "restart incorrectly acquired an owner");
                    stranger.closeContainer();
                }
                actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                require(click(actor, pos(i), Direction.values()[i]).consumesAction() && actor.containerMenu instanceof MechanicalSafeMenu, "any player must access an open safe"); actor.closeContainer();
                actor.setItemInHand(InteractionHand.MAIN_HAND, tool);
                var old = (MachineBlockEntity) level.getBlockEntity(pos(i)); require(actor.gameMode.destroyBlock(pos(i)), "opened safe harvest failed");
                require(old.keyLockedSafe().takeContentsForRemoval().isEmpty(), "replayed teardown duplicated contents");
            }
            for (int i = 0; i < actor.getInventory().getContainerSize(); i++) {
                var stack = actor.getInventory().getItem(i);
                if (stack.isEmpty() || i == actor.getInventory().selected) continue;
                box(level).setItem(slot++, stack.copy()); actor.getInventory().setItem(i, ItemStack.EMPTY);
            }
        } finally { close(actor); close(stranger); }
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, AREA)) {
            require(slot < box(level).getContainerSize(), "excess restart drops"); box(level).setItem(slot++, entity.getItem().copy()); entity.discard();
        }
        verifyRecovered(level, marker.getString("run")); marker.putString("phase", "removed"); marker.putString("remove_process", PROCESS); marker(level, marker);
        com.mojang.logging.LogUtils.getLogger().info("B04_KEY_LOCKED_SAFE_RESTART_REMOVED process={} previousProcess={} run={} shells=6 diamond=21 books=6; save-all flush and stop required", PROCESS, marker.getString("prepare_process"), marker.getString("run"));
    }
    private static void recoverMigratedKeyedCover(ServerLevel level) {
        require(level.getBlockEntity(COVER_POS) instanceof MachineBlockEntity, "persisted keyed migration host missing");
        var host = (MachineBlockEntity) level.getBlockEntity(COVER_POS);
        requireFiveLegalKeyedCovers(host, Direction.NORTH);
        require(host.keyLockedSafe().keyId() == COVER_KEY && !host.keyLockedSafe().opened(), "restart refund altered saved key/closed state");
        var stranger = player(level, COVER_POS);
        try {
            require(!click(stranger, COVER_POS, Direction.NORTH).consumesAction(), "refund unlocked safe for another player");
            stranger.gameMode.destroyBlock(COVER_POS); require(level.getBlockEntity(COVER_POS) == host, "refund bypassed closed removal gate");
            unlock(stranger, COVER_POS, Direction.NORTH, COVER_KEY);
            require(click(stranger, COVER_POS, Direction.NORTH).consumesAction() && stranger.containerMenu instanceof MechanicalSafeMenu,
                "migrated front cover blocked shared key holder menu"); stranger.closeContainer();
            unlock(stranger, COVER_POS, Direction.NORTH, COVER_KEY);
        } finally { close(stranger); }
        require(looseKeyedShutters(level, COVER_POS) == 1, "restart must refund exactly one keyed front cover");
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, COVER_AREA)) {
            require(entity.getItem().is(org.gt6modern.neoforge.registration.Gt6Items.SHUTTER_COVER.get()), "unexpected migration drop");
            box(level).setItem(26, entity.getItem().copy()); entity.discard();
        }
        var saved = new CompoundTag(); host.saveAdditional(saved, level.registryAccess());
        require(!saved.getCompound("gt6modern_machine").contains("key_locked_safe_displaced_covers"), "refunded keyed cover still pending");
    }

    private static void verifyRecovered(ServerLevel level, String run) {
        int diamonds = 0, books = 0, shells = 0, refundedCovers = 0; int[] bookCounts = new int[6], shellCounts = new int[6];
        for (int slot = 1; slot < box(level).getContainerSize(); slot++) {
            ItemStack stack = box(level).getItem(slot); if (stack.isEmpty()) continue;
            if (stack.is(org.gt6modern.neoforge.registration.Gt6Items.SHUTTER_COVER.get())) { refundedCovers += stack.getCount(); continue; }
            if (stack.is(Items.DIAMOND)) { diamonds += stack.getCount(); continue; }
            if (stack.is(Items.WRITTEN_BOOK)) {
                boolean match = false; for (int i = 0; i < 6; i++) if (ItemStack.isSameItemSameComponents(stack, B04BookshelfLifecycleGameTests.writtenBook(run + i))) { match = true; bookCounts[i] += stack.getCount(); }
                require(match, "restart changed authored book"); books += stack.getCount(); continue;
            }
            boolean safe = false; for (int i = 0; i < 6; i++) if (ItemStack.isSameItemSameComponents(stack, item(id(i)))) { safe = true; shellCounts[i] += stack.getCount(); }
            require(safe, "unexpected or lock-bearing shell"); shells += stack.getCount();
        }
        for (int i = 0; i < 6; i++) require(bookCounts[i] == 1 && shellCounts[i] == 1, "restart lost or duplicated material/book identity " + i);
        require(refundedCovers == 1, "migrated keyed cover lost or duplicated after restart");
        require(diamonds == 21 && books == 6 && shells == 6, "restart recovery accounting mismatch " + diamonds + "/" + books + "/" + shells);
    }
    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 150)
    public static void verifyThirdProcessHasNoDuplicateRemovalOrLockBearingItems(GameTestHelper helper) {
        var level = helper.getLevel(); retain(level); retainCover(level, 2); var marker = marker(level);
        require(marker.getString("phase").equals("removed") && !PROCESS.equals(marker.getString("remove_process")) && !PROCESS.equals(marker.getString("prepare_process")), "distinct third process required");
        helper.startSequence().thenWaitUntil(() -> require(level.areEntitiesLoaded(CHUNK.toLong()) && level.isPositionEntityTicking(BASE)
            && level.areEntitiesLoaded(COVER_CHUNK.toLong()) && level.isPositionEntityTicking(COVER_POS),
            "waiting for third-process entity accessibility")).thenExecuteFor(20, () -> {
            for (int i = 0; i < 6; i++) require(level.isEmptyBlock(pos(i)), "removed safe reappeared");
            require(level.getBlockEntity(COVER_POS) instanceof MachineBlockEntity, "third-process migrated keyed host absent");
            var migrated = (MachineBlockEntity) level.getBlockEntity(COVER_POS);
            requireFiveLegalKeyedCovers(migrated, Direction.NORTH);
            require(migrated.keyLockedSafe().keyId() == COVER_KEY && !migrated.keyLockedSafe().opened(), "third-process refund changed lock");
            require(level.getEntitiesOfClass(ItemEntity.class, COVER_AREA).isEmpty(), "migration refund replayed on third process");
            require(level.getEntitiesOfClass(ItemEntity.class, AREA).isEmpty(), "removal replayed drops"); verifyRecovered(level, marker.getString("run"));
        }).thenExecute(() -> com.mojang.logging.LogUtils.getLogger().info("B04_KEY_LOCKED_SAFE_RESTART_VERIFIED process={} previousProcess={} run={} duplicateDrops=false", PROCESS, marker.getString("remove_process"), marker.getString("run"))).thenSucceed();
    }
}
