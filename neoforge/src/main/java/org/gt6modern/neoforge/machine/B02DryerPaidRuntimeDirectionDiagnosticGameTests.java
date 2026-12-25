// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.player;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.require;

import java.util.EnumMap;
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
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Actual four supplied Dryer source payment and world fluid direction acceptance, not acquisition. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02DryerPaidRuntimeDirectionDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final RecipeId RECIPE=RecipeId.gt6Modern("oredict/wood/190/776f6f642d736f757263653a6c6f672f6774366d6f6465726e3a7275626265725f6c6f67");

    @GameTest(template=TEMPLATE,timeoutTicks=400)
    public void steelDryerPaysSourceDryLogAndTopDistilledWater(GameTestHelper helper) {
        verifyDryLog(helper,20311,32,8);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=400)
    public void invarDryerPaysSourceDryLogAndTopDistilledWater(GameTestHelper helper) {
        verifyDryLog(helper,20312,128,16);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=400)
    public void titaniumDryerPaysSourceDryLogAndTopDistilledWater(GameTestHelper helper) {
        verifyDryLog(helper,20313,512,32);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=400)
    public void tungstenCarbideDryerPaysSourceDryLogAndTopDistilledWater(GameTestHelper helper) {
        verifyDryLog(helper,20314,2048,64);
    }

    private static void verifyDryLog(GameTestHelper helper,int id,int packet,int parallel) {
        var level=helper.getLevel();var pos=helper.absolutePos(new BlockPos(3,1,3));
        for(var side:Direction.values())level.setBlockAndUpdate(pos.relative(side),Blocks.AIR.defaultBlockState());
        var key=ResourceLocation.parse("gt6modern:machine/basic_processing/"+id);
        level.setBlockAndUpdate(pos,Gt6Blocks.machineBlocks().get(key).get().defaultBlockState()
            .setValue(HorizontalDirectionalBlock.FACING,Direction.NORTH));
        verifyPlacedDryLog(helper,id,packet,parallel,player(helper),pos);
    }

    static void verifyPlacedDryLog(GameTestHelper helper,int id,int packet,int parallel,ServerPlayer actor,BlockPos pos) {
        var level=helper.getLevel();
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity,"registered Dryer host missing");
        var host=(MachineBlockEntity)level.getBlockEntity(pos);var runtime=host.basicProcessing();
        require(host.entry().legacyId()==id&&runtime!=null,"registered Dryer runtime missing");
        var log=registeredItem("gt6modern:rubber_log");var dry=registeredItem("gt6modern:log_dry");
        var wrong=new ItemStack(Items.COBBLESTONE);
        var distilled=BuiltInRegistries.FLUID.get(ResourceLocation.parse("gt6modern:distilled_water"));
        require(distilled!=Fluids.EMPTY,"registered distilled water absent");

        var index=UniversalProcessingRecipeManager.instance().index(level.registryAccess());
        var adapter=new ItemStackRecipeAdapter();var map=RecipeMapId.gt6Modern("drying");var heat=StarterEnergyTypes.HEAT;
        var recipe=index.findMachineDriven(map,0,List.of(adapter.toRecipeInput(log,level.registryAccess()).orElseThrow()),
            List.of(),packet*2L).orElseThrow(()->new GameTestAssertException("registered source Dryer L190 recipe missing")).recipe();
        require(recipe.id().equals(RECIPE)&&recipe.durationTicks()==128&&recipe.energy().unitsPerTick()==16
            &&recipe.energy().energyType().equals(heat)&&recipe.itemInputs().size()==1&&recipe.itemOutputs().size()==1
            &&ItemStack.matches(dry,adapter.toMinecraftOutput(recipe.itemOutputs().getFirst(),level.registryAccess()))
            &&recipe.outputChances().equals(List.of(10000))&&recipe.fluidInputs().isEmpty()&&recipe.fluidOutputs().size()==1
            &&recipe.fluidOutputs().getFirst().fluidId().equals(FluidId.gt6Modern("distilled_water"))
            &&recipe.fluidOutputs().getFirst().amountMb()==64,"loaded exact Dryer source L190 changed");
        require(index.findMachineDriven(map,0,List.of(adapter.toRecipeInput(wrong,level.registryAccess()).orElseThrow()),
            List.of(),packet*2L).isEmpty(),"wrong input fixture unexpectedly has a Dryer recipe");
        var config=runtime.config();
        require(config.recipeMapId().equals(map)&&config.acceptedEnergyType().equals(heat)&&config.minimumInputUnits()==packet/2
            &&config.recommendedInputUnits()==packet&&config.maximumInputUnits()==packet*2&&config.parallelLimit()==parallel
            &&config.parallelDuration()&&config.efficiencyBasisPoints()==10000,"source Dryer hardware contract changed");
        var port=level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,Direction.DOWN);
        require(port!=null&&port.energyType().equals(heat),"actual source bottom HU absent");
        for(var side:Direction.values())if(side!=Direction.DOWN)
            require(level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side)==null,"wrong HU face "+side);
        var wrongEu=port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,packet,1),false);
        long afterEu=runtime.energyBuffer().storedUnits();
        var wrongRu=port.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,packet,1),false);
        long afterRu=runtime.energyBuffer().storedUnits();
        // Pinned TD.java ALL_SIZE_IRRELEVANT includes HU: count denotes units, not packet size.
        var heatSizeProbe=port.receive(new EnergyPacket(heat,15,1),true);
        long afterHeatProbe=runtime.energyBuffer().storedUnits();
        System.out.println("B02_DRYER_RUNTIME_ENERGY_PROBES id="+id+" wrongEuPackets="+wrongEu.acceptedPackets()
            +" afterEu="+afterEu+" wrongRuPackets="+wrongRu.acceptedPackets()+" afterRu="+afterRu
            +" huSize15Count1SimAccepted="+heatSizeProbe.acceptedPackets()+" afterSim="+afterHeatProbe);
        require(wrongEu.acceptedPackets()==0&&afterEu==0,"wrong EU source family debited");
        require(wrongRu.acceptedPackets()==0&&afterRu==0,"wrong RU source family debited");
        require(heatSizeProbe.acceptedPackets()==1&&!heatSizeProbe.overcharged()&&afterHeatProbe==0,
            "source size-irrelevant HU simulation failed or debited");

        var internal=runtime.fluids().outputView();
        var menu=new BasicProcessingMenu[1];var wrongAdmitted=new boolean[1];
        long[] paid={0},start={0},lastProgress={0},lastTick={0};
        helper.startSequence().thenIdle(7).thenExecute(()->{
            actor.setPos(pos.getCenter().add(2,0,0));
            actor.gameMode.useItemOn(actor,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,
                new BlockHitResult(pos.getCenter().add(0,.5,0),Direction.UP,pos,false));
            require(actor.containerMenu instanceof BasicProcessingMenu&&!actor.getAbilities().instabuild,"actual survival Dryer menu missing");
            menu[0]=(BasicProcessingMenu)actor.containerMenu;
            require(runtime.state().phase()==ProcessingPhase.IDLE&&runtime.energyBuffer().storedUnits()==0
                &&internal.drain(1000,FluidAction.SIMULATE).isEmpty(),"missing input generated source output");
            menu[0].setCarried(wrong.copy());menu[0].clicked(0,0,ClickType.PICKUP,actor);
            wrongAdmitted[0]=ItemStack.matches(menu[0].getSlot(0).getItem(),wrong);
            if(wrongAdmitted[0])require(menu[0].getCarried().isEmpty(),"wrong input duplicate");
            else{
                require(ItemStack.matches(menu[0].getCarried(),wrong)&&menu[0].getSlot(0).getItem().isEmpty(),"wrong input mutation");
                menu[0].setCarried(ItemStack.EMPTY);
            }
        }).thenIdle(5).thenExecute(()->{
            require(runtime.state().phase()==ProcessingPhase.IDLE&&runtime.energyBuffer().storedUnits()==0
                &&internal.drain(1000,FluidAction.SIMULATE).isEmpty(),"wrong input generated fluid or debited");
            if(wrongAdmitted[0]){
                require(ItemStack.matches(menu[0].getSlot(0).getItem(),wrong),"wrong input consumed");
                menu[0].clicked(0,0,ClickType.PICKUP,actor);
                require(ItemStack.matches(menu[0].getCarried(),wrong)&&menu[0].getSlot(0).getItem().isEmpty(),"wrong input return");
                menu[0].setCarried(ItemStack.EMPTY);
            }
            for(int i=0;i<BasicProcessingMenu.ITEMS;i++)require(menu[0].getSlot(i).getItem().isEmpty(),"unpaid fixture output");
            System.out.println("B02_DRYER_RUNTIME_NEGATIVE id="+id+" missingNoOutput=true wrongInputAdmitted="+wrongAdmitted[0]
                +" wrongInputNoDebit=true wrongEuPackets=0 wrongRuPackets=0 huSize15Count1SimulationAccepted=1 simulationDebit=0 wrongEnergyFaces=0");
            menu[0].setCarried(log.copy());menu[0].clicked(0,0,ClickType.PICKUP,actor);
            require(menu[0].getCarried().isEmpty()&&ItemStack.matches(menu[0].getSlot(0).getItem(),log),"real rubber log input rejected");
        }).thenWaitUntil(()->{
            var plan=runtime.state();require(plan.phase()==ProcessingPhase.PROCESSING,"waiting actual Dryer source plan");
            require(plan.selectedRecipeId().orElseThrow().equals(RECIPE)&&plan.batchCount()==1&&plan.durationTicks()==128
                &&plan.energyUnitsPerTick()==16&&plan.progressTicks()==0&&runtime.energyBuffer().storedUnits()==0
                &&internal.drain(1000,FluidAction.SIMULATE).isEmpty(),"wrong unpaid source Dryer plan");
            start[0]=host.observedServerTicks();lastTick[0]=start[0];
            System.out.println("B02_DRYER_RUNTIME_PLAN id="+id+" recipe="+plan.selectedRecipeId().orElseThrow()+" ticks=128 rate=16 batch=1");
        }).thenWaitUntil(()->{
            var fluid=internal.drain(1000,FluidAction.SIMULATE);
            if(ItemStack.matches(menu[0].getSlot(12).getItem(),dry)&&fluid.getFluid()==distilled&&fluid.getAmount()==64)return;
            var active=runtime.state();long now=host.observedServerTicks();
            require(active.phase()==ProcessingPhase.PROCESSING&&active.progressTicks()>=lastProgress[0]
                &&active.progressTicks()-lastProgress[0]<=now-lastTick[0],"source Dryer progression exceeded natural ticks");
            lastProgress[0]=active.progressTicks();lastTick[0]=now;
            if(paid[0]<2048&&runtime.energyBuffer().storedUnits()<16){
                long before=runtime.energyBuffer().storedUnits();
                var result=port.receive(new EnergyPacket(heat,1,packet),false);
                long actualDebit=runtime.energyBuffer().storedUnits()-before;
                require(result.acceptedPackets()==packet&&!result.overcharged()&&actualDebit==packet
                    &&result.storedUnits()==runtime.energyBuffer().storedUnits(),"actual legal source HU units rejected or miscounted");
                paid[0]+=actualDebit;
            }
            require(false,"waiting actual source Dryer paid outputs");
        }).thenExecute(()->{
            long retained=runtime.energyBuffer().storedUnits(),elapsed=host.observedServerTicks()-start[0];
            require(runtime.state().phase()==ProcessingPhase.IDLE&&elapsed>=128&&paid[0]==2048&&retained==0,"source Dryer paid HU/time not conserved");
            for(int i=0;i<12;i++)require(menu[0].getSlot(i).getItem().isEmpty(),"unpaid source log retained");
            for(int i=13;i<24;i++)require(menu[0].getSlot(i).getItem().isEmpty(),"unexpected Dryer item");
            menu[0].clicked(12,0,ClickType.PICKUP,actor);
            require(ItemStack.matches(menu[0].getCarried(),dry)&&menu[0].getSlot(12).getItem().isEmpty(),"wrong actual dry log");
            var obtained=menu[0].getCarried().copy();menu[0].setCarried(ItemStack.EMPTY);
            menu[0].clicked(12,0,ClickType.PICKUP,actor);
            require(menu[0].getCarried().isEmpty()&&actor.getInventory().add(obtained),"duplicate/lost dry log");
            System.out.println("B02_DRYER_RUNTIME_PAID id="+id+" elapsed="+elapsed+" paidHU="+paid[0]+" retainedHU="+retained
                +" consumedRubberLog=1 paidDryLog=1 itemDuplicate=0 internalDistilledMb=64");

            var sides=new EnumMap<Direction,IFluidHandler>(Direction.class);
            var probes=new EnumMap<Direction,FluidStack>(Direction.class);
            for(var side:Direction.values()){
                var handler=level.getCapability(Capabilities.FluidHandler.BLOCK,pos,side);
                sides.put(side,handler);probes.put(side,drain(handler,FluidAction.SIMULATE));
                System.out.println("B02_DRYER_RUNTIME_DRAIN_SIM id="+id+" side="+side+" capability="+(handler!=null)
                    +" fluid="+probes.get(side));
            }
            var remaining=internal.drain(1000,FluidAction.SIMULATE);
            require(remaining.getFluid()==distilled&&remaining.getAmount()==64,"direction simulations mutated the source output");
            var actualTop=drain(sides.get(Direction.UP),FluidAction.EXECUTE);
            var actualBottom=FluidStack.EMPTY;
            var bottomProbe=probes.get(Direction.DOWN);
            if(actualTop.isEmpty()&&bottomProbe.getFluid()==distilled&&bottomProbe.getAmount()==64)
                actualBottom=drain(sides.get(Direction.DOWN),FluidAction.EXECUTE);
            boolean repeatEmpty=internal.drain(1000,FluidAction.SIMULATE).isEmpty()
                &&drain(sides.get(Direction.UP),FluidAction.EXECUTE).isEmpty()
                &&drain(sides.get(Direction.DOWN),FluidAction.EXECUTE).isEmpty();
            System.out.println("B02_DRYER_RUNTIME_DIRECTION id="+id+" expectedTopMb=64 actualTop="+actualTop
                +" actualBottom="+actualBottom+" topSim="+probes.get(Direction.UP)+" bottomSim="+bottomProbe+" repeatEmpty="+repeatEmpty);
            actor.closeContainer();
            require(actualTop.getFluid()==distilled&&actualTop.getAmount()==64&&actualBottom.isEmpty()&&repeatEmpty
                &&probes.entrySet().stream().allMatch(e->e.getKey()==Direction.UP||e.getValue().isEmpty()),
                "source top-only distilled output discrepancies: top="+actualTop+" bottom="+actualBottom+" probes="+probes);
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void rotatedSteelDryerPaysMineralWaterThroughRearLeftAndHonorsTopCover(GameTestHelper helper) {
        var level=helper.getLevel();var pos=helper.absolutePos(new BlockPos(3,1,3));
        for(var side:Direction.values())level.setBlockAndUpdate(pos.relative(side),Blocks.AIR.defaultBlockState());
        var key=ResourceLocation.parse("gt6modern:machine/basic_processing/20311");
        level.setBlockAndUpdate(pos,Gt6Blocks.machineBlocks().get(key).get().defaultBlockState()
            .setValue(HorizontalDirectionalBlock.FACING,Direction.EAST));
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity,"actual rotated Dryer missing");
        var host=(MachineBlockEntity)level.getBlockEntity(pos);var runtime=host.basicProcessing();
        require(host.entry().legacyId()==20311&&host.facing()==Direction.EAST&&runtime!=null,"rotated source fixture invalid");
        var mineral=BuiltInRegistries.FLUID.get(ResourceLocation.parse("gt6modern:potion_mineralwater"));
        var distilled=BuiltInRegistries.FLUID.get(ResourceLocation.parse("gt6modern:distilled_water"));
        require(mineral!=Fluids.EMPTY&&distilled!=Fluids.EMPTY,"registered source fluids absent");
        var recipeId=RecipeId.gt6Modern("drying/potion_mineralwater");
        var map=RecipeMapId.gt6Modern("drying");var heat=StarterEnergyTypes.HEAT;
        var sourceInput=new FluidVolume(FluidId.gt6Modern("potion_mineralwater"),10);
        var sourceOutput=new FluidVolume(FluidId.gt6Modern("distilled_water"),8);
        var recipe=UniversalProcessingRecipeManager.instance().index(level.registryAccess())
            .findMachineDriven(map,0,List.of(),List.of(sourceInput),64)
            .orElseThrow(()->new GameTestAssertException("registered mineral water source recipe absent")).recipe();
        require(recipe.id().equals(recipeId)&&recipe.fluidInputs().equals(List.of(sourceInput))
            &&recipe.fluidOutputs().equals(List.of(sourceOutput))&&recipe.itemInputs().isEmpty()
            &&recipe.itemOutputs().isEmpty()&&recipe.durationTicks()==16&&recipe.energy().unitsPerTick()==16
            &&recipe.energy().energyType().equals(heat),"exact L527 drying recipe changed");
        var port=level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,Direction.DOWN);
        require(port!=null&&port.energyType().equals(heat),"rotated Dryer bottom HU missing");
        var input=runtime.fluids().inputView();var output=runtime.fluids().outputView();
        long[] paid={0},start={0},lastProgress={0},lastTick={0};
        helper.startSequence().thenIdle(5).thenExecute(()->{
            for(var side:List.of(Direction.DOWN,Direction.EAST,Direction.NORTH,Direction.UP)){
                var handler=level.getCapability(Capabilities.FluidHandler.BLOCK,pos,side);
                int accepted=handler==null?0:handler.fill(new FluidStack(mineral,10),FluidAction.EXECUTE);
                require(accepted==0,"illegal fluid inlet "+side);
            }
            require(storedFluid(input)==0&&output.drain(1000,FluidAction.SIMULATE).isEmpty(),"illegal fill mutated storage");
            for(var side:List.of(Direction.WEST,Direction.SOUTH)){
                var handler=level.getCapability(Capabilities.FluidHandler.BLOCK,pos,side);
                require(handler!=null&&handler.fill(new FluidStack(mineral,5),FluidAction.EXECUTE)==5,
                    "actual legal rear/left inlet rejected "+side);
            }
            require(storedFluid(input)==10&&runtime.energyBuffer().storedUnits()==0,"actual 5+5 mineral fluid payment mismatch");
            System.out.println("B02_DRYER_FLUID_INLET id=20311 facing=EAST rearWEST=5 leftSOUTH=5 downFrontRightUpAccepted=0 inputMb=10");
        }).thenWaitUntil(()->{
            var plan=runtime.state();
            require(plan.phase()==ProcessingPhase.PROCESSING,"waiting source mineral dry plan");
            require(plan.selectedRecipeId().orElseThrow().equals(recipeId)&&plan.batchCount()==1&&plan.durationTicks()==16
                &&plan.energyUnitsPerTick()==16&&plan.progressTicks()==0&&runtime.energyBuffer().storedUnits()==0,
                "wrong mineral source plan");
            start[0]=host.observedServerTicks();lastTick[0]=start[0];
        }).thenWaitUntil(()->{
            var fluid=output.drain(1000,FluidAction.SIMULATE);
            if(fluid.getFluid()==distilled&&fluid.getAmount()==8)return;
            var active=runtime.state();long now=host.observedServerTicks();
            require(active.phase()==ProcessingPhase.PROCESSING&&active.progressTicks()>=lastProgress[0]
                &&active.progressTicks()-lastProgress[0]<=now-lastTick[0],"mineral source exceeded natural ticks");
            lastProgress[0]=active.progressTicks();lastTick[0]=now;
            if(paid[0]<256&&runtime.energyBuffer().storedUnits()<16){
                long before=runtime.energyBuffer().storedUnits();
                var result=port.receive(new EnergyPacket(heat,1,32),false);
                long actual=runtime.energyBuffer().storedUnits()-before;
                require(result.acceptedPackets()==32&&!result.overcharged()&&actual==32,"actual mineral source HU rejected");
                paid[0]+=actual;
            }
            require(false,"waiting actual paid mineral source output");
        }).thenExecute(()->{
            long elapsed=host.observedServerTicks()-start[0];
            require(runtime.state().phase()==ProcessingPhase.IDLE&&elapsed>=16&&paid[0]==256
                &&runtime.energyBuffer().storedUnits()==0&&storedFluid(input)==0,"actual mineral payment not conserved");
            for(var side:Direction.values())if(side!=Direction.UP)
                require(drain(level.getCapability(Capabilities.FluidHandler.BLOCK,pos,side),FluidAction.SIMULATE).isEmpty(),
                    "non-top mineral output "+side);
            var uncovered=drain(level.getCapability(Capabilities.FluidHandler.BLOCK,pos,Direction.UP),FluidAction.SIMULATE);
            require(uncovered.getFluid()==distilled&&uncovered.getAmount()==8,"actual top mineral output missing");
            host.installCover(Direction.UP,Gt6Attachments.SHUTTER.interact(AttachmentSide.UP,
                Gt6Attachments.SHUTTER.defaultAttachment(),AttachmentInteraction.use(0,0,false)).attachment());
            var covered=level.getCapability(Capabilities.FluidHandler.BLOCK,pos,Direction.UP);
            require(drain(covered,FluidAction.SIMULATE).isEmpty()&&drain(covered,FluidAction.EXECUTE).isEmpty(),
                "top inverted shutter admitted source fluid");
            var retained=output.drain(1000,FluidAction.SIMULATE);
            require(retained.getFluid()==distilled&&retained.getAmount()==8,"cover gate mutated internal output");
            host.removeCover(Direction.UP);
            var restored=level.getCapability(Capabilities.FluidHandler.BLOCK,pos,Direction.UP);
            var actual=drain(restored,FluidAction.EXECUTE);
            require(actual.getFluid()==distilled&&actual.getAmount()==8&&drain(restored,FluidAction.EXECUTE).isEmpty()
                &&output.drain(1000,FluidAction.SIMULATE).isEmpty(),"actual restored top output wrong or duplicate");
            System.out.println("B02_DRYER_FLUID_COVER id=20311 elapsed="+elapsed+" paidHU="+paid[0]
                +" retainedHU=0 consumedMb=10 blockedSim=0 blockedActual=0 retainedMb=8 restoredTopMb="+actual.getAmount()+" repeat=0");
        }).thenSucceed();
    }

    private static int storedFluid(IFluidHandler handler) {
        int total=0;
        for(int i=0;i<handler.getTanks();i++)total+=handler.getFluidInTank(i).getAmount();
        return total;
    }

    private static ItemStack registeredItem(String name) {
        var key=ResourceLocation.parse(name);var item=BuiltInRegistries.ITEM.get(key);
        require(item!=Items.AIR&&BuiltInRegistries.ITEM.getKey(item).equals(key),"registered source item absent "+name);
        return new ItemStack(item);
    }

    private static FluidStack drain(IFluidHandler handler,FluidAction action) {
        return handler==null?FluidStack.EMPTY:handler.drain(1000,action);
    }
}
