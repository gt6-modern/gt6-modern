// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04KeyLockedSafeGameTests.*;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemStackHandler;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04KeyLockedSafeLifecycleGameTests {
    @GameTest(template = TEMPLATE, timeoutTicks = 150)
    public static void sixtyMaterialWorldStatesKeepBothLockFieldsAndAllFifteenComponentSlots(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            int index = 0;
            for (var entry : entries()) {
                var host = place(level, pos, entry.id().toString(), Direction.values()[index++ % 6]);
                unlock(actor, pos, Direction.DOWN, 9000L + index);
                if (index % 2 == 0) unlock(actor, pos, Direction.UP, 9000L + index);
                for (int slot = 0; slot < 15; slot++) host.keyLockedSafe().setItem(slot,
                    slot == 14 ? B04BookshelfLifecycleGameTests.writtenBook(entry.materialId()) : new ItemStack(Items.DIAMOND, slot + 1));
                var visual = host.getUpdateTag(level.registryAccess());
                require(!visual.contains("key_locked_safe") && !visual.toString().contains("key_id"), "lock secrets leaked into global client sync");
                var saved = host.saveWithFullMetadata(level.registryAccess());
                var restored = new MachineBlockEntity(pos, host.getBlockState());
                restored.loadWithComponents(saved, level.registryAccess());
                require(restored.entry().id().equals(entry.id()), "identity lost");
                require(restored.keyLockedSafe().keyId() == 9000L + index
                    && restored.keyLockedSafe().opened() == (index % 2 != 0), "key/open state lost");
                require(restored.keyLockedSafe().save(level.registryAccess()).equals(host.keyLockedSafe().save(level.registryAccess())), "lock or contents changed");
                require(!restored.keyLockedSafe().allowInteraction(actor), "unattached restored BE acquired authority");
                clear(level, pos);
            }
            helper.succeed();
        } finally { close(actor); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE)
    public static void oldKeyLockedSixtyFourStacksSurviveEnderChestAndHandlerWhileNewMaterialsAreSixteen(GameTestHelper helper) {
        var level = helper.getLevel(); ItemStack old = item(LEAD); old.setCount(64);
        PlayerEnderChestContainer before = new PlayerEnderChestContainer(), after = new PlayerEnderChestContainer();
        before.setItem(0, old); after.fromTag(before.createTag(level.registryAccess()), level.registryAccess());
        require(after.getItem(0).getCount() == 64, "old safe EnderChest stack truncated");
        ItemStackHandler handler = new ItemStackHandler(1), loaded = new ItemStackHandler(1);
        require(handler.insertItem(0, after.getItem(0), false).isEmpty(), "old stack insertion truncated");
        loaded.deserializeNBT(level.registryAccess(), handler.serializeNBT(level.registryAccess()));
        require(loaded.extractItem(0, 64, false).getCount() == 64, "old handler save truncated");
        for (var entry : entries()) require(item(entry.id().toString()).getMaxStackSize() == (entry.legacyId() == 3000 ? 64 : 16), "stack limit mismatch");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void actualExplosionRemovalScattersAllContentsOnceWithoutLockItemData(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (var mode : new Explosion.BlockInteraction[] {Explosion.BlockInteraction.DESTROY, Explosion.BlockInteraction.DESTROY_WITH_DECAY}) {
                var host = place(level, pos, LEAD, Direction.DOWN); unlock(actor, pos, Direction.UP, 56);
                if (mode == Explosion.BlockInteraction.DESTROY_WITH_DECAY) unlock(actor, pos, Direction.UP, 56);
                for (int slot = 0; slot < 15; slot++) host.keyLockedSafe().setItem(slot, new ItemStack(Items.DIAMOND, slot + 1));
                var state = host.getBlockState(); var center = Vec3.atCenterOf(pos);
                var explosion = new Explosion(level, null, center.x, center.y, center.z, 1.0F, false, mode);
                var shellDrops = new java.util.ArrayList<ItemStack>();
                state.onExplosionHit(level, pos, explosion, (stack, where) -> shellDrops.add(stack.copy()));
                require(level.isEmptyBlock(pos) && level.getBlockEntity(pos) == null, "explosion did not remove safe");
                int contents = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).stream()
                    .filter(e -> e.getItem().is(Items.DIAMOND)).mapToInt(e -> e.getItem().getCount()).sum();
                require(contents == 120, "safe explosion must scatter every source slot, got " + contents);
                require(host.keyLockedSafe().takeContentsForRemoval().isEmpty(), "explosion replay duplicated contents");
                require(shellDrops.stream().mapToInt(ItemStack::getCount).sum() == 1, "radius-one explosion must retain exactly one shell");
                for (ItemStack shell : shellDrops) require(ItemStack.isSameItemSameComponents(shell, item(LEAD)), "lock/inventory leaked onto shell item");
                clear(level, pos);
            }
            helper.succeed();
        } finally { close(actor); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE, batch = "b04_key_locked_safe_lifecycle", timeoutTicks = 700)
    public static void physicalChunkReloadKeepsSharedLockAndRejectsStaleMenuEvenAfterClearRemoved(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = new BlockPos(925000, 200, 925000); var chunk = new ChunkPos(pos);
        TicketType<ChunkPos> ticket = TicketType.create("b04_key_locked_safe_lifecycle", Comparator.comparingLong(ChunkPos::toLong));
        boolean[] retained = {true}; level.getChunkSource().addRegionTicket(ticket, chunk, 2, chunk); level.getChunk(chunk.x, chunk.z);
        require(level.isEmptyBlock(pos), "lifecycle fixture occupied");
        var old = place(level, pos, LEAD, Direction.UP); var actor = player(level, pos); var stranger = player(level, pos);
        unlock(actor, pos, Direction.DOWN, 889); click(actor, pos, Direction.UP); var menu = (MechanicalSafeMenu) actor.containerMenu;
        old.keyLockedSafe().setItem(14, B04BookshelfLifecycleGameTests.writtenBook("safe-physical-reload"));
        var expected = old.keyLockedSafe().save(level.registryAccess()); var oldChunk = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
        Runnable cleanup = () -> {
            close(actor); close(stranger); level.getChunk(chunk.x, chunk.z); clear(level, pos);
            if (retained[0]) level.getChunkSource().removeRegionTicket(ticket, chunk, 2, chunk); retained[0] = false;
        };
        helper.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) { }
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { cleanup.run(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { cleanup.run(); }
            @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) { cleanup.run(); }
        });
        level.getChunkSource().save(true); level.getChunkSource().removeRegionTicket(ticket, chunk, 2, chunk); retained[0] = false;
        helper.startSequence().thenWaitUntil(() -> require(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null && old.isRemoved(), "waiting physical unload"))
            .thenExecuteFor(30, () -> {
                menu.clicked(14, 0, ClickType.PICKUP, actor);
                require(menu.getCarried().isEmpty() && !menu.stillValid(actor), "unloaded stale menu gained access");
                require(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null, "menu forced chunk load");
                require(expected.equals(old.keyLockedSafe().save(level.registryAccess())), "unload changed safe state");
            }).thenExecute(() -> {
                level.getChunkSource().addRegionTicket(ticket, chunk, 2, chunk); retained[0] = true; level.getChunk(chunk.x, chunk.z);
            }).thenWaitUntil(() -> {
                var freshChunk = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
                require(freshChunk != null && freshChunk != oldChunk && freshChunk.getBlockEntities().get(pos) instanceof MachineBlockEntity fresh && fresh != old,
                    "waiting genuinely new host");
                require(level.areEntitiesLoaded(chunk.toLong()) && level.isPositionEntityTicking(pos), "waiting for reloaded entity accessibility");
            }).thenExecute(() -> {
                var fresh = (MachineBlockEntity) level.getBlockEntity(pos);
                require(expected.equals(fresh.keyLockedSafe().save(level.registryAccess())), "physical reload lost lock/components");
                require(fresh.getBlockState().getValue(KeyLockedSafeBlock.FACING) == Direction.UP, "reload lost vertical facing");
                old.clearRemoved(); menu.clicked(14, 0, ClickType.PICKUP, actor);
                require(menu.getCarried().isEmpty(), "old host revived menu"); old.setRemoved();
                actor.closeContainer();
                require(click(stranger, pos, Direction.UP).consumesAction() && stranger.containerMenu instanceof MechanicalSafeMenu, "open safe incorrectly gained owner on reload");
                stranger.closeContainer();
                require(click(actor, pos, Direction.UP).consumesAction(), "shared reopened safe has no menu");
                require(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).isEmpty(), "unload scattered contents");
            }).thenSucceed();
    }
}
