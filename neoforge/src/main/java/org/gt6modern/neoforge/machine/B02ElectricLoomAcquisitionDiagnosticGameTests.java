// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Actual source workbench acquisition with supplied registered compact Motors. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02ElectricLoomAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B02_ELECTRIC_LOOM_ACQUISITION";
    private static final List<String> TIERS = List.of("steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium");
    private static final Map<Integer, Integer> TOOL_COSTS = Map.of(1, 400, 7, 800);
    private record Wrong(int slot, ItemStack replacement, String reason) {}
    private enum Outcome { PAID, ABSENT_NO_DEBIT, UNEXPECTED_PREVIEW_NOT_TAKEN, FAILED }

    @GameTest(template = TEMPLATE, timeoutTicks = 360)
    public void fiveElectricLoomTiersRequireSourceWorkbenchPayment(GameTestHelper helper) {
        var actor = player(helper);
        var menu = bench(helper, actor);
        require(!actor.getAbilities().instabuild, "actual survival workbench absent");
        var issues = new ArrayList<String>();
        int controls = 0, paid = 0, absent = 0, unexpected = 0, negatives = 0, legal = 0;
        var bronzeRod = form("bronze", "stick_long");
        var gear = form("bronze", "gear_gt");
        var bronzeGrid = List.of(bronzeRod, tool(actor, "iron_hardhammer"), bronzeRod, gear,
            form("bronze", "casing_machine"), gear, bronzeRod, tool(actor, "iron_wrench"), bronzeRod);
        if (observe(actor, menu, "machine/basic_processing/20211", bronzeGrid, TOOL_COSTS,
            "CONTROL Bronze Loom20211", issues) == Outcome.PAID) controls++;
        var cable = registered("transport/electric_cable/29266");
        var wire = registered("transport/electric_wire/28404");
        var ivGrid = List.of(cable, wire, form("titanium", "stick"), wire, form("neodymium_magnetic", "stick"),
            wire, form("titanium", "plate_curved"), wire, cable);
        if (observe(actor, menu, motorPath(12005), ivGrid, Map.of(), "CONTROL IV compact Motor12005", issues)
            == Outcome.PAID) controls++;

        for (int tier = 0; tier < TIERS.size(); tier++) {
            int id = 20361 + tier;
            var grid = loomGrid(actor, tier);
            for (var wrong : wrongs(actor, tier)) {
                if (observeWrong(actor, menu, id, grid, wrong, issues)) negatives++;
            }
            legal++;
            switch (observe(actor, menu, "machine/basic_processing/" + id, grid, TOOL_COSTS,
                "id=" + id + " material=" + TIERS.get(tier) + " suppliedCompactMotors=2x" + (12001 + tier), issues)) {
                case PAID -> paid++;
                case ABSENT_NO_DEBIT -> absent++;
                case UNEXPECTED_PREVIEW_NOT_TAKEN -> unexpected++;
                case FAILED -> { }
            }
        }
        actor.closeContainer();
        System.out.println(MARKER + "_SUMMARY legal=" + legal + " controlsPaid=" + controls + " targetPaid=" + paid
            + " absentNoDebit=" + absent + " unexpectedPreview=" + unexpected + " negativeNoDebit=" + negatives
            + " issues=" + issues);
        require(legal == 5 && controls == 2 && paid == 5 && negatives == 50 && issues.isEmpty(),
            "actual Electric Loom acquisition discrepancies: " + issues);
        helper.succeed();
    }

    private static List<ItemStack> loomGrid(ServerPlayer actor, int tier) {
        String material = TIERS.get(tier);
        var rod = form(material, "stick_long");
        var motor = registered(motorPath(12001 + tier));
        return List.of(rod, tool(actor, "iron_hardhammer"), rod, motor, form(material, "casing_machine"),
            motor, rod, tool(actor, "iron_wrench"), rod);
    }

    private static List<Wrong> wrongs(ServerPlayer actor, int tier) {
        String material = TIERS.get(tier);
        var adjacent = registered(motorPath(tier == 0 ? 12002 : 12000 + tier));
        var converter = registered("machine/energy_converter/" + (10021 + tier));
        return List.of(new Wrong(0, form("bronze", "stick_long"), "wrong-rod-material"),
            new Wrong(2, form(material, "stick"), "wrong-rod-form"),
            new Wrong(3, adjacent, "left-wrong-compact-motor-tier"),
            new Wrong(5, adjacent, "right-wrong-compact-motor-tier"),
            new Wrong(3, converter, "left-converter-not-compact-motor"),
            new Wrong(5, converter, "right-converter-not-compact-motor"),
            new Wrong(4, form("bronze", "casing_machine"), "wrong-casing-material"),
            new Wrong(4, form(material, "casing_machine_double"), "wrong-casing-thickness"),
            new Wrong(1, tool(actor, "iron_wrench"), "wrong-hammer"),
            new Wrong(7, tool(actor, "iron_hardhammer"), "wrong-wrench"));
    }

    private static boolean observeWrong(ServerPlayer actor, CraftingMenu menu, int id, List<ItemStack> grid,
                                        Wrong wrong, List<String> issues) {
        require(grid.stream().allMatch(s -> !s.isEmpty() && s.getCount() == 1), "registered source grid absent " + id);
        require(!wrong.replacement().isEmpty() && wrong.replacement().getCount() == 1
            && !ItemStack.matches(grid.get(wrong.slot()), wrong.replacement()), "invalid physical negative fixture " + wrong.reason());
        try {
            reject(actor, menu, grid, wrong.slot(), wrong.replacement(), id);
            System.out.println(MARKER + "_NEGATIVE id=" + id + " slot=" + wrong.slot() + " reason=" + wrong.reason()
                + " noPreviewNoDebit=true unchangedSlots=9");
            return true;
        } catch (GameTestAssertException failure) {
            var preview = menu.getSlot(0).getItem();
            issues.add("id=" + id + " " + wrong.reason() + ": " + failure.getMessage());
            System.out.println(MARKER + "_NEGATIVE_UNEXPECTED id=" + id + " reason=" + wrong.reason()
                + " preview=" + BuiltInRegistries.ITEM.getKey(preview.getItem()) + " failure=" + failure.getMessage());
            reset(menu);
            return false;
        }
    }

    private static Outcome observe(ServerPlayer actor, CraftingMenu menu, String path, List<ItemStack> grid,
                                   Map<Integer, Integer> costs, String label, List<String> issues) {
        require(grid.size() == 9 && grid.stream().allMatch(s -> !s.isEmpty() && s.getCount() == 1),
            "actual registered source fixture missing " + label);
        var expected = registered(path);
        try {
            for (int slot = 0; slot < 9; slot++) menu.getSlot(slot + 1).set(grid.get(slot).copy());
            var preview = menu.getSlot(0).getItem().copy();
            for (int slot = 0; slot < 9; slot++) {
                require(ItemStack.matches(grid.get(slot), menu.getSlot(slot + 1).getItem()), "actual legal preview debited");
            }
            if (preview.isEmpty()) {
                menu.clicked(0, 0, ClickType.PICKUP, actor);
                require(menu.getCarried().isEmpty(), "absent preview unexpectedly provided output");
                for (int slot = 0; slot < 9; slot++) {
                    require(ItemStack.matches(grid.get(slot), menu.getSlot(slot + 1).getItem()), "absent source debited " + slot);
                }
                issues.add(label + " ABSENT_NO_DEBIT");
                System.out.println(MARKER + " " + label + " preview=EMPTY actualTake=EMPTY unchangedSlots=9 result=ABSENT_NO_DEBIT");
                reset(menu);
                return Outcome.ABSENT_NO_DEBIT;
            }
            if (ItemStack.matches(preview, expected)) {
                require(!take(actor, menu, path, grid, costs).isEmpty(), "source payment absent");
                System.out.println(MARKER + " " + label + " actualTake=1 paidParts=" + (9 - costs.size())
                    + " toolWear=" + costs + " repeatFreeTake=false result=PAID");
                return Outcome.PAID;
            }
            var other = BuiltInRegistries.ITEM.getKey(preview.getItem());
            issues.add(label + " unexpected preview " + other);
            System.out.println(MARKER + " " + label + " preview=" + other + " unchangedSlots=9 result=UNEXPECTED_PREVIEW_NOT_TAKEN");
            reset(menu);
            return Outcome.UNEXPECTED_PREVIEW_NOT_TAKEN;
        } catch (GameTestAssertException failure) {
            issues.add(label + " observation: " + failure.getMessage());
            reset(menu);
            return Outcome.FAILED;
        }
    }

    private static String motorPath(int id) { return "standalone_multi_item_technological_" + id; }

    private static ItemStack registered(String path) {
        var id = ResourceLocation.parse("gt6modern:" + path);
        var item = BuiltInRegistries.ITEM.get(id);
        require(item != Items.AIR && BuiltInRegistries.ITEM.getKey(item).equals(id), "actual registered item absent " + id);
        return new ItemStack(item);
    }

    private static void reset(CraftingMenu menu) {
        menu.setCarried(ItemStack.EMPTY);
        for (int slot = 0; slot < 9; slot++) menu.getSlot(slot + 1).set(ItemStack.EMPTY);
    }
}
