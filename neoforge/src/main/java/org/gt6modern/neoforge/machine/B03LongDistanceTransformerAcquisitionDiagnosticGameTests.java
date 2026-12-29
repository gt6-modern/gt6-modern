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
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Paired real crafting payments, not the later long-distance transport runtime. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03LongDistanceTransformerAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String[] CASINGS={"chromium","titanium","iridium","osmium_elemental","trinitanium"};
    private static final int[] MACHINES={1,3,5,7};
    private record Negative(int slot,ItemStack stack,String label) {}
    private record Recovered(List<ItemStack> grid,boolean emptyPreview) {}
    private record Lawful(String outcome,boolean paid) {}

    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void longDistance10064ActualEarnedSourceAcquisitionDiagnostic(GameTestHelper h){diagnose(h,0);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void longDistance10065ActualEarnedSourceAcquisitionDiagnostic(GameTestHelper h){diagnose(h,1);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void longDistance10066ActualEarnedSourceAcquisitionDiagnostic(GameTestHelper h){diagnose(h,2);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void longDistance10067ActualEarnedSourceAcquisitionDiagnostic(GameTestHelper h){diagnose(h,3);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void longDistance10068ActualEarnedSourceAcquisitionDiagnostic(GameTestHelper h){diagnose(h,4);}

    private static void diagnose(GameTestHelper helper,int tier) {
        int id=10064+tier;
        var actor=B04FilterTestSupport.player(helper,helper.absolutePos(new BlockPos(1,1,1)));
        try {
            fixture(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()
                &&actor.connection!=null&&actor.mayBuild(),"ordinary connected noncreative actor");
            var menu=bench(helper,actor);
            diagnoseWithPlayer(actor,menu,tier,id);
            helper.succeed();
        } finally {
            B04FilterTestSupport.closePlayer(actor);
        }
    }

    private static void diagnoseWithPlayer(ServerPlayer actor,CraftingMenu menu,int tier,int id) {
        // These four exact endpoint inputs are five separate workbench actions together with
        // the independently earned adjacent-identity negative, never new machine stacks.
        var canonical=new ArrayList<>(List.of(cable(28419),earn(actor,menu,tier,id,"M1"),cable(28419),
            earn(actor,menu,tier,id,"M3"),tool(actor,"iron_wirecutter"),earn(actor,menu,tier,id,"M5"),
            cable(28419),earn(actor,menu,tier,id,"M7"),cable(28419)));
        int other=tier==0?1:tier-1;
        var neighbor=earn(actor,menu,other,id,"neighbor");
        fixture(canonical.stream().allMatch(s->!s.isEmpty()&&s.getCount()==1),"all physical endpoint input stacks");
        fixture(neighbor.getCount()==1&&!ItemStack.matches(neighbor,canonical.get(1)),"physical different adjacent source Transformer");
        var expectedKey=ResourceLocation.parse("gt6modern:machine/energy_converter/"+id);
        var expected=BuiltInRegistries.ITEM.get(expectedKey);
        fixture(expected!=Items.AIR&&BuiltInRegistries.ITEM.getKey(expected).equals(expectedKey),"registered endpoint "+expectedKey);
        var issues=new ArrayList<String>();
        int negatives=0,noDebit=0;

        // Move each actual earned neighboring stack into a different M position, then
        // recover it through the real cursor before using it in the next observation.
        for(int slot:MACHINES) {
            var original=canonical.set(slot,neighbor);
            String label="neighbor-M"+slot+" actualNeighbor="+(10044+other);
            var recovered=observeNegative(actor,menu,canonical,id,slot,label,issues);
            canonical=new ArrayList<>(recovered.grid());
            neighbor=canonical.set(slot,original);
            negatives++;if(recovered.emptyPreview())noDebit++;
        }
        var wrong=List.of(new Negative(0,transport("electric_wire",28403),"bare-annealed-W"),
            new Negative(2,cable(28369),"ordinary-copper-W"),
            new Negative(6,cable(28416),"annealed-width-one-W"),
            new Negative(8,cable(28417),"annealed-width-two-W"),
            new Negative(4,tool(actor,"iron_screwdriver"),"wrong-physical-tool"));
        for(var replacement:wrong) {
            fixture(!replacement.stack().isEmpty()&&replacement.stack().getCount()==1,"registered "+replacement.label());
            var original=canonical.set(replacement.slot(),replacement.stack());
            var recovered=observeNegative(actor,menu,canonical,id,replacement.slot(),replacement.label(),issues);
            canonical=new ArrayList<>(recovered.grid());
            canonical.set(replacement.slot(),original);
            negatives++;if(recovered.emptyPreview())noDebit++;
        }
        for(int slot:MACHINES) {
            var stack=canonical.get(slot);
            fixture(stack.getCount()==1&&BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()
                .equals("gt6modern:machine/energy_converter/"+(10044+tier)),"recovered exact earned M"+slot);
        }

        Lawful lawful;
        try {
            lawful=legal(actor,menu,canonical,id,expected,issues);
        } catch(GameTestAssertException failure) {
            System.out.println("B03_LONG_DISTANCE_LEGAL_DISCREPANCY id="+id+" "+failure.getMessage());
            throw failure;
        }
        boolean pass=lawful.paid()&&negatives==9&&noDebit==9&&issues.isEmpty();
        System.out.println("B03_LONG_DISTANCE_ACQUISITION_SUMMARY id="+id+" earnedExact=4 earnedNeighbor=1"
            +" legalObserved=1 legalOutcome="+lawful.outcome()+" paidEndpoint="+(lawful.paid()?1:0)
            +" negatives="+negatives+" negativeNoDebit="+noDebit+" result="+(pass?"PASS":"RED")+" issues="+issues);
        require(pass,"actual source endpoint discrepancy "+id+": "+issues);
    }

    private static ItemStack earn(ServerPlayer actor,CraftingMenu menu,int tier,int endpoint,String label) {
        int id=10044+tier;
        var grid=List.of(transport("electric_wire",28400),form("iron","plate_double"),transport("electric_wire",28400),
            transport("electric_wire",28403),form(CASINGS[tier],"casing_machine"),tool(actor,"iron_wirecutter"),
            transport("electric_wire",28400),form("iron","plate_double"),transport("electric_wire",28400));
        fixture(grid.stream().allMatch(s->!s.isEmpty()&&s.getCount()==1),"actual registered source Transformer grid "+id);
        try {
            var result=take(actor,menu,"machine/energy_converter/"+id,grid,Map.of(5,400));
            fixture(result.getCount()==1&&BuiltInRegistries.ITEM.getKey(result.getItem()).toString()
                .equals("gt6modern:machine/energy_converter/"+id),"actual upstream paid Transformer "+id);
            System.out.println("B03_LONG_DISTANCE_EARNED_INPUT endpoint="+endpoint+" use="+label+" transformer="+id
                +" actualTake=1 components=8 wirecutterWear=400 repeatFreeTake=false result=PAID");
            return result;
        } catch(GameTestAssertException failed) {
            fixture(false,"independent paid source Transformer "+id+": "+failed.getMessage());
            throw failed;
        }
    }

    private static Recovered observeNegative(ServerPlayer actor,CraftingMenu menu,List<ItemStack> grid,int id,int slot,
                                             String label,List<String> issues) {
        try {
            return negative(actor,menu,grid,id,slot,label,issues);
        } catch(GameTestAssertException failure) {
            System.out.println("B03_LONG_DISTANCE_NEGATIVE_DISCREPANCY id="+id+" slot="+slot+" reason="+label
                +" "+failure.getMessage());
            throw failure;
        }
    }

    private static Recovered negative(ServerPlayer actor,CraftingMenu menu,List<ItemStack> grid,int id,int slot,
                                      String label,List<String> issues) {
        var snapshots=transferGrid(actor,menu,grid);
        var preview=menu.getSlot(0).getItem().copy();
        boolean empty=preview.isEmpty();
        if(empty) {
            menu.clicked(0,0,ClickType.PICKUP,actor);
            require(menu.getCarried().isEmpty(),"wrong endpoint produced output "+id+" "+label);
            verifyUnchanged(menu,snapshots);
            System.out.println("B03_LONG_DISTANCE_NEGATIVE id="+id+" slot="+slot+" reason="+label
                +" preview=EMPTY actualTake=EMPTY unchangedSlots=9 result=NO_DEBIT");
        } else {
            verifyUnchanged(menu,snapshots);
            String actual=BuiltInRegistries.ITEM.getKey(preview.getItem())+" x"+preview.getCount();
            issues.add(label+" unexpected preview "+actual);
            System.out.println("B03_LONG_DISTANCE_NEGATIVE id="+id+" slot="+slot+" reason="+label
                +" preview="+actual+" unchangedSlots=9 result=UNEXPECTED_PREVIEW_NOT_TAKEN");
        }
        return new Recovered(recoverGrid(actor,menu,snapshots),empty);
    }

    private static Lawful legal(ServerPlayer actor,CraftingMenu menu,List<ItemStack> grid,int id,
                                net.minecraft.world.item.Item expected,List<String> issues) {
        var snapshots=transferGrid(actor,menu,grid);
        var preview=menu.getSlot(0).getItem().copy();
        if(preview.isEmpty()) {
            menu.clicked(0,0,ClickType.PICKUP,actor);
            require(menu.getCarried().isEmpty(),"absent endpoint produced actual output");
            verifyUnchanged(menu,snapshots);
            recoverGrid(actor,menu,snapshots);
            issues.add("ABSENT_NO_DEBIT");
            System.out.println("B03_LONG_DISTANCE_LEGAL id="+id+" preview=EMPTY actualTake=EMPTY"
                +" unchangedSlots=9 recoveredEarned=4 result=ABSENT_NO_DEBIT");
            return new Lawful("ABSENT_NO_DEBIT",false);
        }
        if(!preview.is(expected)||preview.getCount()!=1) {
            verifyUnchanged(menu,snapshots);
            recoverGrid(actor,menu,snapshots);
            String actual=BuiltInRegistries.ITEM.getKey(preview.getItem())+" x"+preview.getCount();
            issues.add("legal unexpected preview "+actual);
            System.out.println("B03_LONG_DISTANCE_LEGAL id="+id+" preview="+actual
                +" unchangedSlots=9 recoveredEarned=4 result=UNEXPECTED_PREVIEW_NOT_TAKEN");
            return new Lawful("UNEXPECTED_PREVIEW_NOT_TAKEN",false);
        }
        menu.clicked(0,0,ClickType.PICKUP,actor);
        var paid=menu.getCarried();
        require(paid.is(expected)&&paid.getCount()==1,"exact real paid endpoint output");
        menu.setCarried(ItemStack.EMPTY);
        for(int slot=0;slot<9;slot++) {
            var remain=menu.getSlot(slot+1).getItem();
            if(slot==4) {
                var old=ToolItemStateAdapter.read(snapshots.get(slot)).orElseThrow();
                require(remain.is(snapshots.get(slot).getItem())&&remain.getCount()==1
                    &&ToolItemStateAdapter.read(remain).orElseThrow().equals(old.use(400,true).orElseThrow()),
                    "actual wirecutter wear400");
            } else require(remain.isEmpty(),"unpaid actual endpoint ingredient "+slot);
        }
        menu.clicked(0,0,ClickType.PICKUP,actor);
        require(menu.getCarried().isEmpty(),"repeated free endpoint TAKE");
        System.out.println("B03_LONG_DISTANCE_LEGAL id="+id+" actualTake=1 earnedTransformers=4 cables=4"
            +" wirecutterWear=400 repeatFreeTake=false result=PAID");
        return new Lawful("PAID",true);
    }

    private static List<ItemStack> transferGrid(ServerPlayer actor,CraftingMenu menu,List<ItemStack> grid) {
        fixture(menu.getCarried().isEmpty()&&grid.size()==9
            &&grid.stream().allMatch(s->!s.isEmpty()&&s.getCount()==1),"ready physical full grid");
        // Copies are only immutable comparison snapshots; never put them in the bench.
        var snapshots=grid.stream().map(ItemStack::copy).toList();
        for(int i=0;i<9;i++) {
            fixture(menu.getSlot(i+1).getItem().isEmpty(),"empty actual bench destination");
            menu.setCarried(grid.get(i));
            menu.clicked(i+1,0,ClickType.PICKUP,actor);
            fixture(menu.getCarried().isEmpty()&&ItemStack.matches(snapshots.get(i),menu.getSlot(i+1).getItem()),
                "actual physical cursor transfer slot "+i);
        }
        verifyUnchanged(menu,snapshots);
        return snapshots;
    }

    private static void verifyUnchanged(CraftingMenu menu,List<ItemStack> snapshots) {
        for(int i=0;i<9;i++)require(ItemStack.matches(snapshots.get(i),menu.getSlot(i+1).getItem()),
            "actual preview/empty TAKE debited slot "+i);
    }
    private static List<ItemStack> recoverGrid(ServerPlayer actor,CraftingMenu menu,List<ItemStack> snapshots) {
        var recovered=new ArrayList<ItemStack>(9);
        for(int i=0;i<9;i++) {
            require(menu.getCarried().isEmpty(),"cursor empty before recovering physical ingredient");
            menu.clicked(i+1,0,ClickType.PICKUP,actor);
            var stack=menu.getCarried();
            require(ItemStack.matches(snapshots.get(i),stack)&&menu.getSlot(i+1).getItem().isEmpty(),
                "recover actual input by cursor pickup "+i);
            menu.setCarried(ItemStack.EMPTY);
            recovered.add(stack);
        }
        return recovered;
    }
    private static ItemStack cable(int id){return transport("electric_cable",id);}
    private static ItemStack transport(String family,int id) {
        var key=ResourceLocation.parse("gt6modern:transport/"+family+"/"+id);var item=BuiltInRegistries.ITEM.get(key);
        fixture(item!=Items.AIR&&BuiltInRegistries.ITEM.getKey(item).equals(key),"actual registered transport "+key);
        return new ItemStack(item);
    }
    private static void fixture(boolean truth,String reason) {
        if(!truth) {
            System.out.println("B03_LONG_DISTANCE_FIXTURE_BLOCKED "+reason);
            throw new GameTestAssertException("FIXTURE_BLOCKED: "+reason);
        }
    }
}
