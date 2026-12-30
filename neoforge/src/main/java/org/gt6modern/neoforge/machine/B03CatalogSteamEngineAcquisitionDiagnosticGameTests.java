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
public final class B03CatalogSteamEngineAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final int[] MATERIAL_SLOTS = {0,2,3,4,5,6,8};
    private static final Map<Integer,Integer> COSTS = Map.of(1,400,7,800);
    private record Row(int id,String material,boolean strong) {
        String plate(){return strong?"plate_dense":"plate_double";}
        String otherPlate(){return strong?"plate_double":"plate_dense";}
        String spring(){return strong?"spring":"spring_small";}
        String otherSpring(){return strong?"spring_small":"spring";}
        String formAt(int slot){return slot==4?spring():slot==3||slot==5?"stick":plate();}
        List<String> alternatives(){return switch(material){
            case "steel" -> List.of("knightmetal","meteoric_steel");
            case "tungsten" -> List.of("tungsten_sintered");
            default -> List.of();
        };}
    }
    private record Wrong(int slot,String label,ItemStack replacement){}
    private enum Outcome { PAID, ABSENT_NO_DEBIT, OTHER_PREVIEW_NOT_TAKEN }
    private static final Row[] ROWS = {
        new Row(1300,"lead",false),
        new Row(1301,"tin_alloy",false),
        new Row(1302,"bronze",false),
        new Row(1312,"arsenic_copper",false),
        new Row(1313,"arsenic_bronze",false),
        new Row(1309,"brass",false),
        new Row(1303,"invar",false),
        new Row(1310,"ironwood",false),
        new Row(1304,"steel",false),
        new Row(1311,"fiery_steel",false),
        new Row(1305,"chromium",false),
        new Row(1306,"titanium",false),
        new Row(1307,"tungsten",false),
        new Row(1308,"tungstensteel",false),
        new Row(1350,"lead",true),
        new Row(1351,"tin_alloy",true),
        new Row(1352,"bronze",true),
        new Row(1362,"arsenic_copper",true),
        new Row(1363,"arsenic_bronze",true),
        new Row(1359,"brass",true),
        new Row(1353,"invar",true),
        new Row(1360,"ironwood",true),
        new Row(1354,"steel",true),
        new Row(1361,"fiery_steel",true),
        new Row(1355,"chromium",true),
        new Row(1356,"titanium",true),
        new Row(1357,"tungsten",true),
        new Row(1358,"tungstensteel",true)
    };

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamExistingNormalBronzeBoilerControl(GameTestHelper h){positive(h,false);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamExistingStrongBronzeBoilerControl(GameTestHelper h){positive(h,true);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1300ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[0]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1301ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[1]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1302ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[2]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1312ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[3]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1313ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[4]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1309ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[5]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1303ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[6]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1310ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[7]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1304ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[8]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1311ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[9]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1305ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[10]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1306ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[11]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1307ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[12]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1308ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[13]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1350ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[14]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1351ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[15]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1352ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[16]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1362ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[17]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1363ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[18]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1359ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[19]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1353ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[20]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1360ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[21]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1354ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[22]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1361ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[23]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1355ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[24]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1356ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[25]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1357ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[26]);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void catalogSteamEngine1358ActualSourceAcquisition(GameTestHelper h){diagnose(h,ROWS[27]);}

    private static void positive(GameTestHelper h,boolean strong){
        var actor=actor(h);
        try {
            var menu=open(h,actor);
            paidBoilerControl(actor,menu,strong,"standalone");
            h.succeed();
        } finally {B04FilterTestSupport.closePlayer(actor);}
    }

    private static void paidBoilerControl(ServerPlayer actor,CraftingMenu menu,boolean strong,String context){
        int id=strong?1252:1202;
        String plate=strong?"plate_dense":"plate_double";
        var grid=List.of(ItemStack.EMPTY,typed("bronze",plate),ItemStack.EMPTY,
            typed("bronze",plate),physicalTool(actor,"iron_wrench"),typed("bronze",plate),
            typed("bronze",plate),physicalTool(actor,"iron_hardhammer"),typed("bronze",plate));
        var before=transfer(actor,menu,grid);
        var expected=item("gt6modern:machine/boiler_tank/"+id);
        fixture(matchesResult(menu,expected),"existing Bronze Boiler "+id+" positive preview");
        actualPay(actor,menu,before,expected,Map.of(4,800,7,400));
        System.out.println("B03_CATALOG_STEAM_ACQUISITION_BOILER_CONTROL id="+id
            +" context="+context+" actualPaid=1 solidsConsumed=5 wrenchWear=800 hammerWear=400 repeatTake=0 result=PASS");
    }

    private static void requireBothPaidBoilerControls(ServerPlayer actor,CraftingMenu menu,Row row){
        // Each target proves both known recipes on its own real actor, menu and world,
        // before any target observation. No process-static or external ordering assumption.
        String context="target-"+row.id();
        try {
            paidBoilerControl(actor,menu,false,context);
            paidBoilerControl(actor,menu,true,context);
        } catch(GameTestAssertException failure) {
            fixture(false,context+" prerequisite Boiler payment failed: "+failure.getMessage());
        }
    }

    private static void diagnose(GameTestHelper h,Row row){
        var actor=actor(h);
        try {
            var menu=open(h,actor);
            requireBothPaidBoilerControls(actor,menu,row);
            var expected=item("gt6modern:machine/steam_engine/"+row.id());
            int rejected=0,wrongPreview=0,paid=0,absent=0,other=0;
            var wrongs=List.of(
                new Wrong(0,"copper-plate-0",typed("copper",row.plate())),
                new Wrong(6,"copper-plate-6",typed("copper",row.plate())),
                new Wrong(2,"opposite-thickness-2",typed(row.material(),row.otherPlate())),
                new Wrong(8,"opposite-thickness-8",typed(row.material(),row.otherPlate())),
                new Wrong(3,"copper-stick-3",typed("copper","stick")),
                new Wrong(5,"long-stick-5",typed(row.material(),"stick_long")),
                new Wrong(4,"opposite-spring-size-4",typed(row.material(),row.otherSpring())),
                new Wrong(4,"copper-spring-4",typed("copper",row.spring())),
                new Wrong(1,"screwdriver-not-hammer-1",physicalTool(actor,"iron_screwdriver")),
                new Wrong(7,"screwdriver-not-wrench-7",physicalTool(actor,"iron_screwdriver")));
            for(var wrong:wrongs){
                var grid=grid(actor,row,-1,row.material());
                fixture(!ItemStack.matches(grid.get(wrong.slot()),wrong.replacement()),"distinct registered wrong "+wrong.label());
                grid.set(wrong.slot(),wrong.replacement());
                var before=transfer(actor,menu,grid);
                boolean noPreview=menu.getSlot(0).getItem().isEmpty();
                String preview=key(menu.getSlot(0).getItem());
                if(noPreview){emptyTake(actor,menu,before);rejected++;}
                else {unchanged(menu,before);wrongPreview++;}
                recover(actor,menu,before);
                System.out.println("B03_CATALOG_STEAM_ACQUISITION_WRONG id="+row.id()+" grid="+wrong.label()
                    +" preview="+preview+" take="+(noPreview?"0":"NOT_ATTEMPTED")+" debit=0 actualRecovery=9");
            }
            var variants=new ArrayList<String>();variants.add("canonical");
            var outcomes=new ArrayList<Outcome>();
            outcomes.add(lawful(actor,menu,row,expected,grid(actor,row,-1,row.material()),"canonical"));
            for(var alternative:row.alternatives())for(int slot:MATERIAL_SLOTS){
                String label=alternative+"-slot-"+slot;
                variants.add(label);
                outcomes.add(lawful(actor,menu,row,expected,grid(actor,row,slot,alternative),label));
            }
            for(var o:outcomes)switch(o){
                case PAID -> paid++;
                case ABSENT_NO_DEBIT -> absent++;
                case OTHER_PREVIEW_NOT_TAKEN -> other++;
            }
            int lawfulExpected=1+row.alternatives().size()*MATERIAL_SLOTS.length;
            fixture(variants.size()==lawfulExpected&&wrongs.size()==10,"bounded sample cardinality");
            boolean pass=paid==lawfulExpected&&rejected==10;
            String verdict=pass?"PASS":other>0||wrongPreview>0?"OTHER_PREVIEW_NOT_TAKEN":"SOURCE_ACQUISITION_RED";
            System.out.println("B03_CATALOG_STEAM_ACQUISITION_SUMMARY id="+row.id()+" material="+row.material()
                +" strong="+row.strong()+" lawful="+variants.size()+" actualPaid="+paid+" absentNoDebit="+absent
                +" otherPreview="+other+" negative=10 negativeNoDebit="+rejected+" negativePreview="+wrongPreview
                +" result="+verdict);
            check(pass,"catalog Steam source acquisition "+row.id()+" "+verdict);
            h.succeed();
        } finally {B04FilterTestSupport.closePlayer(actor);}
    }

    private static ArrayList<ItemStack> grid(ServerPlayer actor,Row row,int alternateSlot,String alternate){
        var g=new ArrayList<ItemStack>(9);
        for(int slot=0;slot<9;slot++){
            if(slot==1)g.add(physicalTool(actor,"iron_hardhammer"));
            else if(slot==7)g.add(physicalTool(actor,"iron_wrench"));
            else g.add(typed(slot==alternateSlot?alternate:row.material(),row.formAt(slot)));
        }
        return g;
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
        System.out.println("B03_CATALOG_STEAM_ACQUISITION_LAWFUL id="+row.id()+" grid="+label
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
        if(!ok){System.out.println("B03_CATALOG_STEAM_ACQUISITION_FIXTURE_BLOCKED "+detail);
            throw new GameTestAssertException("FIXTURE_OR_COVERAGE_BLOCKED: "+detail);}
    }
    private static void boundary(boolean ok,String detail){
        if(!ok){System.out.println("B03_CATALOG_STEAM_ACQUISITION_PAYMENT_BOUNDARY "+detail);
            throw new GameTestAssertException("PAYMENT_OR_RECOVERY_BOUNDARY: "+detail);}
    }
    private static void check(boolean ok,String detail){if(!ok)throw new GameTestAssertException(detail);}
}
