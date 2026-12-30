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

/** Pinned source acquisition: physical supplied inputs, actual survival workbench; not upstream manufacture or runtime. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02RoastingOvenAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final Map<Integer,Integer> COSTS = Map.of(0,800,2,400);
    private record Row(int id,String material,int pipe) {
        List<String> casings(){return material.equals("steel")?List.of("steel","knightmetal","meteoric_steel"):List.of(material);}
    }
    private record Wrong(String label,int slot,ItemStack replacement){}
    private enum Outcome { PAID, ABSENT_NO_DEBIT, OTHER_PREVIEW_NOT_TAKEN }
    private static final Row[] ROWS = {
        new Row(20171,"steel",26142),new Row(20172,"invar",26402),
        new Row(20173,"titanium",26182),new Row(20174,"tungsten_carbide",26242)
    };

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void roastingOvenExistingSteelDryerAcquisitionControl(GameTestHelper h){positive(h,false);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void roastingOvenExistingSteelSmelterAcquisitionControl(GameTestHelper h){positive(h,true);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void roastingOven20171ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[0]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void roastingOven20172ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[1]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void roastingOven20173ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[2]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void roastingOven20174ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[3]);}

    private static void positive(GameTestHelper h,boolean smelter){
        var actor=actor(h);
        try {
            var menu=open(h,actor);
            paidControl(actor,menu,smelter,"standalone");
            h.succeed();
        } finally {B04FilterTestSupport.closePlayer(actor);}
    }
    private static void paidControl(ServerPlayer actor,CraftingMenu menu,boolean smelter,String context){
        int id=smelter?20241:20311;
        var grid=List.of(physicalTool(actor,"iron_wrench"),
            smelter?item("gt6modern:machine/tool_machine/1024"):pipe(26142),
            physicalTool(actor,"iron_hardhammer"),smelter?pipe(26142):brick(),
            typed("steel","casing_machine"),smelter?pipe(26142):brick(),
            brick(),typed("copper","plate_double"),brick());
        var before=transfer(actor,menu,grid);
        var expected=machine(id);
        fixture(matchesResult(menu,expected),"existing Steel "+(smelter?"Smelter":"Dryer")+" "+id+" positive preview");
        actualPay(actor,menu,before,expected,COSTS);
        System.out.println("B02_ROASTING_OVEN_ACQUISITION_CONTROL id="+id+" context="+context
            +" actualPaid=1 solidsConsumed=7 wrenchWear=800 hammerWear=400 repeatTake=0 result=PASS");
    }
    private static void requireBothPaidControls(ServerPlayer actor,CraftingMenu menu,Row row){
        String context="target-"+row.id();
        try {
            paidControl(actor,menu,false,context);
            paidControl(actor,menu,true,context);
        } catch(GameTestAssertException failure){
            fixture(false,context+" prerequisite actual Dryer/Smelter payment failed: "+failure.getMessage());
        }
    }

    private static void diagnose(GameTestHelper h,Row row){
        var actor=actor(h);
        try {
            var menu=open(h,actor);
            requireBothPaidControls(actor,menu,row);
            var expected=machine(row.id());
            int rejected=0,wrongPreview=0,paid=0,absent=0,other=0;
            var wrongs=List.of(
                new Wrong("bronze-medium-pipe-1",1,pipe(26122)),
                new Wrong("bronze-medium-pipe-3",3,pipe(26122)),
                new Wrong("bronze-medium-pipe-5",5,pipe(26122)),
                new Wrong("bronze-ordinary-casing-4",4,typed("bronze","casing_machine")),
                new Wrong("own-double-casing-4",4,typed(row.material(),"casing_machine_double")),
                new Wrong("copper-ordinary-plate-7",7,typed("copper","plate")),
                new Wrong("bronze-double-plate-7",7,typed("bronze","plate_double")),
                new Wrong("screwdriver-not-wrench-0",0,physicalTool(actor,"iron_screwdriver")),
                new Wrong("screwdriver-not-hammer-2",2,physicalTool(actor,"iron_screwdriver")),
                new Wrong("stone-not-bricks-6",6,new ItemStack(Items.STONE)),
                new Wrong("stone-not-bricks-8",8,new ItemStack(Items.STONE)));
            for(var wrong:wrongs){
                var candidate=grid(actor,row,row.material(),"copper");
                fixture(!ItemStack.matches(candidate.get(wrong.slot()),wrong.replacement()),"distinct actual wrong "+wrong.label());
                candidate.set(wrong.slot(),wrong.replacement());
                if(negative(actor,menu,row,candidate,wrong.label()))rejected++;
                else wrongPreview++;
            }
            var reversed=grid(actor,row,row.material(),"copper");
            fixture(!ItemStack.matches(reversed.get(0),reversed.get(2)),"distinct actual source tools");
            java.util.Collections.swap(reversed,0,2);
            if(negative(actor,menu,row,reversed,"reversed-actual-tools-0-2"))rejected++;
            else wrongPreview++;
            for(String casing:row.casings())for(String copper:List.of("copper","annealed_copper")){
                String label=casing+"/"+copper;
                var outcome=lawful(actor,menu,row,expected,grid(actor,row,casing,copper),label);
                switch(outcome){
                    case PAID -> paid++;
                    case ABSENT_NO_DEBIT -> absent++;
                    case OTHER_PREVIEW_NOT_TAKEN -> other++;
                }
            }
            int lawfulExpected=row.casings().size()*2;
            fixture(paid+absent+other==lawfulExpected&&wrongs.size()+1==12&&rejected+wrongPreview==12,
                "finite source sample cardinality");
            boolean pass=paid==lawfulExpected&&rejected==12;
            String verdict=pass?"PASS":other>0||wrongPreview>0?"OTHER_PREVIEW_NOT_TAKEN":"SOURCE_ACQUISITION_RED";
            System.out.println("B02_ROASTING_OVEN_ACQUISITION_SUMMARY id="+row.id()+" material="+row.material()
                +" mediumPipe="+row.pipe()+" lawful="+lawfulExpected+" actualPaid="+paid+" absentNoDebit="+absent
                +" otherPreview="+other+" negative=12 negativeNoDebit="+rejected+" negativePreview="+wrongPreview
                +" result="+verdict);
            check(pass,"Roasting Oven source acquisition "+row.id()+" "+verdict);
            h.succeed();
        } finally {B04FilterTestSupport.closePlayer(actor);}
    }
    private static boolean negative(ServerPlayer actor,CraftingMenu menu,Row row,List<ItemStack> grid,String label){
        var before=transfer(actor,menu,grid);
        boolean noPreview=menu.getSlot(0).getItem().isEmpty();
        String preview=key(menu.getSlot(0).getItem());
        if(noPreview)emptyTake(actor,menu,before);
        else unchanged(menu,before);
        recover(actor,menu,before);
        System.out.println("B02_ROASTING_OVEN_ACQUISITION_WRONG id="+row.id()+" grid="+label
            +" preview="+preview+" take="+(noPreview?"0":"NOT_ATTEMPTED")+" debit=0 actualRecovery=9");
        return noPreview;
    }

    private static ArrayList<ItemStack> grid(ServerPlayer actor,Row row,String casing,String copper){
        return new ArrayList<>(List.of(physicalTool(actor,"iron_wrench"),pipe(row.pipe()),physicalTool(actor,"iron_hardhammer"),
            pipe(row.pipe()),typed(casing,"casing_machine"),pipe(row.pipe()),brick(),typed(copper,"plate_double"),brick()));
    }
    private static ItemStack brick(){return new ItemStack(Items.BRICKS);}
    private static ItemStack pipe(int id){return item("gt6modern:transport/fluid_pipe/"+id);}
    private static ItemStack machine(int id){
        var stack=item("gt6modern:machine/basic_processing/"+id);
        fixture(stack.getItem() instanceof net.minecraft.world.item.BlockItem,"physical registered exact machine block item "+id);
        return stack;
    }

    private static Outcome lawful(ServerPlayer actor,CraftingMenu menu,Row row,ItemStack expected,
                                  List<ItemStack> grid,String label){
        var before=transfer(actor,menu,grid);
        var preview=menu.getSlot(0).getItem();
        Outcome outcome;
        if(preview.isEmpty()){
            emptyTake(actor,menu,before);recover(actor,menu,before);outcome=Outcome.ABSENT_NO_DEBIT;
        } else if(matchesResult(menu,expected)){
            actualPay(actor,menu,before,expected,COSTS);outcome=Outcome.PAID;
        } else {
            unchanged(menu,before);recover(actor,menu,before);outcome=Outcome.OTHER_PREVIEW_NOT_TAKEN;
        }
        System.out.println("B02_ROASTING_OVEN_ACQUISITION_LAWFUL id="+row.id()+" grid="+label
            +" outcome="+outcome+" solidsPaid="+(outcome==Outcome.PAID?7:0)
            +" hammerWear="+(outcome==Outcome.PAID?400:0)+" wrenchWear="+(outcome==Outcome.PAID?800:0));
        return outcome;
    }

    private static ServerPlayer actor(GameTestHelper h){
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        fixture(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()
            &&actor.connection!=null&&actor.mayBuild(),"ordinary connected noncreative survival actor");
        return actor;
    }
    private static CraftingMenu open(GameTestHelper h,ServerPlayer actor){
        try{return bench(h,actor);}
        catch(GameTestAssertException e){fixture(false,"real workbench fixture: "+e.getMessage());throw e;}
    }
    private static boolean matchesResult(CraftingMenu menu,ItemStack expected){
        var preview=menu.getSlot(0).getItem();return preview.is(expected.getItem())&&preview.getCount()==1;
    }
    private static List<ItemStack> transfer(ServerPlayer actor,CraftingMenu menu,List<ItemStack> grid){
        fixture(menu.getCarried().isEmpty()&&grid.size()==9,"ready actual workbench");
        var before=grid.stream().map(ItemStack::copy).toList();
        for(int i=0;i<9;i++){
            fixture(menu.getSlot(i+1).getItem().isEmpty(),"empty craft destination "+i);
            var stack=grid.get(i);if(stack.isEmpty())continue;
            fixture(stack.getCount()==1,"one registered physical ingredient "+i);
            menu.setCarried(stack);menu.clicked(i+1,0,ClickType.PICKUP,actor);
            fixture(menu.getCarried().isEmpty()&&ItemStack.matches(before.get(i),menu.getSlot(i+1).getItem()),
                "actual cursor placement "+i);
        }
        unchanged(menu,before);return before;
    }
    private static void emptyTake(ServerPlayer actor,CraftingMenu menu,List<ItemStack> before){
        unchanged(menu,before);menu.clicked(0,0,ClickType.PICKUP,actor);
        boundary(menu.getCarried().isEmpty(),"empty actual TAKE yielded an item");
        unchanged(menu,before);
    }
    private static void unchanged(CraftingMenu menu,List<ItemStack> before){
        for(int i=0;i<9;i++)boundary(ItemStack.matches(before.get(i),menu.getSlot(i+1).getItem()),
            "actual preview or TAKE debited slot "+i);
    }
    private static void recover(ServerPlayer actor,CraftingMenu menu,List<ItemStack> before){
        for(int i=0;i<9;i++){
            boundary(menu.getCarried().isEmpty(),"empty recovery cursor");
            if(before.get(i).isEmpty()){
                boundary(menu.getSlot(i+1).getItem().isEmpty(),"expected empty grid "+i);continue;
            }
            menu.clicked(i+1,0,ClickType.PICKUP,actor);
            var actual=menu.getCarried();
            boundary(ItemStack.matches(before.get(i),actual)&&menu.getSlot(i+1).getItem().isEmpty(),
                "actual physical cursor recovery slot "+i);
            menu.setCarried(ItemStack.EMPTY);
        }
    }
    private static void actualPay(ServerPlayer actor,CraftingMenu menu,List<ItemStack> before,
                                  ItemStack expected,Map<Integer,Integer> costs){
        unchanged(menu,before);
        menu.clicked(0,0,ClickType.PICKUP,actor);
        var actual=menu.getCarried();
        boundary(actual.is(expected.getItem())&&actual.getCount()==1,"actual exact result TAKE1 "+key(expected));
        // Keep the real returned result separate from the workbench; never insert a replacement.
        menu.setCarried(ItemStack.EMPTY);
        var remaining=new ArrayList<ItemStack>(9);
        for(int i=0;i<9;i++){
            var current=menu.getSlot(i+1).getItem();
            if(costs.containsKey(i)){
                var old=ToolItemStateAdapter.read(before.get(i));
                var now=ToolItemStateAdapter.read(current);
                boundary(old.isPresent()&&now.isPresent()&&current.is(before.get(i).getItem())&&current.getCount()==1
                    &&old.get().use(costs.get(i),true).equals(now),"exact typed tool remainder "+i);
            } else boundary(current.isEmpty(),"solid component not consumed "+i);
            remaining.add(current.copy());
        }
        boundary(menu.getSlot(0).getItem().isEmpty(),"repeat preview after legal TAKE");
        emptyTake(actor,menu,remaining);recover(actor,menu,remaining);
    }
    private static ItemStack typed(String material,String kind){
        try{
            var stack=form(material,kind);
            fixture(!stack.isEmpty()&&stack.getCount()==1,"physical supplied form "+material+"/"+kind);
            return stack;
        }catch(IllegalArgumentException e){fixture(false,"unsupported actual supplied form "+material+"/"+kind);throw e;}
    }
    private static ItemStack physicalTool(ServerPlayer actor,String name){
        try{
            var stack=tool(actor,name);
            fixture(!stack.isEmpty()&&stack.getCount()==1&&ToolItemStateAdapter.read(stack).isPresent(),"physical supplied tool "+name);
            return stack;
        }catch(java.util.NoSuchElementException e){fixture(false,"registered supplied tool unavailable "+name);throw e;}
    }
    private static ItemStack item(String path){
        var id=ResourceLocation.parse(path);var item=BuiltInRegistries.ITEM.get(id);
        fixture(item!=Items.AIR&&BuiltInRegistries.ITEM.getKey(item).equals(id),"registered exact target "+id);
        return new ItemStack(item);
    }
    private static String key(ItemStack stack){return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();}
    private static void fixture(boolean ok,String detail){
        if(!ok){System.out.println("B02_ROASTING_OVEN_ACQUISITION_FIXTURE_BLOCKED "+detail);
            throw new GameTestAssertException("FIXTURE_OR_COVERAGE_BLOCKED: "+detail);}
    }
    private static void boundary(boolean ok,String detail){
        if(!ok){System.out.println("B02_ROASTING_OVEN_ACQUISITION_PAYMENT_BOUNDARY "+detail);
            throw new GameTestAssertException("PAYMENT_OR_RECOVERY_BOUNDARY: "+detail);}
    }
    private static void check(boolean ok,String detail){if(!ok)throw new GameTestAssertException(detail);}
}
