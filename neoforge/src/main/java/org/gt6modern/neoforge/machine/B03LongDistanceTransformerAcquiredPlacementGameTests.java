// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.*;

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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Physical source workbench output pays endpoint placement; no linked-transport assertion. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03LongDistanceTransformerAcquiredPlacementGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String[] CASINGS={"chromium","titanium","iridium","osmium_elemental","trinitanium"};

    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void longDistance10064ActualEarnedEndpointPlacement(GameTestHelper h){earned(h,0);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void longDistance10065ActualEarnedEndpointPlacement(GameTestHelper h){earned(h,1);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void longDistance10066ActualEarnedEndpointPlacement(GameTestHelper h){earned(h,2);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void longDistance10067ActualEarnedEndpointPlacement(GameTestHelper h){earned(h,3);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void longDistance10068ActualEarnedEndpointPlacement(GameTestHelper h){earned(h,4);}

    private static void earned(GameTestHelper helper,int tier) {
        int id=10064+tier;
        var actor=B04FilterTestSupport.player(helper,helper.absolutePos(new BlockPos(1,1,1)));
        try {
            require(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()
                &&actor.connection!=null&&actor.mayBuild(),"ordinary connected survival actor");
            var menu=bench(helper,actor);
            // Independently perform four source Transformer workbench payments, then move
            // the very returned cursor items into the endpoint bench by actual menu clicks.
            var grid=List.of(cable(),sourceTransformer(actor,menu,tier,id),cable(),
                sourceTransformer(actor,menu,tier,id),tool(actor,"iron_wirecutter"),
                sourceTransformer(actor,menu,tier,id),cable(),sourceTransformer(actor,menu,tier,id),cable());
            var paid=takeEndpoint(actor,menu,grid,id);
            actor.closeContainer();
            var target=helper.absolutePos(new BlockPos(7,3,4));
            place(helper,actor,target,paid,id);
            System.out.println("B03_LONG_DISTANCE_EARNED_PLACEMENT_SUMMARY id="+id+" upstreamPaid=4 actualEndpointTake=1"
                +" ingredients=8 wirecutterWear=400 repeatFreeTake=false placed=1 stackBefore=1 stackAfter=0 front=UP result=PASS");
            helper.succeed();
        } finally {
            B04FilterTestSupport.closePlayer(actor);
        }
    }

    private static ItemStack sourceTransformer(ServerPlayer actor,CraftingMenu menu,int tier,int endpoint) {
        int id=10044+tier;
        var grid=List.of(wire(28400),form("iron","plate_double"),wire(28400),wire(28403),
            form(CASINGS[tier],"casing_machine"),tool(actor,"iron_wirecutter"),wire(28400),
            form("iron","plate_double"),wire(28400));
        require(grid.stream().allMatch(s->!s.isEmpty()&&s.getCount()==1),"all registered source paid ingredients");
        var actual=take(actor,menu,"machine/energy_converter/"+id,grid,Map.of(5,400));
        require(actual.getCount()==1&&BuiltInRegistries.ITEM.getKey(actual.getItem()).toString()
            .equals("gt6modern:machine/energy_converter/"+id),"exact earned source Transformer");
        System.out.println("B03_LONG_DISTANCE_PLACEMENT_EARNED_INPUT endpoint="+endpoint+" transformer="+id
            +" actualTake=1 components=8 wirecutterWear=400 repeatFreeTake=false");
        return actual;
    }
    private static ItemStack takeEndpoint(ServerPlayer actor,CraftingMenu menu,List<ItemStack> grid,int id) {
        require(menu.getCarried().isEmpty()&&grid.size()==9&&grid.stream().allMatch(s->!s.isEmpty()&&s.getCount()==1),
            "ready physical full endpoint grid");
        // Only comparison snapshots; no copied item or replacement is put into the bench.
        var before=grid.stream().map(ItemStack::copy).toList();
        for(int i=0;i<9;i++) {
            require(menu.getSlot(i+1).getItem().isEmpty(),"empty endpoint destination");
            menu.setCarried(grid.get(i));
            menu.clicked(i+1,0,ClickType.PICKUP,actor);
            require(menu.getCarried().isEmpty()&&ItemStack.matches(before.get(i),menu.getSlot(i+1).getItem()),
                "actual physical paid cursor transferred to endpoint slot "+i);
        }
        var key=ResourceLocation.parse("gt6modern:machine/energy_converter/"+id);
        var expected=BuiltInRegistries.ITEM.get(key);
        require(expected!=Items.AIR&&BuiltInRegistries.ITEM.getKey(expected).equals(key),"registered endpoint");
        require(menu.getSlot(0).getItem().is(expected)&&menu.getSlot(0).getItem().getCount()==1,"actual expected endpoint preview");
        for(int i=0;i<9;i++)require(ItemStack.matches(before.get(i),menu.getSlot(i+1).getItem()),"preview debited input");
        menu.clicked(0,0,ClickType.PICKUP,actor);
        var paid=menu.getCarried();
        require(paid.is(expected)&&paid.getCount()==1,"real paid endpoint cursor output");
        menu.setCarried(ItemStack.EMPTY);
        for(int i=0;i<9;i++) {
            var remain=menu.getSlot(i+1).getItem();
            if(i==4) {
                var old=ToolItemStateAdapter.read(before.get(i)).orElseThrow();
                require(remain.is(before.get(i).getItem())&&remain.getCount()==1
                    &&ToolItemStateAdapter.read(remain).orElseThrow().equals(old.use(400,true).orElseThrow()),"actual wirecutter wear400");
            } else require(remain.isEmpty(),"unpaid exact endpoint input "+i);
        }
        menu.clicked(0,0,ClickType.PICKUP,actor);
        require(menu.getCarried().isEmpty(),"repeated free endpoint TAKE");
        return paid;
    }

    private static void place(GameTestHelper helper,ServerPlayer actor,BlockPos pos,ItemStack paid,int id) {
        var key=ResourceLocation.parse("gt6modern:machine/energy_converter/"+id);
        var expected=BuiltInRegistries.BLOCK.get(key);
        require(BuiltInRegistries.BLOCK.getKey(expected).equals(key)&&paid.is(expected.asItem())&&paid.getCount()==1,
            "exact paid endpoint stack");
        var support=pos.above();
        if(!helper.getLevel().getBlockState(pos).isAir()) {
            // Clear only the embedded test template cell, never install a target by setBlock.
            helper.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        }
        helper.getLevel().setBlockAndUpdate(support,Blocks.STONE.defaultBlockState());
        require(helper.getLevel().getBlockState(pos).isAir(),"empty physical placement cell");
        actor.setPos(pos.getCenter().add(0,0,2));actor.setYRot(0);
        actor.setItemInHand(InteractionHand.MAIN_HAND,paid);
        var hit=new BlockHitResult(Vec3.atCenterOf(support).add(0,-.5,0),Direction.DOWN,support,false);
        require(paid.getItem() instanceof BlockItem&&((BlockItem)paid.getItem()).place(
            new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,paid,hit)).consumesAction()
            &&paid.isEmpty()&&actor.getMainHandItem().isEmpty(),"actual earned endpoint placement consumed1→0");
        helper.getLevel().setBlockAndUpdate(support,Blocks.AIR.defaultBlockState());
        require(helper.getLevel().getBlockState(pos).getBlock()==expected
            &&helper.getLevel().getBlockState(pos).getValue(BlockStateProperties.FACING)==Direction.UP,
            "exact physical endpoint block/facing");
        require(helper.getLevel().getBlockEntity(pos) instanceof EnergyConverterBlockEntity host
            &&host.getBlockState().getBlock() instanceof EnergyConverterBlock block&&block.entry().legacyId()==id,
            "exact physical registered endpoint entity identity");
    }
    private static ItemStack cable(){return transport("electric_cable",28419);}
    private static ItemStack wire(int id){return transport("electric_wire",id);}
    private static ItemStack transport(String family,int id) {
        var key=ResourceLocation.parse("gt6modern:transport/"+family+"/"+id);var item=BuiltInRegistries.ITEM.get(key);
        require(item!=Items.AIR&&BuiltInRegistries.ITEM.getKey(item).equals(key),"actual registered wire "+key);
        return new ItemStack(item);
    }
}
