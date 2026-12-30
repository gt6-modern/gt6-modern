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
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;

/** Actual supplied Rotation Engine observations; no Gearbox or source-acquisition claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03RotationEnginePaidRuntimeDiagnosticGameTests {
    // Existing all-air 16x48x16 reserve includes all 15 independent sources,
    // the six Wood receivers, every immediate support and actor placement.
    private static final String TEMPLATE="transportconnectiongametests.airexplosion";
    private static final Direction FRONT=Direction.UP;
    private static final int PULSES=48;
    private record Source(int id,long input,int upper,int lower,long rated,boolean wood) {
        long output(){return input/2;}
        boolean hasCandidate(){return wood;}
    }
    private static final Source[] SOURCES={
        new Source(24807,8,15001,15001,8,true),
        new Source(24817,32,20021,20071,32,false),
        new Source(24777,32,20021,20071,32,false),
        new Source(24787,32,20021,20071,32,false),
        new Source(24797,32,20021,20071,32,false),
        new Source(24827,128,20022,20072,128,false),
        new Source(24837,512,20023,20073,512,false),
        new Source(24847,2048,20024,20074,2048,false),
        new Source(24857,8192,20024,20074,2048,false),
        new Source(24867,32768,0,0,0,false),new Source(24877,131072,0,0,0,false),
        new Source(24887,524288,0,0,0,false),new Source(24897,2097152,0,0,0,false)
    };
    private record Probe(EnergyConverterBlockEntity host,Direction side,EnergyPacket offer,boolean legal) {}
    private record Receiver(BlockEntity host,Direction input,boolean wood) {}
    private record Reading(long units,int sign) {}
    private record Control(Receiver receiver,int sign) {}
    private record Pair(EnergyConverterBlockEntity host,Receiver front,Receiver back,long placedTick) {}

    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24807ActualSuppliedBipolarDiagnostic(GameTestHelper h){diagnose(h,SOURCES[0]);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24817ActualSuppliedBipolarDiagnostic(GameTestHelper h){diagnose(h,SOURCES[1]);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24777ActualSuppliedBipolarDiagnostic(GameTestHelper h){diagnose(h,SOURCES[2]);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24787ActualSuppliedBipolarDiagnostic(GameTestHelper h){diagnose(h,SOURCES[3]);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24797ActualSuppliedBipolarDiagnostic(GameTestHelper h){diagnose(h,SOURCES[4]);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24827ActualSuppliedBipolarDiagnostic(GameTestHelper h){diagnose(h,SOURCES[5]);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24837ActualSuppliedBipolarDiagnostic(GameTestHelper h){diagnose(h,SOURCES[6]);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24847ActualSuppliedBipolarDiagnostic(GameTestHelper h){diagnose(h,SOURCES[7]);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24857ActualSuppliedBipolarDiagnostic(GameTestHelper h){diagnose(h,SOURCES[8]);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24867ActualSuppliedBipolarDiagnostic(GameTestHelper h){diagnose(h,SOURCES[9]);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24877ActualSuppliedBipolarDiagnostic(GameTestHelper h){diagnose(h,SOURCES[10]);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24887ActualSuppliedBipolarDiagnostic(GameTestHelper h){diagnose(h,SOURCES[11]);}
    @GameTest(template=TEMPLATE,timeoutTicks=320)
    public void rotationEngine24897ActualSuppliedBipolarDiagnostic(GameTestHelper h){diagnose(h,SOURCES[12]);}

    private static void diagnose(GameTestHelper h,Source s) {
        var actor=B04FilterTestSupport.player(h,at(h,1,1,1));
        var probes=new ArrayList<Probe>();
        var controls=new ArrayList<Control>();
        var issues=new ArrayList<String>();
        var blocked=new ArrayList<String>();
        Pair candidate=null;
        try {
            fixture(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()
                &&actor.connection!=null&&actor.mayBuild(),"ordinary connected survival player");
            for(var side:Direction.values())for(int sign:new int[]{1,-1}) {
                var host=isolatedSource(h,actor,grid(h,probes.size()),s);
                probes.add(new Probe(host,side,ru(sign*s.input()),side.getAxis()!=FRONT.getAxis()));
            }
            for(var wrong:List.of(StarterEnergyTypes.KINETIC_PUSH,StarterEnergyTypes.ELECTRICITY)) {
                var host=isolatedSource(h,actor,grid(h,probes.size()),s);
                probes.add(new Probe(host,Direction.EAST,new EnergyPacket(wrong,s.input(),1),false));
            }
            probes.add(new Probe(isolatedSource(h,actor,grid(h,probes.size()),s),null,ru(s.input()),false));
            if(s.hasCandidate()) {
                try {
                    // Direct controls and physically adjacent target receivers are
                    // six distinct actual machines, never precharged and reset.
                    int n=0;
                    for(boolean top:new boolean[]{true,false})for(int sign:new int[]{1,-1}) {
                        controls.add(new Control(receiver(h,actor,at(h,2+4*n++,9,2),s,top),sign));
                    }
                    var pos=at(h,8,8,9);
                    var host=isolatedSource(h,actor,pos,s);
                    long placed=h.getLevel().getGameTime();
                    var upper=receiver(h,actor,pos.above(),s,true);
                    var lower=receiver(h,actor,pos.below(),s,false);
                    candidate=new Pair(host,upper,lower,placed);
                } catch(GameTestAssertException e) {
                    blocked.add("signed KU placement/rating fixture: "+e.getMessage());
                }
            } else if(s.upper()!=0) {
                // The old vertical Crusher DOWN fixture was genuinely unavailable.
                // Corrected horizontal paired metal controls have their own native case.
                blocked.add("vertical fixture excluded; metal bipolar tested independently by horizontal Crusher case");
            } else blocked.add("no known registered rated signed KU receiver for "+s.output());
        } finally {
            B04FilterTestSupport.closePlayer(actor);
        }
        final Pair pair=candidate;
        boolean[] ready={pair!=null};
        boolean[] phaseReadable={true};
        int[] successfulLateral={0},wrongAccepted={0},paidPulses={0},bipolarPulses={0};
        long[] beforeTick={0},beforeEmitted={0},lastPay={-1},finalEmitted={0};
        Reading[] beforeFront={null},beforeBack={null};
        var phases=new ArrayList<Integer>();
        var phaseAges=new ArrayList<Long>();
        var seq=h.startSequence().thenIdle(25).thenExecute(()->{
            var example=probes.getFirst().host();
            for(var side:Direction.values()) {
                boolean actual=example.emitsEnergyTo(StarterEnergyTypes.KINETIC_PUSH,side);
                boolean expected=side.getAxis()==FRONT.getAxis();
                System.out.println("B03_ROTATION_ENGINE_ADVERTISED id="+s.id()+" side="+side
                    +" actualKUOutput="+actual+" sourceExpected="+expected);
                check(issues,actual==expected,"KU axis output advertisement "+side);
            }
            for(var p:probes) {
                var host=p.host();var pos=host.getBlockPos();
                isolation(h,pos);
                fixture(host.storageEnergy()==0&&host.totalEmittedUnits()==0,"empty isolated source");
                var cap=port(h,pos,p.side());
                long sim=cap==null?0:cap.receive(p.offer(),true).acceptedPackets();
                long afterSim=host.storageEnergy();
                long actual=cap==null?0:cap.receive(p.offer(),false).acceptedPackets();
                long held=host.storageEnergy();
                long expected=p.legal()?1:0;
                long expectedEnergy=p.legal()?s.input():0;
                System.out.println("B03_ROTATION_ENGINE_SIDE id="+s.id()+" pos="+pos+" side="+p.side()
                    +" signedSize="+p.offer().signedSize()+" type="+p.offer().energyType()+" legal="+p.legal()
                    +" capability="+(cap!=null)+" simulated="+sim+" simulationStored="+afterSim
                    +" actual="+actual+" actualStored="+held);
                if(p.legal()&&actual==1&&held==s.input())successfulLateral[0]++;
                if(!p.legal()&&actual!=0)wrongAccepted[0]++;
                check(issues,sim==expected&&afterSim==0&&actual==expected&&held==expectedEnergy,
                    "actual signed side/family admission "+p.side()+" "+p.offer().signedSize());
            }
            if(ready[0]) {
                try {
                    for(var c:controls)calibrate(h,s,c);
                } catch(GameTestAssertException e) {blocked.add("independent KU fixture: "+e.getMessage());ready[0]=false;}
            }
        }).thenIdle(1).thenExecute(()->{
            verifyIsolatedWaste(h,s,probes,issues,"first-natural-pass");
        }).thenIdle(1).thenExecute(()->{
            verifyIsolatedWaste(h,s,probes,issues,"later-no-repeat");
            if(ready[0]) {
                try {
                    for(var c:controls) {
                        var observed=reading(h,c.receiver());
                        fixture(observed.sign()==c.sign()&&observed.units()==expectedDirectUnits(s,c),
                            "independent signed KU natural retention/return");
                        if(s.wood()&&c.sign()>0) {
                            var cap=port(h,c.receiver().host().getBlockPos(),c.receiver().input());
                            fixture(cap!=null&&cap.receive(ku(-s.output()),true).acceptedPackets()==1
                                &&observed.equals(reading(h,c.receiver())),"charged wood negative simulation no debit");
                            var actual=cap.receive(ku(-s.output()),false);
                            var returned=reading(h,c.receiver());
                            System.out.println("B03_ROTATION_ENGINE_WOOD_CHARGED_RETURN id="+s.id()+" pos="+c.receiver().host().getBlockPos()
                                +" previousPaid="+observed.units()+" actualNegative="+actual.acceptedPackets()
                                +" immediateRetained="+returned.units()+" sign="+returned.sign());
                            fixture(actual.acceptedPackets()==1&&!actual.overcharged()&&returned.sign()==-1,
                                "charged wood real negative return");
                        }
                    }
                } catch(GameTestAssertException e) {blocked.add("charged/retained KU fixture: "+e.getMessage());ready[0]=false;}
            }
        }).thenIdle(2).thenExecute(()->{
            if(ready[0]) {
                try {
                    if(s.wood())for(var c:controls) {
                        var returned=reading(h,c.receiver());
                        fixture(returned.sign()==-1&&returned.units()==0,"charged wood actual natural return clears energy");
                        System.out.println("B03_ROTATION_ENGINE_WOOD_RETURN_NATURAL id="+s.id()+" pos="+c.receiver().host().getBlockPos()
                            +" originalSign="+c.sign()+" retainedAfterNaturalReturn="+returned.units()+" sign="+returned.sign());
                    }
                    for(var r:List.of(pair.front(),pair.back())) {
                        var before=reading(h,r);
                        fixture(before.equals(new Reading(0,0)),"physical paired receiver initially empty");
                        var cap=port(h,r.host().getBlockPos(),r.input());
                        fixture(cap!=null&&cap.receive(ku(s.output()),true).acceptedPackets()==1
                            &&cap.receive(ku(-s.output()),true).acceptedPackets()==1&&before.equals(reading(h,r)),
                            "actual paired signed KU simulations no debit");
                    }
                } catch(GameTestAssertException e) {blocked.add("pair/control KU fixture: "+e.getMessage());ready[0]=false;}
            }
        });
        for(int i=0;i<PULSES;i++) {
            final int index=i;
            seq.thenExecute(()->{
                if(!ready[0])return;
                var host=pair.host();
                beforeTick[0]=h.getLevel().getGameTime();
                if(lastPay[0]>=0&&beforeTick[0]-lastPay[0]!=1)phaseReadable[0]=false;
                lastPay[0]=beforeTick[0];
                beforeEmitted[0]=host.totalEmittedUnits();
                beforeFront[0]=reading(h,pair.front());beforeBack[0]=reading(h,pair.back());
                check(issues,host.storageEnergy()==0,"prior pulse waste before next payment");
                var cap=port(h,host.getBlockPos(),Direction.EAST);
                long signed=index%2==0?s.input():-s.input();
                long sim=cap==null?0:cap.receive(ru(signed),true).acceptedPackets();
                long afterSim=host.storageEnergy();
                long actual=cap==null?0:cap.receive(ru(signed),false).acceptedPackets();
                if(actual==1&&host.storageEnergy()==s.input())paidPulses[0]++;
                check(issues,sim==1&&afterSim==0&&actual==1&&host.storageEnergy()==s.input(),
                    "actual lateral pulse payment "+index);
            }).thenIdle(1).thenExecute(()->{
                if(!ready[0])return;
                var host=pair.host();
                var front=reading(h,pair.front());var back=reading(h,pair.back());
                long paidOut=host.totalEmittedUnits()-beforeEmitted[0];
                long frontDelta=front.units()-beforeFront[0].units();
                long backDelta=back.units()-beforeBack[0].units();
                long sampleTick=h.getLevel().getGameTime();
                if(sampleTick-beforeTick[0]!=1)phaseReadable[0]=false;
                boolean split=paidOut==s.input()&&front.sign()!=0&&front.sign()==-back.sign()
                    &&actualReceiverPulse(s,front,frontDelta)&&actualReceiverPulse(s,back,backDelta);
                if(s.wood()&&((front.sign()==-1&&beforeFront[0].sign()==-1&&front.units()!=0)
                    ||(back.sign()==-1&&beforeBack[0].sign()==-1&&back.units()!=0))) {
                    // Give the negative transition a natural receiver tick to
                    // consume prior positive storage. A receiver that does not
                    // perform the return is a coverage failure, not source RED.
                    if(!blocked.contains("wood paired natural return did not clear the prior energy"))
                        blocked.add("wood paired natural return did not clear the prior energy");
                }
                if(split) {bipolarPulses[0]++;phases.add(front.sign());phaseAges.add(sampleTick-pair.placedTick());}
                System.out.println("B03_ROTATION_ENGINE_PULSE id="+s.id()+" index="+index+" placedTick="+pair.placedTick()
                    +" payTick="+beforeTick[0]+" elapsedAge="+(sampleTick-pair.placedTick())+" sampleTick="+sampleTick
                    +" sourceRetained="+host.storageEnergy()+" actualEmittedDelta="+paidOut
                    +" frontDelta="+frontDelta+" frontSign="+front.sign()+" backDelta="+backDelta+" backSign="+back.sign()
                    +" bipolarObserved="+split);
                check(issues,host.storageEnergy()==0,"natural one-pass waste "+index);
                check(issues,split,"actual calibrated bipolar output/count/sign "+index);
            });
        }
        seq.thenIdle(2).thenExecute(()->{
            if(ready[0]) {
                var host=pair.host();
                long total=host.totalEmittedUnits();
                check(issues,host.storageEnergy()==0,"natural source after last paid pulse");
                check(issues,paidPulses[0]==PULSES&&total==PULSES*s.input(),"actual total paid/emitted sum without duplication");
                if(!phaseReadable[0])blocked.add("nonconsecutive natural payment/sample cadence");
                else if(phases.size()==PULSES) {
                    var changes=new ArrayList<Integer>();
                    for(int i=1;i<phases.size();i++)if(!phases.get(i).equals(phases.get(i-1)))changes.add(i);
                    boolean sixteen=changes.size()>=2;
                    for(int i=1;i<changes.size();i++)sixteen&=changes.get(i)-changes.get(i-1)==16;
                    boolean aligned=false;
                    // The old local entity timer starts on placement; the
                    // observation boundary can differ by one natural tick.
                    for(int offset=-1;offset<=1;offset++) {
                        boolean candidateAlignment=true;
                        for(int i=0;i<phases.size();i++)candidateAlignment&=phases.get(i)
                            ==(Math.floorMod(phaseAges.get(i)+offset,32)<16?-1:1);
                        aligned|=candidateAlignment;
                    }
                    System.out.println("B03_ROTATION_ENGINE_PHASE id="+s.id()+" naturalPulses="+PULSES
                        +" frontSigns="+phases+" sampleLocalAges="+phaseAges+" observedChangeIndices="+changes
                        +" sixteenTickWindows="+sixteen+" localAgeAligned="+aligned);
                    check(issues,sixteen,"actual bipolar 16-tick alternation");
                    if(sixteen&&!aligned)blocked.add("source local timer phase alignment not independently established");
                } else blocked.add("complete signed phase sequence unavailable after observed bipolar output discrepancy");
                finalEmitted[0]=total;
            }
        }).thenIdle(2).thenExecute(()->{
            if(ready[0])check(issues,pair.host().storageEnergy()==0
                &&pair.host().totalEmittedUnits()==finalEmitted[0],"no repeated unpaid emission");
        });
        seq.thenExecute(()->{
            // Every identity must pass the observed sided admission and waste
            // contract. Only Wood's calibrated paired receiver belongs here.
            // The eight horizontal cases verify metal separately; the upper
            // four's signed output remains explicitly unestablished.
            String result=!issues.isEmpty()?"SOURCE_RED":s.wood()&&!blocked.isEmpty()?"COVERAGE_BLOCKED"
                :!s.wood()?"PASS_SIDE_WASTE_ONLY":"PASS";
            System.out.println("B03_ROTATION_ENGINE_SUMMARY id="+s.id()+" input="+s.input()+" perAxis="+s.output()
                +" actualLateralPayments="+successfulLateral[0]+" wrongAccepted="+wrongAccepted[0]
                +" pairedKUReady="+ready[0]+" actualPaidPulses="+paidPulses[0]+" observedBipolarPulses="+bipolarPulses[0]
                +" stoppedControl=NOT_ESTABLISHED result="+result+" coverage="+blocked+" issues="+issues);
            if(!issues.isEmpty())throw new GameTestAssertException("SOURCE_RED Rotation Engine "+s.id()+": "+issues);
            if(s.wood()&&!blocked.isEmpty())throw new GameTestAssertException("COVERAGE_BLOCKED Rotation Engine "+s.id()+": "+blocked);
        }).thenSucceed();
    }

    private static void verifyIsolatedWaste(GameTestHelper h,Source s,List<Probe> probes,List<String> issues,String stage) {
        for(var p:probes) {
            var host=p.host();
            isolation(h,host.getBlockPos());
            System.out.println("B03_ROTATION_ENGINE_NO_RECEIVER_WASTE id="+s.id()+" stage="+stage+" pos="+host.getBlockPos()
                +" side="+p.side()+" legal="+p.legal()+" retained="+host.storageEnergy()+" emitted="+host.totalEmittedUnits());
            check(issues,host.storageEnergy()==0&&host.totalEmittedUnits()==0,
                "natural no-receiver source waste "+stage+" "+p.side());
        }
    }

    private static boolean actualReceiverPulse(Source s,Reading observed,long change) {
        return s.wood()?observed.sign()==1?change==s.output():observed.sign()==-1&&change<=0
            :change==s.output()&&(observed.sign()==1||observed.sign()==-1);
    }
    private static long expectedDirectUnits(Source s,Control c) {
        return s.wood()&&c.sign()<0?0:s.output();
    }
    private static void calibrate(GameTestHelper h,Source s,Control c) {
        var r=c.receiver();var cap=port(h,r.host().getBlockPos(),r.input());
        var initial=reading(h,r);
        fixture(initial.equals(new Reading(0,0))&&cap!=null,"independent signed KU receiver initially empty");
        var packet=ku(c.sign()*s.output());
        var sim=cap.receive(packet,true);
        fixture(sim.acceptedPackets()==1&&!sim.overcharged()&&initial.equals(reading(h,r)),
            "independent actual signed KU simulation with no debit");
        var actual=cap.receive(packet,false);
        var observed=reading(h,r);
        System.out.println("B03_ROTATION_ENGINE_KU_DIRECT id="+s.id()+" receiver="+r.host().getBlockPos()
            +" wood="+r.wood()+" offered="+packet.signedSize()+" accepted="+actual.acceptedPackets()
            +" observedUnits="+observed.units()+" observedSign="+observed.sign());
        fixture(actual.acceptedPackets()==1&&!actual.overcharged()&&observed.sign()==c.sign()
            &&observed.units()==expectedDirectUnits(s,c),"independent actual KU sign and magnitude/return");
    }
    private static Reading reading(GameTestHelper h,Receiver r) {
        if(r.wood()) {
            var tag=r.host().saveWithoutMetadata(h.getLevel().registryAccess()).getCompound("gt6modern_auto_tool");
            fixture(tag.contains("energy",Tag.TAG_LONG)&&tag.contains("pulling_back",Tag.TAG_BYTE),"actual wood hammer state types");
            long units=tag.getLong("energy");
            return new Reading(units,tag.getBoolean("pulling_back")?-1:units>0?1:0);
        }
        var buffer=((MachineBlockEntity)r.host()).basicProcessing().energyBuffer();
        return new Reading(buffer.storedUnits(),buffer.lastSign());
    }
    private static Receiver receiver(GameTestHelper h,ServerPlayer actor,BlockPos pos,Source s,boolean upper) {
        int id=upper?s.upper():s.lower();
        var portSide=upper?Direction.DOWN:Direction.UP;
        var block=machine(s.wood()?"autotool":"basic_processing",id);
        empty(h,pos);
        // Wood hammer rear port faces source; the opposite support is away
        // from it. Basic-processing top/bottom ports are independent of horizontal facing.
        placePaid(h,actor,pos,s.wood()?portSide.getOpposite():Direction.EAST,block,s.wood());
        var be=h.getLevel().getBlockEntity(pos);
        if(s.wood()) {
            fixture(be instanceof AutoToolBlockEntity&&be.getBlockState().getValue(BlockStateProperties.FACING)==portSide.getOpposite(),
                "real registered wood hammer rear orientation");
        } else {
            fixture(be instanceof MachineBlockEntity,"actual registered KU processing receiver");
            var runtime=((MachineBlockEntity)be).basicProcessing();
            fixture(runtime!=null&&runtime.config().acceptedEnergyType().equals(StarterEnergyTypes.KINETIC_PUSH)
                &&runtime.config().recommendedInputUnits()==s.rated()
                &&runtime.config().minimumInputUnits()<=s.output()
                &&runtime.config().maximumInputUnits()>=s.output()
                &&runtime.energyBuffer().capacity()>=PULSES*s.output(),"actual rated KU processing capacity");
        }
        var cap=port(h,pos,portSide);
        fixture(cap!=null&&cap.acceptsEnergyType(StarterEnergyTypes.KINETIC_PUSH),"actual KU port "+portSide);
        return new Receiver(be,portSide,s.wood());
    }
    private static EnergyConverterBlockEntity isolatedSource(GameTestHelper h,ServerPlayer actor,BlockPos pos,Source s) {
        for(var side:Direction.values())empty(h,pos.relative(side));
        empty(h,pos);
        var block=machine("energy_converter",s.id());
        placePaid(h,actor,pos,FRONT,block,true);
        isolation(h,pos);
        fixture(block instanceof EnergyConverterBlock cb&&cb.entry().legacyId()==s.id()
            &&cb.entry().legacyClass().equals("MultiTileEntityEngineRotation")
            &&h.getLevel().getBlockEntity(pos) instanceof EnergyConverterBlockEntity,"actual exact Rotation Engine identity");
        var host=(EnergyConverterBlockEntity)h.getLevel().getBlockEntity(pos);
        fixture(host.inputRecommended()==s.input()&&host.storageCapacity()==2*s.input(),
            "actual Rotation Engine nominal input/capacity");
        return host;
    }
    private static Block machine(String family,int id) {
        var key=ResourceLocation.parse("gt6modern:machine/"+family+"/"+id);
        var b=BuiltInRegistries.BLOCK.get(key);
        fixture(BuiltInRegistries.BLOCK.getKey(b).equals(key),"actual registered block "+key);
        return b;
    }
    private static void placePaid(GameTestHelper h,ServerPlayer actor,BlockPos pos,Direction supportSide,Block block,boolean oriented) {
        var support=pos.relative(supportSide);
        var stack=new ItemStack(block.asItem());
        fixture(h.getLevel().getBlockState(pos).isAir()&&h.getLevel().getBlockState(support).isAir()
            &&!stack.isEmpty()&&stack.getCount()==1,"actual unobstructed supplied physical placement cell");
        h.getLevel().setBlockAndUpdate(support,Blocks.STONE.defaultBlockState());
        // Keep the actual placement actor in the 16-wide physical reserve.
        double zOffset=pos.getZ()-at(h,0,0,0).getZ()>=13?-2:2;
        actor.setPos(pos.getCenter().add(0,0,zOffset));actor.setYRot(0);
        actor.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var clicked=supportSide.getOpposite();
        var hit=new BlockHitResult(Vec3.atCenterOf(support).add(clicked.getStepX()*.5,clicked.getStepY()*.5,
            clicked.getStepZ()*.5),clicked,support,false);
        fixture(stack.getItem() instanceof BlockItem&&((BlockItem)stack.getItem()).place(new BlockPlaceContext(
            actor,InteractionHand.MAIN_HAND,stack,hit)).consumesAction()&&stack.isEmpty()&&actor.getMainHandItem().isEmpty(),
            "actual supplied noncreative block placement1→0");
        empty(h,support);
        var actual=h.getLevel().getBlockState(pos);
        fixture(actual.getBlock()==block&&(!oriented||actual.getValue(BlockStateProperties.FACING)==supportSide),
            "actual installed supplied block/orientation");
        System.out.println("B03_ROTATION_ENGINE_SUPPLIED pos="+pos+" actualConsumed=1 registry="+BuiltInRegistries.BLOCK.getKey(block)
            +" state="+actual);
    }
    private static void isolation(GameTestHelper h,BlockPos pos) {
        for(var side:Direction.values())fixture(h.getLevel().hasChunkAt(pos.relative(side))
            &&h.getLevel().getBlockState(pos.relative(side)).isAir(),"isolated no-receiver physical source "+pos+" "+side);
    }
    private static void empty(GameTestHelper h,BlockPos pos) {
        fixture(h.getLevel().hasChunkAt(pos),"loaded fixture cell "+pos);
        h.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
    }
    private static Gt6EnergyHandler port(GameTestHelper h,BlockPos pos,Direction side) {
        return h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side);
    }
    private static EnergyPacket ru(long size){return new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,size,1);}
    private static EnergyPacket ku(long size){return new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH,size,1);}
    private static BlockPos grid(GameTestHelper h,int n){return at(h,2+4*(n%4),4,2+4*(n/4));}
    private static BlockPos at(GameTestHelper h,int x,int y,int z){return h.absolutePos(new BlockPos(x,y,z));}
    private static void check(List<String> errors,boolean condition,String text){if(!condition)errors.add(text);}
    private static void fixture(boolean condition,String message) {
        if(!condition) {
            System.out.println("B03_ROTATION_ENGINE_FIXTURE_BLOCKED "+message);
            throw new GameTestAssertException("FIXTURE_OR_COVERAGE_BLOCKED: "+message);
        }
    }
}
