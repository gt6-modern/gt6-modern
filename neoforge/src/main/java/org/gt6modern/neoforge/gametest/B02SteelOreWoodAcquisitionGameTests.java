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
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Exact source workbench acquisition only; registered parts and legal tools are supplied fixtures. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02SteelOreWoodAcquisitionGameTests {
    private record Shape(int bronze, String pattern) {}
    private static final List<Shape> SHAPES = List.of(
        new Shape(20011, "GDGhMw   "),
        new Shape(20021, "DMDhSw   "),
        new Shape(20041, "TDSdMG   "),
        new Shape(20051, "WxWRMRSwS"),
        new Shape(20061, "DGSwMS   ")
    );

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 240)
    public void steelOreWoodSourceAssemblyBaseline(GameTestHelper helper) {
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
        List<String> missing = new ArrayList<>();
        for (var shape : SHAPES) {
            String bronze = probe(helper, player, menu, shape, false);
            require(bronze.equals("PASS"), "paid Bronze positive control failed " + shape.bronze() + ": " + bronze);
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
        String pattern = shape.pattern();
        require(pattern.length() == 9, "source grid width for " + id);
        List<ItemStack> before = new ArrayList<>();
        for (int slot = 0; slot < 9; slot++) {
            var stack = component(helper, shape, pattern.charAt(slot), material);
            require(pattern.charAt(slot) == ' ' || !stack.isEmpty(), "missing legal fixture " + id + " slot " + slot);
            before.add(stack.copy());
            menu.getSlot(slot + 1).set(stack);
        }
        var expected = BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:machine/basic_processing/" + id));
        require(expected != Items.AIR, "machine identity not registered " + id);
        var preview = menu.getSlot(0).getItem();
        for (int slot = 0; slot < 9; slot++)
            require(ItemStack.matches(before.get(slot), menu.getSlot(slot + 1).getItem()), "preview debited input " + id);
        String result;
        if (preview.isEmpty()) {
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty(), "empty preview returned item " + id);
            for (int slot = 0; slot < 9; slot++)
                require(ItemStack.matches(before.get(slot), menu.getSlot(slot + 1).getItem()), "missing preview debited input " + id);
            result = "ABSENT_NO_DEBIT";
        } else if (!preview.is(expected)) {
            result = "OTHER_PREVIEW:" + BuiltInRegistries.ITEM.getKey(preview.getItem());
        } else {
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().is(expected) && menu.getCarried().getCount() == 1, "wrong single paid result " + id);
            menu.setCarried(ItemStack.EMPTY);
            for (int slot = 0; slot < 9; slot++) {
                char c = pattern.charAt(slot);
                var remain = menu.getSlot(slot + 1).getItem();
                if ("hwdx".indexOf(c) >= 0) {
                    var old = ToolItemStateAdapter.read(before.get(slot)).orElseThrow();
                    var now = ToolItemStateAdapter.read(remain).orElseThrow();
                    require(remain.is(before.get(slot).getItem()) && remain.getCount() == 1
                        && now.equals(old.use(c == 'w' ? 800 : 400, true).orElseThrow()), "wrong tool payment " + id + " slot " + slot);
                } else require(remain.isEmpty(), "unconsumed component " + id + " slot " + slot);
            }
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty(), "repeat TAKE produced free result " + id);
            result = "PASS";
        }
        for (int slot = 0; slot < 9; slot++) menu.getSlot(slot + 1).set(ItemStack.EMPTY);
        System.out.println("B02_STEEL_ORE_WOOD_BASELINE id=" + id + " material=" + material + " result=" + result);
        return result;
    }

    private static ItemStack component(GameTestHelper helper, Shape shape, char symbol, String material) {
        return switch (symbol) {
            case ' ' -> ItemStack.EMPTY;
            case 'h' -> tool(helper, "iron_hardhammer");
            case 'w' -> tool(helper, "iron_wrench");
            case 'd' -> tool(helper, "iron_screwdriver");
            case 'x' -> tool(helper, "iron_wirecutter");
            case 'M' -> form(material, "casing_machine_double");
            case 'G' -> shape.bronze() == 20061
                ? form(material.equals("steel") ? "cobalt_brass" : "steel", "tool_head_buzz_saw")
                : form(material, "gear_gt");
            case 'D' -> switch (shape.bronze()) {
                case 20011 -> form("diamond", "plate_gem");
                case 20021 -> new ItemStack(Items.DIAMOND);
                case 20041 -> form("diamond", "plate_gem_tiny");
                case 20061 -> form("diamond", "dust");
                default -> throw new IllegalArgumentException("unknown diamond slot");
            };
            case 'S' -> form(material, shape.bronze() == 20021 || shape.bronze() == 20051 ? "spring" : "gear_gt_small");
            case 'T' -> form(material, "screw");
            case 'W' -> form(material, "wire_fine");
            case 'R' -> form(material, "stick");
            default -> throw new IllegalArgumentException("unknown source symbol " + symbol);
        };
    }

    private static ItemStack tool(GameTestHelper helper, String name) {
        var level = helper.getLevel();
        return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/" + name))
            .orElseThrow().value().getResultItem(level.registryAccess()).copy();
    }

    private static ItemStack form(String material, String form) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, 1);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
