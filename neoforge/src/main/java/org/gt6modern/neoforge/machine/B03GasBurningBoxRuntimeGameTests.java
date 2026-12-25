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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Actual registered gas-host diagnostic; supplied real fuel and receiver fixtures, no injected state. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03GasBurningBoxRuntimeGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    record Source(int id,int rate,int efficiency) {}
    record Host(Source source,BlockPos pos,MachineBlockEntity box,MachineBlockEntity above,MachineBlockEntity wrong) {}
    private record Measurement(Host host,long coldHeat,long beforeTicks,int accepted,boolean validPayment,List<String> problems) {}

    @GameTest(template=TEMPLATE,timeoutTicks=180)
    public void gasBurningBoxFourHostsRequireActuallyPaidGasHeat(GameTestHelper helper) {
        var player=helper.makeMockPlayer(GameType.SURVIVAL);
        var sources=representativeSources();
        var hosts=new ArrayList<Host>();
        for(int i=0;i<sources.size();i++){
            var pos=helper.absolutePos(new BlockPos(1+4*(i%2),1,1+4*(i/2)));
            hosts.add(host(helper,sources.get(i),pos));
        }
        verifyPaidGasHosts(helper,player,hosts);
    }

    static List<Source> representativeSources(){
        return List.of(new Source(1602,24,7500),new Source(1604,32,7000),
            new Source(1652,96,7500),new Source(1659,1024,10000));
    }

    static void verifyPaidGasHosts(GameTestHelper helper,Player player,List<Host> hosts){
        var level=helper.getLevel();
        var methane=fluid("gt6modern:methane");
        var diesel=fluid("gt6modern:diesel");
        var observations=new ArrayList<Measurement>();
        var stoppedHeat=new java.util.HashMap<BlockPos,Long>();
        helper.startSequence().thenIdle(7).thenExecute(()->{
            for(var h:hosts){
                var s=h.source();
                var problems=new ArrayList<String>();
                long cold=heat(h.above()), wrong=heat(h.wrong());
                if(cold!=0) problems.add("UNPAID_COLD_HU="+cold);
                if(wrong!=0) problems.add("WRONG_RECEIVER_COLD_HU="+wrong);
                int ports=0;
                for(var side:Direction.values())
                    if(level.getCapability(Capabilities.FluidHandler.BLOCK,h.pos(),side)!=null)ports++;
                var tank=level.getCapability(Capabilities.FluidHandler.BLOCK,h.pos(),Direction.SOUTH);
                int accepted=0;
                boolean valid=false;
                if(tank==null){
                    problems.add("NO_WORLD_GAS_PORT");
                }else if(tank.getTanks()!=1){
                    problems.add("WRONG_TANK_COUNT="+tank.getTanks());
                }else{
                    int capacity=s.rate()*10;
                    if(tank.getTankCapacity(0)!=capacity)problems.add("WRONG_CAPACITY="+tank.getTankCapacity(0));
                    if(!tank.getFluidInTank(0).isEmpty())problems.add("NONEMPTY_INITIAL_TANK");
                    if(tank.fill(new FluidStack(diesel,1),FluidAction.EXECUTE)!=0
                        ||tank.fill(new FluidStack(Fluids.WATER,1),FluidAction.EXECUTE)!=0)
                        problems.add("NON_GAS_ACCEPTED");
                    var offered=new FluidStack(methane,capacity+1);
                    int simulated=tank.fill(offered,FluidAction.SIMULATE);
                    if(simulated!=capacity||!tank.getFluidInTank(0).isEmpty())problems.add("WRONG_GAS_SIMULATION="+simulated);
                    accepted=tank.fill(offered,FluidAction.EXECUTE);
                    valid=accepted==capacity&&tank.getFluidInTank(0).getAmount()==accepted
                        &&tank.getFluidInTank(0).getFluid()==methane;
                    if(!valid)problems.add("WRONG_GAS_PAYMENT="+accepted);
                    if(valid){
                        int wrongWear=ignite(h,player,Direction.EAST);
                        int frontWear=ignite(h,player,Direction.NORTH);
                        if(wrongWear!=0||frontWear!=1)problems.add("WRONG_IGNITION_PAYMENT="+wrongWear+"/"+frontWear);
                    }
                }
                observations.add(new Measurement(h,cold,h.box().observedServerTicks(),accepted,valid,problems));
                System.out.println("B03_GAS_COLD id="+s.id()+" actualHost="+h.box().getClass().getSimpleName()
                    +" coldTicks="+h.box().observedServerTicks()+" coldHU="+cold+" wrongHU="+wrong
                    +" fluidSides="+ports+" southPort="+(tank!=null)+" paidGasMb="+accepted+" problems="+problems);
            }
        }).thenIdle(16).thenExecute(()->{
            var failures=new ArrayList<String>();
            for(var m:observations){
                var h=m.host();var s=h.source();long elapsed=h.box().observedServerTicks()-m.beforeTicks();
                long delta=heat(h.above())-m.coldHeat(),wrong=heat(h.wrong());
                if(elapsed<10)m.problems().add("NO_NATURAL_TICKS");
                if(wrong!=0)m.problems().add("WRONG_RECEIVER_HU="+wrong);
                long paid=0,retained=-1,consumed=0;
                if(!m.validPayment()){
                    if(delta!=0)m.problems().add("UNPAID_FURTHER_HU="+delta);
                }else{
                    var tank=level.getCapability(Capabilities.FluidHandler.BLOCK,h.pos(),Direction.SOUTH);
                    if(tank==null||tank.getTanks()!=1)m.problems().add("PAID_TANK_DISAPPEARED");
                    else{
                        consumed=m.accepted()-tank.getFluidInTank(0).getAmount();
                        if(consumed>0&&consumed%5==0){
                            paid=consumed/5*(1536L*s.efficiency()/10000);
                        }else m.problems().add("NO_EXACT_BURN_PAYMENT="+consumed);
                        var data=h.box().saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_machine");
                        if(data.contains("liquid_burning_box"))
                            retained=data.getCompound("liquid_burning_box").getLong("energy");
                        else if(data.contains("gas_burning_box"))
                            retained=data.getCompound("gas_burning_box").getLong("energy");
                        if(retained<0||delta!=(elapsed-1)*s.rate()||delta+retained!=paid)m.problems().add("PAID_HEAT_CONSERVATION_UNPROVEN");
                    }
                }
                System.out.println("B03_GAS_AFTER id="+s.id()+" elapsed="+elapsed+" consumedGasMb="+consumed
                    +" paidHU="+paid+" upperDeltaHU="+delta+" retainedHU="+retained+" wrongHU="+wrong
                    +" problems="+m.problems());
                if(!m.problems().isEmpty())failures.add(s.id()+":"+m.problems());
            }
            require(failures.isEmpty(),"source paid Gas runtime gaps: "+failures);
            for(var m:observations){
                var h=m.host();var b=h.box();
                require(b.supportsMachineControl()&&b.liquidBurningBox().box.snapshot().burning(),"gas on/off missing");
                b.setMachineOn(false);
                var stopped=b.liquidBurningBox().box.snapshot();
                require(!stopped.burning()&&stopped.cooldown()==0,"gas off not immediate");
                var saved=b.saveWithoutMetadata(level.registryAccess());
                level.removeBlockEntity(h.pos());
                var restored=new MachineBlockEntity(h.pos(),b.getBlockState());
                restored.loadAdditional(saved,level.registryAccess());level.setBlockEntity(restored);
                require(restored.liquidBurningBox().box.snapshot().equals(stopped),"gas persisted state changed");
                restored.setMachineOn(true);
                require(!restored.liquidBurningBox().box.snapshot().burning(),"gas on self-ignited");
                stoppedHeat.put(h.pos(),heat(h.above()));
            }
        }).thenIdle(8).thenExecute(()->{
            for(var m:observations){
                var h=m.host();var restored=(MachineBlockEntity)level.getBlockEntity(h.pos());
                require(!restored.liquidBurningBox().box.snapshot().burning()&&heat(h.above())==stoppedHeat.get(h.pos()),"gas off emitted heat");
            }
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=120)
    public void gasDiagnosticPaidLiquidControl(GameTestHelper helper){
        var level=helper.getLevel();var player=helper.makeMockPlayer(GameType.SURVIVAL);
        var h=host(helper,new Source(1402,24,7500),helper.absolutePos(new BlockPos(1,1,1)));
        var methane=fluid("gt6modern:methane");var diesel=fluid("gt6modern:diesel");
        helper.startSequence().thenIdle(7).thenExecute(()->{
            require(h.box().liquidBurningBox()!=null&&heat(h.above())==0&&heat(h.wrong())==0,"liquid cold control failed");
            var tank=level.getCapability(Capabilities.FluidHandler.BLOCK,h.pos(),Direction.SOUTH);
            require(tank!=null&&tank.getTanks()==1&&tank.getTankCapacity(0)==240,"control liquid port missing");
            require(tank.fill(new FluidStack(methane,5),FluidAction.EXECUTE)==0,"control liquid accepted methane");
            require(tank.fill(new FluidStack(diesel,240),FluidAction.EXECUTE)==240,"control liquid fuel not paid");
            require(ignite(h,player,Direction.EAST)==0&&ignite(h,player,Direction.NORTH)==1,"control ignition payment");
        }).thenIdle(16).thenExecute(()->{
            var state=h.box().liquidBurningBox().box.snapshot();
            long consumed=240-state.fuel().amountMb(),upper=heat(h.above());
            require(consumed>0&&upper>0&&upper+state.energy()==consumed*320*75/100&&heat(h.wrong())==0,
                "control liquid actual paid energy conservation failed");
            System.out.println("B03_GAS_DIAGNOSTIC_LIQUID_CONTROL id=1402 coldHU=0 paidDieselMb="+consumed
                +" upperHU="+upper+" retainedHU="+state.energy()+" wrongHU=0 result=PASS");
        }).thenSucceed();
    }

    private static Host host(GameTestHelper helper,Source source,BlockPos pos){
        var box=place(helper,"burning_box_generator/",source.id(),pos);
        return hostWithBox(helper,source,pos,box);
    }
    static Host hostWithBox(GameTestHelper helper,Source source,BlockPos pos,MachineBlockEntity box){
        var level=helper.getLevel();
        level.setBlockAndUpdate(pos.north(),Blocks.AIR.defaultBlockState());
        var above=place(helper,"boiler_tank/",1202,pos.above());
        var wrong=place(helper,"boiler_tank/",1202,pos.east());
        require(above.survivalSteam()!=null&&wrong.survivalSteam()!=null,"actual boiler receiver missing");
        return new Host(source,pos,box,above,wrong);
    }
    private static MachineBlockEntity place(GameTestHelper h,String family,int id,BlockPos pos){
        var state=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/"+family+id)).get().defaultBlockState()
            .setValue(HorizontalDirectionalBlock.FACING,Direction.NORTH);
        h.getLevel().setBlockAndUpdate(pos,state);
        require(h.getLevel().getBlockEntity(pos) instanceof MachineBlockEntity,"missing registered host "+id);
        return (MachineBlockEntity)h.getLevel().getBlockEntity(pos);
    }
    private static Fluid fluid(String id){
        var result=BuiltInRegistries.FLUID.get(ResourceLocation.parse(id));
        require(result!=Fluids.EMPTY,"fixture fluid missing "+id);
        return result;
    }
    private static long heat(MachineBlockEntity host){return host.survivalSteam().boiler.snapshot().heat();}
    private static int ignite(Host h,Player player,Direction side){
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.FLINT_AND_STEEL));
        ((MachineBlock)h.box().getBlockState().getBlock()).useItemOn(player.getMainHandItem(),h.box().getBlockState(),
            player.level(),h.pos(),player,InteractionHand.MAIN_HAND,new BlockHitResult(h.pos().getCenter(),side,h.pos(),false));
        return player.getMainHandItem().getDamageValue();
    }
    private static void require(boolean condition,String message){if(!condition)throw new GameTestAssertException(message);}
}
