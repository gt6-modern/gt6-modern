// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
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
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Real server consumers for L143/L144. In-process players are not independent TCP clients. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04MaterialStorageGameTests {
    static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    static final BlockPos REL = new BlockPos(3, 2, 3);
    static final List<String> MATERIALS = List.of("lead", "thaumium", "lumium", "octine", "tungsten");
    static final String LEAD_SHELF = "gt6modern:machine/storage_item/7100188";
    static final String LEAD_CRATE = "gt6modern:machine/storage_item/8600189";
    private B04MaterialStorageGameTests() { }

    static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
    static List<MachineCatalogEntry> entries(boolean shelf) {
        return MachineCatalog.loadDefault().entries().stream()
            .filter(e -> e.sourceLine() == (shelf ? 143 : 144))
            .filter(e -> e.legacyClass().equals(shelf ? "MultiTileEntityBookShelf" : "MultiTileEntityBottleCrate"))
            .sorted(Comparator.comparingInt(MachineCatalogEntry::legacyId)).toList();
    }
    static MachineCatalogEntry entry(boolean shelf, String material) {
        return entries(shelf).stream().filter(e -> e.materialId().equals("gt6modern:" + material)).findFirst().orElseThrow();
    }
    static List<MachineCatalogEntry> representatives() {
        List<MachineCatalogEntry> result = new ArrayList<>();
        for (boolean shelf : new boolean[] {true, false}) for (String material : MATERIALS) result.add(entry(shelf, material));
        return List.copyOf(result);
    }
    static boolean shelf(MachineCatalogEntry entry) { return entry.sourceLine() == 143; }
    static int magicalBonus(MachineCatalogEntry entry) {
        return entry.materialId().equals("gt6modern:thaumium") || entry.materialId().equals("gt6modern:octine") ? 1 : 0;
    }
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
        Vec3 hit = Vec3.atLowerCornerOf(pos).add((3 + 5 * (slot % 3)) / 16.0, 6.0 / 16, (3 + 5 * (slot / 3)) / 16.0);
        return actor.gameMode.useItemOn(actor, actor.level(), actor.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(hit, Direction.UP, pos, false));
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

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_material_storage")
    public static void allOneHundredTwentyHaveExactMaterialPropertiesAndNativeCapabilities(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (boolean shelf : new boolean[] {true, false}) {
                require(entries(shelf).size() == 60, "source family must have exactly60 materials");
                for (int index = 0; index < 60; index++) {
                    var entry = entries(shelf).get(index);
                    require(entry.legacyId() == (shelf ? 7100 : 8600) + index, "source material order/identity changed");
                    var host = place(level, pos, entry, Direction.NORTH); var state = host.getBlockState();
                    require(shelf ? host.bookshelf() != null : host.bottleCrate() != null, "material shell lacks storage runtime");
                    require(state.getSoundType() == SoundType.METAL, "material storage inherited wood sound");
                    require(Math.abs(state.getDestroySpeed(level, pos) - Float.parseFloat(entry.hardness())) < 0.0001F, "source hardness mismatch " + entry.id());
                    require(Math.abs(state.getBlock().getExplosionResistance() - Float.parseFloat(entry.resistance())) < 0.0001F, "source resistance mismatch " + entry.id());
                    require(state.getLightEmission(level, pos) == 0, "GLOWING frame must not emit world light");
                    require(!state.is(BlockTags.MINEABLE_WITH_AXE), "material product inherited wood axe tag");
                    require(item(entry.id().toString()).getMaxStackSize() == (index == 0 ? 64 : 16), "historical64/new16 item policy drift");
                    for (Direction side : Direction.values()) {
                        require(state.getFlammability(level, pos, side) == 0 && state.getFireSpreadSpeed(level, pos, side) == 0, "material product burns " + side);
                        var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
                        require(handler != null && handler.getSlots() == (shelf ? 28 : 9), "material capability not registered " + side);
                        require(handler.getSlotLimit(0) == (shelf ? 1 : 64), "native slot limit drift");
                    }
                    actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WOODEN_PICKAXE));
                    require(state.canHarvestBlock(level, pos, actor) == !shelf, "source wrench/pickaxe0 distinction changed");
                    clear(level, pos);
                }
            }
        } finally { close(actor); clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 220, batch = "b04_material_storage")
    public static void fiveMaterialsEveryFacingEveryCellAndCoverFacePolicyUseSurvivalClicks(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (var entry : representatives()) for (Direction front : Direction.Plane.HORIZONTAL) {
                var host = place(level, pos, entry, front);
                int slots = shelf(entry) ? 28 : 9;
                for (int slot = 0; slot < slots; slot++) {
                    actor.getInventory().clearContent();
                    ItemStack offered = shelf(entry) ? new ItemStack(Items.BOOK, 2) : bottles(slot + 2, entry.materialId() + slot);
                    ItemStack expected = offered.copyWithCount(shelf(entry) ? 1 : offered.getCount());
                    actor.setItemInHand(InteractionHand.MAIN_HAND, offered);
                    Direction face = slot < 14 ? front : front.getOpposite();
                    require((shelf(entry) ? clickShelf(actor, pos, face, slot % 14) : clickCrate(actor, pos, slot)).consumesAction(), "native cell insertion failed");
                    ItemStack stored = shelf(entry) ? host.bookshelf().stackInSlot(slot) : host.bottleCrate().getItem(slot);
                    require(ItemStack.matches(expected, stored), "clicked material cell/content wrong " + slot + front);
                    require(actor.getMainHandItem().getCount() == (shelf(entry) ? 1 : 0), "source insertion quantity wrong");
                    require(actor.containerMenu == actor.inventoryMenu, "material furniture unexpectedly opened GUI");
                    actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    require((shelf(entry) ? clickShelf(actor, pos, face, slot % 14) : clickCrate(actor, pos, slot)).consumesAction(), "native withdrawal failed");
                    require(ItemStack.matches(expected, actor.getMainHandItem()), "withdrawal lost full components/count");
                }
                for (Direction side : Direction.values()) {
                    boolean allowed = shelf(entry) && side.getAxis() != front.getAxis();
                    AttachmentSide attachmentSide = AttachmentDirections.attachmentSide(side);
                    require(host.canInstallAttachment(attachmentSide) == allowed, "material cover face policy drift");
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

    @GameTest(template = TEMPLATE, batch = "b04_material_storage")
    public static void emptyMainHandPassesUnchangedSoOffhandBottleCanUseTheSameMaterialCell(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (String material : MATERIALS) {
                var host = place(level, pos, entry(false, material), Direction.NORTH);
                ItemStack offered = bottles(37, material + " offhand batch");
                actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                actor.setItemInHand(InteractionHand.OFF_HAND, offered.copy());
                var before = host.bottleCrate().save(level.registryAccess());
                var hit = new BlockHitResult(Vec3.atLowerCornerOf(pos).add(0.5, 6.0 / 16, 0.5), Direction.UP, pos, false);
                var mainResult = actor.gameMode.useItemOn(actor, level, actor.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
                require(mainResult == InteractionResult.PASS, "empty main-hand cell use swallowed offhand interaction " + material);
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

    @GameTest(template = TEMPLATE, batch = "b04_material_storage")
    public static void fullBackpackRefusesAtomicCrateWithdrawalAndTwoPlayersCannotDuplicate(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var first = player(level, pos); var second = player(level, pos);
        try {
            for (String material : MATERIALS) {
                var host = place(level, pos, entry(false, material), Direction.NORTH);
                ItemStack stored = bottles(37, material + " atomic batch"); host.bottleCrate().setItem(4, stored);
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

    @GameTest(template = TEMPLATE, batch = "b04_material_storage")
    public static void realEnchantmentMenuConsumesMagicalFramePlusNormalAndEnchantedBookWeights(GameTestHelper helper) {
        var level = helper.getLevel(); var table = helper.absolutePos(REL); var pos = table.east(2); var actor = player(level, table);
        for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
            clear(level, table.offset(offset));
            clear(level, table.offset(offset.getX() / 2, offset.getY(), offset.getZ() / 2));
        }
        level.setBlockAndUpdate(table, Blocks.ENCHANTING_TABLE.defaultBlockState());
        try {
            for (String material : MATERIALS) {
                var entry = entry(true, material); var host = place(level, pos, entry, Direction.WEST);
                for (int mode = 0; mode < 4; mode++) {
                    for (int slot = 0; slot < 28; slot++) host.itemHandler(null).extractItem(slot, 1, false);
                    int power = magicalBonus(entry);
                    if (mode > 0) {
                        var content = mode == 1 ? Items.BOOK : mode == 2 ? Items.ENCHANTED_BOOK : Items.PAPER;
                        for (int slot = 0; slot < 24; slot++) require(host.itemHandler(Direction.UP).insertItem(slot, new ItemStack(content), false).isEmpty(), "enchant fixture rejected");
                        power += mode == 1 ? 2 : mode == 2 ? 4 : 0;
                    }
                    require(host.bookshelf().enchantPowerBonus() == power && host.getBlockState().getEnchantPowerBonus(level, pos) == power, "material+book enchant weight drift " + material);
                    EnchantmentMenu menu = new EnchantmentMenu(1, actor.getInventory(), ContainerLevelAccess.create(level, table));
                    ItemStack input = new ItemStack(Items.DIAMOND_PICKAXE); menu.getSlot(0).set(input);
                    RandomSource random = RandomSource.create(actor.getEnchantmentSeed()); int[] expected = new int[3];
                    for (int slot = 0; slot < 3; slot++) {
                        expected[slot] = EnchantmentHelper.getEnchantmentCost(random, slot, power, input);
                        if (expected[slot] < slot + 1) expected[slot] = 0;
                    }
                    require(Arrays.equals(expected, menu.costs), "vanilla EnchantmentMenu ignored material shelf power " + material + "/" + mode);
                    menu.getSlot(0).set(ItemStack.EMPTY);
                }
                clear(level, pos);
            }
        } finally { close(actor); clear(level, pos); clear(level, table); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180, batch = "b04_material_storage")
    public static void materialButtonPowersRealLampsForOneHundredTwentyTicksThenLatchPersists(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        var host = place(level, pos, entry(true, "octine"), Direction.NORTH);
        host.itemHandler(Direction.UP).insertItem(6, new ItemStack(Items.STONE_BUTTON), false);
        for (Direction side : Direction.values()) level.setBlockAndUpdate(pos.relative(side), Blocks.REDSTONE_LAMP.defaultBlockState());
        clickShelf(actor, pos, Direction.NORTH, 6);
        require(host.bookshelf().redstoneDelay() == 120, "material button did not start source pulse");
        for (Direction side : Direction.values()) {
            require(level.getBlockState(pos.relative(side)).getValue(RedstoneLampBlock.LIT), "material signal not consumed by lamp " + side);
            require(host.getBlockState().getDirectSignal(level, pos, side) == 0, "material shelf invented strong power");
        }
        actor.setShiftKeyDown(true); clickShelf(actor, pos, Direction.NORTH, 6); actor.setShiftKeyDown(false);
        require(host.bookshelf().stackInSlot(6).isEmpty() && host.bookshelf().redstoneDelay() == 120, "button removal reset pulse");
        helper.startSequence().thenIdle(119).thenExecute(() -> require(host.bookshelf().weakSignal() == 15, "pulse ended early"))
            .thenIdle(6).thenExecute(() -> {
                for (Direction side : Direction.values()) require(!level.getBlockState(pos.relative(side)).getValue(RedstoneLampBlock.LIT), "pulse lamp did not turn off");
                host.itemHandler(Direction.UP).insertItem(6, new ItemStack(Items.LEVER), false);
                actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); clickShelf(actor, pos, Direction.NORTH, 6);
                require(host.bookshelf().redstoneDelay() == -1, "material lever did not latch");
            }).thenIdle(12).thenExecute(() -> {
                for (Direction side : Direction.values()) {
                    require(level.getBlockState(pos.relative(side)).getValue(RedstoneLampBlock.LIT), "latched output lost"); clear(level, pos.relative(side));
                }
                close(actor); clear(level, pos);
            }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300, batch = "b04_material_storage")
    public static void existingPipesAndHoppersDeliverAndExtractMaterialBooks(GameTestHelper helper) {
        transferThroughNativeConsumers(helper, true);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300, batch = "b04_material_storage")
    public static void existingPipesAndHoppersDeliverAndExtractMaterialBottles(GameTestHelper helper) {
        transferThroughNativeConsumers(helper, false);
    }

    private static void transferThroughNativeConsumers(GameTestHelper helper, boolean shelf) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var pipe = pos.west(); var input = pos.west(2);
        place(level, pos, entry(shelf, "tungsten"), Direction.NORTH);
        level.setBlockAndUpdate(pipe, Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState());
        level.setBlockAndUpdate(input, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
        ((Container) level.getBlockEntity(input)).setItem(0, new ItemStack(shelf ? Items.BOOK : Items.GLASS_BOTTLE, 4));
        helper.startSequence().thenWaitUntil(() -> {
            require(count(level, pos) == 4, "waiting real hopper→pipe→material storage");
        }).thenExecute(() -> {
            require(count(level, pipe) == 0 && count(level, input) == 0, "transport duplicated input");
            if (shelf) {
                var host = (MachineBlockEntity) level.getBlockEntity(pos);
                for (int slot = 0; slot < 28; slot++) require(host.bookshelf().stackInSlot(slot).getCount() <= 1, "pipe violated one-book slot limit");
            }
            level.setBlockAndUpdate(pos.below(2), Blocks.CHEST.defaultBlockState());
            level.setBlockAndUpdate(pos.below(), Blocks.HOPPER.defaultBlockState());
        }).thenWaitUntil(() -> {
            require(count(level, pos.below(2)) == 4, "waiting material storage→hopper→chest");
        }).thenExecute(() -> {
            require(count(level, pos) == 0 && count(level, pos.below()) == 0, "extraction duplicated content");
            clear(level, pos); clear(level, pipe); clear(level, input); clear(level, pos.below()); clear(level, pos.below(2));
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 240, batch = "b04_material_storage")
    public static void allSixtySixBookshelvesRotateWithSourceWrenchWorkWithoutReplacingStateOrWorldSideCovers(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        var shelves = new ArrayList<>(entries(true));
        for (var wood : org.gt6modern.core.machine.BookshelfVariant.values()) {
            shelves.add(MachineCatalog.loadDefault().get(wood.id()).orElseThrow());
        }
        require(shelves.size() == 66, "rotation regression needs60 material and6 existing wood shelves");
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

    @GameTest(template = TEMPLATE, batch = "b04_material_storage")
    public static void materialBookshelfWrenchQualityWearAndWoodRegressionRemainDistinct(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            var steel = place(level, pos, entry(true, "steel"), Direction.NORTH);
            actor.setItemInHand(InteractionHand.MAIN_HAND, B04KeyLockedSafeGameTests.wrench("wrench", "lead"));
            require(!steel.getBlockState().canHarvestBlock(level, pos, actor), "under-quality wrench harvested steel shelf");
            clear(level, pos);
            var lead = place(level, pos, entry(true, "lead"), Direction.NORTH);
            var wrench = B04KeyLockedSafeGameTests.wrench("wrench", "steel"); actor.setItemInHand(InteractionHand.MAIN_HAND, wrench);
            require(lead.getBlockState().canHarvestBlock(level, pos, actor), "steel wrench rejected lead shelf");
            lead.itemHandler(null).insertItem(0, new ItemStack(Items.BOOK), false);
            float hardness = lead.getBlockState().getDestroySpeed(level, pos);
            require(actor.gameMode.destroyBlock(pos) && level.isEmptyBlock(pos), "native wrench harvest failed");
            require(ToolItemStateAdapter.read(wrench).orElseThrow().damage() == (long) Math.ceil(50.0 * hardness), "shelf wrench paid wrong hardness wear");
            int shells = actor.getInventory().countItem(item(LEAD_SHELF).getItem()) + level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(2))
                .stream().filter(e -> e.getItem().is(item(LEAD_SHELF).getItem())).mapToInt(e -> e.getItem().getCount()).sum();
            require(shells == 1, "native shelf harvest must retain exactly one shell");
            require(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(2)).stream()
                .filter(e -> e.getItem().is(Items.BOOK)).mapToInt(e -> e.getItem().getCount()).sum() == 1, "harvest must scatter the book once");
            clear(level, pos);
            for (String id : List.of("gt6modern:machine/storage_item/7000226", "gt6modern:machine/storage_item/8700229")) {
                var wood = B04StorageInserterGameTests.place(level, pos, id, Direction.NORTH);
                require(wood.getBlockState().getSoundType() == SoundType.WOOD, "material properties leaked into wood sound");
                for (Direction side : Direction.values()) require(wood.getBlockState().getFlammability(level, pos, side) == 150
                    && wood.getBlockState().getFireSpreadSpeed(level, pos, side) == 150, "material fire immunity leaked into wood");
                require(wood.getBlockState().is(BlockTags.MINEABLE_WITH_AXE), "wood lost axe tag"); clear(level, pos);
            }
        } finally { close(actor); clear(level, pos); }
        helper.succeed();
    }
    static net.minecraft.nbt.CompoundTag historicalCrateSnapshot(MachineBlockEntity host, ServerLevel level, int count) {
        var snapshot = host.saveWithFullMetadata(level.registryAccess());
        var machine = new net.minecraft.nbt.CompoundTag(); machine.putInt("schema_version", 2);
        machine.putString("machine_id", host.entry().id().toString());
        var runtime = new CatalogBottleCrateRuntime(() -> {}, actor -> false, () -> false);
        runtime.setItem(0, bottles(count, "incoming-paid-crate"));
        machine.put("catalog_bottle_crate", runtime.save(level.registryAccess()));
        machine.put("covers", B04MaterialStorageLifecycleGameTests.paidCovers());
        snapshot.put("gt6modern_machine", machine); return snapshot;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300, batch = "b04_material_storage")
    public static void historicalCratesKeepOpaqueSnapshotsThroughRealEntryPointsAndRecoverPaidCoversOnce(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var actor = player(level, pos);
        try {
            for (String identity : List.of("gt6modern:machine/storage_item/8700229", LEAD_CRATE)) {
                for (int schema : new int[]{1, 2}) for (boolean reused : new boolean[]{false, true}) {
                    for (int mode = 0; mode < 10; mode++) {
                        clear(level, pos); var host = B04StorageInserterGameTests.place(level, pos, identity, Direction.NORTH);
                        if (reused) host.loadAdditional(historicalCrateSnapshot(host, level, 11), level.registryAccess());
                        var cached = host.itemHandler(Direction.UP);
                        var supported = historicalCrateSnapshot(host, level, 7);
                        var broken = supported.copy(); var machine = broken.getCompound("gt6modern_machine");
                        machine.putInt("schema_version", schema);
                        switch (mode) {
                            case 0 -> machine.putString("catalog_bottle_crate", "unreadable-bottles");
                            case 1 -> machine.getCompound("catalog_bottle_crate").putInt("schema_version", 91);
                            case 2 -> machine.getCompound("catalog_bottle_crate").putInt("size", -1);
                            case 3 -> machine.putString("covers", "unreadable-paid-covers");
                            case 4 -> machine.getCompound("covers").putInt("schema_version", 91);
                            case 5 -> machine.getCompound("covers").getList("sides", 10).getCompound(0)
                                .putString("id", "gt6modern:unknown_paid_cover");
                            case 6 -> {
                                var bad = new net.minecraft.nbt.ListTag(); bad.add(net.minecraft.nbt.StringTag.valueOf("wrong-side-type"));
                                machine.getCompound("covers").put("sides", bad);
                            }
                            case 7 -> machine.getCompound("covers").putString("host_state", "wrong-host-state-type");
                            case 8 -> { machine.putInt("schema_version", 91); machine.remove("catalog_bottle_crate"); }
                            case 9 -> broken.putString("gt6modern_machine", "unreadable-complete-root");
                            default -> throw new AssertionError();
                        }
                        var expected = broken.get("gt6modern_machine").copy();
                        host.loadAdditional(broken, level.registryAccess());
                        require(host.hasUnreadableBottleCrateSnapshot(), "bad historical crate was not isolated mode=" + mode);
                        require(cached != null && cached.getStackInSlot(0).isEmpty()
                            && cached.extractItem(0, 64, false).isEmpty(), "cached handler exposed stale bottles");
                        require(cached.insertItem(0, bottles(3, "blocked-insert"), false).getCount() == 3, "opaque crate accepted automation");
                        actor.setItemInHand(InteractionHand.MAIN_HAND, bottles(3, "blocked-click"));
                        var offered = actor.getMainHandItem().copy(); clickCrate(actor, pos, 0);
                        require(ItemStack.matches(offered, actor.getMainHandItem()), "opaque crate changed player bottles");
                        var wrench = B04KeyLockedSafeGameTests.wrench("wrench", "steel"); actor.setItemInHand(InteractionHand.MAIN_HAND, wrench);
                        var originalWrench = wrench.copy(); click(actor, pos, Direction.EAST);
                        require(ItemStack.matches(originalWrench, actor.getMainHandItem())
                            && host.getBlockState().getValue(HorizontalDirectionalBlock.FACING) == Direction.NORTH,
                            "opaque crate rotated or consumed wrench payment");
                        actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(identity.equals(LEAD_CRATE) ? Items.WOODEN_PICKAXE : Items.WOODEN_AXE));
                        actor.gameMode.destroyBlock(pos); require(level.getBlockEntity(pos) == host, "opaque crate allowed mining");
                        for (var modeExplosion : new net.minecraft.world.level.Explosion.BlockInteraction[]{
                                net.minecraft.world.level.Explosion.BlockInteraction.DESTROY,
                                net.minecraft.world.level.Explosion.BlockInteraction.DESTROY_WITH_DECAY}) {
                            var center = Vec3.atCenterOf(pos); var shells = new ArrayList<ItemStack>();
                            var explosion = new net.minecraft.world.level.Explosion(level, null, center.x, center.y, center.z, 1, false, modeExplosion);
                            host.getBlockState().onExplosionHit(level, pos, explosion, (stack, where) -> shells.add(stack.copy()));
                            require(level.getBlockEntity(pos) == host && shells.isEmpty(), "opaque crate exploded before preservation gate");
                            host.getBlockState().getBlock().onBlockExploded(host.getBlockState(), level, pos, explosion);
                            require(level.getBlockEntity(pos) == host, "direct explosion removal lost opaque crate");
                        }
                        host.dropBottleCrateLegacyCovers(level, pos);
                        MachineBlockEntity.serverTick(level, pos, host.getBlockState(), host);
                        require(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(3)).isEmpty(),
                            "opaque crate emitted stale cover refund or loose items");
                        var saved = host.saveWithFullMetadata(level.registryAccess());
                        require(expected.equals(saved.get("gt6modern_machine")), "opaque incoming record was changed on resave");
                        clear(level, pos); host = B04StorageInserterGameTests.place(level, pos, identity, Direction.NORTH);
                        host.loadAdditional(saved, level.registryAccess());
                        require(host.hasUnreadableBottleCrateSnapshot()
                            && expected.equals(host.saveWithFullMetadata(level.registryAccess()).get("gt6modern_machine")),
                            "fresh reload lost original opaque record");
                        host.loadAdditional(supported, level.registryAccess());
                        require(!host.hasUnreadableBottleCrateSnapshot()
                            && ItemStack.matches(bottles(7, "incoming-paid-crate"), host.bottleCrate().getItem(0)),
                            "supported snapshot did not replace stale inventory");
                        B04MaterialStorageLifecycleGameTests.assertInactiveCrateCovers(level, host);
                        var readable = host.saveWithFullMetadata(level.registryAccess()); host.loadAdditional(readable, level.registryAccess());
                        require(actor.gameMode.destroyBlock(pos) && level.isEmptyBlock(pos), "recovered historical crate cannot be harvested");
                        host.dropBottleCrateLegacyCovers(level, pos); host.dropBottleCrateLegacyCovers(level, pos);
                        var drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(3));
                        for (var cover : List.of(Gt6Items.SHUTTER_COVER.get(), Gt6Items.REDSTONE_EMITTER_COVER.get())) {
                            require(drops.stream().filter(e -> e.getItem().is(cover)).mapToInt(e -> e.getItem().getCount()).sum() == 1,
                                "paid cover was lost or refunded more than once");
                        }
                        var carriers = drops.stream().filter(e -> e.getItem().is(item(identity).getItem())).toList();
                        require(carriers.size() == 1 && carriers.getFirst().getItem().getCount() == 1, "recovered crate shell was lost or duplicated");
                        var carrier = carriers.getFirst().getItem();
                        var state = BottleCratePortable.read(carrier, carrier.getItem(), host.entry(), level.registryAccess()).orElseThrow();
                        var restored = new CatalogBottleCrateRuntime(() -> {}, player -> false, () -> false); restored.load(state, level.registryAccess());
                        require(ItemStack.matches(bottles(7, "incoming-paid-crate"), restored.getItem(0)), "recovered portable bottle components changed");
                    }
                }
            }
            helper.succeed();
        } finally { close(actor); clear(level, pos); }
    }

    @GameTest(template = TEMPLATE, batch = "b04_material_storage")
    public static void historicalCrateSupportedEmptySnapshotClearsOldBottlesAndPaidRefunds(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL);
        try {
            for (String identity : List.of("gt6modern:machine/storage_item/8700229", LEAD_CRATE)) {
                for (int schema : new int[]{1, 2}) {
                    clear(level, pos); var host = B04StorageInserterGameTests.place(level, pos, identity, Direction.NORTH);
                    var original = historicalCrateSnapshot(host, level, 11); host.loadAdditional(original, level.registryAccess());
                    var broken = original.copy(); broken.getCompound("gt6modern_machine").putString("covers", "unreadable");
                    host.loadAdditional(broken, level.registryAccess()); require(host.hasUnreadableBottleCrateSnapshot(), "opaque reset fixture failed");
                    var generic = original.copy(); var machine = generic.getCompound("gt6modern_machine");
                    machine.putInt("schema_version", schema); machine.remove("catalog_bottle_crate"); machine.remove("covers");
                    host.loadAdditional(generic, level.registryAccess());
                    require(!host.hasUnreadableBottleCrateSnapshot() && host.bottleCrate().isEmpty(), "generic empty snapshot retained old bottles");
                    var saved = host.saveWithFullMetadata(level.registryAccess()); host.loadAdditional(saved, level.registryAccess());
                    level.destroyBlock(pos, true); host.dropBottleCrateLegacyCovers(level, pos);
                    var drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(3));
                    require(drops.size() == 1 && ItemStack.isSameItemSameComponents(drops.getFirst().getItem(), item(identity)),
                        "generic empty snapshot replayed stale covers or bottle carrier state");
                }
            }
            helper.succeed();
        } finally { clear(level, pos); }
    }

    public static void opaqueHistoricalCratesRejectVanillaFireEngineAndBossPermissionHooksUntilRecovery(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var fire = pos.east();
        var floor = fire.below(); var originalFloor = level.getBlockState(floor);
        require(level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOFIRETICK), "fire test requires ordinary doFireTick=true");
        var wither = net.minecraft.world.entity.EntityType.WITHER.create(level);
        var dragon = net.minecraft.world.entity.EntityType.ENDER_DRAGON.create(level);
        require(wither != null && dragon != null, "missing unspawned boss permission fixtures");
        try {
            for (String identity : List.of("gt6modern:machine/storage_item/8700229", LEAD_CRATE)) {
                for (boolean badCovers : new boolean[]{false, true}) for (boolean reused : new boolean[]{false, true}) {
                    level.setBlockAndUpdate(fire, Blocks.AIR.defaultBlockState()); clear(level, pos);
                    var host = B04StorageInserterGameTests.place(level, pos, identity, Direction.NORTH);
                    if (reused) host.loadAdditional(historicalCrateSnapshot(host, level, 11), level.registryAccess());
                    var supported = historicalCrateSnapshot(host, level, 7); var broken = supported.copy();
                    if (badCovers) broken.getCompound("gt6modern_machine").putString("covers", "undecodable-paid-covers");
                    else broken.getCompound("gt6modern_machine").getCompound("catalog_bottle_crate").putInt("schema_version", 91);
                    host.loadAdditional(broken, level.registryAccess()); var original = broken.get("gt6modern_machine").copy();
                    require(host.hasUnreadableBottleCrateSnapshot(), "opaque fire fixture failed");
                    for (Direction side : Direction.values()) {
                        require(host.getBlockState().getFlammability(level, pos, side) == 0
                            && host.getBlockState().getFireSpreadSpeed(level, pos, side) == 0
                            && !host.getBlockState().isFlammable(level, pos, side), "opaque crate advertises a burnable face");
                        require(!net.minecraft.world.level.block.piston.PistonBaseBlock.isPushable(
                            host.getBlockState(), level, pos, side, true, side), "opaque block entity became piston-pushable");
                    }
                    require(host.getBlockState().blocksMotion(), "fluid replacement precondition unexpectedly permits this crate");
                    require(!host.getBlockState().is(BlockTags.ENDERMAN_HOLDABLE), "historical crate unexpectedly enters Enderman carry set");
                    require(!host.getBlockState().canEntityDestroy(level, pos, wither)
                        && !host.getBlockState().canEntityDestroy(level, pos, dragon), "opaque crate permits boss destruction");
                    level.setBlockAndUpdate(floor, Blocks.NETHERRACK.defaultBlockState());
                    level.setBlockAndUpdate(fire, Blocks.FIRE.defaultBlockState());
                    // Deterministic direct calls to the real vanilla fire engine, not claimed as scheduled execution.
                    for (int tick = 0; tick < 64; tick++) {
                        var state = level.getBlockState(fire); require(state.is(Blocks.FIRE), "persistent fire fixture extinguished");
                        state.tick(level, fire, net.minecraft.util.RandomSource.create(840410L + tick));
                        require(level.getBlockEntity(pos) == host, "vanilla fire removed opaque historical crate");
                    }
                    require(original.equals(host.saveWithFullMetadata(level.registryAccess()).get("gt6modern_machine")),
                        "fire exposure changed the complete opaque paid record");
                    require(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(3)).isEmpty(),
                        "opaque fire exposure emitted a stale refund or inventory");
                    host.loadAdditional(supported, level.registryAccess()); require(!host.hasUnreadableBottleCrateSnapshot(), "fire guard did not release after supported recovery");
                    for (Direction side : Direction.values()) {
                        int expected = identity.equals(LEAD_CRATE) ? 0 : 150;
                        require(host.getBlockState().getFlammability(level, pos, side) == expected
                            && host.getBlockState().getFireSpreadSpeed(level, pos, side) == expected,
                            "normal Oak/Lead fire contract changed after recovery");
                    }
                    require(host.getBlockState().canEntityDestroy(level, pos, wither)
                        && host.getBlockState().canEntityDestroy(level, pos, dragon), "boss permission remains blocked for readable crate");
                    for (int tick = 0; tick < 64 && level.getBlockEntity(pos) == host; tick++) {
                        level.getBlockState(fire).tick(level, fire, net.minecraft.util.RandomSource.create(840410L + tick));
                    }
                    require(identity.equals(LEAD_CRATE) ? level.getBlockEntity(pos) == host : level.getBlockEntity(pos) != host,
                        "real vanilla fire did not distinguish normal flammable Oak from material Lead");
                    level.setBlockAndUpdate(fire, Blocks.AIR.defaultBlockState()); clear(level, pos);
                }
            }
            helper.succeed();
        } finally {
            level.setBlockAndUpdate(fire, Blocks.AIR.defaultBlockState()); clear(level, pos);
            level.setBlockAndUpdate(floor, originalFloor); wither.discard(); dragon.discard();
        }
    }

    public static void opaqueOakRetainsPaidSnapshotAcrossActualScheduledFireTicks(GameTestHelper helper) {
        var level = helper.getLevel(); var pos = helper.absolutePos(REL); var fire = pos.east();
        var floor = fire.below(); var originalFloor = level.getBlockState(floor);
        require(level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOFIRETICK), "scheduled fire requires ordinary doFireTick=true");
        clear(level, pos); var host = B04StorageInserterGameTests.place(level, pos, "gt6modern:machine/storage_item/8700229", Direction.NORTH);
        var broken = historicalCrateSnapshot(host, level, 7); broken.getCompound("gt6modern_machine").putString("catalog_bottle_crate", "future-main");
        host.loadAdditional(broken, level.registryAccess()); var original = broken.get("gt6modern_machine").copy();
        level.setBlockAndUpdate(floor, Blocks.NETHERRACK.defaultBlockState()); level.setBlockAndUpdate(fire, Blocks.FIRE.defaultBlockState());
        long firstDue = scheduledMaterialFireTick(level, fire), started = level.getGameTime();
        require(firstDue > started && firstDue <= started + 39, "vanilla fire did not enqueue its30..39tick initial update");
        helper.startSequence().thenIdle(120).thenExecute(() -> {
            try {
                // No direct fire.tick call occurs in this test. A later queued deadline proves the engine ran and re-enqueued itself.
                require(level.getGameTime() > firstDue && scheduledMaterialFireTick(level, fire) > firstDue,
                    "scheduled fire did not actually execute and re-enqueue");
                require(level.getBlockEntity(pos) == host && host.hasUnreadableBottleCrateSnapshot(), "scheduled fire destroyed isolated Oak");
                require(original.equals(host.saveWithFullMetadata(level.registryAccess()).get("gt6modern_machine")), "scheduled fire lost paid snapshot bytes");
                require(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pos).inflate(3)).isEmpty(), "scheduled fire emitted a premature refund");
            } finally {
                level.setBlockAndUpdate(fire, Blocks.AIR.defaultBlockState()); clear(level, pos); level.setBlockAndUpdate(floor, originalFloor);
            }
        }).thenSucceed();
    }

    private static long scheduledMaterialFireTick(ServerLevel level, BlockPos pos) {
        var ticks = level.getChunkAt(pos).getBlockTicks();
        require(ticks instanceof net.minecraft.world.ticks.LevelChunkTicks<?>, "fire chunk has no inspectable ordinary tick queue");
        return ((net.minecraft.world.ticks.LevelChunkTicks<?>) ticks).getAll()
            .filter(tick -> tick.pos().equals(pos) && tick.type() == Blocks.FIRE)
            .mapToLong(net.minecraft.world.ticks.ScheduledTick::triggerTick).min().orElse(-1);
    }


    /** Required execution-profile cases; original bodies and identities stay unchanged. */
    @net.minecraft.gametest.framework.GameTestGenerator
    public static java.util.Collection<net.minecraft.gametest.framework.TestFunction> requiredProfileTests() {
        if (!org.gt6modern.neoforge.gametest.RequiredGameTestProfiles.enabled("ordinary")) return java.util.List.of();
        return java.util.List.of(
            new net.minecraft.gametest.framework.TestFunction("b04_material_storage",
                "opaquehistoricalcratesrejectvanillafireengineandbosspermissionhooksuntilrecovery", "gt6modern:" + TEMPLATE,
                net.minecraft.world.level.block.Rotation.NONE, 220, 0L, true, false, 1, 1, false,
                B04MaterialStorageGameTests::opaqueHistoricalCratesRejectVanillaFireEngineAndBossPermissionHooksUntilRecovery),
            new net.minecraft.gametest.framework.TestFunction("b04_material_storage",
                "opaqueoakretainspaidsnapshotacrossactualscheduledfireticks", "gt6modern:" + TEMPLATE,
                net.minecraft.world.level.block.Rotation.NONE, 220, 0L, true, false, 1, 1, false,
                B04MaterialStorageGameTests::opaqueOakRetainsPaidSnapshotAcrossActualScheduledFireTicks));
    }
}
