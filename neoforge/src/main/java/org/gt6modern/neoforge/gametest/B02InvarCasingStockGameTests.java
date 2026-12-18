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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02InvarCasingStockGameTests {
    private static final MaterialId INVAR = MaterialId.gt6Modern("invar");
    private static final int RATE = 16;
    private static final int SELECTOR = 5;
    private static final int OUTPUT = 12;

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 2450)
    public void weldAndRollInvarCasingStock(GameTestHelper helper) {
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        var welder = place(helper, player, 2, 20331);
        var roller = place(helper, player, 4, 20111);
        var facing = helper.getLevel().getBlockState(roller.getBlockPos()).getValue(HorizontalDirectionalBlock.FACING);
        var light = receiver(helper, welder, Direction.UP, StarterEnergyTypes.LIGHT);
        var rotation = receiver(helper, roller, facing.getOpposite(), StarterEnergyTypes.KINETIC_ROTATION);
        var tag = item("selector_tag");
        tag.set(Gt6DataComponents.SELECTOR_CONFIGURATION.get(), 2);
        var doubleIngot = form("ingot_double", 1);
        var doublePlate = form("plate_double", 1);
        var longRod = form("stick_long", 1);
        require(count(player, doubleIngot) == 0 && count(player, doublePlate) == 0 && count(player, longRod) == 0,
            "starting player must not have any seeded outputs");
        var paid = new Payment();
        var menu = new BasicProcessingMenu[1];

        helper.startSequence().thenIdle(2).thenExecute(() -> {
            menu[0] = open(player, welder);
            insert(player, menu[0], SELECTOR, tag.copy());
            insert(player, menu[0], 0, form("ingot", 2));
        }).thenExecuteFor(385, () -> paid.tick(light, 384))
            .thenWaitUntil(() -> visible(menu[0], doubleIngot))
            .thenExecute(() -> {
                expectTag(menu[0], tag);
                extract(player, menu[0], welder, paid, 384, doubleIngot);
                player.closeContainer();
                menu[0] = open(player, roller);
                // Carry the real paid output directly from the player's inventory, not a new equivalent stack.
                insert(player, menu[0], 0, takeActual(player, doubleIngot));
                require(count(player, doubleIngot) == 0, "welded double ingot was duplicated during transfer");
            }).thenExecuteFor(1537, () -> paid.tick(rotation, 1536))
            .thenWaitUntil(() -> visible(menu[0], doublePlate))
            .thenExecute(() -> {
                extract(player, menu[0], roller, paid, 1536, doublePlate);
                player.closeContainer();
                menu[0] = open(player, welder);
                expectTag(menu[0], tag);
                insert(player, menu[0], 0, form("stick", 2));
            }).thenExecuteFor(193, () -> paid.tick(light, 192))
            .thenWaitUntil(() -> visible(menu[0], longRod))
            .thenExecute(() -> {
                expectTag(menu[0], tag);
                extract(player, menu[0], welder, paid, 192, longRod);
                require(count(player, doubleIngot) == 0 && count(player, doublePlate) == 1 && count(player, longRod) == 1,
                    "player did not retain exactly one plate and one long rod");
                player.closeContainer();
            }).thenSucceed();
    }

    private static MachineBlockEntity place(GameTestHelper helper, ServerPlayer player, int x, int id) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(x, 1, 3));
        var ground = pos.below();
        level.setBlockAndUpdate(ground, Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(0, 0, 2));
        var stack = item("machine/basic_processing/" + id);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        require(stack.getItem() instanceof BlockItem block && block.place(new BlockPlaceContext(player,
            InteractionHand.MAIN_HAND, stack, hit(ground))).consumesAction() && player.getMainHandItem().isEmpty()
            && level.getBlockEntity(pos) instanceof MachineBlockEntity, "failed to place exact machine " + id);
        return (MachineBlockEntity) level.getBlockEntity(pos);
    }

    private static Gt6EnergyHandler receiver(GameTestHelper helper, MachineBlockEntity machine,
            Direction face, EnergyTypeId type) {
        var e = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, machine.getBlockPos(), face);
        require(e != null && e.energyType().equals(type), "missing exact " + face + " receiver for " + type);
        return e;
    }

    private static BasicProcessingMenu open(ServerPlayer player, MachineBlockEntity machine) {
        var pos = machine.getBlockPos();
        player.setPos(pos.getCenter().add(0, 0, 2));
        player.gameMode.useItemOn(player, player.serverLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit(pos));
        require(player.containerMenu instanceof BasicProcessingMenu, "native processing menu did not open");
        return (BasicProcessingMenu) player.containerMenu;
    }

    private static BlockHitResult hit(BlockPos pos) {
        return new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false);
    }

    private static void insert(ServerPlayer player, BasicProcessingMenu menu, int slot, ItemStack stack) {
        var expected = stack.copy();
        menu.setCarried(stack);
        menu.clicked(slot, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty() && ItemStack.matches(expected, menu.getSlot(slot).getItem()),
            "native menu refused exact input in slot " + slot);
    }

    private static void expectTag(BasicProcessingMenu menu, ItemStack tag) {
        require(menu.recipeSelector() == 2 && ItemStack.matches(tag, menu.getSlot(SELECTOR).getItem()),
            "physical tag 2 was lost, consumed, or did not select mode 2");
    }

    private static void visible(BasicProcessingMenu menu, ItemStack expected) {
        require(ItemStack.matches(expected, menu.getSlot(OUTPUT).getItem()), "waiting for one paid " + expected.getItem());
    }

    private static void extract(ServerPlayer player, BasicProcessingMenu menu, MachineBlockEntity machine,
            Payment paid, int ticks, ItemStack expected) {
        require(paid.packets == ticks && machine.basicProcessing().energyBuffer().storedUnits() == 0
            && menu.getSlot(0).getItem().isEmpty(), "input and packet debits must match source");
        require(!menu.quickMoveStack(player, OUTPUT).isEmpty() && menu.quickMoveStack(player, OUTPUT).isEmpty()
            && count(player, expected) == 1, "expected one real output with no duplicate");
        paid.packets = 0;
    }

    private static ItemStack takeActual(ServerPlayer player, ItemStack expected) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (ItemStack.matches(expected, player.getInventory().getItem(i))) return player.getInventory().removeItem(i, 1);
        }
        throw new GameTestAssertException("paid double ingot not in player's inventory");
    }

    private static int count(ServerPlayer player, ItemStack expected) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            var s = player.getInventory().getItem(i);
            if (ItemStack.isSameItemSameComponents(s, expected)) total += s.getCount();
        }
        return total;
    }

    private static ItemStack form(String name, int count) {
        var stack = MaterialFormStacks.create(INVAR, name, count);
        require(!stack.isEmpty(), "missing exact Invar form " + name);
        return stack;
    }

    private static ItemStack item(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("gt6modern", path)));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static final class Payment {
        int packets;
        void tick(Gt6EnergyHandler input, int limit) {
            if (packets == limit) return;
            var receipt = input.receive(new EnergyPacket(input.energyType(), RATE, 1), false);
            require(receipt.acceptedPackets() == 1 && !receipt.overcharged(), "exact source packet rejected");
            packets++;
        }
    }
}
