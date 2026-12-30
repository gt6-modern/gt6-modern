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
public final class B03ElectricLaserAbsorberPaidRuntimeDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER="B03_ELECTRIC_LASER_ABSORBER";
    private record Source(int id,int receiver,long input){
        long output(){return input/2;}
    }
    private record Host(BlockPos pos,EnergyConverterBlockEntity absorber){}
    private static final List<Source> SOURCES=List.of(new Source(10151,20351,32),new Source(10152,20352,128),
        new Source(10153,20353,512),new Source(10154,20354,2048),new Source(10155,20355,8192));

    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void laserAbsorber10151DirectPaidRuntimeDiagnostic(GameTestHelper h){verify(h,SOURCES.get(0));}
    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void laserAbsorber10152DirectPaidRuntimeDiagnostic(GameTestHelper h){verify(h,SOURCES.get(1));}
    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void laserAbsorber10153DirectPaidRuntimeDiagnostic(GameTestHelper h){verify(h,SOURCES.get(2));}
    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void laserAbsorber10154DirectPaidRuntimeDiagnostic(GameTestHelper h){verify(h,SOURCES.get(3));}
    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void laserAbsorber10155DirectPaidRuntimeDiagnostic(GameTestHelper h){verify(h,SOURCES.get(4));}

    private static void verify(GameTestHelper h,Source s){
        var actor=B04FilterTestSupport.player(h,at(h,1,1,1));
        try {
            fixture(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()
                &&actor.connection!=null&&actor.mayBuild(),"ordinary connected survival actor");
            var calibration=receiver(h,actor,at(h,1,4,1),s);
            var direct=receiver(h,actor,at(h,3,4,1),s);
            var main=absorber(h,actor,at(h,3,3,1),s,true);
            var wrong=absorber(h,actor,at(h,5,3,1),s,false);
            var minimum=absorber(h,actor,at(h,1,3,4),s,false);
            var maximum=absorber(h,actor,at(h,3,3,4),s,false);
            var waste=absorber(h,actor,at(h,5,3,4),s,false);
            var sources=List.of(main,wrong,minimum,maximum,waste);
            var sourceIssues=new ArrayList<String>();var conversionIssues=new ArrayList<String>();
            long[] paidTick={0};
            h.startSequence().thenIdle(3).thenExecute(()->{
                try{
                    for(var host:sources)fixture(host.absorber().storageEnergy()==0&&host.absorber().totalEmittedUnits()==0,
                        "cold absorber fixture "+s.id()+" "+host.pos());
                    fixture(units(calibration)==0&&units(direct)==0,"cold independent Mixer receivers");
                    var cap=port(h,calibration.getBlockPos(),Direction.DOWN);
                    var probe=port(h,direct.getBlockPos(),Direction.DOWN);
                    var out=new EnergyPacket(StarterEnergyTypes.ELECTRICITY,s.output(),1);
                    fixture(cap!=null&&probe!=null&&cap.acceptsEnergyType(StarterEnergyTypes.ELECTRICITY)
                        &&probe.acceptsEnergyType(StarterEnergyTypes.ELECTRICITY),"real calibrated Mixer bottom ports");
                    fixture(cap.receive(out,true).acceptedPackets()==1&&probe.receive(out,true).acceptedPackets()==1
                        &&units(calibration)==0&&units(direct)==0,"actual receiver simulation/clean paired host");
                    var received=cap.receive(out,false);
                    fixture(received.acceptedPackets()==1&&!received.overcharged()&&units(calibration)==s.output()
                        &&calibration.basicProcessing().energyBuffer().lastSign()==1,"actual independently paid receiver credit");
                    System.out.println(MARKER+"_DIRECT_CONTROL id="+s.id()+" receiver="+s.receiver()+" paidEU="+s.output()
                        +" actualStored="+units(calibration)+" sign=1 pairedSimulationStored=0");
                } catch(RuntimeException failure){B04FilterTestSupport.closePlayer(actor);throw failure;}
            }).thenIdle(1).thenExecute(()->{
                try{
                    fixture(units(calibration)==s.output()&&units(direct)==0,"natural calibrated receiver held actual EU with no recipe stock");
                    fixture(port(h,waste.pos().above(),Direction.DOWN)==null,"physical no-sink front fixture");
                    System.out.println(MARKER+"_CALIBRATION_PASS id="+s.id()+" receiver="+s.receiver()+" naturalStableEU="+units(calibration));
                    for(var side:Direction.values()){
                        boolean emits=main.absorber().emitsEnergyTo(StarterEnergyTypes.ELECTRICITY,side);
                        observe(sourceIssues,emits==(side==Direction.UP),"source EU output advertised "+side);
                        System.out.println(MARKER+"_OUTPUT_SIDE id="+s.id()+" side="+side+" emitsEU="+emits);
                    }
                    for(var side:Direction.values())if(side!=Direction.DOWN)
                        offer(h,wrong,s,side,StarterEnergyTypes.LIGHT,s.output(),"wrong-"+side,0,0,false,sourceIssues);
                    offer(h,wrong,s,Direction.DOWN,StarterEnergyTypes.ELECTRICITY,s.output(),"wrong-family",0,0,false,sourceIssues);
                    // Independent host permits distinguishing reported consumption from actual stored charge.
                    offer(h,minimum,s,Direction.DOWN,StarterEnergyTypes.LIGHT,s.output()-1,"subminimum",1,0,false,sourceIssues);
                    offer(h,minimum,s,Direction.DOWN,StarterEnergyTypes.LIGHT,s.output(),"minimum",1,s.output(),false,sourceIssues);
                    var high=new EnergyPacket(StarterEnergyTypes.LIGHT,s.input()*2+1,1);
                    long before=maximum.absorber().storageEnergy();
                    var simulated=receive(h,maximum,Direction.DOWN,high,true);
                    System.out.println(MARKER+"_ABOVE_MAX_SIM id="+s.id()+" size="+high.signedSize()+" accepted="+simulated.acceptedPackets()
                        +" overloaded="+simulated.overcharged()+" before="+before+" after="+maximum.absorber().storageEnergy());
                    observe(sourceIssues,simulated.acceptedPackets()==1&&simulated.overcharged()&&maximum.absorber().storageEnergy()==before,
                        "above-max simulation only");
                    offer(h,maximum,s,Direction.DOWN,StarterEnergyTypes.LIGHT,s.input()*2,"maximum",1,s.input()*2,false,sourceIssues);
                    offer(h,main,s,Direction.DOWN,StarterEnergyTypes.LIGHT,s.input(),"nominal-paid",1,s.input(),false,conversionIssues);
                    offer(h,waste,s,Direction.DOWN,StarterEnergyTypes.LIGHT,s.input(),"no-sink-paid",1,s.input(),false,conversionIssues);
                    paidTick[0]=h.getLevel().getGameTime();
                } catch(RuntimeException failure){B04FilterTestSupport.closePlayer(actor);throw failure;}
            }).thenIdle(1).thenExecute(()->{
                long elapsed=h.getLevel().getGameTime()-paidTick[0];
                var m=main.absorber();var w=waste.absorber();
                long output=units(direct),counted=m.totalEmittedUnits();
                int sign=direct.basicProcessing().energyBuffer().lastSign();
                observe(conversionIssues,elapsed==1&&output==s.output()&&sign==1&&counted==s.output()&&m.storageEnergy()==0,
                    "real nominal paid LU→EU front receiver balance");
                observe(conversionIssues,elapsed==1&&w.storageEnergy()==0&&w.totalEmittedUnits()==0,"nominal no-sink waste");
                System.out.println(MARKER+"_NATURAL id="+s.id()+" elapsed="+elapsed+" expectedEU="+s.output()
                    +" actualEU="+output+" actualSign="+sign+" countedEU="+counted+" retainedLU="+m.storageEnergy()
                    +" noSinkRetainedLU="+w.storageEnergy()+" noSinkCountedEU="+w.totalEmittedUnits());
            }).thenIdle(1).thenExecute(()->{
                try{
                    observe(conversionIssues,units(direct)==s.output()&&main.absorber().totalEmittedUnits()==s.output()
                        &&main.absorber().storageEnergy()==0&&waste.absorber().storageEnergy()==0
                        &&waste.absorber().totalEmittedUnits()==0,"no duplicate paid output or waste");
                    String verdict=!conversionIssues.isEmpty()?"PAYMENT_OR_CONVERSION_RED":sourceIssues.isEmpty()?"PASS":"SOURCE_BOUNDARY_RED";
                    System.out.println(MARKER+"_SUMMARY id="+s.id()+" suppliedHost=true directReceiver="+s.receiver()
                        +" sourceIssues="+sourceIssues+" conversionIssues="+conversionIssues+" result="+verdict);
                    if(!sourceIssues.isEmpty()||!conversionIssues.isEmpty())throw new GameTestAssertException(MARKER+" "+verdict
                        +" "+sourceIssues+" "+conversionIssues);
                }finally{B04FilterTestSupport.closePlayer(actor);}
            }).thenSucceed();
        }catch(RuntimeException failure){B04FilterTestSupport.closePlayer(actor);throw failure;}
    }

    private static void offer(GameTestHelper h,Host host,Source s,Direction side,
                              org.gt6modern.core.energy.EnergyTypeId type,long size,String label,
                              long expectedAccepted,long expectedDelta,boolean overloaded,List<String> issues){
        var packet=new EnergyPacket(type,size,1);long before=host.absorber().storageEnergy();
        var cap=port(h,host.pos(),side);
        var sim=receive(h,host,side,packet,true);long afterSim=host.absorber().storageEnergy();
        var actual=receive(h,host,side,packet,false);long after=host.absorber().storageEnergy();
        System.out.println(MARKER+"_OFFER id="+s.id()+" label="+label+" side="+side+" type="+type+" size="+size
            +" portPresent="+(cap!=null)+" sim="+sim.acceptedPackets()+" actual="+actual.acceptedPackets()
            +" simOverload="+sim.overcharged()+" actualOverload="+actual.overcharged()
            +" before="+before+" afterSim="+afterSim+" after="+after+" delta="+(after-before));
        observe(issues,afterSim==before&&sim.acceptedPackets()==expectedAccepted&&actual.acceptedPackets()==expectedAccepted
            &&sim.overcharged()==overloaded&&actual.overcharged()==overloaded&&after-before==expectedDelta,label);
    }

    private static Host absorber(GameTestHelper h,ServerPlayer actor,BlockPos pos,Source source,boolean receiverAbove){
        if(receiverAbove){
            fixture(h.getLevel().getBlockState(pos).is(Blocks.STONE),"remove only actual receiver placement support");
            h.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        }else{
            fixture(h.getLevel().getBlockState(pos.above()).isAir(),"clear absorber front support");
            h.getLevel().setBlockAndUpdate(pos.above(),Blocks.STONE.defaultBlockState());
        }
        place(h,actor,pos,"energy_converter/"+source.id(),pos.above(),Direction.DOWN);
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
    private static EnergyReception receive(GameTestHelper h,Host host,Direction side,EnergyPacket packet,boolean simulate){
        var cap=port(h,host.pos(),side);
        return cap==null?new EnergyReception(0,host.absorber().storageEnergy(),false):cap.receive(packet,simulate);
    }
    private static long units(MachineBlockEntity host){return host.basicProcessing().energyBuffer().storedUnits();}
    private static void observe(List<String> issues,boolean value,String issue){if(!value)issues.add(issue);}
    private static void fixture(boolean value,String reason){
        if(!value){System.out.println(MARKER+"_FIXTURE_BLOCKED "+reason);throw new GameTestAssertException("FIXTURE_OR_COVERAGE_BLOCKED: "+reason);}
    }
}
