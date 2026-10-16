// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.NativeWoodStorageVariant;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Native GT-owned wood consumers for Loader L181–184. These players are not independent TCP clients. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04NativeWoodStorageGameTests {
    static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    static final BlockPos REL = new BlockPos(3, 2, 3);
    static final List<NativeWoodStorageVariant> WOODS = List.of(NativeWoodStorageVariant.RUBBERWOOD,
        NativeWoodStorageVariant.DEAD, NativeWoodStorageVariant.RAINBOWOOD, NativeWoodStorageVariant.BLUE_SPRUCE);
    static final String DEAD_SHELF = "gt6modern:machine/storage_item/7900227";
    static final String FOREIGN_SHELF = "gt6modern:machine/storage_item/7800228";
    private B04NativeWoodStorageGameTests() { }

    /** Binds native runner evidence to the Java method actually executing, not just a shared test name. */
    static void recordTestInvocation() {
        var caller = StackWalker.getInstance().walk(frames -> frames.skip(1).findFirst().orElseThrow());
        com.mojang.logging.LogUtils.getLogger().info(
            "B04_NATIVE_WOOD_TEST_BEGIN namespace=gt6modern id={} declaringClass={} method={}",
            caller.getMethodName().toLowerCase(java.util.Locale.ROOT), caller.getClassName(), caller.getMethodName());
    }

    static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
    static MachineCatalogEntry entry(boolean shelf, NativeWoodStorageVariant wood) {
        return MachineCatalog.loadDefault().get(wood.id(shelf)).orElseThrow();
    }
    static List<MachineCatalogEntry> entries(boolean shelf) {
        return Arrays.stream(NativeWoodStorageVariant.values()).map(wood -> entry(shelf, wood)).toList();
    }
    static List<MachineCatalogEntry> allEntries() {
        var result = new ArrayList<>(entries(true)); result.addAll(entries(false)); return List.copyOf(result);
    }
    static List<MachineCatalogEntry> representatives() {
        var result = new ArrayList<MachineCatalogEntry>();
        for (boolean shelf : new boolean[] {true, false}) for (var wood : WOODS) result.add(entry(shelf, wood));
        return List.copyOf(result);
    }
    static NativeWoodStorageVariant wood(MachineCatalogEntry entry) {
        return NativeWoodStorageVariant.forEntry(entry).orElseThrow();
    }
    static boolean shelf(MachineCatalogEntry entry) { return wood(entry).bookshelf(entry); }
    static ItemStack item(String id) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
        require(!stack.isEmpty(), "missing registered item " + id); return stack;
    }
    static MachineBlockEntity place(ServerLevel level, BlockPos pos, MachineCatalogEntry entry, Direction facing) {
        return B04StorageInserterGameTests.place(level, pos, entry.id().toString(), facing);
    }
    static ServerPlayer player(ServerLevel level, BlockPos pos) { return B04StorageInserterGameTests.player(level, pos); }
    static void close(ServerPlayer actor) { B04StorageInserterGameTests.closePlayer(actor); }
    static InteractionResult click(ServerPlayer actor, BlockPos pos, Direction side) {
        return B04StorageInserterGameTests.click(actor, pos, side, InteractionHand.MAIN_HAND);
    }
    static InteractionResult clickShelf(ServerPlayer actor, BlockPos pos, Direction side, int cell) {
        int column = 6 - cell % 7;
        return B04BookshelfGameTests.click(actor, pos, side, 1.0 / 16 + (column + 0.5) / 8.0, cell / 7 == 0 ? 0.25 : 0.75);
    }
    static InteractionResult clickCrate(ServerPlayer actor, BlockPos pos, int slot) {
        return clickCrate(actor, pos, slot, Direction.UP);
    }
    static InteractionResult clickCrate(ServerPlayer actor, BlockPos pos, int slot, Direction side) {
        Vec3 hit = Vec3.atLowerCornerOf(pos).add((3 + 5 * (slot % 3)) / 16.0, 6.0 / 16, (3 + 5 * (slot / 3)) / 16.0);
        return actor.gameMode.useItemOn(actor, actor.level(), actor.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(hit, side, pos, false));
    }
    static ItemStack bottles(int count, String name) {
        ItemStack stack = new ItemStack(Items.GLASS_BOTTLE, count);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name)); return stack;
    }
    static void clear(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity host) {
            if (host.bookshelf() != null) host.bookshelf().takeContentsForRemoval();
            if (host.bottleCrate() != null) host.bottleCrate().clearContent();
        }
        if (level.getBlockEntity(pos) instanceof Container container) container.clearContent();
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(2)).forEach(net.minecraft.world.entity.Entity::discard);
    }
    static int count(ServerLevel level, BlockPos pos) {
        var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        require(handler != null, "missing native item handler " + pos);
        int result = 0;
        for (int slot = 0; slot < handler.getSlots(); slot++) result += handler.getStackInSlot(slot).getCount();
        return result;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_native_wood_storage")
    public static void allThirtyFourKeepExactWoodPropertiesAndComponentAwareNativeCapabilities(GameTestHelper helper) {
        recordTestInvocation();
        var level = helper.getLevel(); var pos = helper.absolutePos(REL);
        require(NativeWoodStorageVariant.values().length == 17 && allEntries().size() == 34, "expected seventeen native wood pairs");
        try {
            for (var entry : allEntries()) {
                boolean shelf = shelf(entry); var wood = wood(entry);
                var host = place(level, pos, entry, Direction.NORTH); var state = host.getBlockState();
                require(shelf ? host.bookshelf() != null : host.bottleCrate() != null, "native wood dispatch failed " + entry.id());
                require(entry.materialId().isEmpty() && state.getSoundType() == SoundType.WOOD, "native wood inherited material casing");
                require(state.getDestroySpeed(level, pos) == (shelf ? 2F : 0.5F)
                    && state.getBlock().getExplosionResistance() == 2F, "source H/R mismatch " + entry.id());
                require(state.getLightEmission(level, pos) == 0 && state.is(BlockTags.MINEABLE_WITH_AXE), "native wood light/axe mismatch");
                require(item(entry.id().toString()).getMaxStackSize() == wood.maxItemStack(shelf), "Dead64/new33x16 drift");
                if (shelf) require(host.bookshelf().enchantPowerBonus() == 0, "empty wood frame gained MAGICAL bonus");
                for (Direction facing : Direction.Plane.HORIZONTAL) {
                    level.setBlockAndUpdate(pos, state.setValue(HorizontalDirectionalBlock.FACING, facing));
                    var shape = host.getBlockState().getShape(level, pos).bounds();
                    if (shelf) {
                        require(shape.minX == (facing.getAxis() == Direction.Axis.X ? 2.0 / 16 : 0)
                            && shape.minZ == (facing.getAxis() == Direction.Axis.Z ? 2.0 / 16 : 0)
                            && shape.maxX == (facing.getAxis() == Direction.Axis.X ? 14.0 / 16 : 1)
                            && shape.maxZ == (facing.getAxis() == Direction.Axis.Z ? 14.0 / 16 : 1), "native shelf facing bounds drift");
                    } else require(shape.maxY == 6.0 / 16 && host.getBlockState().getCollisionShape(level, pos).bounds().maxY == 10.0 / 16,
                        "crate selection/collision heights drift");
                }
                for (Direction side : Direction.values()) {
                    require(state.getFlammability(level, pos, side) == 150 && state.getFireSpreadSpeed(level, pos, side) == 150, "source fire150 mismatch " + side);
                    var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
                    require(handler != null && handler.getSlots() == (shelf ? 28 : 9) && handler.getSlotLimit(0) == (shelf ? 1 : 64), "native wood capability/limit mismatch");
                }
                var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
                int last = shelf ? 27 : 8;
                ItemStack supplied = shelf ? B04BookshelfLifecycleGameTests.writtenBook(wood.woodName()) : bottles(37, wood.woodName());
                require(handler.insertItem(last, supplied.copy(), true).isEmpty() && count(level, pos) == 0, "simulated insertion changed world");
                require(handler.insertItem(last, supplied.copy(), false).isEmpty(), "all34 component insertion failed");
                require(ItemStack.matches(supplied, handler.extractItem(last, 64, true)) && count(level, pos) == supplied.getCount(), "simulated extraction changed world");
                require(ItemStack.matches(supplied, handler.extractItem(last, 64, false)) && count(level, pos) == 0, "all34 component extraction failed");
                clear(level, pos);
            }
            var foreign = B04StorageInserterGameTests.place(level, pos, FOREIGN_SHELF, Direction.NORTH);
            require(foreign.bookshelf() == null && foreign.bottleCrate() == null
                && item(FOREIGN_SHELF).getMaxStackSize() == 64, "foreign index200 was mistaken for Blue Spruce");
        } finally { clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 220, batch = "b04_native_wood_storage")
    public static void fourWoodsEveryFacingEveryCellAndCoverFacePolicyUseSurvivalClicks(GameTestHelper helper) {
        recordTestInvocation();
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (var entry : representatives()) for (Direction front : Direction.Plane.HORIZONTAL) {
                var host = place(level, pos, entry, front);
                int slots = shelf(entry) ? 28 : 9;
                for (Direction clickSide : shelf(entry) ? List.of(front) : List.of(Direction.values())) for (int slot = 0; slot < slots; slot++) {
                    actor.getInventory().clearContent();
                    ItemStack offered = shelf(entry) ? new ItemStack(Items.BOOK, 2) : bottles(slot + 2, wood(entry).woodName() + slot);
                    ItemStack expected = offered.copyWithCount(shelf(entry) ? 1 : offered.getCount());
                    actor.setItemInHand(InteractionHand.MAIN_HAND, offered);
                    Direction face = slot < 14 ? front : front.getOpposite();
                    require((shelf(entry) ? clickShelf(actor, pos, face, slot % 14) : clickCrate(actor, pos, slot, clickSide)).consumesAction(), "native cell insertion failed");
                    ItemStack stored = shelf(entry) ? host.bookshelf().stackInSlot(slot) : host.bottleCrate().getItem(slot);
                    require(ItemStack.matches(expected, stored), "clicked native wood cell/content wrong " + slot + front);
                    require(actor.getMainHandItem().getCount() == (shelf(entry) ? 1 : 0), "source insertion quantity wrong");
                    require(actor.containerMenu == actor.inventoryMenu, "native wood furniture unexpectedly opened GUI");
                    actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    require((shelf(entry) ? clickShelf(actor, pos, face, slot % 14) : clickCrate(actor, pos, slot, clickSide)).consumesAction(), "native withdrawal failed");
                    require(ItemStack.matches(expected, actor.getMainHandItem()), "withdrawal lost full components/count");
                }
                for (Direction side : Direction.values()) {
                    boolean allowed = shelf(entry) && side.getAxis() != front.getAxis();
                    AttachmentSide attachmentSide = AttachmentDirections.attachmentSide(side);
                    require(host.canInstallAttachment(attachmentSide) == allowed, "native wood cover face policy drift");
                    actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gt6Items.SHUTTER_COVER.get()));
                    click(actor, pos, side);
                    require(host.attachments().attachment(attachmentSide).isPresent() == allowed, "actual cover use bypassed face policy");
                    host.attachments().remove(attachmentSide);
                }
                clear(level, pos);
            }
        } finally { close(actor); clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_native_wood_storage")
    public static void emptyMainHandPassesUnchangedSoOffhandBottleCanUseTheSameNativeWoodCell(GameTestHelper helper) {
        recordTestInvocation();
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (var wood : WOODS) {
                var host = place(level, pos, entry(false, wood), Direction.NORTH);
                ItemStack offered = bottles(37, wood.woodName() + " offhand batch");
                actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                actor.setItemInHand(InteractionHand.OFF_HAND, offered.copy());
                var before = host.bottleCrate().save(level.registryAccess());
                var hit = new BlockHitResult(Vec3.atLowerCornerOf(pos).add(0.5, 6.0 / 16, 0.5), Direction.UP, pos, false);
                var mainResult = actor.gameMode.useItemOn(actor, level, actor.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
                require(mainResult == InteractionResult.PASS, "empty main-hand cell use swallowed offhand interaction " + wood.woodName());
                require(before.equals(host.bottleCrate().save(level.registryAccess())) && actor.getMainHandItem().isEmpty()
                    && ItemStack.matches(offered, actor.getOffhandItem()), "no-op main-hand path changed inventory");
                var offhandResult = actor.gameMode.useItemOn(actor, level, actor.getOffhandItem(), InteractionHand.OFF_HAND, hit);
                require(offhandResult.consumesAction() && actor.getOffhandItem().isEmpty(), "offhand native use did not consume its bottle batch");
                require(ItemStack.matches(offered, host.bottleCrate().getItem(4)) && count(level, pos) == 37,
                    "same-hit offhand use changed cell, components or count");
                require(actor.getMainHandItem().isEmpty() && actor.containerMenu == actor.inventoryMenu, "offhand use mutated other hand or opened a GUI");
                clear(level, pos);
            }
        } finally { close(actor); clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_native_wood_storage")
    public static void nativeWoodFullBackpackRefusesAtomicCrateWithdrawalAndTwoPlayersCannotDuplicate(GameTestHelper helper) {
        recordTestInvocation();
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var first = player(level, pos); var second = player(level, pos);
        try {
            for (var wood : WOODS) {
                var host = place(level, pos, entry(false, wood), Direction.NORTH);
                ItemStack stored = bottles(37, wood.woodName() + " atomic batch"); host.bottleCrate().setItem(4, stored);
                for (int slot = 0; slot < 36; slot++) first.getInventory().setItem(slot, new ItemStack(Items.DIAMOND, 64));
                clickCrate(first, pos, 4);
                require(ItemStack.matches(stored, host.bottleCrate().getItem(4)), "full backpack lost crate stack");
                second.getInventory().clearContent(); clickCrate(second, pos, 4); clickCrate(first, pos, 4);
                require(ItemStack.matches(stored, second.getMainHandItem()) && host.bottleCrate().isEmpty(), "sequential native players duplicated batch");
                clear(level, pos);
            }
        } finally { close(first); close(second); clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_native_wood_storage")
    public static void realEnchantmentMenuReadsOnlyNormalAndEnchantedBooksEvenForRainbowood(GameTestHelper helper) {
        recordTestInvocation();
        var level = helper.getLevel(); var table = helper.absolutePos(REL); var pos = table.east(2); var actor = player(level, table);
        for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
            clear(level, table.offset(offset));
            clear(level, table.offset(offset.getX() / 2, offset.getY(), offset.getZ() / 2));
        }
        level.setBlockAndUpdate(table, Blocks.ENCHANTING_TABLE.defaultBlockState());
        try {
            for (var wood : WOODS) {
                var entry = entry(true, wood); var host = place(level, pos, entry, Direction.WEST);
                for (int mode = 0; mode < 4; mode++) {
                    for (int slot = 0; slot < 28; slot++) host.itemHandler(null).extractItem(slot, 1, false);
                    int power = 0;
                    if (mode > 0) {
                        var content = mode == 1 ? Items.BOOK : mode == 2 ? Items.ENCHANTED_BOOK : Items.PAPER;
                        for (int slot = 0; slot < 24; slot++) require(host.itemHandler(Direction.UP).insertItem(slot, new ItemStack(content), false).isEmpty(), "enchant fixture rejected");
                        power += mode == 1 ? 2 : mode == 2 ? 4 : 0;
                    }
                    require(host.bookshelf().enchantPowerBonus() == power && host.getBlockState().getEnchantPowerBonus(level, pos) == power, "native wood/book enchant weight drift " + wood.woodName());
                    EnchantmentMenu menu = new EnchantmentMenu(1, actor.getInventory(), ContainerLevelAccess.create(level, table));
                    ItemStack input = new ItemStack(Items.DIAMOND_PICKAXE); menu.getSlot(0).set(input);
                    RandomSource random = RandomSource.create(actor.getEnchantmentSeed()); int[] expected = new int[3];
                    for (int slot = 0; slot < 3; slot++) {
                        expected[slot] = EnchantmentHelper.getEnchantmentCost(random, slot, power, input);
                        if (expected[slot] < slot + 1) expected[slot] = 0;
                    }
                    require(Arrays.equals(expected, menu.costs), "vanilla EnchantmentMenu ignored native wood shelf power " + wood.woodName() + "/" + mode);
                    menu.getSlot(0).set(ItemStack.EMPTY);
                }
                clear(level, pos);
            }
        } finally { close(actor); clear(level, pos); clear(level, table); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 240, batch = "b04_native_wood_storage")
    public static void representativeShelvesRotateWithSourceWrenchWorkWithoutReplacingStateOrWorldSideCovers(GameTestHelper helper) {
        recordTestInvocation();
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        var shelves = WOODS.stream().map(wood -> entry(true, wood)).toList();
        record WrenchHit(Direction face, Vec3 local, Direction target) { }
        // Explicit source quadrant expectations, independent of the production target resolver.
        var hits = List.of(
            new WrenchHit(Direction.NORTH, new Vec3(0.5, 0.5, 2.0 / 16), Direction.NORTH), // Same facing still costs work.
            new WrenchHit(Direction.SOUTH, new Vec3(0.5, 0.5, 14.0 / 16), Direction.SOUTH), // Old back face.
            new WrenchHit(Direction.NORTH, new Vec3(0.125, 0.5, 2.0 / 16), Direction.WEST),
            new WrenchHit(Direction.EAST, new Vec3(14.0 / 16, 0.5, 0.5), Direction.EAST), // Covered face becomes front.
            new WrenchHit(Direction.NORTH, new Vec3(0.5, 0.5, 2.0 / 16), Direction.NORTH), // Non-book side before rotation.
            new WrenchHit(Direction.UP, new Vec3(0.125, 1, 0.5), Direction.WEST),
            new WrenchHit(Direction.DOWN, new Vec3(0.5, 0, 0.875), Direction.SOUTH),
            new WrenchHit(Direction.EAST, new Vec3(1, 0.5, 0.125), Direction.NORTH),
            new WrenchHit(Direction.WEST, new Vec3(0, 0.5, 0.875), Direction.SOUTH),
            new WrenchHit(Direction.UP, new Vec3(0.5, 1, 0.5), Direction.UP),
            new WrenchHit(Direction.DOWN, new Vec3(0.5, 0, 0.5), Direction.DOWN),
            new WrenchHit(Direction.NORTH, new Vec3(0.5, 0.875, 2.0 / 16), Direction.UP),
            new WrenchHit(Direction.NORTH, new Vec3(0.5, 0.125, 2.0 / 16), Direction.DOWN));
        try {
            for (var entry : shelves) {
                var host = place(level, pos, entry, Direction.NORTH); var runtime = host.bookshelf();
                var cached = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
                require(runtime != null && cached != null, "rotation fixture has no real shelf capability");
                var written = B04BookshelfLifecycleGameTests.writtenBook(entry.id().toString());
                require(cached.insertItem(0, written.copy(), false).isEmpty()
                    && cached.insertItem(27, B04BookshelfLifecycleGameTests.enchantedBook(level), false).isEmpty()
                    && cached.insertItem(6, new ItemStack(Items.LEVER), false).isEmpty(), "rotation content fixture rejected");
                runtime.click(6, false, ItemStack.EMPTY, actor.getInventory());
                require(runtime.redstoneDelay() == -1, "rotation latch fixture failed");
                var expectedStorage = runtime.save(level.registryAccess());
                var paidUp = org.gt6modern.neoforge.attachment.Gt6Attachments.SHUTTER.defaultAttachment();
                var paidEast = org.gt6modern.neoforge.attachment.Gt6Attachments.REDSTONE_EMITTER.defaultAttachment();
                host.attachments().install(AttachmentSide.UP, paidUp);
                host.attachments().install(AttachmentSide.EAST, paidEast);
                var wrench = B04KeyLockedSafeGameTests.wrench("wrench", "steel");
                wrench.set(DataComponents.CUSTOM_NAME, Component.literal("Shelf facing wrench"));
                actor.setItemInHand(InteractionHand.MAIN_HAND, wrench);
                long wear = 0;
                for (var hit : hits) {
                    Direction before = host.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
                    ItemStack expectedTool = actor.getMainHandItem().copy();
                    boolean valid = hit.target().getAxis().isHorizontal();
                    if (valid) {
                        wear += 100; // Source10000 work / wrench ratio100 =100 damage.
                        ToolItemStateAdapter.write(expectedTool, ToolItemStateAdapter.read(expectedTool).orElseThrow().use(100, true).orElseThrow());
                    }
                    var result = actor.gameMode.useItemOn(actor, level, actor.getMainHandItem(), InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atLowerCornerOf(pos).add(hit.local()), hit.face(), pos, false));
                    require(result.consumesAction() == valid, "wrench accepted vertical target or refused horizontal target " + entry.id() + hit);
                    require(host.getBlockState().getValue(HorizontalDirectionalBlock.FACING) == (valid ? hit.target() : before), "source wrench target mismatch");
                    require(ItemStack.matches(expectedTool, actor.getMainHandItem())
                        && ToolItemStateAdapter.read(actor.getMainHandItem()).orElseThrow().damage() == wear, "wrench source work fee/components changed");
                    require(level.getBlockEntity(pos) == host && host.bookshelf() == runtime
                        && host.itemHandler(null) == cached && level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null) == cached,
                        "facing change replaced the host/runtime/cached handler");
                    require(expectedStorage.equals(runtime.save(level.registryAccess())) && ItemStack.matches(written, cached.getStackInSlot(0)),
                        "rotation lost book components, control state or live handler access");
                    require(host.attachments().attachment(AttachmentSide.UP).orElseThrow().equals(paidUp)
                        && host.attachments().attachment(AttachmentSide.EAST).orElseThrow().equals(paidEast), "rotation changed or removed existing world-side covers");
                    for (var side : List.of(AttachmentSide.DOWN, AttachmentSide.NORTH, AttachmentSide.SOUTH, AttachmentSide.WEST)) {
                        require(host.attachments().attachment(side).isEmpty(), "rotation moved a paid cover to another world face");
                    }
                    require(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(2)).isEmpty(),
                        "facing change ejected inventory or paid covers");
                }
                require(wear == 900 && actor.containerMenu == actor.inventoryMenu, "rotation did not execute9 paid horizontal hits without a GUI");
                clear(level, pos);
            }
        } finally { close(actor); clear(level, pos); }
        helper.succeed();
    }


    @GameTest(template = TEMPLATE, batch = "b04_native_wood_storage")
    public static void twoOrdinaryPlayersInterleaveWithAutomationAndRefusedUsersCannotMutateEitherFamily(GameTestHelper helper) {
        recordTestInvocation();
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var first = player(level, pos); var second = player(level, pos);
        require(first.getClass() == ServerPlayer.class && second.getClass() == ServerPlayer.class
            && !first.isCreative() && !second.isCreative(), "ordinary survival players required");
        try {
            for (var entry : representatives()) {
                first.getInventory().clearContent(); second.getInventory().clearContent();
                first.setPos(Vec3.atCenterOf(pos).add(0, 0, 2)); second.setPos(Vec3.atCenterOf(pos).add(0, 0, 2));
                var host = place(level, pos, entry, Direction.NORTH); var handler = host.itemHandler(Direction.UP);
                ItemStack supplied = shelf(entry) ? B04BookshelfLifecycleGameTests.writtenBook(wood(entry).woodName()) : bottles(37, wood(entry).woodName());
                first.setItemInHand(InteractionHand.MAIN_HAND, supplied.copy());
                require((shelf(entry) ? clickShelf(first, pos, Direction.NORTH, 0) : clickCrate(first, pos, 0)).consumesAction(), "first player insertion failed");
                ItemStack simulated = handler.extractItem(0, 64, true);
                require(ItemStack.matches(supplied, simulated), "automation simulation changed first player's components");
                second.setGameMode(GameType.ADVENTURE);
                var before = host.saveWithFullMetadata(level.registryAccess());
                if (shelf(entry)) clickShelf(second, pos, Direction.NORTH, 0); else clickCrate(second, pos, 0);
                require(before.equals(host.saveWithFullMetadata(level.registryAccess())) && second.getMainHandItem().isEmpty(), "adventure player took stored contents");
                second.setGameMode(GameType.SURVIVAL);
                second.setPos(Vec3.atCenterOf(pos).add(20, 0, 0));
                if (shelf(entry)) clickShelf(second, pos, Direction.NORTH, 0); else clickCrate(second, pos, 0);
                require(before.equals(host.saveWithFullMetadata(level.registryAccess())) && second.getMainHandItem().isEmpty(), "out-of-range player took stored contents");
                second.setPos(Vec3.atCenterOf(pos).add(0, 0, 2));
                if (shelf(entry)) clickShelf(second, pos, Direction.NORTH, 0); else clickCrate(second, pos, 0);
                require(ItemStack.matches(supplied, second.getMainHandItem()) && handler.extractItem(0, 64, false).isEmpty(), "player then automation duplicated one stack");
                second.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                require(handler.insertItem(0, supplied.copy(), false).isEmpty(), "automation reinsertion failed");
                ItemStack recovered = handler.extractItem(0, 64, false);
                if (shelf(entry)) clickShelf(first, pos, Direction.NORTH, 0); else clickCrate(first, pos, 0);
                require(ItemStack.matches(supplied, recovered) && first.getMainHandItem().isEmpty() && count(level, pos) == 0,
                    "automation then player duplicated one stack");
                clear(level, pos);
            }
        } finally { close(first); close(second); clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_native_wood_storage")
    public static void representativeShelvesAcceptOffhandComponentsAndCratesPayOnlyValidWrenchWork(GameTestHelper helper) {
        recordTestInvocation();
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (var wood : WOODS) {
                actor.getInventory().clearContent();
                var shelf = place(level, pos, entry(true, wood), Direction.NORTH);
                ItemStack book = B04BookshelfLifecycleGameTests.writtenBook(wood.woodName());
                actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); actor.setItemInHand(InteractionHand.OFF_HAND, book.copy());
                var hit = new BlockHitResult(B04BookshelfGameTests.hitPoint(pos, Direction.NORTH, 0.875, 0.25), Direction.NORTH, pos, false);
                require(actor.gameMode.useItemOn(actor, level, actor.getOffhandItem(), InteractionHand.OFF_HAND, hit).consumesAction()
                    && actor.getOffhandItem().isEmpty() && actor.getMainHandItem().isEmpty()
                    && ItemStack.matches(book, shelf.bookshelf().stackInSlot(0)), "native offhand shelf use lost its hand/components");
                clear(level, pos);
                var crate = place(level, pos, entry(false, wood), Direction.NORTH);
                ItemStack bottles = bottles(23, wood.woodName()); crate.bottleCrate().setItem(4, bottles);
                var before = crate.bottleCrate().save(level.registryAccess());
                var wrench = B04KeyLockedSafeGameTests.wrench("wrench", "steel");
                actor.setItemInHand(InteractionHand.MAIN_HAND, wrench);
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    long oldDamage = ToolItemStateAdapter.read(wrench).orElseThrow().damage();
                    require(click(actor, pos, side).consumesAction(), "native crate wrench rotation failed");
                    require(crate.getBlockState().getValue(HorizontalDirectionalBlock.FACING) == side
                        && ToolItemStateAdapter.read(wrench).orElseThrow().damage() == oldDamage + 100,
                        "native crate source wrench target/work mismatch");
                    require(level.getBlockEntity(pos) == crate && before.equals(crate.bottleCrate().save(level.registryAccess())), "crate wrench moved world-XZ contents");
                }
                long oldDamage = ToolItemStateAdapter.read(wrench).orElseThrow().damage();
                Direction facing = crate.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
                require(!click(actor, pos, Direction.UP).consumesAction(), "vertical crate wrench target accepted");
                actor.setGameMode(GameType.ADVENTURE); click(actor, pos, Direction.WEST); actor.setGameMode(GameType.SURVIVAL);
                require(crate.getBlockState().getValue(HorizontalDirectionalBlock.FACING) == facing
                    && ToolItemStateAdapter.read(wrench).orElseThrow().damage() == oldDamage && before.equals(crate.bottleCrate().save(level.registryAccess())),
                    "refused crate wrench target charged work or mutated state");
                clear(level, pos);
            }
        } finally { close(actor); clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 600, batch = "b04_native_wood_storage")
    public static void fourWoodButtonsPowerRealLampsForOneHundredTwentyTicksThenLeversLatch(GameTestHelper helper) {
        recordTestInvocation();
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        var sequence = helper.startSequence();
        for (var wood : WOODS) {
            sequence.thenExecute(() -> {
                var host = place(level, pos, entry(true, wood), Direction.NORTH);
                actor.getInventory().clearContent(); host.itemHandler(Direction.UP).insertItem(6, new ItemStack(Items.STONE_BUTTON), false);
                for (Direction side : Direction.values()) level.setBlockAndUpdate(pos.relative(side), Blocks.REDSTONE_LAMP.defaultBlockState());
                clickShelf(actor, pos, Direction.NORTH, 6);
                require(host.bookshelf().redstoneDelay() == 120, "native button did not start source pulse");
                for (Direction side : Direction.values()) require(level.getBlockState(pos.relative(side)).getValue(RedstoneLampBlock.LIT)
                    && host.getBlockState().getDirectSignal(level, pos, side) == 0, "native weak output not consumed by lamp");
                actor.setShiftKeyDown(true); clickShelf(actor, pos, Direction.NORTH, 6); actor.setShiftKeyDown(false);
                require(host.bookshelf().stackInSlot(6).isEmpty() && host.bookshelf().redstoneDelay() == 120, "button removal reset pulse");
            }).thenIdle(119).thenExecute(() -> require(((MachineBlockEntity) level.getBlockEntity(pos)).bookshelf().weakSignal() == 15, "pulse ended early"))
                .thenIdle(6).thenExecute(() -> {
                    var host = (MachineBlockEntity) level.getBlockEntity(pos);
                    for (Direction side : Direction.values()) require(!level.getBlockState(pos.relative(side)).getValue(RedstoneLampBlock.LIT), "pulse lamp did not turn off");
                    host.itemHandler(Direction.UP).insertItem(6, new ItemStack(Items.LEVER), false);
                    actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); clickShelf(actor, pos, Direction.NORTH, 6);
                    require(host.bookshelf().redstoneDelay() == -1, "native lever did not latch");
                }).thenIdle(12).thenExecute(() -> {
                    for (Direction side : Direction.values()) {
                        require(level.getBlockState(pos.relative(side)).getValue(RedstoneLampBlock.LIT), "latched output lost"); clear(level, pos.relative(side));
                    }
                    clear(level, pos);
                });
        }
        sequence.thenExecute(() -> close(actor)).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 1000, batch = "b04_native_wood_storage")
    public static void fourWoodShelvesUseRealPipesHoppersSimulationAndReloadedExtraction(GameTestHelper helper) {
        recordTestInvocation();
        transfer(helper, true);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 1000, batch = "b04_native_wood_storage")
    public static void fourWoodCratesUseRealPipesHoppersSimulationAndReloadedExtraction(GameTestHelper helper) {
        recordTestInvocation();
        transfer(helper, false);
    }

    private static void transfer(GameTestHelper helper, boolean shelf) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var pipe = pos.west(); var input = pos.west(2);
        var output = pos.below(2).east(); var sequence = helper.startSequence();
        for (var wood : WOODS) {
            sequence.thenExecute(() -> {
                place(level, pos, entry(shelf, wood), Direction.NORTH);
                level.setBlockAndUpdate(pipe, Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState());
                level.setBlockAndUpdate(input, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
                ItemStack supplied = transferStack(shelf, wood, 4);
                ((Container) level.getBlockEntity(input)).setItem(0, supplied);
            }).thenWaitUntil(() -> require(count(level, pos) == 4, "waiting hopper→pipe→native wood " + wood))
                .thenExecute(() -> {
                    require(count(level, pipe) == 0 && count(level, input) == 0, "pipe transport duplicated input");
                    var host = (MachineBlockEntity) level.getBlockEntity(pos);
                    var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
                    var saved = host.saveWithFullMetadata(level.registryAccess());
                    require(!handler.extractItem(0, 64, true).isEmpty(), "native endpoint simulation failed");
                    handler.insertItem(shelf ? 27 : 8, new ItemStack(shelf ? Items.BOOK : Items.GLASS_BOTTLE), true);
                    require(saved.equals(host.saveWithFullMetadata(level.registryAccess())), "native endpoint simulation mutated saved state");
                    var restored = BlockEntity.loadStatic(pos, host.getBlockState(), saved, level.registryAccess());
                    require(restored instanceof MachineBlockEntity, "pipeline host save failed to decode");
                    level.removeBlockEntity(pos); level.setBlockEntity(restored);
                    require(handler.extractItem(0, 64, false).isEmpty(), "replaced pipeline host retained authority");
                    level.setBlockAndUpdate(output, Blocks.CHEST.defaultBlockState());
                    level.setBlockAndUpdate(pos.below(2), Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState());
                    level.setBlockAndUpdate(pos.below(), Blocks.HOPPER.defaultBlockState());
                }).thenWaitUntil(() -> require(count(level, output) == 4, "waiting reloaded native wood→hopper→pipe→chest " + wood))
                .thenExecute(() -> {
                    require(count(level, pos) == 0 && count(level, pos.below()) == 0 && count(level, pos.below(2)) == 0, "reloaded pipe extraction duplicated content");
                    var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, output, Direction.UP);
                    ItemStack expected = transferStack(shelf, wood, 1);
                    int total = 0;
                    for (int slot = 0; slot < handler.getSlots(); slot++) {
                        ItemStack stack = handler.getStackInSlot(slot);
                        if (!stack.isEmpty()) { require(ItemStack.isSameItemSameComponents(expected, stack), "pipe changed native item components"); total += stack.getCount(); }
                    }
                    require(total == 4, "pipeline component-aware total changed");
                    for (var target : List.of(pos, pipe, input, pos.below(), pos.below(2), output)) clear(level, target);
                });
        }
        sequence.thenSucceed();
    }
    private static ItemStack transferStack(boolean shelf, NativeWoodStorageVariant wood, int count) {
        ItemStack result = new ItemStack(shelf ? Items.BOOK : Items.GLASS_BOTTLE, count);
        result.set(DataComponents.CUSTOM_NAME, Component.literal(wood.woodName() + " pipe batch")); return result;
    }
}
