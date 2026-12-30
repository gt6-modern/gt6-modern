// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;

/** Actual paid physical boundary controls for the bounded Rotation Engine runtime product. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03RotationEngineBoundaryGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String ROOT="gt6modern_energy_converter";
    private record Reading(long units,int sign) {}

    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void rotationEngineActualSingleReceiverStoppedResumeAndCachedSide(GameTestHelper h) {
        var actor=B04FilterTestSupport.player(h,at(h,3,1,3));
        var pos=at(h,3,3,4);EnergyConverterBlockEntity host;MachineBlockEntity front,control;
        try {
            supplied(actor);
            host=engine(h,actor,pos);
            front=crusher(h,actor,pos.east(),Direction.EAST);
            control=crusher(h,actor,at(h,1,3,1),Direction.EAST);
        } finally {B04FilterTestSupport.closePlayer(actor);}
        check(h.getLevel().getBlockState(pos.west()).isAir(),"real absent BACK receiver");
        Gt6EnergyHandler[] cached={null};
        long[] paidTick={0};
        h.startSequence().thenIdle(25).thenExecute(()->{
            direct(h,control,Direction.WEST,16,0,0);
            direct(h,control,Direction.WEST,-16,16,1);
            cached[0]=port(h,pos,Direction.NORTH);
            check(cached[0]!=null&&host.storageEnergy()==0,"real lateral cached port");
            // Explicit live world-facing state transition solely to test cached
            // capability revalidation; not a player rotation or energy fixture.
            h.getLevel().setBlockAndUpdate(pos,host.getBlockState().setValue(BlockStateProperties.FACING,Direction.NORTH));
            check(h.getLevel().getBlockEntity(pos)==host,"same physical host with changed live facing");
            check(cached[0].receive(ru(32),true).acceptedPackets()==0&&cached[0].receive(ru(-32),false).acceptedPackets()==0
                &&host.storageEnergy()==0,"cached newly axial input rejects real/simulated offer and debit");
            var axial=port(h,pos,Direction.NORTH);
            check(axial==null||axial.receive(ru(32),false).acceptedPackets()==0,"actual current axial port rejected");
            h.getLevel().setBlockAndUpdate(pos,host.getBlockState().setValue(BlockStateProperties.FACING,Direction.EAST));
            check(h.getLevel().getBlockEntity(pos)==host,"same physical host restored facing");
            check(read(front).equals(new Reading(0,0)),"paired real single receiver initially empty");
            // One genuine payment before stop must still run its single waste pass.
            pay(h,host,Direction.NORTH,32);
            host.setMachineOn(false);
            check(cached[0].receive(ru(-32),true).acceptedPackets()==0&&cached[0].receive(ru(-32),false).acceptedPackets()==0
                &&host.storageEnergy()==32,"stopped port blocks new signed payments without erasing prior paid charge");
            paidTick[0]=h.getLevel().getGameTime();
        }).thenIdle(1).thenExecute(()->{
            var result=read(front);
            check(result.units()==16&&Math.abs(result.sign())==1&&host.storageEnergy()==0&&host.totalEmittedUnits()==16,
                "one real stopped conversion emits accepted Q, drains paid H once despite absent back");
            System.out.println("B03_ROTATION_BOUNDARY_STOPPED_ONE tick="+h.getLevel().getGameTime()+" paidTick="+paidTick[0]
                +" front="+result+" retained="+host.storageEnergy()+" emitted="+host.totalEmittedUnits());
        }).thenIdle(2).thenExecute(()->{
            check(read(control).equals(new Reading(32,-1)),"isolated independently paid control natural retention");
            check(host.storageEnergy()==0&&host.totalEmittedUnits()==16&&read(front).units()==16,
                "no repeated unpaid stopped emission");
            check(port(h,pos,Direction.NORTH).receive(ru(32),false).acceptedPackets()==0,"fresh stopped port rejects payment");
            host.setMachineOn(true);
            pay(h,host,Direction.NORTH,-32);
        }).thenIdle(1).thenExecute(()->{
            check(host.storageEnergy()==0&&host.totalEmittedUnits()==32&&read(front).units()==32,
                "actual negative RU resumes one receiver, does not derive KU sign from input or repeat lost back share");
        }).thenIdle(2).thenExecute(()->{
            check(host.storageEnergy()==0&&host.totalEmittedUnits()==32&&read(front).units()==32,
                "one receiver final no repeat");
            System.out.println("B03_ROTATION_BOUNDARY_SINGLE_RESUME_PASS front="+read(front)+" total="+host.totalEmittedUnits());
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void rotationEngineActualPaidReloadRestartsNaturalPhase(GameTestHelper h) {
        var actor=B04FilterTestSupport.player(h,at(h,3,1,3));var pos=at(h,3,3,4);
        EnergyConverterBlockEntity[] host={null};MachineBlockEntity front,back;
        try {
            supplied(actor);host[0]=engine(h,actor,pos);
            front=crusher(h,actor,pos.east(),Direction.EAST);back=crusher(h,actor,pos.west(),Direction.WEST);
        } finally {B04FilterTestSupport.closePlayer(actor);}
        h.startSequence().thenIdle(23).thenExecute(()->{
            check(read(front).equals(new Reading(0,0))&&read(back).equals(new Reading(0,0)),"fresh real paired receivers");
            pay(h,host[0],Direction.NORTH,32);
        }).thenIdle(1).thenExecute(()->{
            check(host[0].storageEnergy()==0&&host[0].totalEmittedUnits()==32
                &&read(front).equals(new Reading(16,1))&&read(back).equals(new Reading(16,-1)),
                "actual pre-reload established late-phase signs");
            pay(h,host[0],Direction.NORTH,-32);
            var saved=host[0].saveWithoutMetadata(h.getLevel().registryAccess());
            var data=saved.getCompound(ROOT);
            check(data.contains("storage",Tag.TAG_LONG)&&data.getLong("storage")==32
                &&data.contains("total_emitted",Tag.TAG_LONG)&&data.getLong("total_emitted")==32,
                "real paid saved storage and actual emitted counter");
            check(!data.contains("rotation_timer"),"local phase timer not persisted");
            var state=host[0].getBlockState();
            h.getLevel().removeBlockEntity(pos);
            var restored=new EnergyConverterBlockEntity(pos,state);
            restored.loadAdditional(saved,h.getLevel().registryAccess());
            h.getLevel().setBlockEntity(restored);host[0]=restored;
            check(h.getLevel().getBlockEntity(pos)==restored&&restored.storageEnergy()==32
                &&restored.totalEmittedUnits()==32,"same-world genuine paid reconstruction before natural pass");
        }).thenIdle(1).thenExecute(()->{
            check(host[0].storageEnergy()==0&&host[0].totalEmittedUnits()==64
                &&read(front).equals(new Reading(32,-1))&&read(back).equals(new Reading(32,1)),
                "new local phase actual signed reversal, paid buffer spent once after reconstruction");
            System.out.println("B03_ROTATION_BOUNDARY_RELOAD_PASS front="+read(front)+" back="+read(back)
                +" emitted="+host[0].totalEmittedUnits());
        }).thenIdle(2).thenExecute(()->{
            check(host[0].storageEnergy()==0&&host[0].totalEmittedUnits()==64
                &&read(front).units()==32&&read(back).units()==32,"no duplicate reload emission");
        }).thenSucceed();
    }

    private static void direct(GameTestHelper h,MachineBlockEntity receiver,Direction rear,long signed,long before,int sign) {
        var cap=port(h,receiver.getBlockPos(),rear);var start=read(receiver);
        check(cap!=null&&start.equals(new Reading(before,sign)),"independent real rear control start");
        var packet=new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH,signed,1);
        check(cap.receive(packet,true).acceptedPackets()==1&&read(receiver).equals(start),"real control simulation no debit");
        check(cap.receive(packet,false).acceptedPackets()==1&&read(receiver).equals(new Reading(before+Math.abs(signed),Long.signum(signed))),
            "real signed rear direct paid control");
    }
    private static void pay(GameTestHelper h,EnergyConverterBlockEntity host,Direction side,long signed) {
        var cap=port(h,host.getBlockPos(),side);long before=host.storageEnergy();
        check(cap!=null&&cap.receive(ru(signed),true).acceptedPackets()==1&&host.storageEnergy()==before,
            "real signed RU simulation no debit");
        check(cap.receive(ru(signed),false).acceptedPackets()==1&&host.storageEnergy()==before+Math.abs(signed),
            "real signed lateral RU paid");
    }
    private static Reading read(MachineBlockEntity m) {
        var b=m.basicProcessing().energyBuffer();return new Reading(b.storedUnits(),b.lastSign());
    }
    private static EnergyConverterBlockEntity engine(GameTestHelper h,ServerPlayer a,BlockPos p) {
        for(var side:Direction.values())empty(h,p.relative(side));
        place(h,a,p,machine("energy_converter",24817),Direction.EAST,Direction.EAST,true);
        var be=h.getLevel().getBlockEntity(p);
        check(be instanceof EnergyConverterBlockEntity,"actual supplied Bronze Rotation Engine");
        return (EnergyConverterBlockEntity)be;
    }
    private static MachineBlockEntity crusher(GameTestHelper h,ServerPlayer a,BlockPos p,Direction facing) {
        place(h,a,p,machine("basic_processing",20021),Direction.DOWN,facing,false);
        var be=h.getLevel().getBlockEntity(p);
        check(be instanceof MachineBlockEntity,"actual supplied Crusher");
        var host=(MachineBlockEntity)be;
        check(host.basicProcessing()!=null&&host.basicProcessing().config().acceptedEnergyType().equals(StarterEnergyTypes.KINETIC_PUSH)
            &&port(h,p,facing.getOpposite())!=null,"actual rear KU Crusher");
        return host;
    }
    private static void supplied(ServerPlayer a) {
        check(a.getClass()==ServerPlayer.class&&!a.isCreative()&&!a.isSpectator()&&a.connection!=null&&a.mayBuild(),
            "real noncreative survival actor");
    }
    private static void place(GameTestHelper h,ServerPlayer a,BlockPos pos,Block block,Direction supportSide,Direction facing,boolean converter) {
        empty(h,pos);var support=pos.relative(supportSide);empty(h,support);
        var item=new ItemStack(block.asItem());check(!item.isEmpty()&&item.getCount()==1,"real supplied registered item");
        h.getLevel().setBlockAndUpdate(support,Blocks.STONE.defaultBlockState());
        a.setPos(at(h,3,1,3).getCenter());a.setYRot(facing==Direction.EAST?90:-90);
        a.setItemInHand(InteractionHand.MAIN_HAND,item);
        var clicked=supportSide.getOpposite();var hit=new BlockHitResult(Vec3.atCenterOf(support).add(clicked.getStepX()*.5,
            clicked.getStepY()*.5,clicked.getStepZ()*.5),clicked,support,false);
        check(item.getItem() instanceof BlockItem&&((BlockItem)item.getItem()).place(new BlockPlaceContext(a,InteractionHand.MAIN_HAND,item,hit))
            .consumesAction()&&item.isEmpty()&&a.getMainHandItem().isEmpty(),"actual supplied physical placement1→0");
        empty(h,support);var installed=h.getLevel().getBlockState(pos);
        check(installed.getBlock()==block&&installed.getValue(converter?BlockStateProperties.FACING:BlockStateProperties.HORIZONTAL_FACING)==facing,
            "actual exact installed host facing");
    }
    private static Block machine(String family,int id) {
        var key=ResourceLocation.parse("gt6modern:machine/"+family+"/"+id);var b=BuiltInRegistries.BLOCK.get(key);
        check(BuiltInRegistries.BLOCK.getKey(b).equals(key),"registered actual "+key);return b;
    }
    private static void empty(GameTestHelper h,BlockPos p){check(h.getLevel().hasChunkAt(p),"loaded fixture");h.getLevel().setBlockAndUpdate(p,Blocks.AIR.defaultBlockState());}
    private static Gt6EnergyHandler port(GameTestHelper h,BlockPos p,Direction side) {return h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,p,side);}
    private static EnergyPacket ru(long signed){return new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,signed,1);}
    private static BlockPos at(GameTestHelper h,int x,int y,int z){return h.absolutePos(new BlockPos(x,y,z));}
    private static void check(boolean condition,String message){if(!condition)throw new GameTestAssertException(message);}
}
