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

/** Pinned CO2 laser workbench acquisition only; registered CO2 emitters are supplied fixtures. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03ElectricCo2LaserAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B03_ELECTRIC_CO2_LASER_ACQUISITION";
    private static final B03AcquisitionWorkbenchTestSupport WORKBENCH = new B03AcquisitionWorkbenchTestSupport(MARKER);
    private record Row(int id,int tier,String casing,String shape,int cable,int wrongCable,int solids,int lawful) {}
    private record Variant(String label,List<ItemStack> grid) {}
    private record Wrong(String label,int slot,ItemStack replacement) {}
    private enum Outcome { PAID, ABSENT_NO_DEBIT, OTHER_PREVIEW_NOT_TAKEN }
    private static final Row[] ROWS = {
        new Row(10101,1,"steel_galvanized"," L "+" W "+"CMC",28066,28067,5,11),
        new Row(10102,2,"aluminium","L L"+"W W"+"CMC",28366,28367,7,11),
        new Row(10103,3,"stainless_steel","LLL"+"WWW"+"CMC",28716,28717,9,7),
        new Row(10104,4,"chromium","L L"+"LWL"+"CMC",29019,29016,8,5),
        new Row(10105,5,"titanium","LLL"+"LWL"+"CMC",29269,29266,9,3)
    };

    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void electricCo2LaserExistingHeaterPaidControl(GameTestHelper h){WORKBENCH.positive(h,true);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void electricCo2LaserExistingBronzeLathePaidControl(GameTestHelper h){WORKBENCH.positive(h,false);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void electricCo2Laser10101ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[0]);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void electricCo2Laser10102ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[1]);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void electricCo2Laser10103ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[2]);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void electricCo2Laser10104ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[3]);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void electricCo2Laser10105ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[4]);}

    private static void diagnose(GameTestHelper h,Row row){
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        try {
            var menu=WORKBENCH.open(h,actor);
            // A target cannot inherit a pass from another GameTest world or process.
            WORKBENCH.paidControl(actor,menu,true,"target-"+row.id());
            WORKBENCH.paidControl(actor,menu,false,"target-"+row.id());
            var expected=WORKBENCH.item("machine/laser_chain/"+row.id());
            var canonical=canonical(row);
            var variants=variants(row,canonical);
            var wrongs=wrongs(row,canonical);
            check(variants.size()==row.lawful()&&wrongs.size()==6,"bounded source sample count");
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
            boolean pass=paid==row.lawful()&&rejected==6;
            String verdict=pass?"PASS":(other>0||wrongPreview>0?"OTHER_PREVIEW_NOT_TAKEN":"SOURCE_ACQUISITION_RED");
            System.out.println(MARKER+"_SUMMARY id="+row.id()+" lawful="+variants.size()+" actualPaid="+paid
                +" absentNoDebit="+absent+" otherPreview="+other+" negative="+wrongs.size()+" negativeNoDebit="+rejected
                +" negativePreview="+wrongPreview+" controlsPaid=2 suppliedCO2Emitter=true result="+verdict);
            check(pass,"electric CO2 Laser source acquisition "+row.id()+" "+verdict);
            h.succeed();
        } finally {B04FilterTestSupport.closePlayer(actor);}
    }

    private static List<ItemStack> canonical(Row row){
        var grid=new ArrayList<ItemStack>(9);
        for(int i=0;i<row.shape().length();i++){
            grid.add(switch(row.shape().charAt(i)){
                case 'L' -> component(11008);
                case 'W' -> cable(row.cable());
                case 'C' -> component(30300+row.tier());
                case 'M' -> WORKBENCH.typed(row.casing(),"casing_machine");
                case ' ' -> ItemStack.EMPTY;
                default -> throw new IllegalStateException("Unknown source shape token");
            });
        }
        check(grid.size()==9&&grid.stream().filter(s->!s.isEmpty()).count()==row.solids(),"exact source shape solid count");
        return grid;
    }

    private static List<Variant> variants(Row row,List<ItemStack> canonical){
        var v=new ArrayList<Variant>();
        v.add(new Variant("canonical",canonical));
        for(int slot:new int[]{6,8}){
            check(row.shape().charAt(slot)=='C',"source circuit occurrence "+slot);
            for(int tier=row.tier()+1;tier<=6;tier++)
                v.add(new Variant("circuit-"+(30300+tier)+"-slot-"+slot,
                    replace(canonical,slot,component(30300+tier))));
        }
        if(row.tier()==2){
            for(int slot=0;slot<9;slot++)if(row.shape().charAt(slot)=='W')
                v.add(new Variant("annealed-copper-cable-slot-"+slot,replace(canonical,slot,cable(28416))));
        }
        return v;
    }

    private static List<Wrong> wrongs(Row row,List<ItemStack> canonical){
        int emitter=row.shape().indexOf('L');
        int wire=row.shape().indexOf('W');
        var wrongs=List.of(
            new Wrong("CO-emitter",emitter,component(11007)),
            new Wrong("HeNe-emitter",emitter,component(11006)),
            new Wrong("missing-CO2-emitter",emitter,ItemStack.EMPTY),
            new Wrong("double-rather-than-ordinary-casing",7,WORKBENCH.typed(row.casing(),"casing_machine_double")),
            new Wrong("wrong-cable-thickness",wire,cable(row.wrongCable())),
            new Wrong("lower-circuit-or-board",6,component(row.tier()==1?30201:30300+row.tier()-1)));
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
            WORKBENCH.actualPay(actor,menu,before,expected,Map.of(),row.solids());outcome=Outcome.PAID;
        } else {
            System.out.println(MARKER+"_OTHER id="+row.id()+" grid="+v.label()+" preview="+WORKBENCH.key(menu.getSlot(0).getItem()));
            WORKBENCH.unchanged(menu,before);WORKBENCH.recover(actor,menu,before);outcome=Outcome.OTHER_PREVIEW_NOT_TAKEN;
        }
        System.out.println(MARKER+"_LAWFUL id="+row.id()+" grid="+v.label()+" outcome="+outcome+
            " solidsPaid="+(outcome==Outcome.PAID?row.solids():0)+" toolWear=0");
        return outcome;
    }

    private static ItemStack cable(int id){return WORKBENCH.item("transport/electric_cable/"+id);}
    private static ItemStack component(int id){return WORKBENCH.item("standalone_multi_item_technological_"+id);}

    private static void check(boolean ok,String detail){if(!ok)throw new GameTestAssertException(detail);}
}
