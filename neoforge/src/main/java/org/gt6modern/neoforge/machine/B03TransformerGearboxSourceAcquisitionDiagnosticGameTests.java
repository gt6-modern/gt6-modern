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
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Exact pinned ending8 source workbench, supplied registered forms and actual paid medium axles; not runtime or raw-form production. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03TransformerGearboxSourceAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private record Row(int id,int axle,String material,boolean wood,boolean early) {
        int firstAxleSlot(){return 0;}
        int secondAxleSlot(){return 8;}
        int smallGearSlot(){return 1;}
        int plateOrCasingSlot(){return 6;}
    }
    private static final Row[] ROWS={
        new Row(24808,24801,"wood_treated",true,true),
        new Row(24818,24811,"bronze",false,true),new Row(24778,24771,"brass",false,true),
        new Row(24788,24781,"arsenic_copper",false,true),new Row(24798,24791,"arsenic_bronze",false,true),
        new Row(24828,24821,"steel",false,false),new Row(24838,24831,"titanium",false,false),
        new Row(24848,24841,"tungstensteel",false,false),new Row(24858,24851,"iridium",false,false),
        new Row(24868,24861,"titanium_iridium",false,false),new Row(24878,24871,"trinitanium",false,false),
        new Row(24888,24881,"trinaquadalloy",false,false),new Row(24898,24891,"adamantium",false,false)
    };
    private record Recovered(List<ItemStack> grid,boolean rejected) {}
    private record Lawful(List<ItemStack> recovered,boolean paid,String outcome) {}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void transformerGearbox24808ActualSourceAcquisition(GameTestHelper h){diagnose(h,0);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void transformerGearbox24818ActualSourceAcquisition(GameTestHelper h){diagnose(h,1);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void transformerGearbox24778ActualSourceAcquisition(GameTestHelper h){diagnose(h,2);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void transformerGearbox24788ActualSourceAcquisition(GameTestHelper h){diagnose(h,3);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void transformerGearbox24798ActualSourceAcquisition(GameTestHelper h){diagnose(h,4);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void transformerGearbox24828ActualSourceAcquisition(GameTestHelper h){diagnose(h,5);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void transformerGearbox24838ActualSourceAcquisition(GameTestHelper h){diagnose(h,6);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void transformerGearbox24848ActualSourceAcquisition(GameTestHelper h){diagnose(h,7);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void transformerGearbox24858ActualSourceAcquisition(GameTestHelper h){diagnose(h,8);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void transformerGearbox24868ActualSourceAcquisition(GameTestHelper h){diagnose(h,9);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void transformerGearbox24878ActualSourceAcquisition(GameTestHelper h){diagnose(h,10);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void transformerGearbox24888ActualSourceAcquisition(GameTestHelper h){diagnose(h,11);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void transformerGearbox24898ActualSourceAcquisition(GameTestHelper h){diagnose(h,12);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void transformerGearboxExistingNormalLubricantRemainderControl(GameTestHelper h){lubricantControl(h,false);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void transformerGearboxExistingEarlyLubricantRemainderControl(GameTestHelper h){lubricantControl(h,true);}

    private static void diagnose(GameTestHelper h,int index) {
        Row row=ROWS[index],neighbor=ROWS[index==0?1:index-1];
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        try {
            supplied(actor);var menu=bench(h,actor);
            var a=earn(actor,menu,row,row.id(),"A1");var b=earn(actor,menu,row,row.id(),"A2");
            var wrongAxle=earn(actor,menu,neighbor,row.id(),"neighbor");
            fixture(!ItemStack.matches(a,wrongAxle),"different actual earned nearby axle");
            var canonical=grid(row,a,b,false);
            var issues=new ArrayList<String>();int wrong=0,noDebit=0,legal=0,paid=0,absent=0,other=0,earned=3;
            // Each neighbor observation moves the same real earned wrong axle to the bench,
            // then retrieves it by cursor instead of replacing it with a newly created item.
            for(int slot:new int[]{row.firstAxleSlot(),row.secondAxleSlot()}) {
                var original=canonical.set(slot,wrongAxle);
                var observed=negative(actor,menu,canonical,row,"wrong-earned-axle-"+slot,issues);
                canonical=new ArrayList<>(observed.grid());wrongAxle=canonical.set(slot,original);
                wrong++;if(observed.rejected())noDebit++;
            }
            String wrongMaterial=row.wood()?"oak":row.material().equals("bronze")?"brass":"bronze";
            // Every negative is a different actual registered physical identity/material.
            var wrongSlots=new int[]{row.smallGearSlot(),4,row.plateOrCasingSlot(),7,2};
            var wrongLabels=List.of("wrong-small-gear-material","wrong-ordinary-gear-material","wrong-plate-or-double-casing-material","wrong-small-gear-form","water-not-lubricant");
            var replacements=List.of(typed(wrongMaterial,"gear_gt_small"),typed(wrongMaterial,"gear_gt"),
                typed(wrongMaterial,row.wood()?"plate":"casing_machine_double"),typed(row.material(),"gear_gt"),
                new ItemStack(Items.WATER_BUCKET));
            for(int j=0;j<wrongSlots.length;j++) {
                int slot=wrongSlots[j];var replacement=replacements.get(j);
                fixture(!replacement.isEmpty()&&replacement.getCount()==1
                    &&!ItemStack.matches(replacement,canonical.get(slot)),"registered distinctive wrong input "+slot);
                var original=canonical.set(slot,replacement);
                var observed=negative(actor,menu,canonical,row,wrongLabels.get(j)+"-slot-"+slot,issues);
                canonical=new ArrayList<>(observed.grid());canonical.set(slot,original);
                wrong++;if(observed.rejected())noDebit++;
            }
            if(!row.early()) {
                var original=canonical.set(2,bucket(true));
                var observed=negative(actor,menu,canonical,row,"seed-oil-not-normal-lubricant",issues);
                canonical=new ArrayList<>(observed.grid());canonical.set(2,original);
                wrong++;if(observed.rejected())noDebit++;
            }
            List<String> variants=new ArrayList<>(List.of("canonical-normal"));
            if(row.early())variants.add("canonical-early-seed");
            if(row.id()==24828)variants.add("representative-mixed-ANY.Steel");
            for(int variant=0;variant<variants.size();variant++) {
                String label=variants.get(variant);
                if(variant>0) {
                    // Previous lawful observation either recovered the actual two axles
                    // or consumed them. Only the latter authorizes two genuinely new earns.
                    if(canonical==null) {
                        a=earn(actor,menu,row,row.id(),"new-A1-after-actual-target-payment");
                        b=earn(actor,menu,row,row.id(),"new-A2-after-actual-target-payment");earned+=2;
                    } else {
                        a=canonical.get(row.firstAxleSlot());b=canonical.get(row.secondAxleSlot());
                    }
                    canonical=grid(row,a,b,label.equals("canonical-early-seed"));
                    if(label.equals("representative-mixed-ANY.Steel")) {
                        canonical.set(1,typed("knightmetal","gear_gt_small"));
                        canonical.set(3,typed("meteoric_steel","gear_gt_small"));
                        canonical.set(4,typed("meteoric_steel","gear_gt"));
                        canonical.set(5,typed("steel","gear_gt_small"));
                        canonical.set(6,typed("knightmetal","casing_machine_double"));
                        canonical.set(7,typed("meteoric_steel","gear_gt_small"));
                    }
                }
                assertAxle(row,canonical.get(row.firstAxleSlot()));assertAxle(row,canonical.get(row.secondAxleSlot()));
                var observed=lawful(actor,menu,canonical,row,label,issues);
                legal++;if(observed.paid())paid++;if(observed.outcome().equals("ABSENT_NO_DEBIT"))absent++;
                if(observed.outcome().equals("OTHER_PREVIEW_NOT_TAKEN"))other++;
                canonical=observed.recovered()==null?null:new ArrayList<>(observed.recovered());
            }
            int expectedWrong=row.early()?7:8;int expectedLegal=row.early()||row.id()==24828?2:1;
            boolean good=issues.isEmpty()&&wrong==expectedWrong&&noDebit==expectedWrong&&legal==expectedLegal&&paid==expectedLegal;
            String outcome=good?"PASS":absent>0?"SOURCE_RED":other>0||noDebit<expectedWrong?"OTHER_PREVIEW_NOT_TAKEN":"SOURCE_RED";
            System.out.println("B03_TRANSFORMER_GEARBOX_ACQUISITION_SUMMARY id="+row.id()+" actualEarnedAxles="+earned
                +" legalObserved="+legal+" actualPaidTargets="+paid+" lawfulAbsentNoDebit="+absent+" otherPreview="+other
                +" negatives="+wrong+" negativeNoDebit="+noDebit+" result="+outcome+" issues="+issues);
            check(good,"actual source acquisition discrepancy "+row.id()+": "+issues);
            h.succeed();
        } finally {B04FilterTestSupport.closePlayer(actor);}
    }
    private static void lubricantControl(GameTestHelper h,boolean early) {
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));var bronze=ROWS[1];
        try {
            supplied(actor);var menu=bench(h,actor);
            // Existing known source assembly, not a Gearbox implementation or runtime claim.
            var grid=List.of(tool(actor,"iron_wrench"),earn(actor,menu,bronze,24819,"lube-control-A1"),bucket(early),
                earn(actor,menu,bronze,24819,"lube-control-A2"),typed("bronze","casing_machine"),
                earn(actor,menu,bronze,24819,"lube-control-A3"),ItemStack.EMPTY,ItemStack.EMPTY,ItemStack.EMPTY);
            var snapshots=transfer(actor,menu,grid);
            var expected=item("gt6modern:machine/gear_box/24819");
            fixture(menu.getSlot(0).getItem().is(expected.getItem())&&menu.getSlot(0).getItem().getCount()==1,
                "existing independent Bronze Gearbox lubricant control preview "+early);
            try {
                actualTake(actor,menu,snapshots,expected,Map.of(0,800),2);
            } catch(GameTestAssertException e) {
                fixture(false,"existing independent canonical lubricant remainder control "+early+": "+e.getMessage());
            }
            System.out.println("B03_TRANSFORMER_GEARBOX_LUBRICANT_CONTROL supplied="+(early?"seed_oil_bucket":"lubricant_bucket")
                +" actualEarnedBronzeAxes=3 actualPaidExistingGearbox=1 wrenchWear=800 emptyBucketReturned=1 repeatFreeTake=false result=PASS");
            h.succeed();
        } finally {B04FilterTestSupport.closePlayer(actor);}
    }
    private static ArrayList<ItemStack> grid(Row row,ItemStack a,ItemStack b,boolean seed) {
        assertAxle(row,a);assertAxle(row,b);
        String mat=row.material();
        // Exact ASL/SGS/PSA (wood) or ASL/SGS/MSA (metal): no tool in target.
        var result=new ArrayList<ItemStack>(List.of(a,typed(mat,"gear_gt_small"),bucket(seed),
            typed(mat,"gear_gt_small"),typed(mat,"gear_gt"),typed(mat,"gear_gt_small"),
            typed(mat,row.wood()?"plate":"casing_machine_double"),typed(mat,"gear_gt_small"),b));
        fixture(result.size()==9&&result.stream().allMatch(s->!s.isEmpty()&&s.getCount()==1),"physical lawful source grid");
        return result;
    }
    private static ItemStack earn(ServerPlayer actor,CraftingMenu menu,Row row,int target,String label) {
        var hammer=row.wood()?softHammer():tool(actor,"iron_hardhammer");
        var grid=List.of(ItemStack.EMPTY,ItemStack.EMPTY,typed(row.material(),"stick_long"),ItemStack.EMPTY,
            hammer,ItemStack.EMPTY,typed(row.material(),"stick_long"),ItemStack.EMPTY,tool(actor,"iron_file"));
        var expected=item("gt6modern:transport/rotational_axle/"+row.axle());
        var before=transfer(actor,menu,grid);
        fixture(menu.getSlot(0).getItem().is(expected.getItem())&&menu.getSlot(0).getItem().getCount()==1,
            "independent exact medium axle preview "+row.axle());
        ItemStack actual;
        try {actual=actualTake(actor,menu,before,expected,Map.of(4,row.wood()?800:400,8,400),-1);}
        catch(GameTestAssertException e) {fixture(false,"independent paid medium axle failure "+row.axle()+": "+e.getMessage());throw e;}
        assertAxle(row,actual);
        System.out.println("B03_TRANSFORMER_GEARBOX_EARNED_AXLE target="+target+" use="+label+" actualAxle="+row.axle()
            +" actualTake=1 physicalLongSticks=2 hammerWear="+(row.wood()?800:400)+" fileWear=400 repeatFreeTake=false");
        return actual;
    }
    private static Recovered negative(ServerPlayer actor,CraftingMenu menu,List<ItemStack> grid,Row row,String label,List<String> issues) {
        var before=transfer(actor,menu,grid);var preview=menu.getSlot(0).getItem().copy();boolean rejected=preview.isEmpty();
        if(rejected) {
            menu.clicked(0,0,ClickType.PICKUP,actor);check(menu.getCarried().isEmpty(),"wrong source preview produced actual payout");
            unchanged(menu,before);
            System.out.println("B03_TRANSFORMER_GEARBOX_ACQUISITION_NEGATIVE id="+row.id()+" label="+label
                +" preview=EMPTY actualTake=EMPTY unchangedSlots=9 result=NO_DEBIT");
        } else {
            unchanged(menu,before);String actual=key(preview)+" x"+preview.getCount();
            issues.add(label+" unexpected preview "+actual);
            System.out.println("B03_TRANSFORMER_GEARBOX_ACQUISITION_NEGATIVE id="+row.id()+" label="+label
                +" preview="+actual+" unchangedSlots=9 result=UNEXPECTED_PREVIEW_NOT_TAKEN");
        }
        return new Recovered(recover(actor,menu,before),rejected);
    }
    private static Lawful lawful(ServerPlayer actor,CraftingMenu menu,List<ItemStack> grid,Row row,String label,List<String> issues) {
        var expected=item("gt6modern:machine/energy_converter/"+row.id());
        var before=transfer(actor,menu,grid);var preview=menu.getSlot(0).getItem().copy();
        if(preview.isEmpty()) {
            menu.clicked(0,0,ClickType.PICKUP,actor);check(menu.getCarried().isEmpty(),"absent lawful target produced output");
            unchanged(menu,before);var recovered=recover(actor,menu,before);issues.add(label+" ABSENT_NO_DEBIT");
            System.out.println("B03_TRANSFORMER_GEARBOX_ACQUISITION_LAWFUL id="+row.id()+" label="+label
                +" preview=EMPTY actualTake=EMPTY unchangedSlots=9 actualRecoveredAxles=2 result=ABSENT_NO_DEBIT");
            return new Lawful(recovered,false,"ABSENT_NO_DEBIT");
        }
        if(!preview.is(expected.getItem())||preview.getCount()!=1) {
            unchanged(menu,before);var recovered=recover(actor,menu,before);String actual=key(preview)+" x"+preview.getCount();
            issues.add(label+" other preview "+actual);
            System.out.println("B03_TRANSFORMER_GEARBOX_ACQUISITION_LAWFUL id="+row.id()+" label="+label+" preview="+actual
                +" unchangedSlots=9 actualRecoveredAxles=2 result=OTHER_PREVIEW_NOT_TAKEN");
            return new Lawful(recovered,false,"OTHER_PREVIEW_NOT_TAKEN");
        }
        try {
            actualTake(actor,menu,before,expected,Map.of(),2);
        } catch(GameTestAssertException failure) {
            System.out.println("B03_TRANSFORMER_GEARBOX_ACQUISITION_LAWFUL id="+row.id()+" label="+label
                +" result=SOURCE_PAYMENT_MISMATCH reason="+failure.getMessage());
            throw failure;
        }
        System.out.println("B03_TRANSFORMER_GEARBOX_ACQUISITION_LAWFUL id="+row.id()+" label="+label
            +" actualTake=1 actualEarnedAxlesConsumed=2 paidPhysicalComponents=8 targetTools=0 emptyBucketReturned=1 repeatFreeTake=false result=PAID");
        return new Lawful(null,true,"PAID");
    }
    private static ItemStack actualTake(ServerPlayer actor,CraftingMenu menu,List<ItemStack> snapshots,ItemStack expected,
                                        Map<Integer,Integer> costs,int fluidSlot) {
        // Snapshot is comparison-only. The real grid has already moved into the live menu.
        unchanged(menu,snapshots);
        int bucketBefore=countInventoryEmptyBuckets(actor);
        menu.clicked(0,0,ClickType.PICKUP,actor);
        var paid=menu.getCarried();
        check(ItemStack.matches(paid,expected)&&paid.getCount()==1,"actual exact paid result identity");
        menu.setCarried(ItemStack.EMPTY);
        int benchEmptyBuckets=0;
        for(int i=0;i<9;i++) {
            var remain=menu.getSlot(i+1).getItem();
            if(costs.containsKey(i)) {
                var old=ToolItemStateAdapter.read(snapshots.get(i)).orElseThrow();
                var after=ToolItemStateAdapter.read(remain).orElseThrow();
                check(remain.is(snapshots.get(i).getItem())&&remain.getCount()==1&&after.equals(old.use(costs.get(i),true).orElseThrow()),
                    "actual tool remainder exact wear slot "+i);
            } else if(i==fluidSlot) {
                check(remain.isEmpty()||remain.is(Items.BUCKET)&&remain.getCount()==1,"actual lubricant consumed and only empty bucket remainder");
                if(remain.is(Items.BUCKET))benchEmptyBuckets+=remain.getCount();
            } else check(remain.isEmpty(),"unpaid actual ingredient slot "+i);
        }
        if(fluidSlot>=0)check(benchEmptyBuckets+countInventoryEmptyBuckets(actor)-bucketBefore==1,"actual one empty lubricant bucket returned");
        menu.clicked(0,0,ClickType.PICKUP,actor);
        check(menu.getCarried().isEmpty(),"second free TAKE must not produce anything");
        // Tools and container are real returned stacks; remove through real cursor.
        for(int i=0;i<9;i++)if(!menu.getSlot(i+1).getItem().isEmpty()) {
            menu.clicked(i+1,0,ClickType.PICKUP,actor);check(!menu.getCarried().isEmpty(),"recover real crafting remainder");
            menu.setCarried(ItemStack.EMPTY);
        }
        return paid;
    }
    private static int countInventoryEmptyBuckets(ServerPlayer actor) {
        return actor.getInventory().items.stream().filter(s->s.is(Items.BUCKET)).mapToInt(ItemStack::getCount).sum();
    }
    private static List<ItemStack> transfer(ServerPlayer actor,CraftingMenu menu,List<ItemStack> grid) {
        fixture(menu.getCarried().isEmpty()&&grid.size()==9,"ready actual workbench");
        var before=grid.stream().map(ItemStack::copy).toList();
        for(int i=0;i<9;i++) {
            fixture(menu.getSlot(i+1).getItem().isEmpty(),"empty physical craft destination");
            var stack=grid.get(i);
            if(stack.isEmpty())continue;
            fixture(stack.getCount()==1,"one representative physical ingredient");
            menu.setCarried(stack);menu.clicked(i+1,0,ClickType.PICKUP,actor);
            fixture(menu.getCarried().isEmpty()&&ItemStack.matches(before.get(i),menu.getSlot(i+1).getItem()),
                "actual cursor placement "+i);
        }
        unchanged(menu,before);return before;
    }
    private static void unchanged(CraftingMenu menu,List<ItemStack> before) {
        for(int i=0;i<9;i++)check(ItemStack.matches(before.get(i),menu.getSlot(i+1).getItem()),"actual preview/empty TAKE debited slot "+i);
    }
    private static List<ItemStack> recover(ServerPlayer actor,CraftingMenu menu,List<ItemStack> before) {
        var actual=new ArrayList<ItemStack>(9);
        for(int i=0;i<9;i++) {
            check(menu.getCarried().isEmpty(),"empty actual recovery cursor");
            if(before.get(i).isEmpty()) {check(menu.getSlot(i+1).getItem().isEmpty(),"empty grid slot");actual.add(ItemStack.EMPTY);continue;}
            menu.clicked(i+1,0,ClickType.PICKUP,actor);var stack=menu.getCarried();
            check(ItemStack.matches(before.get(i),stack)&&menu.getSlot(i+1).getItem().isEmpty(),"actual physical recovery slot "+i);
            menu.setCarried(ItemStack.EMPTY);actual.add(stack);
        }
        return actual;
    }
    private static ItemStack typed(String material,String path) {
        try {
            var stack=form(material,path);fixture(!stack.isEmpty()&&stack.getCount()==1,"registered supplied form "+material+"/"+path);
            return stack;
        } catch(IllegalArgumentException failure) {
            fixture(false,"registered supplied form unsupported "+material+"/"+path+": "+failure.getMessage());
            throw failure;
        }
    }
    private static ItemStack softHammer() {
        // No manufactured tool-chain claim: this is a supplied actual registered typed tool,
        // matching existing native furniture source-tool fixture semantics.
        var stack=item("gt6modern:standalone_tool_softhammer");
        ToolItemStateAdapter.write(stack,new ToolItemState(1,MaterialId.gt6Modern("rubber"),MaterialId.gt6Modern("spruce"),
            100_000,0,0,0,0,"default"));
        return stack;
    }
    private static ItemStack bucket(boolean seed) {return item("gt6modern:"+(seed?"seed_oil_bucket":"lubricant_bucket"));}
    private static ItemStack item(String path) {
        var key=ResourceLocation.parse(path);var i=BuiltInRegistries.ITEM.get(key);
        fixture(i!=Items.AIR&&BuiltInRegistries.ITEM.getKey(i).equals(key),"registered physical input/output "+key);
        return new ItemStack(i);
    }
    private static String key(ItemStack s){return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();}
    private static void assertAxle(Row row,ItemStack s) {
        fixture(s.getCount()==1&&key(s).equals("gt6modern:transport/rotational_axle/"+row.axle()),"exact actual earned axle "+row.axle());
    }
    private static void supplied(ServerPlayer actor) {
        fixture(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()
            &&actor.connection!=null&&actor.mayBuild(),"ordinary connected noncreative survival actor");
    }
    private static void fixture(boolean condition,String detail) {
        if(!condition) {
            System.out.println("B03_TRANSFORMER_GEARBOX_ACQUISITION_FIXTURE_BLOCKED "+detail);
            throw new GameTestAssertException("FIXTURE_OR_COVERAGE_BLOCKED: "+detail);
        }
    }
    private static void check(boolean condition,String detail){if(!condition)throw new GameTestAssertException(detail);}
}
