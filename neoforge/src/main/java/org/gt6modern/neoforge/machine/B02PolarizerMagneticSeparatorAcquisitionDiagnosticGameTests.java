// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Actual survival source acquisition for the ten fixed Electric_T machines; not processing. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02PolarizerMagneticSeparatorAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER="B02_MU_ACQUISITION";
    private static final List<String> MATERIALS=List.of("steel_galvanized","aluminium","stainless_steel","chromium","titanium");
    private record Source(int id,String material,boolean polarizer) {
        int plateSlot(){return polarizer?3:6;}
        int casingSlot(){return polarizer?4:7;}
        int screwdriverSlot(){return polarizer?7:4;}
        Map<Integer,Integer> costs(){return Map.of(1,800,screwdriverSlot(),400);}
    }
    private record Wrong(int slot,ItemStack replacement,String reason) {}

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void tenPolarizerMagneticSeparatorTiersRequireSourceWorkbenchPayment(GameTestHelper helper) {
        var actor=player(helper);var menu=bench(helper,actor);
        require(!actor.getAbilities().instabuild,"actual survival workbench absent");
        var issues=new ArrayList<String>();
        int controls=0,paid=0,absent=0,unexpected=0,negative=0;
        var wire=registered("transport/electric_wire/28350");
        var magnet=List.of(wire,tool(actor,"iron_wirecutter"),wire,
            wire,form("steel_galvanized","casing_machine"),wire,wire,tool(actor,"iron_wrench"),wire);
        if(control(actor,menu,"machine/energy_converter/10031",magnet,Map.of(1,400,7,800),issues))controls++;
        var rod=form("bronze","stick_long");var gear=form("bronze","gear_gt");
        var loom=List.of(rod,tool(actor,"iron_hardhammer"),rod,gear,form("bronze","casing_machine"),
            gear,rod,tool(actor,"iron_wrench"),rod);
        if(control(actor,menu,"machine/basic_processing/20211",loom,Map.of(1,400,7,800),issues))controls++;

        for(boolean polarizer:new boolean[]{true,false})for(int i=0;i<MATERIALS.size();i++){
            var source=new Source((polarizer?20221:20301)+i,MATERIALS.get(i),polarizer);
            var legal=grid(actor,source);
            require(legal.size()==9&&legal.stream().allMatch(s->!s.isEmpty()&&s.getCount()==1),"registered source fixture missing "+source.id());
            for(var wrong:wrongs(actor,source)){
                require(!wrong.replacement().isEmpty()&&wrong.replacement().getCount()==1
                    &&!ItemStack.matches(legal.get(wrong.slot()),wrong.replacement()),"invalid registered negative "+wrong.reason());
                try{
                    reject(actor,menu,legal,wrong.slot(),wrong.replacement(),source.id());negative++;
                    System.out.println(MARKER+"_NEGATIVE id="+source.id()+" reason="+wrong.reason()+" noPreviewNoDebit=true");
                }catch(GameTestAssertException failure){
                    issues.add(source.id()+" "+wrong.reason()+": "+failure.getMessage());reset(menu);
                }
            }
            String path="machine/basic_processing/"+source.id();
            var expected=registered(path);
            String label="id="+source.id()+" material="+source.material()+" family="+(polarizer?"Polarizer":"MagneticSeparator");
            try {
                for(int slot=0;slot<9;slot++)menu.getSlot(slot+1).set(legal.get(slot).copy());
                var preview=menu.getSlot(0).getItem().copy();
                for(int slot=0;slot<9;slot++)require(ItemStack.matches(legal.get(slot),menu.getSlot(slot+1).getItem()),"legal preview debited");
                if(preview.isEmpty()){
                    reject(actor,menu,legal,0,legal.getFirst(),source.id());absent++;
                    issues.add(label+" ABSENT_NO_DEBIT");
                    System.out.println(MARKER+" "+label+" preview=EMPTY actualTake=EMPTY unchangedSlots=9 result=ABSENT_NO_DEBIT");
                }else if(ItemStack.matches(preview,expected)){
                    require(!take(actor,menu,path,legal,source.costs()).isEmpty(),"legal source payment missing");
                    paid++;
                    System.out.println(MARKER+" "+label+" actualTake=1 paidParts=7 toolWear="+source.costs()+" repeatFreeTake=false result=PAID");
                }else {
                    unexpected++;issues.add(label+" unexpected preview "+BuiltInRegistries.ITEM.getKey(preview.getItem()));
                    System.out.println(MARKER+" "+label+" preview="+BuiltInRegistries.ITEM.getKey(preview.getItem())
                        +" unchangedSlots=9 result=UNEXPECTED_PREVIEW_NOT_TAKEN");reset(menu);
                }
            }catch(GameTestAssertException failure){
                issues.add(label+" legal observation: "+failure.getMessage());reset(menu);
            }
        }
        actor.closeContainer();
        System.out.println(MARKER+"_SUMMARY legalFixedGrids=10 controlsPaid="+controls+" targetPaid="+paid
            +" absentNoDebit="+absent+" unexpectedPreview="+unexpected+" negativeNoDebit="+negative+" issues="+issues);
        require(controls==2&&paid==10&&negative==80&&issues.isEmpty(),"actual MU acquisition discrepancies: "+issues);
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void acquiredGalvanizedSteelPolarizerPaysActualSource(GameTestHelper helper) {
        acquired(helper,new Source(20221,MATERIALS.get(0),true),32);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void acquiredAluminiumPolarizerPaysActualSource(GameTestHelper helper) {
        acquired(helper,new Source(20222,MATERIALS.get(1),true),128);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void acquiredStainlessSteelPolarizerPaysActualSource(GameTestHelper helper) {
        acquired(helper,new Source(20223,MATERIALS.get(2),true),512);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void acquiredChromiumPolarizerPaysActualSource(GameTestHelper helper) {
        acquired(helper,new Source(20224,MATERIALS.get(3),true),2048);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void acquiredTitaniumPolarizerPaysActualSource(GameTestHelper helper) {
        acquired(helper,new Source(20225,MATERIALS.get(4),true),8192);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void acquiredGalvanizedSteelMagneticSeparatorPaysActualSource(GameTestHelper helper) {
        acquired(helper,new Source(20301,MATERIALS.get(0),false),32);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void acquiredAluminiumMagneticSeparatorPaysActualSource(GameTestHelper helper) {
        acquired(helper,new Source(20302,MATERIALS.get(1),false),128);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void acquiredStainlessSteelMagneticSeparatorPaysActualSource(GameTestHelper helper) {
        acquired(helper,new Source(20303,MATERIALS.get(2),false),512);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void acquiredChromiumMagneticSeparatorPaysActualSource(GameTestHelper helper) {
        acquired(helper,new Source(20304,MATERIALS.get(3),false),2048);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void acquiredTitaniumMagneticSeparatorPaysActualSource(GameTestHelper helper) {
        acquired(helper,new Source(20305,MATERIALS.get(4),false),8192);
    }

    private static void acquired(GameTestHelper helper,Source source,int nominal) {
        var actor=player(helper);var menu=bench(helper,actor);
        var paid=take(actor,menu,"machine/basic_processing/"+source.id(),grid(actor,source),source.costs());
        actor.closeContainer();
        var level=helper.getLevel();var pos=helper.absolutePos(new BlockPos(3,1,3));
        level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2,0,0));actor.setItemInHand(InteractionHand.MAIN_HAND,paid);
        var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
        require(paid.getItem() instanceof BlockItem block
            &&block.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,paid,hit)).consumesAction()
            &&actor.getMainHandItem().isEmpty(),"placement must spend exact acquired machine "+source.id());
        var key=ResourceLocation.parse("gt6modern:machine/basic_processing/"+source.id());
        require(level.getBlockState(pos).is(Gt6Blocks.machineBlocks().get(key).get())
            &&level.getBlockEntity(pos) instanceof MachineBlockEntity,"actual acquired host missing "+source.id());
        System.out.println(MARKER+"_ACQUIRED id="+source.id()+" actualPaidWorkbench=true placementSpent=true");
        B02PolarizerMagneticSeparatorPaidRuntimeDiagnosticGameTests.verifyPlaced(helper,source.id(),nominal,source.polarizer(),actor,pos);
    }

    private static List<ItemStack> grid(ServerPlayer actor,Source source){
        var screw=form(source.material(),"screw");var plate=form(source.material(),"plate");
        var casing=form(source.material(),"casing_machine");var wrench=tool(actor,"iron_wrench");
        var screwdriver=tool(actor,"iron_screwdriver");
        return source.polarizer()?List.of(screw,wrench,screw,plate,casing,plate,screw,screwdriver,screw)
            :List.of(screw,wrench,screw,screw,screwdriver,screw,plate,casing,plate);
    }

    private static List<Wrong> wrongs(ServerPlayer actor,Source source){
        var hammer=tool(actor,"iron_hardhammer");
        return List.of(new Wrong(0,form("bronze","screw"),"wrong-screw-material"),
            new Wrong(0,form(source.material(),"bolt"),"wrong-screw-form"),
            new Wrong(source.plateSlot(),form("bronze","plate"),"wrong-plate-material"),
            new Wrong(source.plateSlot(),form(source.material(),"plate_double"),"wrong-plate-thickness"),
            new Wrong(source.casingSlot(),form("bronze","casing_machine"),"wrong-casing-material"),
            new Wrong(source.casingSlot(),form(source.material(),"casing_machine_double"),"wrong-casing-thickness"),
            new Wrong(1,hammer,"wrong-wrench"),new Wrong(source.screwdriverSlot(),hammer,"wrong-screwdriver"));
    }

    private static ItemStack registered(String path){
        var id=ResourceLocation.parse("gt6modern:"+path);
        var item=BuiltInRegistries.ITEM.get(id);
        require(item!=Items.AIR&&BuiltInRegistries.ITEM.getKey(item).equals(id),"registered physical item absent "+id);
        return new ItemStack(item);
    }

    private static boolean control(ServerPlayer actor,CraftingMenu menu,String path,List<ItemStack> grid,
                                   Map<Integer,Integer> costs,List<String> issues){
        try {
            require(!take(actor,menu,path,grid,costs).isEmpty(),"paid control absent");
            System.out.println(MARKER+"_CONTROL path="+path+" actualTake=1 toolWear="+costs+" result=PAID");
            return true;
        }catch(GameTestAssertException failure){
            issues.add(path+" control: "+failure.getMessage());reset(menu);return false;
        }
    }

    private static void reset(CraftingMenu menu){
        menu.setCarried(ItemStack.EMPTY);
        for(int slot=0;slot<9;slot++)menu.getSlot(slot+1).set(ItemStack.EMPTY);
    }
}
