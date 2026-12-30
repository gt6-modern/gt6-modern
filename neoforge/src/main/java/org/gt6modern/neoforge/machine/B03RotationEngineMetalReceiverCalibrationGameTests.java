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

/** Separate horizontal, physically paid metal receiver diagnostic; the historical vertical test is not rewritten. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03RotationEngineMetalReceiverCalibrationGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final int PULSES=48;
    private record Source(int id,long input,int crusher,long rated) {long output(){return input/2;}}
    private static final Source[] SOURCES={
        new Source(24817,32,20021,32),new Source(24777,32,20021,32),
        new Source(24787,32,20021,32),new Source(24797,32,20021,32),
        new Source(24827,128,20022,128),new Source(24837,512,20023,512),
        new Source(24847,2048,20024,2048),new Source(24857,8192,20024,2048)
    };
    private record Receiver(MachineBlockEntity host,Direction rear) {}
    private record Reading(long units,int sign) {}
    private record Control(Receiver receiver,int sign) {}
    private record Pair(EnergyConverterBlockEntity source,Receiver front,Receiver back,long placementTick) {}

    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24817HorizontalCrusherCalibration(GameTestHelper h){diagnose(h,SOURCES[0]);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24777HorizontalCrusherCalibration(GameTestHelper h){diagnose(h,SOURCES[1]);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24787HorizontalCrusherCalibration(GameTestHelper h){diagnose(h,SOURCES[2]);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24797HorizontalCrusherCalibration(GameTestHelper h){diagnose(h,SOURCES[3]);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24827HorizontalCrusherCalibration(GameTestHelper h){diagnose(h,SOURCES[4]);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24837HorizontalCrusherCalibration(GameTestHelper h){diagnose(h,SOURCES[5]);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24847HorizontalCrusherCalibration(GameTestHelper h){diagnose(h,SOURCES[6]);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24857HorizontalCrusherCalibration(GameTestHelper h){diagnose(h,SOURCES[7]);}

    private static void diagnose(GameTestHelper h,Source s) {
        var actor=B04FilterTestSupport.player(h,at(h,1,1,1));
        var controls=new ArrayList<Control>();
        Pair pair;
        try {
            fixture(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()
                &&actor.connection!=null&&actor.mayBuild(),"actual noncreative survival placement actor");
            // This existing structure reserves 7x7x7. Every physical machine,
            // support and adjacent fixture cell is inside relative 0..6.
            var controlCells=List.of(at(h,1,3,1),at(h,3,3,1),at(h,5,3,1),at(h,1,3,5));
            int n=0;
            for(var facing:List.of(Direction.EAST,Direction.WEST))
                for(int sign:new int[]{1,-1})
                    controls.add(new Control(receiver(h,actor,controlCells.get(n++),s,facing),sign));
            var pos=at(h,3,3,4);
            for(var side:Direction.values())empty(h,pos.relative(side));
            empty(h,pos);
            var block=machine("energy_converter",s.id());
            placePaid(h,actor,pos,block,Direction.EAST,Direction.EAST,true);
            fixture(block instanceof EnergyConverterBlock b&&b.entry().legacyId()==s.id()
                &&b.entry().legacyClass().equals("MultiTileEntityEngineRotation")
                &&h.getLevel().getBlockEntity(pos) instanceof EnergyConverterBlockEntity,"actual supplied Rotation Engine identity");
            var host=(EnergyConverterBlockEntity)h.getLevel().getBlockEntity(pos);
            fixture(host.inputRecommended()==s.input()&&host.storageCapacity()==2*s.input(),"actual source nominal rating/capacity");
            long placed=h.getLevel().getGameTime();
            // Outward Crusher facing leaves each actual rear port directed toward the source.
            var front=receiver(h,actor,pos.east(),s,Direction.EAST);
            var back=receiver(h,actor,pos.west(),s,Direction.WEST);
            for(var side:List.of(Direction.UP,Direction.DOWN,Direction.NORTH,Direction.SOUTH))
                fixture(h.getLevel().getBlockState(pos.relative(side)).isAir(),"no third physical receiver");
            fixture(front.rear()==Direction.WEST&&back.rear()==Direction.EAST
                &&front.host().getBlockPos().relative(front.rear()).equals(pos)
                &&back.host().getBlockPos().relative(back.rear()).equals(pos),"physical rear ports face exact source");
            pair=new Pair(host,front,back,placed);
        } finally {
            B04FilterTestSupport.closePlayer(actor);
        }
        boolean[] ready={true},phaseReadable={true};
        int[] paid={0},bipolar={0};
        long[] payTick={-1},beforeEmission={0},finalEmission={0};
        Reading[] priorFront={null},priorBack={null};
        var issues=new ArrayList<String>();
        var blocked=new ArrayList<String>();
        var phases=new ArrayList<Integer>();
        var ages=new ArrayList<Long>();
        var seq=h.startSequence().thenIdle(25).thenExecute(()->{
            try {
                for(var c:controls)direct(h,s,c);
            } catch(GameTestAssertException e) {ready[0]=false;blocked.add("independent direct KU calibration: "+e.getMessage());}
        }).thenIdle(2).thenExecute(()->{
            if(!ready[0])return;
            try {
                for(var c:controls) {
                    var observed=reading(c.receiver());
                    System.out.println("B03_ROTATION_METAL_DIRECT_NATURAL id="+s.id()+" pos="+c.receiver().host().getBlockPos()
                        +" rear="+c.receiver().rear()+" expectedSign="+c.sign()+" retained="+observed.units()+" sign="+observed.sign());
                    fixture(observed.equals(new Reading(s.output(),c.sign())),"independent natural signed KU retention");
                }
                for(var r:List.of(pair.front(),pair.back())) {
                    var before=reading(r);var cap=port(h,r.host().getBlockPos(),r.rear());
                    fixture(before.equals(new Reading(0,0))&&cap!=null,"independent paired Crusher starts empty");
                    var plus=cap.receive(ku(s.output()),true);var minus=cap.receive(ku(-s.output()),true);
                    fixture(plus.acceptedPackets()==1&&!plus.overcharged()&&minus.acceptedPackets()==1
                        &&!minus.overcharged()&&before.equals(reading(r)),"paired actual signed simulation no debit");
                }
                fixture(pair.source().storageEnergy()==0&&pair.source().totalEmittedUnits()==0,"paired source begins genuinely empty");
            } catch(GameTestAssertException e) {ready[0]=false;blocked.add("paired/retained KU calibration: "+e.getMessage());}
        });
        for(int i=0;i<PULSES;i++) {
            int index=i;
            seq.thenExecute(()->{
                if(!ready[0])return;
                var host=pair.source();long tick=h.getLevel().getGameTime();
                if(payTick[0]>=0&&tick-payTick[0]!=1)phaseReadable[0]=false;
                payTick[0]=tick;beforeEmission[0]=host.totalEmittedUnits();
                priorFront[0]=reading(pair.front());priorBack[0]=reading(pair.back());
                check(issues,host.storageEnergy()==0,"prior paid pulse should be completely drained "+index);
                // NORTH is lateral to the real horizontal EAST/WEST conversion axis.
                var cap=port(h,host.getBlockPos(),Direction.NORTH);
                var packet=ru(index%2==0?s.input():-s.input());
                long sim=cap==null?0:cap.receive(packet,true).acceptedPackets();
                long simulationStored=host.storageEnergy();
                long actual=cap==null?0:cap.receive(packet,false).acceptedPackets();
                long retained=host.storageEnergy();
                if(actual==1&&retained==s.input())paid[0]++;
                System.out.println("B03_ROTATION_METAL_SOURCE_PAYMENT id="+s.id()+" index="+index+" signedSize="+packet.signedSize()
                    +" simulated="+sim+" simulationStored="+simulationStored+" actual="+actual+" actualStored="+retained);
                check(issues,sim==1&&simulationStored==0&&actual==1&&retained==s.input(),"actual lateral RU payment "+index);
            }).thenIdle(1).thenExecute(()->{
                if(!ready[0])return;
                var host=pair.source();var front=reading(pair.front());var back=reading(pair.back());
                long sampleTick=h.getLevel().getGameTime();
                if(sampleTick-payTick[0]!=1)phaseReadable[0]=false;
                long sent=host.totalEmittedUnits()-beforeEmission[0],frontDelta=front.units()-priorFront[0].units(),
                    backDelta=back.units()-priorBack[0].units();
                boolean split=sent==s.input()&&frontDelta==s.output()&&backDelta==s.output()
                    &&(front.sign()==1||front.sign()==-1)&&front.sign()==-back.sign();
                if(split) {bipolar[0]++;phases.add(front.sign());ages.add(sampleTick-pair.placementTick());}
                System.out.println("B03_ROTATION_METAL_PULSE id="+s.id()+" index="+index+" payTick="+payTick[0]+" sampleTick="+sampleTick
                    +" localAge="+(sampleTick-pair.placementTick())+" sourceRetained="+host.storageEnergy()+" emitted="+sent
                    +" frontDelta="+frontDelta+" frontSign="+front.sign()+" backDelta="+backDelta+" backSign="+back.sign()+" bipolar="+split);
                check(issues,host.storageEnergy()==0,"one natural pass drains source "+index);
                check(issues,split,"calibrated actual dual signed receivers "+index);
            });
        }
        seq.thenIdle(2).thenExecute(()->{
            if(!ready[0])return;
            var host=pair.source();finalEmission[0]=host.totalEmittedUnits();
            long frontTotal=reading(pair.front()).units(),backTotal=reading(pair.back()).units();
            check(issues,paid[0]==PULSES&&host.storageEnergy()==0&&finalEmission[0]==PULSES*s.input()
                &&frontTotal==PULSES*s.output()&&backTotal==PULSES*s.output()
                &&frontTotal+backTotal==finalEmission[0],"complete paid actual per-receiver and source totals");
            if(!phaseReadable[0])blocked.add("not consecutive natural payment/sample cadence");
            else if(phases.size()==PULSES) {
                var turns=new ArrayList<Integer>();
                for(int i=1;i<phases.size();i++)if(!phases.get(i).equals(phases.get(i-1)))turns.add(i);
                boolean sixteen=turns.size()>=2;
                for(int i=1;i<turns.size();i++)sixteen&=turns.get(i)-turns.get(i-1)==16;
                boolean aligned=false;
                for(int off=-1;off<=1;off++) {
                    boolean matches=true;
                    for(int i=0;i<phases.size();i++)matches&=phases.get(i)==(Math.floorMod(ages.get(i)+off,32)<16?-1:1);
                    aligned|=matches;
                }
                System.out.println("B03_ROTATION_METAL_PHASE id="+s.id()+" turns="+turns+" signs="+phases+" ages="+ages
                    +" naturalSixteen="+sixteen+" placementAgeAligned="+aligned);
                check(issues,sixteen,"actual natural sixteen-tick alternation");
                if(sixteen&&!aligned)blocked.add("source local phase placement-age alignment unestablished");
            } else blocked.add("complete phase sequence unavailable after observed calibrated output discrepancy");
        }).thenIdle(2).thenExecute(()->{
            if(ready[0])check(issues,pair.source().storageEnergy()==0&&pair.source().totalEmittedUnits()==finalEmission[0]
                &&reading(pair.front()).units()==PULSES*s.output()&&reading(pair.back()).units()==PULSES*s.output(),
                "no repeated unpaid emission/receiver totals stable");
            String result=!issues.isEmpty()?"SOURCE_RED":!blocked.isEmpty()?"COVERAGE_BLOCKED":"PASS";
            System.out.println("B03_ROTATION_METAL_SUMMARY id="+s.id()+" input="+s.input()+" perAxis="+s.output()+" pairedKUReady="+ready[0]
                +" actualPaidPulses="+paid[0]+" observedBipolar="+bipolar[0]+" result="+result+" coverage="+blocked+" issues="+issues);
            if(!issues.isEmpty())throw new GameTestAssertException("SOURCE_RED metal Rotation Engine "+s.id()+": "+issues);
            if(!blocked.isEmpty())throw new GameTestAssertException("COVERAGE_BLOCKED metal Rotation Engine "+s.id()+": "+blocked);
        }).thenSucceed();
    }

    private static void direct(GameTestHelper h,Source s,Control c) {
        var r=c.receiver();var before=reading(r);var cap=port(h,r.host().getBlockPos(),r.rear());
        fixture(before.equals(new Reading(0,0))&&cap!=null,"independent actual rear KU receiver initially empty");
        var offer=ku(c.sign()*s.output());var sim=cap.receive(offer,true);
        fixture(sim.acceptedPackets()==1&&!sim.overcharged()&&before.equals(reading(r)),"real rear signed simulation no debit");
        var actual=cap.receive(offer,false);var after=reading(r);
        System.out.println("B03_ROTATION_METAL_DIRECT id="+s.id()+" pos="+r.host().getBlockPos()+" rear="+r.rear()
            +" offered="+offer.signedSize()+" actual="+actual.acceptedPackets()+" retained="+after.units()+" sign="+after.sign());
        fixture(actual.acceptedPackets()==1&&!actual.overcharged()&&after.equals(new Reading(s.output(),c.sign())),
            "independently paid actual signed rear KU control");
    }
    private static Reading reading(Receiver r) {
        var buffer=r.host().basicProcessing().energyBuffer();
        return new Reading(buffer.storedUnits(),buffer.lastSign());
    }
    private static Receiver receiver(GameTestHelper h,ServerPlayer actor,BlockPos pos,Source s,Direction facing) {
        var block=machine("basic_processing",s.crusher());
        empty(h,pos);empty(h,pos.below());
        placePaid(h,actor,pos,block,Direction.DOWN,facing,false);
        var be=h.getLevel().getBlockEntity(pos);
        fixture(be instanceof MachineBlockEntity,"real registered Crusher receiver");
        var host=(MachineBlockEntity)be;var runtime=host.basicProcessing();
        fixture(runtime!=null&&runtime.config().acceptedEnergyType().equals(StarterEnergyTypes.KINETIC_PUSH)
            &&runtime.config().recommendedInputUnits()==s.rated()&&runtime.config().minimumInputUnits()<=s.output()
            &&runtime.config().maximumInputUnits()>=s.output()&&runtime.energyBuffer().capacity()>=PULSES*s.output(),
            "real Crusher rated signed magnitude and no-recipe retained buffer capacity");
        var rear=facing.getOpposite();var cap=port(h,pos,rear);
        fixture(cap!=null&&cap.acceptsEnergyType(StarterEnergyTypes.KINETIC_PUSH),"actual Crusher rear KU port "+rear);
        return new Receiver(host,rear);
    }
    private static void placePaid(GameTestHelper h,ServerPlayer actor,BlockPos pos,Block block,Direction supportSide,Direction facing,boolean converter) {
        var support=pos.relative(supportSide);var stack=new ItemStack(block.asItem());
        fixture(h.getLevel().getBlockState(pos).isAir()&&h.getLevel().getBlockState(support).isAir()
            &&!stack.isEmpty()&&stack.getCount()==1,"actual unobstructed physical placement cell");
        h.getLevel().setBlockAndUpdate(support,Blocks.STONE.defaultBlockState());
        // Keep even the temporary placement actor inside the reserved test.
        actor.setPos(at(h,3,1,3).getCenter());
        // MachineBlock uses opposite horizontal player facing; converter uses clicked-face opposite.
        actor.setYRot(facing==Direction.EAST?90:-90);
        actor.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var clicked=supportSide.getOpposite();var hit=new BlockHitResult(Vec3.atCenterOf(support).add(clicked.getStepX()*.5,
            clicked.getStepY()*.5,clicked.getStepZ()*.5),clicked,support,false);
        fixture(stack.getItem() instanceof BlockItem&&((BlockItem)stack.getItem()).place(new BlockPlaceContext(
            actor,InteractionHand.MAIN_HAND,stack,hit)).consumesAction()&&stack.isEmpty()&&actor.getMainHandItem().isEmpty(),
            "actual physical supplied survival block placement1→0");
        empty(h,support);var actual=h.getLevel().getBlockState(pos);
        var property=converter?BlockStateProperties.FACING:BlockStateProperties.HORIZONTAL_FACING;
        fixture(actual.getBlock()==block&&actual.getValue(property)==facing,"actual placed immutable identity/facing "+facing);
        System.out.println("B03_ROTATION_METAL_SUPPLIED pos="+pos+" actualConsumed=1 registry="+BuiltInRegistries.BLOCK.getKey(block)+" state="+actual);
    }
    private static Block machine(String family,int id) {
        var key=ResourceLocation.parse("gt6modern:machine/"+family+"/"+id);var block=BuiltInRegistries.BLOCK.get(key);
        fixture(BuiltInRegistries.BLOCK.getKey(block).equals(key),"actual registered block "+key);
        return block;
    }
    private static Gt6EnergyHandler port(GameTestHelper h,BlockPos pos,Direction side) {
        return h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side);
    }
    private static void empty(GameTestHelper h,BlockPos pos) {
        fixture(h.getLevel().hasChunkAt(pos),"loaded physical fixture cell "+pos);
        h.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
    }
    private static BlockPos at(GameTestHelper h,int x,int y,int z){return h.absolutePos(new BlockPos(x,y,z));}
    private static EnergyPacket ru(long size){return new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,size,1);}
    private static EnergyPacket ku(long size){return new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH,size,1);}
    private static void check(List<String> errors,boolean condition,String text){if(!condition)errors.add(text);}
    private static void fixture(boolean condition,String text) {
        if(!condition) {
            System.out.println("B03_ROTATION_METAL_FIXTURE_BLOCKED "+text);
            throw new GameTestAssertException("FIXTURE_OR_COVERAGE_BLOCKED: "+text);
        }
    }
}
