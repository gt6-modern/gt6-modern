// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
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

/** Source-defined fluidized-bed survival workbench diagnostic; no runtime or upstream acquisition claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03FluidBedBurningBoxAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private record Source(int id, String material) {}
    private static final List<Source> SOURCES = List.of(
        new Source(9000,"lead"),new Source(9001,"bismuth"),new Source(9002,"bronze"),
        new Source(9011,"arsenic_copper"),new Source(9012,"arsenic_bronze"),new Source(9003,"invar"),
        new Source(9004,"steel"),new Source(9005,"chromium"),new Source(9006,"titanium"),
        new Source(9010,"netherite"),new Source(9007,"tungsten"),new Source(9008,"tungstensteel"),
        new Source(9009,"tantalum_hafnium_carbide"));
    private record Wrong(int slot, ItemStack replacement, String reason) {}

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void fluidBedRegularSourceAcquisitionDiagnostic(GameTestHelper helper) { verify(helper,false); }

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void fluidBedDenseSourceAcquisitionDiagnostic(GameTestHelper helper) { verify(helper,true); }

    private static void verify(GameTestHelper helper,boolean dense) {
        var player=player(helper);
        var menu=bench(helper,player);
        var issues=new ArrayList<String>();
        int paid=0,absent=0,wrongPreview=0,negative=0,solid=0;
        var plate=form("bronze","plate_double");
        var boiler=List.of(ItemStack.EMPTY,plate,ItemStack.EMPTY,plate,tool(player,"iron_wrench"),
            plate,plate,tool(player,"iron_hardhammer"),plate);
        boolean boilerPaid=control(player,menu,"machine/boiler_tank/1202",boiler,Map.of(4,800,7,400),issues);
        for(var source:SOURCES) {
            int id=source.id()+(dense?50:0), solidId=id-7900;
            if(control(player,menu,"machine/burning_box_generator/"+solidId,grid(player,solidId),Map.of(4,800),issues))solid++;
            var legal=fluidBedGrid(player,source,dense);
            var wrong=List.of(
                new Wrong(0,form("copper",dense?"plate_quintuple":"plate"),"wrong-own-metal"),
                new Wrong(3,form("copper","plate_curved"),"wrong-curved-metal"),
                new Wrong(7,form("copper","rotor"),"wrong-rotor-metal"),
                new Wrong(1,form("copper",dense?"plate_double":"plate_dense"),"wrong-copper-thickness"),
                new Wrong(1,form("steel",dense?"plate_dense":"plate_double"),"wrong-copper-family"),
                new Wrong(6,new ItemStack(Items.BRICK),"brick-item-not-block"),
                new Wrong(4,tool(player,"iron_hardhammer"),"wrong-tool"));
            for(var w:wrong) {
                try {
                    reject(player,menu,legal,w.slot(),w.replacement(),id);
                    negative++;
                    System.out.println("B03_FLUIDBED_ACQUISITION_REJECT id="+id+" reason="+w.reason()+" noPreviewNoDebit=true");
                } catch(GameTestAssertException failed) {
                    issues.add(id+" invalid "+w.reason()+": "+failed.getMessage());
                    reset(menu);
                }
            }
            String path="machine/burning_box_generator/"+id;
            var key=ResourceLocation.parse("gt6modern:"+path);
            var expected=BuiltInRegistries.ITEM.get(key);
            require(expected!=Items.AIR&&BuiltInRegistries.ITEM.getKey(expected).equals(key),"missing registered target "+id);
            try {
                for(int i=0;i<9;i++)menu.getSlot(i+1).set(legal.get(i).copy());
                var preview=menu.getSlot(0).getItem().copy();
                for(int i=0;i<9;i++)require(ItemStack.matches(legal.get(i),menu.getSlot(i+1).getItem()),"legal preview debited input "+id);
                if(preview.isEmpty()) {
                    // The shared no-preview/no-debit witness checks the unchanged legal grid here.
                    reject(player,menu,legal,0,legal.getFirst(),id);
                    absent++;
                    issues.add(id+" ABSENT_NO_DEBIT");
                    System.out.println("B03_FLUIDBED_ACQUISITION id="+id+" material="+source.material()
                        +" dense="+dense+" preview=EMPTY actualTake=EMPTY unchangedSlots=9 result=ABSENT_NO_DEBIT");
                } else if(preview.is(expected)&&preview.getCount()==1) {
                    require(!take(player,menu,path,legal,Map.of(4,800)).isEmpty(),"paid target missing "+id);
                    paid++;
                    System.out.println("B03_FLUIDBED_ACQUISITION id="+id+" material="+source.material()
                        +" dense="+dense+" preview="+key+" actualTake=1 actualWrenchWear=800 consumedOtherSlots=8 repeatFreeTake=false result=PAID");
                } else {
                    wrongPreview++;
                    var found=BuiltInRegistries.ITEM.getKey(preview.getItem());
                    issues.add(id+" UNEXPECTED_PREVIEW "+found+" x"+preview.getCount());
                    System.out.println("B03_FLUIDBED_ACQUISITION id="+id+" material="+source.material()
                        +" dense="+dense+" preview="+found+" count="+preview.getCount()+" unchangedSlots=9 result=UNEXPECTED_PREVIEW_NOT_TAKEN");
                    reset(menu);
                }
            } catch(GameTestAssertException failed) {
                issues.add(id+" legal observation: "+failed.getMessage());
                reset(menu);
            }
        }
        player.closeContainer();
        System.out.println("B03_FLUIDBED_ACQUISITION_SUMMARY dense="+dense+" solidPaid="+solid+" boilerPaid="+boilerPaid
            +" targetPaid="+paid+" absentNoDebit="+absent+" unexpectedPreview="+wrongPreview+" negativeNoDebit="+negative
            +" issues="+issues);
        require(boilerPaid&&solid==13&&negative==13*7&&paid==13&&issues.isEmpty(),"actual fluidized bed acquisition discrepancies: "+issues);
        helper.succeed();
    }

    private static List<ItemStack> fluidBedGrid(ServerPlayer player,Source source,boolean dense) {
        var own=form(source.material(),dense?"plate_quintuple":"plate");
        var copper=form("copper",dense?"plate_dense":"plate_double");
        var curved=form(source.material(),"plate_curved");
        var rotor=form(source.material(),"rotor");
        var brick=new ItemStack(Items.BRICKS);
        return List.of(own,copper,own,curved,tool(player,"iron_wrench"),curved,brick,rotor,brick);
    }

    private static boolean control(ServerPlayer player,CraftingMenu menu,String path,List<ItemStack> inputs,
                                   Map<Integer,Integer> costs,List<String> issues) {
        try {
            require(!take(player,menu,path,inputs,costs).isEmpty(),"empty positive control");
            System.out.println("B03_FLUIDBED_ACQUISITION_CONTROL path="+path+" actualTake=1 toolWear="+costs+" result=PAID");
            return true;
        } catch(GameTestAssertException failed) {
            issues.add("positive control "+path+": "+failed.getMessage());
            reset(menu);
            return false;
        }
    }

    private static void reset(CraftingMenu menu) {
        menu.setCarried(ItemStack.EMPTY);
        for(int i=0;i<9;i++)menu.getSlot(i+1).set(ItemStack.EMPTY);
    }
}
