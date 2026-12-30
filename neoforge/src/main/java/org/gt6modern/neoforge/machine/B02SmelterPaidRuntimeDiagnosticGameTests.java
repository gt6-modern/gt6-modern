// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.player;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.core.machine.BasicProcessingSnapshot;
import org.gt6modern.core.machine.MachineEnergySides;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.fluid.FluidStackAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Supplied registered molten fluids and real survival-placed Smelters, not upstream melting or acquisition. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02SmelterPaidRuntimeDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER="B02_SMELTER_PAID_RUNTIME";
    private static final int MB=8, WORK_TICKS=128;
    private static final long WORK_HU=2048;
    private static final FluidId COPPER=FluidId.gt6Modern("molten_copper"), ANNEALED=FluidId.gt6Modern("molten_annealed_copper");
    private static final FluidId IRON=FluidId.gt6Modern("molten_iron"), WROUGHT=FluidId.gt6Modern("molten_wrought_iron");
    private static final RecipeId COPPER_RECIPE=RecipeId.gt6Modern("smelter/molten_copper_to_annealed_copper");
    private static final RecipeId IRON_RECIPE=RecipeId.gt6Modern("smelter/molten_iron_to_wrought_iron");
    private record Source(int id,int nominal,FluidId input,FluidId output,RecipeId recipe,boolean copper) {}

    @GameTest(template=TEMPLATE,timeoutTicks=500)
    public void suppliedSteelSmelterPaysMoltenCopper(GameTestHelper h){verify(h,source(20241,32,true));}
    @GameTest(template=TEMPLATE,timeoutTicks=500)
    public void suppliedSteelSmelterPaysMoltenIron(GameTestHelper h){verify(h,source(20241,32,false));}
    @GameTest(template=TEMPLATE,timeoutTicks=500)
    public void suppliedInvarSmelterPaysMoltenCopper(GameTestHelper h){verify(h,source(20242,128,true));}
    @GameTest(template=TEMPLATE,timeoutTicks=500)
    public void suppliedInvarSmelterPaysMoltenIron(GameTestHelper h){verify(h,source(20242,128,false));}
    @GameTest(template=TEMPLATE,timeoutTicks=500)
    public void suppliedTitaniumSmelterPaysMoltenCopper(GameTestHelper h){verify(h,source(20243,512,true));}
    @GameTest(template=TEMPLATE,timeoutTicks=500)
    public void suppliedTitaniumSmelterPaysMoltenIron(GameTestHelper h){verify(h,source(20243,512,false));}
    @GameTest(template=TEMPLATE,timeoutTicks=500)
    public void suppliedTungstenCarbideSmelterPaysMoltenCopper(GameTestHelper h){verify(h,source(20244,2048,true));}
    @GameTest(template=TEMPLATE,timeoutTicks=500)
    public void suppliedTungstenCarbideSmelterPaysMoltenIron(GameTestHelper h){verify(h,source(20244,2048,false));}

    private static Source source(int id,int nominal,boolean copper){
        return new Source(id,nominal,copper?COPPER:IRON,copper?ANNEALED:WROUGHT,copper?COPPER_RECIPE:IRON_RECIPE,copper);
    }

    private static MachineBlockEntity place(GameTestHelper h,ServerPlayer actor,BlockPos pos,int id,Direction facing){
        var level=h.getLevel();
        var definition=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/basic_processing/"+id));
        fixture(definition!=null,"registered supplied Smelter missing "+id);
        var block=definition.get();
        for(Direction side:Direction.values())if(side!=Direction.DOWN)level.setBlockAndUpdate(pos.relative(side),Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2,0,0));actor.setYRot(facing.getOpposite().toYRot());actor.setXRot(0);
        var stack=new ItemStack(block);actor.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
        fixture(!actor.getAbilities().instabuild&&stack.getItem() instanceof BlockItem item
            &&item.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,stack,hit)).consumesAction()
            &&stack.isEmpty()&&actor.getMainHandItem().isEmpty()&&level.getBlockState(pos).is(block)
            &&level.getBlockEntity(pos) instanceof MachineBlockEntity,"actual supplied survival Smelter placement failed "+id);
        var host=(MachineBlockEntity)level.getBlockEntity(pos);
        fixture(host.entry().legacyId()==id&&host.facing()==facing&&host.basicProcessing()!=null,"actual Smelter identity/facing/runtime fixture");
        return host;
    }

    private static void verify(GameTestHelper h,Source s){
        var level=h.getLevel();var actor=player(h);var issues=new ArrayList<String>();
        var pos=h.absolutePos(new BlockPos(3,1,3));var controlPos=h.absolutePos(new BlockPos(1,1,3));
        var wrongPos=h.absolutePos(new BlockPos(5,1,3));Direction facing=s.copper()?Direction.NORTH:Direction.SOUTH;
        MachineBlockEntity[] target={place(h,actor,pos,s.id(),facing)};
        var config=target[0].basicProcessing().config();
        fixture(config.recipeMapId().equals(StarterRecipeMaps.SMELTER)&&target[0].basicProcessing().recipeSelector()==0
            &&config.acceptedEnergyType().equals(StarterEnergyTypes.HEAT)
            &&config.minimumInputUnits()==s.nominal()/2&&config.recommendedInputUnits()==s.nominal()
            &&config.maximumInputUnits()==s.nominal()*2L&&config.parallelLimit()==1000
            &&config.parallelDuration()&&config.efficiencyBasisPoints()==10000,"actual Smelter config/source identity fixture");

        var typed=fluid(s.input(),MB);var produced=fluid(s.output(),MB);var water=fluid(StarterFluids.WATER,1);
        var index=UniversalProcessingRecipeManager.instance().index(level.registryAccess());
        var map=StarterRecipeMaps.SMELTER;
        var match=index.findMachineDriven(map,0,List.of(),List.of(new FluidVolume(s.input(),1)),config.maximumInputUnits());
        if(match.isEmpty()){
            System.out.println(MARKER+"_SOURCE id="+s.id()+" recipe="+s.recipe()+" result=SOURCE_MAP_ABSENT");
            check(false,"actual live Smelter source recipe absent");
        }
        var live=match.orElseThrow().recipe();
        boolean recipeCorrect=live.id().equals(s.recipe())&&live.durationTicks()==16
            &&live.energy().energyType().equals(StarterEnergyTypes.HEAT)&&live.energy().unitsPerTick()==16
            &&live.itemInputs().isEmpty()&&live.itemOutputs().isEmpty()
            &&live.fluidInputs().equals(List.of(new FluidVolume(s.input(),1)))
            &&live.fluidOutputs().equals(List.of(new FluidVolume(s.output(),1)));
        System.out.println(MARKER+"_SOURCE id="+s.id()+" actualRecipe="+live.id()+" actualRate="+live.energy().unitsPerTick()
            +" duration="+live.durationTicks()+" inputs="+live.fluidInputs()+" outputs="+live.fluidOutputs()+" sourceMatch="+recipeCorrect);
        check(recipeCorrect,"actual Smelter source descriptor mismatch");
        fixture(index.findMachineDriven(map,0,List.of(),List.of(new FluidVolume(StarterFluids.WATER,1)),config.maximumInputUnits()).isEmpty()
            &&index.maxIndividualFluidInputAmount(map,StarterFluids.WATER)==0,"water is another live lawful recipe, not independent wrong fixture");
        long largest=index.maxIndividualFluidInputAmount(map,s.input());
        for(Direction f:s.copper()?List.of(Direction.NORTH,Direction.SOUTH,Direction.EAST,Direction.WEST):List.of(facing)){
            var control=place(h,actor,controlPos,s.id(),f);
            inspectInputFaces(h,control,typed,largest,issues);
        }
        // Control fluid is contained in independent fixture; never reused in the lawful machine.
        var wrong=place(h,actor,wrongPos,s.id(),facing);
        var wrongTop=cap(h,wrongPos,Direction.UP);
        int waterSim=fill(wrongTop,water,FluidAction.SIMULATE);
        check(total(wrong.basicProcessing().fluids().inputView())==0,"wrong-fluid simulation mutated or contaminated control");
        int waterActual=fill(wrongTop,water,FluidAction.EXECUTE);
        check(amount(wrong.basicProcessing().fluids().inputView(),water)==waterActual,"actual wrong-fluid ledger mismatch");
        if(waterSim!=0||waterActual!=0)issues.add("WRONG_FLUID_ADMITTED");
        System.out.println(MARKER+"_WRONG_FLUID id="+s.id()+" liveWaterRecipe=NONE simulation="+waterSim+" accepted="+waterActual);

        // Separate energy fixture: any erroneous acceptance must not prepay the lawful host.
        var energyControl=place(h,actor,controlPos,s.id(),facing);var controlEnergy=energyControl.basicProcessing().energyBuffer();
        for(Direction side:Direction.values()){
            var p=level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,controlPos,side);
            boolean expected=side==Direction.DOWN;boolean correct=(p!=null)==expected;
            if(!correct)issues.add("WRONG_ENERGY_FACE_"+side);
            if(!expected&&p!=null){
                long before=controlEnergy.storedUnits();
                var sim=p.receive(new EnergyPacket(StarterEnergyTypes.HEAT,1,1),true);
                check(controlEnergy.storedUnits()==before,"wrong-face HU simulation mutated actual buffer");
                var actual=p.receive(new EnergyPacket(StarterEnergyTypes.HEAT,1,1),false);
                if(sim.acceptedPackets()!=0||actual.acceptedPackets()!=0||controlEnergy.storedUnits()!=before)issues.add("WRONG_ENERGY_DEBIT_"+side);
                System.out.println(MARKER+"_ENERGY_FACE id="+s.id()+" side="+side+" sim="+sim.acceptedPackets()+" actual="+actual.acceptedPackets()
                    +" storedDelta="+(controlEnergy.storedUnits()-before));
            }
        }
        var controlPort=level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,controlPos,Direction.DOWN);
        check(controlPort!=null&&controlPort.energyType().equals(StarterEnergyTypes.HEAT),"actual source bottom HU unavailable");
        for(EnergyPacket bad:List.of(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,1,1),
                new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,1,1),new EnergyPacket(StarterEnergyTypes.HEAT,-1,1))){
            long before=controlEnergy.storedUnits();var sim=controlPort.receive(bad,true);
            check(controlEnergy.storedUnits()==before,"wrong-packet simulation mutated actual buffer");
            var actual=controlPort.receive(bad,false);
            if(sim.acceptedPackets()!=0||actual.acceptedPackets()!=0||controlEnergy.storedUnits()!=before)issues.add("WRONG_ENERGY_PACKET_"+bad);
            System.out.println(MARKER+"_WRONG_ENERGY id="+s.id()+" packet="+bad+" sim="+sim.acceptedPackets()
                +" actual="+actual.acceptedPackets()+" storedDelta="+(controlEnergy.storedUnits()-before));
        }
        long beforeProbe=controlEnergy.storedUnits();
        var sizeProbe=controlPort.receive(new EnergyPacket(StarterEnergyTypes.HEAT,15,1),true);
        check(controlEnergy.storedUnits()==beforeProbe&&sizeProbe.acceptedPackets()==1&&!sizeProbe.overcharged(),
            "source size-irrelevant HU simulation rejected or mutated");
        var host=target[0];var energy=host.basicProcessing().energyBuffer();
        check(energy.storedUnits()==0,"lawful host prepaid by independent controls");
        var top=cap(h,pos,Direction.UP);
        check(total(host.basicProcessing().fluids().inputView())==0,"lawful host contaminated by controls");
        int sim=fill(top,typed,FluidAction.SIMULATE);
        check(total(host.basicProcessing().fluids().inputView())==0,"lawful fluid simulation mutated inputs");
        int actual=fill(top,typed,FluidAction.EXECUTE);
        int admitted=amount(host.basicProcessing().fluids().inputView(),typed);
        System.out.println(MARKER+"_ADMISSION id="+s.id()+" fluid="+s.input()+" suppliedRegistered=true topSim="+sim+" topActual="+actual+" stored="+admitted);
        check(sim==MB&&actual==MB&&admitted==MB,"lawful actual top source admission failed");

        long[] paid={0},elapsed={0},lastTick={0},lastProgress={0};
        int[] outstanding={0};boolean[] rebuilt={false};
        h.startSequence().thenIdle(5).thenExecute(()->{
            verifyWrong(wrong,water,waterActual,0,issues);
            var wrongPort=level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,wrongPos,Direction.DOWN);
            fixture(wrongPort!=null&&wrongPort.energyType().equals(StarterEnergyTypes.HEAT),"isolated wrong-fluid heat fixture unavailable");
            long before=wrong.basicProcessing().energyBuffer().storedUnits();
            var offer=wrongPort.receive(new EnergyPacket(StarterEnergyTypes.HEAT,1,s.nominal()),false);
            fixture(offer.acceptedPackets()==s.nominal()&&!offer.overcharged()
                &&wrong.basicProcessing().energyBuffer().storedUnits()-before==s.nominal(),"isolated actual HU fixture payment failed");
        }).thenIdle(5).thenExecute(()->{
            verifyWrong(wrong,water,waterActual,s.nominal(),issues);
            var runtime=target[0].basicProcessing();var snapshot=runtime.state();
            int retained=amount(runtime.fluids().inputView(),typed);
            check(runtime.energyBuffer().storedUnits()==0&&total(runtime.fluids().outputView())==0
                &&snapshot.progressTicks()==0,"actual no-HU source produced/progressed");
            if(snapshot.phase()==ProcessingPhase.IDLE){
                check(retained==MB,"no-heat source fluid lost without a plan");
                System.out.println(MARKER+"_NO_HEAT id="+s.id()+" input="+retained+" pending=0 progress=0 actualOutput=0 result=NO_DEBIT");
            }else{
                verifyPlan(snapshot,s);check(retained==0,"no-heat source reservation accounting mismatch");
                issues.add("NO_HEAT_RESERVATION_DRIFT");
                System.out.println(MARKER+"_NO_HEAT id="+s.id()+" input=0 pending="+snapshot.pendingFluidOutputs()
                    +" progress=0 actualOutput=0 result=NO_HEAT_RESERVATION_DRIFT");
            }
            lastTick[0]=target[0].observedServerTicks();lastProgress[0]=snapshot.progressTicks();
        }).thenWaitUntil(()->{
            var current=target[0];var runtime=current.basicProcessing();long now=current.observedServerTicks();
            long delta=now-lastTick[0];check(delta>=0,"host observed ticks regressed without reconstruction");
            elapsed[0]+=delta;lastTick[0]=now;
            int output=amount(runtime.fluids().outputView(),produced);
            if(output==MB&&runtime.state().phase()==ProcessingPhase.IDLE)return;
            check(output==0,"partial or excess actual Smelter output "+output);
            BasicProcessingSnapshot plan=runtime.state();
            if(plan.phase()!=ProcessingPhase.IDLE){
                verifyPlan(plan,s);
                check(plan.progressTicks()>=lastProgress[0]&&plan.progressTicks()-lastProgress[0]<=delta,
                    "Smelter progress exceeded natural observed ticks");
                check(amount(runtime.fluids().inputView(),typed)==0,"active plan did not debit exact source amount");
                if(s.id()==20241&&s.copper()&&!rebuilt[0]&&plan.progressTicks()>=3){
                    long stored=runtime.energyBuffer().storedUnits();var saved=current.saveWithoutMetadata(level.registryAccess());
                    level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
                    var replacement=place(h,actor,pos,s.id(),facing);replacement.loadAdditional(saved,level.registryAccess());
                    var restored=replacement.basicProcessing();
                    check(replacement!=current&&restored.state().equals(plan)&&restored.energyBuffer().storedUnits()==stored
                        &&restored.recipeSelector()==0&&total(restored.fluids().inputView())==0&&total(restored.fluids().outputView())==0,
                        "actual paid same-world Smelter save/restore mismatch");
                    target[0]=replacement;rebuilt[0]=true;lastTick[0]=replacement.observedServerTicks();
                    System.out.println(MARKER+"_RELOAD id="+s.id()+" paidHU="+paid[0]+" storedHU="+stored
                        +" progress="+plan.progressTicks()+" pending="+plan.pendingFluidOutputs()+" sameWorld=true");
                    runtime=restored;
                }
                lastProgress[0]=plan.progressTicks();
            }else check(paid[0]==0||total(runtime.fluids().inputView())==MB,"paid source lost active plan");
            if(paid[0]<WORK_HU&&runtime.energyBuffer().storedUnits()<16){
                var actualPort=level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,Direction.DOWN);
                check(actualPort!=null,"actual bottom HU lost");
                long before=runtime.energyBuffer().storedUnits();
                var offered=actualPort.receive(new EnergyPacket(StarterEnergyTypes.HEAT,1,s.nominal()),false);
                long received=runtime.energyBuffer().storedUnits()-before;
                check(offered.acceptedPackets()==s.nominal()&&received==s.nominal()&&!offered.overcharged()
                    &&offered.storedUnits()==runtime.energyBuffer().storedUnits(),"actual source nominal HU payment mismatch");
                paid[0]+=received;
            }
            check(false,"waiting actual paid Smelter output");
        }).thenExecute(()->{
            var current=target[0];var runtime=current.basicProcessing();
            check(paid[0]==WORK_HU&&runtime.energyBuffer().storedUnits()==0&&elapsed[0]>=WORK_TICKS
                &&runtime.state().phase()==ProcessingPhase.IDLE&&total(runtime.fluids().inputView())==0
                &&amount(runtime.fluids().outputView(),produced)==MB&&allItemsEmpty(runtime)
                &&(!(s.id()==20241&&s.copper())||rebuilt[0]),"actual Smelter processing/payment/output/reload mismatch");
            System.out.println(MARKER+"_PROCESSING id="+s.id()+" recipe="+s.recipe()+" suppliedInputMb="+MB
                +" actualOutput="+s.output()+" actualOutputMb="+MB+" paidHU="+paid[0]+" remainingHU=0 naturalTicks="+elapsed[0]
                +" batch=8 modernRate=16 sourceExactTimingNotClaimed=true result=PASS_CURRENT_PROCESSING");
            outstanding[0]=recoverOutput(h,current,s,produced,issues);
        }).thenIdle(5).thenExecute(()->{
            var runtime=target[0].basicProcessing();
            check(runtime.state().phase()==ProcessingPhase.IDLE&&runtime.energyBuffer().storedUnits()==0
                &&total(runtime.fluids().inputView())==0&&amount(runtime.fluids().outputView(),produced)==outstanding[0]
                &&allItemsEmpty(runtime),"actual repeat/no-input/no-heat guard failed");
            if(outstanding[0]==0)for(Direction side:Direction.values()){
                check(drain(cap(h,pos,side),produced.copyWithAmount(1),FluidAction.EXECUTE).isEmpty(),"duplicate external fluid "+side);
            }
            actor.closeContainer();System.out.println(MARKER+"_SUMMARY id="+s.id()+" recipe="+s.recipe()
                +" paidHU="+paid[0]+" currentProcessing=PASS unrecoveredMb="+outstanding[0]+" noDuplicate=true sameWorldReload="+rebuilt[0]
                +" result="+(issues.isEmpty()?"PASS":"SOURCE_BOUNDARY_RED")+" issues="+issues);
            check(issues.isEmpty(),"actual Smelter source-boundary discrepancy "+issues);
        }).thenSucceed();
    }
    private static void inspectInputFaces(GameTestHelper h,MachineBlockEntity control,FluidStack typed,long largest,List<String> issues){
        var input=control.basicProcessing().fluids().inputView();var one=typed.copyWithAmount(1);var pos=control.getBlockPos();
        var top=cap(h,pos,Direction.UP);int emptyCapacity=top==null?-1:top.getTankCapacity(0);
        if(emptyCapacity!=1000)issues.add("INPUT_EMPTY_CAPACITY_"+control.facing());
        for(Direction side:List.of(Direction.UP,Direction.DOWN,Direction.NORTH,Direction.SOUTH,Direction.EAST,Direction.WEST)){
            var handler=cap(h,pos,side);boolean expectedInput=side==Direction.UP;
            boolean expectedOutput=MachineEnergySides.sideAllowed(16,control.facing().ordinal(),side.ordinal());
            int before=amount(input,one);int sim=fill(handler,one,FluidAction.SIMULATE);
            check(amount(input,one)==before,"isolated fluid simulation mutated actual stored input");
            int actual=fill(handler,one,FluidAction.EXECUTE);int delta=amount(input,one)-before;
            check(delta==actual,"isolated actual fluid ledger mismatch");
            long expectedCapacity=expectedInput?Math.max(Math.max(1000,amount(input,one)),largest*2000)
                :expectedOutput?Integer.MAX_VALUE:-1;
            int advertised=handler==null?-1:handler.getTankCapacity(0);
            boolean correct=(handler!=null)==(expectedInput||expectedOutput)&&sim==(expectedInput?1:0)
                &&actual==(expectedInput?1:0)&&advertised==expectedCapacity;
            if(!correct)issues.add("FLUID_FACE_"+control.facing()+"_"+side);
            System.out.println(MARKER+"_FLUID_FACE id="+control.entry().legacyId()+" facing="+control.facing()+" side="+side
                +" expectedInput="+expectedInput+" expectedOutput="+expectedOutput+" present="+(handler!=null)+" emptyTopCapacity="+emptyCapacity
                +" expectedCapacity="+expectedCapacity+" advertised="+advertised+" liveLargest="+largest
                +" simulation="+sim+" actual="+actual+" storedDelta="+delta+" sourceMatch="+correct);
        }
    }
    private static void verifyWrong(MachineBlockEntity wrong,FluidStack water,int admitted,long expectedEnergy,List<String> issues){
        var r=wrong.basicProcessing();boolean good=r.state().phase()==ProcessingPhase.IDLE
            &&amount(r.fluids().inputView(),water)==admitted&&total(r.fluids().outputView())==0
            &&r.energyBuffer().storedUnits()==expectedEnergy&&allItemsEmpty(r);
        if(!good)issues.add("WRONG_FLUID_RUNTIME_MUTATION");
        System.out.println(MARKER+"_WRONG_FLUID_RUNTIME id="+wrong.entry().legacyId()+" phase="+r.state().phase()
            +" retainedWater="+amount(r.fluids().inputView(),water)+" storedHU="+r.energyBuffer().storedUnits()
            +" expectedHU="+expectedEnergy+" outputMb="+total(r.fluids().outputView())+" unchanged="+good);
    }
    private static void verifyPlan(BasicProcessingSnapshot p,Source s){
        check(p.phase()==ProcessingPhase.PROCESSING&&p.selectedRecipeId().orElseThrow().equals(s.recipe())
            &&p.batchCount()==MB&&p.durationTicks()==WORK_TICKS&&p.energyUnitsPerTick()==16
            &&p.pendingItemOutputs().isEmpty()&&p.pendingFluidOutputs().equals(List.of(new FluidVolume(s.output(),MB))),
            "actual selected Smelter paid plan differs");
    }
    private static int recoverOutput(GameTestHelper h,MachineBlockEntity host,Source s,FluidStack output,List<String> issues){
        var view=host.basicProcessing().fluids().outputView();var pos=host.getBlockPos();var one=output.copyWithAmount(1);
        Direction right=List.of(Direction.NORTH,Direction.SOUTH,Direction.WEST,Direction.EAST).stream()
            .filter(side->MachineEnergySides.sideAllowed(16,host.facing().ordinal(),side.ordinal())).findFirst().orElseThrow();
        for(Direction side:Direction.values()){
            var result=drain(cap(h,pos,side),one,FluidAction.SIMULATE);int n=checkedAmount(result,one);
            check(amount(view,output)==MB,"external drain simulation mutated produced fluid");
            if(n!=(side==right?1:0))issues.add("DRAIN_SIM_"+side);
            System.out.println(MARKER+"_DRAIN_SIM id="+s.id()+" facing="+host.facing()+" side="+side+" sourceRight="+right+" actualMb="+n);
        }
        int rightTaken=drainAndCheck(h,pos,right,one,view,output);
        if(rightTaken!=1)issues.add("SOURCE_RIGHT_REJECTED");
        int wrongTaken=0;
        for(Direction side:Direction.values())if(side!=right){
            int n=drainAndCheck(h,pos,side,one,view,output);wrongTaken+=n;
            if(n!=0)issues.add("WRONG_PORT_RECOVERY_"+side);
            System.out.println(MARKER+"_WRONG_DRAIN id="+s.id()+" side="+side+" actualMb="+n);
        }
        int remaining=amount(view,output);
        if(remaining>0)rightTaken+=drainAndCheck(h,pos,right,output.copyWithAmount(remaining),view,output);
        remaining=amount(view,output);
        if(remaining>0){
            int fallback=drainAndCheck(h,pos,Direction.DOWN,output.copyWithAmount(remaining),view,output);
            wrongTaken+=fallback;if(fallback>0)issues.add("WRONG_PORT_RECOVERY_DOWN");
        }
        remaining=amount(view,output);check(rightTaken+wrongTaken+remaining==MB,"actual external output recovery ledger mismatch");
        if(rightTaken!=MB||wrongTaken!=0||remaining!=0)issues.add("SOURCE_RIGHT_RECOVERY");
        System.out.println(MARKER+"_RECOVERY id="+s.id()+" fluid="+s.output()+" actualSourceRightMb="+rightTaken
            +" actualWrongPortMb="+wrongTaken+" internalUnrecoveredMb="+remaining+" actualRecoveryTotal="+(rightTaken+wrongTaken)
            +" result="+(rightTaken==MB?"SOURCE_RIGHT_PASS":wrongTaken>0?"WRONG_PORT_RECOVERY":"SOURCE_RIGHT_BLOCKED"));
        return remaining;
    }
    private static int drainAndCheck(GameTestHelper h,BlockPos pos,Direction side,FluidStack request,IFluidHandler readOnly,FluidStack identity){
        int before=amount(readOnly,identity);int drained=checkedAmount(drain(cap(h,pos,side),request,FluidAction.EXECUTE),request);
        check(before-amount(readOnly,identity)==drained,"external actual drain ledger mismatch "+side);return drained;
    }
    private static int checkedAmount(FluidStack returned,FluidStack requested){
        if(returned.isEmpty())return 0;
        check(FluidStack.isSameFluidSameComponents(returned,requested)&&returned.getAmount()<=requested.getAmount(),"wrong actual output fluid identity/amount");
        return returned.getAmount();
    }
    private static IFluidHandler cap(GameTestHelper h,BlockPos pos,Direction side){return h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,pos,side);}
    private static int fill(IFluidHandler handler,FluidStack stack,FluidAction action){return handler==null?0:handler.fill(stack.copy(),action);}
    private static FluidStack drain(IFluidHandler handler,FluidStack stack,FluidAction action){return handler==null?FluidStack.EMPTY:handler.drain(stack.copy(),action);}
    private static int total(IFluidHandler handler){
        int n=0;for(int i=0;i<handler.getTanks();i++)n=Math.addExact(n,handler.getFluidInTank(i).getAmount());return n;
    }
    private static int amount(IFluidHandler handler,FluidStack typed){
        int n=0;for(int i=0;i<handler.getTanks();i++){
            var stack=handler.getFluidInTank(i);if(!stack.isEmpty()){
                check(FluidStack.isSameFluidSameComponents(stack,typed),"unexpected actual stored fluid "+stack);
                n=Math.addExact(n,stack.getAmount());
            }
        }return n;
    }
    private static boolean allItemsEmpty(BasicProcessingMachineRuntime runtime){
        var input=runtime.inventory().inputView();var output=runtime.inventory().outputView();
        for(int i=0;i<input.getSlots();i++)if(!input.getStackInSlot(i).isEmpty())return false;
        for(int i=0;i<output.getSlots();i++)if(!output.getStackInSlot(i).isEmpty())return false;
        return true;
    }
    private static FluidStack fluid(FluidId id,int quantity){
        try{
            var adapter=new FluidStackAdapter();var stack=adapter.toPlatform(new FluidVolume(id,quantity));
            fixture(!stack.isEmpty()&&adapter.toCore(stack).orElseThrow().equals(new FluidVolume(id,quantity)),
                "registered supplied fluid roundtrip "+id);return stack;
        }catch(RuntimeException failure){fixture(false,"registered supplied fluid unavailable "+id+": "+failure.getMessage());throw failure;}
    }
    private static void fixture(boolean ok,String detail){
        if(!ok){System.out.println(MARKER+"_FIXTURE_BLOCKED "+detail);throw new GameTestAssertException("FIXTURE_OR_COVERAGE_BLOCKED: "+detail);}
    }
    private static void check(boolean ok,String detail){if(!ok)throw new GameTestAssertException(detail);}
}
