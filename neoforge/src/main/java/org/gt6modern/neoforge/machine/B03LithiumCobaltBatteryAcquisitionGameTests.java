// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.tool;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Source workbench assembly, with supplied filled cells; no chemical manufacturing claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03LithiumCobaltBatteryAcquisitionGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B03_LITHIUM_COBALT_BATTERY_ACQUISITION";
    private static final B03AcquisitionWorkbenchTestSupport BENCH =
        new B03AcquisitionWorkbenchTestSupport(MARKER);
    private static final int FILLED_CELL = 20007;
    private static final int EMPTY_CELL = 20006;
    private static final int COPPER_CABLE = 28366;
    private static final int ANNEALED_COPPER_CABLE = 28416;
    private static final int MAX_CIRCUIT = 6;
    private static final int CIRCUIT_COMPONENT_BASE = 30300;
    private static final int BARE_WIRE_OFFSET = 16;
    private static final int WIRECUTTER_WEAR = 400;

    private record Row(int id, int minimumCircuitTier, int cable, String pattern) {}
    private record Variant(String name, List<ItemStack> grid) {}
    private enum Outcome { PAID, ABSENT_NO_DEBIT, OTHER_PREVIEW }

    private static final Row ULV = new Row(14030, 2, 28116, "Wx BC P  ");
    private static final Row LV = new Row(14031, 3, 28066, "CWxPBP B ");
    private static final Row MV = new Row(14032, 4, COPPER_CABLE, "WxWBCBPBP");
    private static final Row HV = new Row(14033, 5, 28716, "WxWBCBBPB");
    private static final Row EV = new Row(14034, 6, 29016, "WPWBCBBBB");

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void lithiumCobaltExistingHeaterPaidControl(GameTestHelper helper) {
        BENCH.positive(helper, true);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void lithiumCobaltExistingBronzeLathePaidControl(GameTestHelper helper) {
        BENCH.positive(helper, false);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void lithiumCobalt14030SourceAcquisition(GameTestHelper helper) {
        diagnose(helper, ULV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void lithiumCobalt14031SourceAcquisition(GameTestHelper helper) {
        diagnose(helper, LV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void lithiumCobalt14032SourceAcquisition(GameTestHelper helper) {
        diagnose(helper, MV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void lithiumCobalt14033SourceAcquisition(GameTestHelper helper) {
        diagnose(helper, HV);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void lithiumCobalt14034SourceAcquisition(GameTestHelper helper) {
        diagnose(helper, EV);
    }

    private static void diagnose(GameTestHelper helper, Row row) {
        var actor = B04FilterTestSupport.player(helper, helper.absolutePos(new BlockPos(1, 1, 1)));
        try {
            var menu = BENCH.open(helper, actor);
            BENCH.paidControl(actor, menu, true, "target-" + row.id());
            BENCH.paidControl(actor, menu, false, "target-" + row.id());
            var expected = BENCH.item("machine/battery_box/" + row.id());
            var canonical = canonical(actor, row);
            var lawful = lawfulVariants(row, canonical);
            var wrong = wrongVariants(actor, row, canonical);
            int paid = 0;
            int absent = 0;
            int other = 0;
            int rejected = 0;
            int wrongPreview = 0;
            for (var variant : wrong) {
                var before = BENCH.transfer(actor, menu, variant.grid());
                var preview = menu.getSlot(0).getItem().copy();
                if (preview.isEmpty()) {
                    BENCH.emptyTake(actor, menu, before);
                    rejected++;
                } else {
                    BENCH.unchanged(menu, before);
                    wrongPreview++;
                }
                BENCH.recover(actor, menu, before);
                System.out.println(MARKER + "_WRONG id=" + row.id() + " variant=" + variant.name()
                    + " preview=" + BENCH.key(preview) + " debit=0");
            }
            for (var variant : lawful) {
                switch (pay(actor, menu, row, variant, expected)) {
                    case PAID -> paid++;
                    case ABSENT_NO_DEBIT -> absent++;
                    case OTHER_PREVIEW -> other++;
                }
            }
            boolean pass = paid == lawful.size() && rejected == wrong.size();
            String result = pass ? "PASS" : other > 0 || wrongPreview > 0
                ? "OTHER_PREVIEW_NOT_TAKEN" : "SOURCE_ACQUISITION_RED";
            System.out.println(MARKER + "_SUMMARY id=" + row.id() + " lawful=" + lawful.size()
                + " actualPaid=" + paid + " absentNoDebit=" + absent + " otherPreview=" + other
                + " negative=" + wrong.size() + " negativeNoDebit=" + rejected + " negativePreview=" + wrongPreview
                + " controlsPaid=2 filledCellsSupplied=true result=" + result);
            if (!pass) {
                throw new GameTestAssertException(result + " lithium-cobalt battery " + row.id());
            }
            helper.succeed();
        } finally {
            B04FilterTestSupport.closePlayer(actor);
        }
    }

    private static List<ItemStack> canonical(ServerPlayer actor, Row row) {
        BENCH.fixture(row.pattern().length() == 9, "pinned nine-slot grid");
        List<ItemStack> grid = new ArrayList<>(9);
        for (char symbol : row.pattern().toCharArray()) {
            grid.add(switch (symbol) {
                case 'W' -> cable(row.cable());
                case 'P' -> BENCH.typed("battery_alloy", "plate");
                case 'B' -> component(FILLED_CELL);
                case 'C' -> circuit(row.minimumCircuitTier());
                case 'x' -> tool(actor, "iron_wirecutter");
                case ' ' -> ItemStack.EMPTY;
                default -> throw new GameTestAssertException("Unknown source symbol " + symbol);
            });
        }
        return List.copyOf(grid);
    }

    private static List<Variant> lawfulVariants(Row row, List<ItemStack> canonical) {
        var variants = new ArrayList<Variant>();
        variants.add(new Variant("canonical", canonical));
        int circuit = row.pattern().indexOf('C');
        if (circuit >= 0) {
            for (int tier = row.minimumCircuitTier() + 1; tier <= MAX_CIRCUIT; tier++) {
                variants.add(new Variant("higher-circuit-" + tier,
                    replace(canonical, circuit, circuit(tier))));
            }
        }
        if (row.cable() == COPPER_CABLE) {
            for (int index = 0; index < 9; index++) {
                if (row.pattern().charAt(index) == 'W') {
                    variants.add(new Variant("annealed-copper-slot-" + index,
                        replace(canonical, index, cable(ANNEALED_COPPER_CABLE))));
                }
            }
        }
        return List.copyOf(variants);
    }

    private static List<Variant> wrongVariants(ServerPlayer actor, Row row, List<ItemStack> canonical) {
        int wire = row.pattern().indexOf('W');
        int plate = row.pattern().indexOf('P');
        int cell = row.pattern().indexOf('B');
        int cutter = row.pattern().indexOf('x');
        int circuit = row.pattern().indexOf('C');
        var variants = new ArrayList<>(List.of(
            new Variant("bare-wire", replace(canonical, wire, BENCH.item("transport/electric_wire/" + (row.cable() - BARE_WIRE_OFFSET)))),
            new Variant("wrong-thickness", replace(canonical, wire, cable(row.cable() + 1))),
            new Variant("lead-instead-of-alloy", replace(canonical, plate, BENCH.typed("lead", "plate"))),
            new Variant("empty-cell", replace(canonical, cell, component(EMPTY_CELL))),
            new Variant("missing-cell", replace(canonical, cell, ItemStack.EMPTY))));
        if (cutter >= 0) {
            variants.add(new Variant("wrong-tool", replace(canonical, cutter, tool(actor, "iron_screwdriver"))));
        }
        if (circuit >= 0) {
            variants.add(new Variant("lower-circuit", replace(canonical, circuit, circuit(row.minimumCircuitTier() - 1))));
        }
        return List.copyOf(variants);
    }

    private static Outcome pay(ServerPlayer actor, CraftingMenu menu, Row row, Variant variant, ItemStack expected) {
        var before = BENCH.transfer(actor, menu, variant.grid());
        Outcome outcome;
        int cutter = row.pattern().indexOf('x');
        int solids = (int) row.pattern().chars().filter(symbol -> symbol != ' ' && symbol != 'x').count();
        if (menu.getSlot(0).getItem().isEmpty()) {
            BENCH.emptyTake(actor, menu, before);
            BENCH.recover(actor, menu, before);
            outcome = Outcome.ABSENT_NO_DEBIT;
        } else if (BENCH.matchesResult(menu, expected)) {
            BENCH.actualPay(actor, menu, before, expected,
                cutter < 0 ? Map.of() : Map.of(cutter, WIRECUTTER_WEAR), solids);
            outcome = Outcome.PAID;
        } else {
            BENCH.unchanged(menu, before);
            BENCH.recover(actor, menu, before);
            outcome = Outcome.OTHER_PREVIEW;
        }
        System.out.println(MARKER + "_LAWFUL id=" + row.id() + " variant=" + variant.name()
            + " outcome=" + outcome + " solidsPaid=" + (outcome == Outcome.PAID ? solids : 0)
            + " toolWear=" + (outcome == Outcome.PAID && cutter >= 0 ? WIRECUTTER_WEAR : 0));
        return outcome;
    }

    private static List<ItemStack> replace(List<ItemStack> grid, int slot, ItemStack replacement) {
        var copy = new ArrayList<ItemStack>(grid.stream().map(ItemStack::copy).toList());
        copy.set(slot, replacement);
        return List.copyOf(copy);
    }

    private static ItemStack cable(int id) {
        return BENCH.item("transport/electric_cable/" + id);
    }

    private static ItemStack component(int id) {
        return BENCH.item("standalone_multi_item_technological_" + id);
    }

    private static ItemStack circuit(int tier) {
        return component(CIRCUIT_COMPONENT_BASE + tier);
    }
}
