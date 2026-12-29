// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.*;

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
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Real supplied-component acquisition, distinct from accepted Transformer runtime. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03ElectricTransformerAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String[] CASINGS = {"tin_alloy", "steel_galvanized", "aluminium", "stainless_steel",
        "chromium", "titanium", "iridium", "osmium_elemental", "trinitanium"};
    // Pinned ANY.Iron includes Enori, but Enori has no registered double-plate form.
    private static final String[] EXTRA_PLATES = {"wrought_iron", "cast_iron", "iron_compressed", "pig_iron",
        "meteoric_iron", "meteorite", "knightmetal", "meteoric_steel"};
    private static final int[] W_SLOTS = {0, 2, 6, 8};
    private record Variant(String label, List<ItemStack> grid) {}
    private record Wrong(int slot, ItemStack replacement, String label) {}
    private static final class Counts {
        int observed, paid, absent, unexpected, mismatched, negatives, rejected, negativeUnexpected;
    }

    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void transformerLowThreeActualSourceAcquisitionDiagnostic(GameTestHelper helper) {
        diagnose(helper,0,3,43,33);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void transformerUpperSixActualSourceAcquisitionDiagnostic(GameTestHelper helper) {
        diagnose(helper,3,9,34,78);
    }

    private static void diagnose(GameTestHelper helper,int start,int end,int expectedLegal,int expectedWrong) {
        var worker=B04FilterTestSupport.player(helper,helper.absolutePos(new BlockPos(1,1,1)));
        try {
            diagnoseWithPlayer(helper,worker,start,end,expectedLegal,expectedWrong);
        } finally {
            B04FilterTestSupport.closePlayer(worker);
        }
    }

    private static void diagnoseWithPlayer(GameTestHelper helper,ServerPlayer worker,int start,int end,
                                           int expectedLegal,int expectedWrong) {
        fixture(worker.getClass()==ServerPlayer.class&&!worker.isCreative()&&!worker.isSpectator()
                &&worker.mayBuild()&&worker.connection!=null,
            "ordinary connected noncreative survival player");
        var menu=bench(helper,worker);
        var issues=new ArrayList<String>();
        var counts=new Counts();
        try {
            positiveControls(worker,menu);
            for(int tier=start;tier<end;tier++) {
                final int id=10040+tier;
                var canonical=canonical(worker,tier);
                var variants=variants(canonical,tier);
                var negatives=negatives(worker,tier);
                for(var v:variants) fixtureGrid(v.grid(),id+" "+v.label());
                for(var w:negatives) fixture(!w.replacement().isEmpty()&&w.replacement().getCount()==1,
                    "registered negative fixture id="+id+" "+w.label());
                var path="machine/energy_converter/"+id;
                var key=ResourceLocation.parse("gt6modern:"+path);
                var expected=BuiltInRegistries.ITEM.get(key);
                fixture(expected!=Items.AIR&&BuiltInRegistries.ITEM.getKey(expected).equals(key),"registered Transformer "+id);

                for(var wrong:negatives) {
                    counts.negatives++;
                    String label="id="+id+" slot="+wrong.slot()+" reason="+wrong.label();
                    var altered=replace(canonical,wrong.slot(),wrong.replacement());
                    try {
                        ItemStack preview=preview(menu,altered);
                        if(!preview.isEmpty()) {
                            counts.negativeUnexpected++;
                            String actual=BuiltInRegistries.ITEM.getKey(preview.getItem())+" x"+preview.getCount();
                            issues.add(label+" unexpected preview "+actual);
                            System.out.println("B03_TRANSFORMER_ACQUISITION_NEGATIVE "+label
                                +" preview="+actual+" unchangedSlots=9 result=UNEXPECTED_PREVIEW_NOT_TAKEN");
                            reset(menu);
                        } else {
                            reject(worker,menu,canonical,wrong.slot(),wrong.replacement(),id);
                            counts.rejected++;
                            System.out.println("B03_TRANSFORMER_ACQUISITION_NEGATIVE "+label
                                +" preview=EMPTY actualTake=EMPTY unchangedSlots=9 result=NO_DEBIT");
                        }
                    } catch(GameTestAssertException failed) {
                        issues.add(label+" negative observation: "+failed.getMessage());
                        reset(menu);
                    }
                }

                for(var variant:variants) {
                    counts.observed++;
                    var legal=variant.grid();
                    String label="id="+id+" material="+CASINGS[tier]+" variant="+variant.label();
                    try {
                        var shown=preview(menu,legal);
                        if(shown.isEmpty()) {
                            // Genuine empty take with identical legal grid; not a synthetic mutation.
                            reject(worker,menu,legal,0,legal.getFirst(),id);
                            counts.absent++;
                            issues.add(label+" ABSENT_NO_DEBIT");
                            System.out.println("B03_TRANSFORMER_ACQUISITION_LEGAL "+label
                                +" preview=EMPTY actualTake=EMPTY unchangedSlots=9 result=ABSENT_NO_DEBIT");
                        } else if(shown.is(expected)&&shown.getCount()==1) {
                            require(!take(worker,menu,path,legal,Map.of(5,400)).isEmpty(),"actual paid target output missing");
                            counts.paid++;
                            System.out.println("B03_TRANSFORMER_ACQUISITION_LEGAL "+label
                                +" preview="+key+" actualTake=1 consumedOtherSlots=8 wirecutterWear=400"
                                +" repeatFreeTake=false result=PAID");
                        } else {
                            counts.unexpected++;
                            String actual=BuiltInRegistries.ITEM.getKey(shown.getItem())+" x"+shown.getCount();
                            issues.add(label+" unexpected preview "+actual);
                            System.out.println("B03_TRANSFORMER_ACQUISITION_LEGAL "+label+" preview="+actual
                                +" unchangedSlots=9 result=UNEXPECTED_PREVIEW_NOT_TAKEN");
                            reset(menu);
                        }
                    } catch(GameTestAssertException failed) {
                        counts.mismatched++;
                        issues.add(label+" legal observation: "+failed.getMessage());
                        System.out.println("B03_TRANSFORMER_ACQUISITION_LEGAL "+label+" result=DISCREPANCY "+failed.getMessage());
                        reset(menu);
                    }
                }
            }
        } finally {
            reset(menu);
        }
        boolean complete=counts.observed==expectedLegal&&counts.negatives==expectedWrong;
        boolean green=complete&&counts.paid==expectedLegal&&counts.rejected==expectedWrong&&issues.isEmpty();
        System.out.println("B03_TRANSFORMER_ACQUISITION_SUMMARY range="+(10040+start)+".."+(10039+end)
            +" controlsPaid=2 legalExpected="+expectedLegal+" legalObserved="+counts.observed
            +" paid="+counts.paid+" absentNoDebit="+counts.absent+" unexpectedPreview="+counts.unexpected
            +" legalDiscrepancy="+counts.mismatched+" negativesExpected="+expectedWrong+" negativesObserved="+counts.negatives
            +" negativeNoDebit="+counts.rejected+" negativeUnexpectedPreview="+counts.negativeUnexpected
            +" result="+(green?"PASS":"RED")+" issues="+issues);
        require(green,"actual Transformer workbench source discrepancy: "+issues);
        helper.succeed();
    }

    private static List<ItemStack> canonical(ServerPlayer worker,int tier) {
        int w=tier<3?28350:28400;
        int x=tier<3?28353:28403;
        return List.of(transport("electric_wire",w),form("iron","plate_double"),transport("electric_wire",w),
            transport("electric_wire",x),form(CASINGS[tier],"casing_machine"),tool(worker,"iron_wirecutter"),
            transport("electric_wire",w),form("iron","plate_double"),transport("electric_wire",w));
    }

    private static List<Variant> variants(List<ItemStack> canonical,int tier) {
        var variants=new ArrayList<Variant>();
        variants.add(new Variant("canonical",canonical));
        if(tier<3) {
            for(int slot:W_SLOTS) variants.add(new Variant("annealed-W"+slot,
                replace(canonical,slot,transport("electric_wire",28400))));
            variants.add(new Variant("annealed-X3",replace(canonical,3,transport("electric_wire",28403))));
            var all=new ArrayList<>(canonical);
            for(int slot:W_SLOTS)all.set(slot,transport("electric_wire",28400));
            all.set(3,transport("electric_wire",28403));
            variants.add(new Variant("all-annealed",all));
        }
        for(int slot:new int[]{1,7}) {
            variants.add(new Variant("steel-I"+slot,replace(canonical,slot,form("steel","plate_double"))));
            if(tier==0||tier==8) for(String material:EXTRA_PLATES) variants.add(new Variant(material+"-I"+slot,
                replace(canonical,slot,form(material,"plate_double"))));
        }
        return variants;
    }

    private static List<Wrong> negatives(ServerPlayer worker,int tier) {
        int narrow=tier<3?28351:28401;
        int one=tier<3?28350:28400;
        int cableOne=tier<3?28366:28416;
        int cableFour=tier<3?28369:28419;
        var wrong=new ArrayList<>(List.of(
            new Wrong(4,form("bronze","casing_machine"),"wrong-casing-material"),
            new Wrong(4,form(CASINGS[tier],"casing_machine_double"),"wrong-casing-thickness"),
            new Wrong(1,form("iron","plate"),"wrong-single-plate"),
            new Wrong(7,form("bronze","plate_double"),"wrong-plate-material"),
            new Wrong(0,transport("electric_wire",narrow),"wrong-W-width"),
            new Wrong(3,transport("electric_wire",one),"wrong-X-width"),
            new Wrong(2,transport("electric_wire",28300),"wrong-W-material"),
            new Wrong(3,transport("electric_wire",28303),"wrong-X-material"),
            new Wrong(6,transport("electric_cable",cableOne),"insulated-W"),
            new Wrong(3,transport("electric_cable",cableFour),"insulated-X"),
            new Wrong(5,tool(worker,"iron_screwdriver"),"wrong-tool")));
        if(tier>=3) {
            wrong.add(new Wrong(8,transport("electric_wire",28350),"high-ordinary-copper-W"));
            wrong.add(new Wrong(3,transport("electric_wire",28353),"high-ordinary-copper-X"));
        }
        return wrong;
    }

    private static void positiveControls(ServerPlayer worker,CraftingMenu menu) {
        var lathe=List.of(form("bronze","screw"),form("diamond","plate_gem_tiny"),form("bronze","gear_gt_small"),
            tool(worker,"iron_screwdriver"),form("bronze","casing_machine_double"),form("bronze","gear_gt"),
            ItemStack.EMPTY,ItemStack.EMPTY,ItemStack.EMPTY);
        var screw=form("steel_galvanized","screw");
        var wire=transport("electric_wire",28350);
        var heater=List.of(screw,wire,screw,wire,form("steel_galvanized","casing_machine_double"),
            wire,screw,wire,tool(worker,"iron_screwdriver"));
        control(worker,menu,"machine/basic_processing/20041",lathe,3);
        control(worker,menu,"machine/energy_converter/10001",heater,8);
    }

    private static void control(ServerPlayer worker,CraftingMenu menu,String path,List<ItemStack> grid,int toolSlot) {
        try {
            require(!take(worker,menu,path,grid,Map.of(toolSlot,400)).isEmpty(),"empty actual paid control");
            System.out.println("B03_TRANSFORMER_ACQUISITION_CONTROL path="+path+" actualTake=1 wear=400 result=PAID");
        } catch(GameTestAssertException failed) {
            fixture(false,"positive paid workbench control "+path+": "+failed.getMessage());
        }
    }

    private static List<ItemStack> replace(List<ItemStack> grid,int slot,ItemStack stack) {
        var altered=new ArrayList<>(grid);altered.set(slot,stack);return altered;
    }

    private static ItemStack transport(String family,int id) {
        var key=ResourceLocation.parse("gt6modern:transport/"+family+"/"+id);
        var item=BuiltInRegistries.ITEM.get(key);
        fixture(item!=Items.AIR&&BuiltInRegistries.ITEM.getKey(item).equals(key),"registered physical transport "+key);
        return new ItemStack(item);
    }

    private static void fixtureGrid(List<ItemStack> grid,String label) {
        fixture(grid.size()==9&&grid.stream().allMatch(s->!s.isEmpty()&&s.getCount()==1),"all real legal components "+label);
    }

    private static ItemStack preview(CraftingMenu menu,List<ItemStack> grid) {
        for(int i=0;i<9;i++)menu.getSlot(i+1).set(grid.get(i).copy());
        var result=menu.getSlot(0).getItem().copy();
        for(int i=0;i<9;i++)require(ItemStack.matches(grid.get(i),menu.getSlot(i+1).getItem()),"preview debited slot "+i);
        return result;
    }

    private static void reset(CraftingMenu menu) {
        menu.setCarried(ItemStack.EMPTY);
        for(int i=0;i<9;i++)menu.getSlot(i+1).set(ItemStack.EMPTY);
    }

    private static void fixture(boolean truth,String label) {
        if(!truth) {
            System.out.println("B03_TRANSFORMER_ACQUISITION_FIXTURE_BLOCKED "+label);
            throw new GameTestAssertException("FIXTURE_BLOCKED "+label);
        }
    }
}
