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
import org.gt6modern.neoforge.gametest.B02MixerPaidRuntimeDiagnosticGameTests;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Pinned Loader1392–1395: actual mechanical Mixer survival acquisition, not supplied-host processing. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02MechanicalMixerAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private record Source(int id,String material,String plate) {}
    private record Wrong(int slot,ItemStack replacement,String reason) {}
    private static final List<Source> SOURCES=List.of(new Source(20181,"bronze","plate"),
        new Source(20182,"steel","plate_double"),new Source(20183,"titanium","plate_triple"),
        new Source(20184,"tungstensteel","plate_quadruple"));

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void fourMechanicalMixerTiersRequireSourceWorkbenchPayment(GameTestHelper helper) {
        var player=player(helper);var menu=bench(helper,player);
        require(!player.getAbilities().instabuild,"actual survival workbench fixture missing");
        var issues=new ArrayList<String>();
        var plate=form("bronze","plate_double");
        var boiler=List.of(ItemStack.EMPTY,plate,ItemStack.EMPTY,plate,tool(player,"iron_wrench"),
            plate,plate,tool(player,"iron_hardhammer"),plate);
        var pipeKey=ResourceLocation.parse("gt6modern:transport/fluid_pipe/26162");
        var pipeItem=BuiltInRegistries.ITEM.get(pipeKey);
        require(pipeItem!=Items.AIR&&BuiltInRegistries.ITEM.getKey(pipeItem).equals(pipeKey),"registered medium stainless pipe control absent");
        var washer=List.of(form("stainless_steel","rotor"),new ItemStack(pipeItem),form("steel","gear_gt_small"),
            tool(player,"iron_wrench"),form("steel","casing_machine"),form("steel","gear_gt_small"),
            ItemStack.EMPTY,ItemStack.EMPTY,ItemStack.EMPTY);
        int controls=0,paid=0,absent=0,unexpected=0,negative=0;
        if(control(player,menu,"machine/boiler_tank/1202",boiler,Map.of(4,800,7,400),issues))controls++;
        if(control(player,menu,"machine/basic_processing/20552",washer,Map.of(3,800),issues))controls++;
        for(var source:SOURCES) {
            int id=source.id();String own=source.material();
            var canonical=grid(player,source,own,own);
            require(canonical.stream().allMatch(s->!s.isEmpty()&&s.getCount()==1),"registered canonical Mixer fixture missing "+id);
            String wrongMetal=own.equals("bronze")?"steel":"bronze";
            String wrongPlate=source.plate().equals("plate")?"plate_double":"plate";
            var wrong=List.of(new Wrong(0,form("stainless_steel",wrongPlate),"wrong-stainless-thickness"),
                new Wrong(4,form("bronze","rotor"),"wrong-rotor-material"),
                new Wrong(1,form(wrongMetal,"casing_machine"),"wrong-casing-material"),
                new Wrong(7,form(wrongMetal,"stick"),"wrong-stick-material"),
                new Wrong(6,tool(player,"iron_screwdriver"),"wrong-hammer"),
                new Wrong(8,tool(player,"iron_screwdriver"),"wrong-wrench"));
            for(var w:wrong) {
                require(!w.replacement().isEmpty(),"registered negative fixture missing "+w.reason());
                try {
                    reject(player,menu,canonical,w.slot(),w.replacement(),id);negative++;
                    System.out.println("B02_MECHANICAL_MIXER_ACQUISITION_NEGATIVE id="+id+" reason="+w.reason()+" noPreviewNoDebit=true");
                } catch(GameTestAssertException failure) {
                    issues.add(id+" "+w.reason()+": "+failure.getMessage());reset(menu);
                }
            }
            var members=id==20182?List.of("steel","knightmetal","meteoric_steel"):List.of(own);
            for(var casing:members)for(var rod:members) {
                var legal=grid(player,source,casing,rod);
                require(legal.stream().allMatch(s->!s.isEmpty()&&s.getCount()==1),"registered legal Mixer fixture missing "+id);
                String path="machine/basic_processing/"+id;
                var key=ResourceLocation.parse("gt6modern:"+path);var expected=BuiltInRegistries.ITEM.get(key);
                require(expected!=Items.AIR&&BuiltInRegistries.ITEM.getKey(expected).equals(key),"registered Mixer missing "+id);
                String label="id="+id+" casing="+casing+" rod="+rod+" stainlessForm="+source.plate();
                try {
                    for(int i=0;i<9;i++)menu.getSlot(i+1).set(legal.get(i).copy());
                    var preview=menu.getSlot(0).getItem().copy();
                    for(int i=0;i<9;i++)require(ItemStack.matches(legal.get(i),menu.getSlot(i+1).getItem()),"legal preview debited input");
                    if(preview.isEmpty()) {
                        reject(player,menu,legal,0,legal.getFirst(),id);absent++;
                        issues.add(label+" ABSENT_NO_DEBIT");
                        System.out.println("B02_MECHANICAL_MIXER_ACQUISITION "+label+" preview=EMPTY actualTake=EMPTY unchangedSlots=9 result=ABSENT_NO_DEBIT");
                    } else if(preview.is(expected)&&preview.getCount()==1) {
                        require(!take(player,menu,path,legal,Map.of(6,400,8,800)).isEmpty(),"legal paid Mixer missing");paid++;
                        System.out.println("B02_MECHANICAL_MIXER_ACQUISITION "+label+" actualTake=1 paidParts=7 hammerWear=400 wrenchWear=800 repeatFreeTake=false result=PAID");
                    } else {
                        unexpected++;issues.add(label+" unexpected preview "+BuiltInRegistries.ITEM.getKey(preview.getItem()));
                        System.out.println("B02_MECHANICAL_MIXER_ACQUISITION "+label+" preview="+BuiltInRegistries.ITEM.getKey(preview.getItem())
                            +" unchangedSlots=9 result=UNEXPECTED_PREVIEW_NOT_TAKEN");reset(menu);
                    }
                } catch(GameTestAssertException failure) {
                    issues.add(label+" legal observation: "+failure.getMessage());reset(menu);
                }
            }
        }
        player.closeContainer();
        System.out.println("B02_MECHANICAL_MIXER_ACQUISITION_SUMMARY controlsPaid="+controls+" targetPaid="+paid
            +" absentNoDebit="+absent+" unexpectedPreview="+unexpected+" negativeNoDebit="+negative+" issues="+issues);
        require(controls==2&&paid==12&&negative==24&&issues.isEmpty(),"actual mechanical Mixer acquisition discrepancies: "+issues);
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=400)
    public void acquiredBronzeMechanicalMixerPaysActualSource(GameTestHelper helper) {
        acquired(helper,SOURCES.get(0),32,4);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=400)
    public void acquiredSteelMechanicalMixerPaysActualSource(GameTestHelper helper) {
        acquired(helper,SOURCES.get(1),128,8);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=400)
    public void acquiredTitaniumMechanicalMixerPaysActualSource(GameTestHelper helper) {
        acquired(helper,SOURCES.get(2),512,16);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=400)
    public void acquiredTungstensteelMechanicalMixerPaysActualSource(GameTestHelper helper) {
        acquired(helper,SOURCES.get(3),2048,32);
    }

    private static void acquired(GameTestHelper helper,Source source,int nominal,int parallel) {
        var actor=player(helper);var menu=bench(helper,actor);
        var paid=take(actor,menu,"machine/basic_processing/"+source.id(),
            grid(actor,source,source.material(),source.material()),Map.of(6,400,8,800));
        actor.closeContainer();
        var level=helper.getLevel();var relative=new BlockPos(3,1,3);var pos=helper.absolutePos(relative);
        level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2,0,0));actor.setItemInHand(InteractionHand.MAIN_HAND,paid);
        var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
        require(paid.getItem() instanceof BlockItem block
            &&block.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,paid,hit)).consumesAction()
            &&actor.getMainHandItem().isEmpty(),"placement must spend exact acquired machine "+source.id());
        var key=ResourceLocation.parse("gt6modern:machine/basic_processing/"+source.id());
        require(level.getBlockState(pos).is(Gt6Blocks.machineBlocks().get(key).get())
            &&level.getBlockEntity(pos) instanceof MachineBlockEntity,"actual acquired host missing "+source.id());
        System.out.println("B02_MECHANICALMIXER_ACQUIRED id="+source.id()+" actualPaidWorkbench=true placementSpent=true");
        B02MixerPaidRuntimeDiagnosticGameTests.verifyPlacedMechanicalMixer(helper,source.id(),nominal,parallel,actor,relative);
    }

    private static List<ItemStack> grid(ServerPlayer player,Source source,String casing,String rod) {
        var plate=form("stainless_steel",source.plate());
        return List.of(plate,form(casing,"casing_machine"),plate,
            plate,form("stainless_steel","rotor"),plate,
            tool(player,"iron_hardhammer"),form(rod,"stick"),tool(player,"iron_wrench"));
    }

    private static boolean control(ServerPlayer player,CraftingMenu menu,String path,List<ItemStack> grid,
                                   Map<Integer,Integer> costs,List<String> issues) {
        try {
            require(!take(player,menu,path,grid,costs).isEmpty(),"paid positive control missing");
            System.out.println("B02_MECHANICAL_MIXER_ACQUISITION_CONTROL path="+path+" actualTake=1 toolWear="+costs+" result=PAID");
            return true;
        } catch(GameTestAssertException failure) {
            issues.add(path+" control: "+failure.getMessage());reset(menu);return false;
        }
    }

    private static void reset(CraftingMenu menu) {
        menu.setCarried(ItemStack.EMPTY);
        for(int i=0;i<9;i++)menu.getSlot(i+1).set(ItemStack.EMPTY);
    }
}
