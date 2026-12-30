// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;

/** Three bounded independent paid chains using returned physical parts and boards, not replacement fixtures. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02MiddleFinishedCircuitEarnedProductionGameTests {
    private static final String TEMPLATE=B02ToolManufacturingGameTests.TEMPLATE;
    private static final String MARKER="B02_MIDDLE_CIRCUIT_EARNED";

    @GameTest(template=TEMPLATE,timeoutTicks=600)
    public void middleCircuitEarnedAdvancedTinChain(GameTestHelper helper){
        chain(helper,613,30104,689,30204,730,30303,"gold","molten_tin");
    }
    @GameTest(template=TEMPLATE,timeoutTicks=600)
    public void middleCircuitEarnedEliteSolderChain(GameTestHelper helper){
        chain(helper,613,30104,689,30204,731,30304,"gold","molten_soldering_alloy");
    }
    @GameTest(template=TEMPLATE,timeoutTicks=600)
    public void middleCircuitEarnedMasterTinChain(GameTestHelper helper){
        chain(helper,616,30106,691,30206,736,30305,"platinum","molten_tin");
    }

    private static void chain(GameTestHelper helper,int partLine,int partId,int boardLine,int boardId,
            int bathLine,int circuitId,String wire,String fluid){
        var actor=GameTestPlayers.create(helper);
        actor.setGameMode(GameType.SURVIVAL);actor.getAbilities().instabuild=false;
        var press=place(helper,actor,new BlockPos(1,1,2),20231);
        var bath=place(helper,actor,new BlockPos(4,1,2),22002);
        require(press.basicProcessing().config().recipeMapId().equals(StarterRecipeMaps.PRESS)
            && bath.basicProcessing().config().recipeMapId().equals(StarterRecipeMaps.BATH),"actual chain host maps differ");
        var seq=helper.startSequence().thenIdle(4);
        ItemStack[] earnedParts={ItemStack.EMPTY},earnedBoard={ItemStack.EMPTY},earnedCircuit={ItemStack.EMPTY};
        long[] paid={0};
        for(int i=0;i<4;i++){
            runStage(helper,seq,press,partLine,partId,16,null,()->List.of(
                form(helper,wire,"wire_fine"),form(helper,"signalum","wire_fine"),
                form(helper,"redstone_alloy","plate_gem_tiny")),taken->{
                    if(earnedParts[0].isEmpty())earnedParts[0]=taken;
                    else {
                        require(ItemStack.isSameItemSameComponents(earnedParts[0],taken),"different actual earned part identity");
                        earnedParts[0].grow(taken.getCount());
                    }
                },paid);
        }
        runStage(helper,seq,press,boardLine,boardId,64,null,()->{
            require(ItemStack.matches(earnedParts[0],tech(partId,4)),"four actual extracted parts not available");
            var actual=earnedParts[0];earnedParts[0]=ItemStack.EMPTY;
            return List.of(tech(30006,1),actual);
        },taken->earnedBoard[0]=taken,paid);
        runStage(helper,seq,bath,bathLine,circuitId,64,fluid,()->{
            require(ItemStack.matches(earnedBoard[0],tech(boardId,1)),"actual extracted board not available");
            var actual=earnedBoard[0];earnedBoard[0]=ItemStack.EMPTY;
            return List.of(actual);
        },taken->earnedCircuit[0]=taken,paid);
        seq.thenExecute(()->{
            require(earnedParts[0].isEmpty()&&earnedBoard[0].isEmpty()
                &&ItemStack.matches(earnedCircuit[0],tech(circuitId,1))&&paid[0]==2048,
                "actual earned chain conservation failed");
            System.out.println(MARKER+"_PASS bathLine="+bathLine+" parts=4 board=1 output="+circuitId
                +" earnedPartsTransferred=true earnedBoardTransferred=true totalKU="+paid[0]
                +" rawFormsPlateFluidSupplied=true hostSupplied=true runtimeViewsFixture=true");
        }).thenSucceed();
    }

    private static void runStage(GameTestHelper helper,GameTestSequence seq,MachineBlockEntity host,int line,int result,
            int duration,String fluid,java.util.function.Supplier<List<ItemStack>> inputSupplier,
            java.util.function.Consumer<ItemStack> outputConsumer,long[] totalPaid){
        var runtime=host.basicProcessing();var inventory=runtime.inventory().inputView();
        var output=runtime.inventory().outputView();var tank=runtime.fluids().inputView();
        var adapter=new ItemStackRecipeAdapter();var regs=helper.getLevel().registryAccess();
        var press=fluid==null;
        UniversalProcessingRecipe[] selected={null};long[] start={0},packets={0},paid={0},lastTick={0},lastProgress={0};
        seq.thenExecute(()->{
            require(runtime.state().phase()==ProcessingPhase.IDLE&&runtime.energyBuffer().storedUnits()==0,
                "initial stage not clean L"+line);
            for(int slot=0;slot<output.getSlots();slot++)require(output.getStackInSlot(slot).isEmpty(),"stage output occupied");
            var offered=inputSupplier.get();
            var semantic=offered.stream().map(s->adapter.toRecipeInput(s,regs).orElseThrow()).toList();
            var fluids=press?List.<FluidVolume>of():List.of(new FluidVolume(FluidId.gt6Modern(fluid),73));
            var found=UniversalProcessingRecipeManager.instance().index(regs)
                .findMachineDriven(press?StarterRecipeMaps.PRESS:StarterRecipeMaps.BATH,0,semantic,fluids,press?16:0)
                .orElseThrow().recipe();
            require(found.id().value().path().contains("source_%04d/".formatted(line))
                &&found.durationTicks()==duration&&found.energy().unitsPerTick()==(press?16:0)
                &&found.itemOutputs().size()==1&&ItemStack.matches(tech(result,1),adapter.toMinecraftOutput(found.itemOutputs().getFirst(),regs))
                &&found.outputChances().equals(List.of(10000))&&found.fluidOutputs().isEmpty(),"live source identity drift L"+line);
            selected[0]=found;
            for(int i=0;i<offered.size();i++){
                var stack=offered.get(i);
                require(inventory.getStackInSlot(i).isEmpty(),"input occupied");
                var remainder=inventory.insertItem(i,stack,false);
                require(remainder.isEmpty()&&ItemStack.matches(inventory.getStackInSlot(i),stack),
                    "actual returned earned/supplied stack admission failed L"+line+" slot="+i);
            }
            if(!press){
                var key=ResourceLocation.parse("gt6modern:"+fluid);var nativeFluid=BuiltInRegistries.FLUID.get(key);
                require(BuiltInRegistries.FLUID.getKey(nativeFluid).equals(key)
                    &&tank.fill(new FluidStack(nativeFluid,73),IFluidHandler.FluidAction.EXECUTE)==73,
                    "actual lawful typed fluid admission failed L"+line);
            }
            start[0]=host.observedServerTicks();lastTick[0]=start[0];
        }).thenWaitUntil(()->{
            if(!output.getStackInSlot(0).isEmpty())return;
            var state=runtime.state();long now=host.observedServerTicks();
            require(state.phase()==ProcessingPhase.PROCESSING&&state.selectedRecipeId().orElseThrow().equals(selected[0].id()),
                "waiting for actual selected source L"+line);
            require(state.progressTicks()>=lastProgress[0]&&state.progressTicks()-lastProgress[0]<=now-lastTick[0],
                "progress exceeded actual server ticks");
            lastProgress[0]=state.progressTicks();lastTick[0]=now;
            if(press&&packets[0]<duration&&runtime.energyBuffer().storedUnits()<16){
                var port=helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,host.getBlockPos(),Direction.UP);
                require(port!=null&&port.energyType().equals(StarterEnergyTypes.KINETIC_PUSH),"actual Press rated KU port absent");
                long before=runtime.energyBuffer().storedUnits();
                var receipt=port.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH,16,1),false);
                require(receipt.acceptedPackets()==1&&!receipt.overcharged()&&runtime.energyBuffer().storedUnits()-before==16,
                    "actual KU debit mismatch L"+line);
                packets[0]++;paid[0]+=16;
            }
            require(false,"waiting for actual natural payable source output L"+line);
        }).thenExecute(()->{
            var expected=tech(result,1);
            require(ItemStack.matches(output.getStackInSlot(0),expected)&&runtime.state().phase()==ProcessingPhase.IDLE
                &&host.observedServerTicks()-start[0]>=duration,"actual source output/time mismatch L"+line);
            for(int i=0;i<inventory.getSlots();i++)require(inventory.getStackInSlot(i).isEmpty(),"unpaid actual item input");
            for(int i=1;i<output.getSlots();i++)require(output.getStackInSlot(i).isEmpty(),"unexpected byproduct");
            require(paid[0]==(press?16L*duration:0)&&packets[0]==(press?duration:0)
                &&runtime.energyBuffer().storedUnits()==0,"stage energy conservation failed L"+line);
            int retained=0;
            for(int i=0;i<tank.getTanks();i++){
                var stack=tank.getFluidInTank(i);
                if(stack.isEmpty())continue;
                require(!press&&BuiltInRegistries.FLUID.getKey(stack.getFluid()).equals(ResourceLocation.parse("gt6modern:"+fluid)),
                    "typed fluid residue drift");
                retained+=stack.getAmount();
            }
            require(retained==(press?0:1),"expected exact 72mB debit L"+line);
            var actual=output.extractItem(0,64,false);
            require(ItemStack.matches(actual,expected)&&output.extractItem(0,64,false).isEmpty(),"actual output not paid once");
            totalPaid[0]+=paid[0];outputConsumer.accept(actual);
            System.out.println(MARKER+"_STAGE line="+line+" result="+result+" naturalTicks="+(host.observedServerTicks()-start[0])
                +" actualTake="+actual.getCount()+" repeatedTake=0 paid="+paid[0]+" packets="+packets[0]
                +" retainedKU="+runtime.energyBuffer().storedUnits()+" fluid="+fluid+" consumed="+(press?0:72)+" residual="+retained);
        }).thenIdle(3).thenExecute(()->{
            require(runtime.state().phase()==ProcessingPhase.IDLE,"stage restarted without input");
            for(int i=0;i<output.getSlots();i++)require(output.getStackInSlot(i).isEmpty(),"stage output duplicated");
        });
    }

    private static MachineBlockEntity place(GameTestHelper helper,ServerPlayer actor,BlockPos local,int id) {
        var level=helper.getLevel();
        var pos=helper.absolutePos(local);
        var key=ResourceLocation.parse("gt6modern:machine/basic_processing/"+id);
        var block=BuiltInRegistries.BLOCK.get(key);
        require(block!=Blocks.AIR && BuiltInRegistries.BLOCK.getKey(block).equals(key),"actual registered host missing");
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2,0,0));actor.setYRot(0);actor.setXRot(0);
        var stack=new ItemStack(block);
        actor.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
        require(!actor.getAbilities().instabuild && stack.getItem() instanceof BlockItem item
            && item.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,stack,hit)).consumesAction()
            && stack.isEmpty() && actor.getMainHandItem().isEmpty() && level.getBlockState(pos).is(block)
            && level.getBlockEntity(pos) instanceof MachineBlockEntity,"actual supplied host placement failed");
        var host=(MachineBlockEntity)level.getBlockEntity(pos);
        require(host.entry().legacyId()==id && host.basicProcessing()!=null,"actual supplied host identity mismatch");
        return host;
    }

    private static ItemStack form(GameTestHelper helper,String material,String variant) {
        var recipe=CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(material),variant,1).orElseThrow();
        return new ItemStackRecipeAdapter().toMinecraftOutput(recipe,helper.getLevel().registryAccess());
    }
    private static ItemStack tech(int id,int count) {
        var key=ResourceLocation.parse("gt6modern:standalone_multi_item_technological_"+id);
        var item=BuiltInRegistries.ITEM.get(key);
        require(item!=Items.AIR && BuiltInRegistries.ITEM.getKey(item).equals(key),"physical component missing "+key);
        return new ItemStack(item,count);
    }
    private static void require(boolean condition,String message) {
        if(!condition)throw new GameTestAssertException(message);
    }
}
