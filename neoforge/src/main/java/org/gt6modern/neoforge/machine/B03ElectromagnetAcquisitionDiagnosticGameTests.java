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

/** Pinned Loader 865–869: real source survival crafting and obtained-host verification. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03ElectromagnetAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private record Source(int id,String material,int wire,int alternateWire,int wrongWidth,int wrongMaterial,int cable) {}
    private record Wrong(int slot,ItemStack replacement,String reason) {}
    private static final List<Source> SOURCES=List.of(
        new Source(10031,"steel_galvanized",28350,28350,28351,28300,28366),
        new Source(10031,"steel_galvanized",28400,28400,28401,28300,28416),
        new Source(10031,"steel_galvanized",28350,28400,28351,28300,28366),
        new Source(10032,"aluminium",28351,28351,28350,28301,28367),
        new Source(10032,"aluminium",28401,28401,28400,28301,28417),
        new Source(10032,"aluminium",28351,28401,28350,28301,28367),
        new Source(10033,"stainless_steel",28403,28403,28401,28353,28419),
        new Source(10034,"chromium",28407,28407,28403,28357,28423),
        new Source(10035,"titanium",28415,28415,28407,28365,0));

    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void allFiveElectromagnetSourceWorkbenchPatterns(GameTestHelper helper) {
        var player=player(helper);
        var menu=bench(helper,player);
        var issues=new ArrayList<String>();
        var fine=form("bronze","wire_fine");
        var rod=form("bronze","stick");
        var spring=form("bronze","spring");
        var sifter=List.of(fine,tool(player,"iron_wirecutter"),fine,rod,form("bronze","casing_machine_double"),
            rod,spring,tool(player,"iron_wrench"),spring);
        var plate=form("bronze","plate_double");
        var boiler=List.of(ItemStack.EMPTY,plate,ItemStack.EMPTY,plate,tool(player,"iron_wrench"),
            plate,plate,tool(player,"iron_hardhammer"),plate);
        boolean sifterPaid=control(player,menu,"machine/basic_processing/20051",sifter,Map.of(1,400,7,800),issues);
        boolean boilerPaid=control(player,menu,"machine/boiler_tank/1202",boiler,Map.of(4,800,7,400),issues);
        int paid=0,absent=0,wrongPreview=0,negative=0;
        for(var source:SOURCES) {
            int id=source.id();
            var casing=form(source.material(),"casing_machine");
            var wire=transport("electric_wire",source.wire());
            var alternate=transport("electric_wire",source.alternateWire());
            var cutter=tool(player,"iron_wirecutter");
            var wrench=tool(player,"iron_wrench");
            var legal=List.of(wire,cutter,alternate,alternate,casing,wire,wire,wrench,alternate);
            require(legal.stream().allMatch(s->!s.isEmpty()&&s.getCount()==1),"legal fixture missing "+id);
            var wrong=new ArrayList<>(List.of(
                new Wrong(4,form("bronze","casing_machine"),"wrong-casing"),
                new Wrong(0,transport("electric_wire",source.wrongWidth()),"wrong-wire-width"),
                new Wrong(0,transport("electric_wire",source.wrongMaterial()),"wrong-wire-material"),
                new Wrong(1,tool(player,"iron_screwdriver"),"wrong-cutter-tool"),
                new Wrong(7,tool(player,"iron_screwdriver"),"wrong-wrench-tool")));
            if(source.cable()!=0)wrong.add(new Wrong(0,transport("electric_cable",source.cable()),"insulated-wire"));
            for(var w:wrong) {
                try {
                    require(!w.replacement().isEmpty(),"negative fixture missing");
                    reject(player,menu,legal,w.slot(),w.replacement(),id);
                    negative++;
                    System.out.println("B03_ELECTROMAGNET_ACQUISITION_REJECT id="+id+" wires="+source.wire()+"/"+source.alternateWire()
                        +" reason="+w.reason()+" noPreviewNoDebit=true");
                } catch(GameTestAssertException failed) {
                    issues.add(id+" wires "+source.wire()+"/"+source.alternateWire()+" invalid "+w.reason()+": "+failed.getMessage());
                    reset(menu);
                }
            }
            var flipped=new ArrayList<>(legal);
            flipped.set(1,wrench);flipped.set(7,cutter);
            try {
                reject(player,menu,flipped,0,flipped.getFirst(),id);
                negative++;
                System.out.println("B03_ELECTROMAGNET_ACQUISITION_REJECT id="+id+" wires="+source.wire()
                    +"/"+source.alternateWire()+" reason=flipped-tool-positions noPreviewNoDebit=true");
            } catch(GameTestAssertException failed) {
                issues.add(id+" flipped tools: "+failed.getMessage());reset(menu);
            }
            String path="machine/energy_converter/"+id;
            var key=ResourceLocation.parse("gt6modern:"+path);
            var expected=BuiltInRegistries.ITEM.get(key);
            require(expected!=Items.AIR&&BuiltInRegistries.ITEM.getKey(expected).equals(key),"missing registered electromagnet "+id);
            try {
                for(int i=0;i<9;i++)menu.getSlot(i+1).set(legal.get(i).copy());
                var preview=menu.getSlot(0).getItem().copy();
                for(int i=0;i<9;i++)require(ItemStack.matches(legal.get(i),menu.getSlot(i+1).getItem()),"legal preview debited input "+id);
                String identity=" id="+id+" material="+source.material()+" wires="+source.wire()+"/"+source.alternateWire();
                if(preview.isEmpty()) {
                    reject(player,menu,legal,0,legal.getFirst(),id);
                    absent++;
                    issues.add(id+" wires "+source.wire()+"/"+source.alternateWire()+" ABSENT_NO_DEBIT");
                    System.out.println("B03_ELECTROMAGNET_ACQUISITION"+identity
                        +" preview=EMPTY actualTake=EMPTY unchangedSlots=9 result=ABSENT_NO_DEBIT");
                } else if(preview.is(expected)&&preview.getCount()==1) {
                    require(!take(player,menu,path,legal,Map.of(1,400,7,800)).isEmpty(),"paid target missing "+id);
                    paid++;
                    System.out.println("B03_ELECTROMAGNET_ACQUISITION"+identity+" preview="+key
                        +" actualTake=1 actualWirecutterWear=400 actualWrenchWear=800 consumedOtherSlots=7 repeatFreeTake=false result=PAID");
                } else {
                    wrongPreview++;
                    var found=BuiltInRegistries.ITEM.getKey(preview.getItem());
                    issues.add(id+" wires "+source.wire()+"/"+source.alternateWire()+" UNEXPECTED_PREVIEW "+found+" x"+preview.getCount());
                    System.out.println("B03_ELECTROMAGNET_ACQUISITION"+identity+" preview="+found
                        +" count="+preview.getCount()+" unchangedSlots=9 result=UNEXPECTED_PREVIEW_NOT_TAKEN");
                    reset(menu);
                }
            } catch(GameTestAssertException failed) {
                issues.add(id+" wires "+source.wire()+"/"+source.alternateWire()+" legal observation: "+failed.getMessage());
                reset(menu);
            }
        }
        player.closeContainer();
        System.out.println("B03_ELECTROMAGNET_ACQUISITION_SUMMARY sifterPaid="+sifterPaid+" boilerPaid="+boilerPaid
            +" targetPaid="+paid+" absentNoDebit="+absent+" unexpectedPreview="+wrongPreview+" negativeNoDebit="+negative+" issues="+issues);
        require(sifterPaid&&boilerPaid&&negative==62&&paid==9&&issues.isEmpty(),"actual electromagnet acquisition discrepancies: "+issues);
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void actualObtainedElectromagnetsPayBipolarMu(GameTestHelper helper) {
        var player=player(helper);
        var menu=bench(helper,player);
        var obtained=new ArrayList<ItemStack>();
        int previous=0;
        for(var source:SOURCES) {
            if(source.id()==previous)continue;
            previous=source.id();
            var casing=form(source.material(),"casing_machine");
            var wire=transport("electric_wire",source.wire());
            var other=transport("electric_wire",source.alternateWire());
            var cutter=tool(player,"iron_wirecutter");
            var wrench=tool(player,"iron_wrench");
            var grid=List.of(wire,cutter,other,other,casing,wire,wire,wrench,other);
            var stack=take(player,menu,"machine/energy_converter/"+source.id(),grid,Map.of(1,400,7,800));
            require(!stack.isEmpty()&&stack.getCount()==1,"actual acquisition missing "+source.id());
            obtained.add(stack);
            System.out.println("B03_ELECTROMAGNET_OBTAINED id="+source.id()+" actualTake=1 wirecutterWear=400 wrenchWear=800");
        }
        player.closeContainer();
        B03ElectromagnetRuntimeDiagnosticGameTests.verifyPaidBipolarMuWithActualControls(helper,player,obtained);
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
            System.out.println("B03_ELECTROMAGNET_ACQUISITION_CONTROL path="+path+" actualTake=1 toolWear="+costs+" result=PAID");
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
