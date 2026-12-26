// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.form;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.player;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.require;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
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
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Two supplied, spent-on-placement machines: actual source runtime, not acquisition. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02PolarizerMagneticSeparatorPaidRuntimeDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final EnergyTypeId MU=EnergyTypeId.gt6Modern("mu");
    private static final String MARKER="B02_MU_RUNTIME";
    private static final RecipeId POLARIZER=RecipeId.gt6Modern("forming/handlers_714/iron/plate");
    private static final RecipeId SEPARATOR=RecipeId.gt6Modern("b02/magnetic_separator/source_0051/sluice_sand_tiny");
    private record Fixture(MachineBlockEntity host,ServerPlayer actor,BlockPos pos,Gt6EnergyHandler port) {}

    @GameTest(template=TEMPLATE,timeoutTicks=360)
    public void lvPolarizerPaysActualSourceMagneticIronPlate(GameTestHelper helper){
        verify(helper,20221,true);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=240)
    public void lvMagneticSeparatorResolvesAndPaysActualSourceSluiceSand(GameTestHelper helper){
        verify(helper,20301,false);
    }

    private static void verify(GameTestHelper helper,int id,boolean polarizer){
        var actor=player(helper);var level=helper.getLevel();var pos=helper.absolutePos(new BlockPos(3,1,3));
        var key=ResourceLocation.parse("gt6modern:machine/basic_processing/"+id);
        var block=Gt6Blocks.machineBlocks().get(key).get();var stack=new ItemStack(block);
        level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2,0,0));actor.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
        require(stack.getItem() instanceof BlockItem item
            &&item.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,stack,hit)).consumesAction()
            &&actor.getMainHandItem().isEmpty()&&level.getBlockState(pos).is(block),"actual supplied host placement did not spend item "+id);
        verifyPlaced(helper,id,32,polarizer,actor,pos);
    }

    private static Fixture fixture(GameTestHelper helper,int id,int nominal,boolean polarizer,ServerPlayer actor,BlockPos pos){
        var level=helper.getLevel();
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity,"placed source host missing "+id);
        var host=(MachineBlockEntity)level.getBlockEntity(pos);var runtime=host.basicProcessing();
        require(host.entry().legacyId()==id&&runtime!=null&&!actor.getAbilities().instabuild,"source runtime identity missing "+id);
        var config=runtime.config();
        require(config.acceptedEnergyType().equals(MU)&&runtime.recipeSelector()==0&&config.minimumInputUnits()==nominal/2
            &&config.recommendedInputUnits()==nominal&&config.maximumInputUnits()==nominal*2L&&config.efficiencyBasisPoints()==10000,"source MU host config changed");
        var port=level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,Direction.UP);
        require(port!=null&&port.acceptsEnergyType(MU),"actual source top MU absent");
        for(var side:Direction.values()){
            if(side==Direction.UP)continue;
            var other=level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side);
            if(polarizer&&side==Direction.DOWN){
                require(other!=null&&other.acceptsEnergyType(MU)
                    &&other.receive(new EnergyPacket(MU,-nominal,1),true).acceptedPackets()==1,"actual source bottom MU simulation failed");
            }else require(other==null,"unexpected source MU face "+side);
        }
        require(port.receive(new EnergyPacket(MU,nominal,1),true).acceptedPackets()==1
            &&port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,nominal,1),false).acceptedPackets()==0
            &&port.receive(new EnergyPacket(MU,1,1),false).acceptedPackets()==0
            &&runtime.energyBuffer().storedUnits()==0&&runtime.energyBuffer().lastSign()==0,"wrong energy or simulation mutated input");
        System.out.println(MARKER+"_HOST id="+id+" actualPlacementSpent=true map="+config.recipeMapId()
            +" actualFamily="+config.acceptedEnergyType()+" selector="+runtime.recipeSelector()+" wrongSides=0 wrongEU=0 undersizedMU=0 simulationDebit=0");
        return new Fixture(host,actor,pos,port);
    }

    static void verifyPlaced(GameTestHelper helper,int id,int nominal,boolean polarizer,ServerPlayer sourceActor,BlockPos pos){
        var f=fixture(helper,id,nominal,polarizer,sourceActor,pos);var runtime=f.host().basicProcessing();var level=helper.getLevel();
        var reg=level.registryAccess();var adapter=new ItemStackRecipeAdapter();
        var input=polarizer?form("iron","plate"):form("sluice_sand","dust_tiny");
        var candidateOutputs=polarizer?List.of(form("iron_magnetic","plate")):
            List.of(form("stone","dust_tiny"),form("iron","dust_tiny").copyWithCount(2),form("neodymium","dust_tiny"),
                form("nickel","dust_tiny"),form("cobalt","dust_tiny"),form("manganese","dust_tiny"));
        var chances=polarizer?List.of(10000):List.of(9640,72,72,72,72,72);
        require(!input.isEmpty()&&candidateOutputs.stream().noneMatch(ItemStack::isEmpty),"actual registered source input/output form missing");
        var stack=adapter.toRecipeInput(input,reg).orElseThrow();
        var manager=UniversalProcessingRecipeManager.instance();var index=manager.index(reg);
        var map=runtime.config().recipeMapId();
        var expectedMap=RecipeMapId.gt6Modern(polarizer?"polarizer":"magnetic_separator");
        var actual=index.findMachineDriven(map,0,List.of(stack),List.of(),nominal*2L);
        var canonical=index.findMachineDriven(expectedMap,0,List.of(stack),List.of(),nominal*2L);
        System.out.println(MARKER+"_LOOKUP id="+id+" actualMap="+map+" actualMatched="+actual.map(m->m.recipe().id().toString()).orElse("NONE")
            +" canonicalMap="+expectedMap+" canonicalMatched="+canonical.map(m->m.recipe().id().toString()).orElse("NONE")
            +" actualContainsInput="+index.containsInput(map,stack)+" canonicalContainsInput="+index.containsInput(expectedMap,stack)
            +" publishedDirectActualMapCount="+manager.recipes().stream().filter(r->r.recipeMapId().equals(map)).count()
            +" publishedDirectCanonicalMapCount="+manager.recipes().stream().filter(r->r.recipeMapId().equals(expectedMap)).count());
        var wrong=new ItemStack(Items.COBBLESTONE);
        var wrongForm=polarizer?ItemStack.EMPTY:form("sluice_sand","dust_small");
        if(!polarizer)require(!wrongForm.isEmpty()&&index.findMachineDriven(map,0,
            List.of(adapter.toRecipeInput(wrongForm,reg).orElseThrow()),List.of(),nominal*2L).isEmpty(),"excluded SluiceSand size unexpectedly has source route");
        require(index.findMachineDriven(map,0,List.of(adapter.toRecipeInput(wrong,reg).orElseThrow()),List.of(),nominal*2L).isEmpty(),"wrong fixture has a source recipe");
        boolean sourcePresent=actual.isPresent();
        UniversalProcessingRecipe recipe=actual.map(m->m.recipe()).orElse(null);
        int duration=polarizer?144:16;long rate=16,work=duration*rate;
        long expectedPaid=((work+nominal-1)/nominal)*nominal;
        if(sourcePresent){
            require(recipe.id().equals(polarizer?POLARIZER:SEPARATOR)&&recipe.durationTicks()==duration&&recipe.energy().unitsPerTick()==rate
                &&recipe.itemInputs().size()==1&&recipe.itemOutputs().size()==candidateOutputs.size()
                &&recipe.outputChances().equals(chances)&&recipe.fluidInputs().isEmpty()&&recipe.fluidOutputs().isEmpty(),"live recipe differs from source "+recipe.id());
            for(int i=0;i<candidateOutputs.size();i++)
                require(ItemStack.matches(candidateOutputs.get(i),adapter.toMinecraftOutput(recipe.itemOutputs().get(i),reg)),
                    "live source chance output differs "+i);
            if(polarizer)require(recipe.energy().energyType().equals(StarterEnergyTypes.ELECTRICITY),"Polarizer catalogue energy changed");
            else require(map.equals(expectedMap)&&recipe.energy().energyType().equals(MU),"Separator canonical source map or MU recipe changed");
        }

        BasicProcessingMenu[] menu={null};boolean[] wrongAdmitted={false},inputAdmitted={false},wrongFormAdmitted={false};
        long[] paid={0},start={0},lastTick={0},lastProgress={0};int[] sign={0};
        var actualPlannedOutputs=new ArrayList<ItemStack>();
        var sequence=helper.startSequence().thenIdle(7).thenExecute(()->{
            var actor=f.actor();actor.setPos(f.pos().getCenter().add(2,0,0));
            actor.gameMode.useItemOn(actor,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,
                new BlockHitResult(f.pos().getCenter().add(0,.5,0),Direction.UP,f.pos(),false));
            require(actor.containerMenu instanceof BasicProcessingMenu,"actual survival MU menu absent");
            menu[0]=(BasicProcessingMenu)actor.containerMenu;
            require(runtime.state().phase()==ProcessingPhase.IDLE&&runtime.energyBuffer().storedUnits()==0&&outputsEmpty(menu[0]),
                "empty source fixture produced or paid");
            menu[0].setCarried(wrong.copy());menu[0].clicked(0,0,ClickType.PICKUP,actor);
            wrongAdmitted[0]=ItemStack.matches(menu[0].getSlot(0).getItem(),wrong);
            if(wrongAdmitted[0])require(menu[0].getCarried().isEmpty(),"wrong ingredient duplicated");
            else require(ItemStack.matches(menu[0].getCarried(),wrong)&&menu[0].getSlot(0).getItem().isEmpty(),"wrong ingredient mutated");
        }).thenIdle(5).thenExecute(()->{
            var actor=f.actor();
            require(runtime.state().phase()==ProcessingPhase.IDLE&&runtime.energyBuffer().storedUnits()==0&&outputsEmpty(menu[0]),
                "wrong source input generated output or paid");
            if(wrongAdmitted[0]){
                require(ItemStack.matches(menu[0].getSlot(0).getItem(),wrong),"wrong ingredient consumed");
                menu[0].clicked(0,0,ClickType.PICKUP,actor);
            }
            require(ItemStack.matches(menu[0].getCarried(),wrong)&&menu[0].getSlot(0).getItem().isEmpty(),"wrong ingredient return");
            if(!polarizer){
                menu[0].setCarried(wrongForm.copy());menu[0].clicked(0,0,ClickType.PICKUP,actor);
                wrongFormAdmitted[0]=ItemStack.matches(menu[0].getSlot(0).getItem(),wrongForm);
                require(wrongFormAdmitted[0]?menu[0].getCarried().isEmpty():
                    ItemStack.matches(menu[0].getCarried(),wrongForm)&&menu[0].getSlot(0).getItem().isEmpty(),"wrong source form mutated");
            }
        }).thenIdle(polarizer?0:5).thenExecute(()->{
            var actor=f.actor();
            if(!polarizer){
                require(runtime.state().phase()==ProcessingPhase.IDLE&&runtime.energyBuffer().storedUnits()==0&&outputsEmpty(menu[0]),
                    "excluded source form generated output or paid");
                if(wrongFormAdmitted[0]){
                    require(ItemStack.matches(menu[0].getSlot(0).getItem(),wrongForm),"wrong source form consumed");
                    menu[0].clicked(0,0,ClickType.PICKUP,actor);
                }
                require(ItemStack.matches(menu[0].getCarried(),wrongForm)&&menu[0].getSlot(0).getItem().isEmpty(),"wrong source form return");
                System.out.println(MARKER+"_WRONG_FORM id="+id+" excludedDustSmallNoDebit=true admitted="+wrongFormAdmitted[0]);
            }
            menu[0].setCarried(input.copy());menu[0].clicked(0,0,ClickType.PICKUP,actor);
            inputAdmitted[0]=ItemStack.matches(menu[0].getSlot(0).getItem(),input);
            require(inputAdmitted[0]?menu[0].getCarried().isEmpty():
                ItemStack.matches(menu[0].getCarried(),input)&&menu[0].getSlot(0).getItem().isEmpty(),"real source input mutated or duplicated");
            System.out.println(MARKER+"_INPUT id="+id+" wrongInputNoDebit=true wrongInputAdmitted="+wrongAdmitted[0]
                +" actualSourceInputAdmitted="+inputAdmitted[0]+" liveSourceMatch="+sourcePresent);
        });
        if(!sourcePresent){
            sequence.thenIdle(4).thenExecute(()->{
                require(runtime.state().phase()==ProcessingPhase.IDLE&&runtime.state().selectedRecipeId().isEmpty()
                    &&runtime.energyBuffer().storedUnits()==0&&outputsEmpty(menu[0]),"unexpected active plan despite missing live match");
                var result=f.port().receive(new EnergyPacket(MU,nominal,1),false);
                paid[0]=runtime.energyBuffer().storedUnits();sign[0]=runtime.energyBuffer().lastSign();
                System.out.println(MARKER+"_ABSENT_OFFER id="+id+" offered="+nominal+" acceptedPackets="+result.acceptedPackets()
                    +" stored="+paid[0]+" actualSign="+sign[0]+" overcharged="+result.overcharged());
                require(!result.overcharged()&&(result.acceptedPackets()==0||result.acceptedPackets()==1)
                    &&paid[0]==(long)nominal*result.acceptedPackets(),"unexpected actual admission/debit");
            }).thenIdle(20).thenExecute(()->{
                var state=runtime.state();long retained=runtime.energyBuffer().storedUnits();
                require(state.phase()==ProcessingPhase.IDLE&&state.selectedRecipeId().isEmpty()&&retained==paid[0]&&outputsEmpty(menu[0]),
                    "unexpected processing after absent live match");
                require(inputAdmitted[0]?ItemStack.matches(menu[0].getSlot(0).getItem(),input)&&menu[0].getCarried().isEmpty()
                    :menu[0].getSlot(0).getItem().isEmpty()&&ItemStack.matches(menu[0].getCarried(),input),"source input mutated with no plan");
                System.out.println(MARKER+"_ABSENT_RESULT id="+id+" actualMap="+map+" canonicalMatch="+canonical.isPresent()
                    +" inputAdmitted="+inputAdmitted[0]+" actualInputUnchanged=true selectedPlan=NONE retainedMU="+retained
                    +" usedMU=0 actualPayout=0 result=RED");
                require(false,"actual source recipe unresolved on live machine map "+map+" canonicalMatch="+canonical.isPresent());
            }).thenSucceed();
            return;
        }
        sequence.thenWaitUntil(()->{
            require(inputAdmitted[0],"live recipe exists but actual source input rejected");
            var plan=runtime.state();
            require(plan.phase()==ProcessingPhase.PROCESSING,"waiting actual source plan");
            require(plan.selectedRecipeId().orElseThrow().equals(recipe.id())&&plan.batchCount()==1&&plan.durationTicks()==duration
                &&plan.energyUnitsPerTick()==rate&&plan.progressTicks()==0&&runtime.energyBuffer().storedUnits()==0&&outputsEmpty(menu[0]),
                "wrong unpaid source plan "+plan);
            if(!polarizer){
                var pending=runtime.save(reg).getList("universal_pending_items",net.minecraft.nbt.Tag.TAG_COMPOUND);
                for(int i=0;i<pending.size();i++){
                    var result=ItemStack.parseOptional(reg,pending.getCompound(i));
                    require(!result.isEmpty()&&candidateOutputs.stream().anyMatch(candidate->
                        ItemStack.isSameItemSameComponents(candidate,result)&&result.getCount()<=candidate.getCount())
                        &&actualPlannedOutputs.stream().noneMatch(prior->ItemStack.isSameItemSameComponents(prior,result)),
                        "actual planned chance output is outside source bounds "+result);
                    actualPlannedOutputs.add(result.copy());
                }
                System.out.println(MARKER+"_CHANCE_PLAN id="+id+" actualNaturalPending="+actualPlannedOutputs.stream().map(item->adapter.toRecipeInput(item,reg).orElseThrow()).toList());
            }
            start[0]=f.host().observedServerTicks();lastTick[0]=start[0];
            System.out.println(MARKER+"_PLAN id="+id+" recipe="+recipe.id()+" catalogueFamily="+recipe.energy().energyType()
                +" actualHostFamily="+MU+" sourceDuration="+duration+" sourceRate="+rate);
        }).thenWaitUntil(()->{
            var active=runtime.state();
            if(active.phase()==ProcessingPhase.IDLE&&menu[0].getSlot(0).getItem().isEmpty())return;
            long now=f.host().observedServerTicks();
            require(active.phase()==ProcessingPhase.PROCESSING&&active.progressTicks()>=lastProgress[0]
                &&active.progressTicks()-lastProgress[0]<=now-lastTick[0],"source progression exceeded natural ticks");
            lastProgress[0]=active.progressTicks();lastTick[0]=now;
            if(paid[0]<work&&runtime.energyBuffer().storedUnits()<rate){
                long size=(paid[0]/nominal)%2==0?nominal:-nominal;long before=runtime.energyBuffer().storedUnits();
                var reception=f.port().receive(new EnergyPacket(MU,size,1),false);
                long debit=runtime.energyBuffer().storedUnits()-before;
                require(reception.acceptedPackets()==1&&!reception.overcharged()&&debit==nominal
                    &&runtime.energyBuffer().lastSign()==Long.signum(size),"lawful signed source MU rejected or miscounted");
                paid[0]+=debit;sign[0]=runtime.energyBuffer().lastSign();
            }
            require(false,"waiting real natural source output");
        }).thenExecute(()->{
            var actor=f.actor();long elapsed=f.host().observedServerTicks()-start[0],retained=runtime.energyBuffer().storedUnits();
            require(runtime.state().phase()==ProcessingPhase.IDLE&&elapsed>=duration&&paid[0]==expectedPaid&&paid[0]-retained==work,"source MU/time not conserved");
            for(int slot=0;slot<12;slot++)require(menu[0].getSlot(slot).getItem().isEmpty(),"unpaid ingredient remained "+slot);
            var paidOutputs=new ArrayList<ItemStack>();
            for(int slot=12;slot<24;slot++){
                var output=menu[0].getSlot(slot).getItem().copy();
                if(output.isEmpty())continue;
                if(polarizer){
                    require(candidateOutputs.stream().anyMatch(candidate->ItemStack.matches(candidate,output))
                        &&paidOutputs.stream().noneMatch(prior->ItemStack.matches(prior,output)),"unexpected source chance output "+output);
                }else {
                    require(candidateOutputs.stream().anyMatch(candidate->ItemStack.isSameItemSameComponents(candidate,output)
                        &&output.getCount()>=1&&output.getCount()<=candidate.getCount())
                        &&paidOutputs.stream().noneMatch(prior->ItemStack.isSameItemSameComponents(prior,output)),
                        "actual source per-unit chance output outside bounds "+output);
                    require(paidOutputs.size()<actualPlannedOutputs.size()
                        &&ItemStack.matches(actualPlannedOutputs.get(paidOutputs.size()),output),"actual chance payout differs from real persisted plan");
                }
                menu[0].clicked(slot,0,ClickType.PICKUP,actor);
                require(ItemStack.matches(menu[0].getCarried(),output)&&menu[0].getSlot(slot).getItem().isEmpty(),"wrong actual source payout");
                paidOutputs.add(menu[0].getCarried().copy());menu[0].setCarried(ItemStack.EMPTY);
                menu[0].clicked(slot,0,ClickType.PICKUP,actor);
                require(menu[0].getCarried().isEmpty()&&actor.getInventory().add(output),"duplicate or lost source output");
            }
            require(!polarizer||paidOutputs.size()==1,"deterministic magnetic iron payout absent");
            if(!polarizer)require(paidOutputs.size()==actualPlannedOutputs.size(),"actual chance payouts missing from real persisted plan");
            System.out.println(MARKER+"_PAID id="+id+" recipe="+recipe.id()+" elapsed="+elapsed+" paidMU="+paid[0]
                +" retainedMU="+retained+" usedMU="+(paid[0]-retained)+" lastSign="+sign[0]+" consumedInput=1 actualOutputs="+paidOutputs.stream().map(item->adapter.toRecipeInput(item,reg).orElseThrow()).toList()+" duplicate=0 PASS");
        }).thenIdle(5).thenExecute(()->{
            require(runtime.state().phase()==ProcessingPhase.IDLE&&outputsEmpty(menu[0]),"source output repeated");
            f.actor().closeContainer();
        }).thenSucceed();
    }

    private static boolean outputsEmpty(BasicProcessingMenu menu){
        for(int i=12;i<24;i++)if(!menu.getSlot(i).getItem().isEmpty())return false;
        return true;
    }
}
