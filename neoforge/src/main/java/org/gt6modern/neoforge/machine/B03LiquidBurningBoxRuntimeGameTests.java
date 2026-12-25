// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03LiquidBurningBoxRuntimeGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    record Host(int id,BlockPos pos,MachineBlockEntity box,MachineBlockEntity above,MachineBlockEntity wrong){}

    @GameTest(template=TEMPLATE,timeoutTicks=180)
    public void liquidFuelFourTiersPayActualSourceHeatAndColdNeverGenerates(GameTestHelper helper){
        var level=helper.getLevel();var player=helper.makeMockPlayer(GameType.SURVIVAL);
        var hosts=new ArrayList<Host>();
        var ids=List.of(1402,1404,1452,1459);
        for(int i=0;i<ids.size();i++){
            var pos=helper.absolutePos(new BlockPos(1+4*(i%2),1,1+4*(i/2)));
            var box=place(helper,"burning_box_generator/",ids.get(i),pos);
            level.setBlockAndUpdate(pos.north(),Blocks.AIR.defaultBlockState());
            var receiver=place(helper,"boiler_tank/",1202,pos.above());
            var wrong=place(helper,"boiler_tank/",1202,pos.east());
            require(box.liquidBurningBox()!=null&&receiver.survivalSteam()!=null&&wrong.survivalSteam()!=null,"missing real runtime");
            hosts.add(new Host(ids.get(i),pos,box,receiver,wrong));
        }
        verifyPaidLiquidHosts(helper,player,hosts);
    }

    static void verifyPaidLiquidHosts(GameTestHelper helper,net.minecraft.world.entity.player.Player player,List<Host> hosts){
        var level=helper.getLevel();
        var diesel=BuiltInRegistries.FLUID.get(ResourceLocation.parse("gt6modern:diesel"));
        var gas=BuiltInRegistries.FLUID.get(ResourceLocation.parse("gt6modern:hydrogen"));
        require(diesel!=Fluids.EMPTY&&gas!=Fluids.EMPTY,"missing real fluid fixtures");
        long[] before=new long[hosts.size()];
        long[] afterHeat=new long[hosts.size()];
        helper.startSequence().thenIdle(7).thenExecute(()->{
            for(int i=0;i<hosts.size();i++){
                var h=hosts.get(i);var box=h.box().liquidBurningBox().box;
                require(h.above().survivalSteam().boiler.snapshot().heat()==0&&h.wrong().survivalSteam().boiler.snapshot().heat()==0
                    &&box.snapshot().energy()==0,"empty liquid box created unpaid heat "+h.id());
                for(var side:Direction.values())require(level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,h.pos(),side)==null,
                    "liquid generator wrongly accepts energy "+h.id());
                var tank=level.getCapability(Capabilities.FluidHandler.BLOCK,h.pos(),Direction.SOUTH);
                int capacity=box.definition().capacity();
                require(tank!=null&&tank.getTanks()==1&&tank.getTankCapacity(0)==capacity,"wrong fuel tank "+h.id());
                require(tank.fill(new FluidStack(Fluids.WATER,1),FluidAction.EXECUTE)==0
                    &&tank.fill(new FluidStack(gas,1),FluidAction.EXECUTE)==0,"non-liquid-fuel accepted "+h.id());
                var offered=new FluidStack(diesel,capacity+1);
                require(tank.fill(offered,FluidAction.SIMULATE)==capacity&&tank.getFluidInTank(0).isEmpty(),
                    "simulation altered tank "+h.id());
                require(tank.fill(offered,FluidAction.EXECUTE)==capacity&&tank.getFluidInTank(0).getAmount()==capacity,
                    "real capacity/fuel payment incorrect "+h.id());
                require(tank.drain(1,FluidAction.SIMULATE).getAmount()==1,"cold drain unavailable");
                var block=(MachineBlock)h.box().getBlockState().getBlock();
                player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.FLINT_AND_STEEL));
                block.useItemOn(player.getMainHandItem(),h.box().getBlockState(),level,h.pos(),player,InteractionHand.MAIN_HAND,
                    new BlockHitResult(h.pos().getCenter(),Direction.EAST,h.pos(),false));
                require(!box.snapshot().burning()&&player.getMainHandItem().getDamageValue()==0,"wrong side ignited or paid "+h.id());
                block.useItemOn(player.getMainHandItem(),h.box().getBlockState(),level,h.pos(),player,InteractionHand.MAIN_HAND,
                    new BlockHitResult(h.pos().getCenter(),Direction.NORTH,h.pos(),false));
                require(box.snapshot().burning()&&player.getMainHandItem().getDamageValue()==1,"front did not pay real ignition "+h.id());
                require(tank.drain(1,FluidAction.EXECUTE).isEmpty(),"burning box incorrectly normal-drainable");
                before[i]=h.box().observedServerTicks();
            }
        }).thenIdle(16).thenExecute(()->{
            for(int i=0;i<hosts.size();i++){
                var h=hosts.get(i);var box=h.box().liquidBurningBox().box;var state=box.snapshot();
                require(h.box().getBlockState().getValue(MachineBlock.VISUAL_STATE)==MachineVisualState.ACTIVE,
                    "paid active state was not synchronized "+h.id());
                long ticks=h.box().observedServerTicks()-before[i];
                long consumed=box.definition().capacity()-state.fuel().amountMb();
                long supplied=h.above().survivalSteam().boiler.snapshot().heat();
                long wrong=h.wrong().survivalSteam().boiler.snapshot().heat();
                long paid=consumed*320*box.definition().efficiency()/10000;
                require(ticks>=10&&supplied==(ticks-1)*box.definition().rate()&&consumed>0&&state.energy()+supplied==paid&&wrong==0,
                    "real paid fuel heat conservation failed "+h.id()+" ticks="+ticks+" paid="+paid+" supplied="+supplied+" retained="+state.energy());
                var saved=h.box().saveWithoutMetadata(level.registryAccess());
                level.removeBlockEntity(h.pos());
                var restored=new MachineBlockEntity(h.pos(),h.box().getBlockState());
                restored.loadAdditional(saved,level.registryAccess());level.setBlockEntity(restored);
                require(!restored.hasUnreadableSurvivalSteamState()&&restored.liquidBurningBox().box.snapshot().equals(state),
                    "liquid box native persisted fuel/energy changed "+h.id());
                var block=(MachineBlock)restored.getBlockState().getBlock();
                var full=BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_1998"));
                require(full!=Items.AIR,"registered source extinguisher missing");
                player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(full));
                var hit=new BlockHitResult(h.pos().getCenter(),Direction.NORTH,h.pos(),false);
                block.useItemOn(player.getMainHandItem(),restored.getBlockState(),level,h.pos(),player,InteractionHand.MAIN_HAND,hit);
                var s=restored.liquidBurningBox().box.snapshot();
                afterHeat[i]=supplied;
                var used=BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_1999"));
                require(!s.burning()&&s.cooldown()==0&&s.energy()==state.energy()&&player.getMainHandItem().is(used)
                    &&player.getMainHandItem().getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getInt("gt.remaining")==246,
                    "paid extinguisher or partial paid energy incorrect "+h.id());
                System.out.println("B03_LIQUID_PAID id="+h.id()+" coldHU=0 paidDieselMb="+consumed+" ticks="+ticks+" heat="+supplied
                    +" retained="+state.energy()+" paid="+paid+" wrongHU=0 restored=true extinguisherPaid=10 result=PASS");
            }
        }).thenIdle(8).thenExecute(()->{
            for(int i=0;i<hosts.size();i++){
                var h=hosts.get(i);
                var restored=(MachineBlockEntity)level.getBlockEntity(h.pos());
                var state=restored.liquidBurningBox().box.snapshot();
                require(!state.burning()&&state.cooldown()==0&&h.above().survivalSteam().boiler.snapshot().heat()==afterHeat[i]
                    &&restored.getBlockState().getValue(MachineBlock.VISUAL_STATE)==MachineVisualState.IDLE,
                    "extinguished box restarted, emitted retained paid heat or kept active visual "+h.id());
                var handler=level.getCapability(Capabilities.FluidHandler.BLOCK,h.pos(),Direction.SOUTH);
                require(handler!=null&&handler.drain(1,FluidAction.SIMULATE).getAmount()==1,"cold drain locked after extinguish");
            }
        }).thenSucceed();
    }
    @GameTest(template=TEMPLATE,timeoutTicks=120)
    public void liquidBoxTapFunnelOwnExactLiveTankDeltaAndNormalDrainLocks(GameTestHelper helper){
        var level=helper.getLevel();var pos=helper.absolutePos(new BlockPos(3,1,3));
        var host=place(helper,"burning_box_generator/",1402,pos);
        var fuel=BuiltInRegistries.FLUID.get(ResourceLocation.parse("gt6modern:diesel"));
        var offered=new FluidStack(fuel,17);
        helper.startSequence().thenIdle(3).thenExecute(()->{
            var handler=level.getCapability(Capabilities.FluidHandler.BLOCK,pos,Direction.SOUTH);
            require(handler!=null&&handler.getFluidInTank(0).isEmpty(),"initial actual tank");
            try(var funnel=host.openFluidFunnelTarget(Direction.SOUTH)){
                require(funnel!=null&&funnel.fill(offered,true)==17&&funnel.fill(offered,false)==17,"real funnel payment");
                require(handler.fill(offered,FluidAction.EXECUTE)==0,"normal port bypassed exclusive session");
                require(funnel.removeExactly(new FluidStack(fuel,7)).getAmount()==7,"exact funnel rollback");
            }
            require(handler.getFluidInTank(0).getAmount()==10,"wrong post rollback fuel");
            host.liquidBurningBox().box.ignite();
            require(handler.drain(1,FluidAction.EXECUTE).isEmpty(),"normal burning lock absent");
            try(var tap=host.openFluidTapSource(Direction.SOUTH)){
                require(tap!=null&&tap.drain(5,FluidAction.SIMULATE).getAmount()==5,"actual tap simulation");
                require(tap.drain(5,FluidAction.EXECUTE).getAmount()==5,"actual burning tap withdrawal");
                tap.restoreExactly(new FluidStack(fuel,2));
            }
            require(handler.getFluidInTank(0).getAmount()==7,"wrong post tap refund balance");
            System.out.println("B03_LIQUID_TAP_FUNNEL id=1402 inputPaid=17 funnelRefund=7 tapDebit=5 tapRefund=2 retained=7 PASS");
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=120)
    public void liquidBoxSourceFrontObstructionCarpetAndChestControlNaturalCombustion(GameTestHelper helper){
        var level=helper.getLevel();var player=helper.makeMockPlayer(GameType.SURVIVAL);
        var fuel=BuiltInRegistries.FLUID.get(ResourceLocation.parse("gt6modern:diesel"));
        var posA=helper.absolutePos(new BlockPos(1,1,3));var posB=helper.absolutePos(new BlockPos(5,1,3));
        var a=place(helper,"burning_box_generator/",1402,posA);
        var b=place(helper,"burning_box_generator/",1402,posB);
        for(var pos:List.of(posA,posB)){
            level.setBlockAndUpdate(pos.north().below(),Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(pos.north(),Blocks.STONE.defaultBlockState());
        }
        helper.startSequence().thenIdle(3).thenExecute(()->{
            for(var host:List.of(a,b)){
                var handler=level.getCapability(Capabilities.FluidHandler.BLOCK,host.getBlockPos(),Direction.SOUTH);
                require(handler!=null&&handler.fill(new FluidStack(fuel,10),FluidAction.EXECUTE)==10,"real fixture fill");
                ignitePaid(helper,player,host);
            }
        }).thenIdle(4).thenExecute(()->{
            for(var host:List.of(a,b)){
                var s=host.liquidBurningBox().box.snapshot();
                require(!s.burning()&&s.cooldown()==0&&s.energy()==0&&s.fuel().amountMb()==10,
                    "blocked mouth consumed fuel or created heat");
            }
            level.setBlockAndUpdate(posA.north(),Blocks.WHITE_CARPET.defaultBlockState());
            level.setBlockAndUpdate(posB.north(),Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(posB.north().west(),Blocks.CHEST.defaultBlockState());
            ignitePaid(helper,player,a);ignitePaid(helper,player,b);
        }).thenIdle(4).thenExecute(()->{
            require(level.getBlockState(posA.north()).is(net.minecraft.tags.BlockTags.FIRE),"source carpet fire did not occur");
            require(level.getBlockState(posB.north()).is(net.minecraft.tags.BlockTags.FIRE),"source adjacent chest exception did not create fire");
            for(var host:List.of(a,b)){
                var s=host.liquidBurningBox().box.snapshot();
                require(s.fuel().amountMb()<10&&s.energy()>0,"source open mouth did not pay fuel");
            }
            System.out.println("B03_LIQUID_MOUTH blockedFuelConsumed=0 carpetFire=true chestFire=true actualOpenPaidFuel=true PASS");
        }).thenSucceed();
    }

    private static void ignitePaid(GameTestHelper helper,net.minecraft.world.entity.player.Player player,MachineBlockEntity host){
        var level=helper.getLevel();var pos=host.getBlockPos();var block=(MachineBlock)host.getBlockState().getBlock();
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.FLINT_AND_STEEL));
        block.useItemOn(player.getMainHandItem(),host.getBlockState(),level,pos,player,InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter(),Direction.NORTH,pos,false));
        require(player.getMainHandItem().getDamageValue()==1,"actual front ignition did not pay");
    }

    static MachineBlockEntity place(GameTestHelper h,String family,int id,BlockPos pos){
        var state=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/"+family+id)).get().defaultBlockState()
            .setValue(HorizontalDirectionalBlock.FACING,Direction.NORTH);
        h.getLevel().setBlockAndUpdate(pos,state);
        require(h.getLevel().getBlockEntity(pos) instanceof MachineBlockEntity,"missing registered host "+id);
        return (MachineBlockEntity)h.getLevel().getBlockEntity(pos);
    }
    private static void require(boolean condition,String message){if(!condition)throw new GameTestAssertException(message);}
}
