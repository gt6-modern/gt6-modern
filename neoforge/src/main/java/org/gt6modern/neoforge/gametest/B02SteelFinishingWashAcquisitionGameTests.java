// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.ArrayList;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;

/** Source workbench acquisition diagnostic; actual legal assembly parts and tools are fixtures. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02SteelFinishingWashAcquisitionGameTests {
    private record Shape(int bronze, String grid) {}
    private static final List<Shape> SHAPES = List.of(
        new Shape(20081, "Gw SM Gh "),
        new Shape(20291, "PPPRGRGMG"),
        new Shape(20511, "SGSXXXwMh"),
        new Shape(20551, "RPGwMG   ")
    );

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 240)
    public void steelFinishingWashSourceAssemblyBaseline(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var table = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1, 0, 0));
        player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(table.getCenter().add(0, .5, 0), Direction.UP, table, false));
        require(player.containerMenu instanceof CraftingMenu, "actual survival workbench did not open");
        var menu = (CraftingMenu) player.containerMenu;
        var missing = new ArrayList<String>();
        for (var shape : SHAPES) {
            String bronze = probe(helper, player, menu, shape, false);
            require(bronze.equals("PASS"), "paid Bronze control failed " + shape.bronze() + ": " + bronze);
            String steel = probe(helper, player, menu, shape, true);
            if (!steel.equals("PASS")) missing.add((shape.bronze() + 1) + ":" + steel);
        }
        player.closeContainer();
        require(missing.isEmpty(), "legal Steel source workbench route absent or conflicting with paid Bronze controls: " + missing);
        helper.succeed();
    }

    private static String probe(GameTestHelper helper, ServerPlayer player, CraftingMenu menu, Shape shape, boolean steel) {
        String material = steel ? "steel" : "bronze";
        int id = shape.bronze() + (steel ? 1 : 0);
        require(shape.grid().length() == 9, "incorrect source grid width");
        var before = new ArrayList<ItemStack>();
        for (int i = 0; i < 9; i++) {
            char c = shape.grid().charAt(i);
            var stack = component(helper, shape, c, material, steel);
            require(c == ' ' || !stack.isEmpty(), "missing legal fixture " + id + " slot " + i);
            before.add(stack.copy());
            menu.getSlot(i + 1).set(stack);
        }
        var expected = BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:machine/basic_processing/" + id));
        require(expected != Items.AIR, "machine not registered " + id);
        var preview = menu.getSlot(0).getItem();
        for (int i = 0; i < 9; i++)
            require(ItemStack.matches(before.get(i), menu.getSlot(i + 1).getItem()), "preview debited input " + id + " slot " + i);
        String status;
        if (preview.isEmpty()) {
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty(), "empty preview produced a result " + id);
            for (int i = 0; i < 9; i++)
                require(ItemStack.matches(before.get(i), menu.getSlot(i + 1).getItem()), "absent preview debited input " + id + " slot " + i);
            status = "ABSENT_NO_DEBIT";
        } else if (!preview.is(expected)) {
            status = "OTHER_PREVIEW:" + BuiltInRegistries.ITEM.getKey(preview.getItem());
        } else {
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().is(expected) && menu.getCarried().getCount() == 1, "wrong paid result " + id);
            menu.setCarried(ItemStack.EMPTY);
            for (int i = 0; i < 9; i++) {
                char c = shape.grid().charAt(i);
                var remaining = menu.getSlot(i + 1).getItem();
                if (c == 'w' || c == 'h') {
                    var old = ToolItemStateAdapter.read(before.get(i)).orElseThrow();
                    var now = ToolItemStateAdapter.read(remaining).orElseThrow();
                    require(remaining.is(before.get(i).getItem()) && remaining.getCount() == 1
                        && now.equals(old.use(c == 'w' ? 800 : 400, true).orElseThrow()), "wrong tool wear " + id + " slot " + i);
                } else require(remaining.isEmpty(), "unpaid component " + id + " slot " + i);
            }
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty(), "repeat TAKE produced another machine " + id);
            status = "PASS";
        }
        for (int i = 0; i < 9; i++) menu.getSlot(i + 1).set(ItemStack.EMPTY);
        System.out.println("B02_STEEL_FINISHING_WASH_BASELINE id=" + id + " material=" + material + " result=" + status);
        return status;
    }

    private static ItemStack component(GameTestHelper helper, Shape shape, char symbol, String material, boolean steel) {
        int id = shape.bronze();
        return switch (symbol) {
            case ' ' -> ItemStack.EMPTY;
            case 'w' -> tool(helper, "iron_wrench");
            case 'h' -> tool(helper, "iron_hardhammer");
            case 'G' -> form(material, id == 20551 ? "gear_gt_small" : "gear_gt");
            case 'S' -> form(material, id == 20081 ? "stick_long" : "gear_gt_small");
            case 'M' -> form(material, id == 20551 ? "casing_machine" : "casing_machine_double");
            case 'R' -> form(id == 20551 ? "stainless_steel" : material, "rotor");
            case 'P' -> id == 20551 ? new ItemStackRecipeAdapter().toMinecraftOutput(
                CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("stainless_steel"),
                    steel ? "pipe_medium" : "pipe_small", 1).orElseThrow(), helper.getLevel().registryAccess())
                : form(material, "plate_double");
            case 'X' -> new ItemStack(Items.SANDSTONE);
            default -> throw new IllegalArgumentException("unknown source symbol " + symbol);
        };
    }

    private static ItemStack form(String material, String form) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, 1);
    }

    private static ItemStack tool(GameTestHelper helper, String name) {
        var level = helper.getLevel();
        return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/" + name))
            .orElseThrow().value().getResultItem(level.registryAccess()).copy();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
