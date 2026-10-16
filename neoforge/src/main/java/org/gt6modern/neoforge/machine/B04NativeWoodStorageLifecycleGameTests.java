// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04NativeWoodStorageGameTests.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.machine.NativeWoodStorageVariant;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Real destruction, legacy-paid-cover recovery, player serialization and physical chunk ownership. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04NativeWoodStorageLifecycleGameTests {
    private B04NativeWoodStorageLifecycleGameTests() { }
    static ItemStack written(String run) { return B04BookshelfLifecycleGameTests.writtenBook(run); }
    static ItemStack enchanted(ServerLevel level) { return B04BookshelfLifecycleGameTests.enchantedBook(level); }
    static ItemStack potion(String name) {
        ItemStack stack = new ItemStack(Items.POTION);
        stack.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.LONG_FIRE_RESISTANCE));
        stack.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal(name)); return stack;
    }
    static CompoundTag paidCovers() {
        var covers = new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {});
        covers.install(AttachmentSide.NORTH, Gt6Attachments.REDSTONE_EMITTER.defaultAttachment()
            .withState(AttachmentFields.of("signal", "15")).withConfiguration(AttachmentFields.of("strong", "1")));
        covers.install(AttachmentSide.UP, Gt6Attachments.SHUTTER.defaultAttachment()
            .withState(AttachmentFields.of("mode", "inverted")));
        covers.refreshHostState(side -> 15); return covers.savePersistent();
    }
    static MachineBlockEntity loadOldCovers(ServerLevel level, BlockPos pos, MachineBlockEntity original) {
        var saved = original.saveWithFullMetadata(level.registryAccess()); var machine = saved.getCompound("gt6modern_machine");
        machine.remove(original.bookshelf() != null ? "catalog_bookshelf" : "catalog_bottle_crate");
        machine.put("covers", paidCovers());
        var loaded = BlockEntity.loadStatic(pos, original.getBlockState(), saved, level.registryAccess());
        require(loaded instanceof MachineBlockEntity, "old generic wood host failed to decode");
        level.removeBlockEntity(pos); level.setBlockEntity(loaded); return (MachineBlockEntity) loaded;
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 240, batch = "b04_native_wood_storage_lifecycle")
    public static void allThirtyFourRoundTripEveryNativeStackFacingAndBothShelfControlStates(GameTestHelper helper) {
        recordTestInvocation();
        var level = helper.getLevel(); var pos = helper.absolutePos(REL);
        try {
            for (var entry : allEntries()) {
                var wood = wood(entry); var facing = new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}[wood.ordinal() % 4];
                var host = place(level, pos, entry, facing);
                if (shelf(entry)) {
                    for (int slot = 0; slot < 28; slot++) {
                        ItemStack stack = slot == 6 ? new ItemStack(Items.STONE_BUTTON) : slot == 5 ? new ItemStack(Items.LEVER)
                            : slot == 27 ? enchanted(level) : written(wood.woodName() + slot);
                        require(host.itemHandler(Direction.UP).insertItem(slot, stack, false).isEmpty(), "all28 component fixture failed");
                    }
                    host.bookshelf().click(6, false, ItemStack.EMPTY, new Inventory(null));
                    for (int tick = 0; tick < 13; tick++) host.bookshelf().tick();
                    require(host.bookshelf().redstoneDelay() == 107, "native timer fixture failed");
                } else {
                    for (int slot = 0; slot < 9; slot++) host.bottleCrate().setItem(slot,
                        slot == 8 ? potion(wood.woodName()) : bottles(slot + 2, wood.woodName() + slot));
                }
                host = roundTrip(level, pos, host);
                require(host.getBlockState().getValue(HorizontalDirectionalBlock.FACING) == facing && host.entry().id().equals(entry.id()), "native state/facing identity drift");
                if (shelf(entry)) {
                    require(host.bookshelf().redstoneDelay() == 107 && ItemStack.matches(written(wood.woodName() + 0), host.bookshelf().stackInSlot(0))
                        && ItemStack.matches(enchanted(level), host.bookshelf().stackInSlot(27)), "full shelf roundtrip lost native components/timer");
                    host.bookshelf().click(5, false, ItemStack.EMPTY, new Inventory(null));
                    host.bookshelf().click(5, false, ItemStack.EMPTY, new Inventory(null));
                    require(host.bookshelf().redstoneDelay() == -1, "native latch fixture failed");
                    host = roundTrip(level, pos, host);
                    require(host.bookshelf().redstoneDelay() == -1, "native saved latch lost");
                } else require(ItemStack.matches(potion(wood.woodName()), host.bottleCrate().getItem(8)), "full crate roundtrip lost potion components");
                clear(level, pos);
            }
        } finally { clear(level, pos); }
        helper.succeed();
    }

    private static MachineBlockEntity roundTrip(ServerLevel level, BlockPos pos, MachineBlockEntity host) {
        CompoundTag saved = host.saveWithFullMetadata(level.registryAccess());
        var loaded = BlockEntity.loadStatic(pos, host.getBlockState(), saved, level.registryAccess());
        require(loaded instanceof MachineBlockEntity, "native full save did not decode");
        level.removeBlockEntity(pos); level.setBlockEntity(loaded);
        require(saved.equals(loaded.saveWithFullMetadata(level.registryAccess())), "full native save changed components/schema/state");
        return (MachineBlockEntity) loaded;
    }

    @GameTest(template = TEMPLATE, batch = "b04_native_wood_storage_lifecycle")
    public static void deadAndForeignSixtyFourStacksSurvivePlayerEnderChestAndHandlerSerialization(GameTestHelper helper) {
        recordTestInvocation();
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var first = player(level, pos); var restored = player(level, pos);
        try {
            List<String> ids = List.of(DEAD_SHELF, FOREIGN_SHELF);
            for (int i = 0; i < ids.size(); i++) {
                ItemStack stack = item(ids.get(i)); stack.setCount(64);
                require(stack.getMaxStackSize() == 64, "shipped Dead/foreign item default no longer64");
                first.getInventory().setItem(i, stack.copy()); first.getEnderChestInventory().setItem(i, stack.copy());
                PlayerEnderChestContainer before = new PlayerEnderChestContainer(), after = new PlayerEnderChestContainer();
                before.setItem(0, stack.copy()); after.fromTag(before.createTag(level.registryAccess()), level.registryAccess());
                require(ItemStack.matches(stack, after.getItem(0)), "EnderChest trimmed old64 stack");
                ItemStackHandler handler = new ItemStackHandler(1), loaded = new ItemStackHandler(1);
                require(handler.insertItem(0, after.getItem(0), false).isEmpty(), "handler rejected old64 stack");
                loaded.deserializeNBT(level.registryAccess(), handler.serializeNBT(level.registryAccess()));
                require(ItemStack.matches(stack, loaded.extractItem(0, 64, false)), "handler serialization lost shipped count");
            }
            restored.load(first.saveWithoutId(new CompoundTag()));
            for (int i = 0; i < ids.size(); i++) {
                require(restored.getInventory().getItem(i).getCount() == 64 && restored.getInventory().getItem(i).is(item(ids.get(i)).getItem()), "Player inventory save trimmed old Dead/foreign stack");
                require(restored.getEnderChestInventory().getItem(i).getCount() == 64, "Player-owned EnderChest save trimmed old Dead/foreign stack");
            }
        } finally { close(first); close(restored); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_native_wood_storage_lifecycle")
    public static void allSeventeenEmptyCratesDropCleanStackableItemsAndMergeToSixteen(GameTestHelper helper) {
        recordTestInvocation();
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            require(entries(false).size() == 17, "all17 native wood crates required");
            for (var entry : entries(false)) {
                var host = place(level, pos, entry, Direction.NORTH);
                require(host.bottleCrate().isEmpty(), "new empty-crate fixture already contains items");
                actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WOODEN_AXE));
                require(actor.gameMode.destroyBlock(pos) && level.isEmptyBlock(pos), "native axe harvest failed for empty crate");
                var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2));
                require(drops.size() == 1 && drops.getFirst().getItem().getCount() == 1, "empty crate did not yield exactly one item");
                ItemStack dropped = drops.getFirst().getItem().copy(), clean = item(entry.id().toString());
                var data = dropped.get(DataComponents.CUSTOM_DATA);
                require(data == null || !data.copyTag().contains(BottleCratePortable.ROOT_KEY), "empty crate retained a portable envelope");
                require(ItemStack.isSameItemSameComponents(clean, dropped), "empty native drop cannot stack with a clean native wood crate");
                int limit = 16;
                require(clean.getMaxStackSize() == limit && dropped.getMaxStackSize() == limit, "empty native crate lost source16 limit");
                ItemStackHandler merged = new ItemStackHandler(1);
                require(merged.insertItem(0, clean.copyWithCount(limit - 1), false).isEmpty(), "could not fill clean-crate merge fixture");
                require(merged.insertItem(0, dropped, false).isEmpty() && merged.getStackInSlot(0).getCount() == limit,
                    "real handler failed to merge harvested empty crate up to its limit");
                require(merged.insertItem(0, clean.copy(), false).getCount() == 1 && merged.getStackInSlot(0).getCount() == limit,
                    "real handler exceeded source stack limit");
                require(ItemStack.matches(clean.copyWithCount(limit), merged.extractItem(0, limit, false)), "merged crate identity/components changed");
                drops.forEach(ItemEntity::discard); clear(level, pos);
            }
        } finally { close(actor); clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_native_wood_storage_lifecycle")
    public static void allThirtyFourShelvesScatterAndCratesKeepOneExactNativeCarrierWithComponents(GameTestHelper helper) {
        recordTestInvocation();
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (var entry : allEntries()) {
                var host = place(level, pos, entry, Direction.WEST);
                var first = shelf(entry) ? written(wood(entry).woodName()) : bottles(41, wood(entry).woodName());
                var last = shelf(entry) ? enchanted(level) : potion(wood(entry).woodName());
                var handler = host.itemHandler(Direction.UP); int finalSlot = shelf(entry) ? 27 : 8;
                require(handler.insertItem(0, first.copy(), false).isEmpty() && handler.insertItem(finalSlot, last.copy(), false).isEmpty(), "removal fixture rejected");
                var stale = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
                require(stale != null, "cached native handler missing");
                level.destroyBlock(pos, true);
                var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2));
                ItemStack carrier;
                if (shelf(entry)) {
                    require(drops.stream().filter(e -> ItemStack.matches(first, e.getItem())).count() == 1
                        && drops.stream().filter(e -> ItemStack.matches(last, e.getItem())).count() == 1, "shelf did not scatter both exact component stacks");
                    require(drops.stream().filter(e -> e.getItem().is(item(entry.id().toString()).getItem())).mapToInt(e -> e.getItem().getCount()).sum() == 1, "shelf shell not conserved");
                    require(host.bookshelf().takeContentsForRemoval().isEmpty(), "shelf teardown replay duplicated content");
                    carrier = item(entry.id().toString());
                } else {
                    require(drops.size() == 1, "crate scattered content or duplicated carrier"); carrier = drops.getFirst().getItem().copy();
                    require(carrier.is(item(entry.id().toString()).getItem()) && carrier.getCount() == 1 && carrier.getMaxStackSize() == 1, "nonempty crate carrier lost exact identity/count1/limit1");
                    require(BottleCratePortable.read(carrier, carrier.getItem(), entry, level.registryAccess()).isPresent(), "real carrier missing checked portable envelope");
                    require(host.bottleCrate().isEmpty(), "removed crate retained content");
                }
                drops.forEach(ItemEntity::discard);
                require(stale.getStackInSlot(0).isEmpty() && stale.extractItem(0, 64, false).isEmpty()
                    && stale.insertItem(0, first.copy(), false).getCount() == first.getCount(), "destroyed cached handler stayed live");
                level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState()); actor.setPos(Vec3.atCenterOf(pos).add(0, 0, 2));
                if (!shelf(entry)) {
                    var different = entry(false, wood(entry) == NativeWoodStorageVariant.RUBBERWOOD ? NativeWoodStorageVariant.BLUE_SPRUCE : NativeWoodStorageVariant.RUBBERWOOD);
                    ItemStack wrongWood = item(different.id().toString());
                    wrongWood.set(DataComponents.CUSTOM_DATA, carrier.get(DataComponents.CUSTOM_DATA)); wrongWood.set(DataComponents.MAX_STACK_SIZE, 1);
                    actor.setItemInHand(InteractionHand.MAIN_HAND, wrongWood);
                    require(!click(actor, pos.below(), Direction.UP).consumesAction() && level.isEmptyBlock(pos)
                        && ItemStack.matches(wrongWood, actor.getMainHandItem()), "foreign native wood portable payload changed world or consumed input");
                    ItemStack crossMaterial = item(B04MaterialStorageGameTests.LEAD_CRATE);
                    crossMaterial.set(DataComponents.CUSTOM_DATA, carrier.get(DataComponents.CUSTOM_DATA)); crossMaterial.set(DataComponents.MAX_STACK_SIZE, 1);
                    actor.setItemInHand(InteractionHand.MAIN_HAND, crossMaterial);
                    require(!click(actor, pos.below(), Direction.UP).consumesAction() && level.isEmptyBlock(pos)
                        && ItemStack.matches(crossMaterial, actor.getMainHandItem()) && host.bottleCrate().isEmpty(), "cross-material portable payload mutated host/world/input");
                    actor.setItemInHand(InteractionHand.MAIN_HAND, carrier.copyWithCount(2));
                    require(!click(actor, pos.below(), Direction.UP).consumesAction() && level.isEmptyBlock(pos) && actor.getMainHandItem().getCount() == 2, "stacked nonempty carrier accepted");
                }
                actor.setItemInHand(InteractionHand.MAIN_HAND, carrier);
                require(click(actor, pos.below(), Direction.UP).consumesAction() && actor.getMainHandItem().isEmpty(), "native carrier placement failed");
                var fresh = (MachineBlockEntity) level.getBlockEntity(pos);
                require(fresh != host && fresh.entry().id().equals(entry.id()), "replacement changed identity");
                if (shelf(entry)) require(count(level, pos) == 0, "shelf shell carried already-scattered contents");
                else require(ItemStack.matches(first, fresh.bottleCrate().getItem(0)) && ItemStack.matches(last, fresh.bottleCrate().getItem(8)), "native crate placement lost components");
                host.clearRemoved();
                require(stale.extractItem(0, 64, false).isEmpty() && stale.insertItem(0, first.copy(), false).getCount() == first.getCount(), "old owner regained replacement authority");
                host.setRemoved(); clear(level, pos); clear(level, pos.below());
            }
            var host = place(level, pos, entry(false, NativeWoodStorageVariant.RAINBOWOOD), Direction.NORTH);
            host.bottleCrate().setItem(0, bottles(7, "no carrier loot"));
            require(BottleCratePortable.decorateDrops(List.of(), item(host.entry().id().toString()).getItem(), host.entry(), host.bottleCrate().save(level.registryAccess())).isEmpty(), "empty loot invented second carrier");
            level.destroyBlock(pos, false);
            require(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).isEmpty(), "no-drop removal manufactured carrier or loose contents");
        } finally { close(actor); clear(level, pos); clear(level, pos.below()); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_native_wood_storage_lifecycle")
    public static void oldDeadWithoutInventoryAndForeignGenericKeepPaidCoversAndRecoverExactlyOnce(GameTestHelper helper) {
        recordTestInvocation();
        var level = helper.getLevel(); var pos = helper.absolutePos(REL);
        try {
            for (String id : List.of(DEAD_SHELF, FOREIGN_SHELF)) {
                var original = B04StorageInserterGameTests.place(level, pos, id, Direction.NORTH);
                var host = loadOldCovers(level, pos, original);
                require(id.equals(DEAD_SHELF) ? host.bookshelf() != null && java.util.stream.IntStream.range(0, 28).allMatch(slot -> host.bookshelf().stackInSlot(slot).isEmpty())
                    : host.bookshelf() == null && host.bottleCrate() == null, "old no-inventory identity was reinterpreted");
                require(host.saveWithFullMetadata(level.registryAccess()).getCompound("gt6modern_machine").getCompound("covers").equals(paidCovers()),
                    "old paid covers/configuration lost on re-save");
                var saved = host.saveWithFullMetadata(level.registryAccess());
                var loaded = BlockEntity.loadStatic(pos, host.getBlockState(), saved, level.registryAccess());
                require(loaded instanceof MachineBlockEntity, "old cover re-save failed to decode");
                level.removeBlockEntity(pos); level.setBlockEntity(loaded);
                require(((MachineBlockEntity) loaded).saveWithFullMetadata(level.registryAccess()).getCompound("gt6modern_machine").getCompound("covers").equals(paidCovers()),
                    "paid cover configuration changed after second load");
                level.destroyBlock(pos, true);
                var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2));
                for (var cover : List.of(Gt6Items.REDSTONE_EMITTER_COVER.get(), Gt6Items.SHUTTER_COVER.get())) require(drops.stream()
                    .filter(e -> e.getItem().is(cover)).mapToInt(e -> e.getItem().getCount()).sum() == 1, "paid cover lost or duplicated");
                require(drops.stream().filter(e -> e.getItem().is(item(id).getItem())).mapToInt(e -> e.getItem().getCount()).sum() == 1
                    && drops.stream().mapToInt(e -> e.getItem().getCount()).sum() == 3, "old shell/content drop count changed");
                drops.forEach(ItemEntity::discard); level.destroyBlock(pos, true);
                require(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).isEmpty(), "old paid cover removal replayed drops");
            }
        } finally { clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_native_wood_storage_lifecycle")
    public static void nativeAndMaterialCrossPayloadsRefuseWithoutChangingLiveSourceHost(GameTestHelper helper) {
        recordTestInvocation();
        var level = helper.getLevel(); var source = helper.absolutePos(REL); var target = source.east(2); var actor = player(level, target);
        var originals = List.of(entry(false, NativeWoodStorageVariant.RUBBERWOOD), entry(false, NativeWoodStorageVariant.BLUE_SPRUCE),
            B04MaterialStorageGameTests.entry(false, "lead"));
        var destinations = List.of(entry(false, NativeWoodStorageVariant.BLUE_SPRUCE), B04MaterialStorageGameTests.entry(false, "lead"),
            entry(false, NativeWoodStorageVariant.RUBBERWOOD));
        try {
            level.setBlockAndUpdate(target.below(), Blocks.STONE.defaultBlockState());
            for (int index = 0; index < originals.size(); index++) {
                var host = place(level, source, originals.get(index), Direction.NORTH);
                host.bottleCrate().setItem(4, bottles(37, "must remain in live source " + index));
                var before = host.saveWithFullMetadata(level.registryAccess());
                ItemStack carrier = BottleCratePortable.decorateDrops(List.of(item(host.entry().id().toString())),
                    item(host.entry().id().toString()).getItem(), host.entry(), host.bottleCrate().save(level.registryAccess())).getFirst();
                ItemStack wrong = item(destinations.get(index).id().toString());
                wrong.set(DataComponents.CUSTOM_DATA, carrier.get(DataComponents.CUSTOM_DATA)); wrong.set(DataComponents.MAX_STACK_SIZE, 1);
                actor.setItemInHand(InteractionHand.MAIN_HAND, wrong.copy());
                require(!click(actor, target.below(), Direction.UP).consumesAction() && level.isEmptyBlock(target)
                    && ItemStack.matches(wrong, actor.getMainHandItem()) && before.equals(host.saveWithFullMetadata(level.registryAccess())),
                    "cross native/material payload mutated live source, placement target or held input");
                clear(level, source);
            }
        } finally { close(actor); clear(level, source); clear(level, target); clear(level, target.below()); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700, batch = "b04_native_wood_storage_lifecycle")
    public static void physicalChunkReloadPreservesEightNativeRepresentativesAndRejectsEveryStaleHandler(GameTestHelper helper) {
        recordTestInvocation();
        var level = helper.getLevel(); var base = new BlockPos(928000, 200, 928000); var chunk = new ChunkPos(base);
        TicketType<ChunkPos> ticket = TicketType.create("b04_native_wood_storage_lifecycle", Comparator.comparingLong(ChunkPos::toLong));
        boolean[] retained = {true}; level.getChunkSource().addRegionTicket(ticket, chunk, 0, chunk); level.getChunk(chunk.x, chunk.z);
        List<BlockPos> positions = new ArrayList<>(); List<MachineBlockEntity> old = new ArrayList<>(); List<IItemHandler> stale = new ArrayList<>(); List<CompoundTag> expected = new ArrayList<>();
        var entries = representatives(); var oldChunk = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
        for (int index = 0; index < entries.size(); index++) {
            var entry = entries.get(index); var pos = base.east(index % 4 * 2).south(index / 4 * 4); positions.add(pos);
            require(level.isEmptyBlock(pos), "physical chunk fixture occupied");
            var host = place(level, pos, entry, Direction.SOUTH);
            if (entry.id().toString().equals(DEAD_SHELF)) host = loadOldCovers(level, pos, host);
            if (shelf(entry)) {
                host.itemHandler(null).insertItem(0, written(wood(entry).woodName()), false);
                host.itemHandler(null).insertItem(27, enchanted(level), false);
                host.itemHandler(null).insertItem(6, new ItemStack(Items.LEVER), false);
                host.bookshelf().click(6, false, ItemStack.EMPTY, new Inventory(null));
                expected.add(host.bookshelf().save(level.registryAccess()));
            } else {
                for (int slot = 0; slot < 9; slot++) host.bottleCrate().setItem(slot, bottles(slot + 2, wood(entry).woodName() + slot));
                expected.add(host.bottleCrate().save(level.registryAccess()));
            }
            old.add(host); var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.DOWN);
            require(handler != null, "missing native lifecycle handler"); stale.add(handler);
        }
        Runnable cleanup = () -> {
            level.getChunk(chunk.x, chunk.z); positions.forEach(pos -> clear(level, pos));
            if (retained[0]) level.getChunkSource().removeRegionTicket(ticket, chunk, 0, chunk); retained[0] = false;
        };
        helper.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) { }
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { cleanup.run(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { cleanup.run(); }
            @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) { cleanup.run(); }
        });
        level.getChunkSource().save(true); level.getChunkSource().removeRegionTicket(ticket, chunk, 0, chunk); retained[0] = false;
        helper.startSequence().thenWaitUntil(() -> {
            require(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null && old.stream().allMatch(MachineBlockEntity::isRemoved), "waiting for physical native wood storage chunk eviction");
        }).thenExecuteFor(30, () -> {
            for (int i = 0; i < stale.size(); i++) {
                ItemStack offered = new ItemStack(shelf(entries.get(i)) ? Items.BOOK : Items.GLASS_BOTTLE);
                require(stale.get(i).getStackInSlot(0).isEmpty() && stale.get(i).extractItem(0, 64, false).isEmpty()
                    && stale.get(i).insertItem(0, offered, false).getCount() == 1, "unloaded cached capability remained active");
            }
            require(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null, "stale access force-loaded chunk");
        }).thenExecute(() -> {
            level.getChunkSource().addRegionTicket(ticket, chunk, 0, chunk); retained[0] = true; level.getChunk(chunk.x, chunk.z);
        }).thenWaitUntil(() -> {
            var freshChunk = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
            require(freshChunk != null && freshChunk != oldChunk, "physical reload reused old LevelChunk");
            for (int i = 0; i < positions.size(); i++) require(freshChunk.getBlockEntities().get(positions.get(i)) instanceof MachineBlockEntity fresh && fresh != old.get(i), "waiting for new native wood host");
        }).thenExecute(() -> {
            for (int i = 0; i < positions.size(); i++) {
                var fresh = (MachineBlockEntity) level.getBlockEntity(positions.get(i));
                require(fresh.entry().id().equals(entries.get(i).id()) && fresh.getBlockState().getValue(HorizontalDirectionalBlock.FACING) == Direction.SOUTH, "physical reload changed native wood/facing");
                require(expected.get(i).equals(shelf(entries.get(i)) ? fresh.bookshelf().save(level.registryAccess()) : fresh.bottleCrate().save(level.registryAccess())), "physical reload lost state/components");
                if (entries.get(i).id().toString().equals(DEAD_SHELF)) require(fresh.saveWithFullMetadata(level.registryAccess()).getCompound("gt6modern_machine").getCompound("covers").equals(paidCovers()), "physical reload lost Dead paid covers");
                old.get(i).clearRemoved();
                require(stale.get(i).extractItem(0, 64, false).isEmpty(), "detached old wood host regained authority"); old.get(i).setRemoved();
                require(!fresh.itemHandler(Direction.DOWN).extractItem(0, 1, true).isEmpty(), "fresh handler failed after chunk load");
                require(level.getEntitiesOfClass(ItemEntity.class, new AABB(positions.get(i)).inflate(1)).isEmpty(), "physical unload manufactured drops");
            }
        }).thenSucceed();
    }
}
