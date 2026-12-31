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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;

/** Supplied absorber and direct physical receiver, no cable, acquisition or upstream claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03ElectricLaserAbsorberRuntimeGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER="B03_LASER_ABSORBER_CACHED_RUNTIME";
    private record Source(int id,int receiver,long input){long output(){return input/2;}}
    private record Host(BlockPos pos,EnergyConverterBlockEntity absorber){}
    private static final Source LV=new Source(10151,20351,32);

    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void laserAbsorberLvCachedStopResumeAndPhysicalReplacement(GameTestHelper h){
        var actor=B04FilterTestSupport.player(h,at(h,1,1,1));
        var level=h.getLevel();
        try{
            fixture(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()
                &&actor.connection!=null&&actor.mayBuild(),"ordinary connected survival actor");
            var calibration=receiver(h,actor,at(h,1,4,1),LV);
            var sink=receiver(h,actor,at(h,3,4,3),LV);
            var host=absorber(h,actor,at(h,3,3,3),LV,true);
            var absorber=host.absorber();
            var rear=new org.gt6modern.neoforge.energy.Gt6EnergyHandler[1];
            var replacement=new EnergyConverterBlockEntity[1];
            var legal=new EnergyPacket(StarterEnergyTypes.LIGHT,32,1);
            var subminimum=new EnergyPacket(StarterEnergyTypes.LIGHT,15,1);
            var eu=new EnergyPacket(StarterEnergyTypes.ELECTRICITY,16,1);
            long[] paidTick={0};
            h.startSequence().thenIdle(3).thenExecute(()->{
                fixture(units(calibration)==0&&units(sink)==0&&absorber.storageEnergy()==0&&absorber.totalEmittedUnits()==0,"cold paid source fixture");
                var direct=port(h,calibration.getBlockPos(),Direction.DOWN);
                var paired=port(h,sink.getBlockPos(),Direction.DOWN);
                fixture(direct!=null&&paired!=null&&direct.acceptsEnergyType(StarterEnergyTypes.ELECTRICITY)
                    &&paired.acceptsEnergyType(StarterEnergyTypes.ELECTRICITY),"actual separately calibrated Mixer port");
                fixture(direct.receive(eu,true).acceptedPackets()==1&&paired.receive(eu,true).acceptedPackets()==1
                    &&units(calibration)==0&&units(sink)==0,"independent real receiver simulation no debit");
                fixture(direct.receive(eu,false).acceptedPackets()==1&&units(calibration)==16
                    &&calibration.basicProcessing().energyBuffer().lastSign()==1,"independent real EU receiver credit");
            }).thenIdle(1).thenExecute(()->{
                fixture(units(calibration)==16&&units(sink)==0,"natural real control holds exact EU");
                rear[0]=port(h,host.pos(),Direction.DOWN);
                fixture(rear[0]!=null&&rear[0].acceptsEnergyType(StarterEnergyTypes.LIGHT),"actual cached legal rear");
                require(rear[0].receive(legal,true).acceptedPackets()==1&&absorber.storageEnergy()==0,"cached legal simulation no mutation");
                require(rear[0].receive(legal,false).acceptedPackets()==1&&absorber.storageEnergy()==32,"actual first LU payment");
                require(rear[0].receive(subminimum,true).acceptedPackets()==1&&absorber.storageEnergy()==32
                    &&rear[0].receive(subminimum,false).acceptedPackets()==1&&absorber.storageEnergy()==32,
                    "legal rear subminimum consumed without changing already paid buffer");
                absorber.setMachineOn(false);
                require(rear[0].receive(legal,true).acceptedPackets()==0&&rear[0].receive(legal,false).acceptedPackets()==0
                    &&rear[0].receive(subminimum,true).acceptedPackets()==0&&rear[0].receive(subminimum,false).acceptedPackets()==0
                    &&absorber.storageEnergy()==32&&units(sink)==0,"stopped cached rear rejects and preserves paid LU");
                System.out.println(MARKER+"_STOP paidLU=32 subminimumConsumedNoStorage=1 stoppedCachedRejected=4 retainedLU=32");
                paidTick[0]=level.getGameTime();
            }).thenIdle(1).thenExecute(()->{
                require(level.getGameTime()-paidTick[0]==1&&units(sink)==16&&absorber.totalEmittedUnits()==16&&absorber.storageEnergy()==0,
                    "existing stopped paid buffer natural conversion exactly once");
                absorber.setMachineOn(true);
                require(rear[0].receive(legal,true).acceptedPackets()==1&&absorber.storageEnergy()==0
                    &&rear[0].receive(legal,false).acceptedPackets()==1&&absorber.storageEnergy()==32,"same cached rear resumed and real payment");
                paidTick[0]=level.getGameTime();
            }).thenIdle(1).thenExecute(()->{
                require(level.getGameTime()-paidTick[0]==1&&units(sink)==32&&absorber.totalEmittedUnits()==32&&absorber.storageEnergy()==0,
                    "actual resumed payment emitted exactly once");
            }).thenIdle(1).thenExecute(()->{
                require(units(sink)==32&&absorber.totalEmittedUnits()==32&&absorber.storageEnergy()==0,"no repeat before physical replacement");
                // Test-controlled isolated empty host removal, then genuine same-id survival placement
                // against the real existing receiver support; never construct or seed a new BE.
                level.removeBlock(host.pos(),false);
                fixture(level.getBlockState(host.pos()).isAir()&&absorber.isRemoved(),"old actual drained host removed");
                place(h,actor,host.pos(),"laser_chain/"+LV.id(),host.pos().above(),Direction.DOWN);
                fixture(level.getBlockEntity(host.pos()) instanceof EnergyConverterBlockEntity,"actual replacement absorber BE");
                replacement[0]=(EnergyConverterBlockEntity)level.getBlockEntity(host.pos());
                fixture(replacement[0]!=absorber&&replacement[0].getBlockState().getValue(BlockStateProperties.FACING)==Direction.UP
                    &&((EnergyConverterBlock)replacement[0].getBlockState().getBlock()).entry().legacyId()==LV.id()
                    &&replacement[0].storageEnergy()==0&&replacement[0].totalEmittedUnits()==0,"new actual isolated empty same-id host");
                require(rear[0].receive(legal,true).acceptedPackets()==0&&rear[0].receive(legal,false).acceptedPackets()==0
                    &&rear[0].receive(subminimum,true).acceptedPackets()==0&&rear[0].receive(subminimum,false).acceptedPackets()==0
                    &&absorber.storageEnergy()==0&&replacement[0].storageEnergy()==0&&units(sink)==32,
                    "cached removed host must not accept or credit replacement");
                var fresh=port(h,host.pos(),Direction.DOWN);
                fixture(fresh!=null&&fresh.acceptsEnergyType(StarterEnergyTypes.LIGHT),"new actual rear handle");
                require(fresh.receive(legal,true).acceptedPackets()==1&&replacement[0].storageEnergy()==0
                    &&fresh.receive(legal,false).acceptedPackets()==1&&replacement[0].storageEnergy()==32,"actual new host legal paid charge");
                paidTick[0]=level.getGameTime();
            }).thenIdle(1).thenExecute(()->{
                require(level.getGameTime()-paidTick[0]==1&&units(sink)==48&&replacement[0].storageEnergy()==0
                    &&replacement[0].totalEmittedUnits()==16&&absorber.totalEmittedUnits()==32&&absorber.storageEnergy()==0,
                    "actual replacement paid-output once, no old host payout");
            }).thenIdle(1).thenExecute(()->{
                try{
                    require(units(sink)==48&&replacement[0].totalEmittedUnits()==16&&absorber.totalEmittedUnits()==32,
                        "no duplicate payment after replacement");
                    System.out.println(MARKER+"_SUMMARY id=10151 actualPaidLU=96 realReceiverEU=48 oldEmittedEU=32 newEmittedEU=16"
                        +" cachedStoppedAndRemovedRejected=true subminimumConsumedNoStorage=true retainedLU=0 repeat=0 result=PASS");
                }finally{B04FilterTestSupport.closePlayer(actor);}
            }).thenSucceed();
        }catch(RuntimeException failure){B04FilterTestSupport.closePlayer(actor);throw failure;}
    }
    private static Host absorber(GameTestHelper h,ServerPlayer actor,BlockPos pos,Source source,boolean receiverAbove){
        if(receiverAbove){
            fixture(h.getLevel().getBlockState(pos).is(Blocks.STONE),"remove only actual receiver placement support");
            h.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        }else{
            fixture(h.getLevel().getBlockState(pos.above()).isAir(),"clear absorber front support");
            h.getLevel().setBlockAndUpdate(pos.above(),Blocks.STONE.defaultBlockState());
        }
        place(h,actor,pos,"laser_chain/"+source.id(),pos.above(),Direction.DOWN);
        fixture(h.getLevel().getBlockEntity(pos) instanceof EnergyConverterBlockEntity,"actual absorber block entity "+source.id());
        var entity=(EnergyConverterBlockEntity)h.getLevel().getBlockEntity(pos);
        fixture(entity.getBlockState().getValue(BlockStateProperties.FACING)==Direction.UP
            &&((EnergyConverterBlock)entity.getBlockState().getBlock()).entry().legacyId()==source.id()
            &&entity.inputRecommended()==source.input()&&entity.storageCapacity()==source.input()*2,
            "physical exact absorber identity/front/rate "+source.id());
        return new Host(pos,entity);
    }
    private static MachineBlockEntity receiver(GameTestHelper h,ServerPlayer actor,BlockPos pos,Source s){
        fixture(h.getLevel().getBlockState(pos.below()).isAir(),"clear physical receiver support");
        h.getLevel().setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        place(h,actor,pos,"basic_processing/"+s.receiver(),pos.below(),Direction.UP);
        fixture(h.getLevel().getBlockEntity(pos) instanceof MachineBlockEntity,"actual Mixer receiver "+s.receiver());
        var host=(MachineBlockEntity)h.getLevel().getBlockEntity(pos);
        fixture(host.entry().legacyId()==s.receiver()&&host.basicProcessing()!=null,"exact real Mixer identity");
        var config=host.basicProcessing().config();var buffer=host.basicProcessing().energyBuffer();
        fixture(config.acceptedEnergyType().equals(StarterEnergyTypes.ELECTRICITY)
            &&config.recommendedInputUnits()==s.input()&&buffer.minimumPacketSize()==s.output()
            &&buffer.maximumPacketSize()==2*s.input(),"source voltage-matched direct receiver");
        return host;
    }
    private static void place(GameTestHelper h,ServerPlayer actor,BlockPos pos,String path,BlockPos support,Direction clicked){
        var key=ResourceLocation.parse("gt6modern:machine/"+path);var item=BuiltInRegistries.ITEM.get(key);
        fixture(item instanceof BlockItem&&BuiltInRegistries.ITEM.getKey(item).equals(key),"registered supplied physical item "+path);
        fixture(h.getLevel().getBlockState(pos).isAir(),"actual unobstructed placement "+path);
        var stack=new ItemStack(item);var block=(BlockItem)item;
        actor.setPos(pos.getCenter().add(0,0,2));actor.setYRot(0);actor.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var point=Vec3.atCenterOf(support).add(clicked.getStepX()*.5,clicked.getStepY()*.5,clicked.getStepZ()*.5);
        var hit=new BlockHitResult(point,clicked,support,false);
        fixture(block.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,stack,hit)).consumesAction()
            &&actor.getMainHandItem().isEmpty()&&h.getLevel().getBlockState(pos).is(block.getBlock()),"actual survival block placed and item paid "+path);
    }
    private static BlockPos at(GameTestHelper h,int x,int y,int z){return h.absolutePos(new BlockPos(x,y,z));}
    private static Gt6EnergyHandler port(GameTestHelper h,BlockPos pos,Direction side){
        return h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side);
    }
    private static long units(MachineBlockEntity host){return host.basicProcessing().energyBuffer().storedUnits();}
    private static void fixture(boolean value,String reason){
        if(!value){System.out.println(MARKER+"_FIXTURE_BLOCKED "+reason);throw new GameTestAssertException("FIXTURE_OR_COVERAGE_BLOCKED: "+reason);}
    }
    private static void require(boolean value,String reason){
        if(!value)throw new GameTestAssertException(MARKER+" "+reason);
    }
}
