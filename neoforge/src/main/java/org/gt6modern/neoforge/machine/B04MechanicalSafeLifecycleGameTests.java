// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04MechanicalSafeGameTests.*;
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
public final class B04MechanicalSafeLifecycleGameTests {
    @GameTest(template = TEMPLATE, timeoutTicks = 150)
    public static void sixtyMaterialWorldStatesKeepOfflineOwnerAndAllFifteenComponentSlots(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            int index = 0;
            for (var entry : entries()) {
                var host = place(level, pos, entry.id().toString(), Direction.values()[index++ % 6]);
                click(actor, pos, host.getBlockState().getValue(MechanicalSafeBlock.FACING)); actor.closeContainer();
                for (int slot = 0; slot < 15; slot++) host.mechanicalSafe().setItem(slot,
                    slot == 14 ? B04BookshelfLifecycleGameTests.writtenBook(entry.materialId()) : new ItemStack(Items.DIAMOND, slot + 1));
                var visual = host.getUpdateTag(level.registryAccess());
                require(!visual.contains("mechanical_safe") && !visual.toString().contains(actor.getUUID().toString()), "owner leaked into global client sync");
                var saved = host.saveWithFullMetadata(level.registryAccess());
                var restored = new MachineBlockEntity(pos, host.getBlockState());
                restored.loadWithComponents(saved, level.registryAccess());
                require(restored.entry().id().equals(entry.id()), "identity lost");
                require(actor.getUUID().equals(restored.mechanicalSafe().owner()), "offline UUID lost");
                require(restored.mechanicalSafe().save(level.registryAccess()).equals(host.mechanicalSafe().save(level.registryAccess())), "owner or contents changed");
                require(!restored.mechanicalSafe().allowInteraction(actor), "unattached restored BE acquired authority");
                clear(level, pos);
            }
            helper.succeed();
        } finally { close(actor); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE)
    public static void oldSixtyFourStacksSurviveEnderChestAndHandlerWhileNewMaterialsAreSixteen(GameTestHelper helper) {
        var level = helper.getLevel(); ItemStack old = item(LEAD); old.setCount(64);
        PlayerEnderChestContainer before = new PlayerEnderChestContainer(), after = new PlayerEnderChestContainer();
        before.setItem(0, old); after.fromTag(before.createTag(level.registryAccess()), level.registryAccess());
        require(after.getItem(0).getCount() == 64, "old safe EnderChest stack truncated");
        ItemStackHandler handler = new ItemStackHandler(1), loaded = new ItemStackHandler(1);
        require(handler.insertItem(0, after.getItem(0), false).isEmpty(), "old stack insertion truncated");
        loaded.deserializeNBT(level.registryAccess(), handler.serializeNBT(level.registryAccess()));
        require(loaded.extractItem(0, 64, false).getCount() == 64, "old handler save truncated");
        for (var entry : entries()) require(item(entry.id().toString()).getMaxStackSize() == (entry.legacyId() == 2000 ? 64 : 16), "stack limit mismatch");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void actualExplosionRemovalScattersAllContentsOnceWithoutOwnerItemData(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (var mode : new Explosion.BlockInteraction[] {Explosion.BlockInteraction.DESTROY, Explosion.BlockInteraction.DESTROY_WITH_DECAY}) {
                var host = place(level, pos, LEAD, Direction.DOWN); click(actor, pos, Direction.DOWN); actor.closeContainer();
                for (int slot = 0; slot < 15; slot++) host.mechanicalSafe().setItem(slot, new ItemStack(Items.DIAMOND, slot + 1));
                var state = host.getBlockState(); var center = Vec3.atCenterOf(pos);
                var explosion = new Explosion(level, null, center.x, center.y, center.z, 1.0F, false, mode);
                var shellDrops = new java.util.ArrayList<ItemStack>();
                state.onExplosionHit(level, pos, explosion, (stack, where) -> shellDrops.add(stack.copy()));
                require(level.isEmptyBlock(pos) && level.getBlockEntity(pos) == null, "explosion did not remove safe");
                int contents = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).stream()
                    .filter(e -> e.getItem().is(Items.DIAMOND)).mapToInt(e -> e.getItem().getCount()).sum();
                require(contents == 120, "safe explosion must scatter every source slot, got " + contents);
                require(host.mechanicalSafe().takeContentsForRemoval().isEmpty(), "explosion replay duplicated contents");
                require(shellDrops.stream().mapToInt(ItemStack::getCount).sum() == 1, "radius-one explosion must retain exactly one shell");
                for (ItemStack shell : shellDrops) require(ItemStack.isSameItemSameComponents(shell, item(LEAD)), "owner/inventory leaked onto shell item");
                clear(level, pos);
            }
            helper.succeed();
        } finally { close(actor); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE)
    public static void unreadableWorldStateSurvivesExplosionUntilSupportedReload(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            var donor = place(level, pos, LEAD, Direction.DOWN);
            click(actor, pos, Direction.DOWN); actor.closeContainer();
            donor.mechanicalSafe().setItem(14, new ItemStack(Items.DIAMOND, 7));
            var supported = new net.minecraft.nbt.CompoundTag(); donor.saveAdditional(supported, level.registryAccess());
            var original = supported.getCompound("gt6modern_machine").getCompound("mechanical_safe");
            var unsupported = original.copy(); unsupported.putInt("schema_version", Integer.MAX_VALUE);
            var malformed = original.copy(); malformed.putString("owner", actor.getUUID().toString());
            clear(level, pos);
            for (net.minecraft.nbt.Tag raw : java.util.List.of(unsupported, malformed, net.minecraft.nbt.StringTag.valueOf("bad safe"))) {
                for (var mode : new Explosion.BlockInteraction[] {Explosion.BlockInteraction.DESTROY, Explosion.BlockInteraction.DESTROY_WITH_DECAY}) {
                    // Start from a fresh host: no previously decoded inventory can mask data loss.
                    var host = place(level, pos, LEAD, Direction.DOWN);
                    var broken = supported.copy(); broken.getCompound("gt6modern_machine").put("mechanical_safe", raw.copy());
                    host.loadAdditional(broken, level.registryAccess());
                    require(host.mechanicalSafe().hasUnreadableWorldState() && host.mechanicalSafe().isEmpty(), "opaque restore was not isolated");
                    require(!host.hasUnrecoverableMechanicalSafeCovers(), "cover guard masked world-state regression");
                    require(!host.mechanicalSafe().allowInteraction(actor), "opaque owner state allowed interaction");
                    var center = Vec3.atCenterOf(pos);
                    var explosion = new Explosion(level, null, center.x, center.y, center.z, 1.0F, false, mode);
                    var shellDrops = new java.util.ArrayList<ItemStack>();
                    for (int attempt = 0; attempt < 2; attempt++) {
                        host.getBlockState().onExplosionHit(level, pos, explosion, (stack, where) -> shellDrops.add(stack.copy()));
                        require(level.getBlockEntity(pos) == host && shellDrops.isEmpty(), "explosion lost opaque safe or duplicated shell");
                        require(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).isEmpty(), "blocked explosion dropped contents");
                        var saved = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(saved, level.registryAccess());
                        require(raw.equals(saved.getCompound("gt6modern_machine").get("mechanical_safe")), "opaque safe changed on resave");
                        host.loadAdditional(saved, level.registryAccess());
                    }
                    // A now-supported restore releases the guard and retains normal source drops.
                    host.loadAdditional(supported.copy(), level.registryAccess());
                    require(!host.mechanicalSafe().hasUnreadableWorldState(), "supported reload stayed locked");
                    require(actor.getUUID().equals(host.mechanicalSafe().owner()), "supported reload lost owner");
                    host.getBlockState().onExplosionHit(level, pos, explosion, (stack, where) -> shellDrops.add(stack.copy()));
                    require(level.isEmptyBlock(pos), "supported safe became explosion-proof");
                    int contents = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).stream()
                        .filter(e -> e.getItem().is(Items.DIAMOND)).mapToInt(e -> e.getItem().getCount()).sum();
                    require(contents == 7 && host.mechanicalSafe().takeContentsForRemoval().isEmpty(), "supported reload lost or duplicated contents");
                    require(shellDrops.stream().mapToInt(ItemStack::getCount).sum() == 1, "supported safe shell count changed");
                    for (ItemStack shell : shellDrops) require(ItemStack.isSameItemSameComponents(shell, item(LEAD)), "opaque state leaked onto shell");
                    clear(level, pos);
                }
            }
            helper.succeed();
        } finally { close(actor); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void opaqueOuterSafeEnvelopeSurvivesSaveReloadAndNativeRemovalUntilRecovery(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL);
        var actor = player(level, pos); var stranger = player(level, pos);
        try {
            for (int corruption = 0; corruption < 12; corruption++) {
                clear(level, pos); var host = place(level, pos, LEAD, Direction.NORTH);
                host.loadAdditional(legacyLeadCoverSave(host, level), level.registryAccess());
                require(click(actor, pos, Direction.NORTH).consumesAction(), "supported fixture could not claim safe");
                var staleMenu = actor.containerMenu;
                host.mechanicalSafe().setItem(14, new ItemStack(Items.DIAMOND, 7));
                var supported = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(supported, level.registryAccess());
                var broken = supported.copy(); var machine = broken.getCompound("gt6modern_machine");
                machine.putString("future_paid_metadata", "preserve the whole envelope");
                switch (corruption) {
                    case 0 -> machine.putInt("schema_version", 99);
                    case 1 -> machine.remove("schema_version");
                    case 2 -> machine.putString("schema_version", "future");
                    case 3 -> machine.putLong("schema_version", 2L);
                    case 4 -> machine.remove("machine_id");
                    case 5 -> machine.putInt("machine_id", 2000179);
                    case 6 -> machine.putString("machine_id", "gt6modern:machine/storage_item/2001");
                    case 7 -> broken.put("gt6modern_machine", net.minecraft.nbt.StringTag.valueOf("opaque root"));
                    case 8 -> broken.put("gt6modern_machine", new net.minecraft.nbt.ListTag());
                    case 9 -> { machine.putInt("schema_version", 99); machine.remove("mechanical_safe"); }
                    case 10 -> { machine.putInt("schema_version", 99); machine.put("future_safe", machine.get("mechanical_safe")); machine.remove("mechanical_safe"); }
                    case 11 -> machine.putInt("schema_version", -1);
                    default -> throw new AssertionError();
                }
                var raw = broken.get("gt6modern_machine").copy();
                for (boolean fresh : new boolean[] {false, true}) {
                    if (fresh) { clear(level, pos); host = place(level, pos, LEAD, Direction.NORTH); }
                    var beforeMain = host.mechanicalSafe().save(level.registryAccess());
                    host.loadAdditional(broken, level.registryAccess());
                    require(host.hasUnreadableMechanicalSafeState() && !host.mechanicalSafe().hasUnreadableWorldState(),
                        "outer envelope was decoded or did not quarantine the host");
                    require(beforeMain.equals(host.mechanicalSafe().save(level.registryAccess())), "rejected envelope changed decoded contents");
                    var beforeEnergy = host.energyState();
                    MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                    require(beforeEnergy.equals(host.energyState()) && host.lastEmittedUnits() == 0, "opaque outer envelope executed energy");
                    require(looseShutters(level, pos) == 0, "opaque outer envelope drained cached pending cover");
                    require(!staleMenu.stillValid(actor), "cached menu bypassed outer quarantine");
                    actor.closeContainer();
                    require(!host.mechanicalSafe().allowInteraction(actor) && !host.mechanicalSafe().allowInteraction(stranger),
                        "opaque envelope allowed owner access or new claim");
                    require(!click(actor, pos, Direction.NORTH).consumesAction(), "opaque envelope opened menu");
                    actor.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, wrench("wrench", "steel"));
                    click(actor, pos, Direction.SOUTH);
                    require(host.getBlockState().getValue(MechanicalSafeBlock.FACING) == Direction.NORTH, "opaque envelope allowed rotation");
                    actor.gameMode.destroyBlock(pos);
                    require(level.getBlockEntity(pos) == host, "opaque envelope allowed player destruction");
                    actor.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    for (var mode : new Explosion.BlockInteraction[] {
                            Explosion.BlockInteraction.DESTROY, Explosion.BlockInteraction.DESTROY_WITH_DECAY}) {
                        var center = Vec3.atCenterOf(pos); var shells = new java.util.ArrayList<ItemStack>();
                        var explosion = new Explosion(level, null, center.x, center.y, center.z, 1, false, mode);
                        host.getBlockState().onExplosionHit(level, pos, explosion, (stack, where) -> shells.add(stack.copy()));
                        require(level.getBlockEntity(pos) == host && shells.isEmpty(), "opaque explosion lost host or emitted shell");
                    }
                    require(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).isEmpty(), "blocked action emitted items");
                    var saved = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(saved, level.registryAccess());
                    require(raw.equals(saved.get("gt6modern_machine")), "ordinary save rewrote opaque envelope");
                    host.loadAdditional(saved, level.registryAccess());
                    host.loadAdditional(new net.minecraft.nbt.CompoundTag(), level.registryAccess());
                    var twice = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(twice, level.registryAccess());
                    require(host.hasUnreadableMechanicalSafeState() && raw.equals(twice.get("gt6modern_machine")),
                        "reload or absent-root update discarded quarantine");
                    broken = saved;
                }
                supported.getCompound("gt6modern_machine").putInt("schema_version", corruption % 2 + 1);
                host.loadAdditional(supported, level.registryAccess());
                require(!host.hasUnreadableMechanicalSafeState() && actor.getUUID().equals(host.mechanicalSafe().owner())
                    && host.mechanicalSafe().getItem(14).getCount() == 7, "supported matching envelope failed exact recovery");
                requireFiveLegalMigratedCovers(host, Direction.NORTH);
                require(click(actor, pos, Direction.NORTH).consumesAction(), "recovered owner could not open safe"); actor.closeContainer();
                MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                require(looseShutters(level, pos) == 1, "supported recovery did not refund pending cover once");
                var recovered = new net.minecraft.nbt.CompoundTag(); host.saveAdditional(recovered, level.registryAccess());
                host.loadAdditional(recovered, level.registryAccess()); MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                require(looseShutters(level, pos) == 1, "recovered pending cover replayed after reload");
                var center = Vec3.atCenterOf(pos); var shells = new java.util.ArrayList<ItemStack>();
                var explosion = new Explosion(level, null, center.x, center.y, center.z, 1, false, Explosion.BlockInteraction.DESTROY);
                host.getBlockState().onExplosionHit(level, pos, explosion, (stack, where) -> shells.add(stack.copy()));
                require(level.isEmptyBlock(pos), "supported recovery made safe explosion-proof");
                int contents = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).stream()
                    .filter(e -> e.getItem().is(Items.DIAMOND)).mapToInt(e -> e.getItem().getCount()).sum();
                require(contents == 7 && host.mechanicalSafe().takeContentsForRemoval().isEmpty(), "recovery lost or duplicated contents");
                require(looseShutters(level, pos) == 6, "recovery lost or duplicated paid covers");
                require(shells.stream().mapToInt(ItemStack::getCount).sum() == 1, "recovered shell count differs");
                for (ItemStack shell : shells) require(ItemStack.isSameItemSameComponents(shell, item(LEAD)), "opaque state leaked onto item");
            }
            helper.succeed();
        } finally { close(actor); close(stranger); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE, batch = "b04_mechanical_safe_lifecycle", timeoutTicks = 700)
    public static void physicalChunkReloadKeepsOwnerAndRejectsStaleMenuEvenAfterClearRemoved(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = new BlockPos(924000, 200, 924000); var chunk = new ChunkPos(pos);
        TicketType<ChunkPos> ticket = TicketType.create("b04_mechanical_safe_lifecycle", Comparator.comparingLong(ChunkPos::toLong));
        boolean[] retained = {true}; level.getChunkSource().addRegionTicket(ticket, chunk, 2, chunk); level.getChunk(chunk.x, chunk.z);
        require(level.isEmptyBlock(pos), "lifecycle fixture occupied");
        var old = place(level, pos, LEAD, Direction.UP); var actor = player(level, pos); var stranger = player(level, pos);
        click(actor, pos, Direction.UP); var menu = (MechanicalSafeMenu) actor.containerMenu;
        old.mechanicalSafe().setItem(14, B04BookshelfLifecycleGameTests.writtenBook("safe-physical-reload"));
        var expected = old.mechanicalSafe().save(level.registryAccess()); var oldChunk = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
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
                require(expected.equals(old.mechanicalSafe().save(level.registryAccess())), "unload changed safe state");
            }).thenExecute(() -> {
                level.getChunkSource().addRegionTicket(ticket, chunk, 2, chunk); retained[0] = true; level.getChunk(chunk.x, chunk.z);
            }).thenWaitUntil(() -> {
                var freshChunk = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
                require(freshChunk != null && freshChunk != oldChunk && freshChunk.getBlockEntities().get(pos) instanceof MachineBlockEntity fresh && fresh != old,
                    "waiting genuinely new host");
                require(level.areEntitiesLoaded(chunk.toLong()) && level.isPositionEntityTicking(pos), "waiting for reloaded entity accessibility");
            }).thenExecute(() -> {
                var fresh = (MachineBlockEntity) level.getBlockEntity(pos);
                require(expected.equals(fresh.mechanicalSafe().save(level.registryAccess())), "physical reload lost owner/components");
                require(fresh.getBlockState().getValue(MechanicalSafeBlock.FACING) == Direction.UP, "reload lost vertical facing");
                old.clearRemoved(); menu.clicked(14, 0, ClickType.PICKUP, actor);
                require(menu.getCarried().isEmpty(), "old host revived menu"); old.setRemoved();
                actor.closeContainer();
                require(!click(stranger, pos, Direction.UP).consumesAction(), "reload unlocked offline owner");
                require(click(actor, pos, Direction.UP).consumesAction(), "owner could not reopen reloaded safe");
                require(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).isEmpty(), "unload scattered contents");
            }).thenSucceed();
    }
}
