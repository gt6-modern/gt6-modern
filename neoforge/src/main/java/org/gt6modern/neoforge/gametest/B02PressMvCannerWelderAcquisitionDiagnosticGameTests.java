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

/** Source workbench diagnosis with supplied legal parts; not a production implementation. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02PressMvCannerWelderAcquisitionDiagnosticGameTests {
    private record Shape(int lower, String grid) {}
    private static final List<Shape> SHAPES = List.of(
        new Shape(20231, "RS PM Pw "), new Shape(20161, "wPhXMXCPW"), new Shape(20331, "TLTGPGCMC"));

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 240)
    public void pressMvCannerWelderSourceWorkbenchBaseline(GameTestHelper helper) {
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
        var absent = new ArrayList<String>();
        for (var shape : SHAPES) {
            require(probe(helper, player, menu, shape, false).equals("PASS"), "paid lower control failed " + shape.lower());
            rejectPart(helper, player, menu, shape, 'M');
            if (shape.lower() == 20161) {
                rejectPart(helper, player, menu, shape, 'P');
                rejectPart(helper, player, menu, shape, 'X');
                rejectPart(helper, player, menu, shape, 'W');
            }
            if (shape.lower() == 20331) rejectPart(helper, player, menu, shape, 'C');
            String actual = probe(helper, player, menu, shape, true);
            if (!actual.equals("PASS")) absent.add((shape.lower() + 1) + ":" + actual);
        }
        player.closeContainer();
        require(absent.isEmpty(), "legal source workbench acquisition absent/conflicting with paid controls: " + absent);
        helper.succeed();
    }

    private static String probe(GameTestHelper helper, ServerPlayer player, CraftingMenu menu, Shape shape, boolean upper) {
        int id = shape.lower() + (upper ? 1 : 0);
        var before = fill(helper, menu, shape, upper, -1, ItemStack.EMPTY);
        var expected = item("machine/basic_processing/" + id);
        require(!expected.isEmpty(), "unregistered fixture " + id);
        var preview = menu.getSlot(0).getItem();
        unchanged(menu, before, "preview debited input " + id);
        String status;
        if (preview.isEmpty()) {
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty(), "empty preview produced item " + id);
            unchanged(menu, before, "absent preview debited input " + id);
            status = "ABSENT_NO_DEBIT";
        } else if (!preview.is(expected.getItem())) {
            status = "OTHER_PREVIEW:" + BuiltInRegistries.ITEM.getKey(preview.getItem());
        } else {
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(ItemStack.matches(expected, menu.getCarried()), "wrong paid result " + id);
            menu.setCarried(ItemStack.EMPTY);
            for (int i = 0; i < 9; i++) {
                char c = shape.grid().charAt(i);
                var remain = menu.getSlot(i + 1).getItem();
                if (c == 'w' || c == 'h') {
                    var old = ToolItemStateAdapter.read(before.get(i)).orElseThrow();
                    var now = ToolItemStateAdapter.read(remain).orElseThrow();
                    require(remain.is(before.get(i).getItem()) && remain.getCount() == 1
                        && now.equals(old.use(c == 'w' ? 800 : 400, true).orElseThrow()),
                        "wrong actual tool wear " + id + " slot " + i);
                } else require(remain.isEmpty(), "unpaid component " + id + " slot " + i);
            }
            menu.clicked(0, 0, ClickType.PICKUP, player);
            require(menu.getCarried().isEmpty(), "repeat TAKE produced another machine " + id);
            status = "PASS";
        }
        clear(menu);
        System.out.println("B02_PRESS_CANNER_WELDER_BASELINE id=" + id + " result=" + status);
        return status;
    }

    private static void rejectPart(GameTestHelper helper, ServerPlayer player, CraftingMenu menu, Shape shape, char symbol) {
        int changed = shape.grid().indexOf(symbol);
        require(changed >= 0, "unknown wrong fixture symbol " + symbol);
        var before = fill(helper, menu, shape, true, changed, component(helper, shape, symbol, false));
        require(menu.getSlot(0).getItem().isEmpty(), "mixed incorrect component preview " + shape.lower() + " " + symbol);
        menu.clicked(0, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty(), "mixed fixture produced unpaid item");
        unchanged(menu, before, "mixed fixture debited input");
        clear(menu);
        System.out.println("B02_PRESS_CANNER_WELDER_REJECT id=" + (shape.lower() + 1) + " symbol=" + symbol + " noPreviewNoDebit=true");
    }

    private static List<ItemStack> fill(GameTestHelper helper, CraftingMenu menu, Shape shape, boolean upper,
            int changed, ItemStack replacement) {
        require(shape.grid().length() == 9, "incorrect source grid length");
        var before = new ArrayList<ItemStack>();
        for (int i = 0; i < 9; i++) {
            char c = shape.grid().charAt(i);
            var stack = i == changed ? replacement.copy() : component(helper, shape, c, upper);
            require(c == ' ' || !stack.isEmpty(), "unavailable source-shaped fixture " + shape.lower() + ":" + i);
            before.add(stack.copy());
            menu.getSlot(i + 1).set(stack);
        }
        return before;
    }

    private static void unchanged(CraftingMenu menu, List<ItemStack> before, String message) {
        for (int i = 0; i < 9; i++)
            require(ItemStack.matches(before.get(i), menu.getSlot(i + 1).getItem()), message + " slot " + i);
    }

    private static void clear(CraftingMenu menu) {
        for (int i = 0; i < 9; i++) menu.getSlot(i + 1).set(ItemStack.EMPTY);
    }

    private static ItemStack component(GameTestHelper helper, Shape shape, char c, boolean upper) {
        String material = shape.lower() == 20231 ? (upper ? "steel" : "bronze")
            : (upper ? "aluminium" : "steel_galvanized");
        return switch (c) {
            case ' ' -> ItemStack.EMPTY;
            case 'w' -> tool(helper, "iron_wrench");
            case 'h' -> tool(helper, "iron_hardhammer");
            case 'R' -> form(material, "stick");
            case 'S' -> form(material, "spring");
            case 'M' -> form(material, "casing_machine");
            case 'P' -> switch (shape.lower()) {
                case 20231 -> form(material, "plate_double");
                case 20161 -> item("transport/fluid_pipe/" + (upper ? 26161 : 26160));
                case 20331 -> new ItemStack(Items.YELLOW_TERRACOTTA);
                default -> throw new IllegalArgumentException("unknown P");
            };
            case 'X' -> item("standalone_multi_item_technological_" + (upper ? 12022 : 12021));
            case 'C' -> item("standalone_multi_item_technological_" + (upper ? 30302 : 30301));
            case 'W' -> item("transport/electric_cable/" + (upper ? 28366 : 28066));
            case 'T' -> form(material, "screw");
            case 'G' -> form(material, "gear_gt_small");
            case 'L' -> form("yellow_sapphire", "lens");
            default -> throw new IllegalArgumentException("unknown source component " + c);
        };
    }

    private static ItemStack form(String material, String form) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, 1);
    }

    private static ItemStack item(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:" + path)));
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
