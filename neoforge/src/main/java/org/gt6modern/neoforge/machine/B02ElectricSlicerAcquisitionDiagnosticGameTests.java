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

/** Actual source workbench acquisition with supplied registered Piston, Conveyor and circuit inputs. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02ElectricSlicerAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B02_ELECTRIC_SLICER_ACQUISITION";
    private static final List<String> TIERS = List.of("steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium");
    private static final Map<Integer, Integer> TOOL_COSTS = Map.of(2, 800);
    private record Wrong(int slot, ItemStack replacement, String reason) {}
    private enum Outcome { PAID, ABSENT_NO_DEBIT, UNEXPECTED_PREVIEW_NOT_TAKEN, FAILED }

    @GameTest(template = TEMPLATE, timeoutTicks = 360)
    public void fiveElectricSlicerTiersRequireSourceWorkbenchPayment(GameTestHelper helper) {
        var actor = player(helper);
        var menu = bench(helper, actor);
        require(!actor.getAbilities().instabuild, "actual survival workbench absent");
        var issues = new ArrayList<String>();
        int controls = 0, paid = 0, absent = 0, unexpected = 0, negatives = 0, legal = 0;
        var stainlessPlate = form("stainless_steel", "plate");
        var mixerGrid = List.of(stainlessPlate, form("steel_galvanized", "casing_machine"), stainlessPlate,
            stainlessPlate, form("stainless_steel", "rotor"), stainlessPlate,
            tool(actor, "iron_hardhammer"), registered(techPath(12001)), tool(actor, "iron_wrench"));
        if (observe(actor, menu, "machine/basic_processing/20351", mixerGrid, Map.of(6,400,8,800),
            "CONTROL LV Electric Mixer20351", issues) == Outcome.PAID) controls++;
        var screw = form("titanium", "screw");
        var plate = form("titanium", "plate");
        var rod = form("titanium", "stick");
        var ivGrid = List.of(screw, plate, plate, tool(actor, "iron_screwdriver"), rod, rod, screw,
            registered(techPath(12005)), form("titanium", "gear_gt_small"));
        if (observe(actor, menu, techPath(12065), ivGrid, Map.of(3,400), "CONTROL IV compact Piston12065", issues)
            == Outcome.PAID) controls++;

        for (int tier = 0; tier < TIERS.size(); tier++) {
            int id = 20381 + tier;
            var canonical = slicerGrid(actor, tier, 30301 + tier);
            for (var wrong : wrongs(actor, tier)) {
                if (observeWrong(actor, menu, id, canonical, wrong, issues)) negatives++;
            }
            for (int circuit = 30301 + tier; circuit <= 30306; circuit++) {
                legal++;
                var grid = slicerGrid(actor, tier, circuit);
                switch (observe(actor, menu, "machine/basic_processing/" + id, grid, TOOL_COSTS,
                    "id=" + id + " material=" + TIERS.get(tier) + " circuit=" + circuit
                    + " suppliedCompactPiston=" + (12061 + tier) + " suppliedCompactConveyor=" + (12041 + tier), issues)) {
                    case PAID -> paid++;
                    case ABSENT_NO_DEBIT -> absent++;
                    case UNEXPECTED_PREVIEW_NOT_TAKEN -> unexpected++;
                    case FAILED -> { }
                }
            }
        }
        actor.closeContainer();
        System.out.println(MARKER + "_SUMMARY legal=" + legal + " controlsPaid=" + controls + " targetPaid=" + paid
            + " absentNoDebit=" + absent + " unexpectedPreview=" + unexpected + " negativeNoDebit=" + negatives
            + " issues=" + issues);
        require(legal == 20 && controls == 2 && paid == 20 && negatives == 55 && issues.isEmpty(),
            "actual Electric Slicer acquisition discrepancies: " + issues);
        helper.succeed();
    }

    private static List<ItemStack> slicerGrid(ServerPlayer actor, int tier, int circuit) {
        String material = TIERS.get(tier);
        return List.of(registered(techPath(12061 + tier)), form(material, "stick"), tool(actor, "iron_wrench"),
            registered(techPath(12041 + tier)), form(material, "casing_machine"), registered(techPath(circuit)),
            ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
    }

    private static List<Wrong> wrongs(ServerPlayer actor, int tier) {
        String material = TIERS.get(tier);
        var adjacentPiston = registered(techPath(tier == 0 ? 12062 : 12060 + tier));
        var adjacentConveyor = registered(techPath(tier == 0 ? 12042 : 12040 + tier));
        var lowerCircuit = registered(techPath(tier == 0 ? 30201 : 30300 + tier));
        return List.of(new Wrong(0, adjacentPiston, "wrong-compact-piston-tier"),
            new Wrong(0, registered(techPath(12001 + tier)), "compact-motor-not-piston"),
            new Wrong(1, form("bronze", "stick"), "wrong-rod-material"),
            new Wrong(1, form(material, "stick_long"), "wrong-rod-form"),
            new Wrong(2, tool(actor, "iron_hardhammer"), "wrong-wrench"),
            new Wrong(3, adjacentConveyor, "wrong-compact-conveyor-tier"),
            new Wrong(3, registered(techPath(12021 + tier)), "compact-pump-not-conveyor"),
            new Wrong(4, form("bronze", "casing_machine"), "wrong-casing-material"),
            new Wrong(4, form(material, "casing_machine_double"), "wrong-casing-thickness"),
            new Wrong(5, lowerCircuit, "lower-circuit-or-noncircuit-board"),
            new Wrong(6, form("bronze", "stick"), "extra-physical-bottom-input"));
    }

    private static boolean observeWrong(ServerPlayer actor, CraftingMenu menu, int id, List<ItemStack> grid,
                                        Wrong wrong, List<String> issues) {
        require(grid.size() == 9 && grid.stream().filter(s -> !s.isEmpty()).count() == 6
            && grid.stream().allMatch(s -> s.isEmpty() || s.getCount() == 1), "registered Slicer grid absent " + id);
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
        long occupied = grid.stream().filter(s -> !s.isEmpty()).count();
        require(grid.size() == 9 && occupied == (label.startsWith("CONTROL ") ? 9 : 6)
            && grid.stream().allMatch(s -> s.isEmpty() || s.getCount() == 1),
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
                System.out.println(MARKER + " " + label + " actualTake=1 paidParts=" + (occupied - costs.size())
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

    private static String techPath(int id) { return "standalone_multi_item_technological_" + id; }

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
