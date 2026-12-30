// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.machine.BasicProcessingPlan;
import org.gt6modern.core.machine.BasicProcessingRuntime;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.FluidProcessingRecipe;
import org.gt6modern.core.recipe.FluidRecipeIndex;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIndex;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.recipe.UniversalRecipeIndex;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/** Bounded product opt-in policy. Synthetic unit index entries exercise publication, not extra legacy recipes. */
class B02SmelterFluidBoundaryTest {
    private static final FluidId WATER=FluidId.parse("minecraft:water"), LAVA=FluidId.parse("minecraft:lava");
    private static final RecipeId RECIPE=RecipeId.gt6Modern("test/smelter_boundary/lava");
    private static final RecipeMapId MAP=StarterRecipeMaps.SMELTER;
    private static final RegistryAccess REG=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final List<Direction> FRONTS=List.of(Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST);

    @Test void fourIdentitiesAndEveryHorizontalFacingExposeOnlyTopAndSourceRelativeRight(){
        for(int id=20241;id<=20244;id++)for(var front:FRONTS){
            var h=host(id,front);var r=h.basicProcessing();
            r.bindSmelterFluidRecipeIndex(()->index(1));
            var input=r.fluids().inputView();var output=r.fluids().outputView();
            assertSame(input,h.fluidHandler(null),"unsided previous compatibility");
            assertEquals(1000,input.getTankCapacity(0),"source empty input base");
            assertEquals(Integer.MAX_VALUE,output.getTankCapacity(0));
            for(Direction side:Direction.values()){
                var actual=h.fluidHandler(side);
                if(side==Direction.UP)assertSame(input,actual,front+"/"+side);
                else if(side==front.getCounterClockWise())assertSame(output,actual,front+"/"+side);
                else assertNull(actual,front+"/"+side);
            }
            var lava=new FluidStack(Fluids.LAVA,1);var water=new FluidStack(Fluids.WATER,1);
            var old=r.fluids().save(REG);
            assertTrue(input.isFluidValid(0,lava));assertFalse(input.isFluidValid(0,water));
            assertEquals(0,input.fill(water,FluidAction.SIMULATE));assertEquals(0,input.fill(water,FluidAction.EXECUTE));
            assertEquals(1,h.fluidHandler(Direction.UP).fill(lava,FluidAction.SIMULATE));assertEquals(old,r.fluids().save(REG));
            assertEquals(1,h.fluidHandler(Direction.UP).fill(lava,FluidAction.EXECUTE));
            assertEquals(2000,input.getTankCapacity(0));assertEquals(1,input.getFluidInTank(0).getAmount());
            assertEquals(0,h.fluidHandler(front.getCounterClockWise()).fill(lava,FluidAction.EXECUTE));
            assertTrue(input.drain(1,FluidAction.EXECUTE).isEmpty());
        }
    }

    @Test void liveMapLargestIndividualRequirementControlsOneAggregateLogicalInlet(){
        var r=host(20241,Direction.NORTH).basicProcessing();
        var published=new AtomicReference<>(index(2));
        r.bindSmelterFluidRecipeIndex(published::get);var in=r.fluids().inputView();
        assertEquals(1000,in.getTankCapacity(0));
        var lava=new FluidStack(Fluids.LAVA,3999);
        var empty=r.fluids().save(REG);
        assertEquals(3999,in.fill(lava,FluidAction.SIMULATE));assertEquals(empty,r.fluids().save(REG));
        assertEquals(3999,in.fill(lava,FluidAction.EXECUTE));assertEquals(4000,in.getTankCapacity(0));
        assertEquals(1,in.fill(lava.copyWithAmount(2),FluidAction.SIMULATE));assertEquals(3999,in.getFluidInTank(0).getAmount());
        assertEquals(1,in.fill(lava.copyWithAmount(2),FluidAction.EXECUTE));
        assertEquals(0,in.fill(lava.copyWithAmount(1),FluidAction.EXECUTE),"no bypass into the other retained input tanks");
        assertEquals(4000,total(in));
        for(int slot=1;slot<in.getTanks();slot++)assertTrue(in.getFluidInTank(slot).isEmpty(),"fresh logical inlet cannot split");
        published.set(index(1));assertEquals(4000,in.getTankCapacity(0),"old amount retained above reduced live cap");
        assertEquals(0,in.fill(lava.copyWithAmount(1),FluidAction.EXECUTE));
        published.set(index(3));assertEquals(6000,in.getTankCapacity(0));
        assertEquals(2000,in.fill(lava.copyWithAmount(2001),FluidAction.EXECUTE));assertEquals(6000,total(in));
        published.set(index(Long.MAX_VALUE/1000));assertEquals(Integer.MAX_VALUE,in.getTankCapacity(0),"saturating multiplier");
        var retained=r.fluids().save(REG);published.set(null);
        assertFalse(in.isFluidValid(0,lava));assertEquals(0,in.fill(lava.copyWithAmount(1),FluidAction.SIMULATE));
        assertEquals(0,in.fill(lava.copyWithAmount(1),FluidAction.EXECUTE));assertEquals(retained,r.fluids().save(REG));
    }

    @Test void twoDifferentLegalFluidsOrComponentsNeverCreateFreshMixedInlet(){
        var r=host(20242,Direction.NORTH).basicProcessing();
        r.bindSmelterFluidRecipeIndex(()->twoLegal());
        var in=r.fluids().inputView();var lava=new FluidStack(Fluids.LAVA,1);var water=new FluidStack(Fluids.WATER,1);
        assertTrue(in.isFluidValid(0,lava));assertTrue(in.isFluidValid(0,water));
        assertEquals(1,in.fill(lava,FluidAction.EXECUTE));var exact=r.fluids().save(REG);
        assertEquals(0,in.fill(water,FluidAction.SIMULATE));assertEquals(0,in.fill(water,FluidAction.EXECUTE));
        assertEquals(0,in.fill(component(lava,"different"),FluidAction.EXECUTE));assertEquals(exact,r.fluids().save(REG));
    }

    @Test void savedOvercapDuplicateSlotsAndMixedLegalFluidsRemainByteExactWithoutFurtherFills(){
        // Real public operations of the old unbounded generic storage create historical-schema fixtures.
        var old=new BasicProcessingFluidStorage(()->{});
        var huge=component(new FluidStack(Fluids.LAVA,Integer.MAX_VALUE),"duplicate-identity");
        assertEquals(Integer.MAX_VALUE,old.inputView().fill(huge,FluidAction.EXECUTE));
        assertEquals(7,old.inputView().fill(huge.copyWithAmount(7),FluidAction.EXECUTE));
        assertEquals(Integer.MAX_VALUE,old.inputView().getFluidInTank(0).getAmount());
        assertEquals(7,old.inputView().getFluidInTank(1).getAmount());
        var r=host(20243,Direction.NORTH).basicProcessing();r.bindSmelterFluidRecipeIndex(()->index(1));
        loadOld(r,old);var in=r.fluids().inputView();var exact=r.save(REG);
        assertEquals(0,in.fill(huge.copyWithAmount(1),FluidAction.SIMULATE));assertEquals(0,in.fill(huge.copyWithAmount(1),FluidAction.EXECUTE));
        assertEquals(exact,r.save(REG));assertEquals(Integer.MAX_VALUE+7L,total(in));
        var again=host(20243,Direction.NORTH).basicProcessing();again.bindSmelterFluidRecipeIndex(()->index(1));
        again.load(exact,REG);assertEquals(exact,again.save(REG));
        var mixed=new BasicProcessingFluidStorage(()->{});
        var lava=component(new FluidStack(Fluids.LAVA,20),"old lava");
        var water=component(new FluidStack(Fluids.WATER,30),"old legal water");
        assertEquals(20,mixed.inputView().fill(lava,FluidAction.EXECUTE));assertEquals(30,mixed.inputView().fill(water,FluidAction.EXECUTE));
        var m=host(20243,Direction.NORTH).basicProcessing();m.bindSmelterFluidRecipeIndex(()->twoLegal());loadOld(m,mixed);
        var preserved=m.save(REG);
        assertEquals(0,m.fluids().inputView().fill(lava.copyWithAmount(1),FluidAction.EXECUTE));
        assertEquals(0,m.fluids().inputView().fill(water.copyWithAmount(1),FluidAction.EXECUTE));assertEquals(preserved,m.save(REG));
        var mixedComponents=new BasicProcessingFluidStorage(()->{});
        assertEquals(20,mixedComponents.inputView().fill(lava,FluidAction.EXECUTE));
        assertEquals(7,mixedComponents.inputView().fill(component(new FluidStack(Fluids.LAVA,7),"other actual component"),FluidAction.EXECUTE));
        loadOld(m,mixedComponents);var preservedComponents=m.save(REG);
        assertEquals(0,m.fluids().inputView().fill(lava.copyWithAmount(1),FluidAction.EXECUTE));assertEquals(preservedComponents,m.save(REG));
    }

    @Test void oldInvalidWaterRemainsExactSlotButLegitimateNewFluidCanActuallyProcess(){
        var old=new BasicProcessingFluidStorage(()->{});
        var inert=component(new FluidStack(Fluids.WATER,57),"old invalid");
        assertEquals(57,old.inputView().fill(inert,FluidAction.EXECUTE));
        var r=host(20241,Direction.NORTH).basicProcessing();var idx=index(1);
        r.bindSmelterFluidRecipeIndex(()->idx);loadOld(r,old);
        var in=r.fluids().inputView();var before=r.save(REG);
        assertFalse(in.isFluidValid(0,inert));assertEquals(0,in.fill(inert.copyWithAmount(1),FluidAction.SIMULATE));
        assertEquals(0,in.fill(inert.copyWithAmount(1),FluidAction.EXECUTE));assertEquals(before,r.save(REG));
        assertEquals(1,in.fill(new FluidStack(Fluids.LAVA,1),FluidAction.SIMULATE));assertEquals(before,r.save(REG));
        assertEquals(1,in.fill(new FluidStack(Fluids.LAVA,1),FluidAction.EXECUTE));assertStack(inert,in.getFluidInTank(0));
        assertEquals(58,total(in));assertEquals(ProcessingPhase.IDLE,r.tick(idx,REG).state().phase());
        assertEquals(58,total(in));pay(r,256);
        for(int i=0;i<16;i++)r.tick(idx,REG);
        assertEquals(ProcessingPhase.IDLE,r.state().phase());
        assertStack(inert,in.getFluidInTank(0));assertEquals(57,total(in));assertEquals(0,r.energyBuffer().storedUnits());
        var returned=r.fluids().outputView().drain(new FluidStack(Fluids.WATER,1),FluidAction.EXECUTE);
        assertStack(new FluidStack(Fluids.WATER,1),returned);assertTrue(r.fluids().outputView().drain(1,FluidAction.EXECUTE).isEmpty());
        r.tick(idx,REG);assertStack(inert,in.getFluidInTank(0));assertEquals(57,total(in));

        var occupied=new BasicProcessingFluidStorage(()->{});
        for(int i=0;i<BasicProcessingFluidStorage.INPUT_TANKS;i++)assertEquals(1,occupied.inputView().fill(
            component(new FluidStack(Fluids.WATER,1),"old invalid slot "+i),FluidAction.EXECUTE));
        var full=host(20241,Direction.NORTH).basicProcessing();full.bindSmelterFluidRecipeIndex(()->idx);loadOld(full,occupied);
        var exact=full.save(REG);assertEquals(0,full.fluids().inputView().fill(new FluidStack(Fluids.LAVA,1),FluidAction.SIMULATE));
        assertEquals(0,full.fluids().inputView().fill(new FluidStack(Fluids.LAVA,1),FluidAction.EXECUTE));assertEquals(exact,full.save(REG));
    }

    @Test void bothTickInterfacesGateOnlyNewSmelterPlanAtSourceMinimumTotalHu(){
        var idx=index(1);var noItems=new RecipeIndex(List.of());
        var fluids=new FluidRecipeIndex(List.of(new FluidProcessingRecipe(RECIPE,MAP,0,
            List.of(new FluidVolume(LAVA,1)),List.of(new FluidVolume(WATER,1)),16,new EnergyRequirement(StarterEnergyTypes.HEAT,16))));
        for(int id=20241;id<=20244;id++)for(boolean universal:new boolean[]{true,false}){
            var r=host(id,Direction.NORTH).basicProcessing();r.bindSmelterFluidRecipeIndex(()->idx);
            var in=r.fluids().inputView();assertEquals(1,in.fill(new FluidStack(Fluids.LAVA,1),FluidAction.EXECUTE));
            long min=r.config().minimumInputUnits();pay(r,min-1);
            var before=r.fluids().save(REG);
            var below=universal?r.tick(idx,REG):r.tick(noItems,fluids);
            assertEquals(ProcessingPhase.IDLE,below.state().phase());assertEquals(min-1,r.energyBuffer().storedUnits());
            assertEquals(before,r.fluids().save(REG));pay(r,1);
            var started=universal?r.tick(idx,REG):r.tick(noItems,fluids);
            assertEquals(ProcessingPhase.PROCESSING,started.state().phase());
            assertEquals(1,started.state().batchCount());assertEquals(1,started.state().progressTicks());
            assertEquals(List.of(new FluidVolume(WATER,1)),started.state().pendingFluidOutputs());
            assertEquals(0,total(in));assertEquals(min-16,r.energyBuffer().storedUnits());
        }
    }

    @Test void preexistingZeroHeatActivePlanSurvivesAndCanResumeWithoutASecondInputDebit(){
        // Explicit old pending-schema fixture built with the real plan/state serializer; not a historic world claim.
        var previous=new BasicProcessingRuntime();
        previous.start(new BasicProcessingPlan(RECIPE,1,List.of(),List.of(new FluidVolume(LAVA,1)),
            List.of(),List.of(new FluidVolume(WATER,1)),16,16,false));
        var r=host(20244,Direction.NORTH).basicProcessing();var idx=index(1);r.bindSmelterFluidRecipeIndex(()->idx);
        var saved=r.save(REG);saved.put("processing",BasicProcessingSnapshotNbt.write(previous.state()));
        r.load(saved,REG);assertEquals(previous.state(),r.state());assertEquals(0,total(r.fluids().inputView()));
        assertEquals(previous.state(),r.tick(idx,REG).state());pay(r,256);
        for(int i=0;i<16;i++)r.tick(idx,REG);
        assertEquals(ProcessingPhase.IDLE,r.state().phase());assertEquals(0,r.energyBuffer().storedUnits());
        assertStack(new FluidStack(Fluids.WATER,1),r.fluids().outputView().drain(1,FluidAction.EXECUTE));
        assertTrue(r.fluids().outputView().drain(1,FluidAction.EXECUTE).isEmpty());
    }

    @Test void coveredSmelterPortsAndOtherFamilyPoliciesRemainIndependent(){
        var smelter=host(20241,Direction.NORTH);var r=smelter.basicProcessing();r.bindSmelterFluidRecipeIndex(()->index(1));
        var shutter=Gt6Attachments.SHUTTER.interact(AttachmentSide.UP,Gt6Attachments.SHUTTER.defaultAttachment(),
            AttachmentInteraction.use(0,0,false)).attachment();
        smelter.installCover(Direction.UP,shutter);smelter.installCover(Direction.WEST,shutter);
        assertNull(smelter.fluidHandler(Direction.UP));assertNull(smelter.fluidHandler(Direction.WEST));
        assertSame(r.fluids().inputView(),smelter.fluidHandler(null));
        smelter.removeCover(Direction.UP);smelter.removeCover(Direction.WEST);
        assertSame(r.fluids().inputView(),smelter.fluidHandler(Direction.UP));
        assertSame(r.fluids().outputView(),smelter.fluidHandler(Direction.WEST));
        for(var front:FRONTS){
            var generic=host(20001,front);var g=generic.basicProcessing().fluids();
            assertEquals(Integer.MAX_VALUE,g.inputView().getTankCapacity(0));
            for(var side:Direction.values())assertSame(side==Direction.DOWN?g.outputView():g.inputView(),generic.fluidHandler(side));
            assertEquals(1,g.inputView().fill(new FluidStack(Fluids.WATER,1),FluidAction.EXECUTE));
            var dryer=host(20311,front);var d=dryer.basicProcessing().fluids();
            assertSame(d.outputView(),dryer.fluidHandler(Direction.UP));assertSame(d.inputView(),dryer.fluidHandler(front.getOpposite()));
            assertSame(d.inputView(),dryer.fluidHandler(front.getClockWise()));assertNull(dryer.fluidHandler(Direction.DOWN));
            var canner=host(20161,front);var c=canner.basicProcessing();var cm=RecipeMapId.gt6Modern("canner");
            c.bindCannerFluidRecipeIndex(()->new UniversalRecipeIndex(List.of(recipe(cm,"test/canner/unrelated","minecraft:lava",100000))));
            assertEquals(128000,c.fluids().inputView().getTankCapacity(0));
            assertSame(c.fluids().outputView(),canner.fluidHandler(Direction.DOWN));
            assertSame(c.fluids().outputView(),canner.fluidHandler(front.getCounterClockWise()));
            assertEquals(1,c.fluids().inputView().fill(new FluidStack(Fluids.WATER,1),FluidAction.EXECUTE),"existing Canner unrelated fluid policy unchanged");
        }
    }

    private static MachineBlockEntity host(int id,Direction front){
        var block=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/basic_processing/"+id)).get();
        return new MachineBlockEntity(BlockPos.ZERO,block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING,front));
    }
    private static UniversalProcessingRecipe recipe(RecipeMapId map,String id,String fluid,long amount){
        return new UniversalProcessingRecipe(RecipeId.gt6Modern(id),map,List.of(),List.of(),List.of(),List.of(new FluidVolume(FluidId.parse(fluid),amount)),
            List.of(new FluidVolume(WATER,1)),16,new EnergyRequirement(StarterEnergyTypes.HEAT,16),0,RecipeFlags.LEGACY_DEFAULTS);
    }
    private static UniversalRecipeIndex index(long amount){
        var rows=new java.util.ArrayList<UniversalProcessingRecipe>();
        rows.add(recipe(MAP,"test/smelter_boundary/lava","minecraft:lava",amount));
        if(amount>1)rows.add(recipe(MAP,"test/smelter_boundary/smaller","minecraft:lava",1));
        rows.add(recipe(RecipeMapId.gt6Modern("canner"),"test/unrelated_capacity/lava","minecraft:lava",500000));
        return new UniversalRecipeIndex(rows);
    }
    private static UniversalRecipeIndex twoLegal(){
        return new UniversalRecipeIndex(List.of(recipe(MAP,"test/smelter_boundary/lava","minecraft:lava",1),
            recipe(MAP,"test/smelter_boundary/water","minecraft:water",1)));
    }
    private static FluidStack component(FluidStack stack,String value){
        var s=stack.copy();var tag=new CompoundTag();tag.putString("fixture",value);s.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));return s;
    }
    private static void loadOld(BasicProcessingMachineRuntime r,BasicProcessingFluidStorage old){
        var saved=r.save(REG);saved.put("fluids",old.save(REG));r.load(saved,REG);assertEquals(old.save(REG),r.fluids().save(REG));
    }
    private static long total(IFluidHandler h){long n=0;for(int i=0;i<h.getTanks();i++)n+=h.getFluidInTank(i).getAmount();return n;}
    private static void assertStack(FluidStack expected,FluidStack actual){
        assertTrue(FluidStack.isSameFluidSameComponents(expected,actual));assertEquals(expected.getAmount(),actual.getAmount());
    }
    private static void pay(BasicProcessingMachineRuntime r,long count){
        long before=r.energyBuffer().storedUnits();var accepted=r.nativeEnergyHandler().receive(new EnergyPacket(StarterEnergyTypes.HEAT,1,count),false);
        assertFalse(accepted.overcharged());assertEquals(count,accepted.acceptedPackets());assertEquals(before+count,r.energyBuffer().storedUnits());
    }
}
