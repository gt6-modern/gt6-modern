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

/** Pinned Loader 946–950 source survival acquisition, separate from supplied-host signed Dynamo runtime. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03ElectricDynamoAcquisitionDiagnosticGameTests {
    private record Source(int id, String own, String magnetic, String ordinary, int[] wires,
                          int wrongWidth, int wrongMaterial) {}
    private record Wrong(int slot, ItemStack replacement, String reason) {}
    private static final List<Source> SOURCES = List.of(
        new Source(10111, "steel_galvanized", "iron_magnetic", "iron", new int[]{28350,28400}, 28351,28300),
        new Source(10112, "aluminium", "steel_magnetic", "steel", new int[]{28351,28401}, 28350,28301),
        new Source(10113, "stainless_steel", "steel_magnetic", "steel", new int[]{28403}, 28402,28353),
        new Source(10114, "chromium", "neodymium_magnetic", "neodymium", new int[]{28407}, 28406,28357),
        new Source(10115, "titanium", "neodymium_magnetic", "neodymium", new int[]{28415}, 28414,28365));

    @GameTest(template="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace",timeoutTicks=240)
    public void allFiveElectricDynamoSourceWorkbenchPatterns(GameTestHelper helper) {
        var player=player(helper);
        var menu=bench(helper,player);
        var issues=new ArrayList<String>();
        var lathe=List.of(form("bronze","screw"),form("diamond","plate_gem_tiny"),form("bronze","gear_gt_small"),
            tool(player,"iron_screwdriver"),form("bronze","casing_machine_double"),form("bronze","gear_gt"),
            ItemStack.EMPTY,ItemStack.EMPTY,ItemStack.EMPTY);
        var heaterScrew=form("steel_galvanized","screw");
        var heaterWire=transport("electric_wire",28350);
        var heater=List.of(heaterScrew,heaterWire,heaterScrew,heaterWire,form("steel_galvanized","casing_machine_double"),
            heaterWire,heaterScrew,heaterWire,tool(player,"iron_screwdriver"));
        boolean lathePaid=control(player,menu,"machine/basic_processing/20041",lathe,Map.of(3,400),issues);
        boolean heaterPaid=control(player,menu,"machine/energy_converter/10001",heater,Map.of(8,400),issues);
        int paid=0,absent=0,unexpected=0,negative=0,observed=0;
        for (var source:SOURCES) for (int left:source.wires()) for (int right:source.wires()) {
            int id=source.id();
            var screw=form(source.own(),"screw");
            // Source TGT/CMC/TId, not the already valid Motor TIT/CMC/TGd.
            var legal=List.of(screw,form(source.own(),"gear_gt"),screw,transport("electric_wire",left),
                form(source.own(),"casing_machine_double"),transport("electric_wire",right),screw,
                form(source.magnetic(),"stick_long"),tool(player,"iron_screwdriver"));
            require(legal.stream().allMatch(s->!s.isEmpty()&&s.getCount()==1),"legal fixture missing "+id);
            String identity=" id="+id+" own="+source.own()+" magnetic="+source.magnetic()
                +" leftWire="+left+" rightWire="+right;
            var wrong=new ArrayList<>(List.of(
                new Wrong(0,form("bronze","screw"),"wrong-screw"),
                new Wrong(1,form("bronze","gear_gt"),"wrong-gear"),
                new Wrong(3,transport("electric_wire",source.wrongWidth()),"wrong-wire-width"),
                new Wrong(3,transport("electric_wire",source.wrongMaterial()),"wrong-wire-material"),
                new Wrong(4,form("bronze","casing_machine_double"),"wrong-casing"),
                new Wrong(7,form(source.ordinary(),"stick_long"),"unmagnetized-rod"),
                new Wrong(8,tool(player,"iron_wrench"),"wrong-tool")));
            int insulated=matchingInsulated(left);
            if (insulated!=0) wrong.add(new Wrong(3,transport("electric_cable",insulated),"insulated-wire"));
            for (var w:wrong) {
                try {
                    require(!w.replacement().isEmpty(),"negative fixture missing");
                    var altered=new ArrayList<>(legal);
                    altered.set(w.slot(),w.replacement());
                    var preview=preview(menu,altered);
                    if (!preview.isEmpty()) {
                        String actual=BuiltInRegistries.ITEM.getKey(preview.getItem())+" x"+preview.getCount();
                        issues.add(identity+" invalid "+w.reason()+" unexpected preview "+actual);
                        System.out.println("B03_ELECTRIC_DYNAMO_ACQUISITION_REJECT"+identity+" slot="+w.slot()
                            +" reason="+w.reason()+" preview="+actual+" result=UNEXPECTED_PREVIEW_NOT_TAKEN");
                        reset(menu);
                        continue;
                    }
                    reject(player,menu,legal,w.slot(),w.replacement(),id);
                    negative++;
                    System.out.println("B03_ELECTRIC_DYNAMO_ACQUISITION_REJECT"+identity+" slot="+w.slot()
                        +" reason="+w.reason()+" noPreviewNoDebit=true");
                } catch (GameTestAssertException failure) {
                    issues.add(identity+" invalid "+w.reason()+": "+failure.getMessage());
                    reset(menu);
                }
            }
            String path="machine/energy_converter/"+id;
            var key=ResourceLocation.parse("gt6modern:"+path);
            var expected=BuiltInRegistries.ITEM.get(key);
            require(expected!=Items.AIR&&BuiltInRegistries.ITEM.getKey(expected).equals(key),"missing registered Dynamo "+id);
            try {
                var preview=preview(menu,legal);
                if (preview.isEmpty()) {
                    reject(player,menu,legal,0,legal.getFirst(),id);
                    absent++;
                    issues.add(identity+" ABSENT_NO_DEBIT");
                    System.out.println("B03_ELECTRIC_DYNAMO_ACQUISITION"+identity
                        +" preview=EMPTY actualTake=EMPTY unchangedSlots=9 result=ABSENT_NO_DEBIT");
                } else if (preview.is(expected)&&preview.getCount()==1) {
                    require(!take(player,menu,path,legal,Map.of(8,400)).isEmpty(),"paid target missing "+id);
                    paid++;
                    System.out.println("B03_ELECTRIC_DYNAMO_ACQUISITION"+identity+" preview="+key
                        +" actualTake=1 actualScrewdriverWear=400 consumedOtherSlots=8 repeatFreeTake=false result=PAID");
                } else {
                    unexpected++;
                    String actual=BuiltInRegistries.ITEM.getKey(preview.getItem())+" x"+preview.getCount();
                    issues.add(identity+" UNEXPECTED_PREVIEW "+actual);
                    System.out.println("B03_ELECTRIC_DYNAMO_ACQUISITION"+identity+" preview="+actual
                        +" unchangedSlots=9 result=UNEXPECTED_PREVIEW_NOT_TAKEN");
                    reset(menu);
                }
                observed++;
            } catch (GameTestAssertException failure) {
                issues.add(identity+" legal observation: "+failure.getMessage());
                reset(menu);
            }
        }
        player.closeContainer();
        System.out.println("B03_ELECTRIC_DYNAMO_ACQUISITION_SUMMARY lathePaid="+lathePaid+" heaterPaid="+heaterPaid
            +" legalObserved="+observed+" targetPaid="+paid+" absentNoDebit="+absent+" unexpectedPreview="+unexpected
            +" negativeNoDebit="+negative+" issues="+issues);
        require(lathePaid&&heaterPaid&&observed==11&&negative==87&&paid==11&&issues.isEmpty(),
            "actual electric Dynamo acquisition discrepancies: "+issues);
        helper.succeed();
    }

    @GameTest(template="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace",timeoutTicks=240)
    public void allFiveActuallyAcquiredElectricDynamosPaySignedEu(GameTestHelper helper) {
        var player=player(helper);
        var menu=bench(helper,player);
        var acquired=new ArrayList<ItemStack>();
        for (var source:SOURCES) {
            var screw=form(source.own(),"screw");
            var wire=transport("electric_wire",source.wires()[0]);
            var grid=List.of(screw,form(source.own(),"gear_gt"),screw,wire,
                form(source.own(),"casing_machine_double"),wire,screw,form(source.magnetic(),"stick_long"),
                tool(player,"iron_screwdriver"));
            acquired.add(take(player,menu,"machine/energy_converter/"+source.id(),grid,Map.of(8,400)));
            System.out.println("B03_ELECTRIC_DYNAMO_ACQUIRED_RUNTIME id="+source.id()+" actualTake=1 screwdriverWear=400");
        }
        player.closeContainer();
        B03ElectricDynamoPaidRuntimeDiagnosticGameTests.verifyAcquiredDynamosPaySignedEu(helper,player,acquired);
    }

    private static ItemStack preview(CraftingMenu menu,List<ItemStack> grid) {
        for (int slot=0;slot<9;slot++) menu.getSlot(slot+1).set(grid.get(slot).copy());
        var result=menu.getSlot(0).getItem().copy();
        for (int slot=0;slot<9;slot++)
            require(ItemStack.matches(grid.get(slot),menu.getSlot(slot+1).getItem()),"preview debited input slot "+slot);
        return result;
    }

    private static int matchingInsulated(int wire) {
        return switch(wire) {
            case 28350 -> 28366;
            case 28400 -> 28416;
            case 28351 -> 28367;
            case 28401 -> 28417;
            case 28403 -> 28419;
            case 28407 -> 28423;
            case 28415 -> 0; // No registered corresponding insulated width16 fixture.
            default -> throw new IllegalArgumentException("Unexpected scoped wire "+wire);
        };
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
            System.out.println("B03_ELECTRIC_DYNAMO_ACQUISITION_CONTROL path="+path+" actualTake=1 wear="+costs+" result=PAID");
            return true;
        } catch (GameTestAssertException failure) {
            issues.add("positive control "+path+": "+failure.getMessage());
            reset(menu);
            return false;
        }
    }

    private static void reset(CraftingMenu menu) {
        menu.setCarried(ItemStack.EMPTY);
        for (int i=0;i<9;i++) menu.getSlot(i+1).set(ItemStack.EMPTY);
    }
}
