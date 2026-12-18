// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.machine.MachineBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02InvarDoubleCasingOperationGameTests {
    private static final MaterialId INVAR = MaterialId.gt6Modern("invar");
    private static final int OUTPUT = 12;
    private static final int SELECTOR = 5;
    private static final int TICKS = 2688;
    private static final int RATE = 16;

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 2850)
    public void weldInvarDoubleCasingWithoutSelector(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var pos = helper.absolutePos(new BlockPos(3, 1, 3));
        var support = pos.below();
        level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(0, 0, 2));
        var welder = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:machine/basic_processing/20331")));
        player.setItemInHand(InteractionHand.MAIN_HAND, welder);
        var hit = new BlockHitResult(support.getCenter().add(0, .5, 0), Direction.UP, support, false);
        require(welder.getItem() instanceof BlockItem block
            && block.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, welder, hit)).consumesAction()
            && player.getMainHandItem().isEmpty() && level.getBlockEntity(pos) instanceof MachineBlockEntity,
            "could not place the exact welder as a survival player");
        var machine = (MachineBlockEntity) level.getBlockEntity(pos);
        var light = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.UP);
        require(light != null && light.energyType().equals(StarterEnergyTypes.LIGHT), "exact top LU receiver missing");
        var expected = form("casing_machine_double", 1);
        require(count(player, expected) == 0, "player initially holds a casing");
        var paidPackets = new int[1];
        var menu = new BasicProcessingMenu[1];
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            var top = new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false);
            player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, top);
            require(player.containerMenu instanceof BasicProcessingMenu, "could not open native welder menu");
            menu[0] = (BasicProcessingMenu) player.containerMenu;
            insert(player, menu[0], 0, form("plate_double", 6));
            insert(player, menu[0], 1, form("stick_long", 2));
            require(menu[0].getSlot(SELECTOR).getItem().isEmpty(), "invar casing must not use a selector item");
        }).thenExecuteFor(TICKS + 1, () -> {
            if (paidPackets[0] == TICKS) return;
            var payment = light.receive(new EnergyPacket(StarterEnergyTypes.LIGHT, RATE, 1), false);
            require(!payment.overcharged() && payment.acceptedPackets() == 1, "top source charge rejected");
            paidPackets[0]++;
        }).thenWaitUntil(() -> require(ItemStack.matches(expected, menu[0].getSlot(OUTPUT).getItem()),
            "waiting for one same-material double casing")).thenExecute(() -> {
                require(paidPackets[0] == TICKS && machine.basicProcessing().energyBuffer().storedUnits() == 0
                    && menu[0].getSlot(0).getItem().isEmpty() && menu[0].getSlot(1).getItem().isEmpty()
                    && menu[0].getSlot(SELECTOR).getItem().isEmpty() && level.getBlockEntity(pos) == machine,
                    "exact plates, rods, LU or physical welder conservation failed");
                require(!menu[0].quickMoveStack(player, OUTPUT).isEmpty()
                    && menu[0].quickMoveStack(player, OUTPUT).isEmpty() && count(player, expected) == 1,
                    "player did not receive exactly one paid casing");
                player.closeContainer();
            }).thenSucceed();
    }

    private static void insert(ServerPlayer player, BasicProcessingMenu menu, int slot, ItemStack stack) {
        var expected = stack.copy();
        menu.setCarried(stack);
        menu.clicked(slot, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty() && ItemStack.matches(expected, menu.getSlot(slot).getItem()),
            "survival welder menu rejected an exact ingredient in slot " + slot);
    }

    private static ItemStack form(String name, int count) {
        var stack = MaterialFormStacks.create(INVAR, name, count);
        require(!stack.isEmpty(), "missing physical Invar form " + name);
        return stack;
    }

    private static int count(ServerPlayer player, ItemStack expected) {
        int result = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            var stack = player.getInventory().getItem(i);
            if (ItemStack.isSameItemSameComponents(stack, expected)) result += stack.getCount();
        }
        return result;
    }

    private static void require(boolean condition, String detail) {
        if (!condition) throw new GameTestAssertException(detail);
    }
}
