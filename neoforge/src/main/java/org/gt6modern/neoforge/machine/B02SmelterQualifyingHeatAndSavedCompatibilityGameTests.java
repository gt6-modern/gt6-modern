// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.player;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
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
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.fluid.FluidStackAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Real qualifying heat across four supplied tiers and an explicitly constructed old-schema compatibility fixture. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02SmelterQualifyingHeatAndSavedCompatibilityGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER="B02_SMELTER_QUALIFYING_HEAT";
    private static final FluidId COPPER=FluidId.gt6Modern("molten_copper"), ANNEALED=FluidId.gt6Modern("molten_annealed_copper");
    private static final RecipeId RECIPE=RecipeId.gt6Modern("smelter/molten_copper_to_annealed_copper");

    @GameTest(template=TEMPLATE,timeoutTicks=120)
    public void steelSmelterMinimumHeatStartsOnlyOnce(GameTestHelper h){minimum(h,20241,16);}
    @GameTest(template=TEMPLATE,timeoutTicks=120)
    public void invarSmelterMinimumHeatStartsOnlyOnce(GameTestHelper h){minimum(h,20242,64);}
    @GameTest(template=TEMPLATE,timeoutTicks=120)
    public void titaniumSmelterMinimumHeatStartsOnlyOnce(GameTestHelper h){minimum(h,20243,256);}
    @GameTest(template=TEMPLATE,timeoutTicks=120)
    public void tungstenCarbideSmelterMinimumHeatStartsOnlyOnce(GameTestHelper h){minimum(h,20244,1024);}

    private static void minimum(GameTestHelper h,int id,int minimum){
        var actor=player(h);var host=place(h,actor,id);var pos=host.getBlockPos();var runtime=host.basicProcessing();
        var copper=fluid(COPPER,8);var energy=runtime.energyBuffer();
        fixture(runtime.config().minimumInputUnits()==minimum&&runtime.config().acceptedEnergyType().equals(StarterEnergyTypes.HEAT),
            "registered source minimum heat configuration");
        sourceRecipe(h,runtime.config().maximumInputUnits());
        var top=cap(h,pos,Direction.UP);
        fixture(top!=null,"actual source top fluid capability missing");
        check(top.fill(copper.copy(),FluidAction.SIMULATE)==8&&total(runtime.fluids().inputView())==0,"actual scoped copper simulation");
        check(top.fill(copper.copy(),FluidAction.EXECUTE)==8&&amount(runtime.fluids().inputView(),copper)==8,"actual supplied top input8");
        var port=h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,Direction.DOWN);
        fixture(port!=null&&port.energyType().equals(StarterEnergyTypes.HEAT),"actual bottom HU capability missing");
        check(port.receive(new EnergyPacket(StarterEnergyTypes.HEAT,1,minimum-1),true).acceptedPackets()==minimum-1
            &&energy.storedUnits()==0,"minimum-minus-one HU simulation");
        var actual=port.receive(new EnergyPacket(StarterEnergyTypes.HEAT,1,minimum-1),false);
        check(actual.acceptedPackets()==minimum-1&&!actual.overcharged()&&energy.storedUnits()==minimum-1,
            "minimum-minus-one real HU count");
        long[] qualifiedAt={0};
        h.startSequence().thenIdle(3).thenExecute(()->{
            var state=runtime.state();
            check(energy.storedUnits()==minimum-1&&state.phase()==ProcessingPhase.IDLE
                &&state.pendingFluidOutputs().isEmpty()&&state.progressTicks()==0
                &&amount(runtime.fluids().inputView(),copper)==8&&total(runtime.fluids().outputView())==0,
                "subminimum actual HU reserved, debited or progressed");
            System.out.println(MARKER+"_BELOW id="+id+" actualPaidHU="+(minimum-1)+" storedHU="+energy.storedUnits()
                +" pending=0 progress=0 inputMb=8 actualOutputMb=0");
            check(port.receive(new EnergyPacket(StarterEnergyTypes.HEAT,1,1),true).acceptedPackets()==1
                &&energy.storedUnits()==minimum-1,"qualifying single-unit simulation no payment");
            var one=port.receive(new EnergyPacket(StarterEnergyTypes.HEAT,1,1),false);
            check(one.acceptedPackets()==1&&!one.overcharged()&&energy.storedUnits()==minimum,"real final HU qualifies");
            qualifiedAt[0]=host.observedServerTicks();
        }).thenIdle(2).thenExecute(()->{
            var state=runtime.state();long delta=host.observedServerTicks()-qualifiedAt[0];
            check(state.phase()==ProcessingPhase.PROCESSING&&state.selectedRecipeId().orElseThrow().equals(RECIPE)
                &&state.batchCount()==8&&state.durationTicks()==128&&state.energyUnitsPerTick()==16
                &&state.pendingItemOutputs().isEmpty()&&state.pendingFluidOutputs().equals(List.of(new FluidVolume(ANNEALED,8)))
                &&state.progressTicks()>0&&state.progressTicks()<=delta
                &&energy.storedUnits()==minimum-state.progressTicks()*16
                &&total(runtime.fluids().inputView())==0&&total(runtime.fluids().outputView())==0,
                "qualifying HU did not start one exact paid source plan");
            System.out.println(MARKER+"_PASS id="+id+" minHU="+minimum+" actualPaidHU="+minimum
                +" progress="+state.progressTicks()+" observedDelta="+delta+" retainedHU="+energy.storedUnits()
                +" consumedMb=8 pendingMb=8 outputMb=0 startOnce=true suppliedFluid=true fullWorkCoveredSeparately=true");
            actor.closeContainer();
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=180)
    public void steelSmelterGrandfathersOldInvalidWaterWhileProcessingLegalCopper(GameTestHelper h){
        var actor=player(h);var host=place(h,actor,20241);var pos=host.getBlockPos();var runtime=host.basicProcessing();
        var registries=h.getLevel().registryAccess();sourceRecipe(h,runtime.config().maximumInputUnits());
        var index=UniversalProcessingRecipeManager.instance().index(registries);
        fixture(index.maxIndividualFluidInputAmount(StarterRecipeMaps.SMELTER,StarterFluids.WATER)==0,
            "old water fixture is now a legitimate live source");
        // Recreate the old generic schema using its real public storage transactions, not invented NBT fields.
        // This explicit compatibility fixture is NOT a historical world save or source material production.
        var old=new BasicProcessingFluidStorage(()->{});
        var water=fluid(StarterFluids.WATER,57);var component=new CompoundTag();
        component.putString("compatibility_fixture","pre-boundary-water-identity");
        water.set(DataComponents.CUSTOM_DATA,CustomData.of(component));
        fixture(old.inputView().fill(water.copy(),FluidAction.EXECUTE)==water.getAmount(),"old public generic water fixture admitted");
        var oldFluidSave=old.save(registries);var saved=runtime.save(registries);saved.put("fluids",oldFluidSave);
        runtime.load(saved,registries);
        check(runtime.fluids().save(registries).equals(oldFluidSave),"old generic schema changed while loading Smelter");
        check(same(water,runtime.fluids().inputView().getFluidInTank(0)),"old component water retained in exact slot");
        var top=cap(h,pos,Direction.UP);fixture(top!=null,"actual restored Smelter inlet missing");
        var before=runtime.fluids().save(registries);
        check(!top.isFluidValid(0,water)&&top.fill(water.copyWithAmount(1),FluidAction.SIMULATE)==0
            &&top.fill(water.copyWithAmount(1),FluidAction.EXECUTE)==0&&runtime.fluids().save(registries).equals(before),
            "old invalid water still admits more or mutates");
        var copper=fluid(COPPER,1);var annealed=fluid(ANNEALED,1);
        check(top.fill(copper.copy(),FluidAction.SIMULATE)==1&&runtime.fluids().save(registries).equals(before),
            "new valid copper simulation next to inert water");
        check(top.fill(copper.copy(),FluidAction.EXECUTE)==1&&same(water,runtime.fluids().inputView().getFluidInTank(0))
            &&amount(runtime.fluids().inputView(),copper)==1,"new actual valid copper next to old inert water");
        long[] paid={0},start={0};var buffer=runtime.energyBuffer();
        var port=h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,Direction.DOWN);
        fixture(port!=null&&port.energyType().equals(StarterEnergyTypes.HEAT),"actual restored bottom HU");
        h.startSequence().thenIdle(3).thenExecute(()->{
            check(runtime.state().phase()==ProcessingPhase.IDLE&&buffer.storedUnits()==0
                &&amount(runtime.fluids().inputView(),copper)==1&&same(water,runtime.fluids().inputView().getFluidInTank(0)),
                "zero-heat old-schema host changed legitimate or inert input");
            start[0]=host.observedServerTicks();
        }).thenWaitUntil(()->{
            if(runtime.state().phase()==ProcessingPhase.IDLE&&amount(runtime.fluids().outputView(),annealed)==1)return;
            check(same(water,runtime.fluids().inputView().getFluidInTank(0)),"old inert water mutated during legitimate processing");
            if(runtime.state().phase()==ProcessingPhase.PROCESSING){
                var plan=runtime.state();
                check(plan.selectedRecipeId().orElseThrow().equals(RECIPE)&&plan.pendingFluidOutputs().equals(List.of(new FluidVolume(ANNEALED,1)))
                    &&amount(runtime.fluids().inputView(),copper)==0,"exact legitimate copper plan next to inert water");
            }
            if(paid[0]<256&&buffer.storedUnits()<16){
                long beforeHU=buffer.storedUnits();var payment=port.receive(new EnergyPacket(StarterEnergyTypes.HEAT,1,32),false);
                check(payment.acceptedPackets()==32&&!payment.overcharged()&&buffer.storedUnits()-beforeHU==32,
                    "actual nominal paid HU for legitimate copper");
                paid[0]+=32;
            }
            check(false,"waiting legitimate copper processing next to preserved old water");
        }).thenExecute(()->{
            long elapsed=host.observedServerTicks()-start[0];
            check(paid[0]==256&&buffer.storedUnits()==0&&elapsed>=16&&runtime.state().phase()==ProcessingPhase.IDLE
                &&same(water,runtime.fluids().inputView().getFluidInTank(0))&&amount(runtime.fluids().inputView(),copper)==0
                &&amount(runtime.fluids().outputView(),annealed)==1,"actual old-schema legitimate output/payment/water conservation");
            var right=cap(h,pos,Direction.WEST);fixture(right!=null,"actual source-relative RIGHT output unavailable");
            check(same(annealed,right.drain(annealed.copy(),FluidAction.SIMULATE))
                &&amount(runtime.fluids().outputView(),annealed)==1,"source-right typed output simulation");
            check(same(annealed,right.drain(annealed.copy(),FluidAction.EXECUTE))
                &&right.drain(annealed.copy(),FluidAction.EXECUTE).isEmpty()
                &&total(runtime.fluids().outputView())==0,"actual source-right copper recovery once");
            System.out.println(MARKER+"_OLD_SCHEMA actualFixture=genericPublicStorageSave historicalWorldClaim=false"
                +" originalWaterMb=57 finalWaterMb="+runtime.fluids().inputView().getFluidInTank(0).getAmount()
                +" identityAndSlotUnchanged=true legalCopperPaidMb=1 actualAnnealedRecoveredMb=1 paidHU="+paid[0]+" naturalTicks="+elapsed);
        }).thenIdle(3).thenExecute(()->{
            check(runtime.state().phase()==ProcessingPhase.IDLE&&buffer.storedUnits()==0
                &&same(water,runtime.fluids().inputView().getFluidInTank(0))&&total(runtime.fluids().outputView())==0,
                "old invalid water auto-consumed or duplicate output");
            actor.closeContainer();System.out.println(MARKER+"_OLD_SCHEMA_PASS sourceRight=true repeat0=true");
        }).thenSucceed();
    }

    private static MachineBlockEntity place(GameTestHelper h,ServerPlayer actor,int id){
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(3,1,3));
        for(Direction side:Direction.values())if(side!=Direction.DOWN)level.setBlockAndUpdate(pos.relative(side),Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        var reg=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/basic_processing/"+id));
        fixture(reg!=null,"actual registered Smelter");var block=reg.get();
        actor.setPos(pos.getCenter().add(2,0,0));actor.setYRot(Direction.SOUTH.toYRot());actor.setXRot(0);
        var stack=new ItemStack(block);actor.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
        fixture(!actor.getAbilities().instabuild&&stack.getItem() instanceof BlockItem item
            &&item.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,stack,hit)).consumesAction()
            &&stack.isEmpty()&&actor.getMainHandItem().isEmpty()&&level.getBlockEntity(pos) instanceof MachineBlockEntity,
            "actual survival supplied Smelter placement");
        var host=(MachineBlockEntity)level.getBlockEntity(pos);
        fixture(host.entry().legacyId()==id&&host.facing()==Direction.NORTH&&host.basicProcessing()!=null
            &&host.basicProcessing().config().recipeMapId().equals(StarterRecipeMaps.SMELTER),"actual supplied host source identity");
        return host;
    }
    private static void sourceRecipe(GameTestHelper h,long maxRate){
        var index=UniversalProcessingRecipeManager.instance().index(h.getLevel().registryAccess());
        var result=index.findMachineDriven(StarterRecipeMaps.SMELTER,0,List.of(),List.of(new FluidVolume(COPPER,1)),maxRate);
        check(result.isPresent(),"live source Smelter copper recipe absent");
        var r=result.orElseThrow().recipe();
        check(r.id().equals(RECIPE)&&r.fluidInputs().equals(List.of(new FluidVolume(COPPER,1)))
            &&r.fluidOutputs().equals(List.of(new FluidVolume(ANNEALED,1)))&&r.durationTicks()==16
            &&r.energy().energyType().equals(StarterEnergyTypes.HEAT)&&r.energy().unitsPerTick()==16
            &&r.itemInputs().isEmpty()&&r.itemOutputs().isEmpty(),"actual live source Smelter copper descriptor");
    }
    private static FluidStack fluid(FluidId id,int qty){
        var a=new FluidStackAdapter();var s=a.toPlatform(new FluidVolume(id,qty));
        fixture(!s.isEmpty()&&a.toCore(s).orElseThrow().equals(new FluidVolume(id,qty)),"actual registered supplied fluid "+id);return s;
    }
    private static IFluidHandler cap(GameTestHelper h,BlockPos p,Direction d){return h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,p,d);}
    private static boolean same(FluidStack a,FluidStack b){return FluidStack.isSameFluidSameComponents(a,b)&&a.getAmount()==b.getAmount();}
    private static int amount(IFluidHandler view,FluidStack fluid){
        int n=0;for(int i=0;i<view.getTanks();i++){var s=view.getFluidInTank(i);
            if(!s.isEmpty()&&FluidStack.isSameFluidSameComponents(s,fluid))n+=s.getAmount();}return n;
    }
    private static int total(IFluidHandler view){int n=0;for(int i=0;i<view.getTanks();i++)n+=view.getFluidInTank(i).getAmount();return n;}
    private static void fixture(boolean ok,String detail){
        if(!ok){System.out.println(MARKER+"_FIXTURE_BLOCKED "+detail);throw new GameTestAssertException("FIXTURE_OR_COVERAGE_BLOCKED: "+detail);}
    }
    private static void check(boolean ok,String detail){if(!ok)throw new GameTestAssertException(detail);}
}
