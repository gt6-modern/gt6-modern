// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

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
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.gametest.GameTestPlayers;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Actual survival TAKE and placement, supplied legal assembly stock and coal as fixtures. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03SolidMetalBurningBoxAcquisitionGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final int[] IDS = {1100,1101,1102,1111,1112,1103,1104,1105,1106,1110,1107,1108,1109};
    private static final String[] MATERIALS = {"lead","bismuth","bronze","arsenic_copper","arsenic_bronze",
        "invar","steel","chromium","titanium","netherite","tungsten","tungstensteel","tantalum_hafnium_carbide"};

    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void allMetalSolidBurningBoxesPaySourceWorkbenchOnce(GameTestHelper helper) {
        var player=player(helper);var menu=bench(helper,player);
        var plate=form("bronze","plate_double");
        var control=List.of(ItemStack.EMPTY,plate,ItemStack.EMPTY,plate,tool(player,"iron_wrench"),
            plate,plate,tool(player,"iron_hardhammer"),plate);
        require(!take(player,menu,"machine/boiler_tank/1202",control,Map.of(4,800,7,400)).isEmpty(),"paid boiler control");
        for(int dense=0;dense<2;dense++) for(int i=0;i<IDS.length;i++) {
            int id=IDS[i]+dense*50;
            var grid=grid(player,id);
            reject(player,menu,grid,1,form("copper",dense==0?"plate_dense":"plate_double"),id);
            reject(player,menu,grid,6,new ItemStack(Items.BRICK),id);
            reject(player,menu,grid,0,form("copper",dense==0?"plate":"plate_quintuple"),id);
            var paid=take(player,menu,"machine/burning_box_generator/"+id,grid,Map.of(4,800));
            require(!paid.isEmpty(),"source acquisition "+id);
            System.out.println("B03_SOLID_METAL_PAID id="+id+" material="+MATERIALS[i]+" dense="+(dense!=0)
                +" actualWrenchWear=800 consumedOtherSlots=8 result=PASS");
        }
        player.closeContainer();helper.succeed();
    }

    private record Source(int id,int rate,int efficiency) {}
    private record Host(Source source,BlockPos pos,MachineBlockEntity box,MachineBlockEntity consumer,Direction front) {}

    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void paidMetalBurningBoxesPlaceAndSupplyRealBoilers(GameTestHelper helper) {
        var player=player(helper);var menu=bench(helper,player);
        var sources=List.of(new Source(1100,16,5000),new Source(1102,24,7500),new Source(1104,32,7000),
            new Source(1152,96,7500),new Source(1154,128,7000));
        var acquired=new ArrayList<ItemStack>();
        for(var source:sources) acquired.add(take(player,menu,"machine/burning_box_generator/"+source.id(),
            grid(player,source.id()),Map.of(4,800)));
        player.closeContainer();
        var level=helper.getLevel();
        var hosts=new ArrayList<Host>();
        for(int i=0;i<sources.size();i++) {
            var source=sources.get(i);var paid=acquired.get(i);
            var pos=helper.absolutePos(new BlockPos(1+2*(i%3),1,3+2*(i/3)));
            level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
            player.setPos(pos.getCenter().add(0,0,2));
            player.setItemInHand(InteractionHand.MAIN_HAND,paid);
            var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
            require(paid.getItem() instanceof BlockItem block
                && block.place(new BlockPlaceContext(player,InteractionHand.MAIN_HAND,paid,hit)).consumesAction()
                && player.getMainHandItem().isEmpty(),"placement did not spend actual obtained item "+source.id());
            var box=(MachineBlockEntity)level.getBlockEntity(pos);
            require(box!=null&&box.survivalSteam()!=null&&box.survivalSteam().box!=null,"actual obtained runtime missing "+source.id());
            var front=box.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
            level.setBlockAndUpdate(pos.relative(front),Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(pos.above(),Gt6Blocks.machineBlocks().get(ResourceLocation.parse(
                "gt6modern:machine/boiler_tank/1202")).get().defaultBlockState());
            var consumer=(MachineBlockEntity)level.getBlockEntity(pos.above());
            require(consumer!=null&&consumer.survivalSteam()!=null,"missing consumer fixture");
            hosts.add(new Host(source,pos,box,consumer,front));
        }
        var worker=helper.makeMockPlayer(GameType.SURVIVAL);
        long[] before=new long[hosts.size()];
        helper.startSequence().thenIdle(5).thenExecute(()->{
            for(int i=0;i<hosts.size();i++) {
                var h=hosts.get(i);var source=h.source();var runtime=h.box().survivalSteam();
                require(h.consumer().survivalSteam().boiler.snapshot().heat()==0&&runtime.box.snapshot().heat()==0,
                    "unpaid acquired host provided heat "+source.id());
                require(level.getCapability(Capabilities.ItemHandler.BLOCK,h.pos(),h.front())==null
                    &&level.getCapability(Capabilities.ItemHandler.BLOCK,h.pos(),Direction.DOWN)!=null,
                    "incorrect actual fuel sides "+source.id());
                for(var side:Direction.values())require(level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,h.pos(),side)==null,
                    "external emitted energy accepted "+source.id());
                var block=(MachineBlock)h.box().getBlockState().getBlock();
                var wrong=new BlockHitResult(h.pos().getCenter(),h.front().getOpposite(),h.pos(),false);
                worker.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.COAL));
                block.useItemOn(worker.getMainHandItem(),h.box().getBlockState(),level,h.pos(),worker,InteractionHand.MAIN_HAND,wrong);
                require(worker.getMainHandItem().getCount()==1&&runtime.box.snapshot().fuelCount()==0,"wrong side took coal");
                var hit=new BlockHitResult(h.pos().getCenter(),h.front(),h.pos(),false);
                block.useItemOn(worker.getMainHandItem(),h.box().getBlockState(),level,h.pos(),worker,InteractionHand.MAIN_HAND,hit);
                require(worker.getMainHandItem().isEmpty()&&runtime.box.snapshot().fuelCount()==1,"real fuel not paid exactly once");
                worker.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.FLINT_AND_STEEL));
                block.useItemOn(worker.getMainHandItem(),h.box().getBlockState(),level,h.pos(),worker,InteractionHand.MAIN_HAND,hit);
                require(runtime.box.snapshot().burning(),"actual ignition failed");
                before[i]=h.box().observedServerTicks();
            }
        }).thenIdle(12).thenExecute(()->{
            for(int i=0;i<hosts.size();i++) {
                var h=hosts.get(i);var s=h.source();var state=h.box().survivalSteam().box.snapshot();
                long elapsed=h.box().observedServerTicks()-before[i];
                long supplied=h.consumer().survivalSteam().boiler.snapshot().heat();
                long potential=40000L*s.efficiency()/10000;
                require(elapsed>=10&&supplied==s.rate()*(elapsed-1)&&state.heat()+supplied==potential&&state.fuelCount()==0,
                    "obtained machine lost or invented paid heat "+s.id());
                System.out.println("B03_SOLID_METAL_ACQUIRED_RUNTIME id="+s.id()+" placement=PAID_WORKBENCH"
                    +" coalPaid=1 elapsed="+elapsed+" rate="+s.rate()+" supplied="+supplied+" retained="+state.heat()+" result=PASS");
            }
        }).thenSucceed();
    }

    private static ServerPlayer player(GameTestHelper helper) {
        var player=GameTestPlayers.create(helper);player.setGameMode(GameType.SURVIVAL);
        player.getAbilities().instabuild=false;return player;
    }
    private static CraftingMenu bench(GameTestHelper helper,ServerPlayer player) {
        var table=helper.absolutePos(new BlockPos(1,1,1));
        helper.getLevel().setBlockAndUpdate(table,Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1,0,0));
        player.gameMode.useItemOn(player,helper.getLevel(),ItemStack.EMPTY,InteractionHand.MAIN_HAND,
            new BlockHitResult(table.getCenter().add(0,.5,0),Direction.UP,table,false));
        require(player.containerMenu instanceof CraftingMenu,"actual survival workbench not open");return (CraftingMenu)player.containerMenu;
    }
    private static List<ItemStack> grid(ServerPlayer player,int id) {
        boolean dense=id>=1150;int ordinary=dense?id-50:id;
        int index=-1;for(int i=0;i<IDS.length;i++)if(IDS[i]==ordinary)index=i;
        require(index>=0,"unknown source identity");
        var own=form(MATERIALS[index],dense?"plate_quintuple":"plate");
        var copper=form("copper",dense?"plate_dense":"plate_double");
        var brick=new ItemStack(Items.BRICKS);
        return List.of(own,copper,own,own,tool(player,"iron_wrench"),own,brick,brick,brick);
    }
    private static ItemStack take(ServerPlayer player,CraftingMenu menu,String path,List<ItemStack> grid,Map<Integer,Integer> costs) {
        for(int i=0;i<9;i++)menu.getSlot(i+1).set(grid.get(i).copy());
        var expected=BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:"+path));
        require(expected!=Items.AIR&&menu.getSlot(0).getItem().is(expected),"actual legal preview missing "+path);
        for(int i=0;i<9;i++)require(ItemStack.matches(grid.get(i),menu.getSlot(i+1).getItem()),"preview debited input");
        menu.clicked(0,0,ClickType.PICKUP,player);
        var paid=menu.getCarried();menu.setCarried(ItemStack.EMPTY);
        require(paid.is(expected)&&paid.getCount()==1,"wrong paid output "+path);
        for(int i=0;i<9;i++) {
            var remain=menu.getSlot(i+1).getItem();
            if(costs.containsKey(i)) {
                var old=ToolItemStateAdapter.read(grid.get(i)).orElseThrow();
                var now=ToolItemStateAdapter.read(remain).orElseThrow();
                require(remain.is(grid.get(i).getItem())&&remain.getCount()==1&&now.equals(old.use(costs.get(i),true).orElseThrow()),"wrong tool wear "+path);
            } else require(remain.isEmpty(),"unpaid input slot "+i+" "+path);
        }
        menu.clicked(0,0,ClickType.PICKUP,player);require(menu.getCarried().isEmpty(),"repeated free take "+path);
        clear(menu);return paid;
    }
    private static void reject(ServerPlayer player,CraftingMenu menu,List<ItemStack> grid,int wrong,ItemStack replacement,int id) {
        var altered=new ArrayList<>(grid);altered.set(wrong,replacement);
        for(int i=0;i<9;i++)menu.getSlot(i+1).set(altered.get(i).copy());
        require(menu.getSlot(0).getItem().isEmpty(),"wrong source shape preview "+id+" slot "+wrong);
        menu.clicked(0,0,ClickType.PICKUP,player);require(menu.getCarried().isEmpty(),"wrong source shape produced output");
        for(int i=0;i<9;i++)require(ItemStack.matches(altered.get(i),menu.getSlot(i+1).getItem()),"wrong shape debited input");
        clear(menu);
    }
    private static void clear(CraftingMenu menu) {
        for(int i=0;i<9;i++)menu.getSlot(i+1).set(ItemStack.EMPTY);
    }
    private static ItemStack form(String material,String form) { return MaterialFormStacks.create(MaterialId.gt6Modern(material),form,1); }
    private static ItemStack tool(ServerPlayer player,String name) {
        var level=player.serverLevel();return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/"+name))
            .orElseThrow().value().getResultItem(level.registryAccess()).copy();
    }
    private static void require(boolean condition,String message) {if(!condition)throw new GameTestAssertException(message);}
}
