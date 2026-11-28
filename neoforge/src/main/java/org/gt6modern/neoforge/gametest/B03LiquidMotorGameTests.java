// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.*;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.machine.LiquidMotorDefinition;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.machine.*;
import static org.gt6modern.neoforge.gametest.B03SteamTurbineGameTests.*;

/** Supplied motors/fuel; actual placement, transactions and registered world tickers. */
@GameTestHolder("gt6modern") @PrefixGameTestTemplate(false)
public final class B03LiquidMotorGameTests {
    static FluidStack fuel(int amount) { return new FluidStack(Gt6Fluids.source(FluidId.gt6Modern("diesel")).get(),amount); }
    static net.minecraft.world.level.block.state.BlockState motor(int id,Direction facing) {
        return machine("energy_converter",id).setValue(BlockStateProperties.FACING,facing);
    }
    static void tick(LiquidMotorBlockEntity host) { LiquidMotorBlockEntity.serverTick(host.getLevel(),host.getBlockPos(),host.getBlockState(),host); }

    @GameTest(template=TEMPLATE,timeoutTicks=120,batch="b03_liquid_motor")
    public void eightPaidMotorsNaturallyBurnFuelThroughAxlesIntoCompatiblePumps(GameTestHelper helper) {
        var level=helper.getLevel();var player=helper.makeMockPlayer(GameType.SURVIVAL);
        var owners=new java.util.ArrayList<LiquidMotorBlockEntity>();var pumps=new java.util.ArrayList<RotationalPumpBlockEntity>();
        int index=0;
        for(var definition:LiquidMotorDefinition.all()) {
            BlockPos pos=helper.absolutePos(new BlockPos(2,2+(index/4)*2,1+index%4));index++;player.setPos(pos.getCenter().add(0,0,2));
            level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos.east(),Blocks.STONE.defaultBlockState());
            var stack=new ItemStack(motor(definition.legacyId(),Direction.EAST).getBlock());player.setItemInHand(InteractionHand.MAIN_HAND,stack);
            require(((BlockItem)stack.getItem()).place(new BlockPlaceContext(player,InteractionHand.MAIN_HAND,stack,hit(pos.east(),Direction.WEST))).consumesAction()&&stack.isEmpty(),"motor placement must pay");
            var owner=(LiquidMotorBlockEntity)level.getBlockEntity(pos);owners.add(owner);
            level.setBlockAndUpdate(pos.east(),Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos.west(),Blocks.AIR.defaultBlockState());
            var axleBlock=org.gt6modern.neoforge.registration.Gt6Blocks.catalogTransportBlocks().get(net.minecraft.resources.ResourceLocation.parse("gt6modern:transport/rotational_axle/24830")).get();
            var axleItem=new ItemStack(axleBlock);player.setItemInHand(InteractionHand.MAIN_HAND,axleItem);
            require(((BlockItem)axleItem.getItem()).place(new BlockPlaceContext(player,InteractionHand.MAIN_HAND,axleItem,hit(pos,Direction.EAST))).consumesAction()&&axleItem.isEmpty(),"rated titanium axle placement must pay");
            var axle=(org.gt6modern.neoforge.transport.CatalogTransportBlockEntity)level.getBlockEntity(pos.east());
            require(axle.axleRuntime().connected(Direction.WEST),"axle missed producer");
            int pump=definition.rate()<=64?16001:definition.rate()<=256?16002:16003;
            level.setBlockAndUpdate(pos.east(2),Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(pos.east(2),machine("fluid_pump",pump).setValue(BlockStateProperties.FACING,Direction.EAST));
            pumps.add((RotationalPumpBlockEntity)level.getBlockEntity(pos.east(2)));connect(level,axle.getBlockPos(),Direction.EAST,player);
        }
        helper.startSequence().thenIdle(2).thenExecute(()->{
            for(int i=0;i<owners.size();i++) {
                var owner=owners.get(i);require(owner.state().energy()==0&&owner.state().input()==null&&pumps.get(i).state().storedRu()==0,"empty chain must start without inherited energy");
                require(input(level,owner.getBlockPos(),Direction.DOWN).fill(fuel(100),FluidAction.EXECUTE)==100,"real fuel input");
            }
        }).thenWaitUntil(()->{
            for(int i=0;i<owners.size();i++) {
                var owner=owners.get(i);require(owner.state().input()==null||owner.state().input().amountMb()<100,"no combustion");
                require(pumps.get(i).state().storedRu()>0,"real compatible pump not powered tier "+i);
            }
        }).thenSucceed();
    }
    @GameTest(template=TEMPLATE,timeoutTicks=60,batch="b03_liquid_motor")
    public void fluidTransactionsStopExhaustAndStaleCapabilitiesConserveActualFuel(GameTestHelper helper) {
        var level=helper.getLevel();var pos=helper.absolutePos(new BlockPos(3,3,3));
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos,motor(9147,Direction.NORTH));level.setBlockAndUpdate(pos.south(),Blocks.STONE.defaultBlockState());
        var owner=(LiquidMotorBlockEntity)level.getBlockEntity(pos);
        for(Direction side:Direction.values()) {
            var port=input(level,pos,side);require(port!=null,"six-sided fluid access");
            require(port.fill(fuel(100),FluidAction.SIMULATE)==100&&owner.state().input()==null,"simulation changed input");
        }
        var components=fuel(10);components.set(DataComponents.CUSTOM_NAME,Component.literal("distinct fuel"));
        require(input(level,pos,Direction.UP).fill(components,FluidAction.EXECUTE)==0,"component loss");
        try(var funnel=owner.openFluidFunnelTarget(Direction.UP)) {
            require(funnel.fill(fuel(100),false)==100,"funnel fill");
            require(input(level,pos,Direction.UP).fill(fuel(1),FluidAction.EXECUTE)==0,"concurrent transaction mutation");
            require(funnel.removeExactly(fuel(40)).getAmount()==40,"funnel partial rollback");
        }
        require(owner.state().input().amountMb()==60,"funnel conservation");
        try(var tap=owner.openFluidTapSource(Direction.UP)) {
            var drained=tap.drain(30,FluidAction.EXECUTE);require(drained.getAmount()==30,"tap input fallback");tap.restoreExactly(drained.copyWithAmount(20));
        }
        require(owner.state().input().amountMb()==50,"tap conservation");
        owner.setMachineOn(false);var port=input(level,pos,Direction.UP);
        require(port.fill(fuel(10),FluidAction.EXECUTE)==10,"stopped fill must remain allowed");tick(owner);
        require(owner.state().energy()==0&&owner.state().input().amountMb()==60,"stopped combustion");
        owner.setMachineOn(true);tick(owner);require(owner.state().energy()>0&&owner.state().output()!=null,"source burn/exhaust");
        var exhaust=input(level,pos,Direction.UP).drain(10000,FluidAction.SIMULATE);
        var typed=input(level,pos,Direction.UP).drain(exhaust,FluidAction.SIMULATE);
        require(!exhaust.isEmpty()&&FluidStack.isSameFluidSameComponents(typed,exhaust)&&typed.getAmount()==exhaust.getAmount(),"typed exhaust simulation");
        var before=owner.state();owner.setMachineOn(false);tick(owner);
        require(owner.state().energy()==before.energy()-16,"rejected buffered output still debited");
        try(var tap=owner.openFluidTapSource(Direction.UP)) {
            var output=tap.drain(10000,FluidAction.EXECUTE);require(!output.isEmpty()&&!output.is(fuel(1).getFluid()),"tap output priority");tap.restoreExactly(output);
        }
        level.setBlockAndUpdate(pos.south(),Blocks.AIR.defaultBlockState());tick(owner);require(owner.state().output()==null,"gas failed to vent");
        level.setBlockAndUpdate(pos,owner.getBlockState().setValue(BlockStateProperties.FACING,Direction.EAST));
        require(port.fill(fuel(1),FluidAction.EXECUTE)==0,"rotated retained handler mutated");
        var fresh=input(level,pos,Direction.UP);level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        require(fresh.fill(fuel(1),FluidAction.EXECUTE)==0,"removed retained handler mutated");helper.succeed();
    }
    @GameTest(template=TEMPLATE,timeoutTicks=60,batch="b03_liquid_motor")
    public void paidToolsSixFacingsAndCoverPolicyKeepMotorAuthority(GameTestHelper helper) {
        var level=helper.getLevel();var pos=helper.absolutePos(new BlockPos(3,3,3));
        var player=helper.makeMockPlayer(GameType.SURVIVAL);player.setPos(pos.getCenter().add(2,2,2));
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos,motor(9147,Direction.NORTH));var owner=(LiquidMotorBlockEntity)level.getBlockEntity(pos);
        for(Direction face:Direction.values()) {
            var wrench=tool("wrench");require(use(level,pos,face,player,wrench).consumesAction(),"paid wrench rotation");
            require(owner.getBlockState().getValue(BlockStateProperties.FACING)==face,"six-faced rotation");
            require(org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter.read(wrench).orElseThrow().damage()>0,"unpaid wrench");
            for(Direction side:Direction.values()) require(owner.emitsEnergyTo(org.gt6modern.core.energy.StarterEnergyTypes.KINETIC_ROTATION,side)==(side==face),"wrong RU face");
            var handler=owner.nativeEnergyHandler(face);require(handler!=null&&handler.receive(new org.gt6modern.core.energy.EnergyPacket(org.gt6modern.core.energy.StarterEnergyTypes.KINETIC_ROTATION,16,1),false).acceptedPackets()==0,"synthetic motor input");
        }
        require(input(level,pos,Direction.UP).fill(fuel(30),FluidAction.EXECUTE)==30,"tool fixture fuel");
        var glass=tool("magnifying_glass");require(use(level,pos,Direction.UP,player,glass).consumesAction(),"magnifier");
        var plunger=tool("plunger");require(use(level,pos,Direction.UP,player,plunger).consumesAction()&&owner.state().input()==null,"paid plunger input");
        require(input(level,pos,Direction.UP).fill(fuel(30),FluidAction.EXECUTE)==30,"second fuel");
        var cover=new ItemStack(org.gt6modern.neoforge.registration.Gt6Items.REDSTONE_EMITTER_COVER.get());
        require(use(level,pos,Direction.NORTH,player,cover).consumesAction()&&cover.isEmpty(),"paid cover");
        require(!owner.attachments().savePersistent().getList("sides",10).isEmpty(),"cover host omitted");
        var before=owner.state();player.setItemInHand(InteractionHand.MAIN_HAND,tool("plunger"));
        // A spectator cannot spend a tool or modify either tank through the actual block interaction.
        var spectator=GameTestPlayers.create(helper);spectator.setGameMode(GameType.SPECTATOR);
        var denied=tool("plunger");require(!use(level,pos,Direction.UP,spectator,denied).consumesAction()&&before.equals(owner.state()),"spectator mutated motor");
        spectator.setGameMode(GameType.SURVIVAL);
        require(spectator.gameMode.destroyBlock(pos),"actual motor destruction failed");
        require(level.getBlockEntity(pos)==null,"removed motor owner remained");
        helper.succeed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=50,batch="b03_liquid_motor")
    public void actualRearTankReceivesBurnedExhaustBeforeAnyGasVenting(GameTestHelper helper) {
        var level=helper.getLevel();var pos=helper.absolutePos(new BlockPos(3,3,3));
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos,motor(9147,Direction.NORTH));
        level.setBlockAndUpdate(pos.south(),Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos.south(),machine("fluid_tank",32102));
        var owner=(LiquidMotorBlockEntity)level.getBlockEntity(pos);
        require(input(level,pos,Direction.UP).fill(fuel(100),FluidAction.EXECUTE)==100,"rear fixture fuel");
        var target=input(level,pos.south(),Direction.NORTH);require(target!=null,"real rear tank absent");
        tick(owner);require(owner.state().output()==null,"accepted exhaust remained duplicated in source");
        var output=target.drain(10000,FluidAction.SIMULATE);
        require(!output.isEmpty()&&Gt6Fluids.idOf(output.getFluid()).orElseThrow().equals(FluidId.gt6Modern("carbon_dioxide")),"burned exhaust was vented before actual tank transfer");
        var recipe=org.gt6modern.core.fuel.StarterFuelMaps.ENGINE.entries().stream().filter(f->f.inputFluid()!=null&&f.inputFluid().fluidId().equals(FluidId.gt6Modern("diesel"))).findFirst().orElseThrow();
        long consumed=100-(owner.state().input()==null?0:owner.state().input().amountMb());
        require(output.getAmount()==consumed/recipe.inputFluid().amountMb()*recipe.fluidOutputs().getFirst().amountMb(),"rear exhaust mass mismatch");helper.succeed();
    }

}
