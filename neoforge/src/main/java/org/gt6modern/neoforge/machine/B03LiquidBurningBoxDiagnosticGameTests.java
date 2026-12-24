// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Baseline only: actual registered liquid hosts and a working solid-fuel positive control. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03LiquidBurningBoxDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private record Source(int id,int rate,int efficiency) {}
    private record Host(Source source,BlockPos pos,MachineBlockEntity receiver,MachineBlockEntity wrongReceiver) {}
    private record Fill(IFluidHandler tank,int initial,int filled,int simulated,int water,int capacity,int ignitionWear) {}

    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void liquidBurningBoxFourSourceRuntimeBaseline(GameTestHelper helper) {
        var level=helper.getLevel();
        var worker=helper.makeMockPlayer(GameType.SURVIVAL);
        var diesel=BuiltInRegistries.FLUID.get(ResourceLocation.parse("gt6modern:diesel"));
        require(diesel!=Fluids.EMPTY,"missing reviewed liquid diesel fixture");
        var targets=List.of(new Source(1402,24,7500),new Source(1404,32,7000),
            new Source(1452,96,7500),new Source(1459,1024,10000));
        var hosts=new ArrayList<Host>();
        for(int i=0;i<targets.size();i++) {
            var pos=helper.absolutePos(new BlockPos(1+4*(i%2),1,1+4*(i/2)));
            place(helper,targets.get(i).id(),pos);
            var receiver=boiler(helper,pos.above());
            var wrongReceiver=boiler(helper,pos.east());
            hosts.add(new Host(targets.get(i),pos,receiver,wrongReceiver));
        }
        var control=helper.absolutePos(new BlockPos(3,1,3));
        place(helper,1102,control);
        var controlBox=(MachineBlockEntity)level.getBlockEntity(control);
        var controlReceiver=boiler(helper,control.above());
        var fills=new ArrayList<Fill>();
        helper.startSequence().thenIdle(5).thenExecute(()->{
            require(controlBox!=null&&controlBox.survivalSteam()!=null&&controlBox.survivalSteam().box!=null
                &&controlReceiver.survivalSteam().boiler.snapshot().heat()==0,"invalid paid solid control fixture");
            var ctl=(MachineBlock)controlBox.getBlockState().getBlock();
            var front=new BlockHitResult(control.getCenter(),Direction.NORTH,control,false);
            worker.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.COAL));
            ctl.useItemOn(worker.getMainHandItem(),controlBox.getBlockState(),level,control,worker,InteractionHand.MAIN_HAND,front);
            require(worker.getMainHandItem().isEmpty()&&controlBox.survivalSteam().box.snapshot().fuelCount()==1,
                "positive control did not consume actual coal");
            worker.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.FLINT_AND_STEEL));
            ctl.useItemOn(worker.getMainHandItem(),controlBox.getBlockState(),level,control,worker,InteractionHand.MAIN_HAND,front);
            require(controlBox.survivalSteam().box.snapshot().burning(),"positive control not ignited");
            for(var host:hosts) {
                var pos=host.pos();var state=level.getBlockState(pos);
                var be=level.getBlockEntity(pos);
                var tank=level.getCapability(Capabilities.FluidHandler.BLOCK,pos,Direction.SOUTH);
                String classes=state.getBlock().getClass().getSimpleName()+"/"+(be==null?"NONE":be.getClass().getSimpleName());
                if(tank==null) {
                    fills.add(new Fill(null,0,0,0,0,0,0));
                    System.out.println("B03_LIQUID_BASELINE id="+host.source().id()+" host="+classes
                        +" southFluid=ABSENT, no diesel payment attempted");
                    continue;
                }
                int initial=amount(tank),capacity=0;
                for(int i=0;i<tank.getTanks();i++)capacity+=tank.getTankCapacity(i);
                var water=new FluidStack(Fluids.WATER,1);
                int wrong=tank.fill(water,IFluidHandler.FluidAction.SIMULATE);
                var stack=new FluidStack(diesel,host.source().rate()*10);
                int simulated=tank.fill(stack,IFluidHandler.FluidAction.SIMULATE);
                require(amount(tank)==initial,"simulation debited liquid fixture");
                int filled=tank.fill(stack,IFluidHandler.FluidAction.EXECUTE);
                worker.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.FLINT_AND_STEEL));
                var actualFront=new BlockHitResult(pos.getCenter(),Direction.NORTH,pos,false);
                if(filled>0&&state.getBlock() instanceof MachineBlock block)
                    block.useItemOn(worker.getMainHandItem(),state,level,pos,worker,InteractionHand.MAIN_HAND,actualFront);
                int wear=worker.getMainHandItem().getDamageValue();
                fills.add(new Fill(tank,initial,filled,simulated,wrong,capacity,wear));
                System.out.println("B03_LIQUID_BASELINE id="+host.source().id()+" host="+classes+" tankCapacity="+capacity
                    +" simulated="+simulated+" paid="+filled+" waterAccepted="+wrong+" ignitionWear="+wear);
            }
        }).thenIdle(16).thenExecute(()->{
            long controlHeat=controlReceiver.survivalSteam().boiler.snapshot().heat();
            require(controlHeat>0&&controlBox.survivalSteam().box.snapshot().fuelCount()==0,
                "positive control did not actually burn and supply heat");
            System.out.println("B03_LIQUID_POSITIVE_CONTROL id=1102 coalPaid=1 hu="+controlHeat+" result=PASS");
            var missing=new ArrayList<Integer>();
            for(int i=0;i<hosts.size();i++) {
                var host=hosts.get(i);var fill=fills.get(i);
                long supplied=host.receiver().survivalSteam().boiler.snapshot().heat();
                long wrong=host.wrongReceiver().survivalSteam().boiler.snapshot().heat();
                int remaining=fill.tank()==null?0:amount(fill.tank());
                int consumed=fill.initial()+fill.filled()-remaining;
                boolean pass=fill.tank()!=null&&fill.simulated()==host.source().rate()*10
                    &&fill.capacity()==host.source().rate()*10&&fill.water()==0&&fill.filled()==fill.simulated()
                    &&fill.ignitionWear()>0&&consumed>0&&supplied>0&&wrong==0;
                if(!pass)missing.add(host.source().id());
                System.out.println("B03_LIQUID_RESULT id="+host.source().id()+" capPresent="+(fill.tank()!=null)
                    +" expectedRate="+host.source().rate()+" efficiency="+host.source().efficiency()
                    +" consumedMb="+consumed+" upperHU="+supplied+" wrongReceiverHU="+wrong
                    +" result="+(pass?"PASS":"MISSING_OR_NONFUNCTIONAL"));
            }
            require(missing.isEmpty(),"source liquid fuel runtime baseline missing: "+missing);
        }).thenSucceed();
    }

    private static void place(GameTestHelper helper,int id,BlockPos pos) {
        var level=helper.getLevel();
        var block=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/burning_box_generator/"+id)).get();
        level.setBlockAndUpdate(pos,block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING,Direction.NORTH));
        level.setBlockAndUpdate(pos.north(),Blocks.AIR.defaultBlockState());
    }
    private static MachineBlockEntity boiler(GameTestHelper helper,BlockPos pos) {
        var level=helper.getLevel();
        level.setBlockAndUpdate(pos,Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/boiler_tank/1202")).get().defaultBlockState());
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity,"missing real boiler receiver");
        var receiver=(MachineBlockEntity)level.getBlockEntity(pos);
        require(receiver.survivalSteam()!=null&&receiver.survivalSteam().boiler!=null,"receiver has no real boiler runtime");
        return receiver;
    }
    private static int amount(IFluidHandler tank) {
        int total=0;
        for(int i=0;i<tank.getTanks();i++)total+=tank.getFluidInTank(i).getAmount();
        return total;
    }
    private static void require(boolean condition,String message) {
        if(!condition)throw new GameTestAssertException(message);
    }
}
