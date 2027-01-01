// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Physically acquire and place the exact four- and sixteen-slot Battery Boxes; no operating claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03SmallBatteryBoxEarnedPlacementGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER="B03_SMALL_BATTERY_BOX_EARNED_PLACEMENT";
    private static final B03AcquisitionWorkbenchTestSupport WORKBENCH=new B03AcquisitionWorkbenchTestSupport(MARKER);
    private static final String[] CASINGS={"steel_galvanized","aluminium","stainless_steel","chromium","titanium"};
    private static final int[] WIRES={28050,28350,28700,29000,29250}, CABLES={28066,28366,28716,29016,29266};
    private static final String LARGE_MARKER = "B03_LARGE_BATTERY_BOX_EARNED_PLACEMENT";
    private static final B03AcquisitionWorkbenchTestSupport LARGE_WORKBENCH =
        new B03AcquisitionWorkbenchTestSupport(LARGE_MARKER);
    private static final int[] QUAD_WIRES = {28053,28353,28703,29003,29253};
    private static final int[] QUAD_CABLES = {28069,28369,28719,29019,29269};
    private static final int[] VOLTAGES = {32,128,512,2048,8192};
    private static final int LARGE_INVENTORY_SIZE = 16;
    private static final int TRANSFORMER_GRID_SLOT = 7;
    private static final int WIRECUTTER_WEAR = 400;


    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void smallBatteryBox10081EarnedPlacement(GameTestHelper h){earned(h,0);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void smallBatteryBox10082EarnedPlacement(GameTestHelper h){earned(h,1);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void smallBatteryBox10083EarnedPlacement(GameTestHelper h){earned(h,2);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void smallBatteryBox10084EarnedPlacement(GameTestHelper h){earned(h,3);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void smallBatteryBox10085EarnedPlacement(GameTestHelper h){earned(h,4);}

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void largeBatteryBox10091EarnedPlacement(GameTestHelper h) { earnedLarge(h,0); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void largeBatteryBox10092EarnedPlacement(GameTestHelper h) { earnedLarge(h,1); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void largeBatteryBox10093EarnedPlacement(GameTestHelper h) { earnedLarge(h,2); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void largeBatteryBox10094EarnedPlacement(GameTestHelper h) { earnedLarge(h,3); }
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void largeBatteryBox10095EarnedPlacement(GameTestHelper h) { earnedLarge(h,4); }

    private static ItemStack earnTransformer(ServerPlayer actor, net.minecraft.world.inventory.CraftingMenu menu,
                                            int tier) {
        int id = 10041 + tier;
        int singleId = tier < 2 ? 28350 : 28400;
        int quadId = tier < 2 ? 28353 : 28403;
        var wire = LARGE_WORKBENCH.item("transport/electric_wire/" + singleId);
        var quad = LARGE_WORKBENCH.item("transport/electric_wire/" + quadId);
        var plate = LARGE_WORKBENCH.typed("iron","plate_double");
        var casing = LARGE_WORKBENCH.typed(CASINGS[tier],"casing_machine");
        var tool = B03SolidMetalBurningBoxAcquisitionGameTests.tool(actor,"iron_wirecutter");
        var grid = List.of(wire.copy(),plate.copy(),wire.copy(),quad,casing,tool,
            wire.copy(),plate.copy(),wire.copy());
        var expected = LARGE_WORKBENCH.item("machine/energy_converter/" + id);
        var before = LARGE_WORKBENCH.transfer(actor,menu,grid);
        LARGE_WORKBENCH.fixture(LARGE_WORKBENCH.matchesResult(menu,expected),"actual transformer preview " + id);
        var paid = LARGE_WORKBENCH.actualPay(actor,menu,before,expected,Map.of(5,WIRECUTTER_WEAR),8);
        System.out.println(LARGE_MARKER + "_TRANSFORMER id=" + id
            + " actualTake=1 consumedSolids=8 wirecutterWear=400 repeatTake=0 result=PASS");
        return paid;
    }

    private static void earnedLarge(GameTestHelper h,int tier) {
        int id = 10091 + tier;
        var actor = B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        try {
            var menu = LARGE_WORKBENCH.open(h,actor);
            var transformer = earnTransformer(actor,menu,tier);
            var wire = LARGE_WORKBENCH.item("transport/electric_wire/" + QUAD_WIRES[tier]);
            var cable = LARGE_WORKBENCH.item("transport/electric_cable/" + QUAD_CABLES[tier]);
            var circuit = LARGE_WORKBENCH.item("standalone_multi_item_technological_" + (30301+tier));
            var grid = List.of(wire.copy(),cable.copy(),wire.copy(),wire.copy(),cable.copy(),wire.copy(),
                circuit.copy(),ItemStack.EMPTY,circuit.copy());
            var before = new ArrayList<>(LARGE_WORKBENCH.transfer(actor,menu,grid));
            int menuSlot = TRANSFORMER_GRID_SLOT + 1;
            // Transfer the paid physical transformer, not a separately supplied duplicate.
            LARGE_WORKBENCH.fixture(menu.getCarried().isEmpty() && menu.getSlot(menuSlot).getItem().isEmpty(),
                "empty actual transformer destination");
            var transformerWitness = transformer.copy();
            menu.setCarried(transformer);
            menu.clicked(menuSlot,0,ClickType.PICKUP,actor);
            LARGE_WORKBENCH.fixture(menu.getCarried().isEmpty()
                && ItemStack.matches(transformerWitness,menu.getSlot(menuSlot).getItem()),
                "earned transformer physically transferred");
            before.set(TRANSFORMER_GRID_SLOT,transformerWitness);
            var expected = LARGE_WORKBENCH.item("machine/battery_box/" + id);
            LARGE_WORKBENCH.fixture(LARGE_WORKBENCH.matchesResult(menu,expected),"actual large box preview " + id);
            var actual = LARGE_WORKBENCH.actualPay(actor,menu,before,expected,Map.of(),9);
            actor.closeContainer();
            var host = placeEarned(h,actor,id,actual,"MultiTileEntityBatteryBoxLarge",LARGE_WORKBENCH);
            var inventory = host.itemHandler(Direction.UP);
            LARGE_WORKBENCH.fixture(inventory != null && inventory.getSlots() == LARGE_INVENTORY_SIZE
                && host.inputPerPacket() == VOLTAGES[tier] && host.outputPerPacket() == VOLTAGES[tier]
                && host.bufferMax() == VOLTAGES[tier] * 320L * LARGE_INVENTORY_SIZE,
                "earned large box has source 16-slot and voltage identity");
            System.out.println(LARGE_MARKER + " id=" + id + " actualTake=1 consumedSolids=9"
                + " earnedTransformer=" + (10041+tier) + " transformerDebit=1 repeatTake=0 placedSpent=1"
                + " slots=" + inventory.getSlots() + " noRuntimeClaim=true result=PASS");
            h.succeed();
        } finally { B04FilterTestSupport.closePlayer(actor); }
    }

    private static void earned(GameTestHelper h,int tier) {
        int id=10081+tier;
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        try {
            var menu=WORKBENCH.open(h,actor);
            var wire=WORKBENCH.item("transport/electric_wire/"+WIRES[tier]);
            var cable=WORKBENCH.item("transport/electric_cable/"+CABLES[tier]);
            var circuit=WORKBENCH.item("standalone_multi_item_technological_"+(30301+tier));
            var grid=List.of(wire.copy(),cable.copy(),wire.copy(),wire.copy(),cable.copy(),wire.copy(),
                circuit.copy(),WORKBENCH.typed(CASINGS[tier],"casing_machine"),circuit.copy());
            var expected=WORKBENCH.item("machine/battery_box/"+id);
            var before=WORKBENCH.transfer(actor,menu,grid);
            WORKBENCH.fixture(WORKBENCH.matchesResult(menu,expected),"actual canonical preview "+id);
            var actual=WORKBENCH.actualPay(actor,menu,before,expected,Map.of(),9);
            actor.closeContainer();
            placeEarned(h,actor,id,actual,"MultiTileEntityBatteryBox",WORKBENCH);
            System.out.println(MARKER+" id="+id+" actualTake=1 consumedSolids=9 toolRemainder=0 repeatTake=0 placedSpent=1"
                +" suppliedComponents=true noRuntimeClaim=true result=PASS");
            h.succeed();
        } finally {B04FilterTestSupport.closePlayer(actor);}
    }

    private static BatteryBoxBlockEntity placeEarned(GameTestHelper h, ServerPlayer actor, int id,
            ItemStack actual, String legacyClass, B03AcquisitionWorkbenchTestSupport bench) {
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(3,1,3));
        bench.fixture(level.getBlockState(pos).isAir()&&level.getBlockState(pos.below()).isAir(),
            "clear actual placement support "+id);
        level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2,0,0));actor.setYRot(0);
        actor.setItemInHand(InteractionHand.MAIN_HAND,actual);
        var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
        bench.fixture(actual.getItem() instanceof BlockItem block&&actual.getCount()==1
            &&block.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,actual,hit)).consumesAction()
            &&actual.isEmpty()&&actor.getMainHandItem().isEmpty(),"real earned stack placement spent1 to0");
        var state=level.getBlockState(pos);
        bench.fixture(BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(
            ResourceLocation.parse("gt6modern:machine/battery_box/"+id))
            &&state.getBlock() instanceof BatteryBoxBlock box&&box.entry().legacyId()==id
            &&box.entry().legacyClass().equals(legacyClass)
            &&level.getBlockEntity(pos) instanceof BatteryBoxBlockEntity,"exact actual registered Battery Box");
        return (BatteryBoxBlockEntity) level.getBlockEntity(pos);
    }
}
