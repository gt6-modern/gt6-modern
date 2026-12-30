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

/** Finite actual Autocrafter workbench source observations; no B04 behavior or processing claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02AutocrafterAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER="B02_AUTOCRAFTER_ACQUISITION";
    private static final int[] ARM_SLOTS={1,3,5};
    private static final Map<Integer,Integer> WRENCH_COST=Map.of(4,800);
    private static final List<String> MATERIALS=List.of("steel_galvanized","aluminium","stainless_steel","chromium","titanium");
    private static final List<Integer> CABLES=List.of(28066,28366,28716,29016,29266);
    private static final List<Integer> EXPECTED_LEGAL=List.of(12,13,8,6,4);
    private record Variant(int leftCable,int rightCable,int leftCircuit,int rightCircuit,String label) {}
    private record Wrong(int slot,ItemStack replacement,String reason) {}
    private enum Outcome { PAID, ABSENT_NO_DEBIT, OTHER_PREVIEW_NOT_TAKEN }
    private record Observation(Outcome outcome,List<ItemStack> recovered) {}

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void autocrafterExistingIVPistonControl(GameTestHelper h) {
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        try {
            survival(actor);var menu=bench(h,actor);
            var grid=List.of(form("titanium","screw"),form("titanium","plate"),form("titanium","plate"),
                tool(actor,"iron_screwdriver"),form("titanium","stick"),form("titanium","stick"),
                form("titanium","screw"),tech(12005),form("titanium","gear_gt_small"));
            var before=transfer(actor,menu,grid);
            fixture(ItemStack.matches(menu.getSlot(0).getItem(),tech(12065)),"actual existing IV compact Piston preview");
            ItemStack result;
            try {result=pay(actor,menu,before,tech(12065),Map.of(3,400));}
            catch(GameTestAssertException e){throw new GameTestAssertException("CONTROL_OR_FIXTURE_BLOCKED: IV Piston "+e.getMessage());}
            fixture(ItemStack.matches(result,tech(12065)),"actual paid IV compact Piston output");
            log("CONTROL_PASS id=12065 actualTake=1 paidParts=8 screwdriverWear=400 repeatedTake0=true rawInputsSupplied=true");
            h.succeed();
        } finally {B04FilterTestSupport.closePlayer(actor);}
    }

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void autocrafter20341ActualSourceDiagnostic(GameTestHelper h){diagnose(h,0);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void autocrafter20342ActualSourceDiagnostic(GameTestHelper h){diagnose(h,1);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void autocrafter20343ActualSourceDiagnostic(GameTestHelper h){diagnose(h,2);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void autocrafter20344ActualSourceDiagnostic(GameTestHelper h){diagnose(h,3);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void autocrafter20345ActualSourceDiagnostic(GameTestHelper h){diagnose(h,4);}

    private static void diagnose(GameTestHelper h,int tier) {
        int id=20341+tier,neighbor=tier==0?1:tier-1;
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        try {
            survival(actor);var menu=bench(h,actor);
            var arms=new ArrayList<ItemStack>(3);
            for(int i=0;i<3;i++)arms.add(earnArm(actor,menu,tier,id,"canonical-"+i));
            fixture(arms.get(0)!=arms.get(1)&&arms.get(0)!=arms.get(2)&&arms.get(1)!=arms.get(2),
                "three independently returned paid arm stacks");
            ItemStack wrongArm=earnArm(actor,menu,neighbor,id,"adjacent-wrong-tier");
            fixture(!ItemStack.matches(wrongArm,arms.getFirst()),"distinct actual paid adjacent arm identity");
            var cases=variants(tier);var canonical=cases.getFirst();
            var issues=new ArrayList<String>();int wrong=0,wrongNoDebit=0,paid=0,absent=0,other=0;
            // Use the actual wrong returned arm in each independent physical slot;
            // the two other canonical arm stacks remain real earned items throughout.
            for(int armIndex=0;armIndex<ARM_SLOTS.length;armIndex++) {
                int slot=ARM_SLOTS[armIndex];
                var grid=grid(actor,tier,canonical,arms);
                var original=grid.set(slot,wrongArm);
                var observation=negative(actor,menu,grid,id,"wrong-earned-adjacent-arm-slot-"+slot,issues);
                var recovered=new ArrayList<>(observation.recovered());
                wrongArm=recovered.set(slot,original);
                fixture(ItemStack.matches(wrongArm,tech(12081+neighbor)),"real adjacent arm recovered from slot "+slot);
                arms=armStacks(recovered,tier);
                wrong++;if(observation.outcome()==Outcome.ABSENT_NO_DEBIT)wrongNoDebit++;
            }
            for(var change:wrongFixtures(actor,tier,neighbor)) {
                var altered=grid(actor,tier,canonical,arms);
                altered.set(change.slot(),change.replacement());
                var observation=negative(actor,menu,altered,id,change.reason()+"-slot-"+change.slot(),issues);
                arms=armStacks(observation.recovered(),tier);
                wrong++;if(observation.outcome()==Outcome.ABSENT_NO_DEBIT)wrongNoDebit++;
            }
            // Canonical always goes first with the three genuine cursor payouts.
            // An actual payment consumes these; only later alternates may use explicitly
            // labelled supplied registry stacks. Unpaid grids recover the very same stacks.
            boolean earnedArms=true;
            for(int i=0;i<cases.size();i++) {
                var variant=cases.get(i);
                fixture(i!=0||earnedArms,"canonical must use three actual earned Robot Arms");
                var inputs=grid(actor,tier,variant,arms);
                var provenance=earnedArms?"ACTUAL_EARNED":"SUPPLIED_ALTERNATE_AFTER_PAYMENT";
                var observation=lawful(actor,menu,inputs,id,variant,provenance,issues);
                switch(observation.outcome()) {
                    case PAID -> {
                        paid++;
                        if(i+1<cases.size()) {
                            arms=new ArrayList<>(List.of(tech(12081+tier),tech(12081+tier),tech(12081+tier)));
                            earnedArms=false;
                        }
                    }
                    case ABSENT_NO_DEBIT -> {absent++;arms=armStacks(observation.recovered(),tier);}
                    case OTHER_PREVIEW_NOT_TAKEN -> {other++;arms=armStacks(observation.recovered(),tier);}
                }
            }
            int expected=EXPECTED_LEGAL.get(tier);
            fixture(cases.size()==expected&&wrong==12,"exact bounded tier case count");
            log("SUMMARY id="+id+" legal="+cases.size()+" legalPaid="+paid+" legalAbsent="+absent+" otherPreview="+other
                +" wrong="+wrong+" wrongNoDebit="+wrongNoDebit+" initialActualEarnedArms=3x"+(12081+tier)
                +" separatelyEarnedAdjacentArm=1x"+(12081+neighbor)+" fixture0=true issues="+issues);
            if(paid!=expected||absent!=0||other!=0||wrongNoDebit!=wrong||!issues.isEmpty())
                throw new GameTestAssertException("SOURCE_ACQUISITION_RED id="+id+" "+issues);
            h.succeed();
        } finally {B04FilterTestSupport.closePlayer(actor);}
    }

    private static ItemStack earnArm(ServerPlayer actor,CraftingMenu menu,int tier,int target,String label) {
        int cable=CABLES.get(tier),motor=12001+tier,piston=12061+tier,circuit=30301+tier,arm=12081+tier;
        // Existing exact B04 b04/robot_arm_cover recipe, no tool: CCC/MSM/PES.
        var grid=List.of(cable(cable),cable(cable),cable(cable),tech(motor),form(MATERIALS.get(tier),"stick"),
            tech(motor),tech(piston),tech(circuit),form(MATERIALS.get(tier),"stick"));
        var prior=transfer(actor,menu,grid);
        fixture(ItemStack.matches(menu.getSlot(0).getItem(),tech(arm)),"existing actual B04 Robot Arm source preview "+arm);
        ItemStack actual;
        try {actual=pay(actor,menu,prior,tech(arm),Map.of());}
        catch(GameTestAssertException e){throw new GameTestAssertException("CONTROL_OR_FIXTURE_BLOCKED: existing Robot Arm "+arm+" "+e.getMessage());}
        fixture(ItemStack.matches(actual,tech(arm)),"real paid Robot Arm cursor output "+arm);
        log("EARNED_ROBOT_ARM target="+target+" label="+label+" actualArm="+arm
            +" actualTake=1 paidParts=9 noTool=true repeatedTake0=true initialRawSupplied=true");
        return actual;
    }
    private static List<Variant> variants(int tier) {
        int canonical=30301+tier,cable=CABLES.get(tier);
        var out=new ArrayList<Variant>();
        out.add(new Variant(cable,cable,canonical,canonical,"canonical-earned"));
        for(int alt=canonical+1;alt<=30306;alt++) {
            out.add(new Variant(cable,cable,alt,canonical,"independent-left-circuit-"+alt));
            out.add(new Variant(cable,cable,canonical,alt,"independent-right-circuit-"+alt));
        }
        out.add(new Variant(cable,cable,30306,30306,"both-highest-physical-circuits"));
        if(tier==1) {
            out.add(new Variant(28416,cable,canonical,canonical,"MV-left-annealed-cable"));
            out.add(new Variant(cable,28416,canonical,canonical,"MV-right-annealed-cable"));
            out.add(new Variant(28416,28416,canonical,canonical,"MV-two-annealed-cables"));
        }
        return out;
    }
    private static List<Wrong> wrongFixtures(ServerPlayer actor,int tier,int neighbor) {
        String material=MATERIALS.get(tier);
        int wrongCircuit=tier==0?30201:30300+tier;
        return List.of(
            new Wrong(0,cable(CABLES.get(neighbor)),"wrong-cable-tier"),
            new Wrong(2,cable(CABLES.get(neighbor)),"wrong-cable-tier"),
            new Wrong(6,tech(wrongCircuit),"under-tier-or-noncircuit-board"),
            new Wrong(8,tech(wrongCircuit),"under-tier-or-noncircuit-board"),
            new Wrong(7,form(material,"casing_machine"),"wrong-casing-thickness"),
            new Wrong(7,form(MATERIALS.get(neighbor),"casing_machine_double"),"wrong-casing-tier"),
            new Wrong(4,tool(actor,"iron_screwdriver"),"wrong-wrench"),
            new Wrong(4,ItemStack.EMPTY,"missing-wrench"),
            new Wrong(2,ItemStack.EMPTY,"missing-solid"));
    }
    private static ArrayList<ItemStack> grid(ServerPlayer actor,int tier,Variant v,List<ItemStack> arms) {
        fixture(arms.size()==3,"three actual or explicitly supplied physical arms");
        return new ArrayList<>(List.of(cable(v.leftCable()),arms.get(0),cable(v.rightCable()),
            arms.get(1),tool(actor,"iron_wrench"),arms.get(2),tech(v.leftCircuit()),
            form(MATERIALS.get(tier),"casing_machine_double"),tech(v.rightCircuit())));
    }
    private static ArrayList<ItemStack> armStacks(List<ItemStack> recovered,int tier) {
        var result=new ArrayList<ItemStack>(3);
        for(int slot:ARM_SLOTS) {
            var actual=recovered.get(slot);
            fixture(ItemStack.matches(actual,tech(12081+tier)),"actual matching arm recovered slot "+slot);
            result.add(actual);
        }
        return result;
    }
    private static Observation negative(ServerPlayer actor,CraftingMenu menu,List<ItemStack> grid,int id,String reason,List<String> issues) {
        var before=transfer(actor,menu,grid);var preview=menu.getSlot(0).getItem().copy();
        if(preview.isEmpty()) {
            menu.clicked(0,0,ClickType.PICKUP,actor);
            sourceCheck(menu.getCarried().isEmpty(),"wrong grid paid an unexpected output");
            unchanged(menu,before);
            var recovered=recover(actor,menu,before);
            log("NEGATIVE id="+id+" reason="+reason+" preview=EMPTY actualTake=EMPTY unchangedSlots=9 actualRecovery=true");
            return new Observation(Outcome.ABSENT_NO_DEBIT,recovered);
        }
        unchanged(menu,before);var recovered=recover(actor,menu,before);
        issues.add("wrong "+reason+" other preview "+key(preview));
        log("NEGATIVE_OTHER_PREVIEW id="+id+" reason="+reason+" actual="+key(preview)+" leftUnpaid=true unchangedSlots=9");
        return new Observation(Outcome.OTHER_PREVIEW_NOT_TAKEN,recovered);
    }
    private static Observation lawful(ServerPlayer actor,CraftingMenu menu,List<ItemStack> grid,int id,Variant v,String provenance,List<String> issues) {
        var before=transfer(actor,menu,grid);var preview=menu.getSlot(0).getItem().copy();
        var expected=item("machine/basic_processing/"+id,true);
        String label="id="+id+" variant="+v+" armProvenance="+provenance;
        if(preview.isEmpty()) {
            menu.clicked(0,0,ClickType.PICKUP,actor);
            sourceCheck(menu.getCarried().isEmpty(),"absent lawful grid yielded unexpected output");
            unchanged(menu,before);var recovered=recover(actor,menu,before);
            issues.add(label+" ABSENT_NO_DEBIT");
            log("LAWFUL "+label+" preview=EMPTY actualTake=EMPTY unchangedSlots=9 actualArmsRecovered=3 result=ABSENT_NO_DEBIT");
            return new Observation(Outcome.ABSENT_NO_DEBIT,recovered);
        }
        if(!ItemStack.matches(preview,expected)) {
            unchanged(menu,before);var recovered=recover(actor,menu,before);
            issues.add(label+" OTHER_PREVIEW "+key(preview));
            log("LAWFUL "+label+" actual="+key(preview)+" leftUnpaid=true unchangedSlots=9 result=OTHER_PREVIEW_NOT_TAKEN");
            return new Observation(Outcome.OTHER_PREVIEW_NOT_TAKEN,recovered);
        }
        var actual=pay(actor,menu,before,expected,WRENCH_COST);
        sourceCheck(ItemStack.matches(actual,expected),"actual exact paid machine output");
        log("LAWFUL "+label+" actualTake=1 physicalArmsConsumed=3 paidParts=8 wrenchWear=800 repeatedTake0=true result=PAID");
        return new Observation(Outcome.PAID,List.of());
    }
    /** Move real stack references through the real CraftingMenu cursor; snapshots are comparisons only. */
    private static List<ItemStack> transfer(ServerPlayer actor,CraftingMenu menu,List<ItemStack> grid) {
        fixture(menu.getCarried().isEmpty()&&grid.size()==9,"ready actual workbench");
        var before=grid.stream().map(ItemStack::copy).toList();
        for(int i=0;i<9;i++) {
            fixture(menu.getSlot(i+1).getItem().isEmpty()&&menu.getCarried().isEmpty(),"empty physical destination");
            var stack=grid.get(i);
            if(stack.isEmpty())continue;
            fixture(stack.getCount()==1,"one actual physical component");
            menu.setCarried(stack);menu.clicked(i+1,0,ClickType.PICKUP,actor);
            fixture(menu.getCarried().isEmpty()&&ItemStack.matches(before.get(i),menu.getSlot(i+1).getItem()),
                "actual cursor transfer slot "+i);
        }
        unchanged(menu,before);return before;
    }
    private static void unchanged(CraftingMenu menu,List<ItemStack> before) {
        for(int i=0;i<9;i++)sourceCheck(ItemStack.matches(before.get(i),menu.getSlot(i+1).getItem()),"preview/empty TAKE mutated slot "+i);
    }
    private static List<ItemStack> recover(ServerPlayer actor,CraftingMenu menu,List<ItemStack> before) {
        var actual=new ArrayList<ItemStack>(9);
        for(int i=0;i<9;i++) {
            sourceCheck(menu.getCarried().isEmpty(),"empty actual recovery cursor");
            if(before.get(i).isEmpty()) {sourceCheck(menu.getSlot(i+1).getItem().isEmpty(),"empty slot remained empty");actual.add(ItemStack.EMPTY);continue;}
            menu.clicked(i+1,0,ClickType.PICKUP,actor);
            var stack=menu.getCarried();
            sourceCheck(ItemStack.matches(before.get(i),stack)&&menu.getSlot(i+1).getItem().isEmpty(),"actual physical unchanged recovery slot "+i);
            menu.setCarried(ItemStack.EMPTY);actual.add(stack);
        }
        return actual;
    }
    private static ItemStack pay(ServerPlayer actor,CraftingMenu menu,List<ItemStack> before,ItemStack expected,Map<Integer,Integer> costs) {
        unchanged(menu,before);
        sourceCheck(ItemStack.matches(menu.getSlot(0).getItem(),expected),"exact preview before actual pay");
        menu.clicked(0,0,ClickType.PICKUP,actor);
        var paid=menu.getCarried();
        sourceCheck(ItemStack.matches(paid,expected)&&paid.getCount()==1,"actual exact paid cursor output");
        menu.setCarried(ItemStack.EMPTY);
        for(int i=0;i<9;i++) {
            var remain=menu.getSlot(i+1).getItem();
            if(costs.containsKey(i)) {
                var old=ToolItemStateAdapter.read(before.get(i));
                var after=ToolItemStateAdapter.read(remain);
                sourceCheck(old.isPresent()&&after.isPresent()&&old.orElseThrow().use(costs.get(i),true).isPresent()
                    &&remain.is(before.get(i).getItem())&&remain.getCount()==1
                    &&after.orElseThrow().equals(old.orElseThrow().use(costs.get(i),true).orElseThrow()),
                    "actual surviving tool identity/wear slot "+i);
            } else sourceCheck(remain.isEmpty(),"actual source component remained unpaid slot "+i);
        }
        menu.clicked(0,0,ClickType.PICKUP,actor);
        sourceCheck(menu.getCarried().isEmpty()&&menu.getSlot(0).getItem().isEmpty(),"repeat free TAKE rejected");
        for(int i=0;i<9;i++)if(!menu.getSlot(i+1).getItem().isEmpty()) {
            var remainder=menu.getSlot(i+1).getItem().copy();
            menu.clicked(i+1,0,ClickType.PICKUP,actor);
            sourceCheck(ItemStack.matches(menu.getCarried(),remainder)&&menu.getSlot(i+1).getItem().isEmpty(),"actual tool recovery");
            menu.setCarried(ItemStack.EMPTY);
        }
        return paid;
    }
    private static ItemStack tech(int id){return item("standalone_multi_item_technological_"+id,false);}
    private static ItemStack cable(int id){return item("transport/electric_cable/"+id,false);}
    private static ItemStack item(String path,boolean machine) {
        var id=ResourceLocation.parse("gt6modern:"+path);var item=BuiltInRegistries.ITEM.get(id);
        fixture(item!=Items.AIR&&BuiltInRegistries.ITEM.getKey(item).equals(id)&&(!machine||item instanceof BlockItem),"actual registered physical fixture "+id);
        return new ItemStack(item);
    }
    private static String key(ItemStack s){return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();}
    private static void survival(ServerPlayer actor) {
        fixture(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()
            &&actor.connection!=null&&actor.mayBuild(),"ordinary connected noncreative survival actor");
    }
    private static void fixture(boolean condition,String msg){
        if(!condition){log("FIXTURE_BLOCKED "+msg);throw new GameTestAssertException("FIXTURE_BLOCKED: "+msg);}
    }
    private static void sourceCheck(boolean condition,String msg){
        if(!condition){log("SOURCE_PAYMENT_MISMATCH "+msg);throw new GameTestAssertException("SOURCE_PAYMENT_MISMATCH: "+msg);}
    }
    private static void log(String msg){System.out.println(MARKER+" "+msg);}
}
