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

/** Loader 985–989: source acquisition, distinct from supplied Cooler thermal output. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03ThermoelectricCoolerAcquisitionDiagnosticGameTests {
    private record Source(int id,String own,String plate,String wrongPlate,int[] cables,
                          int wrongWidth,int wrongMaterial,int bare) {}
    private record Wrong(int slot,ItemStack replacement,String reason) {}
    private static final List<Source> SOURCES=List.of(
        new Source(10161,"steel_galvanized","plate","plate_double",new int[]{28066},28067,28366,28050),
        new Source(10162,"aluminium","plate_double","plate",new int[]{28366,28416},28367,28066,28350),
        new Source(10163,"stainless_steel","plate_triple","plate_double",new int[]{28716},28717,28066,28700),
        new Source(10164,"chromium","plate_quadruple","plate_triple",new int[]{29016},29017,28066,29000),
        new Source(10165,"titanium","plate_quintuple","plate_quadruple",new int[]{29266},29267,28066,29250));
    private static final List<String> COPPER=List.of("copper","annealed_copper");

    @GameTest(template="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace",timeoutTicks=360)
    public void allFiveThermoelectricCoolerSourceWorkbenchPatterns(GameTestHelper helper) {
        var player=player(helper);
        var menu=bench(helper,player);
        var issues=new ArrayList<String>();
        var lathe=List.of(form("bronze","screw"),form("diamond","plate_gem_tiny"),form("bronze","gear_gt_small"),
            tool(player,"iron_screwdriver"),form("bronze","casing_machine_double"),form("bronze","gear_gt"),
            ItemStack.EMPTY,ItemStack.EMPTY,ItemStack.EMPTY);
        var screw=form("steel_galvanized","screw");
        var wire=transport("electric_wire",28350);
        var dynamo=List.of(screw,form("steel_galvanized","gear_gt"),screw,wire,form("steel_galvanized","casing_machine_double"),
            wire,screw,form("iron_magnetic","stick_long"),tool(player,"iron_screwdriver"));
        boolean lathePaid=control(player,menu,"machine/basic_processing/20041",lathe,Map.of(3,400),issues);
        boolean dynamoPaid=control(player,menu,"machine/energy_converter/10111",dynamo,Map.of(8,400),issues);

        int paid=0,absent=0,unexpected=0,negative=0,observed=0;
        for (var source:SOURCES) {
            int id=source.id();
            var canonical=grid(player,source,source.cables()[0],source.cables()[0],"copper","copper");
            var negatives=List.of(
                new Wrong(0,transport("electric_cable",source.wrongWidth()),"wrong-cable-width"),
                new Wrong(0,transport("electric_cable",source.wrongMaterial()),"wrong-cable-material"),
                new Wrong(0,transport("electric_wire",source.bare()),"bare-conductor"),
                new Wrong(1,form("silicon",source.wrongPlate()),"wrong-silicon-thickness"),
                new Wrong(1,form("copper",source.plate()),"wrong-silicon-material"),
                new Wrong(3,form("copper",source.wrongPlate()),"wrong-copper-thickness"),
                new Wrong(3,form("bronze",source.plate()),"wrong-copper-material"),
                new Wrong(4,form("bronze","casing_machine"),"wrong-casing-material"),
                new Wrong(4,form(source.own(),"casing_machine_double"),"wrong-casing-thickness"),
                new Wrong(2,tool(player,"iron_screwdriver"),"wrong-wrench-tool"),
                new Wrong(6,tool(player,"iron_screwdriver"),"wrong-wirecutter-tool"));
            for (var wrong:negatives)
                if (negative(player,menu,canonical,wrong,id,"canonical",issues)) negative++;
            if (id==10162) {
                var annealed=grid(player,source,28416,28416,"copper","copper");
                for (var wrong:List.of(
                    new Wrong(0,transport("electric_cable",28417),"wrong-annealed-cable-width"),
                    new Wrong(0,transport("electric_cable",28066),"wrong-annealed-cable-material"),
                    new Wrong(0,transport("electric_wire",28400),"bare-annealed-conductor"))) {
                    if (negative(player,menu,annealed,wrong,id,"annealed-MV",issues)) negative++;
                }
            }

            String path="machine/energy_converter/"+id;
            var key=ResourceLocation.parse("gt6modern:"+path);
            var expected=BuiltInRegistries.ITEM.get(key);
            require(expected!=Items.AIR&&BuiltInRegistries.ITEM.getKey(expected).equals(key),"missing registered Cooler "+id);
            for (int left:source.cables()) for (int right:source.cables())
                for (String copperLeft:COPPER) for (String copperRight:COPPER) {
                    var lawful=grid(player,source,left,right,copperLeft,copperRight);
                    String identity=" id="+id+" material="+source.own()+" thickness="+source.plate()
                        +" cableLeft="+left+" cableRight="+right+" copperLeft="+copperLeft+" copperRight="+copperRight;
                    try {
                        var preview=preview(menu,lawful);
                        if (preview.isEmpty()) {
                            reject(player,menu,lawful,0,lawful.getFirst(),id);
                            absent++;
                            issues.add(identity+" ABSENT_NO_DEBIT");
                            System.out.println("B03_COOLER_ACQUISITION"+identity
                                +" preview=EMPTY actualTake=EMPTY unchangedSlots=9 result=ABSENT_NO_DEBIT");
                        } else if (preview.is(expected)&&preview.getCount()==1) {
                            require(!take(player,menu,path,lawful,Map.of(2,800,6,400)).isEmpty(),"paid target missing "+id);
                            paid++;
                            System.out.println("B03_COOLER_ACQUISITION"+identity+" preview="+key
                                +" actualTake=1 actualWrenchWear=800 actualWirecutterWear=400 consumedOtherSlots=7 repeatFreeTake=false result=PAID");
                        } else {
                            unexpected++;
                            String actual=BuiltInRegistries.ITEM.getKey(preview.getItem())+" x"+preview.getCount();
                            issues.add(identity+" UNEXPECTED_PREVIEW "+actual);
                            System.out.println("B03_COOLER_ACQUISITION"+identity+" preview="+actual
                                +" unchangedSlots=9 result=UNEXPECTED_PREVIEW_NOT_TAKEN");
                            reset(menu);
                        }
                        observed++;
                    } catch (GameTestAssertException failure) {
                        issues.add(identity+" legal observation: "+failure.getMessage());
                        reset(menu);
                    }
                }
        }
        player.closeContainer();
        System.out.println("B03_COOLER_ACQUISITION_SUMMARY lathePaid="+lathePaid+" dynamoPaid="+dynamoPaid
            +" legalObserved="+observed+" targetPaid="+paid+" absentNoDebit="+absent+" unexpectedPreview="+unexpected
            +" negativeNoDebit="+negative+" issues="+issues);
        require(lathePaid&&dynamoPaid&&observed==32&&negative==58&&paid==32&&issues.isEmpty(),
            "actual thermoelectric Cooler acquisition discrepancies: "+issues);
        helper.succeed();
    }

    @GameTest(template="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace",timeoutTicks=240)
    public void allFiveActuallyAcquiredThermoelectricCoolersPayTwinThermalOutputs(GameTestHelper helper) {
        var player=player(helper);
        var menu=bench(helper,player);
        var acquired=new ArrayList<ItemStack>();
        for (var source:SOURCES) {
            var canonical=grid(player,source,source.cables()[0],source.cables()[0],"copper","copper");
            acquired.add(take(player,menu,"machine/energy_converter/"+source.id(),canonical,Map.of(2,800,6,400)));
            System.out.println("B03_COOLER_ACQUIRED_RUNTIME id="+source.id()+" actualTake=1 wrenchWear=800 wirecutterWear=400");
        }
        player.closeContainer();
        B03ThermoelectricCoolerPaidRuntimeDiagnosticGameTests.verifyAcquiredCoolersPayTwinThermalOutputs(helper,player,acquired);
    }

    private static List<ItemStack> grid(ServerPlayer player,Source source,int cableLeft,int cableRight,
                                        String copperLeft,String copperRight) {
        var silicon=form("silicon",source.plate());
        var grid=List.of(transport("electric_cable",cableLeft),silicon,tool(player,"iron_wrench"),
            form(copperLeft,source.plate()),form(source.own(),"casing_machine"),form(copperRight,source.plate()),
            tool(player,"iron_wirecutter"),silicon,transport("electric_cable",cableRight));
        require(grid.stream().allMatch(s->!s.isEmpty()&&s.getCount()==1),"legal fixture missing "+source.id());
        return grid;
    }

    private static boolean negative(ServerPlayer player,CraftingMenu menu,List<ItemStack> lawful,Wrong wrong,
                                    int id,String variant,List<String> issues) {
        String identity=" id="+id+" variant="+variant+" slot="+wrong.slot()+" reason="+wrong.reason();
        try {
            require(!wrong.replacement().isEmpty(),"negative fixture missing");
            var altered=new ArrayList<>(lawful);
            altered.set(wrong.slot(),wrong.replacement());
            var preview=preview(menu,altered);
            if (!preview.isEmpty()) {
                String actual=BuiltInRegistries.ITEM.getKey(preview.getItem())+" x"+preview.getCount();
                issues.add(identity+" unexpected preview "+actual);
                System.out.println("B03_COOLER_ACQUISITION_REJECT"+identity+" preview="+actual
                    +" result=UNEXPECTED_PREVIEW_NOT_TAKEN");
                reset(menu);
                return false;
            }
            reject(player,menu,lawful,wrong.slot(),wrong.replacement(),id);
            System.out.println("B03_COOLER_ACQUISITION_REJECT"+identity+" noPreviewNoDebit=true unchangedSlots=9");
            return true;
        } catch (GameTestAssertException failure) {
            issues.add(identity+": "+failure.getMessage());
            reset(menu);
            return false;
        }
    }

    private static ItemStack preview(CraftingMenu menu,List<ItemStack> grid) {
        for(int slot=0;slot<9;slot++) menu.getSlot(slot+1).set(grid.get(slot).copy());
        var result=menu.getSlot(0).getItem().copy();
        for(int slot=0;slot<9;slot++)
            require(ItemStack.matches(grid.get(slot),menu.getSlot(slot+1).getItem()),"preview debited input slot "+slot);
        return result;
    }

    private static ItemStack transport(String family,int id) {
        var key=ResourceLocation.parse("gt6modern:transport/"+family+"/"+id);
        var item=BuiltInRegistries.ITEM.get(key);
        require(item!=Items.AIR&&BuiltInRegistries.ITEM.getKey(item).equals(key),"missing registered transport fixture "+key);
        return new ItemStack(item);
    }

    private static boolean control(ServerPlayer player,CraftingMenu menu,String path,List<ItemStack> grid,
                                   Map<Integer,Integer> costs,List<String> issues) {
        try {
            require(!take(player,menu,path,grid,costs).isEmpty(),"empty positive control");
            System.out.println("B03_COOLER_ACQUISITION_CONTROL path="+path+" actualTake=1 wear="+costs+" result=PAID");
            return true;
        } catch (GameTestAssertException failure) {
            issues.add("positive control "+path+": "+failure.getMessage());
            reset(menu);
            return false;
        }
    }

    private static void reset(CraftingMenu menu) {
        menu.setCarried(ItemStack.EMPTY);
        for(int slot=0;slot<9;slot++) menu.getSlot(slot+1).set(ItemStack.EMPTY);
    }
}
