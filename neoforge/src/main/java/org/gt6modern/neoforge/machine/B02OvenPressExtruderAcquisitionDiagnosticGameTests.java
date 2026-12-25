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
import org.gt6modern.neoforge.gametest.B02SteelHeatOvenAcquisitionGameTests;
import org.gt6modern.neoforge.gametest.B02PressMvCannerWelderAcquisitionGameTests;
import org.gt6modern.neoforge.gametest.B02MvExtruderOperationGameTests;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Loader1289–91,1427–28,1408–09: survival acquisition, not supplied-host processing. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02OvenPressExtruderAcquisitionDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B02_OVEN_PRESS_EXTRUDER_ACQUISITION";
    private static final List<String> DIAMONDS = List.of("diamond","blue_diamond","green_diamond","purple_diamond",
        "red_diamond","yellow_diamond","pink_diamond","diamond_industrial","mana_diamond","elven_dragonstone",
        "gravitite","diamantine");
    private record Wrong(int slot, ItemStack replacement, String reason) {}
    private enum Family { OVEN, PRESS, EXTRUDER }
    private record Source(Family family,int id,String material,String plate) {
        Map<Integer,Integer> costs() {
            return switch(family) {
                case OVEN -> Map.of(0,800,2,400);
                case PRESS -> Map.of(7,800);
                case EXTRUDER -> Map.of(2,800);
            };
        }
        List<String> aliases() {
            return switch(family) {
                case OVEN -> List.of("copper","annealed_copper");
                case PRESS -> List.of(material);
                case EXTRUDER -> DIAMONDS;
            };
        }
        int parts() { return switch(family) {case OVEN -> 4;case PRESS -> 5;case EXTRUDER -> 8;}; }
    }
    private static final List<Source> TARGETS = List.of(
        new Source(Family.OVEN,20002,"invar","plate_double"),
        new Source(Family.OVEN,20003,"titanium","plate_double"),
        new Source(Family.OVEN,20004,"tungsten_carbide","plate_double"),
        new Source(Family.PRESS,20233,"titanium","plate_double"),
        new Source(Family.PRESS,20234,"tungstensteel","plate_double"),
        new Source(Family.EXTRUDER,20203,"titanium","plate_triple"),
        new Source(Family.EXTRUDER,20204,"tungsten_carbide","plate_quadruple"));
    private static final List<Source> CONTROLS = List.of(
        new Source(Family.OVEN,20001,"steel","plate_double"),
        new Source(Family.PRESS,20231,"bronze","plate_double"),
        new Source(Family.EXTRUDER,20202,"invar","plate_double"));

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void sevenRemainingOvenPressExtruderTiersRequireSourceWorkbenchPayment(GameTestHelper helper) {
        var player=player(helper);var menu=bench(helper,player);
        require(!player.getAbilities().instabuild,"actual survival workbench fixture missing");
        var issues=new ArrayList<String>();
        int controls=0,paid=0,absent=0,unexpected=0,negative=0;
        for(var source:CONTROLS) {
            var grid=grid(player,source,source.aliases().getFirst());
            checkGrid(source,grid);
            try {
                require(!take(player,menu,path(source),grid,source.costs()).isEmpty(),"paid positive control missing");
                controls++;
                System.out.println(MARKER+"_CONTROL id="+source.id()+" family="+source.family()
                    +" actualTake=1 paidParts="+source.parts()+" toolWear="+source.costs()+" result=PAID");
            } catch(GameTestAssertException failure) {
                issues.add(source.id()+" control: "+failure.getMessage());reset(menu);
            }
        }
        for(var source:TARGETS) {
            var canonical=grid(player,source,source.aliases().getFirst());
            checkGrid(source,canonical);
            for(var wrong:wrong(player,source)) {
                require(!wrong.replacement().isEmpty()&&wrong.replacement().getCount()==1
                    &&!ItemStack.matches(canonical.get(wrong.slot()),wrong.replacement()),"invalid registered negative "+wrong.reason());
                try {
                    reject(player,menu,canonical,wrong.slot(),wrong.replacement(),source.id());negative++;
                    System.out.println(MARKER+"_NEGATIVE id="+source.id()+" family="+source.family()
                        +" reason="+wrong.reason()+" noPreviewNoDebit=true");
                } catch(GameTestAssertException failure) {
                    issues.add(source.id()+" "+wrong.reason()+": "+failure.getMessage());reset(menu);
                }
            }
            for(var alias:source.aliases()) {
                var legal=grid(player,source,alias);checkGrid(source,legal);
                var key=ResourceLocation.parse("gt6modern:"+path(source));var expected=BuiltInRegistries.ITEM.get(key);
                require(expected!=Items.AIR&&BuiltInRegistries.ITEM.getKey(expected).equals(key),"registered machine absent "+key);
                String label="id="+source.id()+" family="+source.family()+" material="+source.material()
                    +" alias="+alias+" plate="+source.plate();
                try {
                    for(int i=0;i<9;i++)menu.getSlot(i+1).set(legal.get(i).copy());
                    var preview=menu.getSlot(0).getItem().copy();
                    for(int i=0;i<9;i++)require(ItemStack.matches(legal.get(i),menu.getSlot(i+1).getItem()),"legal preview debited input");
                    if(preview.isEmpty()) {
                        reject(player,menu,legal,0,legal.getFirst(),source.id());absent++;
                        issues.add(label+" ABSENT_NO_DEBIT");
                        System.out.println(MARKER+" "+label+" preview=EMPTY actualTake=EMPTY unchangedSlots=9 result=ABSENT_NO_DEBIT");
                    } else if(preview.is(expected)&&preview.getCount()==1) {
                        require(!take(player,menu,path(source),legal,source.costs()).isEmpty(),"legal paid output missing");paid++;
                        System.out.println(MARKER+" "+label+" actualTake=1 paidParts="+source.parts()
                            +" toolWear="+source.costs()+" repeatFreeTake=false result=PAID");
                    } else {
                        unexpected++;issues.add(label+" unexpected preview "+BuiltInRegistries.ITEM.getKey(preview.getItem()));
                        System.out.println(MARKER+" "+label+" preview="+BuiltInRegistries.ITEM.getKey(preview.getItem())
                            +" unchangedSlots=9 result=UNEXPECTED_PREVIEW_NOT_TAKEN");reset(menu);
                    }
                } catch(GameTestAssertException failure) {
                    issues.add(label+" legal observation: "+failure.getMessage());reset(menu);
                }
            }
        }
        player.closeContainer();
        System.out.println(MARKER+"_SUMMARY controlsPaid="+controls+" targetPaid="+paid+" absentNoDebit="+absent
            +" unexpectedPreview="+unexpected+" negativeNoDebit="+negative+" issues="+issues);
        require(controls==3&&paid==32&&negative==51&&issues.isEmpty(),"actual Oven/Press/Extruder acquisition discrepancies: "+issues);
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=260)
    public void acquiredInvarOvenPaysActualSource(GameTestHelper helper) {
        acquired(helper,TARGETS.get(0),128,1);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=260)
    public void acquiredTitaniumOvenPaysActualSource(GameTestHelper helper) {
        acquired(helper,TARGETS.get(1),512,1);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=260)
    public void acquiredTungstenCarbideOvenPaysActualSource(GameTestHelper helper) {
        acquired(helper,TARGETS.get(2),2048,1);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=1200)
    public void acquiredTitaniumPressPaysActualSource(GameTestHelper helper) {
        acquired(helper,TARGETS.get(3),512,16);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=1200)
    public void acquiredTungstensteelPressPaysActualSource(GameTestHelper helper) {
        acquired(helper,TARGETS.get(4),2048,32);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=2400)
    public void acquiredTitaniumExtruderPaysActualSource(GameTestHelper helper) {
        acquired(helper,TARGETS.get(5),512,1);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=2400)
    public void acquiredTungstenCarbideExtruderPaysActualSource(GameTestHelper helper) {
        acquired(helper,TARGETS.get(6),2048,1);
    }

    private static void acquired(GameTestHelper helper,Source source,int nominal,int parallel) {
        var actor=player(helper);var menu=bench(helper,actor);
        var paid=take(actor,menu,path(source),grid(actor,source,source.aliases().getFirst()),source.costs());
        actor.closeContainer();
        var level=helper.getLevel();var relative=new BlockPos(3,1,3);var pos=helper.absolutePos(relative);
        level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2,0,0));actor.setItemInHand(InteractionHand.MAIN_HAND,paid);
        var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
        require(paid.getItem() instanceof BlockItem block
            &&block.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,paid,hit)).consumesAction()
            &&actor.getMainHandItem().isEmpty(),"placement must spend exact obtained machine "+source.id());
        var key=ResourceLocation.parse("gt6modern:"+path(source));
        require(level.getBlockState(pos).is(Gt6Blocks.machineBlocks().get(key).get())
            &&level.getBlockEntity(pos) instanceof MachineBlockEntity,"actual obtained host missing "+source.id());
        System.out.println(MARKER+"_ACQUIRED id="+source.id()+" family="+source.family()+" actualPaidWorkbench=true placementSpent=true");
        switch(source.family()) {
            case OVEN -> B02SteelHeatOvenAcquisitionGameTests.verifyPlacedOven(helper,source.id(),nominal,actor,relative);
            case PRESS -> B02PressMvCannerWelderAcquisitionGameTests.verifyPlacedHigherPress(helper,source.id(),nominal,parallel,actor,relative);
            case EXTRUDER -> B02MvExtruderOperationGameTests.verifyPlacedHigherExtruder(helper,source.id(),nominal,actor,relative);
        }
    }

    private static String path(Source source) {return "machine/basic_processing/"+source.id();}

    private static List<ItemStack> grid(ServerPlayer player,Source source,String alias) {
        String own=source.material();
        var wrench=tool(player,"iron_wrench");
        return switch(source.family()) {
            case OVEN -> List.of(wrench,form(own,"casing_machine"),tool(player,"iron_hardhammer"),
                new ItemStack(Items.BRICKS),form(alias,"plate_double"),new ItemStack(Items.BRICKS),
                ItemStack.EMPTY,ItemStack.EMPTY,ItemStack.EMPTY);
            case PRESS -> List.of(form(own,"stick"),form(own,"spring"),ItemStack.EMPTY,
                form(own,"plate_double"),form(own,"casing_machine"),ItemStack.EMPTY,
                form(own,"plate_double"),wrench,ItemStack.EMPTY);
            case EXTRUDER -> List.of(form(own,"gear_gt"),form("tungsten_carbide",source.plate()),wrench,
                form("tungsten_carbide",source.plate()),form(own,"casing_machine_double"),form("tungsten_carbide","tool_head_buzz_saw"),
                form(own,"gear_gt"),form("tungsten_carbide",source.plate()),form(alias,"dust"));
        };
    }

    private static void checkGrid(Source source,List<ItemStack> grid) {
        for(int i=0;i<9;i++) {
            boolean empty=switch(source.family()) {
                case OVEN -> i>=6;
                case PRESS -> i==2||i==5||i==8;
                case EXTRUDER -> false;
            };
            require(empty?grid.get(i).isEmpty():!grid.get(i).isEmpty()&&grid.get(i).getCount()==1,
                "registered source input missing or malformed id="+source.id()+" slot="+i);
        }
    }

    private static List<Wrong> wrong(ServerPlayer player,Source source) {
        String own=source.material();var screwdriver=tool(player,"iron_screwdriver");
        return switch(source.family()) {
            case OVEN -> List.of(new Wrong(1,form("bronze","casing_machine"),"wrong-casing-material"),
                new Wrong(1,form(own,"casing_machine_double"),"wrong-casing-thickness"),
                new Wrong(4,form("copper","plate"),"wrong-copper-thickness"),
                new Wrong(4,form("bronze","plate_double"),"wrong-copper-material"),
                new Wrong(3,new ItemStack(Items.STONE),"wrong-brick"),
                new Wrong(0,screwdriver,"wrong-wrench"),new Wrong(2,screwdriver,"wrong-hammer"));
            case PRESS -> List.of(new Wrong(0,form("bronze","stick"),"wrong-stick"),
                new Wrong(1,form("bronze","spring"),"wrong-spring"),
                new Wrong(4,form("bronze","casing_machine"),"wrong-casing-material"),
                new Wrong(3,form("bronze","plate_double"),"wrong-plate-material"),
                new Wrong(3,form(own,"plate"),"wrong-plate-thickness"),
                new Wrong(4,form(own,"casing_machine_double"),"wrong-casing-thickness"),
                new Wrong(7,screwdriver,"wrong-wrench"));
            case EXTRUDER -> List.of(new Wrong(0,form("bronze","gear_gt"),"wrong-gear"),
                new Wrong(4,form("bronze","casing_machine_double"),"wrong-casing-material"),
                new Wrong(4,form(own,"casing_machine"),"wrong-casing-thickness"),
                new Wrong(1,form("tungsten_carbide","plate_double"),"wrong-carbide-thickness"),
                new Wrong(1,form("steel",source.plate()),"wrong-plate-material"),
                new Wrong(5,form("steel","tool_head_buzz_saw"),"wrong-saw-head"),
                new Wrong(8,form("quartzite","dust"),"wrong-diamond-material"),
                new Wrong(2,screwdriver,"wrong-wrench"));
        };
    }

    private static void reset(CraftingMenu menu) {
        menu.setCarried(ItemStack.EMPTY);
        for(int i=0;i<9;i++)menu.getSlot(i+1).set(ItemStack.EMPTY);
    }
}
