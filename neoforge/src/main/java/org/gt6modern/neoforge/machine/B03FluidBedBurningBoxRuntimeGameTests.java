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
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Actual fluidized-bed paid runtime; supplied registered fuel, molten calcite and boiler fixtures. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03FluidBedBurningBoxRuntimeGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    record Source(int id,int rate,int efficiency) {}
    record Host(Source source,BlockPos pos,MachineBlockEntity box,MachineBlockEntity above,MachineBlockEntity wrong) {}
    private record Measurement(Host host,long coldHeat,long ticks,int itemPaid,int fluidPaid,boolean payment,List<String> problems) {}

    @GameTest(template=TEMPLATE,timeoutTicks=180)
    public void fluidBedFourHostsRequireActualItemAndCalcitePayment(GameTestHelper helper){
        var player=helper.makeMockPlayer(GameType.SURVIVAL);
        var sources=representativeSources();
        var hosts=new ArrayList<Host>();
        for(int i=0;i<sources.size();i++){
            var pos=helper.absolutePos(new BlockPos(1+4*(i%2),1,1+4*(i/2)));
            hosts.add(host(helper,sources.get(i),pos));
        }
        verifyPaidFluidBedHosts(helper,player,hosts);
    }

    static List<Source> representativeSources(){
        return List.of(new Source(9002,96,7500),new Source(9004,128,7000),
            new Source(9052,384,7500),new Source(9059,4096,10000));
    }

    static void verifyPaidFluidBedHosts(GameTestHelper helper,Player player,List<Host> hosts){
        var level=helper.getLevel();
        var calcite=fluid("gt6modern:molten_calcite");
        var fuel=MaterialFormStacks.create(MaterialId.gt6Modern("charcoal"),"dust",1);
        require(!fuel.isEmpty(),"registered charcoal dust fixture absent");
        var observations=new ArrayList<Measurement>();
        helper.startSequence().thenIdle(7).thenExecute(()->{
            for(var h:hosts){
                var tank=level.getCapability(Capabilities.FluidHandler.BLOCK,h.pos(),Direction.SOUTH);
                var inv=level.getCapability(Capabilities.ItemHandler.BLOCK,h.pos(),Direction.SOUTH);
                require(tank!=null&&inv!=null,"missing paired ports "+h.source().id());
                require(level.getCapability(Capabilities.ItemHandler.BLOCK,h.pos(),Direction.NORTH)==null,"front exposes automated items");
                require(tank.getTankCapacity(0)==Math.max(648,h.source().rate()),"source tank capacity");
                require(inv.insertItem(0,fuel.copy(),false).isEmpty(),"fuel-only insert");
                require(ignite(h,player,Direction.NORTH)==1,"fuel-only ignition");
            }
        }).thenIdle(5).thenExecute(()->{
            for(var h:hosts){
                var tank=level.getCapability(Capabilities.FluidHandler.BLOCK,h.pos(),Direction.SOUTH);
                var inv=level.getCapability(Capabilities.ItemHandler.BLOCK,h.pos(),Direction.SOUTH);
                require(heat(h.above())==0&&tank.getFluidInTank(0).isEmpty()
                    &&ItemStack.matches(inv.getStackInSlot(0),fuel),"fuel-only paid or generated");
                player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                ((MachineBlock)h.box().getBlockState().getBlock()).useWithoutItem(h.box().getBlockState(),level,h.pos(),player,
                    new BlockHitResult(h.pos().getCenter(),Direction.NORTH,h.pos(),false));
                require(ItemStack.matches(player.getMainHandItem(),fuel)&&inv.getStackInSlot(0).isEmpty(),"fuel-only returned");
                require(tank.fill(new FluidStack(calcite,71),FluidAction.EXECUTE)==71,"partial input");
                require(ignite(h,player,Direction.NORTH)==1,"partial ignition");
            }
        }).thenIdle(5).thenExecute(()->{
            for(var h:hosts){
                var tank=level.getCapability(Capabilities.FluidHandler.BLOCK,h.pos(),Direction.SOUTH);
                var inv=level.getCapability(Capabilities.ItemHandler.BLOCK,h.pos(),Direction.SOUTH);
                require(heat(h.above())==0&&tank.getFluidInTank(0).getAmount()==71,"calcite-only consumed");
                require(inv.insertItem(0,fuel.copy(),false).isEmpty(),"fuel insert");
                require(ignite(h,player,Direction.NORTH)==1,"partial pair ignition");
            }
        }).thenIdle(5).thenExecute(()->{
            for(var h:hosts){
                var tank=level.getCapability(Capabilities.FluidHandler.BLOCK,h.pos(),Direction.SOUTH);
                var inv=level.getCapability(Capabilities.ItemHandler.BLOCK,h.pos(),Direction.SOUTH);
                require(heat(h.above())==0&&tank.getFluidInTank(0).getAmount()==71
                    &&ItemStack.matches(inv.getStackInSlot(0),fuel),"incomplete pair paid or generated");
                require(tank.fill(new FluidStack(calcite,1),FluidAction.EXECUTE)==1,"complete pair");
                level.setBlockAndUpdate(h.pos().north(),Blocks.STONE.defaultBlockState());
                require(ignite(h,player,Direction.NORTH)==1,"blocked mouth ignition");
            }
        }).thenIdle(5).thenExecute(()->{
            for(var h:hosts){
                var tank=level.getCapability(Capabilities.FluidHandler.BLOCK,h.pos(),Direction.SOUTH);
                var inv=level.getCapability(Capabilities.ItemHandler.BLOCK,h.pos(),Direction.SOUTH);
                require(heat(h.above())==0&&tank.getFluidInTank(0).getAmount()==72
                    &&ItemStack.matches(inv.getStackInSlot(0),fuel),"blocked mouth paid or generated");
                level.setBlockAndUpdate(h.pos().north(),Blocks.AIR.defaultBlockState());
                require(tank.drain(72,FluidAction.EXECUTE).getAmount()==72,"cold drain");
                player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                ((MachineBlock)h.box().getBlockState().getBlock()).useWithoutItem(h.box().getBlockState(),level,h.pos(),player,
                    new BlockHitResult(h.pos().getCenter(),Direction.NORTH,h.pos(),false));
                require(ItemStack.matches(player.getMainHandItem(),fuel)&&inv.getStackInSlot(0).isEmpty(),"cold front retrieve");
            }
        }).thenExecute(()->{
            for(var h:hosts){
                long cold=heat(h.above()),wrong=heat(h.wrong());
                var problems=new ArrayList<String>();
                if(cold!=0)problems.add("UNPAID_COLD_HU="+cold);
                if(wrong!=0)problems.add("WRONG_RECEIVER_COLD_HU="+wrong);
                int fluidSides=0,itemSides=0;
                for(var side:Direction.values()){
                    if(level.getCapability(Capabilities.FluidHandler.BLOCK,h.pos(),side)!=null)fluidSides++;
                    if(level.getCapability(Capabilities.ItemHandler.BLOCK,h.pos(),side)!=null)itemSides++;
                }
                var tank=level.getCapability(Capabilities.FluidHandler.BLOCK,h.pos(),Direction.SOUTH);
                var items=level.getCapability(Capabilities.ItemHandler.BLOCK,h.pos(),Direction.SOUTH);
                if(tank==null)problems.add("NO_WORLD_CALCITE_PORT");
                if(items==null)problems.add("NO_WORLD_FUEL_ASH_PORT");
                int paidItem=0,paidFluid=0;boolean paid=false;
                if(tank!=null&&items!=null){
                    if(tank.getTanks()!=1||items.getSlots()!=2)problems.add("WRONG_TANK_OR_ITEM_SLOTS");
                    else{
                        if(!tank.getFluidInTank(0).isEmpty()||!items.getStackInSlot(0).isEmpty()||!items.getStackInSlot(1).isEmpty())
                            problems.add("NONEMPTY_INITIAL_STATE");
                        if(tank.fill(new FluidStack(Fluids.WATER,1),FluidAction.EXECUTE)!=0)
                            problems.add("WATER_ACCEPTED");
                        var invalid=new ItemStack(Items.COBBLESTONE);
                        if(items.insertItem(0,invalid.copy(),false).getCount()!=invalid.getCount())
                            problems.add("INVALID_FUEL_ACCEPTED");
                        int simulation=tank.fill(new FluidStack(calcite,72),FluidAction.SIMULATE);
                        var itemSimulation=items.insertItem(0,fuel.copy(),true);
                        if(simulation!=72||!itemSimulation.isEmpty()||!tank.getFluidInTank(0).isEmpty()
                            ||!items.getStackInSlot(0).isEmpty())problems.add("PAIR_SIMULATION_INVALID");
                        else{
                            paidFluid=tank.fill(new FluidStack(calcite,144),FluidAction.EXECUTE);
                            var stocked=fuel.copyWithCount(2);
                            paidItem=2-items.insertItem(0,stocked,false).getCount();
                            paid=paidFluid==144&&paidItem==2&&tank.getFluidInTank(0).getFluid()==calcite
                                &&tank.getFluidInTank(0).getAmount()==144&&ItemStack.matches(items.getStackInSlot(0),stocked);
                            if(!paid)problems.add("WRONG_ACTUAL_PAIR_PAYMENT");
                            else if(ignite(h,player,Direction.EAST)!=0||ignite(h,player,Direction.NORTH)!=1)
                                problems.add("WRONG_IGNITION_PAYMENT");
                        }
                    }
                }
                observations.add(new Measurement(h,cold,h.box().observedServerTicks(),paidItem,paidFluid,paid,problems));
                System.out.println("B03_FLUIDBED_COLD id="+h.source().id()+" coldTicks="+h.box().observedServerTicks()
                    +" coldHU="+cold+" wrongHU="+wrong+" worldFluidSides="+fluidSides+" worldItemSides="+itemSides
                    +" paidItem="+paidItem+" paidCalciteMb="+paidFluid+" problems="+problems);
            }
        }).thenIdle(16).thenExecute(()->{
            var failures=new ArrayList<String>();
            for(var m:observations){
                var h=m.host();long delta=heat(h.above())-m.coldHeat(),wrong=heat(h.wrong());
                long elapsed=h.box().observedServerTicks()-m.ticks();
                if(elapsed<10)m.problems().add("NO_NATURAL_TICKS");
                if(wrong!=0)m.problems().add("WRONG_RECEIVER_HU="+wrong);
                int consumedItem=0,consumedFluid=0;long paidHU=0,retained=-1;String ash="unobserved";
                if(!m.payment()){
                    if(delta!=0)m.problems().add("UNPAID_FURTHER_HU="+delta);
                }else{
                    var tank=level.getCapability(Capabilities.FluidHandler.BLOCK,h.pos(),Direction.SOUTH);
                    var items=level.getCapability(Capabilities.ItemHandler.BLOCK,h.pos(),Direction.SOUTH);
                    if(tank==null||items==null||tank.getTanks()!=1||items.getSlots()!=2)
                        m.problems().add("PAID_PORT_DISAPPEARED");
                    else{
                        consumedItem=m.itemPaid()-items.getStackInSlot(0).getCount();
                        consumedFluid=m.fluidPaid()-tank.getFluidInTank(0).getAmount();
                        ash=items.getStackInSlot(1).toString();
                        if(consumedItem==1&&consumedFluid==72)paidHU=120000L*h.source().efficiency()/10000;
                        else m.problems().add("NO_EXACT_PAIRED_CONSUMPTION");
                        var data=h.box().saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_machine");
                        var state=data.getCompound("fluid_bed");
                        if(state.contains("heat"))retained=state.getLong("heat");
                        var snapshot=h.box().fluidBedBurningBox().box.snapshot();
                        require(snapshot.pending()!=null&&snapshot.pending().count()==9
                            &&snapshot.pending().material().toString().equals("gt6modern:ashes")
                            &&snapshot.pending().form().equals("dust_div72"),"wrong pending ash");
                        require(tank.getFluidInTank(0).getAmount()==72&&ItemStack.matches(items.getStackInSlot(0),fuel),
                            "wrong retained paid-pair inventory");
                        require(tank.drain(1,FluidAction.EXECUTE).isEmpty(),"burning ordinary drain");
                        try(var tap=h.box().openFluidTapSource(Direction.SOUTH)){
                            require(tap!=null,"burning tap missing");
                            var drawn=tap.drain(1,FluidAction.EXECUTE);
                            require(drawn.getAmount()==1&&drawn.getFluid()==calcite,"burning tap denied");
                            tap.restoreExactly(drawn);
                        }
                        try(var funnel=h.box().openFluidFunnelTarget(Direction.SOUTH)){
                            require(funnel!=null,"burning funnel missing");
                            require(funnel.fill(new FluidStack(Fluids.WATER,1),false)==0,"funnel accepted water");
                            var extra=new FluidStack(calcite,1);
                            require(funnel.fill(extra,false)==1&&funnel.removeExactly(extra).getAmount()==1,"funnel rollback");
                        }
                        require(h.box().fluidBedBurningBox().box.snapshot().equals(snapshot),"tap/funnel rollback changed paid state");
                        if(retained<0||delta!=(elapsed-1)*h.source().rate()||delta+retained!=paidHU)m.problems().add("PAID_HEAT_CONSERVATION_UNPROVEN");
                    }
                }
                System.out.println("B03_FLUIDBED_AFTER id="+h.source().id()+" elapsed="+elapsed+" consumedItem="+consumedItem
                    +" consumedCalciteMb="+consumedFluid+" paidHU="+paidHU+" upperDeltaHU="+delta
                    +" retainedHU="+retained+" ashSlot="+ash+" wrongHU="+wrong+" problems="+m.problems());
                if(!m.problems().isEmpty())failures.add(h.source().id()+":"+m.problems());
            }
            require(failures.isEmpty(),"source paid FluidBed runtime gaps: "+failures);
            for(var m:observations) {
                var h=m.host();var box=h.box();
                var spray=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_1998")));
                player.setItemInHand(InteractionHand.MAIN_HAND,spray);
                var block=(MachineBlock)box.getBlockState().getBlock();
                block.useItemOn(spray,box.getBlockState(),level,h.pos(),player,InteractionHand.MAIN_HAND,
                    new BlockHitResult(h.pos().getCenter(),Direction.EAST,h.pos(),false));
                require(ItemStack.matches(spray,player.getMainHandItem())&&box.fluidBedBurningBox().box.snapshot().burning(),"wrong side extinguisher");
                block.useItemOn(spray,box.getBlockState(),level,h.pos(),player,InteractionHand.MAIN_HAND,
                    new BlockHitResult(h.pos().getCenter(),Direction.NORTH,h.pos(),false));
                var before=box.fluidBedBurningBox().box.snapshot();
                require(!before.burning()&&!ItemStack.matches(spray,player.getMainHandItem()),"front paid extinguisher");
                var saved=box.saveWithoutMetadata(level.registryAccess());
                level.removeBlockEntity(h.pos());
                var restored=new MachineBlockEntity(h.pos(),box.getBlockState());
                restored.loadAdditional(saved,level.registryAccess());level.setBlockEntity(restored);
                require(restored.fluidBedBurningBox().box.snapshot().equals(before),"actual saved pair/ash/heat state changed");
            }
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=120)
    public void fluidBedTinyDustPaidAshRetrievedOnce(GameTestHelper helper) {
        var player=helper.makeMockPlayer(GameType.SURVIVAL);
        var h=host(helper,new Source(9059,4096,10000),helper.absolutePos(new BlockPos(1,1,1)));
        verifyTinyDustPaidAsh(helper,player,h);
    }

    static void verifyTinyDustPaidAsh(GameTestHelper helper,Player player,Host h){
        var level=helper.getLevel();
        var calcite=fluid("gt6modern:molten_calcite");
        var fuel=MaterialFormStacks.create(MaterialId.gt6Modern("charcoal"),"tiny_dust",1);
        var ash=MaterialFormStacks.create(MaterialId.gt6Modern("ashes"),"dust_div72",1);
        helper.startSequence().thenIdle(7).thenExecute(()->{
            var tank=level.getCapability(Capabilities.FluidHandler.BLOCK,h.pos(),Direction.SOUTH);
            var items=level.getCapability(Capabilities.ItemHandler.BLOCK,h.pos(),Direction.SOUTH);
            require(tank!=null&&items!=null&&heat(h.above())==0,"cold tiny pair");
            player.setItemInHand(InteractionHand.MAIN_HAND,fuel.copy());
            ((MachineBlock)h.box().getBlockState().getBlock()).useItemOn(player.getMainHandItem(),
                h.box().getBlockState(),level,h.pos(),player,InteractionHand.MAIN_HAND,
                new BlockHitResult(h.pos().getCenter(),Direction.NORTH,h.pos(),false));
            require(player.getMainHandItem().isEmpty()&&ItemStack.matches(items.getStackInSlot(0),fuel),"front actual fuel deposit");
            require(tank.fill(new FluidStack(calcite,8),FluidAction.EXECUTE)==8,"tiny calcite fill");
            require(ignite(h,player,Direction.NORTH)==1,"tiny ignition");
        }).thenIdle(8).thenExecute(()->{
            var snapshot=h.box().fluidBedBurningBox().box.snapshot();
            var items=level.getCapability(Capabilities.ItemHandler.BLOCK,h.pos(),Direction.SOUTH);
            require(!snapshot.burning()&&snapshot.pending()==null&&snapshot.fuel()==null&&snapshot.fluid()==null,"tiny state not paid");
            require(heat(h.above())==12288&&snapshot.heat()==1045&&heat(h.wrong())==0,"tiny heat conservation");
            require(ItemStack.matches(items.getStackInSlot(1),ash),"tiny exact ash");
            player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            var block=(MachineBlock)h.box().getBlockState().getBlock();
            var hit=new BlockHitResult(h.pos().getCenter(),Direction.NORTH,h.pos(),false);
            block.useWithoutItem(h.box().getBlockState(),level,h.pos(),player,hit);
            require(ItemStack.matches(player.getMainHandItem(),ash)&&items.getStackInSlot(1).isEmpty(),"front actual ash payout");
            player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            block.useWithoutItem(h.box().getBlockState(),level,h.pos(),player,hit);
            require(player.getMainHandItem().isEmpty()&&items.extractItem(1,1,false).isEmpty(),"duplicate ash");
            System.out.println("B03_FLUIDBED_TINY paid=1/8 heat=13333 upper=12288 retained=1045 ash=1 duplicate=0 PASS");
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=120)
    public void fluidBedActualPetroleumCokeAliasPaysSourceRow(GameTestHelper helper){
        var level=helper.getLevel();var player=helper.makeMockPlayer(GameType.SURVIVAL);
        var h=host(helper,new Source(9059,4096,10000),helper.absolutePos(new BlockPos(1,1,1)));
        var calcite=fluid("gt6modern:molten_calcite");
        var fuel=MaterialFormStacks.create(MaterialId.gt6Modern("petroleum_coke"),"small_dust",1);
        helper.startSequence().thenIdle(7).thenExecute(()->{
            var tank=level.getCapability(Capabilities.FluidHandler.BLOCK,h.pos(),Direction.SOUTH);
            var items=level.getCapability(Capabilities.ItemHandler.BLOCK,h.pos(),Direction.SOUTH);
            require(tank!=null&&items!=null&&heat(h.above())==0,"PetCoke cold port");
            for(String form:List.of("block_dust","dust","small_dust")){
                var physical=MaterialFormStacks.create(MaterialId.gt6Modern("petroleum_coke"),form,1);
                require(items.insertItem(0,physical,true).isEmpty(),"actual source alias rejected "+form);
            }
            require(items.getStackInSlot(0).isEmpty(),"alias simulation debited");
            require(items.insertItem(0,fuel,false).isEmpty()&&ItemStack.matches(items.getStackInSlot(0),fuel),"real PetCoke insert");
            require(tank.fill(new FluidStack(calcite,18),FluidAction.EXECUTE)==18,"PetCoke calcite");
            require(ignite(h,player,Direction.NORTH)==1,"PetCoke ignition paid");
        }).thenIdle(16).thenExecute(()->{
            var snapshot=h.box().fluidBedBurningBox().box.snapshot();
            require(snapshot.fuel()==null&&snapshot.fluid()==null,"PetCoke source pair not paid");
            require(snapshot.pending()!=null&&snapshot.pending().count()==1&&snapshot.pending().material().toString().equals("gt6modern:dark_ashes")
                &&snapshot.pending().form().equals("dust_div72"),"PetCoke wrong pending output");
            require(heat(h.above())>0&&heat(h.above())+snapshot.heat()==120000&&heat(h.wrong())==0,"PetCoke heat conservation");
            System.out.println("B03_FLUIDBED_PETCOKE actual=petroleum_coke source=pet_coke paid=1/18 heat=120000 upper="
                +heat(h.above())+" retained="+snapshot.heat()+" pending_dark_ash=1 PASS");
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=120)
    public void fluidBedDiagnosticPaidLiquidControl(GameTestHelper helper){
        var level=helper.getLevel();var player=helper.makeMockPlayer(GameType.SURVIVAL);
        var h=host(helper,new Source(1402,24,7500),helper.absolutePos(new BlockPos(1,1,1)));
        var diesel=fluid("gt6modern:diesel");
        helper.startSequence().thenIdle(7).thenExecute(()->{
            require(h.box().liquidBurningBox()!=null&&heat(h.above())==0&&heat(h.wrong())==0,"liquid cold control failed");
            var tank=level.getCapability(Capabilities.FluidHandler.BLOCK,h.pos(),Direction.SOUTH);
            require(tank!=null&&tank.getTanks()==1&&tank.getTankCapacity(0)==240,"control liquid port missing");
            require(tank.fill(new FluidStack(diesel,240),FluidAction.EXECUTE)==240,"control liquid fuel not paid");
            require(ignite(h,player,Direction.EAST)==0&&ignite(h,player,Direction.NORTH)==1,"control ignition payment");
        }).thenIdle(16).thenExecute(()->{
            var state=h.box().liquidBurningBox().box.snapshot();long consumed=240-state.fuel().amountMb(),upper=heat(h.above());
            require(consumed>0&&upper>0&&upper+state.energy()==consumed*320*75/100&&heat(h.wrong())==0,
                "control liquid actual paid energy conservation failed");
            System.out.println("B03_FLUIDBED_DIAGNOSTIC_LIQUID_CONTROL id=1402 coldHU=0 paidDieselMb="+consumed
                +" upperHU="+upper+" retainedHU="+state.energy()+" wrongHU=0 result=PASS");
        }).thenSucceed();
    }
    private static Host host(GameTestHelper helper,Source source,BlockPos pos){
        var box=place(helper,"burning_box_generator/",source.id(),pos);
        return hostFromPlacedBox(helper,source,pos,box);
    }
    static Host hostFromPlacedBox(GameTestHelper helper,Source source,BlockPos pos,MachineBlockEntity box){
        var level=helper.getLevel();
        level.setBlockAndUpdate(pos.north(),Blocks.AIR.defaultBlockState());
        var above=place(helper,"boiler_tank/",1202,pos.above());var wrong=place(helper,"boiler_tank/",1202,pos.east());
        require(above.survivalSteam()!=null&&wrong.survivalSteam()!=null,"actual boiler receiver missing");
        return new Host(source,pos,box,above,wrong);
    }
    private static MachineBlockEntity place(GameTestHelper h,String family,int id,BlockPos pos){
        var state=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/"+family+id)).get().defaultBlockState()
            .setValue(HorizontalDirectionalBlock.FACING,Direction.NORTH);h.getLevel().setBlockAndUpdate(pos,state);
        require(h.getLevel().getBlockEntity(pos) instanceof MachineBlockEntity,"missing registered host "+id);
        return (MachineBlockEntity)h.getLevel().getBlockEntity(pos);
    }
    private static Fluid fluid(String id){
        var result=BuiltInRegistries.FLUID.get(ResourceLocation.parse(id));
        require(result!=Fluids.EMPTY,"fixture fluid missing "+id);return result;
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
