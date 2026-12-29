// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Actual source workbench acquisition with supplied registered compact Pistons. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02ElectricSifterAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B02_ELECTRIC_SIFTER_ACQUISITION";
    private static final List<String> TIERS = List.of("steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium");
    private static final Map<Integer, Integer> TOOL_COSTS = Map.of(1, 400, 7, 800);
    private record Wrong(int slot, ItemStack replacement, String reason) {}
    private enum Outcome { PAID, ABSENT_NO_DEBIT, UNEXPECTED_PREVIEW_NOT_TAKEN, FAILED }

    @GameTest(template = TEMPLATE, timeoutTicks = 360)
    public void fiveElectricSifterTiersRequireSourceWorkbenchPayment(GameTestHelper helper) {
        var actor = player(helper);
        var menu = bench(helper, actor);
        require(!actor.getAbilities().instabuild, "actual survival workbench absent");
        var issues = new ArrayList<String>();
        int controls = 0, paid = 0, absent = 0, unexpected = 0, negatives = 0, legal = 0;
        var bronzeWire = form("bronze", "wire_fine");
        var bronzeRod = form("bronze", "stick");
        var spring = form("bronze", "spring");
        var bronzeGrid = List.of(bronzeWire, tool(actor, "iron_wirecutter"), bronzeWire, bronzeRod,
            form("bronze", "casing_machine_double"), bronzeRod, spring, tool(actor, "iron_wrench"), spring);
        if (observe(actor, menu, "machine/basic_processing/20051", bronzeGrid, TOOL_COSTS,
            "CONTROL Bronze Sifter20051", issues) == Outcome.PAID) controls++;
        var screw = form("titanium", "screw");
        var plate = form("titanium", "plate");
        var rod = form("titanium", "stick");
        var ivGrid = List.of(screw, plate, plate, tool(actor, "iron_screwdriver"), rod, rod, screw,
            registered(techPath(12005)), form("titanium", "gear_gt_small"));
        if (observe(actor, menu, techPath(12065), ivGrid, Map.of(3, 400), "CONTROL IV compact Piston12065", issues)
            == Outcome.PAID) controls++;

        for (int tier = 0; tier < TIERS.size(); tier++) {
            int id = 20371 + tier;
            var grid = sifterGrid(actor, tier);
            for (var wrong : wrongs(actor, tier)) {
                if (observeWrong(actor, menu, id, grid, wrong, issues)) negatives++;
            }
            legal++;
            switch (observe(actor, menu, "machine/basic_processing/" + id, grid, TOOL_COSTS,
                "id=" + id + " material=" + TIERS.get(tier) + " suppliedCompactPistons=2x" + (12061 + tier), issues)) {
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
        require(legal == 5 && controls == 2 && paid == 5 && negatives == 60 && issues.isEmpty(),
            "actual Electric Sifter acquisition discrepancies: " + issues);
        helper.succeed();
    }


    @GameTest(template = TEMPLATE, timeoutTicks = 4000)
    public void earnedGalvanizedSteelElectricSifterPaysActualCopperDust(GameTestHelper helper) {
        earned(helper, 0, 32);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 4000)
    public void earnedAluminiumElectricSifterPaysActualCopperDust(GameTestHelper helper) {
        earned(helper, 1, 128);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 4000)
    public void earnedStainlessSteelElectricSifterPaysActualCopperDust(GameTestHelper helper) {
        earned(helper, 2, 512);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 4000)
    public void earnedChromiumElectricSifterPaysActualCopperDust(GameTestHelper helper) {
        earned(helper, 3, 2048);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 4000)
    public void earnedTitaniumElectricSifterPaysActualCopperDust(GameTestHelper helper) {
        earned(helper, 4, 8192);
    }

    private static void earned(GameTestHelper helper, int tier, int nominal) {
        var actor = player(helper);
        var menu = bench(helper, actor);
        require(!actor.getAbilities().instabuild, "actual survival workbench absent");
        String material = TIERS.get(tier);
        int pistonId = 12061 + tier, id = 20371 + tier;

        // Both Piston stacks must be separate, actual paid results of independently earned Motor chains.
        var first = earnPiston(actor, menu, tier);
        var second = earnPiston(actor, menu, tier);
        var expectedPiston = registered(techPath(pistonId));
        require(first != second && ItemStack.matches(first, expectedPiston)
            && ItemStack.matches(second, expectedPiston), "two independently paid tier Pistons missing");

        var wire = form(material, "wire_fine");
        var rod = form(material, "stick");
        var grid = List.of(wire, tool(actor, "iron_wirecutter"), wire, rod,
            form(material, "casing_machine_double"), rod, ItemStack.EMPTY, tool(actor, "iron_wrench"), ItemStack.EMPTY);
        var sifter = earnWithComponents(actor, menu, "machine/basic_processing/" + id, grid,
            Map.of(6, first, 8, second), TOOL_COSTS);
        actor.closeContainer();

        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(3, 1, 3));
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/basic_processing/" + id)).get();
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2, 0, 0));
        actor.setItemInHand(InteractionHand.MAIN_HAND, sifter);
        var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
        require(sifter.getItem() instanceof BlockItem item
            && item.place(new BlockPlaceContext(actor, InteractionHand.MAIN_HAND, sifter, hit)).consumesAction()
            && sifter.isEmpty() && actor.getMainHandItem().isEmpty() && level.getBlockState(pos).is(block),
            "actual earned Sifter placement did not spend workbench payout");
        System.out.println(MARKER + "_CHAIN id=" + id + " motors=2x" + (12001 + tier)
            + " paidMotorParts=18 earnedMotorTransfers=2 earnedMotorsConsumed=2"
            + " pistons=2x" + pistonId + " otherPistonParts=14 screwdriverWear=800"
            + " earnedPistonTransfers=2 earnedPistonsConsumed=2 otherSifterParts=5"
            + " wirecutterWear=400 wrenchWear=800 payout=1 placedSpent=1 duplicate=0 PASS");
        B02ElectricSifterPaidRuntimeDiagnosticGameTests.verifyPlaced(helper, id, nominal, actor, pos);
    }

    private static ItemStack earnPiston(ServerPlayer actor, CraftingMenu menu, int tier) {
        String material = TIERS.get(tier);
        int motorId = 12001 + tier, pistonId = 12061 + tier;
        var rod = form(material, "stick");
        var curved = form(material, "plate_curved");
        var cable = registered("transport/electric_cable/" + List.of(28066, 28366, 28716, 29016, 29266).get(tier));
        var wire = registered("transport/electric_wire/" + List.of(28350, 28351, 28352, 28403, 28404).get(tier));
        var magnet = form(List.of("iron_magnetic", "steel_magnetic", "steel_magnetic", "neodymium_magnetic",
            "neodymium_magnetic").get(tier), "stick");
        var motor = take(actor, menu, techPath(motorId),
            List.of(cable, wire, rod, wire, magnet, wire, curved, wire, cable), Map.of());
        require(ItemStack.matches(motor, registered(techPath(motorId))) && menu.getCarried().isEmpty(),
            "actual paid compact Motor missing");

        var screw = form(material, "screw");
        var plate = form(material, "plate");
        var grid = List.of(screw, plate, plate, tool(actor, "iron_screwdriver"), rod, rod, screw,
            ItemStack.EMPTY, form(material, "gear_gt_small"));
        var piston = earnWithComponents(actor, menu, techPath(pistonId), grid, Map.of(7, motor), Map.of(3, 400));
        System.out.println(MARKER + "_PISTON motor=" + motorId + " motorParts=9"
            + " earnedMotorCursorTransfer=true consumedMotor=true piston=" + pistonId
            + " otherPistonParts=7 screwdriverWear=400 actualPayout=1 duplicate=0 PASS");
        return piston;
    }

    /** Fill earned slots solely by live cursor transfers; snapshots below are comparisons, never input copies. */
    private static ItemStack earnWithComponents(ServerPlayer actor, CraftingMenu menu, String path,
                                                List<ItemStack> grid, Map<Integer, ItemStack> earned,
                                                Map<Integer, Integer> costs) {
        require(grid.size() == 9 && !earned.isEmpty() && menu.getCarried().isEmpty(), "invalid earned grid");
        var expectedInputs = new ArrayList<ItemStack>();
        for (int slot = 0; slot < 9; slot++) {
            require(menu.getSlot(slot + 1).getItem().isEmpty(), "previous paid input remained");
            if (earned.containsKey(slot)) {
                var part = earned.get(slot);
                require(grid.get(slot).isEmpty() && !part.isEmpty() && part.getCount() == 1 && !costs.containsKey(slot),
                    "earned slot had supplied or missing component");
                expectedInputs.add(part.copy());
            } else {
                var part = grid.get(slot);
                require(!part.isEmpty() && part.getCount() == 1, "registered fixture component missing");
                expectedInputs.add(part.copy());
                menu.getSlot(slot + 1).set(part.copy());
            }
        }
        for (int slot : earned.keySet().stream().sorted().toList()) {
            require(menu.getSlot(slot + 1).getItem().isEmpty() && menu.getCarried().isEmpty(),
                "earned slot/cursor previously populated");
            menu.setCarried(earned.get(slot));
            menu.clicked(slot + 1, 0, ClickType.PICKUP, actor);
            require(menu.getCarried().isEmpty() && ItemStack.matches(menu.getSlot(slot + 1).getItem(), expectedInputs.get(slot)),
                "actual earned compact component cursor transfer failed at " + slot);
        }
        var expected = registered(path);
        require(ItemStack.matches(expected, menu.getSlot(0).getItem()), "earned source preview missing " + path);
        for (int slot = 0; slot < 9; slot++) {
            require(ItemStack.matches(expectedInputs.get(slot), menu.getSlot(slot + 1).getItem()),
                "actual earned preview altered input " + slot);
        }
        var toolBefore = new HashMap<Integer, ToolItemState>();
        for (int slot : costs.keySet()) {
            toolBefore.put(slot, ToolItemStateAdapter.read(menu.getSlot(slot + 1).getItem()).orElseThrow());
        }
        menu.clicked(0, 0, ClickType.PICKUP, actor);
        var result = menu.getCarried();
        require(ItemStack.matches(expected, result), "actual earned paid output mismatch " + path);
        menu.setCarried(ItemStack.EMPTY);
        for (int slot = 0; slot < 9; slot++) {
            var remain = menu.getSlot(slot + 1).getItem();
            if (costs.containsKey(slot)) {
                require(remain.is(expectedInputs.get(slot).getItem()) && remain.getCount() == 1
                    && ToolItemStateAdapter.read(remain).orElseThrow().equals(toolBefore.get(slot).use(costs.get(slot), true).orElseThrow()),
                    "actual earned physical tool remainder incorrect at " + slot);
            } else require(remain.isEmpty(), "actual earned source component not consumed at " + slot);
        }
        menu.clicked(0, 0, ClickType.PICKUP, actor);
        require(menu.getCarried().isEmpty() && menu.getSlot(0).getItem().isEmpty(), "repeated free earned payout " + path);
        reset(menu);
        return result;
    }

    private static List<ItemStack> sifterGrid(ServerPlayer actor, int tier) {
        String material = TIERS.get(tier);
        var wire = form(material, "wire_fine");
        var rod = form(material, "stick");
        var piston = registered(techPath(12061 + tier));
        return List.of(wire, tool(actor, "iron_wirecutter"), wire, rod, form(material, "casing_machine_double"),
            rod, piston, tool(actor, "iron_wrench"), piston);
    }

    private static List<Wrong> wrongs(ServerPlayer actor, int tier) {
        String material = TIERS.get(tier);
        var adjacent = registered(techPath(tier == 0 ? 12062 : 12060 + tier));
        var motor = registered(techPath(12001 + tier));
        return List.of(new Wrong(0, form("bronze", "wire_fine"), "wrong-wire-material"),
            new Wrong(2, form(material, "stick"), "wrong-fine-wire-form"),
            new Wrong(3, form("bronze", "stick"), "wrong-rod-material"),
            new Wrong(5, form(material, "stick_long"), "wrong-rod-form"),
            new Wrong(4, form("bronze", "casing_machine_double"), "wrong-casing-material"),
            new Wrong(4, form(material, "casing_machine"), "wrong-casing-thickness"),
            new Wrong(6, adjacent, "left-wrong-compact-piston-tier"),
            new Wrong(8, adjacent, "right-wrong-compact-piston-tier"),
            new Wrong(6, motor, "left-motor-not-compact-piston"),
            new Wrong(8, motor, "right-motor-not-compact-piston"),
            new Wrong(1, tool(actor, "iron_wrench"), "wrong-wirecutter"),
            new Wrong(7, tool(actor, "iron_wirecutter"), "wrong-wrench"));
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
