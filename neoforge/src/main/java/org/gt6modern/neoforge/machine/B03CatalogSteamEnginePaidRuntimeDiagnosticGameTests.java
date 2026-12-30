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
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.fluid.Gt6Fluids;

/** Supplied catalog piston-engine diagnosis, distinct from the dedicated Bronze alias. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03CatalogSteamEnginePaidRuntimeDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.airexplosion";
    private static final Direction FRONT=Direction.NORTH,REAR=Direction.SOUTH;
    private static final String PREFIX="B03_CATALOG_STEAM";
    private record Source(int id,int q,int efficiency) {
        int oneBatchKu(){return 100*efficiency/10000;}
        int steamCapacity(){return 400*q;}
        long energyCapacity(){return 2000L*q;}
    }
    private record Hammer(long energy,boolean pullingBack) {}
    private record FluidReading(int count,long capacity,long steam,long allFluid) {}
    private record Admission(boolean exposed,int simulated,int actual,FluidReading before,FluidReading afterSim,FluidReading after) {}
    private record WrongFluid(MachineBlockEntity source,Direction side,boolean water) {}
    private record WrongEnergy(MachineBlockEntity source,Direction side,EnergyPacket packet) {}

    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngineDedicatedBronzeControl(GameTestHelper h) {
        var actor=B04FilterTestSupport.player(h,at(h,2,2,2));
        BronzeSteamEngineBlockEntity bronze;
        try {
            var pos=at(h,4,4,4);
            var placed=place(h,actor,pos,block("bronze_steam_engine"),FRONT,true);
            require(placed instanceof BronzeSteamEngineBlockEntity,"dedicated Bronze block entity");
            bronze=(BronzeSteamEngineBlockEntity)placed;
            isolated(h,pos);
        } finally { B04FilterTestSupport.closePlayer(actor); }
        var cap=fluid(h,bronze.getBlockPos(),REAR);
        require(cap!=null,"dedicated Bronze physical rear capability");
        var first=admit(cap,steam(199));
        require(first.simulated()==199&&first.actual()==199&&first.before().equals(first.afterSim())
            &&first.after().steam()==199,"dedicated Bronze actual rear 199");
        h.startSequence().thenIdle(5).thenExecute(()->{
            require(bronze.observedServerTicks()>0&&bronze.engine().steamTank().amountMb()==199
                &&bronze.engine().storedKineticUnits()==0&&bronze.engine().condensateTank().amountMb()==0,
                "dedicated Bronze natural subbatch");
            var last=admit(cap,steam(1));
            require(last.simulated()==1&&last.actual()==1&&last.before().equals(last.afterSim())
                &&last.after().steam()==200,"dedicated Bronze paid final 1");
        }).thenIdle(5).thenExecute(()->{
            long retained=bronze.engine().storedKineticUnits();
            long left=bronze.engine().steamTank().amountMb(),condensate=bronze.engine().condensateTank().amountMb();
            log("CONTROL_BRONZE paid=199+1 storedKU="+retained+" steamLeft="+left+" condensate="+condensate
                +" naturalTicks="+bronze.observedServerTicks());
            require(retained==50&&left==0&&condensate==1,"dedicated Bronze real conversion");
            log("CONTROL_PASS dedicated_bronze");
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngineNativeHammerControl(GameTestHelper h) {
        var actor=B04FilterTestSupport.player(h,at(h,2,2,2));
        AutoToolBlockEntity plus,minus;
        try {plus=hammer(h,actor,at(h,4,4,4));minus=hammer(h,actor,at(h,10,4,4));}
        finally { B04FilterTestSupport.closePlayer(actor); }
        for(var host:List.of(plus,minus)) {
            var p=nativePort(h,host.getBlockPos(),REAR);
            long size=host==plus?1:-1;
            require(p!=null&&p.acceptsEnergyType(StarterEnergyTypes.KINETIC_PUSH),"Hammer actual rear KU capability");
            var initial=hammerReading(h,host);
            require(initial.energy()==0&&!initial.pullingBack(),"separate fresh Hammer control");
            var sim=p.receive(ku(size),true);
            require(sim.acceptedPackets()==1&&!sim.overcharged()&&initial.equals(hammerReading(h,host)),"Hammer size1 simulation nonmutating");
            var actual=p.receive(ku(size),false);var after=hammerReading(h,host);
            log("CONTROL_HAMMER size="+size+" simulated="+sim.acceptedPackets()+" accepted="+actual.acceptedPackets()+" before="+initial+" immediate="+after);
            require(actual.acceptedPackets()==1&&!actual.overcharged()&&after.energy()==(size>0?1:0)
                &&after.pullingBack()==(size<0),"Hammer real signed size1 control");
        }
        h.startSequence().thenIdle(6).thenExecute(()->{
            require(hammerReading(h,plus).energy()==1&&!hammerReading(h,plus).pullingBack()
                &&hammerReading(h,minus).energy()==0&&hammerReading(h,minus).pullingBack(),
                "independent natural retained positive and negative phase-only");
            log("CONTROL_PASS native_hammer plusStored=1 negativeStored=0 negativePhase=true");
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1300ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1300,8,3000));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1301ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1301,10,4000));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1302ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1302,12,5000));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1312ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1312,12,5000));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1313ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1313,14,5000));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1309ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1309,12,5000));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1303ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1303,8,6400));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1310ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1310,8,6450));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1304ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1304,16,5000));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1311ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1311,32,6200));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1305ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1305,48,6300));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1306ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1306,56,5800));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1307ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1307,64,5800));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1308ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1308,64,6000));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1350ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1350,32,3000));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1351ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1351,40,4000));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1352ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1352,48,5000));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1362ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1362,48,5000));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1363ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1363,56,5000));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1359ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1359,48,5000));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1353ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1353,32,6400));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1360ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1360,32,6450));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1354ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1354,64,5000));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1361ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1361,128,6200));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1355ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1355,192,6300));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1356ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1356,224,5800));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1357ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1357,256,5800));}
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void catalogSteamEngine1358ActualSuppliedDiagnostic(GameTestHelper h){diagnose(h,new Source(1358,256,6000));}

    private static void diagnose(GameTestHelper h,Source s) {
        var red=new ArrayList<String>();var blocked=new ArrayList<String>();
        var wrongFluids=new ArrayList<WrongFluid>();var wrongEnergy=new ArrayList<WrongEnergy>();
        var actor=B04FilterTestSupport.player(h,at(h,2,2,2));
        MachineBlockEntity empty,adjacent,paid;
        AutoToolBlockEntity receiver=null; IFluidHandler sideDrum=null;
        try {
            require(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()
                &&actor.connection!=null&&actor.mayBuild(),"ordinary connected survival actor");
            empty=source(h,actor,at(h,4,4,4),s);
            adjacent=source(h,actor,at(h,10,4,5),s);
            paid=source(h,actor,at(h,4,10,4),s);
            try {
                receiver=hammer(h,actor,adjacent.getBlockPos().relative(FRONT));
                require(nativePort(h,receiver.getBlockPos(),REAR)!=null&&hammerReading(h,receiver).energy()==0,
                    "actual fresh neighboring Hammer");
            } catch(GameTestAssertException e) {blocked.add("front receiver fixture: "+e.getMessage());receiver=null;}
            int i=0;
            for(var side:Direction.values())if(side!=REAR)
                wrongFluids.add(new WrongFluid(source(h,actor,grid(h,i++),s),side,false));
            wrongFluids.add(new WrongFluid(source(h,actor,grid(h,i++),s),REAR,true));
            for(var side:Direction.values())wrongEnergy.add(new WrongEnergy(source(h,actor,grid(h,i++),s),side,ku(1)));
            wrongEnergy.add(new WrongEnergy(source(h,actor,grid(h,i++),s),REAR,new EnergyPacket(StarterEnergyTypes.ELECTRICITY,1,1)));
            // Conditional physical condensate recipient; calibration never uses the target tank.
            var candidateRear=fluid(h,paid.getBlockPos(),REAR);
            if(candidateRear!=null&&candidateRear.fill(steam(199),IFluidHandler.FluidAction.SIMULATE)==199) {
                try {
                    var calibration=place(h,actor,at(h,10,10,10),block("machine/fluid_tank/32102"),Direction.DOWN,false);
                    require(calibration instanceof BronzeDrumBlockEntity,"real independent Bronze drum");
                    var direct=fluid(h,calibration.getBlockPos(),Direction.WEST);
                    require(direct!=null&&direct.fill(distilled(1),IFluidHandler.FluidAction.SIMULATE)==1
                        &&direct.getFluidInTank(0).isEmpty()&&direct.fill(distilled(1),IFluidHandler.FluidAction.EXECUTE)==1,
                        "genuine independently paid distilled receiver");
                    var recovered=direct.drain(distilled(1),IFluidHandler.FluidAction.EXECUTE);
                    require(recovered.getAmount()==1&&recovered.getFluid()==Gt6Fluids.DISTILLED_WATER.get()
                        &&direct.getFluidInTank(0).isEmpty(),"independent distilled recovery");
                    var installed=place(h,actor,paid.getBlockPos().east(),block("machine/fluid_tank/32102"),Direction.DOWN,false);
                    require(installed instanceof BronzeDrumBlockEntity,"real side Bronze drum");
                    sideDrum=fluid(h,installed.getBlockPos(),Direction.WEST);
                    require(sideDrum!=null&&sideDrum.getFluidInTank(0).isEmpty(),"empty actual side drum");
                } catch(GameTestAssertException e){blocked.add("condensate recipient: "+e.getMessage());sideDrum=null;}
            }
        } finally { B04FilterTestSupport.closePlayer(actor); }
        final AutoToolBlockEntity sink=receiver;final IFluidHandler drum=sideDrum;
        final IFluidHandler rear=fluid(h,paid.getBlockPos(),REAR);
        final long emptyStart=stored(empty),adjacentStart=stored(adjacent),paidStart=stored(paid);
        final long startTick=empty.observedServerTicks(),sinkStart=sink==null?0:hammerReading(h,sink).energy();
        require(emptyStart==0&&adjacentStart==0&&paidStart==0&&sinkStart==0,"fresh observed pre-tick storage");
        long[] cumulativeEmission={0,0};boolean[] sinkMoved={false};
        var initial=admit(rear,steam(199));
        log("REAR199 id="+s.id()+" "+initial+" sourceExpectedCapacity="+s.steamCapacity()
            +" observedEnergyCapacity="+paid.energyState().capacityUnits()+" expectedEnergyCapacity="+s.energyCapacity());
        check(red,paid.energyState().capacityUnits()==s.energyCapacity(),"kinetic storage capacity mismatch");
        check(red,initial.exposed()&&initial.before().count()==1&&initial.before().capacity()==s.steamCapacity(),
            "rear inlet absent or source steam tank capacity mismatch");
        check(red,initial.simulated()==199&&initial.actual()==199&&initial.before().equals(initial.afterSim())
            &&initial.after().steam()-initial.before().steam()==199,"actual rear steam199 admission/storage");
        var seq=h.startSequence();
        for(int i=0;i<6;i++)seq.thenIdle(1).thenExecute(()->{
            cumulativeEmission[0]+=empty.lastEmittedUnits();cumulativeEmission[1]+=adjacent.lastEmittedUnits();
            if(sink!=null&&hammerReading(h,sink).energy()>sinkStart)sinkMoved[0]=true;
        });
        long[] subbatchKu={0};boolean[] fullPaid={false};
        seq.thenExecute(()->{
            long ticks=empty.observedServerTicks()-startTick;require(ticks>=5,"actual natural ticks");
            long e=stored(empty),a=stored(adjacent);var hr=sink==null?null:hammerReading(h,sink);
            log("NO_FUEL id="+s.id()+" naturalTicks="+ticks+" isolatedStored="+e+" adjacentStored="+a
                +" isolatedReportedEmissionSum="+cumulativeEmission[0]+" adjacentReportedEmissionSum="+cumulativeEmission[1]
                +" actualFrontHammer="+hr+" anyPositiveReceiverDelta="+sinkMoved[0]);
            check(red,e==emptyStart&&cumulativeEmission[0]==0,"isolated no-steam storage/emission changed");
            check(red,a==adjacentStart&&cumulativeEmission[1]==0,"adjacent no-steam storage/emission changed");
            if(sink!=null)check(red,!sinkMoved[0]&&hr.energy()==sinkStart&&!hr.pullingBack(),"actual no-fuel receiver changed");
            if(initial.actual()==199&&initial.after().steam()-initial.before().steam()==199) {
                subbatchKu[0]=stored(paid);long subbatchSteam=read(rear).steam();
                log("SUBBATCH id="+s.id()+" steam="+subbatchSteam+" KU="+subbatchKu[0]);
                check(red,subbatchSteam==199&&subbatchKu[0]==paidStart,"199mB subbatch changed before complete payment");
                if(subbatchSteam==199) {
                    var last=admit(rear,steam(1));log("REAR1 id="+s.id()+" "+last);
                    fullPaid[0]=last.simulated()==1&&last.actual()==1&&last.before().equals(last.afterSim())&&last.after().steam()==200;
                    check(red,fullPaid[0],"real last 1mB admission/storage");
                }
            }
            for(var w:wrongFluids) {
                var ad=admit(fluid(h,w.source().getBlockPos(),w.side()),w.water()?new FluidStack(Fluids.WATER,1):steam(1));
                log("WRONG_FLUID id="+s.id()+" side="+w.side()+" water="+w.water()+" "+ad);
                check(red,ad.simulated()==0&&ad.actual()==0&&ad.before().equals(ad.afterSim())&&ad.before().equals(ad.after()),
                    "wrong fluid or face accepted "+w.side()+" water="+w.water());
            }
            for(var w:wrongEnergy) {
                var p=nativePort(h,w.source().getBlockPos(),w.side());long before=stored(w.source()),nativeBefore=savedNative(h,w.source());
                var simulated=p==null?null:p.receive(w.packet(),true);long afterSim=stored(w.source()),nativeAfterSim=savedNative(h,w.source());
                var executed=p==null?null:p.receive(w.packet(),false);long after=stored(w.source()),nativeAfter=savedNative(h,w.source());
                long sim=simulated==null?0:simulated.acceptedPackets(),actual=executed==null?0:executed.acceptedPackets();
                log("WRONG_ENERGY id="+s.id()+" side="+w.side()+" family="+w.packet().energyType()
                    +" exposed="+(p!=null)+" sim="+simulated+" actual="+executed+" generatorStorage="+before+"/"+afterSim+"/"+after
                    +" savedNativeBuffer="+nativeBefore+"/"+nativeAfterSim+"/"+nativeAfter);
                check(red,sim==0&&actual==0&&before==afterSim&&before==after&&nativeBefore==nativeAfterSim&&nativeBefore==nativeAfter,
                    "source emitted-only native input "+w.side()+" "+w.packet().energyType());
            }
        }).thenIdle(5).thenExecute(()->{
            if(fullPaid[0]) {
                long left=read(rear).steam(),held=stored(paid),consumed=200-left;
                int expected=s.oneBatchKu();
                boolean backgroundClean=stored(empty)==emptyStart&&cumulativeEmission[0]==0;
                log("PAID_BATCH id="+s.id()+" admitted=200 observedConsumed="+consumed+" left="+left
                    +" storedKU="+held+" deltaAfterLastPayment="+(held-subbatchKu[0])+" expected="+expected
                    +" noFuelControlClean="+backgroundClean+" emittedLast="+paid.lastEmittedUnits());
                check(red,left==0,"paid one-batch observed steam consumption");
                if(backgroundClean)check(red,held-subbatchKu[0]==expected&&paid.lastEmittedUnits()==0,"paid one-batch KU conversion");
                else blocked.add("paid KU attribution: fuel-independent background was not zero");
                if(drum!=null) {
                    var got=drum.drain(distilled(1),IFluidHandler.FluidAction.EXECUTE);
                    log("CONDENSATE id="+s.id()+" independently calibrated sideReceived="+got.getAmount()
                        +" fluidCorrect="+(got.getFluid()==Gt6Fluids.DISTILLED_WATER.get())+" remaining="+drum.getFluidInTank(0));
                    check(red,got.getAmount()==1&&got.getFluid()==Gt6Fluids.DISTILLED_WATER.get()
                        &&drum.getFluidInTank(0).isEmpty(),"actual side condensate recovery");
                } else blocked.add("paid condensate independent recipient unavailable");
                log("CONNECTED_PHASE_DEFERRED id="+s.id()+" one batch below active source threshold");
            } else blocked.add("paid conversion/condensate/connected signed phase not run: real complete rear payment not established");
            if(!red.isEmpty())log("SOURCE_BOUNDARY_RED id="+s.id()+" issues="+red+" coverage="+blocked);
            else if(!blocked.isEmpty())log("COVERAGE_BLOCKED id="+s.id()+" observed boundaries clean, coverage="+blocked);
            else log("PASS id="+s.id()+" measured boundaries only");
            if(!red.isEmpty())throw new GameTestAssertException("SOURCE_BOUNDARY_RED: "+red);
            if(!blocked.isEmpty())throw new GameTestAssertException("COVERAGE_BLOCKED: "+blocked);
        }).thenSucceed();
    }

    private static BlockPos grid(GameTestHelper h,int i){return at(h,3+5*(i%3),17+6*(i/6),3+7*((i/3)%2));}
    private static BlockPos at(GameTestHelper h,int x,int y,int z){return h.absolutePos(new BlockPos(x,y,z));}
    private static Block block(String id) {
        var key=ResourceLocation.parse("gt6modern:"+id);var b=BuiltInRegistries.BLOCK.get(key);
        require(BuiltInRegistries.BLOCK.getKey(b).equals(key),"actual registered block "+key);return b;
    }
    private static MachineBlockEntity source(GameTestHelper h,ServerPlayer actor,BlockPos pos,Source s) {
        var be=place(h,actor,pos,block("machine/steam_engine/"+s.id()),FRONT,true);
        require(be instanceof MachineBlockEntity,"actual catalog source block entity "+s.id());
        var machine=(MachineBlockEntity)be;
        require(machine.entry().legacyId()==s.id()&&machine.entry().legacyClass().equals("MultiTileEntityEngineSteam"),"exact source identity "+s.id());
        isolated(h,pos);return machine;
    }
    private static AutoToolBlockEntity hammer(GameTestHelper h,ServerPlayer actor,BlockPos pos) {
        var be=place(h,actor,pos,block("machine/autotool/15001"),FRONT,true);
        require(be instanceof AutoToolBlockEntity,"registered Hammer15001 block entity");return (AutoToolBlockEntity)be;
    }
    private static BlockEntity place(GameTestHelper h,ServerPlayer actor,BlockPos pos,Block b,Direction supportSide,boolean oriented) {
        var support=pos.relative(supportSide);
        require(h.getLevel().hasChunkAt(pos)&&h.getLevel().hasChunkAt(support)&&h.getLevel().getBlockState(pos).isAir()
            &&h.getLevel().getBlockState(support).isAir(),"loaded unobstructed supplied placement at "+pos);
        var stack=new ItemStack(b.asItem());require(stack.getCount()==1&&stack.getItem() instanceof BlockItem,"actual supplied registry BlockItem");
        h.getLevel().setBlockAndUpdate(support,Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(0,0,2));actor.setYRot(0);actor.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var clicked=supportSide.getOpposite();
        var hit=new BlockHitResult(Vec3.atCenterOf(support).add(clicked.getStepX()*.5,clicked.getStepY()*.5,
            clicked.getStepZ()*.5),clicked,support,false);
        boolean consumed=false;
        try {consumed=((BlockItem)stack.getItem()).place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,stack,hit)).consumesAction();}
        finally {h.getLevel().setBlockAndUpdate(support,Blocks.AIR.defaultBlockState());}
        var state=h.getLevel().getBlockState(pos);
        log("PLACEMENT registry="+BuiltInRegistries.BLOCK.getKey(b)+" pos="+pos+" accepted="+consumed+" stackLeft="+stack.getCount()+" actual="+state);
        require(consumed&&stack.isEmpty()&&actor.getMainHandItem().isEmpty()&&state.getBlock()==b
            &&(!oriented||matchesFront(state)),"actual paid registry placement/orientation "+pos);
        return h.getLevel().getBlockEntity(pos);
    }
    private static boolean matchesFront(net.minecraft.world.level.block.state.BlockState state) {
        Block block=state.getBlock();
        if(block instanceof AutoToolBlock) {
            return state.hasProperty(BlockStateProperties.FACING)&&state.getValue(BlockStateProperties.FACING)==FRONT;
        }
        if(block instanceof BronzeSteamEngineBlock||block instanceof MachineBlock) {
            return state.hasProperty(HorizontalDirectionalBlock.FACING)&&state.getValue(HorizontalDirectionalBlock.FACING)==FRONT;
        }
        return false;
    }
    private static void isolated(GameTestHelper h,BlockPos pos) {
        for(var side:Direction.values())require(h.getLevel().hasChunkAt(pos.relative(side))
            &&h.getLevel().getBlockState(pos.relative(side)).isAir(),"actual isolated cell "+pos+" "+side);
    }
    private static long stored(MachineBlockEntity host){return host.energyState().storedUnits();}
    private static long savedNative(GameTestHelper h,MachineBlockEntity host){
        var tag=host.saveWithoutMetadata(h.getLevel().registryAccess()).getCompound("gt6modern_machine").getCompound("energy");
        return tag.contains("stored_units",Tag.TAG_LONG)?tag.getLong("stored_units"):-1;
    }
    private static Hammer hammerReading(GameTestHelper h,AutoToolBlockEntity host) {
        var tag=host.saveWithoutMetadata(h.getLevel().registryAccess()).getCompound("gt6modern_auto_tool");
        require(tag.contains("energy",Tag.TAG_LONG)&&tag.contains("pulling_back",Tag.TAG_BYTE),"actual Hammer saved types");
        return new Hammer(tag.getLong("energy"),tag.getBoolean("pulling_back"));
    }
    private static IFluidHandler fluid(GameTestHelper h,BlockPos p,Direction side){return h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,p,side);}
    private static Gt6EnergyHandler nativePort(GameTestHelper h,BlockPos p,Direction side){return h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,p,side);}
    private static EnergyPacket ku(long size){return new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH,size,1);}
    private static FluidStack steam(int n){return new FluidStack(Gt6Fluids.STEAM.get(),n);}
    private static FluidStack distilled(int n){return new FluidStack(Gt6Fluids.DISTILLED_WATER.get(),n);}
    private static FluidReading read(IFluidHandler cap){
        if(cap==null)return new FluidReading(0,0,0,0);
        long capacity=0,held=0,all=0;
        for(int i=0;i<cap.getTanks();i++){capacity+=cap.getTankCapacity(i);var s=cap.getFluidInTank(i);
            all+=s.getAmount();if(s.getFluid()==Gt6Fluids.STEAM.get())held+=s.getAmount();}
        return new FluidReading(cap.getTanks(),capacity,held,all);
    }
    private static Admission admit(IFluidHandler cap,FluidStack offer){
        var before=read(cap);int sim=cap==null?0:cap.fill(offer.copy(),IFluidHandler.FluidAction.SIMULATE);
        var afterSim=read(cap);int actual=cap==null?0:cap.fill(offer.copy(),IFluidHandler.FluidAction.EXECUTE);
        return new Admission(cap!=null,sim,actual,before,afterSim,read(cap));
    }
    private static void check(List<String> list,boolean pass,String msg){if(!pass)list.add(msg);}
    private static void require(boolean condition,String message){
        if(!condition){log("FIXTURE_BLOCKED "+message);throw new GameTestAssertException("FIXTURE_BLOCKED: "+message);}
    }
    private static void log(String message){System.out.println(PREFIX+" "+message);}
}
