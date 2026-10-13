// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.BookshelfVariant;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Native world consumers and survival game-mode interactions for all six source shelves. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04BookshelfGameTests {
    static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    static final BlockPos REL = new BlockPos(3, 2, 3);
    private B04BookshelfGameTests() {}
    static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
    static MachineBlockEntity place(ServerLevel level, BlockPos pos, BookshelfVariant variant, Direction facing) {
        return B04StorageInserterGameTests.place(level, pos, variant.id().toString(), facing);
    }
    static ServerPlayer player(ServerLevel level, BlockPos pos) { return B04StorageInserterGameTests.player(level, pos); }
    static void close(ServerPlayer player) { B04StorageInserterGameTests.closePlayer(player); }
    static void clear(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity host && host.bookshelf() != null) {
            host.bookshelf().takeContentsForRemoval();
        }
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
    }
    static Vec3 hitPoint(BlockPos pos, Direction face, double u, double v) {
        double x = 0.5, z = 0.5;
        switch (face) {
            case NORTH -> { x = 1 - u; z = 2.0 / 16; }
            case SOUTH -> { x = u; z = 14.0 / 16; }
            case WEST -> { x = 2.0 / 16; z = u; }
            case EAST -> { x = 14.0 / 16; z = 1 - u; }
            default -> { }
        }
        return new Vec3(pos.getX() + x, pos.getY() + 1 - v, pos.getZ() + z);
    }
    static InteractionResult click(ServerPlayer player, BlockPos pos, Direction face, double u, double v) {
        return player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(hitPoint(pos, face, u, v), face, pos, false));
    }

    @GameTest(template = TEMPLATE)
    public static void everySlotEveryFacingAndBothFacesUseRealSurvivalClicks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel(); BlockPos pos = helper.absolutePos(REL);
        ServerPlayer player = player(level, pos);
        try {
            for (BookshelfVariant variant : BookshelfVariant.values()) {
                require(new ItemStack(Gt6Blocks.machineBlocks().get(ResourceLocation.parse(variant.id().toString())).get())
                    .getMaxStackSize() == variant.maxItemStack(), "wrong item stack size " + variant);
                for (Direction front : Direction.Plane.HORIZONTAL) {
                    MachineBlockEntity host = place(level, pos, variant, front);
                    require(host.bookshelf() != null, "bookshelf runtime missing " + variant);
                    for (int half = 0; half < 2; half++) for (int row = 0; row < 2; row++) for (int col = 0; col < 7; col++) {
                        Direction face = half == 0 ? front : front.getOpposite();
                        double u = 1.0 / 16 + (col + 0.5) / 8.0, v = row == 0 ? 0.25 : 0.75;
                        int slot = half * 14 + row * 7 + 6 - col;
                        player.getInventory().clearContent();
                        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOOK, 2));
                        require(click(player, pos, face, u, v).consumesAction(), "slot click passed " + slot);
                        require(host.bookshelf().stackInSlot(slot).is(Items.BOOK), "wrong clicked slot " + slot + " " + front);
                        require(player.getMainHandItem().getCount() == 1, "insertion must take exactly one");
                        require(player.containerMenu == player.inventoryMenu, "bookshelf opened a GUI");
                        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                        require(click(player, pos, face, u, v).consumesAction(), "empty-hand removal passed");
                        require(host.bookshelf().stackInSlot(slot).isEmpty() && player.getMainHandItem().is(Items.BOOK), "manual removal lost item");
                    }
                    // Both exact inclusive corners and the top/bottom split are source cases.
                    for (Direction face : new Direction[] {front, front.getOpposite()}) {
                        for (double u : new double[] {1.0 / 16, 15.0 / 16}) for (double v : new double[] {1.0 / 16, 0.5, 15.0 / 16}) {
                            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.PAPER));
                            var hit = new BlockHitResult(hitPoint(pos, face, u, v), face, pos, false);
                            int slot = BookshelfInteractions.slot(host.getBlockState(), pos, hit);
                            require(slot >= 0, "inclusive edge rejected");
                            click(player, pos, face, u, v);
                            require(host.bookshelf().stackInSlot(slot).is(Items.PAPER), "exact edge insertion missed");
                            host.bookshelf().retrieve(slot, player.getInventory());
                        }
                    }
                    require(BookshelfInteractions.slot(host.getBlockState(), pos,
                        new BlockHitResult(hitPoint(pos, front, 0.01, 0.5), front, pos, false)) < 0, "rim should have no slot");
                    clear(level, pos);
                }
            }
        } finally { close(player); clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void fullInventoryTwoPlayersAndClientSnapshotsPreserveRealStacks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel(); BlockPos pos = helper.absolutePos(REL);
        ServerPlayer first = player(level, pos), second = player(level, pos);
        try {
            MachineBlockEntity host = place(level, pos, BookshelfVariant.OAK, Direction.NORTH);
            ItemStack authored = new ItemStack(Items.WRITTEN_BOOK);
            authored.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Author components"));
            first.setItemInHand(InteractionHand.MAIN_HAND, authored.copy());
            click(first, pos, Direction.NORTH, 0.1, 0.25);
            for (int slot = 0; slot < 36; slot++) first.getInventory().setItem(slot, new ItemStack(Items.DIAMOND, 64));
            click(first, pos, Direction.NORTH, 0.1, 0.25);
            require(ItemStack.isSameItemSameComponents(authored, host.bookshelf().stackInSlot(6)), "full player inventory removed stored book");
            second.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            click(second, pos, Direction.NORTH, 0.1, 0.25);
            click(first, pos, Direction.NORTH, 0.1, 0.25);
            require(host.bookshelf().stackInSlot(6).isEmpty(), "second sequential click duplicated a book");
            require(ItemStack.isSameItemSameComponents(authored, second.getMainHandItem()), "recipient lost book components");
            host.itemHandler(Direction.UP).insertItem(27, authored.copy(), false);
            MachineBlockEntity client = new MachineBlockEntity(pos, host.getBlockState());
            client.handleUpdateTag(host.getUpdateTag(level.registryAccess()), level.registryAccess());
            require(client.bookshelf().stackInSlot(27).isEmpty(), "client packet copied full server inventory");
            require(client.bookshelf().displayTier(27) == host.bookshelf().displayTier(27), "client projection lost book tier");
            require(ItemStack.isSameItemSameComponents(authored, host.bookshelf().stackInSlot(27)), "visual sync changed server components");
            second.setGameMode(GameType.SPECTATOR);
            second.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOOK, 2));
            click(second, pos, Direction.NORTH, 0.1, 0.25);
            require(host.bookshelf().stackInSlot(6).isEmpty(), "spectator wrote shelf inventory");
        } finally { close(first); close(second); clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    @SuppressWarnings("unchecked")
    public static void authoritativeRecordTierReachesIndependentClientSnapshot(GameTestHelper helper) throws Exception {
        ServerLevel level = helper.getLevel(); BlockPos pos = helper.absolutePos(REL);
        MachineBlockEntity host = place(level, pos, BookshelfVariant.OAK, Direction.NORTH);
        ItemStack record = new ItemStack(Items.MUSIC_DISC_13);
        require(org.gt6modern.neoforge.recipe.OreDictionaryBookRegistry.tier(record).orElse(-1) == 30,
            "server reload must own record tier 30");
        host.itemHandler(Direction.UP).insertItem(0, record, false);
        var packet = host.getUpdateTag(level.registryAccess());
        var field = org.gt6modern.neoforge.recipe.OreDictionaryBookRegistry.class.getDeclaredField("entries");
        field.setAccessible(true);
        Object serverRegistry = field.get(null);
        var clientOnlyBase = new java.util.TreeMap<org.gt6modern.core.registry.NamespacedId, Integer>();
        org.gt6modern.neoforge.recipe.BookshelfSourceItems.entries().forEach((id, profile) -> clientOnlyBase.put(id, profile.tier()));
        try {
            field.set(null, java.util.Map.copyOf(clientOnlyBase));
            MachineBlockEntity client = new MachineBlockEntity(pos, host.getBlockState());
            client.handleUpdateTag(packet, level.registryAccess());
            require(client.bookshelf().displayTier(0) == 30 && client.bookshelf().stackInSlot(0).isEmpty(),
                "client baseline registry erased the server's rendered record tier");
        } finally { field.set(null, serverRegistry); clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void nativeEnchantingMenuConsumesNormalEnchantedAndNonBookPower(GameTestHelper helper) {
        ServerLevel level = helper.getLevel(); BlockPos table = helper.absolutePos(REL), pos = table.east(2);
        for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
            level.setBlockAndUpdate(table.offset(offset), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(table.offset(offset.getX() / 2, offset.getY(), offset.getZ() / 2), Blocks.AIR.defaultBlockState());
        }
        level.setBlockAndUpdate(table, Blocks.ENCHANTING_TABLE.defaultBlockState());
        ServerPlayer player = player(level, table);
        try {
            MachineBlockEntity host = place(level, pos, BookshelfVariant.BIRCH, Direction.WEST);
            for (var content : new net.minecraft.world.item.Item[] {Items.BOOK, Items.ENCHANTED_BOOK, Items.PAPER}) {
                host.bookshelf().load(new CatalogBookshelfRuntime(() -> {}, () -> {}, () -> true, (s, i) -> true, (s, i) -> true)
                    .save(level.registryAccess()), level.registryAccess());
                for (int slot = 0; slot < 24; slot++) require(host.itemHandler(Direction.UP).insertItem(slot, new ItemStack(content), false).isEmpty(), "enchant fixture insertion failed");
                int power = content == Items.BOOK ? 2 : content == Items.ENCHANTED_BOOK ? 4 : 0;
                require(host.getBlockState().getEnchantPowerBonus(level, pos) == power, "wrong source /12 enchanting bonus");
                EnchantmentMenu menu = new EnchantmentMenu(1, player.getInventory(), ContainerLevelAccess.create(level, table));
                ItemStack input = new ItemStack(Items.DIAMOND_PICKAXE);
                menu.getSlot(0).set(input);
                RandomSource random = RandomSource.create(player.getEnchantmentSeed());
                int[] expected = new int[3];
                for (int slot = 0; slot < 3; slot++) {
                    expected[slot] = EnchantmentHelper.getEnchantmentCost(random, slot, power, input);
                    if (expected[slot] < slot + 1) expected[slot] = 0;
                }
                require(Arrays.equals(expected, menu.costs), "actual EnchantmentMenu ignored power " + power);
                menu.getSlot(0).set(ItemStack.EMPTY);
            }
        } finally { close(player); clear(level, pos); level.setBlockAndUpdate(table, Blocks.AIR.defaultBlockState()); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 180)
    public static void buttonPulsePowersSixVanillaLampsAndExpiresAfterRemoval(GameTestHelper helper) {
        ServerLevel level = helper.getLevel(); BlockPos pos = helper.absolutePos(REL);
        MachineBlockEntity host = place(level, pos, BookshelfVariant.SPRUCE, Direction.NORTH);
        ServerPlayer player = player(level, pos);
        host.itemHandler(Direction.UP).insertItem(6, new ItemStack(Items.STONE_BUTTON), false);
        for (Direction side : Direction.values()) level.setBlockAndUpdate(pos.relative(side), Blocks.REDSTONE_LAMP.defaultBlockState());
        click(player, pos, Direction.NORTH, 0.1, 0.25);
        require(host.bookshelf().redstoneDelay() == 120, "button did not start 120 tick pulse");
        for (Direction side : Direction.values()) {
            require(level.getBlockState(pos.relative(side)).getValue(RedstoneLampBlock.LIT), "lamp not powered on " + side);
            require(host.getBlockState().getDirectSignal(level, pos, side) == 0, "bookshelf invented strong output");
        }
        player.setShiftKeyDown(true);
        click(player, pos, Direction.NORTH, 0.1, 0.25);
        require(host.bookshelf().stackInSlot(6).isEmpty() && host.bookshelf().redstoneDelay() == 120, "manual removal reset signal");
        close(player);
        helper.startSequence().thenIdle(119).thenExecute(() -> {
            require(host.bookshelf().weakSignal() == 15, "button pulse ended early");
        }).thenIdle(6).thenExecute(() -> {
            require(host.bookshelf().redstoneDelay() == 0, "button pulse did not expire");
            for (Direction side : Direction.values()) {
                require(!level.getBlockState(pos.relative(side)).getValue(RedstoneLampBlock.LIT), "lamp remained on " + side);
                level.setBlockAndUpdate(pos.relative(side), Blocks.AIR.defaultBlockState());
            }
            clear(level, pos);
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE)
    public static void coverFacesShapesAndSourceToolActionsAreNative(GameTestHelper helper) {
        ServerLevel level = helper.getLevel(); BlockPos pos = helper.absolutePos(REL);
        ServerPlayer player = player(level, pos);
        try {
            for (Direction front : Direction.Plane.HORIZONTAL) {
                MachineBlockEntity host = place(level, pos, BookshelfVariant.ACACIA, front);
                for (Direction side : Direction.values()) {
                    boolean allowed = side.getAxis() != front.getAxis();
                    require(host.canInstallAttachment(AttachmentDirections.attachmentSide(side)) == allowed, "cover face policy mismatch");
                    require(host.getBlockState().isFaceSturdy(level, pos, side) == allowed, "source solidity mismatch " + side);
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Gt6Items.SHUTTER_COVER.get()));
                    var hit = new BlockHitResult(Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(side.getNormal()).scale(0.5)), side, pos, false);
                    player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
                    require(host.attachments().attachment(AttachmentDirections.attachmentSide(side)).isPresent() == allowed, "real cover install bypassed policy");
                    host.attachments().remove(AttachmentDirections.attachmentSide(side));
                }
                require(host.getBlockState().getFlammability(level, pos, Direction.UP) == 150
                    && host.getBlockState().getFireSpreadSpeed(level, pos, Direction.UP) == 150, "source fire rules missing");
                for (ItemStack content : new ItemStack[] {B04BookshelfLifecycleGameTests.writtenBook("magnifier"),
                        B04BookshelfLifecycleGameTests.enchantedBook(level)}) {
                    host.itemHandler(null).insertItem(6, content, false);
                    for (String role : new String[] {"magnifying_glass", "pincers"}) {
                        ItemStack tool = B04MassStorageToolGameTests.tool(role), before = tool.copy();
                        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
                        io.netty.channel.embedded.EmbeddedChannel channel =
                            (io.netty.channel.embedded.EmbeddedChannel) player.connection.getConnection().channel();
                        channel.outboundMessages().clear();
                        click(player, pos, front, 0.1, 0.25);
                        B04MassStorageToolGameTests.assertWear(helper, tool, before, 1);
                        require(host.bookshelf().stackInSlot(6).isEmpty() == role.equals("pincers"), "source tool acted incorrectly");
                        if (role.equals("magnifying_glass")) {
                            require(channel.outboundMessages().stream().anyMatch(packet ->
                                packet instanceof net.minecraft.network.protocol.game.ClientboundSystemChatPacket chat
                                    && hasItemHover(chat.content(), content)), "native magnifier chat lost full book item hover/components");
                        }
                    }
                }
                clear(level, pos);
                player.getInventory().clearContent();
            }
        } finally { close(player); clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void wrenchPrecedesOccupiedFrontAndBackSlotsAndPaysFacingWork(GameTestHelper helper) {
        ServerLevel level = helper.getLevel(); BlockPos pos = helper.absolutePos(REL);
        ServerPlayer player = player(level, pos);
        try {
            for (BookshelfVariant variant : BookshelfVariant.values()) for (Direction front : Direction.Plane.HORIZONTAL) {
                for (Direction face : new Direction[] {front, front.getOpposite()}) {
                    MachineBlockEntity host = place(level, pos, variant, front);
                    ItemStack content = B04BookshelfLifecycleGameTests.writtenBook("wrench-preserved");
                    host.itemHandler(null).insertItem(6, content.copy(), false);
                    host.itemHandler(null).insertItem(20, content.copy(), false);
                    ItemStack wrench = B04MassStorageToolGameTests.tool("wrench"), before = wrench.copy();
                    player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
                    Direction expected = switch (face) {
                        case NORTH -> Direction.EAST;
                        case SOUTH -> Direction.WEST;
                        case WEST -> Direction.NORTH;
                        case EAST -> Direction.SOUTH;
                        default -> throw new AssertionError();
                    };
                    require(click(player, pos, face, 0.1, 0.25).consumesAction(), "wrench did not consume valid facing click");
                    require(level.getBlockState(pos).getValue(HorizontalDirectionalBlock.FACING) == expected, "slot swallowed inherited wrench rotation");
                    // FacingSingle returns 10000 work; source wrench ratio 100 charges 100 damage.
                    B04MassStorageToolGameTests.assertWear(helper, wrench, before, 100);
                    require(ItemStack.isSameItemSameComponents(content, host.bookshelf().stackInSlot(6))
                        && ItemStack.isSameItemSameComponents(content, host.bookshelf().stackInSlot(20)), "wrench extracted a stored book");
                    ItemStack paid = wrench.copy();
                    click(player, pos, expected, 0.5, 0.1); // Invalid vertical target must not fall through to slot activation.
                    require(level.getBlockState(pos).getValue(HorizontalDirectionalBlock.FACING) == expected, "invalid vertical wrench target rotated shelf");
                    require(ItemStack.isSameItemSameComponents(paid, wrench), "rejected wrench target charged wear");
                    require(ItemStack.isSameItemSameComponents(content, host.bookshelf().stackInSlot(6))
                        && ItemStack.isSameItemSameComponents(content, host.bookshelf().stackInSlot(20)), "rejected wrench target extracted contents");
                    clear(level, pos); player.getInventory().clearContent();
                }
            }
        } finally { close(player); clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void largeWrittenBooksUseCompactTrackingUpdatesAndKeepServerComponents(GameTestHelper helper) throws Exception {
        ServerLevel level = helper.getLevel(); BlockPos pos = helper.absolutePos(REL);
        MachineBlockEntity host = place(level, pos, BookshelfVariant.OAK, Direction.NORTH);
        try {
            ItemStack book = B04BookshelfLifecycleGameTests.writtenBook("large-tracking");
            var page = net.minecraft.server.network.Filterable.<net.minecraft.network.chat.Component>passThrough(net.minecraft.network.chat.Component.literal("book text ".repeat(512)));
            book.set(DataComponents.WRITTEN_BOOK_CONTENT, new net.minecraft.world.item.component.WrittenBookContent(
                net.minecraft.server.network.Filterable.passThrough("Large valid book"), "Author", 0,
                java.util.Collections.nCopies(16, page), true));
            for (int slot = 0; slot < 28; slot++) require(host.itemHandler(null).insertItem(slot, book.copy(), false).isEmpty(), "large book insertion failed");
            require(host.bookshelf().displayTier(0) > 0, "large-book fixture has no rendered tier");
            var update = host.getUpdatePacket().getTag();
            require(!update.getCompound("catalog_bookshelf").contains("Items"), "tracking packet contains server inventory");
            var bytes = new java.io.ByteArrayOutputStream();
            try (var output = new java.io.DataOutputStream(bytes)) { net.minecraft.nbt.NbtIo.write(update, output); }
            require(bytes.size() < 1024, "tracking update grew with written-book contents");
            MachineBlockEntity client = new MachineBlockEntity(pos, host.getBlockState());
            client.handleUpdateTag(update, level.registryAccess());
            var restored = new CatalogBookshelfRuntime(() -> {}, () -> {}, () -> true, (side, item) -> true, (side, item) -> true);
            restored.load(host.bookshelf().save(level.registryAccess()), level.registryAccess());
            for (int slot = 0; slot < 28; slot++) {
                require(client.bookshelf().displayTier(slot) == host.bookshelf().displayTier(slot), "compact packet lost rendered tier");
                require(client.bookshelf().stackInSlot(slot).isEmpty(), "compact packet copied a full book");
                require(ItemStack.isSameItemSameComponents(book, restored.stackInSlot(slot)), "persistent state lost book components");
                require(ItemStack.isSameItemSameComponents(book, host.bookshelf().stackInSlot(slot)), "tracking update mutated authoritative book");
            }
        } finally { clear(level, pos); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void creativeToolsKeepWearButShelfInsertionStillConsumesOne(GameTestHelper helper) {
        ServerLevel level = helper.getLevel(); BlockPos pos = helper.absolutePos(REL);
        MachineBlockEntity host = place(level, pos, BookshelfVariant.OAK, Direction.NORTH);
        ServerPlayer player = player(level, pos);
        try {
            player.setGameMode(GameType.CREATIVE);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOOK, 2));
            click(player, pos, Direction.NORTH, 0.1, 0.25);
            require(host.bookshelf().stackInSlot(6).is(Items.BOOK) && player.getMainHandItem().getCount() == 1,
                "source bookshelf insertion must consume one even in creative");
            for (String role : new String[] {"magnifying_glass", "pincers"}) {
                ItemStack tool = B04MassStorageToolGameTests.tool(role), before = tool.copy();
                player.setItemInHand(InteractionHand.MAIN_HAND, tool);
                click(player, pos, Direction.NORTH, 0.1, 0.25);
                require(ItemStack.isSameItemSameComponents(before, player.getMainHandItem()), "creative source tool incurred wear");
            }
            require(host.bookshelf().stackInSlot(6).isEmpty(), "creative pincers did not retrieve book");
        } finally { close(player); clear(level, pos); }
        helper.succeed();
    }

    private static boolean hasItemHover(net.minecraft.network.chat.Component component, ItemStack expected) {
        var hover = component.getStyle().getHoverEvent();
        if (hover != null) {
            var item = hover.getValue(net.minecraft.network.chat.HoverEvent.Action.SHOW_ITEM);
            if (item != null && ItemStack.isSameItemSameComponents(item.getItemStack(), expected)) return true;
        }
        if (component.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents translated) {
            for (Object argument : translated.getArgs()) {
                if (argument instanceof net.minecraft.network.chat.Component child && hasItemHover(child, expected)) return true;
            }
        }
        for (var child : component.getSiblings()) if (hasItemHover(child, expected)) return true;
        return false;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 250)
    public static void realHopperTransfersOrdinaryBooksButRetainsAllSpecialClasses(GameTestHelper helper) {
        ServerLevel level = helper.getLevel(); BlockPos pos = helper.absolutePos(REL);
        MachineBlockEntity host = place(level, pos, BookshelfVariant.JUNGLE, Direction.NORTH);
        level.setBlockAndUpdate(pos.above(), Blocks.HOPPER.defaultBlockState());
        level.setBlockAndUpdate(pos.below(), Blocks.HOPPER.defaultBlockState());
        HopperBlockEntity input = (HopperBlockEntity) level.getBlockEntity(pos.above());
        HopperBlockEntity output = (HopperBlockEntity) level.getBlockEntity(pos.below());
        input.setItem(0, new ItemStack(Items.BOOK, 3));
        helper.startSequence().thenWaitUntil(() -> {
            require(output.getItem(0).is(Items.BOOK) && output.getItem(0).getCount() == 3, "waiting for real hopper book transfer");
        }).thenExecute(() -> {
            int slot = 0;
            for (var special : new net.minecraft.world.item.Item[] {Items.OAK_BUTTON, Items.STONE_BUTTON, Items.LEVER, Items.REDSTONE_TORCH, Items.COBBLESTONE}) {
                require(host.itemHandler(Direction.UP).insertItem(slot++, new ItemStack(special), false).isEmpty(), "special input rejected");
            }
        }).thenIdle(45).thenExecute(() -> {
            require(output.getItem(0).getCount() == 3, "special automation extraction was allowed");
            for (int slot = 0; slot < 5; slot++) require(!host.bookshelf().stackInSlot(slot).isEmpty(), "special slot escaped through hopper");
            input.clearContent(); output.clearContent();
            level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(pos.below(), Blocks.AIR.defaultBlockState());
            clear(level, pos);
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160)
    public static void realItemPipeFindsBookshelfCapabilityAndPreservesOneItemSlots(GameTestHelper helper) {
        ServerLevel level = helper.getLevel(); BlockPos pos = helper.absolutePos(REL), pipe = pos.west();
        MachineBlockEntity host = place(level, pos, BookshelfVariant.DARK_OAK, Direction.NORTH);
        level.setBlockAndUpdate(pipe, Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState());
        var capability = level.getCapability(Capabilities.ItemHandler.BLOCK, pipe, Direction.WEST);
        require(capability != null && capability.insertItem(0, new ItemStack(Items.BOOK, 4), false).isEmpty(), "real pipe input missing");
        helper.startSequence().thenWaitUntil(() -> {
            int count = 0;
            for (int slot = 0; slot < 28; slot++) count += host.bookshelf().stackInSlot(slot).getCount();
            require(count == 4, "waiting for real item pipe delivery");
        }).thenExecute(() -> {
            for (int slot = 0; slot < 28; slot++) require(host.bookshelf().stackInSlot(slot).getCount() <= 1, "pipe violated single item slot");
            require(capability.getStackInSlot(0).isEmpty(), "pipe duplicated delivered input");
            clear(level, pos); level.setBlockAndUpdate(pipe, Blocks.AIR.defaultBlockState());
        }).thenSucceed();
    }
}
