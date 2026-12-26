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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Real supplied and spent hosts; source runtime evidence only, not workbench acquisition. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02LoomLaminatorPaidRuntimeDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void bronzeLoomPaysActualSourceWhiteWool(GameTestHelper helper) {
        supplied(helper,20211,true);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void steelLaminatorPaysActualSourceStickyPiston(GameTestHelper helper) {
        supplied(helper,20391,false);
    }

    private static void supplied(GameTestHelper helper,int id,boolean loom) {
        var actor=player(helper);var level=helper.getLevel();
        var pos=helper.absolutePos(new BlockPos(3,1,3));
        var key=ResourceLocation.parse("gt6modern:machine/basic_processing/"+id);
        var block=Gt6Blocks.machineBlocks().get(key).get();
        var stack=new ItemStack(block);
        level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2,0,0));
        actor.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
        require(stack.getItem() instanceof BlockItem item
            &&item.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,stack,hit)).consumesAction()
            &&actor.getMainHandItem().isEmpty()&&level.getBlockState(pos).is(block),"supplied host placement did not spend item "+id);
        System.out.println("B02_LOOM_LAM_SUPPLIED id="+id+" actualPlacementSpent=true");
        verifyPlaced(helper,id,32,loom,actor,pos);
    }

    static void verifyPlaced(GameTestHelper helper,int id,int nominal,boolean loom,ServerPlayer actor,BlockPos pos) {
        var level=helper.getLevel();
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity,"source host absent "+id);
        var host=(MachineBlockEntity)level.getBlockEntity(pos);
        var runtime=host.basicProcessing();
        require(host.entry().legacyId()==id&&runtime!=null&&!actor.getAbilities().instabuild,"source runtime identity missing "+id);
        var map=RecipeMapId.gt6Modern(loom?"loom":"laminator");
        EnergyTypeId energy=loom?StarterEnergyTypes.KINETIC_ROTATION:StarterEnergyTypes.HEAT;
        var catalogEnergy=loom?energy:StarterEnergyTypes.KINETIC_PUSH;
        var recipeId=RecipeId.gt6Modern(loom?"f04/vanilla_fixed/source_0744/loom":"f04/other/early_residual/source_0190/resin_piston");
        var resin=BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_multi_item_food_12050"));
        var inputs=loom?List.of(new ItemStack(Items.STRING,4)):List.of(new ItemStack(resin),new ItemStack(Items.PISTON));
        var output=new ItemStack(loom?Items.WHITE_WOOL:Items.STICKY_PISTON);
        var wrong=new ItemStack(Items.COBBLESTONE);
        var adapter=new ItemStackRecipeAdapter();var registry=level.registryAccess();
        var index=UniversalProcessingRecipeManager.instance().index(registry);
        var recipe=index.findMachineDriven(map,0,inputs.stream().map(s->adapter.toRecipeInput(s,registry).orElseThrow()).toList(),
            List.of(),nominal*2L).orElseThrow(()->new GameTestAssertException("live source recipe missing "+recipeId)).recipe();
        require(recipe.id().equals(recipeId)&&recipe.durationTicks()==16&&recipe.energy().unitsPerTick()==16
            &&recipe.energy().energyType().equals(catalogEnergy)&&recipe.itemInputs().size()==inputs.size()
            &&recipe.itemOutputs().size()==1&&recipe.outputChances().equals(List.of(10000))
            &&recipe.fluidInputs().isEmpty()&&recipe.fluidOutputs().isEmpty()
            &&ItemStack.matches(output,adapter.toMinecraftOutput(recipe.itemOutputs().getFirst(),registry)),
            "live source recipe contract changed "+recipe.id());
        require(index.findMachineDriven(map,0,List.of(adapter.toRecipeInput(wrong,registry).orElseThrow()),
            List.of(),nominal*2L).isEmpty(),"wrong input has legitimate recipe");
        var config=runtime.config();
        require(config.recipeMapId().equals(map)&&runtime.recipeSelector()==0&&config.acceptedEnergyType().equals(energy)
            &&config.minimumInputUnits()==nominal/2&&config.recommendedInputUnits()==nominal
            &&config.maximumInputUnits()==nominal*2L&&config.efficiencyBasisPoints()==10000,"source host configuration changed "+id);
        var facing=level.getBlockState(pos).getValue(HorizontalDirectionalBlock.FACING);
        var inputSide=loom?facing.getClockWise():Direction.DOWN;
        var alternate=facing.getCounterClockWise();
        var port=level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,inputSide);
        require(port!=null&&port.energyType().equals(energy),"expected energy face missing "+inputSide);
        for(var side:Direction.values()){
            if(side==inputSide)continue;
            var other=level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side);
            if(loom&&side==alternate){
                require(other!=null&&other.energyType().equals(energy)
                    &&other.receive(new EnergyPacket(energy,nominal,1),true).acceptedPackets()==1
                    &&runtime.energyBuffer().storedUnits()==0,"alternate legal RU face simulation changed");
            }else require(other==null,"wrong energy face "+side);
        }
        require(port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,nominal,1),false).acceptedPackets()==0
            &&runtime.energyBuffer().storedUnits()==0,"wrong family EU debited");
        require(port.receive(new EnergyPacket(loom?StarterEnergyTypes.KINETIC_PUSH:StarterEnergyTypes.KINETIC_ROTATION,nominal,1),false).acceptedPackets()==0
            &&runtime.energyBuffer().storedUnits()==0,"wrong mechanical family debited");
        if(loom)require(port.receive(new EnergyPacket(energy,1,1),false).acceptedPackets()==0
            &&runtime.energyBuffer().storedUnits()==0,"undersized RU debited");
        else require(port.receive(new EnergyPacket(energy,15,1),true).acceptedPackets()==1
            &&runtime.energyBuffer().storedUnits()==0,"source size-irrelevant HU simulation failed");

        BasicProcessingMenu[] menu={null};boolean[] wrongAdmitted={false};
        long[] paid={0},start={0},lastTick={0},lastProgress={0};
        helper.startSequence().thenIdle(7).thenExecute(()->{
            actor.setPos(pos.getCenter().add(2,0,0));
            actor.gameMode.useItemOn(actor,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,
                new BlockHitResult(pos.getCenter().add(0,.5,0),Direction.UP,pos,false));
            require(actor.containerMenu instanceof BasicProcessingMenu,"actual survival source menu absent");
            menu[0]=(BasicProcessingMenu)actor.containerMenu;
            require(runtime.state().phase()==ProcessingPhase.IDLE&&runtime.energyBuffer().storedUnits()==0&&outputsEmpty(menu[0]),
                "empty input generated output");
            menu[0].setCarried(wrong.copy());menu[0].clicked(0,0,ClickType.PICKUP,actor);
            wrongAdmitted[0]=ItemStack.matches(menu[0].getSlot(0).getItem(),wrong);
            if(wrongAdmitted[0])require(menu[0].getCarried().isEmpty(),"invalid input duplicated");
            else require(ItemStack.matches(menu[0].getCarried(),wrong)&&menu[0].getSlot(0).getItem().isEmpty(),"invalid input mutated");
            if(!wrongAdmitted[0])menu[0].setCarried(ItemStack.EMPTY);
        }).thenIdle(5).thenExecute(()->{
            require(runtime.state().phase()==ProcessingPhase.IDLE&&runtime.energyBuffer().storedUnits()==0&&outputsEmpty(menu[0]),
                "wrong input generated output or paid");
            if(wrongAdmitted[0]){
                require(ItemStack.matches(menu[0].getSlot(0).getItem(),wrong),"wrong ingredient consumed");
                menu[0].clicked(0,0,ClickType.PICKUP,actor);
                require(ItemStack.matches(menu[0].getCarried(),wrong)&&menu[0].getSlot(0).getItem().isEmpty(),"wrong ingredient return");
                menu[0].setCarried(ItemStack.EMPTY);
            }
            System.out.println("B02_LOOM_LAM_NEGATIVE id="+id+" wrongInputNoDebit=true wrongInputAdmitted="+wrongAdmitted[0]
                +" wrongFaces=0 wrongFamilies=0 energySimulationDebit=0");
            for(int i=0;i<inputs.size();i++){
                var input=inputs.get(i);menu[0].setCarried(input.copy());menu[0].clicked(i,0,ClickType.PICKUP,actor);
                require(menu[0].getCarried().isEmpty()&&ItemStack.matches(menu[0].getSlot(i).getItem(),input),"actual source input rejected "+i);
            }
        }).thenWaitUntil(()->{
            var plan=runtime.state();
            require(plan.phase()==ProcessingPhase.PROCESSING,"waiting actual source plan");
            require(plan.selectedRecipeId().orElseThrow().equals(recipeId)&&plan.batchCount()==1&&plan.durationTicks()==16
                &&plan.energyUnitsPerTick()==16&&plan.progressTicks()==0&&runtime.energyBuffer().storedUnits()==0&&outputsEmpty(menu[0]),
                "unpaid source plan changed "+plan);
            start[0]=host.observedServerTicks();lastTick[0]=start[0];
            System.out.println("B02_LOOM_LAM_PLAN id="+id+" selected="+recipeId+" selector="+runtime.recipeSelector()
                +" catalogueFamily="+catalogEnergy+" hostFamily="+energy+" inputSide="+inputSide+" duration=16 rate=16");
        }).thenWaitUntil(()->{
            if(ItemStack.matches(menu[0].getSlot(12).getItem(),output))return;
            var active=runtime.state();long now=host.observedServerTicks();
            require(active.phase()==ProcessingPhase.PROCESSING&&active.progressTicks()>=lastProgress[0]
                &&active.progressTicks()-lastProgress[0]<=now-lastTick[0],"source progression exceeded natural ticks");
            lastProgress[0]=active.progressTicks();lastTick[0]=now;
            if(paid[0]<256&&runtime.energyBuffer().storedUnits()<16){
                int count=loom?1:16;int size=loom?nominal:1;
                long before=runtime.energyBuffer().storedUnits();
                var result=port.receive(new EnergyPacket(energy,size,count),false);
                long debit=runtime.energyBuffer().storedUnits()-before;
                require(result.acceptedPackets()==count&&!result.overcharged()&&debit==(long)size*count,"actual source energy rejected");
                paid[0]+=debit;
            }
            require(false,"waiting natural paid source output");
        }).thenExecute(()->{
            long retained=runtime.energyBuffer().storedUnits(),elapsed=host.observedServerTicks()-start[0];
            long expectedPaid=loom?((256L+nominal-1)/nominal)*nominal:256;
            require(runtime.state().phase()==ProcessingPhase.IDLE&&elapsed>=16&&paid[0]==expectedPaid&&paid[0]-retained==256,
                "natural work/time not conserved");
            for(int i=0;i<12;i++)require(menu[0].getSlot(i).getItem().isEmpty(),"unpaid ingredient remained "+i);
            for(int i=13;i<24;i++)require(menu[0].getSlot(i).getItem().isEmpty(),"extra output "+i);
            menu[0].clicked(12,0,ClickType.PICKUP,actor);
            require(ItemStack.matches(menu[0].getCarried(),output)&&menu[0].getSlot(12).getItem().isEmpty(),"wrong actual output");
            var obtained=menu[0].getCarried().copy();menu[0].setCarried(ItemStack.EMPTY);
            menu[0].clicked(12,0,ClickType.PICKUP,actor);
            require(menu[0].getCarried().isEmpty()&&outputsEmpty(menu[0])&&actor.getInventory().add(obtained),"duplicate or lost payout");
            System.out.println("B02_LOOM_LAM_PAID id="+id+" recipe="+recipeId+" actualElapsed="+elapsed
                +" family="+energy+" paid="+paid[0]+" retained="+retained+" used="+(paid[0]-retained)
                +" consumed="+(loom?"string4":"resin1,piston1")+" output="+(loom?"white_wool1":"sticky_piston1")+" duplicate=0 PASS");
        }).thenIdle(5).thenExecute(()->{
            require(runtime.state().phase()==ProcessingPhase.IDLE&&outputsEmpty(menu[0]),"source output repeated");
            actor.closeContainer();
        }).thenSucceed();
    }

    private static boolean outputsEmpty(BasicProcessingMenu menu) {
        for(int i=12;i<24;i++)if(!menu.getSlot(i).getItem().isEmpty())return false;
        return true;
    }
}
