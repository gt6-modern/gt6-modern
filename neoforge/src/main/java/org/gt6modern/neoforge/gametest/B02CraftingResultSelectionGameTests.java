// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.ToolCraftingTableBlockEntity;
import org.gt6modern.neoforge.machine.ToolCraftingTableMenu;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02CraftingResultSelectionGameTests {
    static final String TEMPLATE = B02ToolManufacturingGameTests.TEMPLATE;

    @GameTest(template = TEMPLATE)
    public void identicalManufacturedInputsCanSelectAndPayForEitherResult(GameTestHelper helper) {
        Fixture fixture = manufacturedHeads(helper, 2);
        select(fixture, "gt6modern:standalone_tool_hardhammer");
        ItemStack iron = take(fixture);
        var state = ToolItemStateAdapter.read(iron).orElseThrow();
        check(state.primaryMaterialId().toString().equals("gt6modern:iron")
            && state.secondaryMaterialId().toString().equals("gt6modern:wood")
            && state.maximumDurability() == 25600 && state.damage() == 0, "Iron hardhammer source state changed");
        check(fixture.table.inventory().getStackInSlot(21).getCount() == 1
            && fixture.table.inventory().getStackInSlot(22).getCount() == 1, "first choice must consume one head and one stick");
        fixture.menu.broadcastChanges();
        select(fixture, "gt6modern:prospector");
        ItemStack prospector = take(fixture);
        check(prospector.getMaxDamage() == 256 && prospector.getDamageValue() == 0, "D148 tool stats changed");
        check(fixture.table.inventory().getStackInSlot(21).isEmpty()
            && fixture.table.inventory().getStackInSlot(22).isEmpty(), "second choice must consume remaining head and stick");
        fixture.menu.clickMenuButton(fixture.player, fixture.menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
        check(fixture.menu.getCarried().isEmpty(), "empty input duplicated selected output");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void resultCyclingAndRejectedClicksCannotSpendOrMintItems(GameTestHelper helper) {
        Fixture fixture = manufacturedHeads(helper, 1);
        var head = fixture.table.inventory().getStackInSlot(21).copy();
        var stick = fixture.table.inventory().getStackInSlot(22).copy();
        check(fixture.menu.matchingResultCount() == 2, "both native recipes must match");
        for (int i = 0; i < 6; i++) check(fixture.menu.clickMenuButton(fixture.player, fixture.menu.resultRequest(ToolCraftingTableMenu.NEXT_RESULT)), "cycle rejected");
        check(!fixture.menu.clickMenuButton(fixture.player, 99), "invalid button accepted");
        check(ItemStack.matches(head, fixture.table.inventory().getStackInSlot(21))
            && ItemStack.matches(stick, fixture.table.inventory().getStackInSlot(22)), "selection consumed ingredients");
        fixture.menu.setCarried(new ItemStack(Items.DIRT));
        fixture.menu.clickMenuButton(fixture.player, fixture.menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
        check(fixture.menu.getCarried().is(Items.DIRT), "incompatible cursor was overwritten");
        fixture.menu.setCarried(ItemStack.EMPTY);
        var output = fixture.menu.getSlot(33).getItem().copy();
        fixture.menu.setCarried(output.copyWithCount(output.getMaxStackSize()));
        fixture.menu.clickMenuButton(fixture.player, fixture.menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
        check(fixture.menu.getCarried().getCount() == output.getMaxStackSize(), "full cursor accepted extra result");
        fixture.menu.setCarried(ItemStack.EMPTY);
        fixture.menu.clicked(33, 0, ClickType.QUICK_MOVE, fixture.player);
        check(fixture.menu.getCarried().isEmpty() && ItemStack.matches(head, fixture.table.inventory().getStackInSlot(21)),
            "shift-click bypassed existing transaction policy");
        fixture.player.setGameMode(GameType.SPECTATOR);
        check(fixture.player.isSpectator(), "permission fixture is not a real spectator");
        check(!fixture.menu.clickMenuButton(fixture.player, fixture.menu.resultRequest(ToolCraftingTableMenu.NEXT_RESULT)), "spectator changed selection");
        fixture.menu.clickMenuButton(fixture.player, fixture.menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
        check(fixture.menu.getCarried().isEmpty(), "spectator crafted selected result");
        fixture.player.setGameMode(GameType.SURVIVAL);
        check(!fixture.player.isSpectator() && !fixture.player.isCreative(), "permission fixture did not return to survival");
        check(!take(fixture).isEmpty(), "legitimate selected craft no longer works after rejected requests");
        helper.succeed();
    }

    /** Vanilla's deprecated mock actor hardcodes spectator=false/creative=true. */
    static ServerPlayer realPlayer(GameTestHelper helper) {
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
            new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "b02-selection"), false);
        var player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
            cookie.gameProfile(), cookie.clientInformation());
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        helper.testInfo.addListener(new net.minecraft.gametest.framework.GameTestListener() {
            private boolean released;
            private void release() { if (!released) { released = true; GameTestPlayers.release(player); } }
            @Override public void testStructureLoaded(net.minecraft.gametest.framework.GameTestInfo info) { }
            @Override public void testPassed(net.minecraft.gametest.framework.GameTestInfo info,
                    net.minecraft.gametest.framework.GameTestRunner runner) { release(); }
            @Override public void testFailed(net.minecraft.gametest.framework.GameTestInfo info,
                    net.minecraft.gametest.framework.GameTestRunner runner) { release(); }
            @Override public void testAddedForRerun(net.minecraft.gametest.framework.GameTestInfo oldInfo,
                    net.minecraft.gametest.framework.GameTestInfo newInfo,
                    net.minecraft.gametest.framework.GameTestRunner runner) { release(); }
        });
        player.setGameMode(GameType.SURVIVAL);
        check(!player.isCreative() && !player.isSpectator(), "selection fixture must be a real survival actor");
        return player;
    }

    static Fixture manufacturedHeads(GameTestHelper helper, int count) {
        // Reuse the actual surface-collection and paid manufacturing predecessor, never seed a head/tool.
        ItemStack stoneHammer = B02ToolManufacturingGameTests.manufacture(helper);
        var player = realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var original = B02ToolManufacturingGameTests.table(helper, player);
        ItemStack heads = ItemStack.EMPTY;
        for (int i = 0; i < count; i++) {
            List<ItemStack> grid = B02ToolManufacturingGameTests.emptyGrid();
            for (int slot : new int[] {0, 1, 3, 4, 6, 7}) grid.set(slot, new ItemStack(Items.IRON_INGOT));
            grid.set(5, stoneHammer);
            ItemStack head = B02ToolManufacturingGameTests.craft(original, grid);
            if (heads.isEmpty()) heads = head.copy(); else heads.grow(1);
            stoneHammer = original.table().inventory().getStackInSlot(26).copy();
            original.table().inventory().setStackInSlot(26, ItemStack.EMPTY);
        }
        var fixture = new Fixture(player, original.table(), original.menu());
        clearGrid(fixture);
        fixture.table.inventory().setStackInSlot(21, heads);
        fixture.table.inventory().setStackInSlot(22, new ItemStack(Items.STICK, count));
        fixture.menu.broadcastChanges();
        check(fixture.menu.matchingResultCount() == 2, "Iron head and stick must have both choices");
        return fixture;
    }

    static void select(Fixture fixture, String itemId) {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(itemId));
        for (int i = 0; i < fixture.menu.matchingResultCount(); i++) {
            if (fixture.menu.getSlot(33).getItem().is(item)) return;
            check(fixture.menu.clickMenuButton(fixture.player, fixture.menu.resultRequest(ToolCraftingTableMenu.NEXT_RESULT)), "result selection failed");
        }
        throw new net.minecraft.gametest.framework.GameTestAssertException("requested native result not reachable: " + itemId);
    }
    static ItemStack take(Fixture fixture) {
        fixture.menu.clickMenuButton(fixture.player, fixture.menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
        var result = fixture.menu.getCarried().copy();
        check(!result.isEmpty(), "selected native craft returned no result");
        fixture.menu.setCarried(ItemStack.EMPTY);
        return result;
    }
    static void clearGrid(Fixture fixture) {
        for (int slot = 21; slot < 30; slot++) fixture.table.inventory().setStackInSlot(slot, ItemStack.EMPTY);
    }
    static ToolCraftingTableMenu open(GameTestHelper helper, ServerPlayer player, ToolCraftingTableBlockEntity table) {
        var pos = table.getBlockPos();
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY(), pos.getZ());
        player.gameMode.useItemOn(player, helper.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos).add(0, .5, 0), Direction.UP, pos, false));
        var menu = (ToolCraftingTableMenu) player.containerMenu;
        menu.broadcastChanges();
        return menu;
    }
    static void check(boolean value, String message) { B02ToolManufacturingGameTests.require(value, message); }
    record Fixture(ServerPlayer player, ToolCraftingTableBlockEntity table, ToolCraftingTableMenu menu) { }
}
