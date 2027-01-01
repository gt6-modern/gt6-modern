// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Physically acquire and place the exact normal four-slot Battery Boxes; no operating claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03SmallBatteryBoxEarnedPlacementGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER="B03_SMALL_BATTERY_BOX_EARNED_PLACEMENT";
    private static final B03AcquisitionWorkbenchTestSupport WORKBENCH=new B03AcquisitionWorkbenchTestSupport(MARKER);
    private static final String[] CASINGS={"steel_galvanized","aluminium","stainless_steel","chromium","titanium"};
    private static final int[] WIRES={28050,28350,28700,29000,29250}, CABLES={28066,28366,28716,29016,29266};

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
            var level=h.getLevel();var pos=h.absolutePos(new BlockPos(3,1,3));
            WORKBENCH.fixture(level.getBlockState(pos).isAir()&&level.getBlockState(pos.below()).isAir(),
                "clear actual placement support "+id);
            level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
            actor.setPos(pos.getCenter().add(2,0,0));actor.setYRot(0);
            actor.setItemInHand(InteractionHand.MAIN_HAND,actual);
            var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
            WORKBENCH.fixture(actual.getItem() instanceof BlockItem block&&actual.getCount()==1
                &&block.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,actual,hit)).consumesAction()
                &&actual.isEmpty()&&actor.getMainHandItem().isEmpty(),"real earned stack placement spent1 to0");
            var state=level.getBlockState(pos);
            WORKBENCH.fixture(BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(ResourceLocation.parse("gt6modern:machine/battery_box/"+id))
                &&state.getBlock() instanceof BatteryBoxBlock box&&box.entry().legacyId()==id
                &&box.entry().legacyClass().equals("MultiTileEntityBatteryBox")
                &&level.getBlockEntity(pos) instanceof BatteryBoxBlockEntity,"exact actual registered ordinary Battery Box");
            System.out.println(MARKER+" id="+id+" actualTake=1 consumedSolids=9 toolRemainder=0 repeatTake=0 placedSpent=1"
                +" suppliedComponents=true noRuntimeClaim=true result=PASS");
            h.succeed();
        } finally {B04FilterTestSupport.closePlayer(actor);}
    }
}
