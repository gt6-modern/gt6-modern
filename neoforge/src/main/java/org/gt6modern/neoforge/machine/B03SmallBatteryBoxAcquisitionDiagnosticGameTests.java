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

/** Pinned Loader L894–895 Battery Box LV–IV workbench acquisition; components are supplied fixtures. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03SmallBatteryBoxAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B03_SMALL_BATTERY_BOX_ACQUISITION";
    private static final B03AcquisitionWorkbenchTestSupport WORKBENCH = new B03AcquisitionWorkbenchTestSupport(MARKER);
    private static final String LARGE_MARKER = "B03_LARGE_BATTERY_BOX_ACQUISITION";
    private static final B03AcquisitionWorkbenchTestSupport LARGE_WORKBENCH =
        new B03AcquisitionWorkbenchTestSupport(LARGE_MARKER);
    private static final int TRANSFORMER_ID_BASE = 10040;
    private static final int ANNEALED_COPPER_ID_OFFSET = 50;
    private static final int WIDTH_FOUR_TO_ONE_ID_OFFSET = -3;
    private record Row(int id,int tier,String casing,int wire,int cable,int lawful,boolean large) {
        Row(int id,int tier,String casing,int wire,int cable,int lawful) {
            this(id,tier,casing,wire,cable,lawful,false);
        }
        int negativeCount() { return large ? 8 : 7; }
    }
    private record Variant(String label,List<ItemStack> grid) {}
    private record Wrong(String label,int slot,ItemStack replacement) {}
    private enum Outcome { PAID, ABSENT_NO_DEBIT, OTHER_PREVIEW_NOT_TAKEN }
    private static final Row[] ROWS = {
        new Row(10081,1,"steel_galvanized",28050,28066,11),
        new Row(10082,2,"aluminium",28350,28366,15),
        new Row(10083,3,"stainless_steel",28700,28716,7),
        new Row(10084,4,"chromium",29000,29016,5),
        new Row(10085,5,"titanium",29250,29266,3)
    };
    // Bare/insulated widths mirror MT.DATA.WIRES_04/CABLES_04, not the ordinary box's width one.
    private static final Row[] LARGE_ROWS = {
        new Row(10091,1,"steel_galvanized",28053,28069,11,true),
        new Row(10092,2,"aluminium",28353,28369,15,true),
        new Row(10093,3,"stainless_steel",28703,28719,7,true),
        new Row(10094,4,"chromium",29003,29019,5,true),
        new Row(10095,5,"titanium",29253,29269,3,true)
    };
    private static final int[] WIRE_SLOTS = {0,2,3,5};
    private static final int[] CABLE_SLOTS = {1,4};

    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void smallBatteryBoxExistingHeaterPaidControl(GameTestHelper h){WORKBENCH.positive(h,true);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void smallBatteryBoxExistingBronzeLathePaidControl(GameTestHelper h){WORKBENCH.positive(h,false);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void smallBatteryBox10081ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[0]);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void smallBatteryBox10082ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[1]);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void smallBatteryBox10083ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[2]);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void smallBatteryBox10084ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[3]);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void smallBatteryBox10085ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[4]);}

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void largeBatteryBox10091ActualSourceAcquisition(GameTestHelper h) { diagnose(h,LARGE_ROWS[0]); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void largeBatteryBox10092ActualSourceAcquisition(GameTestHelper h) { diagnose(h,LARGE_ROWS[1]); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void largeBatteryBox10093ActualSourceAcquisition(GameTestHelper h) { diagnose(h,LARGE_ROWS[2]); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void largeBatteryBox10094ActualSourceAcquisition(GameTestHelper h) { diagnose(h,LARGE_ROWS[3]); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void largeBatteryBox10095ActualSourceAcquisition(GameTestHelper h) { diagnose(h,LARGE_ROWS[4]); }

    private static B03AcquisitionWorkbenchTestSupport workbench(Row row) {
        return row.large() ? LARGE_WORKBENCH : WORKBENCH;
    }

    private static String marker(Row row) {
        return row.large() ? LARGE_MARKER : MARKER;
    }

    private static void diagnose(GameTestHelper h,Row row){
        var bench = workbench(row);
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        try {
            var menu=bench.open(h,actor);
            // A target cannot inherit a pass from another GameTest world or process.
            bench.paidControl(actor,menu,true,"target-"+row.id());
            bench.paidControl(actor,menu,false,"target-"+row.id());
            var expected=bench.item("machine/battery_box/"+row.id());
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
                System.out.println(marker(row)+"_WRONG id="+row.id()+" grid="+wrong.label()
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
            System.out.println(marker(row)+"_SUMMARY id="+row.id()+" lawful="+variants.size()+" actualPaid="+paid
                +" absentNoDebit="+absent+" otherPreview="+other+" negative="+wrongs.size()+" negativeNoDebit="+rejected
                +" negativePreview="+wrongPreview+" controlsPaid=2 suppliedComponents=true result="+verdict);
            check(pass,"Battery Box source acquisition "+row.id()+" "+verdict);
            h.succeed();
        } finally {B04FilterTestSupport.closePlayer(actor);}
    }

    private static List<ItemStack> canonical(Row row){
        // WCW/WCW/XMX, no tool, all nine slots contain one solid.
        return List.of(wire(row.wire()),cable(row.cable()),wire(row.wire()),
            wire(row.wire()),cable(row.cable()),wire(row.wire()),
            component(30300+row.tier()),center(row),component(30300+row.tier()));
    }

    private static ItemStack center(Row row) {
        return row.large() ? transformer(row.tier()) : WORKBENCH.typed(row.casing(),"casing_machine");
    }

    private static ItemStack transformer(int tier) {
        return WORKBENCH.item("machine/energy_converter/" + (TRANSFORMER_ID_BASE + tier));
    }

    private static List<Variant> variants(Row row,List<ItemStack> canonical){
        var variants=new ArrayList<Variant>();
        variants.add(new Variant("canonical",canonical));
        for(int slot:new int[]{6,8})for(int tier=row.tier()+1;tier<=6;tier++)
            variants.add(new Variant("circuit-"+(30300+tier)+"-slot-"+slot,
                replace(canonical,slot,component(30300+tier))));
        if(row.tier()==2){
            for(int slot:WIRE_SLOTS)variants.add(new Variant("annealed-wire-slot-"+slot,
                replace(canonical,slot,wire(row.wire()+ANNEALED_COPPER_ID_OFFSET))));
            for(int slot:CABLE_SLOTS)variants.add(new Variant("annealed-cable-slot-"+slot,
                replace(canonical,slot,cable(row.cable()+ANNEALED_COPPER_ID_OFFSET))));
        }
        return variants;
    }

    private static List<Wrong> wrongs(Row row,List<ItemStack> canonical){
        int wrongWidthOffset = row.large() ? WIDTH_FOUR_TO_ONE_ID_OFFSET : 1;
        var wrongs = new ArrayList<>(List.of(
            new Wrong("insulated-in-bare-slot",0,cable(row.cable())),
            new Wrong("bare-in-insulated-slot",1,wire(row.wire())),
            new Wrong("wrong-wire-thickness",0,wire(row.wire()+wrongWidthOffset)),
            new Wrong("wrong-cable-thickness",1,cable(row.cable()+wrongWidthOffset)),
            new Wrong(row.large() ? "ordinary-casing-instead-of-transformer" : "double-rather-than-ordinary-casing",
                7,WORKBENCH.typed(row.casing(),row.large() ? "casing_machine" : "casing_machine_double")),
            new Wrong("lower-circuit-or-board",6,component(row.tier()==1?30201:30300+row.tier()-1)),
            new Wrong("missing-first-wire",0,ItemStack.EMPTY)));
        if (row.large()) {
            wrongs.add(new Wrong("adjacent-transformer-tier",7,transformer(row.tier()==1?2:row.tier()-1)));
        }
        for (var w : wrongs) {
            workbench(row).fixture(!ItemStack.matches(canonical.get(w.slot()),w.replacement()),
                "distinct physical wrong "+w.label());
        }
        return List.copyOf(wrongs);
    }

    private static List<ItemStack> replace(List<ItemStack> old,int slot,ItemStack replacement){
        var result=new ArrayList<ItemStack>(old.stream().map(ItemStack::copy).toList());
        result.set(slot,replacement);
        return result;
    }

    private static Outcome lawful(ServerPlayer actor,CraftingMenu menu,Row row,ItemStack expected,Variant v){
        var bench = workbench(row);
        var before=bench.transfer(actor,menu,v.grid());
        Outcome outcome;
        if(menu.getSlot(0).getItem().isEmpty()){
            bench.emptyTake(actor,menu,before);bench.recover(actor,menu,before);outcome=Outcome.ABSENT_NO_DEBIT;
        } else if(bench.matchesResult(menu,expected)){
            bench.actualPay(actor,menu,before,expected,Map.of(),9);outcome=Outcome.PAID;
        } else {
            System.out.println(marker(row)+"_OTHER id="+row.id()+" grid="+v.label()+" preview="+bench.key(menu.getSlot(0).getItem()));
            bench.unchanged(menu,before);bench.recover(actor,menu,before);outcome=Outcome.OTHER_PREVIEW_NOT_TAKEN;
        }
        System.out.println(marker(row)+"_LAWFUL id="+row.id()+" grid="+v.label()+" outcome="+outcome+
            " solidsPaid="+(outcome==Outcome.PAID?9:0)+" toolWear=0");
        return outcome;
    }

    private static ItemStack wire(int id){return WORKBENCH.item("transport/electric_wire/"+id);}
    private static ItemStack cable(int id){return WORKBENCH.item("transport/electric_cable/"+id);}
    private static ItemStack component(int id){return WORKBENCH.item("standalone_multi_item_technological_"+id);}

    private static void check(boolean ok,String detail){if(!ok)throw new GameTestAssertException(detail);}
}
