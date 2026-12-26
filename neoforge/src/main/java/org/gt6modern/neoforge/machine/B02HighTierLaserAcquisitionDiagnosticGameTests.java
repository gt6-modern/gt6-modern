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
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Actual survival acquisition of representative high-tier source laser grids, not processing. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02HighTierLaserAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B02_HIGH_TIER_LASER_ACQUISITION";
    private static final List<String> MATERIALS = List.of("stainless_steel", "chromium", "titanium");
    private static final List<String> YELLOW_LENSES = List.of("yellow_diamond", "diamond_industrial",
        "heliodor", "yellow_sapphire", "andradite", "rainforest_jasper", "yellow_jasper", "tiger_eye",
        "tiger_iron", "yellow_aventurine", "golden_amber", "infused_air");

    private record Source(int id, String material, int minimumCircuit, boolean engraver) {
        Map<Integer, Integer> costs() { return engraver ? Map.of(1, 400) : Map.of(); }
        String path() { return "machine/basic_processing/" + id; }
        String label() { return "id=" + id + " material=" + material + " family=" + (engraver ? "Engraver" : "Welder"); }
    }
    private record Wrong(int slot, ItemStack replacement, String reason) {}
    private record Legal(int left, int right, boolean ceramic, String lens) {
        String label() {
            return "circuits=" + left + "/" + right + " clay=" + (ceramic ? "ceramic_plate" : "terracotta")
                + " lens=" + lens;
        }
    }
    private enum Outcome { PAID, ABSENT_NO_DEBIT, UNEXPECTED_PREVIEW_NOT_TAKEN, FAILED }

    @GameTest(template = TEMPLATE, timeoutTicks = 360)
    public void sixHighTierLaserEngraverWelderRequireSourceWorkbenchPayment(GameTestHelper helper) {
        var actor = player(helper);
        var menu = bench(helper, actor);
        require(!actor.getAbilities().instabuild, "actual survival workbench absent");
        var issues = new ArrayList<String>();
        int controls = 0, paid = 0, absent = 0, unexpected = 0, negative = 0, legalCount = 0;

        for (boolean engraver : new boolean[]{true, false}) {
            var control = new Source(engraver ? 20322 : 20332, "aluminium", 30302, engraver);
            var canonical = new Legal(30302, 30302, false, YELLOW_LENSES.getFirst());
            if (observe(actor, menu, control, canonical, issues) == Outcome.PAID) controls++;
        }

        for (boolean engraver : new boolean[]{true, false}) {
            for (int i = 0; i < MATERIALS.size(); i++) {
                var source = new Source((engraver ? 20323 : 20333) + i, MATERIALS.get(i), 30303 + i, engraver);
                var canonical = new Legal(source.minimumCircuit(), source.minimumCircuit(), false, YELLOW_LENSES.getFirst());
                var legal = grid(actor, source, canonical);
                for (var wrong : wrongs(actor, source)) {
                    require(!wrong.replacement().isEmpty() && wrong.replacement().getCount() == 1
                        && !ItemStack.matches(legal.get(wrong.slot()), wrong.replacement()),
                        "invalid physical negative fixture " + source.id() + " " + wrong.reason());
                    try {
                        reject(actor, menu, legal, wrong.slot(), wrong.replacement(), source.id());
                        negative++;
                        System.out.println(MARKER + "_NEGATIVE " + source.label() + " reason=" + wrong.reason()
                            + " noPreviewNoDebit=true unchangedSlots=9");
                    } catch (GameTestAssertException failure) {
                        issues.add(source.label() + " " + wrong.reason() + ": " + failure.getMessage());
                        reset(menu);
                    }
                }

                for (var variant : variants(source)) {
                    legalCount++;
                    switch (observe(actor, menu, source, variant, issues)) {
                        case PAID -> paid++;
                        case ABSENT_NO_DEBIT -> absent++;
                        case UNEXPECTED_PREVIEW_NOT_TAKEN -> unexpected++;
                        case FAILED -> { }
                    }
                }
            }
        }
        actor.closeContainer();
        System.out.println(MARKER + "_SUMMARY representativeLegal=" + legalCount + " controlsPaid=" + controls
            + " targetPaid=" + paid + " absentNoDebit=" + absent + " unexpectedPreview=" + unexpected
            + " negativeNoDebit=" + negative + " issues=" + issues);
        require(legalCount == 149 && controls == 2 && paid == 149 && negative == 72 && issues.isEmpty(),
            "actual high-tier laser acquisition discrepancies: " + issues);
        helper.succeed();
    }

    private static List<Legal> variants(Source source) {
        var result = new ArrayList<Legal>();
        for (int left = source.minimumCircuit(); left <= 30306; left++) {
            for (int right = source.minimumCircuit(); right <= 30306; right++) {
                for (boolean ceramic : new boolean[]{false, true}) {
                    result.add(new Legal(left, right, ceramic, YELLOW_LENSES.getFirst()));
                }
            }
        }
        if (!source.engraver()) {
            for (var lens : YELLOW_LENSES.subList(1, YELLOW_LENSES.size())) {
                result.add(new Legal(source.minimumCircuit(), source.minimumCircuit(), false, lens));
            }
        }
        return List.copyOf(result);
    }

    private static List<ItemStack> grid(ServerPlayer actor, Source source, Legal variant) {
        var screw = form(source.material(), "screw");
        var gear = form(source.material(), "gear_gt_small");
        var selector = source.engraver() ? tool(actor, "iron_screwdriver") : form(variant.lens(), "lens");
        var clay = variant.ceramic() ? form("ceramic", "plate") : new ItemStack(Blocks.TERRACOTTA);
        var result = List.of(screw, selector, screw, gear, clay, gear,
            registered("standalone_multi_item_technological_" + variant.left()),
            form(source.material(), "casing_machine"),
            registered("standalone_multi_item_technological_" + variant.right()));
        require(result.stream().allMatch(stack -> !stack.isEmpty() && stack.getCount() == 1),
            "registered physical grid missing " + source.label() + " " + variant.label());
        return result;
    }

    private static List<Wrong> wrongs(ServerPlayer actor, Source source) {
        var lower = registered("standalone_multi_item_technological_" + (source.minimumCircuit() - 1));
        return List.of(
            new Wrong(0, form("aluminium", "screw"), "wrong-screw-left-material"),
            new Wrong(2, form("aluminium", "screw"), "wrong-screw-right-material"),
            new Wrong(0, form(source.material(), "bolt"), "wrong-screw-form"),
            new Wrong(3, form("aluminium", "gear_gt_small"), "wrong-small-gear-left-material"),
            new Wrong(5, form("aluminium", "gear_gt_small"), "wrong-small-gear-right-material"),
            new Wrong(3, form(source.material(), "gear_gt"), "wrong-gear-form"),
            new Wrong(7, form("aluminium", "casing_machine"), "wrong-casing-material"),
            new Wrong(7, form(source.material(), "casing_machine_double"), "wrong-casing-thickness"),
            new Wrong(6, lower, "below-tier-left-circuit"),
            new Wrong(8, lower, "below-tier-right-circuit"),
            new Wrong(4, new ItemStack(Blocks.CLAY), "unfired-clay"),
            new Wrong(1, source.engraver() ? tool(actor, "iron_hardhammer") : form("ruby", "lens"),
                source.engraver() ? "wrong-screwdriver" : "wrong-yellow-lens"));
    }

    private static Outcome observe(ServerPlayer actor, CraftingMenu menu, Source source, Legal variant,
                                   List<String> issues) {
        var legal = grid(actor, source, variant);
        var expected = registered(source.path());
        var label = source.label() + " " + variant.label();
        try {
            for (int slot = 0; slot < 9; slot++) menu.getSlot(slot + 1).set(legal.get(slot).copy());
            var preview = menu.getSlot(0).getItem().copy();
            for (int slot = 0; slot < 9; slot++) {
                require(ItemStack.matches(legal.get(slot), menu.getSlot(slot + 1).getItem()), "legal preview debited");
            }
            if (preview.isEmpty()) {
                reject(actor, menu, legal, 0, legal.getFirst(), source.id());
                issues.add(label + " ABSENT_NO_DEBIT");
                System.out.println(MARKER + " " + label
                    + " preview=EMPTY actualTake=EMPTY unchangedSlots=9 result=ABSENT_NO_DEBIT");
                return Outcome.ABSENT_NO_DEBIT;
            }
            if (ItemStack.matches(preview, expected)) {
                require(!take(actor, menu, source.path(), legal, source.costs()).isEmpty(), "legal source payment missing");
                System.out.println(MARKER + " " + label + " actualTake=1 paidParts=" + (source.engraver() ? 8 : 9)
                    + " toolWear=" + source.costs() + " repeatFreeTake=false result=PAID");
                return Outcome.PAID;
            }
            var wrongOutput = BuiltInRegistries.ITEM.getKey(preview.getItem());
            issues.add(label + " unexpected preview " + wrongOutput);
            System.out.println(MARKER + " " + label + " preview=" + wrongOutput
                + " unchangedSlots=9 result=UNEXPECTED_PREVIEW_NOT_TAKEN");
            reset(menu);
            return Outcome.UNEXPECTED_PREVIEW_NOT_TAKEN;
        } catch (GameTestAssertException failure) {
            issues.add(label + " legal observation: " + failure.getMessage());
            reset(menu);
            return Outcome.FAILED;
        }
    }

    private static ItemStack registered(String path) {
        var id = ResourceLocation.parse("gt6modern:" + path);
        var item = BuiltInRegistries.ITEM.get(id);
        require(item != Items.AIR && BuiltInRegistries.ITEM.getKey(item).equals(id), "registered item absent " + id);
        return new ItemStack(item);
    }

    private static void reset(CraftingMenu menu) {
        menu.setCarried(ItemStack.EMPTY);
        for (int slot = 0; slot < 9; slot++) menu.getSlot(slot + 1).set(ItemStack.EMPTY);
    }
}
