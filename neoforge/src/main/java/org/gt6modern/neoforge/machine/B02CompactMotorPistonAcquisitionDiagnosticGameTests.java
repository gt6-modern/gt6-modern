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
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Actual workbench source acquisition of compact components, not machine energy converters. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02CompactMotorPistonAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B02_COMPACT_MOTOR_PISTON_ACQUISITION";
    private static final List<String> TIERS = List.of("steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium");

    private record Motor(int id, String material, String magnetic, int firstCable, int lastCable, List<Integer> wires) {}
    private record Wrong(int slot, ItemStack replacement, String reason) {}
    private enum Outcome { PAID, ABSENT_NO_DEBIT, UNEXPECTED_PREVIEW_NOT_TAKEN, FAILED }

    @GameTest(template = TEMPLATE, timeoutTicks = 360)
    public void compactMotorPistonTiersRequireSourceWorkbenchPayment(GameTestHelper helper) {
        var actor = player(helper);
        var menu = bench(helper, actor);
        require(!actor.getAbilities().instabuild, "actual survival workbench absent");
        var issues = new ArrayList<String>();
        int controls = 0, paid = 0, absent = 0, unexpected = 0, negative = 0, legal = 0;

        var iv = new Motor(12005, TIERS.get(4), "neodymium_magnetic", 29266, 29266, repeated(28404));
        if (observe(actor, menu, techPath(iv.id()), motorGrid(iv), Map.of(), "CONTROL IV " + label(iv), issues) == Outcome.PAID) controls++;
        var rod = form("bronze", "stick_long");
        var gear = form("bronze", "gear_gt");
        var loom = List.of(rod, tool(actor, "iron_hardhammer"), rod, gear, form("bronze", "casing_machine"),
            gear, rod, tool(actor, "iron_wrench"), rod);
        if (observe(actor, menu, "machine/basic_processing/20211", loom, Map.of(1, 400, 7, 800),
            "CONTROL bronze loom id=20211", issues) == Outcome.PAID) controls++;

        for (int tier = 0; tier < 4; tier++) {
            var variants = motors(tier);
            var canonical = variants.getFirst();
            for (var wrong : motorWrongs(canonical, tier)) {
                if (observeWrong(actor, menu, canonical.id(), motorGrid(canonical), wrong, issues)) negative++;
            }
            for (var variant : variants) {
                legal++;
                switch (observe(actor, menu, techPath(variant.id()), motorGrid(variant), Map.of(), label(variant), issues)) {
                    case PAID -> paid++;
                    case ABSENT_NO_DEBIT -> absent++;
                    case UNEXPECTED_PREVIEW_NOT_TAKEN -> unexpected++;
                    case FAILED -> { }
                }
            }
        }

        for (int tier = 0; tier < TIERS.size(); tier++) {
            int id = 12061 + tier;
            var grid = pistonGrid(actor, tier);
            for (var wrong : pistonWrongs(actor, tier)) {
                if (observeWrong(actor, menu, id, grid, wrong, issues)) negative++;
            }
            legal++;
            switch (observe(actor, menu, techPath(id), grid, Map.of(3, 400),
                "id=" + id + " family=Piston material=" + TIERS.get(tier) + " suppliedMotor=" + (12001 + tier), issues)) {
                case PAID -> paid++;
                case ABSENT_NO_DEBIT -> absent++;
                case UNEXPECTED_PREVIEW_NOT_TAKEN -> unexpected++;
                case FAILED -> { }
            }
        }

        actor.closeContainer();
        System.out.println(MARKER + "_SUMMARY representativeLegal=" + legal + " controlsPaid=" + controls
            + " targetPaid=" + paid + " absentNoDebit=" + absent + " unexpectedPreview=" + unexpected
            + " negativeNoDebit=" + negative + " issues=" + issues);
        require(legal == 13 && controls == 2 && paid == 13 && negative == 54 && issues.isEmpty(),
            "actual compact component acquisition discrepancies: " + issues);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 360)
    public void compactMotorTier1FeedsActualPiston(GameTestHelper helper) {
        earnedChain(helper, 0);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 360)
    public void compactMotorTier2FeedsActualPiston(GameTestHelper helper) {
        earnedChain(helper, 1);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 360)
    public void compactMotorTier3FeedsActualPiston(GameTestHelper helper) {
        earnedChain(helper, 2);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 360)
    public void compactMotorTier4FeedsActualPiston(GameTestHelper helper) {
        earnedChain(helper, 3);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 360)
    public void compactMotorTier5FeedsActualPiston(GameTestHelper helper) {
        earnedChain(helper, 4);
    }

    private static void earnedChain(GameTestHelper helper, int tier) {
        var actor = player(helper);
        var menu = bench(helper, actor);
        require(!actor.getAbilities().instabuild, "actual survival workbench absent");
        var motor = tier == 4
            ? new Motor(12005, TIERS.get(4), "neodymium_magnetic", 29266, 29266, repeated(28404))
            : motors(tier).getFirst();
        var paid = take(actor, menu, techPath(motor.id()), motorGrid(motor), Map.of());
        require(ItemStack.matches(paid, registered(techPath(motor.id()))) && menu.getCarried().isEmpty(),
            "actual paid compact motor absent");
        var grid = pistonGrid(actor, tier);
        int motorSlot = 7;
        for (int slot = 0; slot < 9; slot++) {
            require(menu.getSlot(slot + 1).getItem().isEmpty(), "previous workbench inputs left behind");
            if (slot != motorSlot) menu.getSlot(slot + 1).set(grid.get(slot).copy());
        }
        // Do not populate M from the supplied test grid: use the actual earned cursor stack.
        require(menu.getSlot(motorSlot + 1).getItem().isEmpty(), "compact motor slot already populated");
        menu.setCarried(paid);
        menu.clicked(motorSlot + 1, 0, ClickType.PICKUP, actor);
        require(menu.getCarried().isEmpty() && ItemStack.matches(menu.getSlot(motorSlot + 1).getItem(),
            registered(techPath(motor.id()))), "actual paid compact motor cursor transfer failed");
        var expected = registered(techPath(12061 + tier));
        require(ItemStack.matches(expected, menu.getSlot(0).getItem()), "exact earned motor piston source preview absent");
        for (int slot = 0; slot < 9; slot++) {
            require(ItemStack.matches(grid.get(slot), menu.getSlot(slot + 1).getItem()), "piston preview altered paid input");
        }
        var screwdriverBefore = ToolItemStateAdapter.read(menu.getSlot(4).getItem()).orElseThrow();
        menu.clicked(0, 0, ClickType.PICKUP, actor);
        var piston = menu.getCarried().copy();
        require(ItemStack.matches(expected, piston), "actual paid piston differs from source identity");
        menu.setCarried(ItemStack.EMPTY);
        for (int slot = 0; slot < 9; slot++) {
            var remain = menu.getSlot(slot + 1).getItem();
            if (slot == 3) {
                require(remain.is(grid.get(slot).getItem()) && remain.getCount() == 1
                    && ToolItemStateAdapter.read(remain).orElseThrow().equals(screwdriverBefore.use(400, true).orElseThrow()),
                    "actual piston screwdriver400 remainder incorrect");
            } else require(remain.isEmpty(), "actual piston did not consume physical input slot " + slot);
        }
        menu.clicked(0, 0, ClickType.PICKUP, actor);
        require(menu.getCarried().isEmpty() && menu.getSlot(0).getItem().isEmpty(), "repeated free piston payout");
        require(actor.getInventory().add(piston), "actual paid piston could not be retained");
        require(actor.getInventory().countItem(expected.getItem()) == 1, "actual paid piston inventory count changed");
        System.out.println(MARKER + "_CHAIN tier=" + (tier + 1) + " paidMotor=" + motor.id()
            + " motorParts=9 motorTransferredViaCursor=true earnedMotorConsumed=true piston=" + (12061 + tier)
            + " otherPistonParts=7 screwdriverWear=400 actualPayout=1 duplicate=0 PASS");
        actor.closeContainer();
        helper.succeed();
    }

    private static List<Motor> motors(int tier) {
        return switch (tier) {
            case 0 -> List.of(
                new Motor(12001, TIERS.get(0), "iron_magnetic", 28066, 28066, repeated(28350)),
                new Motor(12001, TIERS.get(0), "steel_magnetic", 28066, 28066, repeated(28350)),
                new Motor(12001, TIERS.get(0), "iron_magnetic", 28066, 28066, List.of(28350, 28400, 28350, 28400)));
            case 1 -> List.of(
                new Motor(12002, TIERS.get(1), "steel_magnetic", 28366, 28366, repeated(28351)),
                new Motor(12002, TIERS.get(1), "steel_magnetic", 28366, 28416, List.of(28351, 28401, 28351, 28401)));
            case 2 -> List.of(
                new Motor(12003, TIERS.get(2), "steel_magnetic", 28716, 28716, repeated(28352)),
                new Motor(12003, TIERS.get(2), "steel_magnetic", 28716, 28716, List.of(28352, 28402, 28352, 28402)));
            case 3 -> List.of(new Motor(12004, TIERS.get(3), "neodymium_magnetic", 29016, 29016, repeated(28403)));
            default -> throw new IllegalArgumentException("unsupported diagnostic tier " + tier);
        };
    }

    private static List<Integer> repeated(int wire) { return List.of(wire, wire, wire, wire); }

    private static String label(Motor motor) {
        return "id=" + motor.id() + " family=Motor material=" + motor.material() + " magnetic=" + motor.magnetic()
            + " cables=" + motor.firstCable() + "/" + motor.lastCable() + " wires=" + motor.wires();
    }

    private static List<ItemStack> motorGrid(Motor motor) {
        return List.of(cable(motor.firstCable()), wire(motor.wires().get(0)), form(motor.material(), "stick"),
            wire(motor.wires().get(1)), form(motor.magnetic(), "stick"), wire(motor.wires().get(2)),
            form(motor.material(), "plate_curved"), wire(motor.wires().get(3)), cable(motor.lastCable()));
    }

    private static List<Wrong> motorWrongs(Motor motor, int tier) {
        var ordinary = List.of("iron", "steel", "steel", "neodymium").get(tier);
        var wrongMagnetic = List.of("neodymium_magnetic", "iron_magnetic", "iron_magnetic", "steel_magnetic").get(tier);
        int bareCable = List.of(28050, 28350, 28700, 29000).get(tier);
        int wrongWire = List.of(28351, 28350, 28351, 28402).get(tier);
        return List.of(new Wrong(4, form(ordinary, "stick"), "nonmagnetic-rod"),
            new Wrong(4, form(wrongMagnetic, "stick"), "wrong-magnetic-family"),
            new Wrong(0, wire(bareCable), "uninsulated-cable"),
            new Wrong(1, wire(wrongWire), "wrong-wire-width"),
            new Wrong(6, form(motor.material(), "plate"), "wrong-curved-plate-form"),
            new Wrong(2, form("bronze", "stick"), "wrong-rod-material"));
    }

    private static List<ItemStack> pistonGrid(ServerPlayer actor, int tier) {
        String material = TIERS.get(tier);
        var screw = form(material, "screw");
        var plate = form(material, "plate");
        var rod = form(material, "stick");
        return List.of(screw, plate, plate, tool(actor, "iron_screwdriver"), rod, rod, screw,
            registered(techPath(12001 + tier)), form(material, "gear_gt_small"));
    }

    private static List<Wrong> pistonWrongs(ServerPlayer actor, int tier) {
        String material = TIERS.get(tier);
        return List.of(new Wrong(7, registered(techPath(tier == 0 ? 12002 : 12001)), "wrong-compact-motor-tier"),
            new Wrong(1, form(material, "plate_double"), "wrong-plate-thickness"),
            new Wrong(0, form(material, "bolt"), "wrong-screw-form"),
            new Wrong(4, form(material, "stick_long"), "wrong-rod-form"),
            new Wrong(8, form(material, "gear_gt"), "wrong-small-gear-form"),
            new Wrong(3, tool(actor, "iron_hardhammer"), "wrong-screwdriver"));
    }

    private static boolean observeWrong(ServerPlayer actor, CraftingMenu menu, int id, List<ItemStack> grid,
                                        Wrong wrong, List<String> issues) {
        require(grid.stream().allMatch(s -> !s.isEmpty() && s.getCount() == 1), "registered source grid absent " + id);
        require(!wrong.replacement().isEmpty() && wrong.replacement().getCount() == 1
            && !ItemStack.matches(grid.get(wrong.slot()), wrong.replacement()), "invalid physical negative fixture " + wrong.reason());
        try {
            reject(actor, menu, grid, wrong.slot(), wrong.replacement(), id);
            System.out.println(MARKER + "_NEGATIVE id=" + id + " reason=" + wrong.reason() + " noPreviewNoDebit=true unchangedSlots=9");
            return true;
        } catch (GameTestAssertException failure) {
            issues.add("id=" + id + " " + wrong.reason() + ": " + failure.getMessage());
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
                reject(actor, menu, grid, 0, grid.getFirst(), Integer.parseInt(path.substring(Math.max(path.lastIndexOf('_'), path.lastIndexOf('/')) + 1)));
                issues.add(label + " ABSENT_NO_DEBIT");
                System.out.println(MARKER + " " + label + " preview=EMPTY actualTake=EMPTY unchangedSlots=9 result=ABSENT_NO_DEBIT");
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

    private static String techPath(int id) { return "standalone_multi_item_technological_" + id; }
    private static ItemStack cable(int id) { return registered("transport/electric_cable/" + id); }
    private static ItemStack wire(int id) { return registered("transport/electric_wire/" + id); }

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
