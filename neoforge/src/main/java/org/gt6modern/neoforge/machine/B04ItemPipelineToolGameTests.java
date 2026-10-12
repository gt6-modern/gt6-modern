// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Actual game-mode dispatch with ordinary in-process server players; no TCP/restart claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04ItemPipelineToolGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos SOURCE = new BlockPos(1, 2, 2);
    private static final BlockPos TARGET = new BlockPos(3, 2, 2);

    @GameTest(template = TEMPLATE)
    public static void actualBlockItemPlacesAllSixFacingsAtSourcePitchThresholds(GameTestHelper helper) {
        var player = player(helper, helper.absolutePos(SOURCE));
        try {
            float[] pitches = {65, -65, 64, -64, 0, 0};
            float[] yaws = {90, 90, 90, 270, 0, 180};
            Direction[] expected = {Direction.UP, Direction.DOWN, Direction.EAST, Direction.WEST, Direction.NORTH, Direction.SOUTH};
            require(block().defaultBlockState().getValue(BlockStateProperties.FACING) == Direction.UP, "default is not UP");
            require(new ItemStack(block()).getMaxStackSize() == 16, "endpoint source stack16 lost");
            for (int i = 0; i < pitches.length; i++) {
                BlockPos anchor = helper.absolutePos(new BlockPos(1 + i % 3 * 2, 1, 2 + i / 3 * 2));
                helper.getLevel().setBlockAndUpdate(anchor, Blocks.STONE.defaultBlockState());
                ItemStack held = new ItemStack(block(), 2);
                // Stay three blocks from this target; neither placement row may intersect the player body.
                player.setPos(anchor.getX() + 0.5, anchor.getY() + 1.0,
                    anchor.getZ() + 0.5 + (i < 3 ? 3.0 : -3.0));
                player.setItemInHand(InteractionHand.MAIN_HAND, held); player.setXRot(pitches[i]); player.setYRot(yaws[i]);
                require(click(player, anchor, Direction.UP).consumesAction(), "BlockItem placement failed " + i);
                require(helper.getLevel().getBlockState(anchor.above()).getValue(BlockStateProperties.FACING) == expected[i], "source facing differs " + i);
                require(held.getCount() == 1, "survival placement must consume one endpoint");
            }
        } finally { close(player); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void actualWrenchUsesSixCentersEdgesAndCornersWithExactWear(GameTestHelper helper) {
        var source = line(helper);
        var player = player(helper, source.getBlockPos());
        try {
            ItemStack wrench = tool("wrench"); player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
            long paid = 0;
            for (Direction face : Direction.values()) {
                require(click(player, source.getBlockPos(), face).consumesAction(), "wrench center not handled");
                require(source.getBlockState().getValue(BlockStateProperties.FACING) == face, "wrench center selected wrong facing");
                paid += 100; require(damage(wrench) == paid, "center source10000 wear mismatch");
            }
            var base = Vec3.atLowerCornerOf(source.getBlockPos());
            require(click(player, source.getBlockPos(), Direction.NORTH, base.add(0.1, 0.5, 0)).consumesAction(), "wrench edge failed");
            require(source.getBlockState().getValue(BlockStateProperties.FACING) == Direction.WEST, "edge must face west");
            require(click(player, source.getBlockPos(), Direction.NORTH, base.add(0.1, 0.1, 0)).consumesAction(), "wrench corner failed");
            require(source.getBlockState().getValue(BlockStateProperties.FACING) == Direction.SOUTH && damage(wrench) == 800, "corner opposite or exact wear changed");
        } finally { close(player); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void softHammerScansWhileStoppedAndMagnifierReportsEndpointWithoutInventory(GameTestHelper helper) {
        var source = line(helper); // The receiver deliberately has no downstream inventory.
        var player = player(helper, source.getBlockPos());
        try {
            source.setStopped(true);
            ItemStack hammer = tool("softhammer"); player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
            require(click(player, source.getBlockPos(), Direction.NORTH).consumesAction(), "soft hammer failed");
            require(source.stopped() && damage(hammer) == 100, "soft hammer must scan without toggling stop, source10000");
            require(source.targetHint().orElseThrow().equals(helper.absolutePos(TARGET)), "stopped rescan did not retain candidate hint");
            ItemStack magnifier = tool("magnifying_glass"); player.setItemInHand(InteractionHand.MAIN_HAND, magnifier);
            click(player, source.getBlockPos(), Direction.NORTH);
            require(has(player, "message.gt6modern.pipeline.no_target") && has(player, "message.gt6modern.pipeline.target_hint"), "stopped diagnostic must not activate route");
            source.setStopped(false); player.messages.clear();
            require(click(player, source.getBlockPos(), Direction.NORTH).consumesAction(), "magnifier failed");
            require(has(player, "message.gt6modern.pipeline.has_target") && has(player, "message.gt6modern.pipeline.target_hint"), "target diagnostic wrongly required remote inventory");
            player.messages.clear(); click(player, helper.absolutePos(TARGET), Direction.NORTH);
            require(has(player, "message.gt6modern.pipeline.is_target") && has(player, "message.gt6modern.pipeline.sender"), "receiver did not report actual source");
            require(damage(magnifier) == 3, "three inspections must pay source1 each");
        } finally { close(player); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void sourceControllerMagnifierTakesPriorityOverEndpointScan(GameTestHelper helper) {
        var source = line(helper);
        var player = player(helper, source.getBlockPos());
        try {
            ItemStack controller = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_multi_item_technological_1005")));
            player.setItemInHand(InteractionHand.MAIN_HAND, controller);
            require(click(player, source.getBlockPos(), Direction.NORTH).consumesAction() && source.stopped(), "controller install failed");
            player.messages.clear();
            ItemStack magnifier = tool("magnifying_glass"); player.setItemInHand(InteractionHand.MAIN_HAND, magnifier);
            require(click(player, source.getBlockPos(), Direction.NORTH).consumesAction(), "controller diagnostic failed");
            require(has(player, "message.gt6modern.cover.machine_controller.on") && !has(player, "message.gt6modern.pipeline.no_target"), "controller diagnostic did not take source priority");
            require(source.targetHint().isEmpty() && damage(magnifier) == 1, "cover diagnostic scanned pipeline or wrong wear");
            ItemStack screwdriver = tool("screwdriver"); player.setItemInHand(InteractionHand.OFF_HAND, screwdriver);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            var hit = hit(source.getBlockPos(), Direction.NORTH);
            require(player.gameMode.useItemOn(player, player.level(), screwdriver, InteractionHand.OFF_HAND, hit).consumesAction(), "offhand1005 inversion failed");
            require(!source.stopped() && damage(screwdriver) == 10, "offhand controller action did not apply source1000");
        } finally { close(player); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void serverRejectsSpectatorAdventureWrongHeldStackAndWrongHitWithoutWear(GameTestHelper helper) {
        var source = line(helper);
        var player = player(helper, source.getBlockPos());
        try {
            ItemStack wrench = tool("wrench"); player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
            var initial = source.getBlockState();
            for (GameType mode : new GameType[] {GameType.SPECTATOR, GameType.ADVENTURE}) {
                player.setGameMode(mode); click(player, source.getBlockPos(), Direction.UP);
                require(source.getBlockState() == initial && damage(wrench) == 0, "denied game mode changed endpoint or wear");
            }
            player.setGameMode(GameType.SURVIVAL);
            ItemStack stale = wrench.copy();
            ItemPipelineToolInteraction.use(helper.getLevel(), source.getBlockPos(), player, InteractionHand.MAIN_HAND, stale, hit(source.getBlockPos(), Direction.UP));
            require(source.getBlockState() == initial && damage(stale) == 0 && damage(wrench) == 0, "unheld stack accepted");
            ItemPipelineToolInteraction.use(helper.getLevel(), source.getBlockPos(), player, InteractionHand.MAIN_HAND, wrench, hit(source.getBlockPos().above(), Direction.UP));
            require(source.getBlockState() == initial && damage(wrench) == 0, "wrong hit target accepted");
            var menu = player.containerMenu;
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            click(player, source.getBlockPos(), Direction.NORTH);
            require(player.containerMenu == menu, "empty click opened remote inventory/menu");
        } finally { close(player); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void invalidPortableCoverPayloadIsRefusedBeforeWorldOrStackChanges(GameTestHelper helper) {
        var player = player(helper, helper.absolutePos(SOURCE));
        try {
            BlockPos anchor = helper.absolutePos(new BlockPos(1, 1, 2));
            helper.getLevel().setBlockAndUpdate(anchor, Blocks.STONE.defaultBlockState());
            ItemStack held = new ItemStack(block());
            CompoundTag envelope = new CompoundTag(); envelope.putInt("schema_version", 1);
            envelope.putString("machine_id", ItemPipelineState.MACHINE_ID); envelope.putString("covers", "invalid");
            CompoundTag custom = new CompoundTag(); custom.put(ItemPipelineState.PORTABLE_KEY, envelope);
            held.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
            ItemStack before = held.copy(); player.setItemInHand(InteractionHand.MAIN_HAND, held);
            click(player, anchor, Direction.UP);
            require(helper.getLevel().getBlockState(anchor.above()).isAir(), "malformed portable was placed");
            require(ItemStack.matches(before, player.getMainHandItem()), "malformed portable was consumed or modified");
        } finally { close(player); }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void actualSegmentHarvestUsesSourceToolTiersWearAndInventoryFirstDrops(GameTestHelper helper) {
        Block segment = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:longdistpipe_01"));
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        var player = player(helper, pos);
        var area = new AABB(pos).inflate(1.5);
        var cases = new ArrayList<HarvestCase>();
        cases.add(new HarvestCase("empty hand", ItemStack.EMPTY, 0, 0, false, false));
        cases.add(new HarvestCase("vanilla pickaxe", new ItemStack(Items.DIAMOND_PICKAXE), 0, 0, false, false));
        for (String family : new String[] {"wrench", "monkey_wrench"}) {
            for (String tier : new String[] {"", "_lv", "_mv", "_hv"}) {
                long wear = tier.equals("_hv") ? 4000 : tier.equals("_mv") ? 1000 : 250;
                String material = tier.equals("_mv") || tier.equals("_hv") ? "steel" : "tungstensteel";
                cases.add(new HarvestCase(family + tier, miningTool(family + tier, material, 100_000, 17, 10_000, "default"), 1, wear, false, false));
            }
            for (String tier : new String[] {"", "_lv"}) {
                cases.add(new HarvestCase("under-level " + family + tier,
                    miningTool(family + tier, "steel", 100_000, 17, 10_000, "default"), 0, 250, false, false));
            }
            for (String tier : new String[] {"_mv", "_hv"}) {
                long fee = tier.equals("_mv") ? 1000 : 4000;
                cases.add(new HarvestCase("low charge " + family + tier,
                    miningTool(family + tier, "steel", 100_000, 17, fee - 1, "default"), 0, 0, false, false));
                cases.add(new HarvestCase("exact charge " + family + tier,
                    miningTool(family + tier, "steel", 100_000, 17, fee, "default"), 1, fee, false, false));
            }
        }
        cases.add(new HarvestCase("copper wrench", miningTool("wrench", "copper", 100_000, 17, 0, "default"), 0, 250, false, false));
        cases.add(new HarvestCase("broken wrench", miningTool("wrench", "tungstensteel", 17, 17, 0, "default"), 0, 0, false, false));
        cases.add(new HarvestCase("wrong mode", miningTool("wrench", "tungstensteel", 100_000, 17, 0, "screwdriver"), 0, 0, false, false));
        var forged = new ItemStack(Items.STICK);
        ToolItemStateAdapter.write(forged, ToolItemStateAdapter.read(miningTool("wrench", "tungstensteel", 100_000, 17, 0, "default")).orElseThrow());
        cases.add(new HarvestCase("foreign item with forged state", forged, 0, 0, false, false));
        var fakeElectric = miningTool("wrench_mv", "steel", 100_000, 17, 1000, "default");
        ToolItemStateAdapter.write(fakeElectric, ToolItemStateAdapter.read(miningTool("wrench", "steel", 100_000, 17, 0, "default")).orElseThrow());
        cases.add(new HarvestCase("electric identity with manual state", fakeElectric, 0, 0, false, false));
        var fakeManual = miningTool("wrench", "tungstensteel", 100_000, 17, 0, "default");
        ToolItemStateAdapter.write(fakeManual, ToolItemStateAdapter.read(miningTool("wrench_mv", "tungstensteel", 100_000, 17, 1000, "default")).orElseThrow());
        cases.add(new HarvestCase("manual identity with electric state", fakeManual, 0, 0, false, false));
        cases.add(new HarvestCase("creative", miningTool("wrench", "tungstensteel", 100_000, 17, 0, "default"), 0, 0, true, false));
        cases.add(new HarvestCase("full inventory", miningTool("monkey_wrench", "tungstensteel", 100_000, 17, 0, "default"), 1, 250, false, true));
        var finalUse = miningTool("wrench", "tungstensteel", 250, 249, 0, "default");
        cases.add(new HarvestCase("last durability use", finalUse, 1, 250, false, false));
        cases.add(new HarvestCase("same tool after final use", finalUse, 0, 0, false, false));
        try {
            for (HarvestCase test : cases) {
                helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
                player.getInventory().clearContent(); player.getInventory().selected = 0;
                player.setGameMode(test.creative() ? GameType.CREATIVE : GameType.SURVIVAL);
                player.setItemInHand(InteractionHand.MAIN_HAND, test.tool());
                if (test.fullInventory()) {
                    for (int slot = 1; slot < 36; slot++) player.getInventory().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
                }
                var before = ToolItemStateAdapter.read(test.tool());
                helper.getLevel().setBlockAndUpdate(pos, segment.defaultBlockState());
                require(player.gameMode.destroyBlock(pos) && helper.getLevel().getBlockState(pos).isAir(), test.name() + " did not really destroy segment");
                int inventory = inventoryCount(player, segment);
                int ground = groundCount(helper, area, segment);
                require(inventory + ground == test.drops(), test.name() + " duplicated/lost or incorrectly granted segment");
                boolean dropsOnGround = test.fullInventory() || before.filter(previous -> previous.electric()
                    && test.wear() > 0 && previous.storedEnergy() == test.wear()).isPresent();
                require(dropsOnGround ? inventory == 0 && ground == test.drops() : inventory == test.drops() && ground == 0,
                    test.name() + " lost inventory-first/full-inventory collection rule");
                if (before.isPresent()) {
                    var previous = before.orElseThrow();
                    var after = ToolItemStateAdapter.read(test.tool()).orElseThrow();
                    require(after.storedEnergy() == previous.storedEnergy() - (previous.electric() ? test.wear() : 0),
                        test.name() + " charged wrong EU or allowed negative energy");
                    long physical = after.damage() - previous.damage();
                    require(previous.electric() ? physical == 0 || physical == test.wear() : physical == test.wear(),
                        test.name() + " lost exact source wear amount");
                    require(after.primaryMaterialId().equals(previous.primaryMaterialId()) && after.mode().equals(previous.mode()),
                        test.name() + " changed unrelated tool state");
                }
                var paidState = ToolItemStateAdapter.read(test.tool());
                player.gameMode.destroyBlock(pos);
                require(inventoryCount(player, segment) + groundCount(helper, area, segment) == test.drops()
                    && ToolItemStateAdapter.read(test.tool()).equals(paidState), test.name() + " repeated removal produced a second drop or wear");
            }
        } finally {
            helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
            close(player);
        }
        helper.succeed();
    }

    private record HarvestCase(String name, ItemStack tool, int drops, long wear, boolean creative, boolean fullInventory) { }
    private static ItemStack miningTool(String suffix, String material, long maximum, long damage, long energy, String mode) {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_" + suffix)));
        boolean electric = suffix.endsWith("_lv") || suffix.endsWith("_mv") || suffix.endsWith("_hv");
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern(material), MaterialId.gt6Modern("steel"),
            maximum, damage, electric ? energy : 0, electric ? 10_000 : 0, electric ? 32 : 0, mode));
        return stack;
    }
    private static int inventoryCount(ServerPlayer player, Block block) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(block.asItem())) count += stack.getCount();
        }
        return count;
    }
    private static int groundCount(GameTestHelper helper, AABB area, Block block) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).stream()
            .filter(entity -> entity.getItem().is(block.asItem())).mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    private static LongDistanceItemPipelineBlockEntity line(GameTestHelper helper) {
        var state = block().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST);
        helper.setBlock(SOURCE, state); helper.setBlock(TARGET, state);
        helper.setBlock(new BlockPos(2, 2, 2), BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:longdistpipe_01")));
        return (LongDistanceItemPipelineBlockEntity) helper.getBlockEntity(SOURCE);
    }
    private static Block block() { return Gt6Blocks.machineBlocks().get(ResourceLocation.parse(ItemPipelineState.MACHINE_ID)).get(); }
    private static ItemStack tool(String suffix) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_" + suffix)));
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("spruce"), 10000, 0, 0, 0, 0, "default"));
        return stack;
    }
    private static long damage(ItemStack stack) { return ToolItemStateAdapter.read(stack).orElseThrow().damage(); }
    private static BlockHitResult hit(BlockPos pos, Direction face) { return new BlockHitResult(Vec3.atCenterOf(pos).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5), face, pos, false); }
    private static InteractionResult click(ServerPlayer player, BlockPos pos, Direction face) {
        return player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit(pos, face));
    }
    private static InteractionResult click(ServerPlayer player, BlockPos pos, Direction face, Vec3 point) {
        return player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(point, face, pos, false));
    }
    private static TestPlayer player(GameTestHelper helper, BlockPos near) {
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "b04-item-tools"), false);
        var player = new TestPlayer(helper, cookie);
        var connection = new Connection(PacketFlow.SERVERBOUND); new EmbeddedChannel(connection);
        helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(near.getX() + 0.5, near.getY() + 0.5, near.getZ() + 2.5);
        return player;
    }
    private static final class TestPlayer extends ServerPlayer {
        private final ArrayList<Component> messages = new ArrayList<>();
        private TestPlayer(GameTestHelper helper, CommonListenerCookie cookie) {
            super(helper.getLevel().getServer(), helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        }
        @Override public void displayClientMessage(Component text, boolean actionBar) { messages.add(text); super.displayClientMessage(text, actionBar); }
    }
    private static boolean has(TestPlayer player, String key) { return player.messages.stream().anyMatch(message -> message.getContents() instanceof TranslatableContents text && text.getKey().equals(key)); }
    private static void close(ServerPlayer player) {
        player.getInventory().clearContent(); player.closeContainer(); player.getServer().getPlayerList().remove(player);
        player.connection.getConnection().disconnect(Component.literal("Item pipeline tool test finished"));
    }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}
