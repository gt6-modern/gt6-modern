// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Actual source workbench acquisition and paid obtained-host processing; supplied registered components and tools. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02SqueezerAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private record Source(int id, String material) {}
    private record Wrong(int slot, ItemStack replacement, String reason) {}
    private record Observation(String label, List<ItemStack> grid) {}
    private static final List<Source> SOURCES = List.of(new Source(20071,"bronze"),
        new Source(20072,"steel"),new Source(20073,"titanium"),new Source(20074,"tungstensteel"));

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void fourSqueezerTiersRequireSourceWorkbenchPayment(GameTestHelper helper) {
        var player=player(helper);var menu=bench(helper,player);
        var issues=new ArrayList<String>();
        int controls=0,paid=0,absent=0,unexpected=0,negative=0,steelExtras=0;
        for(var source:SOURCES) {
            int id=source.id();String own=source.material();
            int compressor=id+30;
            try {
                var control=take(player,menu,"machine/basic_processing/"+compressor,compressorGrid(player,own),Map.of(3,800));
                require(!control.isEmpty(),"empty corresponding compressor control");
                controls++;
                System.out.println("B02_SQUEEZER_CONTROL id="+compressor+" material="+own+" actualTake=1 actualWrenchWear=800 result=PAID");
            } catch(GameTestAssertException failure) {
                issues.add("control "+compressor+": "+failure.getMessage());reset(menu);
            }
            var legal=squeezerGrid(player,own,own,own,own,own);
            String wrongMetal=own.equals("bronze")?"steel":"bronze";
            var wrong=List.of(
                new Wrong(4,form(wrongMetal,"casing_machine_double"),"wrong-casing-material"),
                new Wrong(3,form(own,"plate_double"),"wrong-plate-thickness"),
                new Wrong(0,form(wrongMetal,"stick"),"wrong-rod-material"),
                new Wrong(1,form(wrongMetal,"spring"),"wrong-spring-material"),
                new Wrong(7,tool(player,"iron_hardhammer"),"wrong-tool"));
            for(var w:wrong) {
                try {
                    reject(player,menu,legal,w.slot(),w.replacement(),id);
                    negative++;
                    System.out.println("B02_SQUEEZER_REJECT id="+id+" reason="+w.reason()+" noPreviewNoDebit=true");
                } catch(GameTestAssertException failure) {
                    issues.add(id+" "+w.reason()+": "+failure.getMessage());reset(menu);
                }
            }
            var observations=new ArrayList<Observation>();
            observations.add(new Observation(own,legal));
            if(id==20072) {
                observations.add(new Observation("knightmetal",squeezerGrid(player,"knightmetal","knightmetal","knightmetal","knightmetal","knightmetal")));
                observations.add(new Observation("meteoric_steel",squeezerGrid(player,"meteoric_steel","meteoric_steel","meteoric_steel","meteoric_steel","meteoric_steel")));
                observations.add(new Observation("mixed-ANY.Steel",squeezerGrid(player,"steel","knightmetal","meteoric_steel","knightmetal","steel")));
            }
            for(var observation:observations) {
                String path="machine/basic_processing/"+id;
                var key=ResourceLocation.parse("gt6modern:"+path);var expected=BuiltInRegistries.ITEM.get(key);
                require(expected!=Items.AIR&&BuiltInRegistries.ITEM.getKey(expected).equals(key),"registered source machine absent "+id);
                var grid=observation.grid();
                try {
                    for(int i=0;i<9;i++)menu.getSlot(i+1).set(grid.get(i).copy());
                    var preview=menu.getSlot(0).getItem().copy();
                    for(int i=0;i<9;i++)require(ItemStack.matches(grid.get(i),menu.getSlot(i+1).getItem()),"legal preview debited input");
                    if(preview.isEmpty()) {
                        reject(player,menu,grid,0,grid.getFirst(),id);
                        absent++;issues.add(id+" "+observation.label()+" ABSENT_NO_DEBIT");
                        System.out.println("B02_SQUEEZER_ACQUISITION id="+id+" material="+observation.label()
                            +" preview=EMPTY actualTake=EMPTY unchangedSlots=9 result=ABSENT_NO_DEBIT");
                    } else if(preview.is(expected)&&preview.getCount()==1) {
                        require(!take(player,menu,path,grid,Map.of(7,800)).isEmpty(),"legal paid squeezer missing");
                        if(observation.label().equals(own))paid++;else steelExtras++;
                        System.out.println("B02_SQUEEZER_ACQUISITION id="+id+" material="+observation.label()
                            +" preview="+key+" actualTake=1 paidComponents=5 actualWrenchWear=800 repeatFreeTake=false result=PAID");
                    } else {
                        unexpected++;issues.add(id+" "+observation.label()+" unexpected preview "+BuiltInRegistries.ITEM.getKey(preview.getItem()));
                        System.out.println("B02_SQUEEZER_ACQUISITION id="+id+" material="+observation.label()
                            +" preview="+BuiltInRegistries.ITEM.getKey(preview.getItem())+" unchangedSlots=9 result=UNEXPECTED_PREVIEW_NOT_TAKEN");
                        reset(menu);
                    }
                } catch(GameTestAssertException failure) {
                    issues.add(id+" "+observation.label()+" legal observation: "+failure.getMessage());reset(menu);
                }
            }
        }
        player.closeContainer();
        System.out.println("B02_SQUEEZER_ACQUISITION_SUMMARY compressorPaid="+controls+" targetPaid="+paid
            +" steelExtraPaid="+steelExtras+" absentNoDebit="+absent+" unexpectedPreview="+unexpected+" negativeNoDebit="+negative
            +" issues="+issues);
        require(controls==4&&paid==4&&steelExtras==3&&negative==20&&issues.isEmpty(),"actual Squeezer acquisition discrepancies: "+issues);
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=260)
    public void paidBronzeSqueezerPlacesAndPaysSourceSlime(GameTestHelper helper) {
        acquireAndProcess(helper,SOURCES.get(0),32,4);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=260)
    public void paidSteelSqueezerPlacesAndPaysSourceSlime(GameTestHelper helper) {
        acquireAndProcess(helper,SOURCES.get(1),128,8);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=260)
    public void paidTitaniumSqueezerPlacesAndPaysSourceSlime(GameTestHelper helper) {
        acquireAndProcess(helper,SOURCES.get(2),512,16);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=260)
    public void paidTungstensteelSqueezerPlacesAndPaysSourceSlime(GameTestHelper helper) {
        acquireAndProcess(helper,SOURCES.get(3),2048,32);
    }

    private static void acquireAndProcess(GameTestHelper helper,Source source,int packet,int parallel) {
        var actor=player(helper);var menu=bench(helper,actor);var level=helper.getLevel();
        var material=source.material();
        var paid=take(actor,menu,"machine/basic_processing/"+source.id(),
            squeezerGrid(actor,material,material,material,material,material),Map.of(7,800));
        actor.closeContainer();
        var pos=helper.absolutePos(new BlockPos(3,1,3));
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(0,0,2));actor.setYRot(0);
        actor.setItemInHand(InteractionHand.MAIN_HAND,paid);
        var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
        require(paid.getItem() instanceof BlockItem block
            &&block.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,paid,hit)).consumesAction()
            &&actor.getMainHandItem().isEmpty(),"placement did not spend exact obtained Squeezer "+source.id());
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity,"paid Squeezer host missing");
        var host=(MachineBlockEntity)level.getBlockEntity(pos);
        require(host.entry().legacyId()==source.id()&&host.basicProcessing()!=null,"paid Squeezer host mismatch");
        System.out.println("B02_SQUEEZER_ACQUIRED_RUNTIME id="+source.id()+" placement=PAID_WORKBENCH");
        B02SqueezerPaidRuntimeDiagnosticGameTests.verifyPaidSlime(helper,host,
            new B02SqueezerPaidRuntimeDiagnosticGameTests.Source(source.id(),packet,parallel));
    }

    private static List<ItemStack> squeezerGrid(ServerPlayer player,String rod,String spring,String topPlate,String casing,String bottomPlate) {
        return List.of(form(rod,"stick"),form(spring,"spring"),ItemStack.EMPTY,
            form(topPlate,"plate_triple"),form(casing,"casing_machine_double"),ItemStack.EMPTY,
            form(bottomPlate,"plate_triple"),tool(player,"iron_wrench"),ItemStack.EMPTY);
    }

    private static List<ItemStack> compressorGrid(ServerPlayer player,String material) {
        var plate=form(material,"plate_quintuple");
        return List.of(plate,plate,form(material,"stick"),tool(player,"iron_wrench"),
            form(material,"casing_machine_double"),form(material,"spring"),ItemStack.EMPTY,ItemStack.EMPTY,ItemStack.EMPTY);
    }

    private static void reset(CraftingMenu menu) {
        menu.setCarried(ItemStack.EMPTY);
        for(int i=1;i<=9;i++)menu.getSlot(i).set(ItemStack.EMPTY);
    }
}
