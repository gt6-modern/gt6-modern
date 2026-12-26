// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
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

/** Loader1412–15/1532–35: representative actual survival acquisition, not exhaustive aliases or runtime. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02LoomLaminatorAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER="B02_LOOM_LAMINATOR_ACQUISITION";
    private enum Family { LOOM, LAMINATOR }
    private record Source(Family family,int id,String material) {
        Map<Integer,Integer> costs() {return family==Family.LOOM?Map.of(1,400,7,800):Map.of(1,800);}
        int parts() {return family==Family.LOOM?7:8;}
        List<String> coppers() {return family==Family.LOOM?List.of("not_applicable"):List.of("copper","annealed_copper");}
    }
    private record Wrong(int slot,ItemStack replacement,String reason) {}
    private static final List<Source> SOURCES=List.of(
        new Source(Family.LOOM,20211,"bronze"),new Source(Family.LOOM,20212,"steel"),
        new Source(Family.LOOM,20213,"titanium"),new Source(Family.LOOM,20214,"tungstensteel"),
        new Source(Family.LAMINATOR,20391,"steel"),new Source(Family.LAMINATOR,20392,"invar"),
        new Source(Family.LAMINATOR,20393,"titanium"),new Source(Family.LAMINATOR,20394,"tungsten_carbide"));

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void eightMechanicalLoomLaminatorTiersRequireSourceWorkbenchPayment(GameTestHelper helper) {
        var actor=player(helper);var menu=bench(helper,actor);
        require(!actor.getAbilities().instabuild,"actual survival workbench absent");
        var issues=new ArrayList<String>();
        int controls=0,paid=0,absent=0,unexpected=0,negative=0;
        var steelGear=form("steel","gear_gt");
        var rollFormer=List.of(tool(actor,"iron_wrench"),steelGear,ItemStack.EMPTY,
            steelGear,form("steel","casing_machine_double"),steelGear,
            ItemStack.EMPTY,steelGear,tool(actor,"iron_hardhammer"));
        var pipeKey=ResourceLocation.parse("gt6modern:transport/fluid_pipe/26142");
        var pipeItem=BuiltInRegistries.ITEM.get(pipeKey);
        require(pipeItem!=Items.AIR&&BuiltInRegistries.ITEM.getKey(pipeItem).equals(pipeKey),"registered Dryer control pipe absent");
        var brick=new ItemStack(Items.BRICKS);
        var dryer=List.of(tool(actor,"iron_wrench"),new ItemStack(pipeItem),tool(actor,"iron_hardhammer"),
            brick,form("steel","casing_machine"),brick,brick,form("copper","plate_double"),brick);
        if(control(actor,menu,20132,rollFormer,Map.of(0,800,8,400),issues))controls++;
        if(control(actor,menu,20311,dryer,Map.of(0,800,2,400),issues))controls++;

        for(var source:SOURCES) {
            var canonical=grid(actor,source,Collections.nCopies(7,source.material()),source.coppers().getFirst());
            checkGrid(source,canonical);
            for(var wrong:wrongs(actor,source)) {
                require(!wrong.replacement().isEmpty()&&wrong.replacement().getCount()==1
                    &&!ItemStack.matches(canonical.get(wrong.slot()),wrong.replacement()),"invalid registered negative "+wrong.reason());
                try {
                    reject(actor,menu,canonical,wrong.slot(),wrong.replacement(),source.id());negative++;
                    System.out.println(MARKER+"_NEGATIVE id="+source.id()+" family="+source.family()
                        +" reason="+wrong.reason()+" noPreviewNoDebit=true");
                } catch(GameTestAssertException failure) {
                    issues.add(source.id()+" "+wrong.reason()+": "+failure.getMessage());reset(menu);
                }
            }
            for(var copper:source.coppers())for(var materials:representativeOwnMaterials(source.material())) {
                var legal=grid(actor,source,materials,copper);checkGrid(source,legal);
                String path="machine/basic_processing/"+source.id();var key=ResourceLocation.parse("gt6modern:"+path);
                var expected=BuiltInRegistries.ITEM.get(key);
                require(expected!=Items.AIR&&BuiltInRegistries.ITEM.getKey(expected).equals(key),"registered target absent "+key);
                String label="id="+source.id()+" family="+source.family()+" materials="+materials+" copper="+copper;
                try {
                    for(int i=0;i<9;i++)menu.getSlot(i+1).set(legal.get(i).copy());
                    var preview=menu.getSlot(0).getItem().copy();
                    for(int i=0;i<9;i++)require(ItemStack.matches(legal.get(i),menu.getSlot(i+1).getItem()),"legal preview debited");
                    if(preview.isEmpty()) {
                        reject(actor,menu,legal,0,legal.getFirst(),source.id());absent++;
                        issues.add(label+" ABSENT_NO_DEBIT");
                        System.out.println(MARKER+" "+label+" preview=EMPTY actualTake=EMPTY unchangedSlots=9 result=ABSENT_NO_DEBIT");
                    } else if(ItemStack.matches(preview,new ItemStack(expected))) {
                        require(!take(actor,menu,path,legal,source.costs()).isEmpty(),"legal paid acquisition missing");paid++;
                        System.out.println(MARKER+" "+label+" actualTake=1 paidParts="+source.parts()
                            +" toolWear="+source.costs()+" repeatFreeTake=false result=PAID");
                    } else {
                        unexpected++;issues.add(label+" unexpected preview "+BuiltInRegistries.ITEM.getKey(preview.getItem()));
                        System.out.println(MARKER+" "+label+" preview="+BuiltInRegistries.ITEM.getKey(preview.getItem())
                            +" unchangedSlots=9 result=UNEXPECTED_PREVIEW_NOT_TAKEN");reset(menu);
                    }
                } catch(GameTestAssertException failure) {
                    issues.add(label+" legal observation: "+failure.getMessage());reset(menu);
                }
            }
        }
        actor.closeContainer();
        System.out.println(MARKER+"_SUMMARY representativeLegalSamples=63 controlsPaid="+controls+" targetPaid="+paid
            +" absentNoDebit="+absent+" unexpectedPreview="+unexpected+" negativeNoDebit="+negative+" issues="+issues);
        require(controls==2&&paid==63&&negative==68&&issues.isEmpty(),"actual Loom/Laminator sampled acquisition discrepancies: "+issues);
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void acquiredBronzeLoomPaysActualSource(GameTestHelper helper) {
        acquired(helper,SOURCES.get(0),32);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void acquiredSteelLoomPaysActualSource(GameTestHelper helper) {
        acquired(helper,SOURCES.get(1),128);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void acquiredTitaniumLoomPaysActualSource(GameTestHelper helper) {
        acquired(helper,SOURCES.get(2),512);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void acquiredTungstensteelLoomPaysActualSource(GameTestHelper helper) {
        acquired(helper,SOURCES.get(3),2048);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void acquiredSteelLaminatorPaysActualSource(GameTestHelper helper) {
        acquired(helper,SOURCES.get(4),32);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void acquiredInvarLaminatorPaysActualSource(GameTestHelper helper) {
        acquired(helper,SOURCES.get(5),128);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void acquiredTitaniumLaminatorPaysActualSource(GameTestHelper helper) {
        acquired(helper,SOURCES.get(6),512);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void acquiredTungstenCarbideLaminatorPaysActualSource(GameTestHelper helper) {
        acquired(helper,SOURCES.get(7),2048);
    }

    private static void acquired(GameTestHelper helper,Source source,int nominal) {
        var actor=player(helper);var menu=bench(helper,actor);
        var paid=take(actor,menu,"machine/basic_processing/"+source.id(),
            grid(actor,source,Collections.nCopies(7,source.material()),source.coppers().getFirst()),source.costs());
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
        B02LoomLaminatorPaidRuntimeDiagnosticGameTests.verifyPlaced(helper,source.id(),nominal,
            source.family()==Family.LOOM,actor,pos);
    }

    /** Steel material positions are ordered [0,2,3,4,5,6,8]; test each alternative independently plus mixed controls. */
    private static List<List<String>> representativeOwnMaterials(String material) {
        var canonical=Collections.nCopies(7,material);
        if(!material.equals("steel"))return List.of(canonical);
        var samples=new ArrayList<List<String>>();samples.add(canonical);
        for(String alias:List.of("knightmetal","meteoric_steel")){
            for(int i=0;i<7;i++){
                var independent=new ArrayList<>(canonical);independent.set(i,alias);samples.add(List.copyOf(independent));
            }
            samples.add(Collections.nCopies(7,alias));
        }
        samples.add(List.of("steel","knightmetal","meteoric_steel","steel","knightmetal","meteoric_steel","steel"));
        require(samples.size()==18&&new HashSet<>(samples).size()==18,"non-distinct representative Steel samples");
        return List.copyOf(samples);
    }

    private static List<ItemStack> grid(ServerPlayer actor,Source source,List<String> own,String copper) {
        String rod=source.family()==Family.LOOM?"stick_long":"stick";
        String gear=source.family()==Family.LOOM?"gear_gt":"gear_gt_small";
        var centerTool=tool(actor,source.family()==Family.LOOM?"iron_hardhammer":"iron_wrench");
        var bottom=source.family()==Family.LOOM?tool(actor,"iron_wrench"):form(copper,"plate_double");
        return List.of(form(own.get(0),rod),centerTool,form(own.get(1),rod),
            form(own.get(2),gear),form(own.get(3),"casing_machine"),form(own.get(4),gear),
            form(own.get(5),rod),bottom,form(own.get(6),rod));
    }

    private static void checkGrid(Source source,List<ItemStack> grid) {
        require(grid.size()==9&&grid.stream().allMatch(s->!s.isEmpty()&&s.getCount()==1),
            "registered source input missing "+source.id());
    }

    private static List<Wrong> wrongs(ServerPlayer actor,Source source) {
        String own=source.material();var screwdriver=tool(actor,"iron_screwdriver");
        if(source.family()==Family.LOOM) {
            String wrong=own.equals("bronze")?"steel":"bronze";
            return List.of(new Wrong(0,form(wrong,"stick_long"),"wrong-rod-material"),
                new Wrong(0,form(own,"stick"),"wrong-rod-length"),new Wrong(3,form(wrong,"gear_gt"),"wrong-gear-material"),
                new Wrong(3,form(own,"gear_gt_small"),"wrong-gear-size"),new Wrong(4,form(wrong,"casing_machine"),"wrong-casing-material"),
                new Wrong(4,form(own,"casing_machine_double"),"wrong-casing-thickness"),new Wrong(1,screwdriver,"wrong-hammer"),
                new Wrong(7,screwdriver,"wrong-wrench"));
        }
        return List.of(new Wrong(0,form("bronze","stick"),"wrong-rod-material"),
            new Wrong(0,form(own,"stick_long"),"wrong-rod-length"),new Wrong(3,form("bronze","gear_gt_small"),"wrong-gear-material"),
            new Wrong(3,form(own,"gear_gt"),"wrong-gear-size"),new Wrong(4,form("bronze","casing_machine"),"wrong-casing-material"),
            new Wrong(4,form(own,"casing_machine_double"),"wrong-casing-thickness"),new Wrong(7,form("copper","plate"),"wrong-copper-thickness"),
            new Wrong(7,form("bronze","plate_double"),"wrong-copper-material"),new Wrong(1,screwdriver,"wrong-wrench"));
    }

    private static boolean control(ServerPlayer actor,CraftingMenu menu,int id,List<ItemStack> grid,
            Map<Integer,Integer> costs,List<String> issues) {
        try {
            require(!take(actor,menu,"machine/basic_processing/"+id,grid,costs).isEmpty(),"paid control absent");
            System.out.println(MARKER+"_CONTROL id="+id+" actualTake=1 toolWear="+costs+" result=PAID");
            return true;
        } catch(GameTestAssertException failure) {
            issues.add(id+" control: "+failure.getMessage());reset(menu);return false;
        }
    }

    private static void reset(CraftingMenu menu) {
        menu.setCarried(ItemStack.EMPTY);
        for(int i=0;i<9;i++)menu.getSlot(i+1).set(ItemStack.EMPTY);
    }
}
