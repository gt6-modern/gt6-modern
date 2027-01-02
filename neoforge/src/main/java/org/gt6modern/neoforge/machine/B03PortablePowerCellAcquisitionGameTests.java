// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Pinned Loader L1095/1099: actual source workbench for two empty single-block portable cells. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03PortablePowerCellAcquisitionGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B03_PORTABLE_POWER_CELL_ACQUISITION";
    private static final B03AcquisitionWorkbenchTestSupport BENCH = new B03AcquisitionWorkbenchTestSupport(MARKER);
    private static final int HYDROGEN_EMPTY = 14700;
    private static final int HELIUM_EMPTY = 14600;
    private static final List<String> PLASTIC_FOILS=List.of("plastic","hard_plastic","pvc","teflon","bakelite");
    private static final List<Integer> CIRCUITS=List.of(30304,30305,30306);
    private record Wrong(String label,int slot,ItemStack item) {}

    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void portablePowerCell14700EmptyActualSource(GameTestHelper h) {
        observe(h,HYDROGEN_EMPTY);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void portablePowerCell14600EmptyActualSource(GameTestHelper h) {
        observe(h,HELIUM_EMPTY);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void portablePowerCellHeaterPaidControl(GameTestHelper h) {
        BENCH.positive(h,true);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void portablePowerCellBronzeLathePaidControl(GameTestHelper h) {
        BENCH.positive(h,false);
    }

    private static void observe(GameTestHelper h,int id) {
        boolean hydrogen=id==HYDROGEN_EMPTY;
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        try {
            var menu=BENCH.open(h,actor);
            BENCH.paidControl(actor,menu,true,"target-"+id);
            BENCH.paidControl(actor,menu,false,"target-"+id);
            var canonical=hydrogen?hydrogenGrid("plastic",30304):heliumGrid();
            var wrongs=hydrogen?List.of(
                new Wrong("lower-circuit",1,component(30303)),
                new Wrong("missing-circuit",7,ItemStack.EMPTY),
                new Wrong("wrong-small-casing",0,BENCH.typed("steel","casing_small")),
                new Wrong("normal-casing",2,BENCH.typed("aluminium","casing_machine")),
                new Wrong("wrong-metal-foil",4,BENCH.typed("gold","foil")),
                new Wrong("missing-plastic-foil",3,ItemStack.EMPTY),
                new Wrong("rubber-not-in-plastic-family",3,BENCH.typed("rubber","foil"))):List.of(
                new Wrong("wrong-processor",1,component(30504)),
                new Wrong("lower-field",4,component(12104)),
                new Wrong("missing-field",4,ItemStack.EMPTY),
                new Wrong("wrong-crystal-plate",0,BENCH.typed("ruby","plate_gem_tiny")),
                new Wrong("wrong-graphene-foil",3,BENCH.typed("platinum","foil")),
                new Wrong("missing-graphene",7,ItemStack.EMPTY));
            var expected=BENCH.item(hydrogen?"machine/battery_box/14700":"machine/multiblock_processor/14600");
            int negative=0,unexpected=0;
            for(var wrong:wrongs) {
                BENCH.fixture(!ItemStack.matches(canonical.get(wrong.slot()),wrong.item()),"distinct wrong input");
                var altered=new ArrayList<>(canonical.stream().map(ItemStack::copy).toList());
                altered.set(wrong.slot(),wrong.item());
                var before=BENCH.transfer(actor,menu,altered);
                var preview=menu.getSlot(0).getItem().copy();
                if(preview.isEmpty()){BENCH.emptyTake(actor,menu,before);negative++;}
                else {BENCH.unchanged(menu,before);unexpected++;}
                BENCH.recover(actor,menu,before);
                System.out.println(MARKER+"_WRONG id="+id+" label="+wrong.label()+" preview="+BENCH.key(preview)
                    +" take="+(preview.isEmpty()?"0":"NOT_ATTEMPTED")+" debit=0");
            }
            var sources=hydrogen?hydrogenSources():List.of(canonical);
            int paid=0,absent=0,other=0;
            for(var source:sources) {
                var before=BENCH.transfer(actor,menu,source);
                if(menu.getSlot(0).getItem().isEmpty()){
                    BENCH.emptyTake(actor,menu,before);BENCH.recover(actor,menu,before);absent++;
                }else if(BENCH.matchesResult(menu,expected)){
                    var earned=BENCH.actualPay(actor,menu,before,expected,Map.of(),9);
                    BENCH.fixture(ItemStack.matches(expected,earned),"earned empty source identity");
                    paid++;
                }else{
                    var preview=menu.getSlot(0).getItem().copy();
                    BENCH.unchanged(menu,before);BENCH.recover(actor,menu,before);other++;
                    System.out.println(MARKER+"_OTHER id="+id+" preview="+BENCH.key(preview)+" debit=0");
                }
            }
            boolean pass=paid==sources.size()&&negative==wrongs.size();
            String result=pass?"PASS":other>0||unexpected>0?"OTHER_PREVIEW_NOT_TAKEN":"SOURCE_ACQUISITION_RED";
            System.out.println(MARKER+"_SUMMARY id="+id+" lawful="+sources.size()+" paid="+paid+" absentNoDebit="+absent
                +" other="+other+" wrongNoDebit="+negative+" unexpectedWrong="+unexpected
                +" controlsPaid=2 suppliedComponents=true result="+result);
            if(!pass) throw new GameTestAssertException("actual portable power cell source "+id+" "+result);
            h.succeed();
        } finally {
            B04FilterTestSupport.closePlayer(actor);
        }
    }

    private static List<List<ItemStack>> hydrogenSources() {
        var sources=new ArrayList<List<ItemStack>>();
        // Source L1095: each of the two plastic foil keys may independently pay any actual ANY.Plastic form.
        for(String left:PLASTIC_FOILS) {
            for(String right:PLASTIC_FOILS) {
                sources.add(hydrogenGrid(left,right,30304,30304));
            }
        }
        // The circuit4 tag independently accepts four and higher actual registered circuits in each slot.
        // The 4/4 plastic pair is already witnessed by the foil matrix above.
        for(int top:CIRCUITS) {
            for(int bottom:CIRCUITS) {
                if(top==30304&&bottom==30304)continue;
                sources.add(hydrogenGrid("plastic","plastic",top,bottom));
            }
        }
        return List.copyOf(sources);
    }

    private static List<ItemStack> hydrogenGrid(String plastic,int circuit) {
        return hydrogenGrid(plastic,plastic,circuit,circuit);
    }

    private static List<ItemStack> hydrogenGrid(String left,String right,int top,int bottom) {
        var casing=BENCH.typed("aluminium","casing_small");
        return List.of(casing.copy(),component(top),casing.copy(),BENCH.typed(left,"foil"),
            BENCH.typed("platinum","foil"),BENCH.typed(right,"foil"),casing.copy(),component(bottom),casing.copy());
    }

    private static List<ItemStack> heliumGrid() {
        var crystal=BENCH.typed("vibranium","plate_gem_tiny");
        var graphene=BENCH.typed("graphene","foil");
        return List.of(crystal.copy(),component(30502),crystal.copy(),graphene.copy(),component(12105),
            graphene.copy(),crystal.copy(),graphene.copy(),crystal.copy());
    }

    private static ItemStack component(int id) {
        return BENCH.item("standalone_multi_item_technological_"+id);
    }
}
