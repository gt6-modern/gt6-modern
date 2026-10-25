// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.machine.*;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Native adapters and real paid interactions. Supplied-input fixtures are not part acquisition evidence. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03SteamTurbineGameTests {
    static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    static void require(boolean value,String message) { if(!value)throw new GameTestAssertException(message); }
    static BlockState turbine(int id,Direction face) {
        return machine("energy_converter",id).setValue(BlockStateProperties.FACING,face);
    }
    static BlockState machine(String family,int id) {
        return Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/"+family+"/"+id)).get().defaultBlockState();
    }
    static ItemStack tool(String kind) {
        ItemStack stack=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_"+kind)));
        ToolItemStateAdapter.write(stack,new ToolItemState(1,MaterialId.gt6Modern("steel"),MaterialId.gt6Modern("steel"),100000,0,0,0,0,"default"));
        return stack;
    }
    static BlockHitResult hit(BlockPos pos,Direction face) {
        return new BlockHitResult(pos.getCenter().add(face.getStepX()*.5,face.getStepY()*.5,face.getStepZ()*.5),face,pos,false);
    }
    static ItemInteractionResult use(net.minecraft.server.level.ServerLevel level,BlockPos pos,Direction side,Player player,ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        return level.getBlockState(pos).useItemOn(stack,level,player,InteractionHand.MAIN_HAND,hit(pos,side));
    }
    static void tick(SteamTurbineBlockEntity host) {
        SteamTurbineBlockEntity.serverTick(host.getLevel(),host.getBlockPos(),host.getBlockState(),host);
    }
    static IFluidHandler input(net.minecraft.server.level.ServerLevel level,BlockPos pos,Direction side) {
        return level.getCapability(Capabilities.FluidHandler.BLOCK,pos,side);
    }
    static CatalogTransportBlockEntity placeAxle(net.minecraft.server.level.ServerLevel level,BlockPos turbinePos,Direction front,Player player) {
        var block=Gt6Blocks.catalogTransportBlocks().get(ResourceLocation.parse("gt6modern:transport/rotational_axle/24810")).get();
        var stack=new ItemStack(block);player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        require(((BlockItem)stack.getItem()).place(new BlockPlaceContext(player,InteractionHand.MAIN_HAND,stack,hit(turbinePos,front))).consumesAction(),"actual axle placement failed");
        require(stack.isEmpty(),"placed axle not paid");
        return (CatalogTransportBlockEntity)level.getBlockEntity(turbinePos.relative(front));
    }
    static void connect(net.minecraft.server.level.ServerLevel level,BlockPos axle,Direction side,Player player) {
        var wrench=tool("wrench");
        require(use(level,axle,side,player,wrench)==ItemInteractionResult.SUCCESS,"paid axle wrench failed "+side);
        require(ToolItemStateAdapter.read(wrench).orElseThrow().damage()==100,"axle wrench did not pay source100");
    }
    @GameTest(template=TEMPLATE,timeoutTicks=50,batch="b03_turbine")
    public void allFifteenUseRealBackSteamAndRejectSyntheticPackets(GameTestHelper helper) {
        var level=helper.getLevel();BlockPos pos=helper.absolutePos(new BlockPos(3,3,3));
        int[] ids={1512,1515,1518,1522,1525,1527,1528,1529,1530,1531,1535,1538,1540,1545,1548};
        int[] inputs={48,72,96,192,288,384,384,384,768,768,1152,1536,2304,3072,6144};
        for(int index=0;index<ids.length;index++) {
            level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos,turbine(ids[index],Direction.UP));
            var owner=(SteamTurbineBlockEntity)level.getBlockEntity(pos);
            for(Direction side:Direction.values()) {
                var fluid=input(level,pos,side);
                if(side==Direction.UP){require(fluid==null,"front has fluid capability");continue;}
                require(fluid!=null,"nonfront tank view missing");
                require(fluid.fill(new FluidStack(Gt6Fluids.STEAM.get(),inputs[index]),IFluidHandler.FluidAction.SIMULATE)==(side==Direction.DOWN?inputs[index]:0),"fill side mismatch");
                require(owner.state().steam()==0,"simulation changed tank");
                require(fluid.drain(Integer.MAX_VALUE,IFluidHandler.FluidAction.EXECUTE).isEmpty(),"drain was exposed");
            }
            var rear=input(level,pos,Direction.DOWN);
            require(rear.fill(new FluidStack(Fluids.WATER,100),IFluidHandler.FluidAction.EXECUTE)==0,"water became steam");
            var packet=level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,Direction.UP);
            require(packet!=null&&packet.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,16,1),false).acceptedPackets()==0,"synthetic RU input");
            require(packet.receive(new EnergyPacket(org.gt6modern.core.energy.EnergyTypeId.gt6Modern("steam"),48,1),false).acceptedPackets()==0,"synthetic steam packet input");
            require(rear.fill(new FluidStack(Gt6Fluids.STEAM.get(),inputs[index]),IFluidHandler.FluidAction.EXECUTE)==inputs[index],"actual steam not admitted");
            owner.setMachineOn(false);require(rear.fill(new FluidStack(Gt6Fluids.STEAM.get(),1),IFluidHandler.FluidAction.EXECUTE)==0,"stopped admission");
            tick(owner);require(owner.state().steam()==0&&owner.state().pending()==inputs[index]/2,"real first conversion");
            tick(owner);require(owner.state().pending()==0,"second conversion missing");
            require(owner.consumedSteam()==inputs[index],"double steam debit");
        }
        helper.succeed();
    }
    @GameTest(template=TEMPLATE,timeoutTicks=120,batch="b03_turbine")
    public void paidTurbinePlacementNaturallyTicksFiniteSteamThroughAxleToPump(GameTestHelper helper) {
        var level=helper.getLevel();BlockPos pos=helper.absolutePos(new BlockPos(4,3,4));
        var player=helper.makeMockPlayer(GameType.SURVIVAL);
        require(!player.isCreative()&&!player.isSpectator()&&player.mayBuild(),"placement actor must be survival");
        player.setPos(pos.getCenter().add(0,0,3));
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        BlockPos support=pos.east();level.setBlockAndUpdate(support,Blocks.STONE.defaultBlockState());
        var stack=new ItemStack(turbine(1512,Direction.NORTH).getBlock());
        player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        require(((BlockItem)stack.getItem()).place(new BlockPlaceContext(player,InteractionHand.MAIN_HAND,stack,
            hit(support,Direction.WEST))).consumesAction(),"actual turbine BlockItem placement failed");
        require(player.getMainHandItem().isEmpty(),"turbine BlockItem was not paid");
        require(level.getBlockEntity(pos) instanceof SteamTurbineBlockEntity,"placement did not create dedicated owner");
        var owner=(SteamTurbineBlockEntity)level.getBlockEntity(pos);
        require(owner.getBlockState().getValue(BlockStateProperties.FACING)==Direction.EAST,"placement lost clicked-face orientation");
        level.setBlockAndUpdate(support,Blocks.AIR.defaultBlockState());
        var axle=placeAxle(level,pos,Direction.EAST,player);
        require(axle.axleRuntime().connected(Direction.WEST),"placed axle did not connect turbine front");
        BlockPos pumpPos=pos.east(2);
        level.setBlockAndUpdate(pumpPos,machine("fluid_pump",16001).setValue(BlockStateProperties.FACING,Direction.EAST));
        var pump=(RotationalPumpBlockEntity)level.getBlockEntity(pumpPos);
        connect(level,axle.getBlockPos(),Direction.EAST,player);
        var rear=input(level,pos,Direction.WEST);
        require(rear!=null,"placed turbine rear capability missing");
        // Let the newly placed axle reach its first natural tick before fuel arrives.
        // No direct serverTick invocation or synthetic rotation: registered tickers drive this chain.
        long[] emitted={0};
        helper.startSequence().thenIdle(2).thenExecute(()->{
            require(owner.consumedSteam()==0&&owner.totalEmittedUnits()==0&&pump.state().storedRu()==0,"empty natural tick manufactured energy");
            require(rear.fill(new FluidStack(Gt6Fluids.STEAM.get(),192),IFluidHandler.FluidAction.EXECUTE)==192,"finite native steam fixture was not admitted");
        }).thenWaitUntil(()->{
            require(level.getBlockEntity(pos)==owner,"placed turbine owner changed");
            require(owner.consumedSteam()==192&&owner.state().steam()==0&&owner.state().pending()==0&&owner.state().storage()==0,"natural ticker has not exhausted finite steam");
            require(owner.totalEmittedUnits()>0&&owner.totalEmittedUnits()<=192,"natural ticker did not emit bounded RU");
            require(pump.state().storedRu()>0,"naturally ticked turbine/axle did not reach the real pump");
        }).thenExecute(()->emitted[0]=owner.totalEmittedUnits()).thenIdle(5).thenExecute(()->{
            require(owner.consumedSteam()==192&&owner.totalEmittedUnits()==emitted[0],"exhausted natural ticker produced free energy");
        }).thenSucceed();
    }
    @GameTest(template=TEMPLATE,timeoutTicks=60,batch="b03_turbine")
    public void actualPlacementAndPaidWrenchConnectOnlyFrontAcrossAllSixDirections(GameTestHelper helper) {
        var level=helper.getLevel();var player=GameTestPlayers.create(helper);player.setGameMode(GameType.SURVIVAL);
        BlockPos pos=helper.absolutePos(new BlockPos(4,4,4));player.setPos(pos.getCenter().add(3,3,3));
        for(Direction front:Direction.values()) {
            for(Direction side:Direction.values())level.setBlockAndUpdate(pos.relative(side),Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos,turbine(1512,front));
            var owner=(SteamTurbineBlockEntity)level.getBlockEntity(pos);
            for(Direction side:Direction.values()) {
                require(owner.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION,side)==(side==front),"idle producer side "+front+"/"+side);
                var axle=placeAxle(level,pos,side,player);
                require(axle.axleRuntime().connected(side.getOpposite())==(side==front),"placement accepted wrong turbine face");
                if(side!=front)level.setBlockAndUpdate(pos.relative(side),Blocks.AIR.defaultBlockState());
            }
            var axle=(CatalogTransportBlockEntity)level.getBlockEntity(pos.relative(front));
            BlockPos pumpPos=pos.relative(front,2);level.setBlockAndUpdate(pumpPos,machine("fluid_pump",16001).setValue(BlockStateProperties.FACING,front));
            connect(level,axle.getBlockPos(),front,player);
            var pump=(RotationalPumpBlockEntity)level.getBlockEntity(pumpPos);
            var rear=input(level,pos,front.getOpposite());require(rear!=null,"rear missing");
            require(rear.fill(new FluidStack(Gt6Fluids.STEAM.get(),192),IFluidHandler.FluidAction.EXECUTE)==192,"finite fixture admission");
            CatalogTransportBlockEntity.serverTick(level,axle.getBlockPos(),axle.getBlockState(),axle);tick(owner);
            CatalogTransportBlockEntity.serverTick(level,axle.getBlockPos(),axle.getBlockState(),axle);tick(owner);
            require(pump.state().storedRu()==32,"real finite turbine did not drive pump after axle spin-up "+front);
            require(owner.consumedSteam()==192&&owner.state().pending()==0,"finite source debit mismatch");
            int clockwise=axle.axleRuntime().rotation();
            require(use(level,pos,front.getOpposite(),player,tool("monkey_wrench")).consumesAction(),"reverse tool rejected");
            require(rear.fill(new FluidStack(Gt6Fluids.STEAM.get(),96),IFluidHandler.FluidAction.EXECUTE)==96,"reverse finite input");
            CatalogTransportBlockEntity.serverTick(level,axle.getBlockPos(),axle.getBlockState(),axle);tick(owner);
            require(axle.axleRuntime().rotation()==(clockwise==1?2:1)&&pump.state().storedRu()==48,"signed reverse did not reach real axle/pump");
            connect(level,axle.getBlockPos(),front.getOpposite(),player); // Same paid wrench callback disconnects.
            long beforeDisconnected=pump.state().storedRu();
            CatalogTransportBlockEntity.serverTick(level,axle.getBlockPos(),axle.getBlockState(),axle);tick(owner);
            require(pump.state().storedRu()==beforeDisconnected,"disconnected axle still transmitted pending energy");
            level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos,turbine(1512,front));
            require(rear.fill(new FluidStack(Gt6Fluids.STEAM.get(),48),IFluidHandler.FluidAction.EXECUTE)==0,"old turbine handler adopted replacement");
            require(((SteamTurbineBlockEntity)level.getBlockEntity(pos)).consumedSteam()==0,"replacement inherited free production");
            level.setBlockAndUpdate(pumpPos,Blocks.AIR.defaultBlockState());
        }
        helper.succeed();
    }
    @GameTest(template=TEMPLATE,timeoutTicks=50,batch="b03_turbine")
    public void protectedAndPaidCoveredTurbinesDenyAxleConnectionsWithoutChargingTools(GameTestHelper helper) {
        var level=helper.getLevel();BlockPos pos=helper.absolutePos(new BlockPos(3,3,3)),axlePos=pos.east();
        var denied=new HashSet<BlockPos>();
        var player=new Player(level,BlockPos.ZERO,0,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"turbine-permission")) {
            @Override public boolean isSpectator(){return false;} @Override public boolean isCreative(){return false;}
            @Override public boolean isLocalPlayer(){return true;}
            @Override public boolean mayUseItemAt(BlockPos p,Direction face,ItemStack stack){return !denied.contains(p);}
        };
        player.setPos(pos.getCenter().add(0,2,2));level.setBlockAndUpdate(pos,turbine(1512,Direction.EAST));
        denied.add(pos);var axle=placeAxle(level,pos,Direction.EAST,player);
        require(axle.axleRuntime().connections()==0,"placement connected protected producer");
        var wrench=tool("wrench");var before=wrench.copy();
        require(use(level,axlePos,Direction.WEST,player,wrench)==ItemInteractionResult.FAIL&&ItemStack.matches(before,wrench),"denied wrench charged or connected");
        denied.clear();
        var cover=new ItemStack(Gt6Items.SHUTTER_COVER.get());
        require(use(level,pos,Direction.EAST,player,cover).consumesAction()&&cover.isEmpty(),"shutter was not paid");
        player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        require(level.getBlockState(pos).useWithoutItem(level,player,hit(pos,Direction.EAST)).consumesAction(),"shutter toggle failed");
        var owner=(SteamTurbineBlockEntity)level.getBlockEntity(pos);
        require(!owner.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION,Direction.EAST),"blocking cover ignored");
        require(use(level,axlePos,Direction.WEST,player,wrench)==ItemInteractionResult.FAIL&&ItemStack.matches(before,wrench)&&axle.axleRuntime().connections()==0,"cover-blocked wrench mutated state");
        helper.succeed();
    }
    @GameTest(template=TEMPLATE,timeoutTicks=50,batch="b03_turbine")
    public void sourceToolsPayAndPreservePendingEnergyWhileReversingOrPlunging(GameTestHelper helper) {
        var level=helper.getLevel();BlockPos pos=helper.absolutePos(new BlockPos(3,3,3));level.setBlockAndUpdate(pos,turbine(1512,Direction.UP));
        var owner=(SteamTurbineBlockEntity)level.getBlockEntity(pos);
        var messages=new java.util.ArrayList<String>();
        var player=new Player(level,BlockPos.ZERO,0,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"turbine-feedback")) {
            @Override public boolean isSpectator(){return false;} @Override public boolean isCreative(){return false;}
            @Override public boolean isLocalPlayer(){return true;}
            @Override public void displayClientMessage(net.minecraft.network.chat.Component message,boolean actionBar) {
                require(!actionBar,"source feedback changed presentation channel");
                require(message.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents,"direction feedback is not translatable");
                messages.add(((net.minecraft.network.chat.contents.TranslatableContents)message.getContents()).getKey());
            }
        };
        require(!player.isCreative()&&!player.isSpectator()&&player.mayBuild(),"feedback fixture must be survival-capable");
        player.setPos(pos.getCenter().add(2,0,0));var rear=input(level,pos,Direction.DOWN);
        rear.fill(new FluidStack(Gt6Fluids.STEAM.get(),199),IFluidHandler.FluidAction.EXECUTE);tick(owner);
        var monkey=tool("monkey_wrench");require(use(level,pos,Direction.EAST,player,monkey).consumesAction(),"motor tool failed");
        require(ToolItemStateAdapter.read(monkey).orElseThrow().damage()==100,"motor tool work not10000");
        require(owner.state().reversed()&&owner.state().storage()==0&&owner.state().pending()==99&&owner.state().remainder()==199,"reversal cleared wrong source state");
        require(messages.equals(java.util.List.of("message.gt6modern.steam_turbine.counterclockwise")),"reversal feedback used wrong direction");
        rear.fill(new FluidStack(Gt6Fluids.STEAM.get(),201),IFluidHandler.FluidAction.EXECUTE);
        var plunger=tool("plunger");require(use(level,pos,Direction.EAST,player,plunger).consumesAction(),"plunger failed");
        require(owner.state().steam()==0&&owner.state().pending()==99,"plunger cleared deferred energy");
        require(ToolItemStateAdapter.read(plunger).orElseThrow().damage()==3,"plunger must pay ceil201/100");
        var beforeInspection=owner.state();var lens=tool("magnifying_glass");require(use(level,pos,Direction.EAST,player,lens).consumesAction(),"magnifier failed");
        require(ToolItemStateAdapter.read(lens).orElseThrow().damage()==1,"magnifier must pay one source work");
        require(owner.state().equals(beforeInspection),"magnifier changed machine state");
        require(messages.equals(java.util.List.of("message.gt6modern.steam_turbine.counterclockwise","message.gt6modern.steam_turbine.counterclockwise")),"magnifier feedback used wrong reverse direction");
        require(use(level,pos,Direction.EAST,player,monkey).consumesAction(),"second reversal failed");
        require(!owner.state().reversed()&&owner.state().pending()==99&&owner.state().remainder()==199,"second reversal changed paid state");
        require(ToolItemStateAdapter.read(monkey).orElseThrow().damage()==200,"second reversal was not paid");
        beforeInspection=owner.state();
        require(use(level,pos,Direction.EAST,player,lens).consumesAction()&&owner.state().equals(beforeInspection),"clockwise magnifier mutated state");
        require(ToolItemStateAdapter.read(lens).orElseThrow().damage()==2,"second magnifier inspection was not paid");
        require(messages.equals(java.util.List.of("message.gt6modern.steam_turbine.counterclockwise","message.gt6modern.steam_turbine.counterclockwise",
            "message.gt6modern.steam_turbine.clockwise","message.gt6modern.steam_turbine.clockwise")),"both source tools must report both directions");
        var wrench=tool("wrench");require(use(level,pos,Direction.NORTH,player,wrench).consumesAction(),"facing wrench failed");
        require(owner.getBlockState().getValue(BlockStateProperties.FACING)==Direction.NORTH,"six-facing wrench target lost");
        require(ToolItemStateAdapter.read(wrench).orElseThrow().damage()==100,"facing wrench fee");
        require(rear.fill(new FluidStack(Gt6Fluids.STEAM.get(),48),IFluidHandler.FluidAction.EXECUTE)==0,"cached old rear survived rotation");
        var frozen=owner.state();player.getAbilities().mayBuild=false;var failed=monkey.copy();
        require(use(level,pos,Direction.EAST,player,monkey)==ItemInteractionResult.FAIL&&ItemStack.matches(failed,monkey)&&frozen.equals(owner.state()),"unauthorized motor action mutated state");
        require(messages.size()==4,"denied action emitted success feedback");
        helper.succeed();
    }
    @GameTest(template=TEMPLATE,timeoutTicks=50,batch="b03_turbine")
    public void condensateFollowsSourceSideOrderAndDiscardsUnacceptedWater(GameTestHelper helper) {
        var level=helper.getLevel();BlockPos pos=helper.absolutePos(new BlockPos(4,3,4));level.setBlockAndUpdate(pos,turbine(1512,Direction.UP));
        // Four real existing tanks, no synthetic receiver. First sink accepts source-ordered condensate.
        for(Direction side:new Direction[]{Direction.NORTH,Direction.SOUTH,Direction.WEST,Direction.EAST})
            level.setBlockAndUpdate(pos.relative(side),machine("fluid_tank",32102));
        var owner=(SteamTurbineBlockEntity)level.getBlockEntity(pos);var rear=input(level,pos,Direction.DOWN);
        rear.fill(new FluidStack(Gt6Fluids.STEAM.get(),199),IFluidHandler.FluidAction.EXECUTE);tick(owner);
        require(input(level,pos.north(),Direction.SOUTH).getFluidInTank(0).isEmpty(),"199 used global160 ratio");
        var saved=owner.saveWithoutMetadata(level.registryAccess());level.removeBlockEntity(pos);
        var fresh=new SteamTurbineBlockEntity(pos,level.getBlockState(pos));fresh.loadWithComponents(saved,level.registryAccess());level.setBlockEntity(fresh);
        require(fresh.state().remainder()==199&&fresh.state().pending()==99,"real reload lost independent source fields");
        require(rear.fill(new FluidStack(Gt6Fluids.STEAM.get(),1),IFluidHandler.FluidAction.EXECUTE)==0,"stale replaced owner filled");
        rear=input(level,pos,Direction.DOWN);rear.fill(new FluidStack(Gt6Fluids.STEAM.get(),201),IFluidHandler.FluidAction.EXECUTE);tick(fresh);tick(fresh);
        require(input(level,pos.north(),Direction.SOUTH).getFluidInTank(0).getAmount()==2,"first source sink did not receive2");
        for(Direction side:new Direction[]{Direction.SOUTH,Direction.WEST,Direction.EAST})require(input(level,pos.relative(side),side.getOpposite()).getFluidInTank(0).isEmpty(),"later sink stole ordered output");
        for(Direction side:new Direction[]{Direction.NORTH,Direction.SOUTH,Direction.WEST,Direction.EAST})level.setBlockAndUpdate(pos.relative(side),Blocks.STONE.defaultBlockState());
        tick(fresh);rear.fill(new FluidStack(Gt6Fluids.STEAM.get(),200),IFluidHandler.FluidAction.EXECUTE);tick(fresh);
        require(fresh.state().remainder()==0,"rejected condensate not discarded");
        level.setBlockAndUpdate(pos.north(),machine("fluid_tank",32102));tick(fresh);tick(fresh);
        require(input(level,pos.north(),Direction.SOUTH).getFluidInTank(0).isEmpty(),"discarded water replayed later");
        helper.succeed();
    }
    @GameTest(template=TEMPLATE,timeoutTicks=80,batch="b03_turbine")
    public void paidCoverSurvivesOldOuterFactoryReloadAndDropsExactlyOnce(GameTestHelper helper) {
        var level=helper.getLevel();BlockPos pos=helper.absolutePos(new BlockPos(3,3,3));level.setBlockAndUpdate(pos,turbine(1512,Direction.UP));
        var player=GameTestPlayers.create(helper);player.setGameMode(GameType.SURVIVAL);player.setPos(pos.getCenter().add(2,0,0));
        var item=Gt6Items.REDSTONE_EMITTER_COVER.get();var paid=new ItemStack(item);
        require(use(level,pos,Direction.EAST,player,paid).consumesAction()&&paid.isEmpty(),"real cover payment missing");
        var old=(SteamTurbineBlockEntity)level.getBlockEntity(pos);var covers=old.attachments().savePersistent();
        var data=old.saveWithFullMetadata(level.registryAccess());data.putString("id","gt6modern:machine_energy_converter");
        var saved=(SteamTurbineBlockEntity)net.minecraft.world.level.block.entity.BlockEntity.loadStatic(pos,old.getBlockState(),data,level.registryAccess());
        require(saved!=null&&saved.attachments().savePersistent().equals(covers),"old outer factory lost paid cover");
        level.removeBlockEntity(pos);level.setBlockEntity(saved);
        var cached=input(level,pos,Direction.DOWN);require(cached!=null,"migrated dedicated capability missing");
        helper.startSequence().thenWaitUntil(()->require(level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(pos)),"waiting entity tracking"))
            .thenExecute(()->{
                level.destroyBlock(pos,true);
                require(cached.fill(new FluidStack(Gt6Fluids.STEAM.get(),48),IFluidHandler.FluidAction.EXECUTE)==0,"removed capability reactivated");
                var drops=level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(pos).inflate(2));
                require(drops.stream().filter(d->d.getItem().is(item)).mapToInt(d->d.getItem().getCount()).sum()==1,"paid cover not exactly one drop");
                level.destroyBlock(pos,true);
                require(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(pos).inflate(2)).stream().filter(d->d.getItem().is(item)).mapToInt(d->d.getItem().getCount()).sum()==1,"repeated removal replayed cover");
            }).thenSucceed();
    }
    @GameTest(template=TEMPLATE,timeoutTicks=100,batch="b03_turbine")
    public void finiteCoalWaterBoilerTurbineAxlePhysicallyPumpsWater(GameTestHelper helper) {
        var level=helper.getLevel();BlockPos boxPos=helper.absolutePos(new BlockPos(3,1,3)),boilerPos=boxPos.above(),pos=boilerPos.above();
        level.setBlockAndUpdate(boxPos,machine("burning_box_generator",1102));level.setBlockAndUpdate(boilerPos,machine("boiler_tank",1202));
        level.setBlockAndUpdate(pos,turbine(1512,Direction.UP));
        var player=helper.makeMockPlayer(GameType.SURVIVAL);player.setPos(pos.getCenter().add(3,0,0));
        require(!player.isCreative()&&!player.isSpectator()&&player.mayBuild(),"finite fuel fixture must use a paying survival player");
        var axle=placeAxle(level,pos,Direction.UP,player);BlockPos pumpPos=pos.above(2),waterPos=pumpPos.above();
        level.setBlockAndUpdate(pumpPos,machine("fluid_pump",16001).setValue(BlockStateProperties.FACING,Direction.UP));connect(level,axle.getBlockPos(),Direction.UP,player);
        for(Direction side:new Direction[]{Direction.NORTH,Direction.SOUTH,Direction.WEST,Direction.EAST})level.setBlockAndUpdate(waterPos.relative(side),Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(waterPos,Blocks.WATER.defaultBlockState());
        var box=(MachineBlockEntity)level.getBlockEntity(boxPos);var boiler=(MachineBlockEntity)level.getBlockEntity(boilerPos);
        var owner=(SteamTurbineBlockEntity)level.getBlockEntity(pos);var pump=(RotationalPumpBlockEntity)level.getBlockEntity(pumpPos);
        var coal=new ItemStack(Items.COAL,16);require(use(level,boxPos,Direction.NORTH,player,coal).consumesAction()&&player.getMainHandItem().isEmpty(),"finite coal not consumed");
        require(box.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_machine").getCompound("survival_steam").getInt("fuel_count")==16,"finite coal not credited to actual box");
        for(int bucket=0;bucket<4;bucket++) {
            use(level,boilerPos,Direction.NORTH,player,new ItemStack(Items.WATER_BUCKET));require(player.getMainHandItem().is(Items.BUCKET),"water bucket payment failed");
        }
        for(int i=0;i<20;i++){MachineBlockEntity.serverTick(level,boxPos,box.getBlockState(),box);MachineBlockEntity.serverTick(level,boilerPos,boiler.getBlockState(),boiler);tick(owner);}
        require(owner.consumedSteam()==0&&pump.state().storedRu()==0,"unlit free energy");
        use(level,boxPos,Direction.NORTH,player,new ItemStack(Items.FLINT_AND_STEEL));
        boolean sawSteam=false,sawWork=false,paused=false;
        // Accelerated production ticker cycles, matching existing SurvivalSteamGameTests.
        // HU/steam/RU are never injected; every cycle uses the real finite upstream machine owners.
        for(int cycle=0;cycle<20000;cycle++) {
            MachineBlockEntity.serverTick(level,boxPos,box.getBlockState(),box);
            MachineBlockEntity.serverTick(level,boilerPos,boiler.getBlockState(),boiler);
            if(!paused&&owner.consumedSteam()>1000){
                owner.setMachineOn(false);long before=owner.consumedSteam();
                for(int x=0;x<8;x++){MachineBlockEntity.serverTick(level,boilerPos,boiler.getBlockState(),boiler);tick(owner);}
                long stable=owner.consumedSteam();tick(owner);require(owner.consumedSteam()==stable&&stable>=before,"stopped admission did not settle");
                owner.setMachineOn(true);paused=true;
            }
            CatalogTransportBlockEntity.serverTick(level,axle.getBlockPos(),axle.getBlockState(),axle);tick(owner);
            RotationalPumpBlockEntity.serverTick(level,pumpPos,pump.getBlockState(),pump);
            sawSteam|=owner.consumedSteam()>0;sawWork|=pump.state().storedRu()>0;
            if(level.getFluidState(waterPos).isEmpty()&&pump.fluidHandler(Direction.EAST).getFluidInTank(0).getAmount()==1000)break;
        }
        var boilerState=boiler.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_machine").getCompound("survival_steam");
        require(sawSteam&&sawWork&&paused,"finite chain never ran or stop boundary not exercised");
        require(level.getFluidState(waterPos).isEmpty()&&pump.fluidHandler(Direction.EAST).getFluidInTank(0).getAmount()==1000,"actual pump did not remove source water");
        require(boilerState.getInt("water")<4000&&owner.consumedSteam()>8192,"water/steam not debited");
        long emitted=owner.totalEmittedUnits();require(emitted>=8192,"accepted mechanical work missing");
        // Remove the finite upstream provider and allow only previously paid tank/pending energy to finish.
        level.setBlockAndUpdate(boilerPos,Blocks.AIR.defaultBlockState());
        for(int i=0;i<32;i++){CatalogTransportBlockEntity.serverTick(level,axle.getBlockPos(),axle.getBlockState(),axle);tick(owner);}
        long finite=owner.totalEmittedUnits(),consumed=owner.consumedSteam();
        for(int i=0;i<32;i++)tick(owner);
        require(owner.totalEmittedUnits()==finite&&owner.consumedSteam()==consumed&&owner.state().pending()==0&&owner.state().storage()==0,"starved turbine invented continuing energy");
        helper.succeed();
    }
}
