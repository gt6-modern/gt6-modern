// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.bench;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.form;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.tool;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Pinned Loader L894 ordinary Battery Box LV–IV workbench acquisition; components are supplied fixtures. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03SmallBatteryBoxAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B03_SMALL_BATTERY_BOX_ACQUISITION";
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
    public void smallBatteryBoxExistingHeaterPaidControl(GameTestHelper h){positive(h,true);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void smallBatteryBoxExistingBronzeLathePaidControl(GameTestHelper h){positive(h,false);}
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

    private static void positive(GameTestHelper h,boolean heater){
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        try {
            var menu=open(h,actor);
            paidControl(actor,menu,heater,"standalone");
            h.succeed();
        } finally {B04FilterTestSupport.closePlayer(actor);}
    }

    private static void paidControl(ServerPlayer actor,CraftingMenu menu,boolean heater,String context){
        int id=heater?10001:20041;
        try {
            List<ItemStack> grid;
            if(heater){
                var screw=typed("steel_galvanized","screw");
                var wire=item("transport/electric_wire/28350");
                grid=List.of(screw.copy(),wire.copy(),screw.copy(),wire.copy(),
                    typed("steel_galvanized","casing_machine_double"),wire.copy(),
                    screw.copy(),wire.copy(),physicalTool(actor));
            } else {
                grid=List.of(typed("bronze","screw"),typed("diamond","plate_gem_tiny"),
                    typed("bronze","gear_gt_small"),physicalTool(actor),
                    typed("bronze","casing_machine_double"),typed("bronze","gear_gt"),
                    ItemStack.EMPTY,ItemStack.EMPTY,ItemStack.EMPTY);
            }
            var before=transfer(actor,menu,grid);
            var expected=item((heater?"machine/energy_converter/":"machine/basic_processing/")+id);
            fixture(matchesResult(menu,expected),"known source control preview "+id);
            actualPay(actor,menu,before,expected,Map.of(heater?8:3,400),heater?8:5);
            System.out.println(MARKER+"_CONTROL id="+id+" context="+context+
                " actualPaid=1 solidsConsumed="+(heater?8:5)+" screwdriverWear=400 repeatTake=0 result=PASS");
        } catch(GameTestAssertException failure){
            fixture(false,context+" real prerequisite "+id+" failed: "+failure.getMessage());
        }
    }

    private static void diagnose(GameTestHelper h,Row row){
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        try {
            var menu=open(h,actor);
            // A target cannot inherit a pass from another GameTest world or process.
            paidControl(actor,menu,true,"target-"+row.id());
            paidControl(actor,menu,false,"target-"+row.id());
            var expected=item("machine/battery_box/"+row.id());
            var canonical=canonical(row);
            var variants=variants(row,canonical);
            var wrongs=wrongs(row,canonical);
            fixture(variants.size()==row.lawful()&&wrongs.size()==7,"bounded source sample count");
            int paid=0,absent=0,other=0,rejected=0,wrongPreview=0;
            for(var wrong:wrongs){
                var altered=replace(canonical,wrong.slot(),wrong.replacement());
                var before=transfer(actor,menu,altered);
                var preview=menu.getSlot(0).getItem().copy();
                boolean noPreview=preview.isEmpty();
                if(noPreview){emptyTake(actor,menu,before);rejected++;}
                else {unchanged(menu,before);wrongPreview++;}
                recover(actor,menu,before);
                System.out.println(MARKER+"_WRONG id="+row.id()+" grid="+wrong.label()
                    +" preview="+key(preview)+" take="+(noPreview?"0":"NOT_ATTEMPTED")+" debit=0");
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
            component(30300+row.tier()),typed(row.casing(),"casing_machine"),component(30300+row.tier()));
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
            new Wrong("double-rather-than-ordinary-casing",7,typed(row.casing(),"casing_machine_double")),
            new Wrong("lower-circuit-or-board",6,component(row.tier()==1?30201:30300+row.tier()-1)),
            new Wrong("missing-first-wire",0,ItemStack.EMPTY));
        for(var w:wrongs)fixture(!ItemStack.matches(canonical.get(w.slot()),w.replacement()),"distinct physical wrong "+w.label());
        return wrongs;
    }

    private static List<ItemStack> replace(List<ItemStack> old,int slot,ItemStack replacement){
        var result=new ArrayList<ItemStack>(old.stream().map(ItemStack::copy).toList());
        result.set(slot,replacement);
        return result;
    }

    private static Outcome lawful(ServerPlayer actor,CraftingMenu menu,Row row,ItemStack expected,Variant v){
        var before=transfer(actor,menu,v.grid());
        Outcome outcome;
        if(menu.getSlot(0).getItem().isEmpty()){
            emptyTake(actor,menu,before);recover(actor,menu,before);outcome=Outcome.ABSENT_NO_DEBIT;
        } else if(matchesResult(menu,expected)){
            actualPay(actor,menu,before,expected,Map.of(),9);outcome=Outcome.PAID;
        } else {
            System.out.println(MARKER+"_OTHER id="+row.id()+" grid="+v.label()+" preview="+key(menu.getSlot(0).getItem()));
            unchanged(menu,before);recover(actor,menu,before);outcome=Outcome.OTHER_PREVIEW_NOT_TAKEN;
        }
        System.out.println(MARKER+"_LAWFUL id="+row.id()+" grid="+v.label()+" outcome="+outcome+
            " solidsPaid="+(outcome==Outcome.PAID?9:0)+" toolWear=0");
        return outcome;
    }

    private static CraftingMenu open(GameTestHelper h,ServerPlayer actor){
        fixture(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()&&actor.mayBuild()
            &&actor.connection!=null,"ordinary connected noncreative survival actor");
        try{return bench(h,actor);}
        catch(GameTestAssertException failure){fixture(false,"actual workbench: "+failure.getMessage());throw failure;}
    }

    private static boolean matchesResult(CraftingMenu menu,ItemStack expected){
        var preview=menu.getSlot(0).getItem();
        return preview.is(expected.getItem())&&preview.getCount()==1;
    }

    // Use the actual CraftingMenu cursor, not direct slot injection, to test payment and recovery.
    private static List<ItemStack> transfer(ServerPlayer actor,CraftingMenu menu,List<ItemStack> grid){
        fixture(grid.size()==9&&menu.getCarried().isEmpty(),"ready actual workbench");
        var before=grid.stream().map(ItemStack::copy).toList();
        for(int i=0;i<9;i++){
            fixture(menu.getSlot(i+1).getItem().isEmpty(),"empty destination "+i);
            if(before.get(i).isEmpty())continue;
            fixture(before.get(i).getCount()==1,"one registered physical ingredient "+i);
            menu.setCarried(before.get(i).copy());
            menu.clicked(i+1,0,ClickType.PICKUP,actor);
            fixture(menu.getCarried().isEmpty()&&ItemStack.matches(before.get(i),menu.getSlot(i+1).getItem()),
                "actual cursor placement "+i);
        }
        unchanged(menu,before);
        return before;
    }

    private static void unchanged(CraftingMenu menu,List<ItemStack> before){
        for(int i=0;i<9;i++)boundary(ItemStack.matches(before.get(i),menu.getSlot(i+1).getItem()),
            "actual preview or TAKE debited slot "+i);
    }
    private static void emptyTake(ServerPlayer actor,CraftingMenu menu,List<ItemStack> before){
        unchanged(menu,before);
        menu.clicked(0,0,ClickType.PICKUP,actor);
        boundary(menu.getCarried().isEmpty(),"empty actual TAKE yielded item");
        unchanged(menu,before);
    }
    private static void recover(ServerPlayer actor,CraftingMenu menu,List<ItemStack> before){
        for(int i=0;i<9;i++){
            boundary(menu.getCarried().isEmpty(),"empty recovery cursor");
            if(before.get(i).isEmpty()){
                boundary(menu.getSlot(i+1).getItem().isEmpty(),"expected empty recovery slot "+i);
                continue;
            }
            menu.clicked(i+1,0,ClickType.PICKUP,actor);
            boundary(ItemStack.matches(before.get(i),menu.getCarried())&&menu.getSlot(i+1).getItem().isEmpty(),
                "actual physical cursor recovery slot "+i);
            menu.setCarried(ItemStack.EMPTY);
        }
    }
    private static void actualPay(ServerPlayer actor,CraftingMenu menu,List<ItemStack> before,ItemStack expected,
                                  Map<Integer,Integer> costs,int expectedSolids){
        unchanged(menu,before);
        menu.clicked(0,0,ClickType.PICKUP,actor);
        var actual=menu.getCarried();
        boundary(actual.is(expected.getItem())&&actual.getCount()==1,"actual exact result TAKE1 "+key(expected));
        menu.setCarried(ItemStack.EMPTY);
        var remainder=new ArrayList<ItemStack>(9);
        int solids=0;
        for(int i=0;i<9;i++){
            var current=menu.getSlot(i+1).getItem();
            if(costs.containsKey(i)){
                var old=ToolItemStateAdapter.read(before.get(i));
                var now=ToolItemStateAdapter.read(current);
                boundary(old.isPresent()&&now.isPresent()&&current.is(before.get(i).getItem())
                    &&current.getCount()==1&&old.get().use(costs.get(i),true).equals(now),"typed tool remainder "+i);
            } else {
                boundary(current.isEmpty(),"unpaid or unexpected component remainder "+i);
                if(!before.get(i).isEmpty())solids++;
            }
            remainder.add(current.copy());
        }
        boundary(solids==expectedSolids,"actual paid solid count "+solids+" expected "+expectedSolids);
        boundary(menu.getSlot(0).getItem().isEmpty(),"repeat preview after source TAKE");
        emptyTake(actor,menu,remainder);
        recover(actor,menu,remainder);
    }

    private static ItemStack typed(String material,String kind){
        try {
            var stack=form(material,kind);
            fixture(!stack.isEmpty()&&stack.getCount()==1,"physical supplied form "+material+"/"+kind);
            return stack;
        } catch(IllegalArgumentException failure){fixture(false,"unsupported supplied form "+material+"/"+kind);throw failure;}
    }
    private static ItemStack physicalTool(ServerPlayer actor){
        try {
            var stack=tool(actor,"iron_screwdriver");
            fixture(!stack.isEmpty()&&stack.getCount()==1&&ToolItemStateAdapter.read(stack).isPresent(),"physical screwdriver");
            return stack;
        } catch(java.util.NoSuchElementException failure){fixture(false,"registered screwdriver unavailable");throw failure;}
    }
    private static ItemStack wire(int id){return item("transport/electric_wire/"+id);}
    private static ItemStack cable(int id){return item("transport/electric_cable/"+id);}
    private static ItemStack component(int id){return item("standalone_multi_item_technological_"+id);}
    private static ItemStack item(String path){
        var id=ResourceLocation.parse("gt6modern:"+path);
        var item=BuiltInRegistries.ITEM.get(id);
        fixture(item!=Items.AIR&&BuiltInRegistries.ITEM.getKey(item).equals(id),"registered exact item "+id);
        return new ItemStack(item);
    }
    private static String key(ItemStack stack){return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();}
    private static void fixture(boolean ok,String detail){
        if(!ok){
            System.out.println(MARKER+"_FIXTURE_BLOCKED "+detail);
            throw new GameTestAssertException("FIXTURE_OR_COVERAGE_BLOCKED: "+detail);
        }
    }
    private static void boundary(boolean ok,String detail){
        if(!ok){
            System.out.println(MARKER+"_PAYMENT_BOUNDARY "+detail);
            throw new GameTestAssertException("PAYMENT_OR_RECOVERY_BOUNDARY: "+detail);
        }
    }
    private static void check(boolean ok,String detail){if(!ok)throw new GameTestAssertException(detail);}
}
