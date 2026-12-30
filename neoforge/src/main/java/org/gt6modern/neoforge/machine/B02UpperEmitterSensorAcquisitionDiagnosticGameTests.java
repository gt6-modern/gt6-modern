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

/** Actual eight compact Emitter/Sensor source grids; physical inputs supplied, not earned upstream. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02UpperEmitterSensorAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B02_UPPER_EMITTER_SENSOR_ACQUISITION";
    private static final List<String> TIERS = List.of("steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium");
    private static final Map<Integer, Integer> TOOL_COSTS = Map.of();
    private static final int[] BARE_SINGLE = {28050,28350,28700,29000,29250};
    private static final int[] BARE_QUAD = {28053,28353,28703,29003,29253};
    private static final int[] INSULATED_SINGLE = {28066,28366,28716,29016,29266};
    private record Wrong(int slot, ItemStack replacement, String reason) {}
    private enum Outcome { PAID, ABSENT_NO_DEBIT, UNEXPECTED_PREVIEW_NOT_TAKEN, FAILED }

    @GameTest(template = TEMPLATE, timeoutTicks = 480)
    public void upperEightCompactEmitterSensorRequireSourceWorkbenchPayment(GameTestHelper helper) {
        var actor = player(helper);
        var menu = bench(helper, actor);
        require(!actor.getAbilities().instabuild, "actual survival workbench absent");
        var issues = new ArrayList<String>();
        int controls = 0, paid = 0, absent = 0, unexpected = 0, negatives = 0, legal = 0;
        if (observe(actor, menu, techPath(12121), emitterGrid(0), TOOL_COSTS,
            "CONTROL LV compact Emitter12121", issues, 9) == Outcome.PAID) controls++;
        if (observe(actor, menu, techPath(12141), sensorGrid(0), TOOL_COSTS,
            "CONTROL LV compact Sensor12141", issues, 7) == Outcome.PAID) controls++;
        for (int tier = 1; tier < TIERS.size(); tier++) {
            for (boolean emitter : new boolean[]{true,false}) {
                int id = (emitter ? 12121 : 12141) + tier;
                int occupied = emitter ? 9 : 7;
                var grid = emitter ? emitterGrid(tier) : sensorGrid(tier);
                for (var wrong : emitter ? emitterWrongs(tier) : sensorWrongs(tier)) {
                    if (observeWrong(actor, menu, id, grid, wrong, issues, occupied)) negatives++;
                }
                legal++;
                switch (observe(actor, menu, techPath(id), grid, TOOL_COSTS,
                    "id=" + id + " material=" + TIERS.get(tier) + " source=" + (emitter ? "SPC/WQP/CWS" : "P_Q/PS_/CPP")
                        + " bareWire=" + (emitter ? BARE_QUAD[tier] : BARE_SINGLE[tier])
                        + " insulatedCable=" + (emitter ? INSULATED_SINGLE[tier] : "NONE")
                        + " circuit=" + (30301+tier) + " phase=" + BuiltInRegistries.ITEM.getKey(phaseGem(tier).getItem())
                        + " inputsSupplied=true noTools=true upstreamEarned=false", issues, occupied)) {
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
            + " suppliedRawInputs=true upstreamEarned=false issues=" + issues);
        require(legal == 8 && controls == 2 && paid == 8 && negatives == 80 && issues.isEmpty(),
            "actual upper compact Emitter/Sensor source acquisition discrepancy; see aggregate console receipt");
        helper.succeed();
    }

    private static List<ItemStack> emitterGrid(int tier) {
        var plate = form(TIERS.get(tier), "plate_curved");
        var wire = bareQuad(tier);
        var cable = insulated(tier);
        var circuit = registered(techPath(30301+tier));
        return List.of(wire,plate,circuit,cable,phaseGem(tier),plate,circuit,cable,wire);
    }

    private static List<ItemStack> sensorGrid(int tier) {
        var plate = form(TIERS.get(tier), "plate_curved");
        return List.of(plate,ItemStack.EMPTY,phaseGem(tier),plate,bareSingle(tier),ItemStack.EMPTY,
            registered(techPath(30301+tier)),plate,plate);
    }

    private static List<Wrong> emitterWrongs(int tier) {
        return List.of(new Wrong(0,bareSingle(tier),"first-wrong-quad-width"),
            new Wrong(8,bareSingle(tier),"second-wrong-quad-width"),
            new Wrong(0,bareQuad(tier-1),"wrong-quad-tier"),
            new Wrong(3,bareSingle(tier),"first-uninsulated-cable"),
            new Wrong(7,bareSingle(tier),"second-uninsulated-cable"),
            new Wrong(3,insulated(tier-1),"wrong-insulated-tier"),
            new Wrong(1,form(TIERS.get(tier),"plate"),"wrong-flat-plate"),
            new Wrong(5,form(TIERS.get(tier-1),"plate_curved"),"wrong-curved-plate-material"),
            new Wrong(2,registered(techPath(30300+tier)),"lower-first-circuit"),
            new Wrong(6,registered(techPath(30300+tier)),"lower-second-circuit"),
            new Wrong(4,new ItemStack(Items.DIAMOND),"wrong-phase-gem"));
    }

    private static List<Wrong> sensorWrongs(int tier) {
        return List.of(new Wrong(1,form(TIERS.get(tier),"plate_curved"),"first-required-empty-slot"),
            new Wrong(5,form(TIERS.get(tier),"plate_curved"),"second-required-empty-slot"),
            new Wrong(4,bareQuad(tier),"wrong-single-width"),
            new Wrong(4,insulated(tier),"wrong-insulation"),
            new Wrong(4,bareSingle(tier-1),"wrong-single-tier"),
            new Wrong(0,form(TIERS.get(tier),"plate"),"wrong-flat-plate"),
            new Wrong(8,form(TIERS.get(tier-1),"plate_curved"),"wrong-curved-plate-material"),
            new Wrong(6,registered(techPath(30300+tier)),"lower-circuit"),
            new Wrong(2,new ItemStack(Items.DIAMOND),"wrong-phase-gem"));
    }

    private static ItemStack phaseGem(int tier) {
        return new ItemStack(switch(tier) {
            case 0,1 -> Items.QUARTZ;
            case 2 -> Items.EMERALD;
            case 3 -> Items.ENDER_PEARL;
            case 4 -> Items.ENDER_EYE;
            default -> throw new IllegalArgumentException("unsupported diagnostic tier " + tier);
        });
    }

    private static ItemStack bareSingle(int tier) { return registered("transport/electric_wire/" + BARE_SINGLE[tier]); }
    private static ItemStack bareQuad(int tier) { return registered("transport/electric_wire/" + BARE_QUAD[tier]); }
    private static ItemStack insulated(int tier) { return registered("transport/electric_cable/" + INSULATED_SINGLE[tier]); }

    private static boolean observeWrong(ServerPlayer actor, CraftingMenu menu, int id, List<ItemStack> grid,
                                        Wrong wrong, List<String> issues, int occupied) {
        require(grid.size() == 9 && grid.stream().filter(s -> !s.isEmpty()).count() == occupied
            && grid.stream().allMatch(s -> s.isEmpty() || s.getCount() == 1), "registered Emitter/Sensor grid absent " + id);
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
                                   Map<Integer, Integer> costs, String label, List<String> issues, int expectedOccupied) {
        long occupied = grid.stream().filter(s -> !s.isEmpty()).count();
        require(grid.size() == 9 && occupied == expectedOccupied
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
