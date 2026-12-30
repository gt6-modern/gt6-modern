// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.bench;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.form;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.tool;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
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
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Actual earned Rotation Engine placement and isolated legal RU payment, no signed receiver claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03RotationEngineEarnedAcquisitionGameTests {
    private static final String TEMPLATE="transportconnectiongametests.airexplosion";
    private record Row(int id,int axle,String material,boolean wood,boolean early) {
        int firstAxleSlot(){return wood?4:1;}

    }
    private static final Row[] ROWS={
        new Row(24807,24801,"wood_treated",true,true),
        new Row(24817,24811,"bronze",false,true),new Row(24777,24771,"brass",false,true),
        new Row(24787,24781,"arsenic_copper",false,true),new Row(24797,24791,"arsenic_bronze",false,true),
        new Row(24827,24821,"steel",false,false),new Row(24837,24831,"titanium",false,false),
        new Row(24847,24841,"tungstensteel",false,false),new Row(24857,24851,"iridium",false,false),
        new Row(24867,24861,"titanium_iridium",false,false),new Row(24877,24871,"trinitanium",false,false),
        new Row(24887,24881,"trinaquadalloy",false,false),new Row(24897,24891,"adamantium",false,false)
    };
    private static final long[] RATINGS={8,32,32,32,32,128,512,2048,8192,32768,131072,524288,2097152};
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24807ActualEarnedPlacement(GameTestHelper h){placeAndPay(h,0);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24817ActualEarnedPlacement(GameTestHelper h){placeAndPay(h,1);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24777ActualEarnedPlacement(GameTestHelper h){placeAndPay(h,2);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24787ActualEarnedPlacement(GameTestHelper h){placeAndPay(h,3);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24797ActualEarnedPlacement(GameTestHelper h){placeAndPay(h,4);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24827ActualEarnedPlacement(GameTestHelper h){placeAndPay(h,5);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24837ActualEarnedPlacement(GameTestHelper h){placeAndPay(h,6);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24847ActualEarnedPlacement(GameTestHelper h){placeAndPay(h,7);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24857ActualEarnedPlacement(GameTestHelper h){placeAndPay(h,8);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24867ActualEarnedPlacement(GameTestHelper h){placeAndPay(h,9);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24877ActualEarnedPlacement(GameTestHelper h){placeAndPay(h,10);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24887ActualEarnedPlacement(GameTestHelper h){placeAndPay(h,11);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24897ActualEarnedPlacement(GameTestHelper h){placeAndPay(h,12);}

    private static void placeAndPay(GameTestHelper h,int index) {
        Row row=ROWS[index];long nominal=RATINGS[index];
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        var pos=h.absolutePos(new BlockPos(8,6,8));
        EnergyConverterBlockEntity host;
        try {
            supplied(actor);var menu=bench(h,actor);
            var a=earn(actor,menu,row,row.id(),"placement-A1");var b=earn(actor,menu,row,row.id(),"placement-A2");
            var before=transfer(actor,menu,grid(actor,row,a,b,false));
            var expected=item("gt6modern:machine/energy_converter/"+row.id());
            check(ItemStack.matches(menu.getSlot(0).getItem(),expected),"exact actual earned engine preview");
            var paid=actualTake(actor,menu,before,expected,Map.of(3,800),5);
            var support=pos.above();
            fixture(h.getLevel().getBlockState(pos).isAir()&&h.getLevel().getBlockState(support).isAir(),"free actual placement cells");
            h.getLevel().setBlockAndUpdate(support,Blocks.STONE.defaultBlockState());
            actor.setPos(pos.getCenter().add(0,0,2));actor.setYRot(0);
            actor.setItemInHand(InteractionHand.MAIN_HAND,paid);
            var hit=new BlockHitResult(Vec3.atCenterOf(support).add(0,-.5,0),Direction.DOWN,support,false);
            check(paid.getItem() instanceof BlockItem bi&&bi.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,paid,hit)).consumesAction()
                &&paid.isEmpty()&&actor.getMainHandItem().isEmpty(),"actual earned noncreative placement1→0");
            h.getLevel().setBlockAndUpdate(support,Blocks.AIR.defaultBlockState());
            var state=h.getLevel().getBlockState(pos);
            check(state.getBlock() instanceof EnergyConverterBlock cb&&cb.entry().legacyId()==row.id()
                &&cb.entry().legacyClass().equals("MultiTileEntityEngineRotation")
                &&state.getValue(BlockStateProperties.FACING)==Direction.UP,"exact earned installed identity and orientation");
            check(h.getLevel().getBlockEntity(pos) instanceof EnergyConverterBlockEntity,"exact installed block entity");
            host=(EnergyConverterBlockEntity)h.getLevel().getBlockEntity(pos);
            check(host.inputRecommended()==nominal&&host.storageCapacity()==2*nominal,"registered nominal host specification");
        } finally {B04FilterTestSupport.closePlayer(actor);}
        h.startSequence().thenIdle(25).thenExecute(()->{
            for(var side:Direction.values())fixture(h.getLevel().hasChunkAt(pos.relative(side))
                &&h.getLevel().getBlockState(pos.relative(side)).isAir(),"isolated actual no-receiver cell "+side);
            check(host.storageEnergy()==0&&host.totalEmittedUnits()==0,"initial isolated host has no free energy");
            var cap=h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,Direction.EAST);
            check(cap!=null,"actual legal lateral native RU capability");
            var packet=new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,nominal,1);
            check(cap.receive(packet,true).acceptedPackets()==1&&host.storageEnergy()==0,"simulation not paid");
            check(cap.receive(packet,false).acceptedPackets()==1&&host.storageEnergy()==nominal,"actual nominal RU payment");
            System.out.println("B03_ROTATION_EARNED_PLACEMENT paidId="+row.id()+" actualEarnedAxles=2 actualEngineTake=1 wrenchWear=800 emptyBucketReturned=1 repeatFreeTake=false placed=1 stackBefore=1 stackAfter=0 front=UP actualPaidRU="+nominal);
        }).thenIdle(1).thenExecute(()->{
            check(host.storageEnergy()==0&&host.totalEmittedUnits()==0,"first natural isolated conversion pass wastes once without emissions");
        }).thenIdle(2).thenExecute(()->{
            check(host.storageEnergy()==0&&host.totalEmittedUnits()==0,"no later free repeated energy");
            System.out.println("B03_ROTATION_EARNED_PLACEMENT_SUMMARY id="+row.id()+" nominalPaidRU="+nominal+" firstPassStored=0 laterStored=0 actualEmitted=0 result=PASS");
        }).thenSucceed();
    }
    private static ArrayList<ItemStack> grid(ServerPlayer actor,Row row,ItemStack a,ItemStack b,boolean seed) {
        assertAxle(row,a);assertAxle(row,b);
        String mat=row.material();
        var first=row.wood()?List.of(typed(mat,"plate"),typed(mat,"gear_gt_small"),typed(mat,"plate")):
            List.of(typed(mat,"gear_gt_small"),a,typed(mat,"gear_gt_small"));
        var mid=row.wood()?List.of(tool(actor,"iron_wrench"),a,bucket(seed)):
            List.of(tool(actor,"iron_wrench"),typed(mat,"casing_machine"),bucket(seed));
        var result=new ArrayList<ItemStack>();result.addAll(first);result.addAll(mid);
        result.add(typed(mat,"gear_gt"));result.add(b);result.add(typed(mat,"gear_gt"));
        fixture(result.size()==9&&result.stream().allMatch(s->!s.isEmpty()&&s.getCount()==1),"physical lawful source grid");
        return result;
    }
    private static ItemStack earn(ServerPlayer actor,CraftingMenu menu,Row row,int target,String label) {
        var hammer=row.wood()?softHammer():tool(actor,"iron_hardhammer");
        var grid=List.of(ItemStack.EMPTY,ItemStack.EMPTY,typed(row.material(),"stick_long"),ItemStack.EMPTY,
            hammer,ItemStack.EMPTY,typed(row.material(),"stick_long"),ItemStack.EMPTY,tool(actor,"iron_file"));
        var expected=item("gt6modern:transport/rotational_axle/"+row.axle());
        var before=transfer(actor,menu,grid);
        fixture(menu.getSlot(0).getItem().is(expected.getItem())&&menu.getSlot(0).getItem().getCount()==1,
            "independent exact medium axle preview "+row.axle());
        ItemStack actual;
        try {actual=actualTake(actor,menu,before,expected,Map.of(4,row.wood()?800:400,8,400),-1);}
        catch(GameTestAssertException e) {fixture(false,"independent paid medium axle failure "+row.axle()+": "+e.getMessage());throw e;}
        assertAxle(row,actual);
        System.out.println("B03_ROTATION_EARNED_AXLE target="+target+" use="+label+" actualAxle="+row.axle()
            +" actualTake=1 physicalLongSticks=2 hammerWear="+(row.wood()?800:400)+" fileWear=400 repeatFreeTake=false");
        return actual;
    }
    private static ItemStack actualTake(ServerPlayer actor,CraftingMenu menu,List<ItemStack> snapshots,ItemStack expected,
                                        Map<Integer,Integer> costs,int fluidSlot) {
        // Snapshot is comparison-only. The real grid has already moved into the live menu.
        unchanged(menu,snapshots);
        int bucketBefore=countInventoryEmptyBuckets(actor);
        menu.clicked(0,0,ClickType.PICKUP,actor);
        var paid=menu.getCarried();
        check(ItemStack.matches(paid,expected)&&paid.getCount()==1,"actual exact paid result identity");
        menu.setCarried(ItemStack.EMPTY);
        int benchEmptyBuckets=0;
        for(int i=0;i<9;i++) {
            var remain=menu.getSlot(i+1).getItem();
            if(costs.containsKey(i)) {
                var old=ToolItemStateAdapter.read(snapshots.get(i)).orElseThrow();
                var after=ToolItemStateAdapter.read(remain).orElseThrow();
                check(remain.is(snapshots.get(i).getItem())&&remain.getCount()==1&&after.equals(old.use(costs.get(i),true).orElseThrow()),
                    "actual tool remainder exact wear slot "+i);
            } else if(i==fluidSlot) {
                check(remain.isEmpty()||remain.is(Items.BUCKET)&&remain.getCount()==1,"actual lubricant consumed and only empty bucket remainder");
                if(remain.is(Items.BUCKET))benchEmptyBuckets+=remain.getCount();
            } else check(remain.isEmpty(),"unpaid actual ingredient slot "+i);
        }
        if(fluidSlot>=0)check(benchEmptyBuckets+countInventoryEmptyBuckets(actor)-bucketBefore==1,"actual one empty lubricant bucket returned");
        menu.clicked(0,0,ClickType.PICKUP,actor);
        check(menu.getCarried().isEmpty(),"second free TAKE must not produce anything");
        // Tools and container are real returned stacks; remove through real cursor.
        for(int i=0;i<9;i++)if(!menu.getSlot(i+1).getItem().isEmpty()) {
            menu.clicked(i+1,0,ClickType.PICKUP,actor);check(!menu.getCarried().isEmpty(),"recover real crafting remainder");
            menu.setCarried(ItemStack.EMPTY);
        }
        return paid;
    }
    private static int countInventoryEmptyBuckets(ServerPlayer actor) {
        return actor.getInventory().items.stream().filter(s->s.is(Items.BUCKET)).mapToInt(ItemStack::getCount).sum();
    }
    private static List<ItemStack> transfer(ServerPlayer actor,CraftingMenu menu,List<ItemStack> grid) {
        fixture(menu.getCarried().isEmpty()&&grid.size()==9,"ready actual workbench");
        var before=grid.stream().map(ItemStack::copy).toList();
        for(int i=0;i<9;i++) {
            fixture(menu.getSlot(i+1).getItem().isEmpty(),"empty physical craft destination");
            var stack=grid.get(i);
            if(stack.isEmpty())continue;
            fixture(stack.getCount()==1,"one representative physical ingredient");
            menu.setCarried(stack);menu.clicked(i+1,0,ClickType.PICKUP,actor);
            fixture(menu.getCarried().isEmpty()&&ItemStack.matches(before.get(i),menu.getSlot(i+1).getItem()),
                "actual cursor placement "+i);
        }
        unchanged(menu,before);return before;
    }
    private static void unchanged(CraftingMenu menu,List<ItemStack> before) {
        for(int i=0;i<9;i++)check(ItemStack.matches(before.get(i),menu.getSlot(i+1).getItem()),"actual preview/empty TAKE debited slot "+i);
    }
    private static ItemStack typed(String material,String path) {
        var stack=form(material,path);fixture(!stack.isEmpty()&&stack.getCount()==1,"registered supplied form "+material+"/"+path);
        return stack;
    }
    private static ItemStack softHammer() {
        // No manufactured tool-chain claim: this is a supplied actual registered typed tool,
        // matching existing native furniture source-tool fixture semantics.
        var stack=item("gt6modern:standalone_tool_softhammer");
        ToolItemStateAdapter.write(stack,new ToolItemState(1,MaterialId.gt6Modern("rubber"),MaterialId.gt6Modern("spruce"),
            100_000,0,0,0,0,"default"));
        return stack;
    }
    private static ItemStack bucket(boolean seed) {return item("gt6modern:"+(seed?"seed_oil_bucket":"lubricant_bucket"));}
    private static ItemStack item(String path) {
        var key=ResourceLocation.parse(path);var i=BuiltInRegistries.ITEM.get(key);
        fixture(i!=Items.AIR&&BuiltInRegistries.ITEM.getKey(i).equals(key),"registered physical input/output "+key);
        return new ItemStack(i);
    }
    private static String key(ItemStack s){return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();}
    private static void assertAxle(Row row,ItemStack s) {
        fixture(s.getCount()==1&&key(s).equals("gt6modern:transport/rotational_axle/"+row.axle()),"exact actual earned axle "+row.axle());
    }
    private static void supplied(ServerPlayer actor) {
        fixture(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()
            &&actor.connection!=null&&actor.mayBuild(),"ordinary connected noncreative survival actor");
    }
    private static void fixture(boolean condition,String detail) {
        if(!condition) {
            System.out.println("B03_ROTATION_ACQUISITION_FIXTURE_BLOCKED "+detail);
            throw new GameTestAssertException("FIXTURE_OR_COVERAGE_BLOCKED: "+detail);
        }
    }
    private static void check(boolean condition,String detail){if(!condition)throw new GameTestAssertException(detail);}
}
