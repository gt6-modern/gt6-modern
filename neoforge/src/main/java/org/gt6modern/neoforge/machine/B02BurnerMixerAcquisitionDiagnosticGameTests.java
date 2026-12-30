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
public final class B02BurnerMixerAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final Map<Integer,Integer> COSTS = Map.of(6,400,8,800);
    private record Row(int id,String material,String plate){
        List<String> ownMaterials(){return material.equals("steel")?List.of("steel","knightmetal","meteoric_steel"):List.of(material);}
    }
    private record Wrong(String label,int slot,ItemStack replacement){}
    private enum Outcome { PAID, ABSENT_NO_DEBIT, OTHER_PREVIEW_NOT_TAKEN }
    private static final Row[] ROWS={
        new Row(20521,"bronze","plate"),new Row(20522,"steel","plate_double"),
        new Row(20523,"titanium","plate_triple"),new Row(20524,"tungstensteel","plate_quadruple")
    };

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void burnerMixerExistingBronzeMechanicalMixerControl(GameTestHelper h){positive(h,false);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void burnerMixerExistingSteelMechanicalMixerControl(GameTestHelper h){positive(h,true);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void burnerMixer20521ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[0]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void burnerMixer20522ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[1]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void burnerMixer20523ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[2]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void burnerMixer20524ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[3]);}

    private static void positive(GameTestHelper h,boolean steel){
        var actor=actor(h);
        try{
            var menu=open(h,actor);
            paidMechanicalMixerControl(actor,menu,steel,"standalone");
            h.succeed();
        } finally {B04FilterTestSupport.closePlayer(actor);}
    }

    private static void paidMechanicalMixerControl(ServerPlayer actor,CraftingMenu menu,boolean steel,String context){
        int id=steel?20182:20181;
        String mat=steel?"steel":"bronze",plate=steel?"plate_double":"plate";
        // Independent existing Mechanical Mixer source: stainless plates and rotor, not Invar.
        var grid=grid(actor,mat,mat,"stainless_steel",plate);
        var before=transfer(actor,menu,grid);
        var expected=machine(id);
        fixture(matchesResult(menu,expected),"existing Mechanical Mixer "+id+" positive preview");
        actualPay(actor,menu,before,expected,COSTS);
        System.out.println("B02_BURNER_MIXER_ACQUISITION_CONTROL id="+id+" context="+context
            +" actualPaid=1 solidsConsumed=7 hammerWear=400 wrenchWear=800 repeatTake=0 result=PASS");
    }

    private static void requireBothPaidControls(ServerPlayer actor,CraftingMenu menu,Row row){
        String context="target-"+row.id();
        try{
            paidMechanicalMixerControl(actor,menu,false,context);
            paidMechanicalMixerControl(actor,menu,true,context);
        }catch(GameTestAssertException failure){
            fixture(false,context+" prerequisite Mechanical Mixer payment failed: "+failure.getMessage());
        }
    }

    private static void diagnose(GameTestHelper h,Row row){
        var actor=actor(h);
        try{
            var menu=open(h,actor);
            requireBothPaidControls(actor,menu,row);
            var expected=machine(row.id());
            int rejected=0,wrongPreview=0,paid=0,absent=0,other=0;
            var wrongs=List.of(
                new Wrong("copper-plate-0",0,typed("copper",row.plate())),
                new Wrong("copper-plate-2",2,typed("copper",row.plate())),
                new Wrong("copper-plate-3",3,typed("copper",row.plate())),
                new Wrong("copper-plate-5",5,typed("copper",row.plate())),
                new Wrong("wrong-invar-thickness-0",0,typed("invar",row.plate().equals("plate")?"plate_double":"plate")),
                new Wrong("wrong-casing-material-1",1,typed(row.material().equals("bronze")?"steel":"bronze","casing_machine")),
                new Wrong("own-double-casing-1",1,typed(row.material(),"casing_machine_double")),
                new Wrong("copper-stick-7",7,typed("copper","stick")),
                new Wrong("own-long-stick-7",7,typed(row.material(),"stick_long")),
                new Wrong("bronze-rotor-4",4,typed("bronze","rotor")),
                new Wrong("screwdriver-not-hammer-6",6,physicalTool(actor,"iron_screwdriver")),
                new Wrong("screwdriver-not-wrench-8",8,physicalTool(actor,"iron_screwdriver")));
            for(var wrong:wrongs){
                var candidate=grid(actor,row.material(),row.material(),"invar",row.plate());
                fixture(!ItemStack.matches(candidate.get(wrong.slot()),wrong.replacement()),"distinct actual wrong "+wrong.label());
                candidate.set(wrong.slot(),wrong.replacement());
                if(negative(actor,menu,row,candidate,wrong.label()))rejected++;
                else wrongPreview++;
            }
            for(String casing:row.ownMaterials())for(String stick:row.ownMaterials()){
                var candidate=grid(actor,casing,stick,"invar",row.plate());
                var outcome=lawful(actor,menu,row,expected,candidate,"casing-"+casing+"/stick-"+stick);
                switch(outcome){
                    case PAID -> paid++;
                    case ABSENT_NO_DEBIT -> absent++;
                    case OTHER_PREVIEW_NOT_TAKEN -> other++;
                }
            }
            int lawfulExpected=row.ownMaterials().size()*row.ownMaterials().size();
            fixture(paid+absent+other==lawfulExpected&&wrongs.size()==12&&rejected+wrongPreview==12,"bounded physical sample cardinality");
            boolean pass=paid==lawfulExpected&&rejected==12;
            String verdict=pass?"PASS":other>0||wrongPreview>0?"OTHER_PREVIEW_NOT_TAKEN":"SOURCE_ACQUISITION_RED";
            System.out.println("B02_BURNER_MIXER_ACQUISITION_SUMMARY id="+row.id()+" material="+row.material()
                +" fixedInvarPlate="+row.plate()+" lawful="+lawfulExpected+" actualPaid="+paid+" absentNoDebit="+absent
                +" otherPreview="+other+" negative=12 negativeNoDebit="+rejected+" negativePreview="+wrongPreview+" result="+verdict);
            check(pass,"Burner Mixer source acquisition "+row.id()+" "+verdict);h.succeed();
        } finally {B04FilterTestSupport.closePlayer(actor);}
    }
    private static boolean negative(ServerPlayer actor,CraftingMenu menu,Row row,List<ItemStack> grid,String label){
        var before=transfer(actor,menu,grid);
        boolean noPreview=menu.getSlot(0).getItem().isEmpty();
        String preview=key(menu.getSlot(0).getItem());
        if(noPreview)emptyTake(actor,menu,before);
        else unchanged(menu,before);
        recover(actor,menu,before);
        System.out.println("B02_BURNER_MIXER_ACQUISITION_WRONG id="+row.id()+" grid="+label
            +" preview="+preview+" take="+(noPreview?"0":"NOT_ATTEMPTED")+" debit=0 actualRecovery=9");
        return noPreview;
    }

    private static ArrayList<ItemStack> grid(ServerPlayer actor,String casing,String stick,String stock,String plate){
        return new ArrayList<>(List.of(typed(stock,plate),typed(casing,"casing_machine"),typed(stock,plate),
            typed(stock,plate),typed(stock,"rotor"),typed(stock,plate),physicalTool(actor,"iron_hardhammer"),
            typed(stick,"stick"),physicalTool(actor,"iron_wrench")));
    }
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
        System.out.println("B02_BURNER_MIXER_ACQUISITION_LAWFUL id="+row.id()+" grid="+label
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
        if(!ok){System.out.println("B02_BURNER_MIXER_ACQUISITION_FIXTURE_BLOCKED "+detail);
            throw new GameTestAssertException("FIXTURE_OR_COVERAGE_BLOCKED: "+detail);}
    }
    private static void boundary(boolean ok,String detail){
        if(!ok){System.out.println("B02_BURNER_MIXER_ACQUISITION_PAYMENT_BOUNDARY "+detail);
            throw new GameTestAssertException("PAYMENT_OR_RECOVERY_BOUNDARY: "+detail);}
    }
    private static void check(boolean ok,String detail){if(!ok)throw new GameTestAssertException(detail);}
}
