// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import java.util.stream.IntStream;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02CompactLvEmitterAcquisitionGameTests {
    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE)
    public void survivalWorkbenchPaysForCompactLvEmitter(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(pos, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(pos.getCenter().add(1, 0, 0));
        player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false));
        require(player.containerMenu instanceof CraftingMenu, "actual survival workbench did not open");
        var menu = (CraftingMenu) player.containerMenu;
        var wire4 = item("transport/electric_wire/28053");
        var cable1 = item("transport/electric_cable/28066");
        var plate = MaterialFormStacks.create(MaterialId.gt6Modern("steel_galvanized"), "plate_curved", 1);
        var circuit = item("standalone_multi_item_technological_30301");
        var grid = List.of(wire4, plate, circuit, cable1, new ItemStack(Items.QUARTZ),
            plate.copy(), circuit.copy(), cable1.copy(), wire4.copy());
        for (int i = 0; i < grid.size(); i++) {
            require(!grid.get(i).isEmpty(), "missing declared fixture in slot " + i);
            menu.getSlot(i + 1).set(grid.get(i).copy());
        }
        menu.getSlot(1).set(item("transport/electric_wire/28050"));
        rejectTake(menu, player, "bare single wire must not substitute for bare fourfold");
        menu.getSlot(1).set(item("transport/electric_cable/28069"));
        rejectTake(menu, player, "insulated fourfold must not substitute for bare fourfold");
        menu.getSlot(1).set(wire4.copy());
        menu.getSlot(4).set(item("transport/electric_wire/28050"));
        rejectTake(menu, player, "bare wire must not substitute for insulated single cable");
        menu.getSlot(4).set(cable1.copy());
        var expected = item("standalone_multi_item_technological_12121");
        require(!expected.isEmpty() && ItemStack.matches(expected, menu.getSlot(0).getItem()), "missing exact emitter preview");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        require(ItemStack.matches(expected, menu.getCarried()), "workbench did not pay out one compact LV emitter");
        for (int slot = 1; slot <= 9; slot++) require(menu.getSlot(slot).getItem().isEmpty(), "unpaid input at " + slot);
        player.getInventory().setItem(9, menu.getCarried());
        menu.setCarried(ItemStack.EMPTY);
        rejectTake(menu, player, "spent grid must not pay another emitter");
        require(ItemStack.matches(expected, player.getInventory().getItem(9)), "player lost the paid component");
        player.closeContainer();
        helper.succeed();
    }

    private static void rejectTake(CraftingMenu menu, ServerPlayer player, String message) {
        require(menu.getSlot(0).getItem().isEmpty(), message);
        var before = IntStream.rangeClosed(1, 9).mapToObj(s -> menu.getSlot(s).getItem().copy()).toList();
        menu.clicked(0, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty(), message);
        for (int slot = 1; slot <= 9; slot++)
            require(ItemStack.matches(before.get(slot - 1), menu.getSlot(slot).getItem()), "rejected craft changed slot " + slot);
    }

    private static ItemStack item(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("gt6modern", path)));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
