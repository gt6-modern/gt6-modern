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

/** Pinned Loader L894 ordinary Battery Box LV–IV workbench acquisition; components are supplied fixtures. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03SmallBatteryBoxAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B03_SMALL_BATTERY_BOX_ACQUISITION";
    private static final B03AcquisitionWorkbenchTestSupport WORKBENCH = new B03AcquisitionWorkbenchTestSupport(MARKER);
    private record Row(int id,int tier,String casing,int wire,int cable,int lawful) {}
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

    private static void diagnose(GameTestHelper h,Row row){
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        try {
            var menu=WORKBENCH.open(h,actor);
            // A target cannot inherit a pass from another GameTest world or process.
            WORKBENCH.paidControl(actor,menu,true,"target-"+row.id());
            WORKBENCH.paidControl(actor,menu,false,"target-"+row.id());
            var expected=WORKBENCH.item("machine/battery_box/"+row.id());
            var canonical=canonical(row);
            var variants=variants(row,canonical);
            var wrongs=wrongs(row,canonical);
            WORKBENCH.fixture(variants.size()==row.lawful()&&wrongs.size()==7,"bounded source sample count");
            int paid=0,absent=0,other=0,rejected=0,wrongPreview=0;
            for(var wrong:wrongs){
                var altered=replace(canonical,wrong.slot(),wrong.replacement());
                var before=WORKBENCH.transfer(actor,menu,altered);
                var preview=menu.getSlot(0).getItem().copy();
                boolean noPreview=preview.isEmpty();
                if(noPreview){WORKBENCH.emptyTake(actor,menu,before);rejected++;}
                else {WORKBENCH.unchanged(menu,before);wrongPreview++;}
                WORKBENCH.recover(actor,menu,before);
                System.out.println(MARKER+"_WRONG id="+row.id()+" grid="+wrong.label()
                    +" preview="+WORKBENCH.key(preview)+" take="+(noPreview?"0":"NOT_ATTEMPTED")+" debit=0");
            }
            for(var v:variants){
                var outcome=lawful(actor,menu,row,expected,v);
                switch(outcome){
                    case PAID -> paid++;
                    case ABSENT_NO_DEBIT -> absent++;
                    case OTHER_PREVIEW_NOT_TAKEN -> other++;
                }
            }
            boolean pass=paid==row.lawful()&&rejected==7;
            String verdict=pass?"PASS":(other>0||wrongPreview>0?"OTHER_PREVIEW_NOT_TAKEN":"SOURCE_ACQUISITION_RED");
            System.out.println(MARKER+"_SUMMARY id="+row.id()+" lawful="+variants.size()+" actualPaid="+paid
                +" absentNoDebit="+absent+" otherPreview="+other+" negative="+wrongs.size()+" negativeNoDebit="+rejected
                +" negativePreview="+wrongPreview+" controlsPaid=2 suppliedComponents=true result="+verdict);
            check(pass,"ordinary Battery Box source acquisition "+row.id()+" "+verdict);
            h.succeed();
        } finally {B04FilterTestSupport.closePlayer(actor);}
    }

    private static List<ItemStack> canonical(Row row){
        // WCW/WCW/XMX, no tool, all nine slots contain one solid.
        return List.of(wire(row.wire()),cable(row.cable()),wire(row.wire()),
            wire(row.wire()),cable(row.cable()),wire(row.wire()),
            component(30300+row.tier()),WORKBENCH.typed(row.casing(),"casing_machine"),component(30300+row.tier()));
    }

    private static List<Variant> variants(Row row,List<ItemStack> canonical){
        var variants=new ArrayList<Variant>();
        variants.add(new Variant("canonical",canonical));
        for(int slot:new int[]{6,8})for(int tier=row.tier()+1;tier<=6;tier++)
            variants.add(new Variant("circuit-"+(30300+tier)+"-slot-"+slot,
                replace(canonical,slot,component(30300+tier))));
        if(row.tier()==2){
            for(int slot:WIRE_SLOTS)variants.add(new Variant("annealed-wire-slot-"+slot,
                replace(canonical,slot,wire(28400))));
            for(int slot:CABLE_SLOTS)variants.add(new Variant("annealed-cable-slot-"+slot,
                replace(canonical,slot,cable(28416))));
        }
        return variants;
    }

    private static List<Wrong> wrongs(Row row,List<ItemStack> canonical){
        var wrongs=List.of(
            new Wrong("insulated-in-bare-slot",0,cable(row.cable())),
            new Wrong("bare-in-insulated-slot",1,wire(row.wire())),
            new Wrong("wrong-wire-thickness",0,wire(row.wire()+1)),
            new Wrong("wrong-cable-thickness",1,cable(row.cable()+1)),
            new Wrong("double-rather-than-ordinary-casing",7,WORKBENCH.typed(row.casing(),"casing_machine_double")),
            new Wrong("lower-circuit-or-board",6,component(row.tier()==1?30201:30300+row.tier()-1)),
            new Wrong("missing-first-wire",0,ItemStack.EMPTY));
        for(var w:wrongs)WORKBENCH.fixture(!ItemStack.matches(canonical.get(w.slot()),w.replacement()),"distinct physical wrong "+w.label());
        return wrongs;
    }

    private static List<ItemStack> replace(List<ItemStack> old,int slot,ItemStack replacement){
        var result=new ArrayList<ItemStack>(old.stream().map(ItemStack::copy).toList());
        result.set(slot,replacement);
        return result;
    }

    private static Outcome lawful(ServerPlayer actor,CraftingMenu menu,Row row,ItemStack expected,Variant v){
        var before=WORKBENCH.transfer(actor,menu,v.grid());
        Outcome outcome;
        if(menu.getSlot(0).getItem().isEmpty()){
            WORKBENCH.emptyTake(actor,menu,before);WORKBENCH.recover(actor,menu,before);outcome=Outcome.ABSENT_NO_DEBIT;
        } else if(WORKBENCH.matchesResult(menu,expected)){
            WORKBENCH.actualPay(actor,menu,before,expected,Map.of(),9);outcome=Outcome.PAID;
        } else {
            System.out.println(MARKER+"_OTHER id="+row.id()+" grid="+v.label()+" preview="+WORKBENCH.key(menu.getSlot(0).getItem()));
            WORKBENCH.unchanged(menu,before);WORKBENCH.recover(actor,menu,before);outcome=Outcome.OTHER_PREVIEW_NOT_TAKEN;
        }
        System.out.println(MARKER+"_LAWFUL id="+row.id()+" grid="+v.label()+" outcome="+outcome+
            " solidsPaid="+(outcome==Outcome.PAID?9:0)+" toolWear=0");
        return outcome;
    }

    private static ItemStack wire(int id){return WORKBENCH.item("transport/electric_wire/"+id);}
    private static ItemStack cable(int id){return WORKBENCH.item("transport/electric_cable/"+id);}
    private static ItemStack component(int id){return WORKBENCH.item("standalone_multi_item_technological_"+id);}

    private static void check(boolean ok,String detail){if(!ok)throw new GameTestAssertException(detail);}
}
