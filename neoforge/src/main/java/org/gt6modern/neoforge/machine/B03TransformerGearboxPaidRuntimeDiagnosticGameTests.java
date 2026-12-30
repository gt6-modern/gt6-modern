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
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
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
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.gametest.GameTestPlayers;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

/** Actual supplied Transformer Gearbox product regression; unsupported physical receiver coverage remains explicit. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03TransformerGearboxPaidRuntimeDiagnosticGameTests {
    // Existing 16x48x16 air reserve. Probes at y4; independently separated routes at y16 and y28.
    private static final String TEMPLATE="transportconnectiongametests.airexplosion";
    private static final Direction FRONT=Direction.UP, BACK=Direction.DOWN;
    record Row(int id,long high,long low) {}
    static final Row[] ROWS={
        new Row(24808,8,2),new Row(24818,32,8),new Row(24778,32,8),new Row(24788,32,8),new Row(24798,32,8),
        new Row(24828,128,32),new Row(24838,512,128),new Row(24848,2048,512),new Row(24858,8192,2048),
        new Row(24868,32768,8192),new Row(24878,131072,32768),new Row(24888,524288,131072),new Row(24898,2097152,524288)
    };
    private record Probe(EnergyConverterBlockEntity host,Direction side,EnergyPacket packet,boolean legal,String label) {}
    private record Receiver(MachineBlockEntity host,Direction input,long rated) {
        long units(){return host.basicProcessing().energyBuffer().storedUnits();}
        int sign(){return host.basicProcessing().energyBuffer().lastSign();}
        long capacity(){return host.basicProcessing().energyBuffer().capacity();}
    }
    private record Route(EnergyConverterBlockEntity host,Receiver sink,Receiver opposite,Direction front,int sign,boolean reverse,boolean partial) {}
    private record Observation(long simulated,long simulationStored,long actual,long held) {}
    private static final class Run {
        final List<String> issues=new ArrayList<>(),blocked=new ArrayList<>(),modernIssues=new ArrayList<>();
        int legalPaid,wrongPaid,wastePass,normalSignedMagnitudeObserved,reverseSignedMagnitudeObserved;
        void observe(boolean good,String text){if(!good)issues.add(text);}
        void block(String text){if(!blocked.contains(text))blocked.add(text);}
    }

    @GameTest(template=TEMPLATE,timeoutTicks=400)
    public void transformerGearbox24808ActualRuntimeDiagnostic(GameTestHelper h){diagnose(h,ROWS[0]);}
    @GameTest(template=TEMPLATE,timeoutTicks=400)
    public void transformerGearbox24818ActualRuntimeDiagnostic(GameTestHelper h){diagnose(h,ROWS[1]);}
    @GameTest(template=TEMPLATE,timeoutTicks=400)
    public void transformerGearbox24778ActualRuntimeDiagnostic(GameTestHelper h){diagnose(h,ROWS[2]);}
    @GameTest(template=TEMPLATE,timeoutTicks=400)
    public void transformerGearbox24788ActualRuntimeDiagnostic(GameTestHelper h){diagnose(h,ROWS[3]);}
    @GameTest(template=TEMPLATE,timeoutTicks=400)
    public void transformerGearbox24798ActualRuntimeDiagnostic(GameTestHelper h){diagnose(h,ROWS[4]);}
    @GameTest(template=TEMPLATE,timeoutTicks=400)
    public void transformerGearbox24828ActualRuntimeDiagnostic(GameTestHelper h){diagnose(h,ROWS[5]);}
    @GameTest(template=TEMPLATE,timeoutTicks=400)
    public void transformerGearbox24838ActualRuntimeDiagnostic(GameTestHelper h){diagnose(h,ROWS[6]);}
    @GameTest(template=TEMPLATE,timeoutTicks=400)
    public void transformerGearbox24848ActualRuntimeDiagnostic(GameTestHelper h){diagnose(h,ROWS[7]);}
    @GameTest(template=TEMPLATE,timeoutTicks=400)
    public void transformerGearbox24858ActualRuntimeDiagnostic(GameTestHelper h){diagnose(h,ROWS[8]);}
    @GameTest(template=TEMPLATE,timeoutTicks=400)
    public void transformerGearbox24868ActualRuntimeDiagnostic(GameTestHelper h){diagnose(h,ROWS[9]);}
    @GameTest(template=TEMPLATE,timeoutTicks=400)
    public void transformerGearbox24878ActualRuntimeDiagnostic(GameTestHelper h){diagnose(h,ROWS[10]);}
    @GameTest(template=TEMPLATE,timeoutTicks=400)
    public void transformerGearbox24888ActualRuntimeDiagnostic(GameTestHelper h){diagnose(h,ROWS[11]);}
    @GameTest(template=TEMPLATE,timeoutTicks=400)
    public void transformerGearbox24898ActualRuntimeDiagnostic(GameTestHelper h){diagnose(h,ROWS[12]);}

    private static void diagnose(GameTestHelper h,Row row) {
        var actor=actor(h);var r=new Run();var probes=new ArrayList<Probe>();
        int n=0;
        for(var side:Direction.values())for(int sign:new int[]{1,-1})
            probes.add(new Probe(host(h,actor,grid(h,n++,4),row),side,ru(sign*row.high(),1),side==FRONT,"normal-"+side+"-"+sign));
        probes.add(new Probe(host(h,actor,grid(h,n++,4),row),Direction.EAST,new EnergyPacket(StarterEnergyTypes.ELECTRICITY,row.high(),1),false,"wrong-family"));
        probes.add(new Probe(host(h,actor,grid(h,n,4),row),null,ru(row.high(),1),false,"modern-unsided"));
        var toolHost=host(h,actor,at(h,6,28,6),row);
        var knownTransformer=converter(h,actor,at(h,10,28,6),10040);
        var normalRoutes=new ArrayList<Route>();var reverseRoutes=new ArrayList<Route>();var modernRoutes=new ArrayList<Route>();
        Receiver forwardControl=null,reverseControl=null,forwardPartialControl=null,reversePartialControl=null;
        try {
            if(mixerId(row.low())!=0) {
                forwardControl=receiver(h,actor,at(h,10,16,10),BACK,row.low());
                forwardPartialControl=receiver(h,actor,at(h,14,16,10),BACK,row.low());
                normalRoutes.add(route(h,actor,at(h,2,16,2),row,1,false,false));
                normalRoutes.add(route(h,actor,at(h,6,16,2),row,-1,false,false));
                normalRoutes.add(route(h,actor,at(h,2,16,10),row,1,false,true));
                modernRoutes.add(modernWrongRoute(h,actor,at(h,2,16,6),row,1));
                modernRoutes.add(modernWrongRoute(h,actor,at(h,6,16,6),row,-1));
            } else r.block("normal signed four-packet receiver not independently registered/calibrated for Q="+row.low());
        } catch(GameTestAssertException e) {
            r.block("normal independent receiver fixture: "+e.getMessage());normalRoutes.clear();modernRoutes.clear();forwardControl=null;forwardPartialControl=null;
        }
        try {
            if(mixerId(row.high())!=0) {
                reverseControl=receiver(h,actor,at(h,10,28,10),BACK,row.high());
                reversePartialControl=receiver(h,actor,at(h,14,28,10),BACK,row.high());
                reverseRoutes.add(route(h,actor,at(h,2,28,2),row,1,true,false));
                reverseRoutes.add(route(h,actor,at(h,6,28,2),row,-1,true,false));
                reverseRoutes.add(route(h,actor,at(h,2,28,10),row,1,true,true));
            } else r.block("reverse signed one-packet receiver not independently registered/calibrated for H="+row.high());
        } catch(GameTestAssertException e) {
            r.block("reverse independent receiver fixture: "+e.getMessage());reverseRoutes.clear();reverseControl=null;reversePartialControl=null;
        }
        Receiver nc=forwardControl,np=forwardPartialControl,rc=reverseControl,rp=reversePartialControl;
        boolean[] normalReady={false},reverseReady={false},toolReady={false};
        var paidProbes=new ArrayList<Probe>();var modernPaidRoutes=new ArrayList<Route>();var normalPaidRoutes=new ArrayList<Route>();var reversePaidRoutes=new ArrayList<Route>();
        h.startSequence().thenIdle(25).thenExecute(()->{
            // A separately supplied exact ordinary Transformer positively checks the real survival
            // actual packet and tool actions, not a forged item or directly toggled field.
            try {
                toolReady[0]=positiveToolControl(h,actor,knownTransformer);
                if(!toolReady[0])r.block("independent known ordinary Transformer tool control failed");
            } catch(GameTestAssertException e){r.block("independent tool control fixture: "+e.getMessage());}
            verifyFaces(probes.get(0).host(),false,r,"normal");
            for(var p:probes){
                isolated(h,p.host().getBlockPos());
                var x=offer(h,p.host(),p.side(),p.packet());
                System.out.println("B03_GEARBOX_SIDE id="+row.id()+" label="+p.label()+" physicalSide="+p.side()+" expectedSourceLegal="+p.legal()
                    +" simulated="+x.simulated()+" simulationStored="+x.simulationStored()+" actual="+x.actual()+" stored="+x.held());
                long expected=p.legal()?1:0;long held=p.legal()?row.high():0;
                boolean correct=x.simulated()==expected&&x.simulationStored()==0&&x.actual()==expected&&x.held()==held;
                if(p.side()==null){if(!correct)r.modernIssues.add("modern unsided boundary");}
                else r.observe(correct,"normal source admission "+p.label());
                if(x.actual()==1&&x.held()==row.high()) {
                    paidProbes.add(p);if(p.legal())r.legalPaid++;else r.wrongPaid++;
                }
            }
            // Independent direct controls test actual signed whole-packet accumulation
            // and actual paid partial-room baselines before relying on attached targets.
            if(nc!=null&&np!=null){
                normalReady[0]=calibrate(h,nc,row.low(),4)&&calibrateRoom(h,np,row.low(),row.low(),4,true);
                if(!normalReady[0])r.block("normal direct signed or quantization control rejected/incorrect");
            }
            if(rc!=null&&rp!=null){
                reverseReady[0]=calibrate(h,rc,row.high(),1)&&calibrateRoom(h,rp,row.high()/2,row.high(),1,false);
                if(!reverseReady[0])r.block("reverse direct signed or quantization control rejected/incorrect");
            }
            if(normalReady[0])for(var route:normalRoutes)if(route.partial())
                normalReady[0]&=fillRoom(h,route.sink(),row.low(),row.low());
            if(reverseReady[0])for(var route:reverseRoutes)if(route.partial())
                reverseReady[0]&=fillRoom(h,route.sink(),row.high()/2,row.high()/2);
        }).thenIdle(1).thenExecute(()->{
            for(var p:paidProbes){
                boolean clear=p.host().storageEnergy()==0&&p.host().totalEmittedUnits()==0;
                System.out.println("B03_GEARBOX_NO_RECEIVER id="+row.id()+" label="+p.label()+" sourceLegal="+p.legal()+" firstNaturalStored="
                    +p.host().storageEnergy()+" emitted="+p.host().totalEmittedUnits());
                r.observe(clear,"natural no-receiver waste after "+p.label());
                if(clear&&p.legal())r.wastePass++;
            }
            if(r.legalPaid==0)r.block("no genuine source-valid FRONT payment for no-target source waste; modern wrong-port observations separate");
            if(normalReady[0])normalReady[0]=retained(nc,8*row.low(),-1)&&retained(np,np.capacity(),1);
            if(reverseReady[0])reverseReady[0]=retained(rc,2*row.high(),-1)&&retained(rp,rp.capacity()-row.high()/2,1);
            if(nc!=null&&!normalReady[0])r.block("normal receiver natural retention/quantization not established");
            if(rc!=null&&!reverseReady[0])r.block("reverse receiver natural retention/quantization not established");
            if(toolReady[0])observeTargetTool(h,actor,toolHost,row,r);
            else r.block("target reversal tool evidence not independently calibrated");
            if(normalReady[0])for(var route:normalRoutes){
                long initial=route.partial()?route.sink().capacity()-row.low():0;
                if(route.sink().units()!=initial||route.opposite().units()!=0){r.block("normal target baseline not retained "+route.sign()+"/"+route.partial());continue;}
                verifyFaces(route.host(),false,r,"normal-output");
                var x=offer(h,route.host(),route.front(),ru(route.sign()*row.high(),1));
                r.observe(x.simulated()==1&&x.simulationStored()==0&&x.actual()==1&&x.held()==row.high(),"normal output route source FRONT payment");
                if(x.actual()==1&&x.held()==row.high())normalPaidRoutes.add(route);
            }
            if(normalReady[0])for(var route:modernRoutes){
                // A real eligible Mixer is attached on source-invalid FRONT UP; actual lawful
                // FRONT payment must not cause output to that neighbor.
                var paid=offer(h,route.host(),route.front(),ru(route.sign()*row.high(),1));
                r.observe(paid.simulated()==1&&paid.simulationStored()==0&&paid.actual()==1&&paid.held()==row.high(),
                    "wrong-output-face control lawful source FRONT payment");
                if(paid.actual()==1&&paid.held()==row.high())modernPaidRoutes.add(route);
            }
            if(normalReady[0]&&normalPaidRoutes.size()!=normalRoutes.size())
                r.block("normal target legal FRONT output payment/packet granularity not established");
            if(reverseReady[0]&&toolReady[0])for(var route:reverseRoutes){
                long initial=route.partial()?route.sink().capacity()-row.high()/2:0;
                if(route.sink().units()!=initial||route.opposite().units()!=0){r.block("reverse target baseline not retained");continue;}
                if(!toggle(h,actor,route.host(),row,r,"reverse-route")){r.block("reverse target route unavailable after real tool");continue;}
                verifyFaces(route.host(),true,r,"reverse");
                var x=offer(h,route.host(),route.front().getOpposite(),ru(route.sign()*row.low(),4));
                r.observe(x.simulated()==4&&x.simulationStored()==0&&x.actual()==4&&x.held()==row.high(),"reverse four Q same pre-conversion callback");
                if(x.actual()==4&&x.held()==row.high())reversePaidRoutes.add(route);
            }
            if(reverseReady[0]&&reversePaidRoutes.size()!=reverseRoutes.size())r.block("reverse source output/packet granularity not established");
        }).thenIdle(1).thenExecute(()->{
            for(var route:normalPaidRoutes)verifyOutput(row,route,r);
            for(var route:reversePaidRoutes)verifyOutput(row,route,r);
            for(var route:modernPaidRoutes){
                r.observe(route.sink().units()==0&&route.opposite().units()==0&&route.host().storageEnergy()==0
                    &&route.host().totalEmittedUnits()==0,"eligible wrong FRONT neighbor never receives");
                System.out.println("B03_GEARBOX_WRONG_OUTPUT id="+row.id()+" inputSign="+route.sign()
                    +" sourceBackIneligible="+route.opposite().units()+" wrongFrontEligible="+route.sink().units()
                    +" stored="+route.host().storageEnergy()+" emitted="+route.host().totalEmittedUnits());
            }
        }).thenIdle(2).thenExecute(()->{
            for(var p:paidProbes)r.observe(p.host().storageEnergy()==0&&p.host().totalEmittedUnits()==0,"later no-receiver repeat "+p.label());
            for(var route:normalPaidRoutes)verifyNoRepeat(row,route,r);
            for(var route:reversePaidRoutes)verifyNoRepeat(row,route,r);
            // The physical Mixer reports actual accepted direct controls, retained units and sign,
            // not a per-packet trace of a neighbor's emission. Room probes establish physical
            // quantization, but must not be promoted into an exact unseen emitted packet count.
            if(!normalPaidRoutes.isEmpty())r.block("normal emitted packet count not directly observable; signed delta/physical room quantum only");
            if(!reversePaidRoutes.isEmpty())r.block("reverse emitted packet count not directly observable; signed delta/physical room quantum only");
            r.observe(r.legalPaid==2&&r.wrongPaid==0&&r.wastePass==2,"exact signed side payment and natural drain");
            r.observe(toolReady[0],"ordinary physical tool control");
            if(mixerId(row.low())!=0)r.observe(normalReady[0]&&normalPaidRoutes.size()==3
                &&modernPaidRoutes.size()==2&&r.normalSignedMagnitudeObserved==2,"all calibrated normal signed/partial/wrong-output routes");
            if(mixerId(row.high())!=0)r.observe(reverseReady[0]&&reversePaidRoutes.size()==3
                &&r.reverseSignedMagnitudeObserved==2,"all calibrated reversed signed/partial routes");
            String result=!r.issues.isEmpty()?"SOURCE_RED":!r.modernIssues.isEmpty()?"MODERN_BOUNDARY_RED":"PASS_SCOPED";
            System.out.println("B03_GEARBOX_RUNTIME_SUMMARY id="+row.id()+" legalPaid="+r.legalPaid+" wrongPaid="+r.wrongPaid
                +" lawfulWaste="+r.wastePass+" normalSignedMagnitudeObserved="+r.normalSignedMagnitudeObserved+" reverseSignedMagnitudeObserved="+r.reverseSignedMagnitudeObserved
                +" normalReceiverCalibrated="+normalReady[0]+" reverseReceiverCalibrated="+reverseReady[0]
                +" toolControl="+toolReady[0]+" result="+result+" sourceIssues="+r.issues+" modernIssues="+r.modernIssues+" coverageBlocked="+r.blocked);
            if(!r.issues.isEmpty())throw new GameTestAssertException("SOURCE_RED: "+r.issues+"; COVERAGE="+r.blocked);
            if(!r.modernIssues.isEmpty())throw new GameTestAssertException("MODERN_BOUNDARY_RED: "+r.modernIssues);
            for(String gap:r.blocked)if(!gap.startsWith("normal signed four-packet receiver not independently registered/calibrated")
                &&!gap.startsWith("reverse signed one-packet receiver not independently registered/calibrated")
                &&!gap.contains("emitted packet count not directly observable"))
                throw new GameTestAssertException("Unexpected coverage/fixture failure: "+gap);
        }).thenSucceed();
    }

    private static void verifyFaces(EnergyConverterBlockEntity host,boolean reversed,Run r,String label) {
        Direction front=host.getBlockState().getValue(BlockStateProperties.FACING);
        Direction output=reversed?front:front.getOpposite();
        for(var side:Direction.values()){
            boolean actual=host.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION,side);
            r.observe(actual==(side==output),label+" source output face "+side);
            System.out.println("B03_GEARBOX_ADVERTISED id="+((EnergyConverterBlock)host.getBlockState().getBlock()).entry().legacyId()
                +" reversedExpected="+reversed+" side="+side+" actual="+actual);
        }
    }
    private static void verifyOutput(Row row,Route route,Run r){
        long baseline=route.partial()?route.sink().capacity()-(route.reverse()?row.high()/2:row.low()):0;
        long expected=route.partial()?(route.reverse()?0:row.low()):row.high();
        boolean correct=route.sink().units()-baseline==expected&&route.opposite().units()==0
            &&route.host().totalEmittedUnits()==expected&&route.host().storageEnergy()==0
            &&(expected==0||route.sink().sign()==route.sign());
        r.observe(correct,"source paid output "+route.reverse()+"/"+route.partial()+"/"+route.sign());
        if(correct&&!route.partial()){if(route.reverse())r.reverseSignedMagnitudeObserved++;else r.normalSignedMagnitudeObserved++;}
        System.out.println("B03_GEARBOX_OUTPUT id="+row.id()+" reversed="+route.reverse()+" partial="+route.partial()+" sign="+route.sign()
            +" baseline="+baseline+" actualReceiverDelta="+(route.sink().units()-baseline)+" actualSign="+route.sink().sign()
            +" oppositeIneligibleStored="+route.opposite().units()+" actualEmitted="+route.host().totalEmittedUnits()+" sourceStored="+route.host().storageEnergy());
    }
    private static void verifyNoRepeat(Row row,Route route,Run r){
        long baseline=route.partial()?route.sink().capacity()-(route.reverse()?row.high()/2:row.low()):0;
        long expected=route.partial()?(route.reverse()?0:row.low()):row.high();
        r.observe(route.sink().units()==baseline+expected&&route.opposite().units()==0&&route.host().storageEnergy()==0
            &&route.host().totalEmittedUnits()==expected,"later no repeated conversion "+route.reverse()+"/"+route.partial());
    }
    private static Observation offer(GameTestHelper h,EnergyConverterBlockEntity target,Direction side,EnergyPacket packet){
        fixture(target.storageEnergy()==0,"independent clean supplied target "+target.getBlockPos());
        var cap=port(h,target.getBlockPos(),side);
        long sim=cap==null?0:cap.receive(packet,true).acceptedPackets();
        long simulatedStored=target.storageEnergy();
        // A misbehaving simulation is an observed mutation, not a fixture success.
        if(simulatedStored!=0)return new Observation(sim,simulatedStored,-1,simulatedStored);
        long paid=cap==null?0:cap.receive(packet,false).acceptedPackets();
        return new Observation(sim,simulatedStored,paid,target.storageEnergy());
    }
    private static boolean calibrate(GameTestHelper h,Receiver receiver,long size,long count){
        if(receiver.units()!=0)return false;var cap=port(h,receiver.host().getBlockPos(),receiver.input());if(cap==null)return false;
        long sim=cap.receive(ru(size,count),true).acceptedPackets(),before=receiver.units();
        long plus=cap.receive(ru(size,count),false).acceptedPackets(),afterPlus=receiver.units();int plusSign=receiver.sign();
        long minus=cap.receive(ru(-size,count),false).acceptedPackets();
        boolean ok=sim==count&&before==0&&plus==count&&afterPlus==size*count&&plusSign==1&&minus==count
            &&receiver.units()==2*size*count&&receiver.sign()==-1;
        System.out.println("B03_GEARBOX_RECEIVER_CONTROL rated="+receiver.rated()+" size="+size+" count="+count+" plusPaid="+plus
            +" minusPaid="+minus+" actualStored="+receiver.units()+" sign="+receiver.sign()+" valid="+ok);
        return ok;
    }
    private static boolean fillRoom(GameTestHelper h,Receiver r,long size,long room){
        if(r.units()!=0||(r.capacity()-room)%size!=0)return false;
        var cap=port(h,r.host().getBlockPos(),r.input());if(cap==null)return false;
        long count=(r.capacity()-room)/size;
        return cap.receive(ru(size,count),true).acceptedPackets()==count&&r.units()==0
            &&cap.receive(ru(size,count),false).acceptedPackets()==count&&r.units()==r.capacity()-room&&r.sign()==1;
    }
    private static boolean calibrateRoom(GameTestHelper h,Receiver r,long baselineSize,long packetSize,long packetCount,boolean normal){
        long room=normal?packetSize:packetSize/2;
        if(!fillRoom(h,r,baselineSize,room))return false;
        var cap=port(h,r.host().getBlockPos(),r.input());
        long expected=normal?1:0,before=r.units();
        long sim=cap.receive(ru(packetSize,packetCount),true).acceptedPackets();if(r.units()!=before)return false;
        long paid=cap.receive(ru(packetSize,packetCount),false).acceptedPackets();
        boolean ok=sim==expected&&paid==expected&&r.units()==before+expected*packetSize;
        System.out.println("B03_GEARBOX_ROOM_CONTROL rated="+r.rated()+" initialPaidBaseline="+before+" room="+room
            +" offeredPacket="+packetSize+" packetCount="+packetCount+" actual="+paid+" actualStored="+r.units()+" valid="+ok);
        return ok;
    }
    private static boolean retained(Receiver r,long expected,int sign){return r!=null&&r.units()==expected&&r.sign()==sign;}
    private static boolean positiveToolControl(GameTestHelper h,ServerPlayer actor,EnergyConverterBlockEntity target){
        var in=port(h,target.getBlockPos(),FRONT);if(in==null)return false;
        long paid=in.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,32,1),false).acceptedPackets();
        if(paid!=1||target.storageEnergy()!=32)return false;
        var lens=tool("magnifying_glass");var before=target.saveWithoutMetadata(h.getLevel().registryAccess());
        boolean inspected=use(h,actor,target,lens).consumesAction()&&damage(lens)==1&&before.equals(target.saveWithoutMetadata(h.getLevel().registryAccess()));
        var wrench=tool("monkey_wrench");var action=use(h,actor,target,wrench);
        boolean valid=inspected&&action.consumesAction()&&damage(wrench)==100&&target.storageEnergy()==0
            &&target.emitsEnergyTo(StarterEnergyTypes.ELECTRICITY,FRONT);
        System.out.println("B03_GEARBOX_TOOL_POSITIVE paidEU="+paid+" magnifierWear="+damage(lens)+" wrenchWear="+damage(wrench)
            +" clear="+target.storageEnergy()+" actualValid="+valid);
        return valid;
    }
    private static void observeTargetTool(GameTestHelper h,ServerPlayer actor,EnergyConverterBlockEntity target,Row row,Run r){
        var paid=offer(h,target,FRONT,ru(row.high(),1));
        r.observe(paid.actual()==1&&paid.held()==row.high(),"actual source-normal FRONT tool clearing prerequisite");
        boolean sourcePaid=paid.actual()==1&&paid.held()==row.high();
        if(!sourcePaid&&target.storageEnergy()==0)paid=offer(h,target,BACK,ru(row.high(),1));
        System.out.println("B03_GEARBOX_TOOL_PREPAY id="+row.id()+" sourceLegal="+sourcePaid+" actualHeld="+target.storageEnergy());
        var lens=tool("magnifying_glass");var before=target.saveWithoutMetadata(h.getLevel().registryAccess());
        var inspected=use(h,actor,target,lens);
        r.observe(inspected.consumesAction()&&damage(lens)==1&&before.equals(target.saveWithoutMetadata(h.getLevel().registryAccess())),
            "source magnifier true cost1 without mutation");
        if(toggle(h,actor,target,row,r,"isolated")){
            verifyFaces(target,true,r,"reversed isolated");
            if(!sourcePaid)r.block("paid-buffer clear from source-correct FRONT not obtainable");
            target.setMachineOn(false);
            var cap=port(h,target.getBlockPos(),BACK);
            long stopped=cap==null?0:cap.receive(ru(row.low(),4),false).acceptedPackets();
            r.observe(stopped==0&&target.storageEnergy()==0,"actual stopped reversed input no debit");
            target.setMachineOn(true);
            // Reconstruct only a truly switched, paid tool-produced state.
            var pos=target.getBlockPos();var saved=target.saveWithoutMetadata(h.getLevel().registryAccess());
            h.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
            var restored=host(h,actor,pos,row);
            restored.loadAdditional(saved,h.getLevel().registryAccess());
            verifyFaces(restored,true,r,"actual reconstructed reverse");
            r.observe(saved.equals(restored.saveWithoutMetadata(h.getLevel().registryAccess())),"actual same-identity reconstructed reverse snapshot");
            for(var side:Direction.values())if(side!=BACK){
                var q=port(h,pos,side);long sim=q==null?0:q.receive(ru(row.low(),4),true).acceptedPackets();
                r.observe(sim==0&&restored.storageEnergy()==0,"reversed wrong side simulation "+side);
            }
        } else {
            r.block("source reversed legal admission/reconstruction unavailable after actual tool failure");
            if(!sourcePaid)r.block("source-correct paid storage clear not observed");
        }
    }
    private static boolean toggle(GameTestHelper h,ServerPlayer actor,EnergyConverterBlockEntity host,Row row,Run r,String label){
        var wrench=tool("monkey_wrench");long before=host.storageEnergy(),emitted=host.totalEmittedUnits();
        Direction front=host.getBlockState().getValue(BlockStateProperties.FACING);
        boolean oldFront=host.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION,front),oldBack=host.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION,front.getOpposite());
        var action=use(h,actor,host,wrench);
        boolean paid=action.consumesAction()&&damage(wrench)==100&&host.storageEnergy()==0&&host.totalEmittedUnits()==emitted
            &&host.getBlockState().getValue(BlockStateProperties.FACING)==front;
        boolean switched=paid&&!oldFront&&oldBack&&host.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION,front)
            &&!host.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION,front.getOpposite());
        r.observe(switched,"actual paid monkeywrench direction/clear "+label);
        System.out.println("B03_GEARBOX_TOOL id="+row.id()+" label="+label+" result="+action+" wear="+damage(wrench)
            +" priorStored="+before+" actualStored="+host.storageEnergy()+" oldFront="+oldFront+" oldBack="+oldBack+" toolPaid="+paid+" switched="+switched);
        return switched;
    }
    static ItemInteractionResult use(GameTestHelper h,ServerPlayer p,EnergyConverterBlockEntity host,ItemStack stack){
        var pos=host.getBlockPos();p.setPos(pos.getCenter().add(2,0,0));p.setItemInHand(InteractionHand.MAIN_HAND,stack);
        fixture(p.mayBuild()&&!p.isCreative()&&p.getMainHandItem()==stack,"actual physical held tool");
        return h.getLevel().getBlockState(pos).useItemOn(stack,h.getLevel(),p,InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(.5,0,0),Direction.EAST,pos,false));
    }
    static ItemStack tool(String name){
        var key=ResourceLocation.parse("gt6modern:standalone_tool_"+name);var item=BuiltInRegistries.ITEM.get(key);
        fixture(BuiltInRegistries.ITEM.getKey(item).equals(key),"actual registered "+name);
        var stack=new ItemStack(item);
        ToolItemStateAdapter.write(stack,new ToolItemState(1,MaterialId.gt6Modern("steel"),MaterialId.gt6Modern("steel"),100000,0,0,0,0,"default"));
        return stack;
    }
    static long damage(ItemStack stack){return ToolItemStateAdapter.read(stack).map(ToolItemState::damage).orElse(-1L);}
    private static Route route(GameTestHelper h,ServerPlayer actor,BlockPos pos,Row row,int sign,boolean reverse,boolean partial){
        // Mixer source energy mask is SBIT_D. Orient normal source FRONT DOWN (BACK UP),
        // reversed source FRONT UP, so legal output in either mode reaches a real DOWN port.
        Direction front=reverse?FRONT:BACK;
        var host=host(h,actor,pos,row,front);
        long rating=reverse?row.high():row.low();
        var sink=receiver(h,actor,pos.above(),BACK,rating);
        var wrong=receiver(h,actor,pos.below(),FRONT,rating);
        return new Route(host,sink,wrong,front,sign,reverse,partial);
    }
    private static Route modernWrongRoute(GameTestHelper h,ServerPlayer actor,BlockPos pos,Row row,int sign){
        var host=host(h,actor,pos,row,FRONT);
        var wrongFrontEligible=receiver(h,actor,pos.above(),BACK,row.low());
        var sourceBackIneligible=receiver(h,actor,pos.below(),FRONT,row.low());
        return new Route(host,wrongFrontEligible,sourceBackIneligible,FRONT,sign,false,false);
    }
    private static int mixerId(long rating){return rating==32?20181:rating==128?20182:rating==512?20183:rating==2048?20184:0;}
    private static Receiver receiver(GameTestHelper h,ServerPlayer actor,BlockPos pos,Direction input,long rating){
        int id=mixerId(rating);fixture(id!=0,"actual registered calibrated RU receiver rating");
        var block=machine("basic_processing",id);place(h,actor,pos,input.getOpposite(),block);
        fixture(h.getLevel().getBlockEntity(pos) instanceof MachineBlockEntity,"real receiver block entity");
        var host=(MachineBlockEntity)h.getLevel().getBlockEntity(pos);
        fixture(host.entry().legacyId()==id&&host.basicProcessing()!=null
            &&host.basicProcessing().config().acceptedEnergyType().equals(StarterEnergyTypes.KINETIC_ROTATION)
            &&host.basicProcessing().config().recommendedInputUnits()==rating
            &&host.basicProcessing().energyBuffer().storedUnits()==0,"actual receiver identity/rating/empty buffer");
        fixture(host.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING)==Direction.NORTH,"actual horizontal Mixer facing");
        fixture((port(h,pos,input)!=null)==(input==BACK),"actual physical Mixer DOWN-only receiver capability "+input);
        return new Receiver(host,input,rating);
    }
    static EnergyConverterBlockEntity host(GameTestHelper h,ServerPlayer actor,BlockPos pos,Row row){
        return host(h,actor,pos,row,FRONT);
    }
    static EnergyConverterBlockEntity host(GameTestHelper h,ServerPlayer actor,BlockPos pos,Row row,Direction front){
        var host=converter(h,actor,pos,row.id(),front);
        fixture(((EnergyConverterBlock)host.getBlockState().getBlock()).entry().legacyClass().equals("MultiTileEntityTransformerRotation")
            &&host.inputRecommended()==row.high()&&host.storageCapacity()==2*row.high(),"actual source Transformer Gearbox rating/identity");
        return host;
    }
    private static EnergyConverterBlockEntity converter(GameTestHelper h,ServerPlayer actor,BlockPos pos,int id){
        return converter(h,actor,pos,id,FRONT);
    }
    private static EnergyConverterBlockEntity converter(GameTestHelper h,ServerPlayer actor,BlockPos pos,int id,Direction front){
        var block=machine("energy_converter",id);place(h,actor,pos,front,block);
        fixture(h.getLevel().getBlockEntity(pos) instanceof EnergyConverterBlockEntity
            &&block instanceof EnergyConverterBlock cb&&cb.entry().legacyId()==id,"actual converter physical ID "+id);
        return (EnergyConverterBlockEntity)h.getLevel().getBlockEntity(pos);
    }
    private static Block machine(String family,int id){
        var key=ResourceLocation.parse("gt6modern:machine/"+family+"/"+id);var b=BuiltInRegistries.BLOCK.get(key);
        fixture(BuiltInRegistries.BLOCK.getKey(b).equals(key),"actual registered physical machine "+key);return b;
    }
    private static void place(GameTestHelper h,ServerPlayer actor,BlockPos pos,Direction front,Block block){
        var support=pos.relative(front);var stack=new ItemStack(block.asItem());
        fixture(h.getLevel().getBlockState(pos).isAir()&&h.getLevel().getBlockState(support).isAir()
            &&!stack.isEmpty()&&stack.getCount()==1,"independent physical fixture cell "+pos+"/"+support);
        h.getLevel().setBlockAndUpdate(support,Blocks.STONE.defaultBlockState());
        double zOffset=pos.getZ()-at(h,0,0,0).getZ()>=13?-2:2;
        actor.setPos(pos.getCenter().add(0,0,zOffset));actor.setYRot(0);actor.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var clicked=front.getOpposite();var hit=new BlockHitResult(Vec3.atCenterOf(support).add(clicked.getStepX()*.5,
            clicked.getStepY()*.5,clicked.getStepZ()*.5),clicked,support,false);
        fixture(stack.getItem() instanceof BlockItem&&((BlockItem)stack.getItem()).place(new BlockPlaceContext(actor,
            InteractionHand.MAIN_HAND,stack,hit)).consumesAction()&&stack.isEmpty()&&actor.getMainHandItem().isEmpty(),"actual survival placement 1 to 0");
        h.getLevel().setBlockAndUpdate(support,Blocks.AIR.defaultBlockState());var state=h.getLevel().getBlockState(pos);
        fixture(state.getBlock()==block,"actual physical registered block");
        if(block instanceof EnergyConverterBlock)fixture(state.getValue(BlockStateProperties.FACING)==front,"actual six-way converter orientation");
        else if(block instanceof MachineBlock)fixture(state.getValue(BlockStateProperties.HORIZONTAL_FACING)==Direction.NORTH,"actual horizontal Mixer orientation");
        else fixture(false,"unsupported physical placement family");
    }
    static ServerPlayer actor(GameTestHelper h){
        var actor=B04FilterTestSupport.player(h,at(h,1,1,1));
        h.testInfo.addListener(new GameTestListener(){
            private ServerPlayer owned=actor;
            private void release(){if(owned!=null){GameTestPlayers.release(owned);owned=null;}}
            @Override public void testStructureLoaded(GameTestInfo info){}
            @Override public void testPassed(GameTestInfo info,GameTestRunner runner){release();}
            @Override public void testFailed(GameTestInfo info,GameTestRunner runner){release();}
            @Override public void testAddedForRerun(GameTestInfo oldInfo,GameTestInfo newInfo,GameTestRunner runner){release();}
        });
        fixture(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()&&actor.connection!=null&&actor.mayBuild(),"actual connected survival actor");
        return actor;
    }
    static void isolated(GameTestHelper h,BlockPos pos){
        for(var side:Direction.values())fixture(h.getLevel().hasChunkAt(pos.relative(side))&&h.getLevel().getBlockState(pos.relative(side)).isAir(),"actual isolated no-receiver physical cell "+pos+"/"+side);
    }
    static Gt6EnergyHandler port(GameTestHelper h,BlockPos pos,Direction side){
        return h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side);
    }
    static EnergyPacket ru(long signed,long count){return new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,signed,count);}
    private static BlockPos grid(GameTestHelper h,int n,int y){return at(h,2+4*(n%4),y,2+4*(n/4));}
    static BlockPos at(GameTestHelper h,int x,int y,int z){return h.absolutePos(new BlockPos(x,y,z));}
    static void fixture(boolean ok,String text){if(!ok)throw new GameTestAssertException("FIXTURE_OR_COVERAGE_BLOCKED: "+text);}
}
