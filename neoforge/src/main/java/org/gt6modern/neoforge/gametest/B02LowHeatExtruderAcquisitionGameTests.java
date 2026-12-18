// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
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
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02LowHeatExtruderAcquisitionGameTests {
    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 230)
    public void craftPlaceAndUseExactLowHeatExtruder(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        var table = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        open(player, table);
        require(player.containerMenu instanceof CraftingMenu, "could not open real survival workbench");
        var workbench = (CraftingMenu) player.containerMenu;
        var wrench = wrench();
        var plate = form("steel", "plate");
        var grid = List.of(form("steel", "gear_gt"), plate, ItemStack.EMPTY, plate.copy(),
            form("steel", "casing_machine_double"), form("steel", "tool_head_buzz_saw"),
            form("steel", "gear_gt"), plate.copy(), form("diamond", "dust"));
        for (int i = 0; i < grid.size(); i++) workbench.getSlot(i + 1).set(grid.get(i).copy());
        require(workbench.getSlot(0).getItem().isEmpty(), "missing wrench must not preview 20201");
        workbench.getSlot(3).set(wrench.copy());
        workbench.getSlot(2).set(form("bronze", "plate"));
        require(workbench.getSlot(0).getItem().isEmpty(), "foreign plate must not substitute for a source Steel plate");
        workbench.getSlot(2).set(plate.copy());

        var expected = item("machine/basic_processing/20201");
        require(!expected.isEmpty() && ItemStack.matches(expected, workbench.getSlot(0).getItem()), "source exact 20201 absent");
        workbench.clicked(0, 0, ClickType.PICKUP, player);
        var paid = workbench.getCarried();
        require(ItemStack.matches(expected, paid), "the actual paid result was not one 20201");
        workbench.setCarried(ItemStack.EMPTY);
        for (int i : new int[]{1, 2, 4, 5, 6, 7, 8, 9}) require(workbench.getSlot(i).getItem().isEmpty(), "unpaid input " + i);
        require(wear(workbench.getSlot(3).getItem()) > wear(wrench), "wrench did not pay source wear");
        workbench.clicked(0, 0, ClickType.PICKUP, player);
        require(workbench.getCarried().isEmpty(), "second workbench take duplicated the machine");
        player.closeContainer();

        var pos = helper.absolutePos(new BlockPos(3, 1, 3));
        var support = pos.below();
        level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(0, 0, 2));
        player.setItemInHand(InteractionHand.MAIN_HAND, paid);
        require(paid.getItem() instanceof BlockItem block && block.place(new BlockPlaceContext(player,
            InteractionHand.MAIN_HAND, paid, hit(support))).consumesAction() && player.getMainHandItem().isEmpty()
            && level.getBlockEntity(pos) instanceof MachineBlockEntity, "could not actually spend the paid item placing 20201");
        var host = (MachineBlockEntity) level.getBlockEntity(pos);
        var bottom = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.DOWN);
        require(bottom != null && bottom.energyType().equals(StarterEnergyTypes.HEAT)
            && host.basicProcessing().config().maximumInputUnits() == 64, "wrong low-tier face, energy or limit");
        var die = item("standalone_multi_item_technological_10201");
        var pane = new ItemStack(Items.GLASS_PANE);
        require(player.getInventory().countItem(Items.GLASS_PANE) == 0, "player must not start with the output");
        var menu = new BasicProcessingMenu[1];
        var packets = new int[1];
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            open(player, pos);
            require(player.containerMenu instanceof BasicProcessingMenu, "paid low-heat extruder menu did not open");
            menu[0] = (BasicProcessingMenu) player.containerMenu;
            insert(player, menu[0], 0, form("glass", "dust"));
            insert(player, menu[0], 1, die.copy());
        }).thenExecuteFor(65, () -> {
            if (packets[0] == 64) return;
            var result = bottom.receive(new EnergyPacket(StarterEnergyTypes.HEAT, 1, 16), false);
            require(!result.overcharged() && result.acceptedPackets() == 16, "low-heat input payment rejected");
            packets[0]++;
        }).thenWaitUntil(() -> require(ItemStack.matches(pane, menu[0].getSlot(12).getItem()), "waiting for the exact paid pane"))
          .thenExecute(() -> {
            require(packets[0] == 64 && host.basicProcessing().energyBuffer().storedUnits() == 0
                && level.getBlockEntity(pos) == host && menu[0].getSlot(0).getItem().isEmpty()
                && ItemStack.matches(die, menu[0].getSlot(1).getItem()), "low-heat power, input or retained die mismatch");
            require(!menu[0].quickMoveStack(player, 12).isEmpty() && menu[0].quickMoveStack(player, 12).isEmpty()
                && player.getInventory().countItem(Items.GLASS_PANE) == 1, "paid pane must be taken once only");
            player.closeContainer();
        }).thenSucceed();
    }

    private static void open(ServerPlayer player, BlockPos pos) {
        player.setPos(pos.getCenter().add(0, 0, 2));
        player.gameMode.useItemOn(player, player.serverLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit(pos));
    }

    private static BlockHitResult hit(BlockPos pos) {
        return new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false);
    }

    private static void insert(ServerPlayer player, BasicProcessingMenu menu, int slot, ItemStack stack) {
        var expected = stack.copy();
        menu.setCarried(stack);
        menu.clicked(slot, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty() && ItemStack.matches(expected, menu.getSlot(slot).getItem()), "rejected paid input slot " + slot);
    }

    private static ItemStack form(String material, String form) {
        var stack = MaterialFormStacks.create(MaterialId.gt6Modern(material), form, 1);
        require(!stack.isEmpty(), "missing exact " + material + "/" + form);
        return stack;
    }

    private static ItemStack item(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("gt6modern", path)));
    }

    private static ItemStack wrench() {
        var stack = item("standalone_tool_wrench");
        var steel = MaterialId.gt6Modern("steel");
        ToolItemStateAdapter.write(stack, new ToolItemState(1, steel, steel, 1_000_000, 0, 0, 0, 0, "default"));
        return stack;
    }

    private static long wear(ItemStack stack) {
        return ToolItemStateAdapter.read(stack).orElseThrow().damage();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
