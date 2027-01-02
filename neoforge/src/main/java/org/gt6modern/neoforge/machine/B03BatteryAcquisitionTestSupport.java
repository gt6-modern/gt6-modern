// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.tool;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;

/** Shared actual survival workbench diagnosis for distinct pinned battery recipe families. */
final class B03BatteryAcquisitionTestSupport {
    static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    static final int COPPER_CABLE = 28366;
    private static final int ANNEALED_COPPER_CABLE = 28416;
    private static final int MAX_CIRCUIT = 6;
    private static final int CIRCUIT_COMPONENT_BASE = 30300;
    private static final int BARE_WIRE_OFFSET = 16;
    private static final int WIRECUTTER_WEAR = 400;

    private final String marker;
    private final String chemistry;
    private final int filledCell;
    private final int emptyCell;
    private final B03AcquisitionWorkbenchTestSupport bench;

    B03BatteryAcquisitionTestSupport(String marker, String chemistry, int filledCell, int emptyCell) {
        this.marker = Objects.requireNonNull(marker, "marker");
        this.chemistry = Objects.requireNonNull(chemistry, "chemistry");
        this.filledCell = filledCell;
        this.emptyCell = emptyCell;
        bench = new B03AcquisitionWorkbenchTestSupport(marker);
    }

    void positive(GameTestHelper helper, boolean heater) {
        bench.positive(helper, heater);
    }

    record Row(int id, int minimumCircuitTier, int cable, String pattern) {}
    private record Variant(String name, List<ItemStack> grid) {}
    private enum Outcome { PAID, ABSENT_NO_DEBIT, OTHER_PREVIEW }

    void diagnose(GameTestHelper helper, Row row) {
        var actor = B04FilterTestSupport.player(helper, helper.absolutePos(new BlockPos(1, 1, 1)));
        try {
            var menu = bench.open(helper, actor);
            bench.paidControl(actor, menu, true, "target-" + row.id());
            bench.paidControl(actor, menu, false, "target-" + row.id());
            var expected = bench.item("machine/battery_box/" + row.id());
            var canonical = canonical(actor, row);
            var lawful = lawfulVariants(row, canonical);
            var wrong = wrongVariants(actor, row, canonical);
            int paid = 0;
            int absent = 0;
            int other = 0;
            int rejected = 0;
            int wrongPreview = 0;
            for (var variant : wrong) {
                var before = bench.transfer(actor, menu, variant.grid());
                var preview = menu.getSlot(0).getItem().copy();
                if (preview.isEmpty()) {
                    bench.emptyTake(actor, menu, before);
                    rejected++;
                } else {
                    bench.unchanged(menu, before);
                    wrongPreview++;
                }
                bench.recover(actor, menu, before);
                System.out.println(marker + "_WRONG id=" + row.id() + " variant=" + variant.name()
                    + " preview=" + bench.key(preview) + " debit=0");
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
            System.out.println(marker + "_SUMMARY id=" + row.id() + " lawful=" + lawful.size()
                + " actualPaid=" + paid + " absentNoDebit=" + absent + " otherPreview=" + other
                + " negative=" + wrong.size() + " negativeNoDebit=" + rejected + " negativePreview=" + wrongPreview
                + " controlsPaid=2 filledCellsSupplied=true result=" + result);
            if (!pass) {
                throw new GameTestAssertException(result + " " + chemistry + " battery " + row.id());
            }
            helper.succeed();
        } finally {
            B04FilterTestSupport.closePlayer(actor);
        }
    }

    private List<ItemStack> canonical(ServerPlayer actor, Row row) {
        bench.fixture(row.pattern().length() == 9, "pinned nine-slot grid");
        List<ItemStack> grid = new ArrayList<>(9);
        for (char symbol : row.pattern().toCharArray()) {
            grid.add(switch (symbol) {
                case 'W' -> cable(row.cable());
                case 'P' -> bench.typed("battery_alloy", "plate");
                case 'B' -> component(filledCell);
                case 'C' -> circuit(row.minimumCircuitTier());
                case 'x' -> tool(actor, "iron_wirecutter");
                case ' ' -> ItemStack.EMPTY;
                default -> throw new GameTestAssertException("Unknown source symbol " + symbol);
            });
        }
        return List.copyOf(grid);
    }

    private List<Variant> lawfulVariants(Row row, List<ItemStack> canonical) {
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

    private List<Variant> wrongVariants(ServerPlayer actor, Row row, List<ItemStack> canonical) {
        int wire = row.pattern().indexOf('W');
        int plate = row.pattern().indexOf('P');
        int cell = row.pattern().indexOf('B');
        int cutter = row.pattern().indexOf('x');
        int circuit = row.pattern().indexOf('C');
        var variants = new ArrayList<>(List.of(
            new Variant("bare-wire", replace(canonical, wire, bench.item("transport/electric_wire/" + (row.cable() - BARE_WIRE_OFFSET)))),
            new Variant("wrong-thickness", replace(canonical, wire, cable(row.cable() + 1))),
            new Variant("lead-instead-of-alloy", replace(canonical, plate, bench.typed("lead", "plate"))),
            new Variant("empty-cell", replace(canonical, cell, component(emptyCell))),
            new Variant("missing-cell", replace(canonical, cell, ItemStack.EMPTY))));
        if (cutter >= 0) {
            variants.add(new Variant("wrong-tool", replace(canonical, cutter, tool(actor, "iron_screwdriver"))));
        }
        if (circuit >= 0) {
            variants.add(new Variant("lower-circuit", replace(canonical, circuit, circuit(row.minimumCircuitTier() - 1))));
        }
        return List.copyOf(variants);
    }

    private Outcome pay(ServerPlayer actor, CraftingMenu menu, Row row, Variant variant, ItemStack expected) {
        var before = bench.transfer(actor, menu, variant.grid());
        Outcome outcome;
        int cutter = row.pattern().indexOf('x');
        int solids = (int) row.pattern().chars().filter(symbol -> symbol != ' ' && symbol != 'x').count();
        if (menu.getSlot(0).getItem().isEmpty()) {
            bench.emptyTake(actor, menu, before);
            bench.recover(actor, menu, before);
            outcome = Outcome.ABSENT_NO_DEBIT;
        } else if (bench.matchesResult(menu, expected)) {
            bench.actualPay(actor, menu, before, expected,
                cutter < 0 ? Map.of() : Map.of(cutter, WIRECUTTER_WEAR), solids);
            outcome = Outcome.PAID;
        } else {
            bench.unchanged(menu, before);
            bench.recover(actor, menu, before);
            outcome = Outcome.OTHER_PREVIEW;
        }
        System.out.println(marker + "_LAWFUL id=" + row.id() + " variant=" + variant.name()
            + " outcome=" + outcome + " solidsPaid=" + (outcome == Outcome.PAID ? solids : 0)
            + " toolWear=" + (outcome == Outcome.PAID && cutter >= 0 ? WIRECUTTER_WEAR : 0));
        return outcome;
    }

    private static List<ItemStack> replace(List<ItemStack> grid, int slot, ItemStack replacement) {
        var copy = new ArrayList<ItemStack>(grid.stream().map(ItemStack::copy).toList());
        copy.set(slot, replacement);
        return List.copyOf(copy);
    }

    private ItemStack cable(int id) {
        return bench.item("transport/electric_cable/" + id);
    }

    private ItemStack component(int id) {
        return bench.item("standalone_multi_item_technological_" + id);
    }

    private ItemStack circuit(int tier) {
        return component(CIRCUIT_COMPONENT_BASE + tier);
    }
}
