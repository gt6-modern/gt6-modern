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

    @GameTest(template = TEMPLATE, timeoutTicks = 360)
    public void earnedGalvanizedSteelElectricSlicerPaysActualPaperGrid(GameTestHelper helper) {
        earned(helper, 0, 32, 1);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 360)
    public void earnedAluminiumElectricSlicerPaysActualPaperGrid(GameTestHelper helper) {
        earned(helper, 1, 128, 1);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 360)
    public void earnedStainlessSteelElectricSlicerPaysActualPaperGrid(GameTestHelper helper) {
        earned(helper, 2, 512, -1);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 360)
    public void earnedChromiumElectricSlicerPaysActualPaperGrid(GameTestHelper helper) {
        earned(helper, 3, 2048, 1);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 360)
    public void earnedTitaniumElectricSlicerPaysActualPaperGrid(GameTestHelper helper) {
        earned(helper, 4, 8192, -1);
    }

    private static void earned(GameTestHelper helper, int tier, int nominal, int initialSign) {
        var actor = player(helper);
        var menu = bench(helper, actor);
        require(!actor.getAbilities().instabuild, "actual survival workbench absent");
        var material = TIERS.get(tier);
        int motorId = 12001 + tier, pistonId = 12061 + tier, conveyorId = 12041 + tier, id = 20381 + tier;
        var first = earnMotor(actor, menu, tier);
        var second = earnMotor(actor, menu, tier);
        var third = earnMotor(actor, menu, tier);
        var expectedMotor = registered(techPath(motorId));
        require(first != second && first != third && second != third
            && ItemStack.matches(first, expectedMotor) && ItemStack.matches(second, expectedMotor)
            && ItemStack.matches(third, expectedMotor), "three independently paid tier Motors missing");

        var screw = form(material, "screw");
        var plate = form(material, "plate");
        var rod = form(material, "stick");
        var piston = earnWithComponents(actor, menu, techPath(pistonId),
            List.of(screw, plate, plate, tool(actor, "iron_screwdriver"), rod, rod, screw, ItemStack.EMPTY,
                form(material, "gear_gt_small")), Map.of(7, first), Map.of(3, 400));
        var rubber = form("rubber", "plate");
        var cable = registered("transport/electric_cable/" + List.of(28066, 28366, 28716, 29016, 29266).get(tier));
        var conveyor = earnWithComponents(actor, menu, techPath(conveyorId),
            List.of(rubber, rubber, rubber, ItemStack.EMPTY, cable, ItemStack.EMPTY, rubber, rubber, rubber),
            Map.of(3, second, 5, third), Map.of());
        require(ItemStack.matches(piston, registered(techPath(pistonId)))
            && ItemStack.matches(conveyor, registered(techPath(conveyorId))), "actual paid compact Slicer components missing");
        System.out.println(MARKER + "_COMPONENTS id=" + id + " independentlyPaidMotors=3x" + motorId
            + " paidMotorParts=27 earnedMotorTransfers=3 consumedMotors=3 piston=" + pistonId
            + " pistonOtherParts=7 screwdriverWear=400 conveyor=" + conveyorId
            + " conveyorOtherParts=7 conveyorExistingB04Source=true payouts=1/1 duplicate=0 PASS");

        var grid = List.of(ItemStack.EMPTY, rod, tool(actor, "iron_wrench"), ItemStack.EMPTY,
            form(material, "casing_machine"), registered(techPath(30301 + tier)),
            ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
        var slicer = earnWithComponents(actor, menu, "machine/basic_processing/" + id, grid,
            Map.of(0, piston, 3, conveyor), TOOL_COSTS);
        actor.closeContainer();
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(3, 1, 3));
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/basic_processing/" + id)).get();
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2, 0, 0));
        actor.setItemInHand(InteractionHand.MAIN_HAND, slicer);
        var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
        require(slicer.getItem() instanceof BlockItem item
            && item.place(new BlockPlaceContext(actor, InteractionHand.MAIN_HAND, slicer, hit)).consumesAction()
            && slicer.isEmpty() && actor.getMainHandItem().isEmpty() && level.getBlockState(pos).is(block),
            "actual earned Slicer placement did not spend workbench payout");
        System.out.println(MARKER + "_CHAIN id=" + id + " motors=3 paidPiston=" + pistonId + " paidConveyor=" + conveyorId
            + " earnedPistonAndConveyorTransfers=2 consumed=2 suppliedCircuit=" + (30301 + tier)
            + " otherSlicerParts=3 wrenchWear=800 payout=1 placedSpent=1 duplicate=0 PASS");
        B02ElectricSlicerPaidRuntimeDiagnosticGameTests.verifyPlaced(helper, id, nominal, initialSign, actor, pos);
    }

    private static ItemStack earnMotor(ServerPlayer actor, CraftingMenu menu, int tier) {
        String material = TIERS.get(tier);
        int motorId = 12001 + tier;
        var rod = form(material, "stick");
        var curved = form(material, "plate_curved");
        var cable = registered("transport/electric_cable/" + List.of(28066, 28366, 28716, 29016, 29266).get(tier));
        var wire = registered("transport/electric_wire/" + List.of(28350, 28351, 28352, 28403, 28404).get(tier));
        var magnet = form(List.of("iron_magnetic", "steel_magnetic", "steel_magnetic", "neodymium_magnetic",
            "neodymium_magnetic").get(tier), "stick");
        return take(actor, menu, techPath(motorId),
            List.of(cable, wire, rod, wire, magnet, wire, curved, wire, cable), Map.of());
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
                require(part.isEmpty() || part.getCount() == 1, "invalid registered fixture component count");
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
