// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Actual source Mixer runtime diagnostic: registered hosts, legitimate inputs and external power are fixtures. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02MixerPaidRuntimeDiagnosticGameTests {
    private static final RecipeId RECIPE = RecipeId.gt6Modern("f04/vanilla_fixed/source_0889/mixer");
    private record Source(int id,EnergyTypeId energy,int efficiency) {}

    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=150)
    public void bronzeMixerPaysActualSourceEnderEyeDust(GameTestHelper helper) {
        verify(helper,new Source(20181,StarterEnergyTypes.KINETIC_ROTATION,10000));
    }

    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=200)
    public void electricMixerPaysActualSourceEnderEyeDustWithEfficiency(GameTestHelper helper) {
        verify(helper,new Source(20351,StarterEnergyTypes.ELECTRICITY,5000));
    }

    private static void verify(GameTestHelper helper,Source source) {
        var level=helper.getLevel();
        var relative=new BlockPos(3,1,3);
        var pos=helper.absolutePos(relative);
        var key=ResourceLocation.parse("gt6modern:machine/basic_processing/"+source.id());
        var state=Gt6Blocks.machineBlocks().get(key).get().defaultBlockState()
            .setValue(HorizontalDirectionalBlock.FACING,Direction.NORTH);
        level.setBlockAndUpdate(pos,state);
        var player=B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.getAbilities().instabuild=false;
        verifyPlaced(helper,source,32,4,player,relative);
    }

    public static void verifyPlacedMechanicalMixer(GameTestHelper helper,int id,int nominal,int parallel,
            ServerPlayer player,BlockPos relative) {
        verifyPlaced(helper,new Source(id,StarterEnergyTypes.KINETIC_ROTATION,10000),nominal,parallel,player,relative);
    }

    private static void verifyPlaced(GameTestHelper helper,Source source,int nominal,int parallel,
            ServerPlayer player,BlockPos relative) {
        var level=helper.getLevel();var pos=helper.absolutePos(relative);
        var host=MachineBlockEntities.machine(helper,relative);
        var runtime=host.basicProcessing();
        require(host.entry().legacyId()==source.id()&&runtime!=null&&!player.getAbilities().instabuild,
            "registered source Mixer runtime missing "+source.id());
        var pearl=MaterialFormStacks.create(MaterialId.gt6Modern("ender_pearl"),"dust",1);
        var blaze=new ItemStack(Items.BLAZE_POWDER);
        var output=MaterialFormStacks.create(MaterialId.gt6Modern("ender_eye"),"dust",1);
        var invalid=new ItemStack(Items.BLAZE_ROD);
        var adapter=new ItemStackRecipeAdapter();
        var reg=level.registryAccess();
        var recipe=UniversalProcessingRecipeManager.instance().index(reg)
            .findMachineDriven(RecipeMapId.gt6Modern("mixer"),0,
                List.of(adapter.toRecipeInput(pearl,reg).orElseThrow(),adapter.toRecipeInput(blaze,reg).orElseThrow()),
                List.of(),nominal*2L).orElseThrow(()->new GameTestAssertException("actual source L889 recipe missing")).recipe();
        require(recipe.id().equals(RECIPE)&&recipe.durationTicks()==16&&recipe.energy().unitsPerTick()==16
            &&recipe.itemInputs().size()==2&&recipe.itemOutputs().size()==1
            &&recipe.outputChances().equals(List.of(10000))&&ItemStack.matches(output,adapter.toMinecraftOutput(recipe.itemOutputs().getFirst(),reg)),
            "actual loaded source L889 contract changed");
        // Current D130 raw plan scales one recipe's work by 10000/efficiency.
        // For 32-tier the source rate also equals the input minimum; higher-tier
        // witnesses do not claim the legacy implicit overclock behavior.
        long raw=Math.multiplyExact(recipe.durationTicks(),recipe.energy().unitsPerTick());
        long expectedWork=Math.floorDiv(Math.addExact(Math.multiplyExact(raw,10000L),source.efficiency()-1),source.efficiency());
        long expectedDuration=expectedWork/recipe.energy().unitsPerTick();
        require(expectedWork%recipe.energy().unitsPerTick()==0,"source exact efficiency fixture");
        var config=runtime.config();
        require(config.recipeMapId().equals(RecipeMapId.gt6Modern("mixer"))&&config.acceptedEnergyType().equals(source.energy())
            &&config.minimumInputUnits()==nominal/2&&config.recommendedInputUnits()==nominal&&config.maximumInputUnits()==nominal*2
            &&config.efficiencyBasisPoints()==source.efficiency()&&config.parallelLimit()==parallel&&config.parallelDuration(),
            "source Mixer hardware contract changed "+source.id());

        var port=level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,Direction.DOWN);
        require(port!=null&&port.energyType().equals(source.energy()),"actual bottom source energy port missing");
        for(var side:Direction.values())if(side!=Direction.DOWN)
            require(level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side)==null,"wrong energy face "+side);
        var wrongEnergy=source.energy().equals(StarterEnergyTypes.ELECTRICITY)
            ? StarterEnergyTypes.KINETIC_ROTATION : StarterEnergyTypes.ELECTRICITY;
        require(port.receive(new EnergyPacket(wrongEnergy,nominal,1),false).acceptedPackets()==0
            &&port.receive(new EnergyPacket(source.energy(),1,1),false).acceptedPackets()==0
            &&runtime.energyBuffer().storedUnits()==0,"wrong family/undersized actual packet debited");

        BasicProcessingMenu[] menu={null};
        boolean[] invalidAdmitted={false};
        long[] paid={0},startTicks={0},lastProgress={0},lastTick={0};
        helper.startSequence().thenIdle(7).thenExecute(()->{
            player.setPos(pos.getCenter().add(2,0,0));
            player.gameMode.useItemOn(player,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,
                new BlockHitResult(pos.getCenter().add(0,.5,0),Direction.UP,pos,false));
            require(player.containerMenu instanceof BasicProcessingMenu,"actual survival Mixer menu did not open");
            menu[0]=(BasicProcessingMenu)player.containerMenu;
            put(menu[0],player,0,pearl);
        }).thenIdle(4).thenExecute(()->{
            requireIdleUnpaid(runtime.state().phase(),runtime.energyBuffer().storedUnits(),menu[0],pearl);
            menu[0].setCarried(invalid.copy());
            menu[0].clicked(1,0,ClickType.PICKUP,player);
            invalidAdmitted[0]=ItemStack.matches(menu[0].getSlot(1).getItem(),invalid);
            if(invalidAdmitted[0])require(menu[0].getCarried().isEmpty(),"invalid fixture retained a duplicate");
            else require(ItemStack.matches(menu[0].getCarried(),invalid)&&menu[0].getSlot(1).getItem().isEmpty(),"invalid input mutation");
            menu[0].setCarried(ItemStack.EMPTY);
        }).thenIdle(4).thenExecute(()->{
            requireIdleUnpaid(runtime.state().phase(),runtime.energyBuffer().storedUnits(),menu[0],pearl);
            if(invalidAdmitted[0]){
                require(ItemStack.matches(menu[0].getSlot(1).getItem(),invalid),"wrong source component consumed");
                menu[0].clicked(1,0,ClickType.PICKUP,player);
                require(ItemStack.matches(menu[0].getCarried(),invalid)&&menu[0].getSlot(1).getItem().isEmpty(),"wrong component return");
                menu[0].setCarried(ItemStack.EMPTY);
            }else require(menu[0].getSlot(1).getItem().isEmpty(),"unexpected wrong input appeared");
            System.out.println("B02_MIXER_NEGATIVE id="+source.id()+" missingInputNoDebit=true wrongInputAdmitted="
                +invalidAdmitted[0]+" wrongPairNoDebit=true wrongFacePort=false wrongFamilyPackets=0 undersizedPackets=0");
            put(menu[0],player,1,blaze);
        }).thenWaitUntil(()->{
            var plan=runtime.state();
            require(plan.phase()==ProcessingPhase.PROCESSING,"waiting actual source Mixer plan");
            require(plan.selectedRecipeId().orElseThrow().equals(RECIPE)&&plan.batchCount()==1
                &&plan.durationTicks()==expectedDuration&&plan.energyUnitsPerTick()==recipe.energy().unitsPerTick()
                &&plan.progressTicks()==0&&runtime.energyBuffer().storedUnits()==0,"wrong unpaid source plan "+plan);
            require(outputsEmpty(menu[0]),"unpaid source Mixer produced output");
            startTicks[0]=host.observedServerTicks();lastTick[0]=startTicks[0];
            System.out.println("B02_MIXER_PLAN id="+source.id()+" selected="+plan.selectedRecipeId().orElseThrow()
                +" duration="+plan.durationTicks()+" rate="+plan.energyUnitsPerTick()+" efficiency="+source.efficiency()
                +" expectedSourceWork="+expectedWork+" batch="+plan.batchCount());
        }).thenWaitUntil(()->{
            var active=runtime.state();
            if(ItemStack.matches(menu[0].getSlot(12).getItem(),output))return;
            long now=host.observedServerTicks();
            require(active.phase()==ProcessingPhase.PROCESSING&&active.progressTicks()>=lastProgress[0]
                &&active.progressTicks()-lastProgress[0]<=now-lastTick[0],"source progression exceeded natural host ticks");
            lastProgress[0]=active.progressTicks();lastTick[0]=now;
            if(paid[0]<expectedWork&&runtime.energyBuffer().storedUnits()<recipe.energy().unitsPerTick()){
                var accepted=port.receive(new EnergyPacket(source.energy(),nominal,1),false);
                require(accepted.acceptedPackets()==1&&!accepted.overcharged(),"legitimate actual source packet rejected");
                paid[0]+=nominal;
            }
            require(false,"waiting actual source Mixer output");
        }).thenExecute(()->{
            long retained=runtime.energyBuffer().storedUnits();
            long elapsed=host.observedServerTicks()-startTicks[0];
            require(elapsed>=expectedDuration&&runtime.state().phase()==ProcessingPhase.IDLE
                &&paid[0]-retained==expectedWork,"actual source work/time not conserved");
            for(int i=0;i<12;i++)require(menu[0].getSlot(i).getItem().isEmpty(),"unpaid input remained "+i);
            for(int i=13;i<24;i++)require(menu[0].getSlot(i).getItem().isEmpty(),"unexpected output "+i);
            menu[0].clicked(12,0,ClickType.PICKUP,player);
            require(ItemStack.matches(menu[0].getCarried(),output)&&menu[0].getSlot(12).getItem().isEmpty(),"wrong actual paid output");
            var obtained=menu[0].getCarried().copy();menu[0].setCarried(ItemStack.EMPTY);
            menu[0].clicked(12,0,ClickType.PICKUP,player);
            require(menu[0].getCarried().isEmpty()&&outputsEmpty(menu[0])&&player.getInventory().add(obtained),"duplicate/lost source output");
            System.out.println("B02_MIXER_PAID id="+source.id()+" actualSource="+RECIPE+" naturalTicks="+elapsed
                +" sourceDuration="+expectedDuration+" energyFamily="+source.energy()+" paid="+paid[0]+" retained="+retained
                +" used="+(paid[0]-retained)+" consumedPearlDust=1 consumedBlazePowder=1 actualEnderEyeDust=1 duplicate=0 PASS");
            player.closeContainer();
        }).thenSucceed();
    }

    private static void put(BasicProcessingMenu menu,net.minecraft.server.level.ServerPlayer player,int slot,ItemStack input) {
        menu.setCarried(input.copy());
        menu.clicked(slot,0,ClickType.PICKUP,player);
        require(menu.getCarried().isEmpty()&&ItemStack.matches(menu.getSlot(slot).getItem(),input),"actual source input rejected "+slot);
    }
    private static void requireIdleUnpaid(ProcessingPhase phase,long stored,BasicProcessingMenu menu,ItemStack pearl) {
        require(phase==ProcessingPhase.IDLE&&stored==0&&ItemStack.matches(menu.getSlot(0).getItem(),pearl)
            &&outputsEmpty(menu),"missing/wrong pair paid or produced output");
    }
    private static boolean outputsEmpty(BasicProcessingMenu menu) {
        for(int i=12;i<24;i++)if(!menu.getSlot(i).getItem().isEmpty())return false;
        return true;
    }
    private static void require(boolean condition,String message){if(!condition)throw new GameTestAssertException(message);}
}
