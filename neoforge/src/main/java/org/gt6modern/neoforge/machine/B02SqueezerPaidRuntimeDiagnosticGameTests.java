// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.player;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.require;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Supplied registered Squeezer hosts; actual paid source processing, not machine acquisition. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02SqueezerPaidRuntimeDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final RecipeId RECIPE=RecipeId.gt6Modern("oredict/slime/125/6d696e6563726166743a736c696d655f62616c6c");
    record Source(int id,int packet,int parallel) {}

    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void bronzeSqueezerPaysActualSlimeFluid(GameTestHelper helper) { verifySupplied(helper,new Source(20071,32,4)); }

    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void steelSqueezerPaysActualSlimeFluid(GameTestHelper helper) { verifySupplied(helper,new Source(20072,128,8)); }

    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void titaniumSqueezerPaysActualSlimeFluid(GameTestHelper helper) { verifySupplied(helper,new Source(20073,512,16)); }

    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void tungstensteelSqueezerPaysActualSlimeFluid(GameTestHelper helper) { verifySupplied(helper,new Source(20074,2048,32)); }

    private static void verifySupplied(GameTestHelper helper,Source source) {
        var level=helper.getLevel();var pos=helper.absolutePos(new BlockPos(3,1,3));
        var key=ResourceLocation.parse("gt6modern:machine/basic_processing/"+source.id());
        var state=Gt6Blocks.machineBlocks().get(key).get().defaultBlockState()
            .setValue(HorizontalDirectionalBlock.FACING,Direction.NORTH);
        level.setBlockAndUpdate(pos,state);
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity,"registered source Squeezer host missing");
        verifyPaidSlime(helper,(MachineBlockEntity)level.getBlockEntity(pos),source);
    }

    static void verifyPaidSlime(GameTestHelper helper,MachineBlockEntity host,Source source) {
        var level=helper.getLevel();var pos=host.getBlockPos();var runtime=host.basicProcessing();
        require(host.entry().legacyId()==source.id()&&runtime!=null,"source Squeezer runtime identity missing");
        var actor=player(helper);var slimeBall=new ItemStack(Items.SLIME_BALL);var wrong=new ItemStack(Items.COBBLESTONE);
        var slime=BuiltInRegistries.FLUID.get(ResourceLocation.parse("gt6modern:slime"));
        require(slime!=Fluids.EMPTY,"registered source slime fluid absent");
        var recipeIndex=UniversalProcessingRecipeManager.instance().index(level.registryAccess());
        var adapter=new ItemStackRecipeAdapter();var map=RecipeMapId.gt6Modern("squeezer");var energy=StarterEnergyTypes.KINETIC_PUSH;
        var recipe=recipeIndex.findMachineDriven(map,0,
            List.of(adapter.toRecipeInput(slimeBall,level.registryAccess()).orElseThrow()),List.of(),source.packet()*2L)
            .orElseThrow(()->new GameTestAssertException("registered source slime L125 recipe missing")).recipe();
        require(recipe.id().equals(RECIPE)&&recipe.durationTicks()==64&&recipe.energy().unitsPerTick()==16
            &&recipe.energy().energyType().equals(energy)&&recipe.itemInputs().size()==1
            &&recipe.itemOutputs().isEmpty()&&recipe.fluidInputs().isEmpty()&&recipe.fluidOutputs().size()==1
            &&recipe.fluidOutputs().getFirst().fluidId().equals(FluidId.gt6Modern("slime"))
            &&recipe.fluidOutputs().getFirst().amountMb()==250,"loaded source slime L125 recipe changed");
        require(recipeIndex.findMachineDriven(map,0,List.of(adapter.toRecipeInput(wrong,level.registryAccess()).orElseThrow()),
            List.of(),source.packet()*2L).isEmpty(),"wrong-input fixture unexpectedly has a source recipe");
        var config=runtime.config();
        require(config.recipeMapId().equals(map)&&config.acceptedEnergyType().equals(energy)
            &&config.minimumInputUnits()==source.packet()/2&&config.recommendedInputUnits()==source.packet()
            &&config.maximumInputUnits()==source.packet()*2L&&config.efficiencyBasisPoints()==10000
            &&config.parallelLimit()==source.parallel()&&config.parallelDuration(),"source Squeezer hardware contract changed");

        var port=level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,Direction.UP);
        require(port!=null&&port.energyType().equals(energy),"actual source top KU missing");
        for(var side:Direction.values())if(side!=Direction.UP)
            require(level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side)==null,"wrong energy face "+side);
        var wrongRu=port.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,source.packet(),1),false);
        var wrongEu=port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,source.packet(),1),false);
        var undersized=port.receive(new EnergyPacket(energy,source.packet()/2-1,1),false);
        require(wrongRu.acceptedPackets()==0&&wrongEu.acceptedPackets()==0&&undersized.acceptedPackets()==0
            &&runtime.energyBuffer().storedUnits()==0,"wrong source family or undersized packet debited");

        var bottom=level.getCapability(Capabilities.FluidHandler.BLOCK,pos,Direction.DOWN);
        require(bottom!=null&&bottom.drain(250,FluidAction.EXECUTE).isEmpty(),"cold source bottom fluid output was not empty");
        long expectedWork=Math.multiplyExact(recipe.durationTicks(),recipe.energy().unitsPerTick());
        long expectedPaid=((expectedWork+source.packet()-1)/source.packet())*source.packet();
        BasicProcessingMenu[] menu={null};
        long[] paid={0},start={0},lastTick={0},lastProgress={0};
        boolean[] wrongAdmitted={false};
        helper.startSequence().thenIdle(7).thenExecute(()->{
            actor.setPos(pos.getCenter().add(2,0,0));
            actor.gameMode.useItemOn(actor,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,
                new BlockHitResult(pos.getCenter().add(0,.5,0),Direction.UP,pos,false));
            require(actor.containerMenu instanceof BasicProcessingMenu&&!actor.getAbilities().instabuild,
                "actual survival Squeezer menu did not open");
            menu[0]=(BasicProcessingMenu)actor.containerMenu;
            require(runtime.state().phase()==ProcessingPhase.IDLE&&runtime.energyBuffer().storedUnits()==0
                &&bottom.drain(250,FluidAction.EXECUTE).isEmpty(),"missing input generated output or debited");
            menu[0].setCarried(wrong.copy());menu[0].clicked(0,0,net.minecraft.world.inventory.ClickType.PICKUP,actor);
            wrongAdmitted[0]=ItemStack.matches(menu[0].getSlot(0).getItem(),wrong);
            if(wrongAdmitted[0])require(menu[0].getCarried().isEmpty(),"wrong input duplicate");
            else require(ItemStack.matches(menu[0].getCarried(),wrong)&&menu[0].getSlot(0).getItem().isEmpty(),"wrong input mutation");
            if(!wrongAdmitted[0])menu[0].setCarried(ItemStack.EMPTY);
        }).thenIdle(5).thenExecute(()->{
            require(runtime.state().phase()==ProcessingPhase.IDLE&&runtime.energyBuffer().storedUnits()==0
                &&bottom.drain(250,FluidAction.EXECUTE).isEmpty(),"wrong input generated output or debited");
            if(wrongAdmitted[0]){
                require(ItemStack.matches(menu[0].getSlot(0).getItem(),wrong),"wrong input consumed");
                menu[0].clicked(0,0,net.minecraft.world.inventory.ClickType.PICKUP,actor);
                require(ItemStack.matches(menu[0].getCarried(),wrong)&&menu[0].getSlot(0).getItem().isEmpty(),"wrong input return");
                menu[0].setCarried(ItemStack.EMPTY);
            }
            for(int i=0;i<BasicProcessingMenu.ITEMS;i++)require(menu[0].getSlot(i).getItem().isEmpty(),"unpaid fixture produced item");
            System.out.println("B02_SQUEEZER_RUNTIME_NEGATIVE id="+source.id()+" missingNoOutput=true wrongInputAdmitted="
                +wrongAdmitted[0]+" wrongInputNoDebit=true wrongRuPackets=0 wrongEuPackets=0 undersizedPackets=0 wrongFaces=0");
            menu[0].setCarried(slimeBall.copy());menu[0].clicked(0,0,net.minecraft.world.inventory.ClickType.PICKUP,actor);
            require(menu[0].getCarried().isEmpty()&&ItemStack.matches(menu[0].getSlot(0).getItem(),slimeBall),"real slimeball input rejected");
        }).thenWaitUntil(()->{
            var plan=runtime.state();
            require(plan.phase()==ProcessingPhase.PROCESSING,"waiting actual source Squeezer plan");
            require(plan.selectedRecipeId().orElseThrow().equals(RECIPE)&&plan.batchCount()==1&&plan.durationTicks()==64
                &&plan.energyUnitsPerTick()==16&&plan.progressTicks()==0&&runtime.energyBuffer().storedUnits()==0
                &&bottom.drain(250,FluidAction.EXECUTE).isEmpty(),"wrong unpaid source plan "+plan);
            start[0]=host.observedServerTicks();lastTick[0]=start[0];
            System.out.println("B02_SQUEEZER_RUNTIME_PLAN id="+source.id()+" recipe="+plan.selectedRecipeId().orElseThrow()
                +" duration="+plan.durationTicks()+" rate="+plan.energyUnitsPerTick()+" batch="+plan.batchCount());
        }).thenWaitUntil(()->{
            var preview=bottom.drain(250,FluidAction.SIMULATE);
            if(preview.getAmount()==250&&preview.getFluid()==slime)return;
            var active=runtime.state();long now=host.observedServerTicks();
            require(active.phase()==ProcessingPhase.PROCESSING&&active.progressTicks()>=lastProgress[0]
                &&active.progressTicks()-lastProgress[0]<=now-lastTick[0],"source progression exceeded natural ticks");
            lastProgress[0]=active.progressTicks();lastTick[0]=now;
            if(paid[0]<expectedWork&&runtime.energyBuffer().storedUnits()<16){
                var result=port.receive(new EnergyPacket(energy,source.packet(),1),false);
                require(result.acceptedPackets()==1&&!result.overcharged(),"actual legal KU packet rejected");
                paid[0]+=source.packet();
            }
            require(false,"waiting actual paid source slime fluid");
        }).thenExecute(()->{
            var retained=runtime.energyBuffer().storedUnits();long elapsed=host.observedServerTicks()-start[0];
            require(runtime.state().phase()==ProcessingPhase.IDLE&&elapsed>=64&&paid[0]==expectedPaid
                &&paid[0]-retained==expectedWork,"source paid KU/time not conserved");
            for(int i=0;i<BasicProcessingMenu.ITEMS;i++)require(menu[0].getSlot(i).getItem().isEmpty(),"unpaid input or unexpected item output");
            for(var side:Direction.values())if(side!=Direction.DOWN){
                var wrongSide=level.getCapability(Capabilities.FluidHandler.BLOCK,pos,side);
                require(wrongSide==null||wrongSide.drain(250,FluidAction.EXECUTE).isEmpty(),"non-bottom output drained "+side);
            }
            var payout=bottom.drain(1000,FluidAction.EXECUTE);
            require(payout.getFluid()==slime&&payout.getAmount()==250&&bottom.drain(1000,FluidAction.EXECUTE).isEmpty(),"wrong or duplicate exact bottom payout");
            System.out.println("B02_SQUEEZER_RUNTIME_PAID id="+source.id()+" recipe="+RECIPE+" actualElapsed="+elapsed
                +" paidKU="+paid[0]+" retainedKU="+retained+" usedKU="+(paid[0]-retained)
                +" consumedSlimeball=1 bottomSlimeMb=250 wrongSideDrain=0 duplicate=0 PASS");
        }).thenIdle(5).thenExecute(()->{
            require(runtime.state().phase()==ProcessingPhase.IDLE&&bottom.drain(1000,FluidAction.EXECUTE).isEmpty(),
                "source output repeated without paid input");
            actor.closeContainer();
        }).thenSucceed();
    }
}
