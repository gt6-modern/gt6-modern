// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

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

/** Pinned Loader L969–972: six lower-tier ordinary and large crystal charger workbench sources. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03CrystalChargerAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B03_CRYSTAL_CHARGER_ACQUISITION";
    private static final B03AcquisitionWorkbenchTestSupport WORKBENCH = new B03AcquisitionWorkbenchTestSupport(MARKER);
    private static final int SMALL_BASE = 10130;
    private static final int LARGE_BASE = 10140;
    private static final int FIELD_BASE = 12100;
    private static final int CIRCUIT_BASE = 30300;
    private static final int EMERALD_PROCESSOR = 30503;
    private static final int[] CIRCUIT_SLOTS = {1, 4};
    private record Row(int tier, String casing, boolean large) {
        int id() { return (large ? LARGE_BASE : SMALL_BASE) + tier; }
        int minimumCircuit() { return Math.max(1, tier); }
        int lawful() { return 1 + 2 * (6 - minimumCircuit()); }
        int negativeCount() { return large ? 6 : 5; }
    }
    private record Variant(String label, List<ItemStack> grid) {}
    private record Wrong(String label, int slot, ItemStack replacement) {}
    private enum Outcome { PAID, ABSENT_NO_DEBIT, OTHER_PREVIEW_NOT_TAKEN }
    private static final String[] CASINGS = {"tin_alloy", "steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium"};

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalChargerExistingHeaterPaidControl(GameTestHelper h) { WORKBENCH.positive(h, true); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalChargerExistingBronzeLathePaidControl(GameTestHelper h) { WORKBENCH.positive(h, false); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10130ActualSourceAcquisition(GameTestHelper h) { diagnose(h, new Row(0, CASINGS[0], false)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10131ActualSourceAcquisition(GameTestHelper h) { diagnose(h, new Row(1, CASINGS[1], false)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10132ActualSourceAcquisition(GameTestHelper h) { diagnose(h, new Row(2, CASINGS[2], false)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10133ActualSourceAcquisition(GameTestHelper h) { diagnose(h, new Row(3, CASINGS[3], false)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10134ActualSourceAcquisition(GameTestHelper h) { diagnose(h, new Row(4, CASINGS[4], false)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10135ActualSourceAcquisition(GameTestHelper h) { diagnose(h, new Row(5, CASINGS[5], false)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10140ActualSourceAcquisition(GameTestHelper h) { diagnose(h, new Row(0, CASINGS[0], true)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10141ActualSourceAcquisition(GameTestHelper h) { diagnose(h, new Row(1, CASINGS[1], true)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10142ActualSourceAcquisition(GameTestHelper h) { diagnose(h, new Row(2, CASINGS[2], true)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10143ActualSourceAcquisition(GameTestHelper h) { diagnose(h, new Row(3, CASINGS[3], true)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10144ActualSourceAcquisition(GameTestHelper h) { diagnose(h, new Row(4, CASINGS[4], true)); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void crystalCharger10145ActualSourceAcquisition(GameTestHelper h) { diagnose(h, new Row(5, CASINGS[5], true)); }
    private static void diagnose(GameTestHelper h,Row row){
        var bench = WORKBENCH;
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        try {
            var menu=bench.open(h,actor);
            // A target cannot inherit a pass from another GameTest world or process.
            bench.paidControl(actor,menu,true,"target-"+row.id());
            bench.paidControl(actor,menu,false,"target-"+row.id());
            var expected=charger(row.tier(), row.large());
            var canonical=canonical(row);
            var variants=variants(row,canonical);
            var wrongs=wrongs(row,canonical);
            bench.fixture(variants.size()==row.lawful()&&wrongs.size()==row.negativeCount(),"bounded source sample count");
            int paid=0,absent=0,other=0,rejected=0,wrongPreview=0;
            for(var wrong:wrongs){
                var altered=replace(canonical,wrong.slot(),wrong.replacement());
                var before=bench.transfer(actor,menu,altered);
                var preview=menu.getSlot(0).getItem().copy();
                boolean noPreview=preview.isEmpty();
                if(noPreview){bench.emptyTake(actor,menu,before);rejected++;}
                else {bench.unchanged(menu,before);wrongPreview++;}
                bench.recover(actor,menu,before);
                System.out.println(MARKER+"_WRONG id="+row.id()+" grid="+wrong.label()
                    +" preview="+bench.key(preview)+" take="+(noPreview?"0":"NOT_ATTEMPTED")+" debit=0");
            }
            for(var v:variants){
                var outcome=lawful(actor,menu,row,expected,v);
                switch(outcome){
                    case PAID -> paid++;
                    case ABSENT_NO_DEBIT -> absent++;
                    case OTHER_PREVIEW_NOT_TAKEN -> other++;
                }
            }
            boolean pass=paid==row.lawful()&&rejected==row.negativeCount();
            String verdict=pass?"PASS":(other>0||wrongPreview>0?"OTHER_PREVIEW_NOT_TAKEN":"SOURCE_ACQUISITION_RED");
            System.out.println(MARKER+"_SUMMARY id="+row.id()+" lawful="+variants.size()+" actualPaid="+paid
                +" absentNoDebit="+absent+" otherPreview="+other+" negative="+wrongs.size()+" negativeNoDebit="+rejected
                +" negativePreview="+wrongPreview+" controlsPaid=2 suppliedComponents=true result="+verdict);
            check(pass,"Crystal Charger source acquisition "+row.id()+" "+verdict);
            h.succeed();
        } finally {B04FilterTestSupport.closePlayer(actor);}
    }


    private static List<ItemStack> canonical(Row row) {
        var field = component(FIELD_BASE + row.tier());
        var circuit = component(CIRCUIT_BASE + row.minimumCircuit());
        var processor = component(EMERALD_PROCESSOR);
        return List.of(field, circuit, field.copy(), field.copy(), circuit.copy(), field.copy(),
            processor, center(row), processor.copy());
    }

    private static ItemStack center(Row row) {
        return row.large() ? charger(row.tier(), false) : WORKBENCH.typed(row.casing(), "casing_machine");
    }

    private static ItemStack charger(int tier, boolean large) {
        // T0 的现代注册路径带消歧后缀，旧版 ID 仍用于行为账本。
        String id = tier == 0 ? (large ? "101401016" : "101301015")
            : Integer.toString((large ? LARGE_BASE : SMALL_BASE) + tier);
        return WORKBENCH.item("machine/crystal_charger/" + id);
    }

    private static List<Variant> variants(Row row, List<ItemStack> canonical) {
        var variants = new ArrayList<Variant>();
        variants.add(new Variant("canonical", canonical));
        for (int slot : CIRCUIT_SLOTS) {
            for (int tier = row.minimumCircuit() + 1; tier <= 6; tier++) {
                variants.add(new Variant("higher-circuit-" + tier + "-slot-" + slot,
                    replace(canonical, slot, component(CIRCUIT_BASE + tier))));
            }
        }
        return List.copyOf(variants);
    }

    private static List<Wrong> wrongs(Row row, List<ItemStack> canonical) {
        int adjacent = row.tier() == 0 ? 1 : row.tier() - 1;
        var wrongs = new ArrayList<>(List.of(
            new Wrong("adjacent-field-tier", 0, component(FIELD_BASE + adjacent)),
            new Wrong("non-emerald-processor", 6, component(30502)),
            new Wrong("wrong-center", 7, WORKBENCH.typed(row.casing(),
                row.large() ? "casing_machine" : "casing_machine_double")),
            new Wrong("lower-circuit-or-board", 1, component(row.minimumCircuit() == 1
                ? 30201 : CIRCUIT_BASE + row.minimumCircuit() - 1)),
            new Wrong("missing-field", 3, ItemStack.EMPTY)));
        if (row.large()) {
            wrongs.add(new Wrong("adjacent-small-charger-tier", 7, charger(adjacent, false)));
        }
        for (var wrong : wrongs) {
            WORKBENCH.fixture(!ItemStack.matches(canonical.get(wrong.slot()), wrong.replacement()),
                "distinct physical wrong " + wrong.label());
        }
        return List.copyOf(wrongs);
    }
    private static List<ItemStack> replace(List<ItemStack> old,int slot,ItemStack replacement){
        var result=new ArrayList<ItemStack>(old.stream().map(ItemStack::copy).toList());
        result.set(slot,replacement);
        return result;
    }

    private static Outcome lawful(ServerPlayer actor,CraftingMenu menu,Row row,ItemStack expected,Variant v){
        var bench = WORKBENCH;
        var before=bench.transfer(actor,menu,v.grid());
        Outcome outcome;
        if(menu.getSlot(0).getItem().isEmpty()){
            bench.emptyTake(actor,menu,before);bench.recover(actor,menu,before);outcome=Outcome.ABSENT_NO_DEBIT;
        } else if(bench.matchesResult(menu,expected)){
            bench.actualPay(actor,menu,before,expected,Map.of(),9);outcome=Outcome.PAID;
        } else {
            System.out.println(MARKER+"_OTHER id="+row.id()+" grid="+v.label()+" preview="+bench.key(menu.getSlot(0).getItem()));
            bench.unchanged(menu,before);bench.recover(actor,menu,before);outcome=Outcome.OTHER_PREVIEW_NOT_TAKEN;
        }
        System.out.println(MARKER+"_LAWFUL id="+row.id()+" grid="+v.label()+" outcome="+outcome+
            " solidsPaid="+(outcome==Outcome.PAID?9:0)+" toolWear=0");
        return outcome;
    }

    private static ItemStack component(int id) {
        return WORKBENCH.item("standalone_multi_item_technological_" + id);
    }

    private static void check(boolean ok, String detail) {
        if (!ok) throw new GameTestAssertException(detail);
    }
}
