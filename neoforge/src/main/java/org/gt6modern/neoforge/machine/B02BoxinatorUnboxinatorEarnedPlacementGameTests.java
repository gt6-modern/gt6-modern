// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.bench;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.form;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.require;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.tool;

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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Actual independently earned component-to-machine survival placements, not processing or raw supply. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02BoxinatorUnboxinatorEarnedPlacementGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final List<String> TIERS=List.of("steel_galvanized","aluminium","stainless_steel","chromium","titanium");
    private static final List<Integer> CABLES=List.of(28066,28366,28716,29016,29266);
    private static final List<Integer> WIRES=List.of(28350,28351,28352,28403,28404);
    private static final List<String> MAGNETS=List.of("iron_magnetic","steel_magnetic","steel_magnetic","neodymium_magnetic","neodymium_magnetic");
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void boxinator20581EarnedPlacement(GameTestHelper h){earned(h,0,true);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void boxinator20582EarnedPlacement(GameTestHelper h){earned(h,1,true);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void boxinator20583EarnedPlacement(GameTestHelper h){earned(h,2,true);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void boxinator20584EarnedPlacement(GameTestHelper h){earned(h,3,true);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void boxinator20585EarnedPlacement(GameTestHelper h){earned(h,4,true);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void unboxinator20591EarnedPlacement(GameTestHelper h){earned(h,0,false);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void unboxinator20592EarnedPlacement(GameTestHelper h){earned(h,1,false);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void unboxinator20593EarnedPlacement(GameTestHelper h){earned(h,2,false);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void unboxinator20594EarnedPlacement(GameTestHelper h){earned(h,3,false);}
    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void unboxinator20595EarnedPlacement(GameTestHelper h){earned(h,4,false);}

    private static void earned(GameTestHelper h,int tier,boolean box){
        int id=(box?20581:20591)+tier;String material=TIERS.get(tier);
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        try{
            require(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()
                &&actor.connection!=null&&actor.mayBuild(),"ordinary connected survival actor");
            var menu=bench(h,actor);
            var a=motor(actor,menu,tier);var b=motor(actor,menu,tier);var c=motor(actor,menu,tier);
            require(a!=b&&a!=c&&b!=c&&ItemStack.matches(a,tech(12001+tier))
                &&ItemStack.matches(b,tech(12001+tier))&&ItemStack.matches(c,tech(12001+tier)),
                "three separately returned matching Motor stacks");
            var piston=pay(actor,menu,List.of(form(material,"screw"),form(material,"plate"),form(material,"plate"),
                tool(actor,"iron_screwdriver"),form(material,"stick"),form(material,"stick"),form(material,"screw"),a,
                form(material,"gear_gt_small")),tech(12061+tier),Map.of(3,400));
            var conveyor=pay(actor,menu,List.of(form("rubber","plate"),form("rubber","plate"),form("rubber","plate"),
                b,item("transport/electric_cable/"+CABLES.get(tier)),c,form("rubber","plate"),form("rubber","plate"),form("rubber","plate")),
                tech(12041+tier),Map.of());
            require(ItemStack.matches(piston,tech(12061+tier))&&ItemStack.matches(conveyor,tech(12041+tier)),"actual earned pair");
            var grid=box?List.of(tool(actor,"iron_wrench"),piston,ItemStack.EMPTY,tech(30301+tier),conveyor,ItemStack.EMPTY,
                tech(30301+tier),form(material,"casing_machine"),ItemStack.EMPTY):
                List.of(piston,tool(actor,"iron_wrench"),ItemStack.EMPTY,conveyor,tech(30301+tier),ItemStack.EMPTY,
                form(material,"casing_machine"),tech(30301+tier),ItemStack.EMPTY);
            var target=pay(actor,menu,grid,item("machine/basic_processing/"+id),Map.of(box?0:1,800));
            actor.closeContainer();
            var level=h.getLevel();var pos=h.absolutePos(new BlockPos(3,1,3));
            require(level.getBlockState(pos).isAir()&&level.getBlockState(pos.below()).isAir(),"clear actual in-bounds host");
            level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
            actor.setPos(pos.getCenter().add(2,0,0));actor.setYRot(0);
            actor.setItemInHand(InteractionHand.MAIN_HAND,target);
            var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
            require(target.getItem() instanceof BlockItem block&&target.getCount()==1
                &&block.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,target,hit)).consumesAction()
                &&target.isEmpty()&&actor.getMainHandItem().isEmpty(),"actual returned earned target spent 1→0");
            var key=ResourceLocation.parse("gt6modern:machine/basic_processing/"+id);var state=level.getBlockState(pos);
            require(BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(key)&&state.hasProperty(HorizontalDirectionalBlock.FACING)
                &&state.getValue(HorizontalDirectionalBlock.FACING)==Direction.NORTH,"exact registered North placement");
            require(level.getBlockEntity(pos) instanceof MachineBlockEntity machine&&machine.entry().legacyId()==id
                &&machine.entry().legacyClass().equals("MultiTileEntityBasicMachineElectric"),"exact installed physical source identity");
            System.out.println("B02_BOX_UNBOX_EARNED_PLACEMENT id="+id+" actualPaidMotors=3 actualPaidPiston=1 actualPaidConveyor=1"
                +" earnedMotorTransfers=3 earnedTargetPairTransfers=2 actualTargetTake=1 consumedSolids=5 wrenchWear=800"
                +" repeatTake=0 placedSpent=1 face=NORTH suppliedRaw=true noRuntimeClaim=true result=PASS");
            h.succeed();
        }finally{B04FilterTestSupport.closePlayer(actor);}
    }

    private static ItemStack motor(ServerPlayer actor,CraftingMenu menu,int tier){
        String m=TIERS.get(tier);
        var cable=item("transport/electric_cable/"+CABLES.get(tier));
        var wire=item("transport/electric_wire/"+WIRES.get(tier));
        return pay(actor,menu,List.of(cable,wire,form(m,"stick"),wire.copy(),form(MAGNETS.get(tier),"stick"),wire.copy(),
            form(m,"plate_curved"),wire.copy(),cable.copy()),tech(12001+tier),Map.of());
    }

    private static ItemStack pay(ServerPlayer actor,CraftingMenu menu,List<ItemStack> grid,ItemStack expected,Map<Integer,Integer> costs){
        var before=grid.stream().map(ItemStack::copy).toList();
        for(int i=0;i<9;i++){
            require(menu.getCarried().isEmpty()&&menu.getSlot(i+1).getItem().isEmpty(),"empty real cursor and physical grid");
            var stack=grid.get(i);if(stack.isEmpty())continue;
            require(stack.getCount()==1,"one real input");
            menu.setCarried(stack);menu.clicked(i+1,0,ClickType.PICKUP,actor);
            require(menu.getCarried().isEmpty()&&ItemStack.matches(before.get(i),menu.getSlot(i+1).getItem()),"actual earned cursor transfer "+i);
        }
        require(ItemStack.matches(menu.getSlot(0).getItem(),expected),"exact independent physical preview "+BuiltInRegistries.ITEM.getKey(expected.getItem()));
        for(int i=0;i<9;i++)require(ItemStack.matches(before.get(i),menu.getSlot(i+1).getItem()),"preview did not debit "+i);
        menu.clicked(0,0,ClickType.PICKUP,actor);
        var actual=menu.getCarried();require(ItemStack.matches(expected,actual)&&actual.getCount()==1,"actual exact TAKE1");
        menu.setCarried(ItemStack.EMPTY);
        for(int i=0;i<9;i++){
            var remain=menu.getSlot(i+1).getItem();
            if(costs.containsKey(i)){
                var old=ToolItemStateAdapter.read(before.get(i)).orElseThrow();
                require(remain.is(before.get(i).getItem())&&remain.getCount()==1
                    &&ToolItemStateAdapter.read(remain).equals(old.use(costs.get(i),true)),"exact surviving tool "+i);
            }else require(remain.isEmpty(),"actual component unpaid "+i);
        }
        menu.clicked(0,0,ClickType.PICKUP,actor);require(menu.getCarried().isEmpty(),"repeat unpaid source TAKE0");
        for(int slot:costs.keySet()){
            var remain=menu.getSlot(slot+1).getItem().copy();menu.clicked(slot+1,0,ClickType.PICKUP,actor);
            require(ItemStack.matches(menu.getCarried(),remain)&&menu.getSlot(slot+1).getItem().isEmpty(),"actual tool recovery "+slot);
            menu.setCarried(ItemStack.EMPTY);
        }
        return actual;
    }
    private static ItemStack tech(int id){return item("standalone_multi_item_technological_"+id);}
    private static ItemStack item(String path){
        var key=ResourceLocation.parse("gt6modern:"+path);var item=BuiltInRegistries.ITEM.get(key);
        require(item!=Items.AIR&&BuiltInRegistries.ITEM.getKey(item).equals(key),"registered physical source item "+key);return new ItemStack(item);
    }
}
