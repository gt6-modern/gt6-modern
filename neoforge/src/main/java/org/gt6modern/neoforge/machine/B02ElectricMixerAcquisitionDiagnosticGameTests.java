// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.*;

import java.util.ArrayList;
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
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Actual source workbench acquisition with supplied registered compact Motors. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02ElectricMixerAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B02_ELECTRIC_MIXER_ACQUISITION";
    private static final List<String> TIERS = List.of("steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium");
    private static final Map<Integer, Integer> TOOL_COSTS = Map.of(6, 400, 8, 800);
    private static final List<String> PLATES = List.of("plate", "plate_double", "plate_triple", "plate_quadruple", "plate_quadruple");
    private record Wrong(int slot, ItemStack replacement, String reason) {}
    private enum Outcome { PAID, ABSENT_NO_DEBIT, UNEXPECTED_PREVIEW_NOT_TAKEN, FAILED }

    @GameTest(template = TEMPLATE, timeoutTicks = 360)
    public void fiveElectricMixerTiersRequireSourceWorkbenchPayment(GameTestHelper helper) {
        var actor = player(helper);
        var menu = bench(helper, actor);
        require(!actor.getAbilities().instabuild, "actual survival workbench absent");
        var issues = new ArrayList<String>();
        int controls = 0, paid = 0, absent = 0, unexpected = 0, negatives = 0, legal = 0;
        var stainlessPlate = form("stainless_steel", "plate");
        var bronzeGrid = List.of(stainlessPlate, form("bronze", "casing_machine"), stainlessPlate,
            stainlessPlate, form("stainless_steel", "rotor"), stainlessPlate,
            tool(actor, "iron_hardhammer"), form("bronze", "stick"), tool(actor, "iron_wrench"));
        if (observe(actor, menu, "machine/basic_processing/20181", bronzeGrid, TOOL_COSTS,
            "CONTROL Bronze mechanical Mixer20181", issues) == Outcome.PAID) controls++;
        var cable = registered("transport/electric_cable/29266");
        var wire = registered("transport/electric_wire/28404");
        var ivGrid = List.of(cable, wire, form("titanium", "stick"), wire,
            form("neodymium_magnetic", "stick"), wire, form("titanium", "plate_curved"), wire, cable);
        if (observe(actor, menu, techPath(12005), ivGrid, Map.of(), "CONTROL IV compact Motor12005", issues)
            == Outcome.PAID) controls++;

        for (int tier = 0; tier < TIERS.size(); tier++) {
            int id = 20351 + tier;
            var grid = mixerGrid(actor, tier);
            for (var wrong : wrongs(actor, tier)) {
                if (observeWrong(actor, menu, id, grid, wrong, issues)) negatives++;
            }
            legal++;
            switch (observe(actor, menu, "machine/basic_processing/" + id, grid, TOOL_COSTS,
                "id=" + id + " material=" + TIERS.get(tier) + " suppliedCompactMotor=1x" + (12001 + tier), issues)) {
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
            "actual Electric Mixer acquisition discrepancies: " + issues);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void earnedGalvanizedSteelElectricMixerPaysActualEnderEyeDust(GameTestHelper helper) {
        earned(helper, 0, 32, 4, 1);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void earnedAluminiumElectricMixerPaysActualEnderEyeDust(GameTestHelper helper) {
        earned(helper, 1, 128, 8, 1);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void earnedStainlessSteelElectricMixerPaysActualEnderEyeDust(GameTestHelper helper) {
        earned(helper, 2, 512, 16, -1);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void earnedChromiumElectricMixerPaysActualEnderEyeDust(GameTestHelper helper) {
        earned(helper, 3, 2048, 32, 1);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void earnedTitaniumElectricMixerPaysActualEnderEyeDust(GameTestHelper helper) {
        earned(helper, 4, 8192, 64, -1);
    }

    private static void earned(GameTestHelper helper, int tier, int nominal, int parallel, int initialSign) {
        var actor = player(helper);
        var menu = bench(helper, actor);
        require(!actor.getAbilities().instabuild, "actual survival workbench missing");
        String material = TIERS.get(tier);
        int motorId = 12001 + tier, id = 20351 + tier;
        var cable = registered("transport/electric_cable/" + List.of(28066, 28366, 28716, 29016, 29266).get(tier));
        var wire = registered("transport/electric_wire/" + List.of(28350, 28351, 28352, 28403, 28404).get(tier));
        var magnet = form(List.of("iron_magnetic", "steel_magnetic", "steel_magnetic", "neodymium_magnetic",
            "neodymium_magnetic").get(tier), "stick");
        var motorGrid = List.of(cable, wire, form(material, "stick"), wire, magnet, wire,
            form(material, "plate_curved"), wire, cable);
        var expectedMotor = registered(techPath(motorId));
        var obtainedMotor = take(actor, menu, techPath(motorId), motorGrid, Map.of());
        require(ItemStack.matches(obtainedMotor, expectedMotor) && menu.getCarried().isEmpty(),
            "actual paid compact Motor missing");

        // Only the actual returned Motor is transferred into the empty technological slot.
        var plate = form("stainless_steel", PLATES.get(tier));
        var grid = List.of(plate, form(material, "casing_machine"), plate,
            plate, form("stainless_steel", "rotor"), plate,
            tool(actor, "iron_hardhammer"), ItemStack.EMPTY, tool(actor, "iron_wrench"));
        for (int slot = 0; slot < 9; slot++) {
            require(menu.getSlot(slot + 1).getItem().isEmpty(), "prior source payment left input");
            if (slot != 7) menu.getSlot(slot + 1).set(grid.get(slot).copy());
        }
        menu.setCarried(obtainedMotor);
        menu.clicked(8, 0, ClickType.PICKUP, actor);
        require(menu.getCarried().isEmpty() && ItemStack.matches(menu.getSlot(8).getItem(), expectedMotor),
            "actual earned compact Motor cursor transfer failed");
        var expected = registered("machine/basic_processing/" + id);
        require(ItemStack.matches(menu.getSlot(0).getItem(), expected), "actual earned Mixer preview absent");
        for (int slot = 0; slot < 9; slot++) {
            var snapshot = slot == 7 ? expectedMotor : grid.get(slot);
            require(ItemStack.matches(menu.getSlot(slot + 1).getItem(), snapshot), "actual Mixer preview debited " + slot);
        }
        menu.clicked(0, 0, ClickType.PICKUP, actor);
        var obtained = menu.getCarried();
        require(ItemStack.matches(obtained, expected), "actual earned Mixer TAKE missing");
        menu.setCarried(ItemStack.EMPTY);
        for (int slot = 0; slot < 9; slot++) {
            var remainder = menu.getSlot(slot + 1).getItem();
            if (TOOL_COSTS.containsKey(slot)) {
                var before = ToolItemStateAdapter.read(grid.get(slot)).orElseThrow();
                require(remainder.is(grid.get(slot).getItem()) && remainder.getCount() == 1
                    && ToolItemStateAdapter.read(remainder).orElseThrow().equals(before.use(TOOL_COSTS.get(slot), true).orElseThrow()),
                    "actual earned Mixer tool payment differs " + slot);
            } else require(remainder.isEmpty(), "actual earned Mixer unpaid physical input " + slot);
        }
        menu.clicked(0, 0, ClickType.PICKUP, actor);
        require(menu.getCarried().isEmpty(), "duplicate earned Mixer TAKE");
        actor.closeContainer();

        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(3, 1, 3));
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/basic_processing/" + id)).get();
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2, 0, 0));
        actor.setItemInHand(InteractionHand.MAIN_HAND, obtained);
        var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
        require(obtained.getItem() instanceof BlockItem item
            && item.place(new BlockPlaceContext(actor, InteractionHand.MAIN_HAND, obtained, hit)).consumesAction()
            && actor.getMainHandItem().isEmpty() && level.getBlockState(pos).is(block),
            "actual earned Mixer placement did not spend the paid result");
        System.out.println(MARKER + "_EARNED id=" + id + " actualMotor=" + motorId
            + " motorPaidParts=9 actualMotorTransferredAndConsumed=1 mixerPaidParts=7 hammerWear=400 wrenchWear=800"
            + " actualTake=1 repeatTake=0 placementSpent=true");
        B02ElectricMixerUpperPaidRuntimeDiagnosticGameTests.verifyPlaced(helper, id, nominal, parallel, initialSign, actor, pos);
    }

    private static List<ItemStack> mixerGrid(ServerPlayer actor, int tier) {
        String material = TIERS.get(tier);
        var plate = form("stainless_steel", PLATES.get(tier));
        return List.of(plate, form(material, "casing_machine"), plate,
            plate, form("stainless_steel", "rotor"), plate,
            tool(actor, "iron_hardhammer"), registered(techPath(12001 + tier)), tool(actor, "iron_wrench"));
    }

    private static List<Wrong> wrongs(ServerPlayer actor, int tier) {
        String material = TIERS.get(tier);
        String wrongThickness = tier == 0 ? "plate_double" : "plate";
        var wrongMaterial = form("bronze", PLATES.get(tier));
        var wrongPlate = form("stainless_steel", wrongThickness);
        var adjacent = registered(techPath(tier == 0 ? 12002 : 12000 + tier));
        return List.of(new Wrong(0, wrongMaterial, "wrong-fixed-stainless-material-0"),
            new Wrong(2, wrongPlate, "wrong-stainless-thickness-2"),
            new Wrong(3, wrongMaterial, "wrong-fixed-stainless-material-3"),
            new Wrong(5, wrongPlate, "wrong-stainless-thickness-5"),
            new Wrong(1, form("bronze", "casing_machine"), "wrong-casing-material"),
            new Wrong(1, form(material, "casing_machine_double"), "wrong-casing-thickness"),
            new Wrong(4, form("bronze", "rotor"), "wrong-stainless-rotor"),
            new Wrong(7, adjacent, "wrong-compact-motor-tier"),
            new Wrong(7, registered(techPath(12061 + tier)), "compact-piston-not-motor"),
            new Wrong(7, registered("machine/energy_converter/" + (10021 + tier)), "converter-not-compact-motor"),
            new Wrong(6, tool(actor, "iron_wrench"), "wrong-hammer"),
            new Wrong(8, tool(actor, "iron_hardhammer"), "wrong-wrench"));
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
