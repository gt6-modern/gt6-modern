// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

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
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.BasicProcessingMenu;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Real processing on registered fixtures; no survival acquisition claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02PressMvCannerWelderRuntimeDiagnosticGameTests {
    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=1200)
    public void registeredSteelPressPaysActualSubstrate(GameTestHelper helper) {
        probe(helper,20232,"press",List.of(form("plastic","plate",1),form("quartzite","dust",1)),
            List.of(),item("standalone_multi_item_technological_30000"),StarterEnergyTypes.KINETIC_PUSH,false);
    }

    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=1200)
    public void registeredMvCannerPaysActualHeliumNeonLaser(GameTestHelper helper) {
        probe(helper,20162,"canner",List.of(item("standalone_multi_item_technological_11000")),
            List.of(B02AdvancedManufacturingGameTests.fluid("heliumneon",1000)),
            item("standalone_multi_item_technological_11006"),StarterEnergyTypes.ELECTRICITY,true);
    }

    @GameTest(template=B02ToolManufacturingGameTests.TEMPLATE,timeoutTicks=1600)
    public void registeredT2WelderPaysActualBronzeCasing(GameTestHelper helper) {
        probe(helper,20332,"welder",List.of(form("bronze","plate",6),form("bronze","stick_long",2)),
            List.of(),form("bronze","casing_machine",1),StarterEnergyTypes.LIGHT,false);
    }

    private static void probe(GameTestHelper helper,int id,String map,List<ItemStack> inputs,List<FluidVolume> fluids,
            ItemStack expected,EnergyTypeId type,boolean backside) {
        var level=helper.getLevel();var reg=level.registryAccess();
        var pos=helper.absolutePos(new BlockPos(3,1,3));
        var block=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/basic_processing/"+id)).get();
        // Registered fixture, not a paid acquisition. Never use a lower-tier host to satisfy this test.
        level.setBlockAndUpdate(pos,block.defaultBlockState());
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity,"missing registered host "+id);
        var host=(MachineBlockEntity)level.getBlockEntity(pos);
        var player=B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var adapter=new ItemStackRecipeAdapter();
        var matched=UniversalProcessingRecipeManager.instance().index(reg).findMachineDriven(
            RecipeMapId.gt6Modern(map),0,inputs.stream().map(s->adapter.toRecipeInput(s,reg).orElseThrow()).toList(),
            fluids,256).orElseThrow(()->new GameTestAssertException("actual source recipe missing "+id+" "+map)).recipe();
        long duration=matched.durationTicks(),rate=matched.energy().unitsPerTick(),total=Math.multiplyExact(duration,rate);
        require(duration>0&&rate>0&&ItemStack.matches(expected,adapter.toMinecraftOutput(matched.itemOutputs().getFirst(),reg)),
            "actual recipe output or energy mismatch "+id);
        helper.startSequence().thenWaitUntil(()->require(host.observedServerTicks()>0,"waiting for real host binding"))
            .thenExecute(()->start(helper,host,player,id,inputs,fluids,expected,type,backside,matched.id(),duration,rate,total));
    }

    private static void start(GameTestHelper helper,MachineBlockEntity host,ServerPlayer player,int id,
            List<ItemStack> inputs,List<FluidVolume> fluids,ItemStack expected,EnergyTypeId type,boolean backside,
            org.gt6modern.core.recipe.RecipeId recipe,long duration,long rate,long total) {
        var level=helper.getLevel();var pos=host.getBlockPos();var runtime=host.basicProcessing();
        require(runtime!=null&&runtime.config().minimumInputUnits()==64&&runtime.config().recommendedInputUnits()==128
            &&runtime.config().maximumInputUnits()==256,"wrong actual source tier "+id);
        var side=backside?host.facing().getOpposite():Direction.UP;
        var port=level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side);
        require(port!=null&&port.energyType().equals(type)
            &&level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side.getOpposite())==null,
            "incorrect real energy capability side "+id);
        player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        player.setPos(pos.getCenter().add(2,0,0));
        player.gameMode.useItemOn(player,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(0,.5,0),Direction.UP,pos,false));
        require(player.containerMenu instanceof BasicProcessingMenu,"real machine menu not open "+id);
        var menu=(BasicProcessingMenu)player.containerMenu;
        for(int slot=0;slot<inputs.size();slot++) {
            var input=inputs.get(slot);
            menu.setCarried(input.copy());menu.clicked(slot,0,ClickType.PICKUP,player);
            require(menu.getCarried().isEmpty()&&ItemStack.matches(input,menu.getSlot(slot).getItem()),
                "source material input refused "+id+" "+slot);
        }
        for(var volume:fluids) {
            var tank=level.getCapability(Capabilities.FluidHandler.BLOCK,pos,Direction.UP);
            var supplied=new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse(volume.fluidId().toString())),
                Math.toIntExact(volume.amountMb()+1));
            require(tank!=null&&tank.fill(supplied,FluidAction.EXECUTE)==volume.amountMb()+1,
                "real source fluid inlet refused "+id);
        }
        boolean irrelevant=runtime.energyBuffer().family().sizeIrrelevant();
        long packetSize=irrelevant?1:128,packetCount=irrelevant?128:1;
        long[] paid={0};
        helper.startSequence().thenWaitUntil(()->{
            var state=runtime.state();
            require(state.phase()==ProcessingPhase.PROCESSING,"no actual recipe plan "+id);
            require(state.batchCount()==1&&state.durationTicks()==duration&&state.energyUnitsPerTick()==rate
                &&state.selectedRecipeId().orElseThrow().equals(recipe),"wrong actual source plan "+state);
        }).thenWaitUntil(()->{
            if(ItemStack.matches(expected,menu.getSlot(12).getItem()))return;
            if(paid[0]<total&&runtime.energyBuffer().storedUnits()<rate) {
                var receipt=port.receive(new EnergyPacket(type,packetSize,packetCount),false);
                require(receipt.acceptedPackets()>0&&!receipt.overcharged(),"legal source packet rejected "+id);
                paid[0]+=receipt.acceptedPackets()*packetSize;
            }
            require(false,"waiting for actual registered fixture output "+id);
        }).thenExecute(()->{
            require(runtime.state().phase()==ProcessingPhase.IDLE,"actual processing did not settle");
            for(int slot=0;slot<inputs.size();slot++)require(menu.getSlot(slot).getItem().isEmpty(),"unpaid material "+id);
            require(paid[0]-runtime.energyBuffer().storedUnits()==total,"actual paid energy changed "+id);
            if(!fluids.isEmpty()) {
                var tank=runtime.fluids().inputView();int remaining=0;
                for(int i=0;i<tank.getTanks();i++)remaining+=tank.getFluidInTank(i).getAmount();
                require(remaining==1,"real fluid debit incorrect "+id+" remain="+remaining);
            }
            menu.clicked(12,0,ClickType.PICKUP,player);
            var result=menu.getCarried().copy();
            require(ItemStack.matches(result,expected)&&menu.getSlot(12).getItem().isEmpty(),"wrong paid output "+id);
            menu.setCarried(ItemStack.EMPTY);
            menu.clicked(12,0,ClickType.PICKUP,player);require(menu.getCarried().isEmpty(),"repeat payout "+id);
            for(int slot=13;slot<24;slot++)require(menu.getSlot(slot).getItem().isEmpty(),"unplanned secondary output "+id);
            System.out.println("B02_TIER2_RUNTIME_DIAG id="+id+" placement=REGISTERED_FIXTURE recipe="+recipe
                +" side="+side+" ticks="+duration+" rate="+rate+" paid="+paid[0]+" used="+total
                +" packetSize="+packetSize+" packetCount="+packetCount+" fluidDebit="+(fluids.isEmpty()?0:fluids.getFirst().amountMb())
                +" output="+result+" result=PASS");
            player.closeContainer();
        }).thenSucceed();
    }

    private static ItemStack item(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:"+path)));
    }
    private static ItemStack form(String material,String form,int count) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material),form,count);
    }
    private static void require(boolean condition,String message) {
        if(!condition)throw new GameTestAssertException(message);
    }
}
