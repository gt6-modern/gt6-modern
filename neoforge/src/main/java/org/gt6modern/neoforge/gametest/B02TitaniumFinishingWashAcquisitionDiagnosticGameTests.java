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

/** Actual workbench diagnosis; registered legal assembly parts and tools are explicit fixtures. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02TitaniumFinishingWashAcquisitionDiagnosticGameTests {
    private record Shape(int steel, String grid) {}
    private static final List<Shape> SHAPES = List.of(
        new Shape(20082, "Gw SM Gh "),
        new Shape(20292, "PPPRGRGMG"),
        new Shape(20512, "SGSXXXwMh"),
        new Shape(20552, "RPGwMG   ")
    );

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 240)
    public void titaniumFinishingWashSourceAssemblyBaseline(GameTestHelper helper) {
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
            String steel = probe(helper, player, menu, shape, false);
            require(steel.equals("PASS"), "paid Steel control failed " + shape.steel() + ": " + steel);
            rejectWrongPart(helper, player, menu, shape, 'M',
                form("steel", shape.steel() == 20552 ? "casing_machine" : "casing_machine_double"));
            if (shape.steel() == 20552)
                rejectWrongPart(helper, player, menu, shape, 'P', component(helper, shape, 'P', "steel", false));
            if (shape.steel() == 20512)
                rejectWrongPart(helper, player, menu, shape, 'X', new ItemStack(Items.SAND));
            String titanium = probe(helper, player, menu, shape, true);
            if (!titanium.equals("PASS")) missing.add((shape.steel() + 1) + ":" + titanium);
        }
        player.closeContainer();
        require(missing.isEmpty(), "legal Titanium source workbench route absent or conflicting with paid Steel controls: " + missing);
        helper.succeed();
    }

    private static String probe(GameTestHelper helper, ServerPlayer player, CraftingMenu menu, Shape shape, boolean titanium) {
        String material = titanium ? "titanium" : "steel";
        int id = shape.steel() + (titanium ? 1 : 0);
        require(shape.grid().length() == 9, "incorrect source grid width");
        var before = new ArrayList<ItemStack>();
        for (int i = 0; i < 9; i++) {
            char c = shape.grid().charAt(i);
            var stack = component(helper, shape, c, material, titanium);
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
        System.out.println("B02_TITANIUM_FINISHING_WASH_BASELINE id=" + id + " material=" + material + " result=" + status);
        return status;
    }

    private static void rejectWrongPart(GameTestHelper helper, ServerPlayer player, CraftingMenu menu,
            Shape shape, char symbol, ItemStack wrong) {
        int changed = shape.grid().indexOf(symbol);
        require(changed >= 0 && !wrong.isEmpty(), "missing wrong-part fixture");
        var before = new ArrayList<ItemStack>();
        for (int i = 0; i < 9; i++) {
            var stack = i == changed ? wrong.copy() : component(helper, shape, shape.grid().charAt(i), "titanium", true);
            before.add(stack.copy());
            menu.getSlot(i + 1).set(stack);
        }
        require(menu.getSlot(0).getItem().isEmpty(), "wrong part previewed machine " + (shape.steel() + 1));
        menu.clicked(0, 0, ClickType.PICKUP, player);
        require(menu.getCarried().isEmpty(), "wrong material produced machine");
        for (int i = 0; i < 9; i++) {
            require(ItemStack.matches(before.get(i), menu.getSlot(i + 1).getItem()), "wrong grid debited slot " + i);
            menu.getSlot(i + 1).set(ItemStack.EMPTY);
        }
        System.out.println("B02_TITANIUM_FINISHING_WASH_REJECT id=" + (shape.steel() + 1)
            + " symbol=" + symbol + " noPreviewNoDebit=true");
    }

    private static ItemStack component(GameTestHelper helper, Shape shape, char symbol, String material, boolean titanium) {
        int id = shape.steel();
        return switch (symbol) {
            case ' ' -> ItemStack.EMPTY;
            case 'w' -> tool(helper, "iron_wrench");
            case 'h' -> tool(helper, "iron_hardhammer");
            case 'G' -> form(material, id == 20552 ? "gear_gt_small" : "gear_gt");
            case 'S' -> form(material, id == 20082 ? "stick_long" : "gear_gt_small");
            case 'M' -> form(material, id == 20552 ? "casing_machine" : "casing_machine_double");
            case 'R' -> form(id == 20552 ? "stainless_steel" : material, "rotor");
            case 'P' -> id == 20552 ? washerPipe(helper, titanium) : form(material, "plate_double");
            case 'X' -> new ItemStack(Items.SANDSTONE);
            default -> throw new IllegalArgumentException("unknown source symbol " + symbol);
        };
    }

    private static ItemStack washerPipe(GameTestHelper helper, boolean titanium) {
        var stack = new ItemStackRecipeAdapter().toMinecraftOutput(
            CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("stainless_steel"),
                titanium ? "pipe_large" : "pipe_medium", 1).orElseThrow(), helper.getLevel().registryAccess());
        var expected = ResourceLocation.parse("gt6modern:transport/fluid_pipe/" + (titanium ? 26163 : 26162));
        require(BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(expected), "wrong registered washer pipe " + stack);
        return stack;
    }

    private static ItemStack form(String material, String form) {
        return form(material, form, 1);
    }

    private static ItemStack form(String material, String form, int count) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, count);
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
