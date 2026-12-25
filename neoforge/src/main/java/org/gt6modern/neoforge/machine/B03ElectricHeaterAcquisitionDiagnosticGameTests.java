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

/** Pinned Loader 817–821: real source-pattern survival acquisition, not heater runtime. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03ElectricHeaterAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private record Source(int id,String material,int wire,int wrongWidth,int wrongMaterial,int cable) {}
    private record Wrong(int slot,ItemStack replacement,String reason) {}
    private static final List<Source> SOURCES=List.of(
        new Source(10001,"steel_galvanized",28350,28351,28300,28366),
        new Source(10001,"steel_galvanized",28400,28401,28300,28416),
        new Source(10002,"aluminium",28301,28300,28351,28317),
        new Source(10003,"stainless_steel",28603,28600,28353,28619),
        new Source(10004,"chromium",28907,28903,28357,28923),
        new Source(10005,"titanium",29365,29357,28365,0));

    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void allFiveElectricHeaterSourceWorkbenchPatterns(GameTestHelper helper) {
        var player=player(helper);
        var menu=bench(helper,player);
        var issues=new ArrayList<String>();
        var lathe=List.of(form("bronze","screw"),form("diamond","plate_gem_tiny"),form("bronze","gear_gt_small"),
            tool(player,"iron_screwdriver"),form("bronze","casing_machine_double"),form("bronze","gear_gt"),
            ItemStack.EMPTY,ItemStack.EMPTY,ItemStack.EMPTY);
        var plate=form("bronze","plate_double");
        var boiler=List.of(ItemStack.EMPTY,plate,ItemStack.EMPTY,plate,tool(player,"iron_wrench"),
            plate,plate,tool(player,"iron_hardhammer"),plate);
        boolean lathePaid=control(player,menu,"machine/basic_processing/20041",lathe,Map.of(3,400),issues);
        boolean boilerPaid=control(player,menu,"machine/boiler_tank/1202",boiler,Map.of(4,800,7,400),issues);
        int paid=0,absent=0,wrongPreview=0,negative=0;
        for(var source:SOURCES) {
            int id=source.id();
            var screw=form(source.material(),"screw");
            var casing=form(source.material(),"casing_machine_double");
            var wire=transport("electric_wire",source.wire());
            var screwdriver=tool(player,"iron_screwdriver");
            var legal=List.of(screw,wire,screw,wire,casing,wire,screw,wire,screwdriver);
            require(legal.stream().allMatch(s->!s.isEmpty()&&s.getCount()==1),"legal fixture missing "+id);
            var wrong=new ArrayList<>(List.of(
                new Wrong(4,form("bronze","casing_machine_double"),"wrong-casing"),
                new Wrong(0,form("bronze","screw"),"wrong-screw"),
                new Wrong(1,transport("electric_wire",source.wrongWidth()),"wrong-wire-width"),
                new Wrong(1,transport("electric_wire",source.wrongMaterial()),"wrong-wire-material"),
                new Wrong(8,tool(player,"iron_wrench"),"wrong-tool")));
            if(source.cable()!=0)wrong.add(new Wrong(1,transport("electric_cable",source.cable()),"insulated-wire"));
            for(var w:wrong) {
                try {
                    require(!w.replacement().isEmpty(),"negative fixture missing");
                    reject(player,menu,legal,w.slot(),w.replacement(),id);
                    negative++;
                    System.out.println("B03_ELECTRIC_HEATER_ACQUISITION_REJECT id="+id+" wire="+source.wire()
                        +" reason="+w.reason()+" noPreviewNoDebit=true");
                } catch(GameTestAssertException failed) {
                    issues.add(id+" wire "+source.wire()+" invalid "+w.reason()+": "+failed.getMessage());
                    reset(menu);
                }
            }
            String path="machine/energy_converter/"+id;
            var key=ResourceLocation.parse("gt6modern:"+path);
            var expected=BuiltInRegistries.ITEM.get(key);
            require(expected!=Items.AIR&&BuiltInRegistries.ITEM.getKey(expected).equals(key),"missing registered heater "+id);
            try {
                for(int i=0;i<9;i++)menu.getSlot(i+1).set(legal.get(i).copy());
                var preview=menu.getSlot(0).getItem().copy();
                for(int i=0;i<9;i++)require(ItemStack.matches(legal.get(i),menu.getSlot(i+1).getItem()),"legal preview debited input "+id);
                String identity=" id="+id+" material="+source.material()+" wire="+source.wire();
                if(preview.isEmpty()) {
                    reject(player,menu,legal,0,legal.getFirst(),id);
                    absent++;
                    issues.add(id+" wire "+source.wire()+" ABSENT_NO_DEBIT");
                    System.out.println("B03_ELECTRIC_HEATER_ACQUISITION"+identity
                        +" preview=EMPTY actualTake=EMPTY unchangedSlots=9 result=ABSENT_NO_DEBIT");
                } else if(preview.is(expected)&&preview.getCount()==1) {
                    require(!take(player,menu,path,legal,Map.of(8,400)).isEmpty(),"paid target missing "+id);
                    paid++;
                    System.out.println("B03_ELECTRIC_HEATER_ACQUISITION"+identity+" preview="+key
                        +" actualTake=1 actualScrewdriverWear=400 consumedOtherSlots=8 repeatFreeTake=false result=PAID");
                } else {
                    wrongPreview++;
                    var found=BuiltInRegistries.ITEM.getKey(preview.getItem());
                    issues.add(id+" wire "+source.wire()+" UNEXPECTED_PREVIEW "+found+" x"+preview.getCount());
                    System.out.println("B03_ELECTRIC_HEATER_ACQUISITION"+identity+" preview="+found
                        +" count="+preview.getCount()+" unchangedSlots=9 result=UNEXPECTED_PREVIEW_NOT_TAKEN");
                    reset(menu);
                }
            } catch(GameTestAssertException failed) {
                issues.add(id+" wire "+source.wire()+" legal observation: "+failed.getMessage());
                reset(menu);
            }
        }
        player.closeContainer();
        System.out.println("B03_ELECTRIC_HEATER_ACQUISITION_SUMMARY lathePaid="+lathePaid+" boilerPaid="+boilerPaid
            +" targetPaid="+paid+" absentNoDebit="+absent+" unexpectedPreview="+wrongPreview+" negativeNoDebit="+negative+" issues="+issues);
        require(lathePaid&&boilerPaid&&negative==35&&paid==6&&issues.isEmpty(),"actual electric heater acquisition discrepancies: "+issues);
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=120)
    public void paidElectricHeatersPlaceAndPaySourceHeat(GameTestHelper helper) {
        var player=player(helper);
        var menu=bench(helper,player);
        var acquired=new ArrayList<ItemStack>();
        for(var source:SOURCES) {
            if(source.wire()==28400)continue; // both LV variants are paid in allFive... above.
            var screw=form(source.material(),"screw");
            var casing=form(source.material(),"casing_machine_double");
            var wire=transport("electric_wire",source.wire());
            var grid=List.of(screw,wire,screw,wire,casing,wire,screw,wire,tool(player,"iron_screwdriver"));
            acquired.add(take(player,menu,"machine/energy_converter/"+source.id(),grid,Map.of(8,400)));
        }
        player.closeContainer();
        B03ElectricHeaterRuntimeDiagnosticGameTests.verifyAcquiredHeatersPaySourceHeat(helper,player,acquired);
    }

    private static ItemStack transport(String family,int id) {
        var key=ResourceLocation.parse("gt6modern:transport/"+family+"/"+id);
        var item=BuiltInRegistries.ITEM.get(key);
        require(item!=Items.AIR&&BuiltInRegistries.ITEM.getKey(item).equals(key),"missing registered transport fixture "+key);
        return new ItemStack(item);
    }

    private static boolean control(ServerPlayer player,CraftingMenu menu,String path,List<ItemStack> inputs,
                                   Map<Integer,Integer> costs,List<String> issues) {
        try {
            require(!take(player,menu,path,inputs,costs).isEmpty(),"empty positive control");
            System.out.println("B03_ELECTRIC_HEATER_ACQUISITION_CONTROL path="+path+" actualTake=1 toolWear="+costs+" result=PAID");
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
