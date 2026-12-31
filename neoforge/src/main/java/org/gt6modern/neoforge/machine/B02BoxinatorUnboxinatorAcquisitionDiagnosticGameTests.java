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
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Actual earned components and physical workbench; no packing/runtime or upstream stock manufacture claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02BoxinatorUnboxinatorAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER="B02_BOX_UNBOX_ACQUISITION";
    private static final List<String> TIERS=List.of("steel_galvanized","aluminium","stainless_steel","chromium","titanium");
    private static final List<Integer> CABLES=List.of(28066,28366,28716,29016,29266);
    private static final List<Integer> WIRES=List.of(28350,28351,28352,28403,28404);
    private static final List<String> MAGNETS=List.of("iron_magnetic","steel_magnetic","steel_magnetic","neodymium_magnetic","neodymium_magnetic");
    private record Row(int tier,boolean box){
        int id(){return (box?20581:20591)+tier;}
        int opposite(){return (box?20591:20581)+tier;}
        int wrench(){return box?0:1;}
        int piston(){return box?1:0;}
        int conveyor(){return box?4:3;}
        int circuit1(){return box?3:4;}
        int circuit2(){return box?6:7;}
        int casing(){return box?7:6;}
        int baseCircuit(){return 30301+tier;}
    }
    private record Parts(ItemStack piston,ItemStack conveyor,boolean earned){}
    private record Wrong(String label,int slot,ItemStack replacement){}
    private enum Outcome{PAID,ABSENT_NO_DEBIT,OTHER_PREVIEW_NOT_TAKEN}
    private record Observed(Outcome outcome,Parts recovered,boolean opposite){}

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void boxUnboxExistingIvPistonAcquisitionControl(GameTestHelper h){positive(h,false);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void boxUnboxExistingIvSlicerAcquisitionControl(GameTestHelper h){positive(h,true);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void boxinator20581ActualSourceAcquisition(GameTestHelper h){diagnose(h,new Row(0,true));}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void boxinator20582ActualSourceAcquisition(GameTestHelper h){diagnose(h,new Row(1,true));}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void boxinator20583ActualSourceAcquisition(GameTestHelper h){diagnose(h,new Row(2,true));}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void boxinator20584ActualSourceAcquisition(GameTestHelper h){diagnose(h,new Row(3,true));}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void boxinator20585ActualSourceAcquisition(GameTestHelper h){diagnose(h,new Row(4,true));}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void unboxinator20591ActualSourceAcquisition(GameTestHelper h){diagnose(h,new Row(0,false));}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void unboxinator20592ActualSourceAcquisition(GameTestHelper h){diagnose(h,new Row(1,false));}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void unboxinator20593ActualSourceAcquisition(GameTestHelper h){diagnose(h,new Row(2,false));}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void unboxinator20594ActualSourceAcquisition(GameTestHelper h){diagnose(h,new Row(3,false));}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void unboxinator20595ActualSourceAcquisition(GameTestHelper h){diagnose(h,new Row(4,false));}

    private static void positive(GameTestHelper h,boolean slicer){
        var actor=actor(h);
        try{
            var menu=open(h,actor);int tier=4;
            if(slicer){
                var parts=earnComponents(actor,menu,tier,"standalone-slicer");
                var grid=List.of(parts.piston(),typed(TIERS.get(tier),"stick"),physicalTool(actor,"iron_wrench"),
                    parts.conveyor(),typed(TIERS.get(tier),"casing_machine"),tech(30305),
                    ItemStack.EMPTY,ItemStack.EMPTY,ItemStack.EMPTY);
                paidExpected(actor,menu,grid,machine(20385),Map.of(2,800),"known IV Slicer");
                System.out.println(MARKER+"_CONTROL id=20385 actualPaid=1 actualEarnedMotors=3 actualEarnedPiston=1 actualEarnedConveyor=1"
                    +" actualEarnedComponentTransfers=2 paidParts=5 wrenchWear=800 repeatTake=0 result=PASS");
            }else{
                var motor=earnMotor(actor,menu,tier);var piston=earnPiston(actor,menu,tier,motor);
                fixture(ItemStack.matches(piston,tech(12065)),"actual IV Piston positive result");
                System.out.println(MARKER+"_CONTROL id=12065 actualPaid=1 actualEarnedMotors=1 earnedMotorTransfer=1"
                    +" paidParts=8 screwdriverWear=400 repeatTake=0 result=PASS");
            }
            h.succeed();
        }finally{B04FilterTestSupport.closePlayer(actor);}
    }

    private static void diagnose(GameTestHelper h,Row row){
        var actor=actor(h);
        try{
            var menu=open(h,actor);
            Parts parts=earnComponents(actor,menu,row.tier(),"target-"+row.id());
            var expected=machine(row.id());var opposite=machine(row.opposite());
            int wrongNoDebit=0,wrongPreview=0,oppositePreview=0,paid=0,absent=0,other=0;
            int earnedPaid=0,suppliedPaid=0;
            var wrongs=wrongs(actor,row);
            // Negatives run with the actual earned matching components. If a wrong substitutes
            // one of them, that original is retained separately; other actual stacks are recovered.
            for(var wrong:wrongs){
                var grid=grid(actor,row,parts,row.baseCircuit(),row.baseCircuit());
                fixture(!ItemStack.matches(grid.get(wrong.slot()),wrong.replacement()),"distinct registered wrong "+wrong.label());
                grid.set(wrong.slot(),wrong.replacement());
                var before=transfer(actor,menu,grid);
                boolean empty=menu.getSlot(0).getItem().isEmpty();
                boolean mirrored=matches(menu,opposite);
                String preview=key(menu.getSlot(0).getItem());
                if(empty){emptyTake(actor,menu,before);wrongNoDebit++;}
                else{unchanged(menu,before);wrongPreview++;if(mirrored)oppositePreview++;}
                var recovered=recover(actor,menu,before);
                parts=new Parts(wrong.slot()==row.piston()?parts.piston():recovered.get(row.piston()),
                    wrong.slot()==row.conveyor()?parts.conveyor():recovered.get(row.conveyor()),true);
                assertParts(row,parts);
                System.out.println(MARKER+"_WRONG id="+row.id()+" grid="+wrong.label()+" preview="+preview
                    +" oppositePreview="+mirrored+" take="+(empty?"0":"NOT_ATTEMPTED")+" debit=0 unchangedSlots=9"
                    +" recoveredMatchingEarnedPair=true");
            }
            var variants=new ArrayList<int[]>();variants.add(new int[]{row.baseCircuit(),row.baseCircuit()});
            for(int c=row.baseCircuit()+1;c<=30306;c++){
                variants.add(new int[]{c,row.baseCircuit()});variants.add(new int[]{row.baseCircuit(),c});
            }
            boolean actualEarnedTargetPaid=false;
            for(int v=0;v<variants.size();v++){
                if(parts==null){
                    fixture(actualEarnedTargetPaid&&v>0,"supplied alternative only after true earned target consumed");
                    parts=new Parts(tech(12061+row.tier()),tech(12041+row.tier()),false);
                }
                fixture(v!=0||parts.earned(),"canonical actual independently earned matching component pair");
                assertParts(row,parts);
                var circuits=variants.get(v);boolean earned=parts.earned();
                var observed=lawful(actor,menu,row,parts,expected,opposite,circuits[0],circuits[1]);
                if(observed.outcome()==Outcome.PAID){paid++;if(earned){earnedPaid++;actualEarnedTargetPaid=true;}else suppliedPaid++;}
                else if(observed.outcome()==Outcome.ABSENT_NO_DEBIT)absent++;
                else{other++;if(observed.opposite())oppositePreview++;}
                parts=observed.recovered();
            }
            int legalExpected=1+2*(30306-row.baseCircuit());
            fixture(variants.size()==legalExpected&&wrongs.size()==10&&wrongNoDebit+wrongPreview==10
                &&paid+absent+other==legalExpected,"finite physical sample cardinality");
            boolean pass=paid==legalExpected&&wrongNoDebit==10&&earnedPaid==1;
            String verdict=pass?"PASS":other>0||wrongPreview>0?"OTHER_PREVIEW_NOT_TAKEN":"SOURCE_ACQUISITION_RED";
            System.out.println(MARKER+"_SUMMARY id="+row.id()+" box="+row.box()+" lawful="+legalExpected+" actualPaid="+paid
                +" earnedPairPaidTargets="+earnedPaid+" suppliedPairPaidAlternates="+suppliedPaid+" absentNoDebit="+absent
                +" otherPreview="+other+" oppositePreview="+oppositePreview+" negative=10 negativeNoDebit="+wrongNoDebit
                +" negativePreview="+wrongPreview+" result="+verdict);
            if(!pass)throw new GameTestAssertException(MARKER+" "+row.id()+" "+verdict);
            h.succeed();
        }finally{B04FilterTestSupport.closePlayer(actor);}
    }

    private static Observed lawful(ServerPlayer actor,CraftingMenu menu,Row row,Parts parts,ItemStack expected,
                                   ItemStack opposite,int c1,int c2){
        var grid=grid(actor,row,parts,c1,c2);var before=transfer(actor,menu,grid);
        boolean mirrored=matches(menu,opposite);String preview=key(menu.getSlot(0).getItem());Outcome outcome;Parts recovered=null;
        if(menu.getSlot(0).getItem().isEmpty()){
            emptyTake(actor,menu,before);outcome=Outcome.ABSENT_NO_DEBIT;
        }else if(matches(menu,expected)){
            actualPay(actor,menu,before,expected,Map.of(row.wrench(),800));outcome=Outcome.PAID;
        }else{unchanged(menu,before);outcome=Outcome.OTHER_PREVIEW_NOT_TAKEN;}
        if(outcome!=Outcome.PAID){
            var remaining=recover(actor,menu,before);
            recovered=new Parts(remaining.get(row.piston()),remaining.get(row.conveyor()),parts.earned());
            assertParts(row,recovered);
        }
        System.out.println(MARKER+"_LAWFUL id="+row.id()+" circuit1="+c1+" circuit2="+c2+" preview="+preview
            +" oppositePreview="+mirrored+" matchingParts="+(parts.earned()?"ACTUALLY_EARNED":"SUPPLIED_ALTERNATE_AFTER_PAID")
            +" outcome="+outcome+" paidSolids="+(outcome==Outcome.PAID?5:0)+" wrenchWear="+(outcome==Outcome.PAID?800:0)
            +" actualPairRecovery="+(recovered!=null));
        return new Observed(outcome,recovered,mirrored);
    }

    private static ArrayList<ItemStack> grid(ServerPlayer actor,Row row,Parts parts,int c1,int c2){
        var result=new ArrayList<ItemStack>(java.util.Collections.nCopies(9,ItemStack.EMPTY));
        result.set(row.wrench(),physicalTool(actor,"iron_wrench"));result.set(row.piston(),parts.piston());
        result.set(row.conveyor(),parts.conveyor());result.set(row.casing(),typed(TIERS.get(row.tier()),"casing_machine"));
        result.set(row.circuit1(),tech(c1));result.set(row.circuit2(),tech(c2));
        return result;
    }
    private static List<Wrong> wrongs(ServerPlayer actor,Row row){
        int t=row.tier(),neighbor=t==0?1:t-1,lower=t==0?30201:30300+t;
        return List.of(new Wrong("adjacent-piston-tier",row.piston(),tech(12061+neighbor)),
            new Wrong("motor-not-piston",row.piston(),tech(12001+t)),
            new Wrong("adjacent-conveyor-tier",row.conveyor(),tech(12041+neighbor)),
            new Wrong("pump-not-conveyor",row.conveyor(),tech(12021+t)),
            new Wrong("bronze-casing",row.casing(),typed("bronze","casing_machine")),
            new Wrong("own-double-casing",row.casing(),typed(TIERS.get(t),"casing_machine_double")),
            new Wrong("lower-circuit-or-board-first",row.circuit1(),tech(lower)),
            new Wrong("lower-circuit-or-board-second",row.circuit2(),tech(lower)),
            new Wrong("hammer-not-wrench",row.wrench(),physicalTool(actor,"iron_hardhammer")),
            new Wrong("extra-physical-third-column",2,typed("bronze","stick")));
    }

    private static Parts earnComponents(ServerPlayer actor,CraftingMenu menu,int tier,String context){
        try{
            var a=earnMotor(actor,menu,tier);var b=earnMotor(actor,menu,tier);var c=earnMotor(actor,menu,tier);
            fixture(a!=b&&a!=c&&b!=c,"three separately returned actual Motor stacks");
            var piston=earnPiston(actor,menu,tier,a);
            var conveyor=earnConveyor(actor,menu,tier,b,c);
            fixture(ItemStack.matches(piston,tech(12061+tier))&&ItemStack.matches(conveyor,tech(12041+tier)),"actual exact earned pair");
            System.out.println(MARKER+"_EARNED_CONTROL context="+context+" motor="+(12001+tier)+" paidMotors=3"
                +" piston="+(12061+tier)+" conveyor="+(12041+tier)+" earnedMotorTransfers=3 actualPiston=1 actualConveyor=1 result=PASS");
            return new Parts(piston,conveyor,true);
        }catch(GameTestAssertException e){fixture(false,context+" prerequisite paid components: "+e.getMessage());throw e;}
    }
    private static ItemStack earnMotor(ServerPlayer actor,CraftingMenu menu,int t){
        var m=TIERS.get(t);
        var cable=item("transport/electric_cable/"+CABLES.get(t));var wire=item("transport/electric_wire/"+WIRES.get(t));
        var grid=List.of(cable,wire,typed(m,"stick"),wire.copy(),typed(MAGNETS.get(t),"stick"),wire.copy(),
            typed(m,"plate_curved"),wire.copy(),cable.copy());
        return paidExpected(actor,menu,grid,tech(12001+t),Map.of(),"actual compact Motor");
    }
    private static ItemStack earnPiston(ServerPlayer actor,CraftingMenu menu,int t,ItemStack motor){
        fixture(ItemStack.matches(motor,tech(12001+t)),"actual supplied earned matching Motor for Piston");
        String m=TIERS.get(t);
        var grid=List.of(typed(m,"screw"),typed(m,"plate"),typed(m,"plate"),physicalTool(actor,"iron_screwdriver"),
            typed(m,"stick"),typed(m,"stick"),typed(m,"screw"),motor,typed(m,"gear_gt_small"));
        return paidExpected(actor,menu,grid,tech(12061+t),Map.of(3,400),"actual compact Piston");
    }
    private static ItemStack earnConveyor(ServerPlayer actor,CraftingMenu menu,int t,ItemStack a,ItemStack b){
        fixture(a!=b&&ItemStack.matches(a,tech(12001+t))&&ItemStack.matches(b,tech(12001+t)),"two independently earned matching Motors for Conveyor");
        var grid=List.of(typed("rubber","plate"),typed("rubber","plate"),typed("rubber","plate"),a,
            item("transport/electric_cable/"+CABLES.get(t)),b,typed("rubber","plate"),typed("rubber","plate"),typed("rubber","plate"));
        return paidExpected(actor,menu,grid,tech(12041+t),Map.of(),"actual existing compact Conveyor");
    }
    private static ItemStack paidExpected(ServerPlayer actor,CraftingMenu menu,List<ItemStack> grid,ItemStack expected,
                                          Map<Integer,Integer> costs,String label){
        var before=transfer(actor,menu,grid);
        fixture(matches(menu,expected),"existing genuine source preview "+label);
        return actualPay(actor,menu,before,expected,costs);
    }
    private static ItemStack actualPay(ServerPlayer actor,CraftingMenu menu,List<ItemStack> before,
                                       ItemStack expected,Map<Integer,Integer> costs){
        unchanged(menu,before);menu.clicked(0,0,ClickType.PICKUP,actor);
        var actual=menu.getCarried();
        boundary(ItemStack.matches(expected,actual)&&actual.getCount()==1,"actual exact physical TAKE1 "+key(expected));
        menu.setCarried(ItemStack.EMPTY);
        var remaining=new ArrayList<ItemStack>(9);
        for(int i=0;i<9;i++){
            var now=menu.getSlot(i+1).getItem();
            if(costs.containsKey(i)){
                var old=ToolItemStateAdapter.read(before.get(i));
                boundary(old.isPresent()&&now.is(before.get(i).getItem())&&now.getCount()==1
                    &&ToolItemStateAdapter.read(now).equals(old.get().use(costs.get(i),true)),"actual exact tool remainder "+i);
            }else boundary(now.isEmpty(),"actual solid not paid "+i);
            remaining.add(now.copy());
        }
        boundary(menu.getSlot(0).getItem().isEmpty(),"repeat source preview after payment");
        emptyTake(actor,menu,remaining);recover(actor,menu,remaining);return actual;
    }
    private static List<ItemStack> transfer(ServerPlayer actor,CraftingMenu menu,List<ItemStack> grid){
        fixture(menu.getCarried().isEmpty()&&grid.size()==9,"ready real workbench");
        var before=grid.stream().map(ItemStack::copy).toList();
        for(int i=0;i<9;i++){
            fixture(menu.getSlot(i+1).getItem().isEmpty(),"empty input destination "+i);
            var stack=grid.get(i);if(stack.isEmpty())continue;
            fixture(stack.getCount()==1,"one actual input "+i);
            menu.setCarried(stack);menu.clicked(i+1,0,ClickType.PICKUP,actor);
            fixture(menu.getCarried().isEmpty()&&ItemStack.matches(before.get(i),menu.getSlot(i+1).getItem()),"actual cursor transfer "+i);
        }
        unchanged(menu,before);return before;
    }
    private static void emptyTake(ServerPlayer actor,CraftingMenu menu,List<ItemStack> before){
        unchanged(menu,before);menu.clicked(0,0,ClickType.PICKUP,actor);
        boundary(menu.getCarried().isEmpty(),"empty actual TAKE yielded an item");unchanged(menu,before);
    }
    private static void unchanged(CraftingMenu menu,List<ItemStack> before){
        for(int i=0;i<9;i++)boundary(ItemStack.matches(before.get(i),menu.getSlot(i+1).getItem()),"actual preview/TAKE debited slot "+i);
    }
    private static List<ItemStack> recover(ServerPlayer actor,CraftingMenu menu,List<ItemStack> before){
        var actual=new ArrayList<ItemStack>(9);
        for(int i=0;i<9;i++){
            boundary(menu.getCarried().isEmpty(),"empty actual recovery cursor");
            if(before.get(i).isEmpty()){
                boundary(menu.getSlot(i+1).getItem().isEmpty(),"empty physical slot "+i);actual.add(ItemStack.EMPTY);continue;
            }
            menu.clicked(i+1,0,ClickType.PICKUP,actor);var stack=menu.getCarried();
            boundary(ItemStack.matches(before.get(i),stack)&&menu.getSlot(i+1).getItem().isEmpty(),"actual physical recovery "+i);
            menu.setCarried(ItemStack.EMPTY);actual.add(stack);
        }
        return actual;
    }
    private static ServerPlayer actor(GameTestHelper h){
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        fixture(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()
            &&actor.connection!=null&&actor.mayBuild(),"ordinary connected noncreative survival actor");return actor;
    }
    private static CraftingMenu open(GameTestHelper h,ServerPlayer actor){
        try{return bench(h,actor);}catch(GameTestAssertException e){fixture(false,"real workbench fixture "+e.getMessage());throw e;}
    }
    private static boolean matches(CraftingMenu menu,ItemStack expected){return ItemStack.matches(menu.getSlot(0).getItem(),expected);}
    private static void assertParts(Row row,Parts parts){
        fixture(ItemStack.matches(parts.piston(),tech(12061+row.tier()))&&ItemStack.matches(parts.conveyor(),tech(12041+row.tier())),"exact matching recovered pair");
    }
    private static ItemStack typed(String material,String formName){
        try{var stack=form(material,formName);fixture(!stack.isEmpty()&&stack.getCount()==1,"registered form "+material+"/"+formName);return stack;}
        catch(IllegalArgumentException e){fixture(false,"actual supplied form unsupported "+material+"/"+formName);throw e;}
    }
    private static ItemStack physicalTool(ServerPlayer actor,String name){
        try{var s=tool(actor,name);fixture(!s.isEmpty()&&s.getCount()==1&&ToolItemStateAdapter.read(s).isPresent(),"physical supplied tool "+name);return s;}
        catch(java.util.NoSuchElementException e){fixture(false,"registered supplied tool unavailable "+name);throw e;}
    }
    private static ItemStack tech(int id){return item("standalone_multi_item_technological_"+id);}
    private static ItemStack machine(int id){var i=item("machine/basic_processing/"+id);fixture(i.getItem() instanceof BlockItem,"exact registered machine "+id);return i;}
    private static ItemStack item(String path){
        var key=ResourceLocation.parse("gt6modern:"+path);var item=BuiltInRegistries.ITEM.get(key);
        fixture(item!=Items.AIR&&BuiltInRegistries.ITEM.getKey(item).equals(key),"registered physical item "+key);return new ItemStack(item);
    }
    private static String key(ItemStack stack){return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();}
    private static void fixture(boolean ok,String msg){if(!ok){System.out.println(MARKER+"_FIXTURE_BLOCKED "+msg);throw new GameTestAssertException("FIXTURE_OR_COVERAGE_BLOCKED: "+msg);}}
    private static void boundary(boolean ok,String msg){if(!ok){System.out.println(MARKER+"_PAYMENT_BOUNDARY "+msg);throw new GameTestAssertException("PAYMENT_OR_RECOVERY_BOUNDARY: "+msg);}}
}
