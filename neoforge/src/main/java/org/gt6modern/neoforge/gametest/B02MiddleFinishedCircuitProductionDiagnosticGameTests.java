// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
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

/** Finite source observations on supplied Press/Bath hosts and inputs, not an earned material chain. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02MiddleFinishedCircuitProductionDiagnosticGameTests {
    private static final String TEMPLATE = B02ToolManufacturingGameTests.TEMPLATE;
    private static final String MARKER = "B02_MIDDLE_CIRCUIT_DIAGNOSTIC";
    private static final String TIN = "molten_tin", SOLDER = "molten_soldering_alloy";
    private static final String LEAD = "molten_lead";
    private record Source(int line, int output, int duration, String fluid, boolean control) {
        boolean press() { return fluid == null; }
        int rate() { return press() ? 16 : 0; }
    }
    private record Fixture(MachineBlockEntity host, List<ItemStack> items, String fluid, int amount) {}
    private record Admission(List<ItemStack> accepted, List<ItemStack> returned, int fluidAccepted, int fluidReturned) {
        boolean complete(){return returned.stream().allMatch(ItemStack::isEmpty)&&fluidReturned==0;}
        long admittedSlots(){return accepted.stream().filter(s->!s.isEmpty()).count();}
        long returnedSlots(){return returned.stream().filter(s->!s.isEmpty()).count();}
    }

    @GameTest(template=TEMPLATE, timeoutTicks=420)
    public void middleCircuitElitePartSource613(GameTestHelper helper) {
        observe(helper,new Source(613,30104,16,null,false));
    }
    @GameTest(template=TEMPLATE, timeoutTicks=420)
    public void middleCircuitEliteBoardSource689(GameTestHelper helper) {
        observe(helper,new Source(689,30204,64,null,false));
    }
    @GameTest(template=TEMPLATE, timeoutTicks=420)
    public void middleCircuitAdvancedTinSource730(GameTestHelper helper) {
        observe(helper,new Source(730,30303,64,TIN,false));
    }
    @GameTest(template=TEMPLATE, timeoutTicks=420)
    public void middleCircuitEliteSolderSource731(GameTestHelper helper) {
        observe(helper,new Source(731,30304,64,SOLDER,false));
    }
    @GameTest(template=TEMPLATE, timeoutTicks=420)
    public void middleCircuitMasterTinSource736(GameTestHelper helper) {
        observe(helper,new Source(736,30305,64,TIN,false));
    }
    @GameTest(template=TEMPLATE, timeoutTicks=420)
    public void middleCircuitExistingUltimatePartControl616(GameTestHelper helper) {
        observe(helper,new Source(616,30106,16,null,true));
    }
    @GameTest(template=TEMPLATE, timeoutTicks=420)
    public void middleCircuitExistingUltimateBoardControl691(GameTestHelper helper) {
        observe(helper,new Source(691,30206,64,null,true));
    }
    @GameTest(template=TEMPLATE, timeoutTicks=420)
    public void middleCircuitExistingUltimateSolderControl737(GameTestHelper helper) {
        observe(helper,new Source(737,30306,64,SOLDER,true));
    }

    @GameTest(template=TEMPLATE, timeoutTicks=420)
    public void crystalProcessorDiamondSource767(GameTestHelper helper) {
        observe(helper,new Source(767,30501,16,null,false));
    }
    @GameTest(template=TEMPLATE, timeoutTicks=420)
    public void crystalProcessorRubyControl768(GameTestHelper helper) {
        observe(helper,new Source(768,30502,16,null,true));
    }
    @GameTest(template=TEMPLATE, timeoutTicks=420)
    public void crystalProcessorEmeraldSource769(GameTestHelper helper) {
        observe(helper,new Source(769,30503,16,null,false));
    }
    @GameTest(template=TEMPLATE, timeoutTicks=420)
    public void crystalProcessorSapphireControl770(GameTestHelper helper) {
        observe(helper,new Source(770,30504,16,null,true));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource574(GameTestHelper helper) {
        observe(helper, new Source(574, 30004, 64, null, false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource674(GameTestHelper helper) {
        observe(helper, new Source(674, 30201, 64, null, true));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource675(GameTestHelper helper) {
        observe(helper, new Source(675, 30202, 64, null, true));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource676(GameTestHelper helper) {
        observe(helper, new Source(676, 30202, 64, null, false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource677(GameTestHelper helper) {
        observe(helper, new Source(677, 30202, 64, null, false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource678(GameTestHelper helper) {
        observe(helper, new Source(678, 30202, 64, null, false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource679(GameTestHelper helper) {
        observe(helper, new Source(679, 30202, 64, null, false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource680(GameTestHelper helper) {
        observe(helper, new Source(680, 30201, 64, null, false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource681(GameTestHelper helper) {
        observe(helper, new Source(681, 30202, 64, null, false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource682(GameTestHelper helper) {
        observe(helper, new Source(682, 30203, 64, null, false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource683(GameTestHelper helper) {
        observe(helper, new Source(683, 30204, 64, null, false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource684(GameTestHelper helper) {
        observe(helper, new Source(684, 30204, 64, null, false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource685(GameTestHelper helper) {
        observe(helper, new Source(685, 30204, 64, null, false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource686(GameTestHelper helper) {
        observe(helper, new Source(686, 30201, 64, null, false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource687(GameTestHelper helper) {
        observe(helper, new Source(687, 30202, 64, null, false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource688(GameTestHelper helper) {
        observe(helper, new Source(688, 30203, 64, null, false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource690(GameTestHelper helper) {
        observe(helper, new Source(690, 30205, 64, null, false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource720(GameTestHelper helper) {
        observe(helper, new Source(720, 30301, 64, LEAD, true));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource721(GameTestHelper helper) {
        observe(helper, new Source(721, 30301, 64, TIN, true));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource722(GameTestHelper helper) {
        observe(helper, new Source(722, 30301, 64, SOLDER, true));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource723(GameTestHelper helper) {
        observe(helper, new Source(723, 30301, 64, LEAD, false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource724(GameTestHelper helper) {
        observe(helper, new Source(724, 30302, 64, TIN, true));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource725(GameTestHelper helper) {
        observe(helper, new Source(725, 30302, 64, SOLDER, false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource726(GameTestHelper helper) {
        observe(helper, new Source(726, 30301, 64, LEAD, false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource727(GameTestHelper helper) {
        observe(helper, new Source(727, 30302, 64, TIN, false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource728(GameTestHelper helper) {
        observe(helper, new Source(728, 30303, 64, SOLDER, false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource729(GameTestHelper helper) {
        observe(helper, new Source(729, 30302, 64, LEAD, false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource732(GameTestHelper helper) {
        observe(helper, new Source(732, 30303, 64, LEAD, false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource733(GameTestHelper helper) {
        observe(helper, new Source(733, 30304, 64, TIN, false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource734(GameTestHelper helper) {
        observe(helper, new Source(734, 30305, 64, SOLDER, false));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 420)
    public void standardCircuitSource735(GameTestHelper helper) {
        observe(helper, new Source(735, 30304, 64, LEAD, false));
    }

    private static void observe(GameTestHelper helper,Source source) {
        var actor=GameTestPlayers.create(helper);
        actor.setGameMode(GameType.SURVIVAL);
        actor.getAbilities().instabuild=false;
        var legal=legalInputs(helper,source);
        var wrong=wrongInputs(source,legal);
        int machine=source.press()?20231:22002;
        int fluidAmount=source.press()?0:73, wrongFluidAmount=source.press()?0:71;
        var legalHost=place(helper,actor,new BlockPos(1,1,2),machine);
        var wrongHost=place(helper,actor,new BlockPos(4,1,2),machine);
        require(legalHost.basicProcessing().config().recipeMapId().equals(source.press()?StarterRecipeMaps.PRESS:StarterRecipeMaps.BATH),
            "registered exact source host map differs");
        var good=new Fixture(legalHost,legal,source.fluid(),fluidAmount);
        var bad=new Fixture(wrongHost,wrong,source.fluid(),wrongFluidAmount);
        var match=lookup(helper,source,legal,fluidAmount);
        var wrongMatch=lookup(helper,source,wrong,wrongFluidAmount);
        var reg=helper.getLevel().registryAccess();
        var adapter=new ItemStackRecipeAdapter();
        System.out.println(MARKER+"_SOURCE line="+source.line()+" expected="+source.output()+" control="+source.control()
            +" published="+match.map(r->r.id().toString()).orElse("NONE")
            +" wrongPublished="+wrongMatch.map(r->r.id().toString()).orElse("NONE")
            +" suppliedHost=true suppliedPhysicalInputs=true runtimeInputViewsFixture=true");
        Admission[] wrongAdmission={null}, legalAdmission={null};
        var seq=helper.startSequence().thenIdle(4).thenExecute(()->{
            require(legalHost.observedServerTicks()>0 && wrongHost.observedServerTicks()>0,"actual source hosts not naturally ticking");
            if(wrongMatch.isEmpty()) wrongAdmission[0]=insert(bad);
            else System.out.println(MARKER+"_WRONG_OTHER_PUBLISHED line="+source.line()+" actual="+wrongMatch.orElseThrow().id()
                +" notCharged=true distinctRecipeNotClassifiedAbsent=true");
        }).thenIdle(source.duration()+4).thenExecute(()->{
            if(wrongMatch.isEmpty()) {
                assertUnchanged(bad,wrongAdmission[0]);
                System.out.println(MARKER+"_NEGATIVE line="+source.line()+" noMatchingPlan=true noItemFluidOrOutputDebit=true"
                    +" admittedSlots="+wrongAdmission[0].admittedSlots()+" returnedSlots="+wrongAdmission[0].returnedSlots()
                    +" fluidAdmitted="+wrongAdmission[0].fluidAccepted()+" fluidReturned="+wrongAdmission[0].fluidReturned());
            }
        });
        if(match.isEmpty()) {
            long[] start={0};
            seq.thenExecute(()->{start[0]=legalHost.observedServerTicks();legalAdmission[0]=insert(good);})
                .thenIdle(source.duration()+4).thenExecute(()->{
                    assertUnchanged(good,legalAdmission[0]);
                    var admission=legalAdmission[0];
                    long natural=legalHost.observedServerTicks()-start[0];
                    require(natural>=source.duration(),"missing natural unpaid observation window");
                    System.out.println(MARKER+"_SOURCE_RED line="+source.line()+" expected="+source.output()
                        +" lookup=NONE naturalIdleTicks="+natural+" unchangedAcceptedItems=true unchangedAcceptedFluid=true output=EMPTY paid=0"
                        +" admittedSlots="+admission.admittedSlots()+" returnedSlots="+admission.returnedSlots()
                        +" fluidAdmitted="+admission.fluidAccepted()+" fluidReturned="+admission.fluidReturned()
                        +" suppliedHost=true suppliedPhysicalInputs=true result="+(admission.complete()?"ABSENT_NO_DEBIT":"SOURCE_ABSENT_ADMISSION_REJECTED"));
                    helper.fail("pinned source recipe absent, see actual unpaid dedicated receipt L"+source.line());
                }).thenSucceed();
            return;
        }
        var recipe=match.orElseThrow();
        if(!exactSourceLine(recipe, source.line())
            || recipe.itemOutputs().size()!=1
            || !ItemStack.matches(tech(source.output(),1),adapter.toMinecraftOutput(recipe.itemOutputs().getFirst(),reg))) {
            seq.thenExecute(()->{
                System.out.println(MARKER+"_OTHER_PUBLISHED line="+source.line()+" actual="+recipe.id()
                    +" expected="+source.output()+" leftUnpaid=true exactSourceNotEstablished=true");
                helper.fail("different published recipe selected, exact source coverage not established L"+source.line());
            }).thenSucceed();
            return;
        }
        require(recipe.durationTicks()==source.duration() && recipe.energy().unitsPerTick()==source.rate()
            && recipe.outputChances().equals(List.of(10000)) && recipe.fluidOutputs().isEmpty(),
            "exact published recipe duration/rate/output drift L"+source.line());
        require(source.press()?recipe.energy().energyType().equals(StarterEnergyTypes.KINETIC_PUSH)&&recipe.fluidInputs().isEmpty():
            recipe.fluidInputs().equals(List.of(new FluidVolume(FluidId.gt6Modern(source.fluid()),72))),
            "exact published recipe energy/fluid identity drift L"+source.line());

        var runtime=legalHost.basicProcessing();
        var output=runtime.inventory().outputView();
        var port=source.press()?helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            legalHost.getBlockPos(),Direction.UP):null;
        require(!source.press() || port!=null && port.energyType().equals(StarterEnergyTypes.KINETIC_PUSH),
            "actual source Press KU input fixture absent");
        long[] begin={0},paid={0},packets={0},previousTick={0},previousProgress={0};
        seq.thenExecute(()->{
            require(runtime.energyBuffer().storedUnits()==0,"initial source energy not empty");
            begin[0]=legalHost.observedServerTicks();
            previousTick[0]=begin[0];
            legalAdmission[0]=insert(good);
            require(legalAdmission[0].complete(),"published lawful source fixture admission rejected L"+source.line());
        }).thenWaitUntil(()->{
            if(!output.getStackInSlot(0).isEmpty()) return;
            var state=runtime.state();
            var now=legalHost.observedServerTicks();
            require(state.phase()==ProcessingPhase.PROCESSING && state.selectedRecipeId().orElseThrow().equals(recipe.id()),
                "waiting for exact lawful published runtime plan L"+source.line());
            require(state.progressTicks()>=previousProgress[0] && state.progressTicks()-previousProgress[0]<=now-previousTick[0],
                "progress exceeded real server ticks");
            previousProgress[0]=state.progressTicks();previousTick[0]=now;
            if(port!=null && packets[0]<source.duration() && runtime.energyBuffer().storedUnits()<16){
                long before=runtime.energyBuffer().storedUnits();
                var receipt=port.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH,16,1),false);
                long debit=runtime.energyBuffer().storedUnits()-before;
                require(receipt.acceptedPackets()==1 && !receipt.overcharged() && debit==16,"actual source KU payment mismatch");
                packets[0]++;paid[0]+=debit;
            }
            require(false,"waiting for actual paid source output L"+source.line());
        }).thenExecute(()->{
            var expected=tech(source.output(),1);
            require(ItemStack.matches(output.getStackInSlot(0),expected),"actual output differs from source L"+source.line());
            require(runtime.state().phase()==ProcessingPhase.IDLE && legalHost.observedServerTicks()-begin[0]>=source.duration(),
                "source output did not follow natural duration");
            var input=runtime.inventory().inputView();
            for(int slot=0;slot<input.getSlots();slot++)require(input.getStackInSlot(slot).isEmpty(),"actual recipe item not fully debited");
            require(paid[0]==(long)source.rate()*source.duration()
                && packets[0]==(source.press()?source.duration():0) && runtime.energyBuffer().storedUnits()==0,
                "actual source paid energy/retained mismatch");
            assertFluid(good,source.press()?0:1);
            for(int slot=1;slot<output.getSlots();slot++)require(output.getStackInSlot(slot).isEmpty(),"unexpected source byproduct");
            require(ItemStack.matches(output.extractItem(0,64,false),expected)
                && output.extractItem(0,64,false).isEmpty(),"actual source payout/duplicate discrepancy");
            System.out.println(MARKER+"_PAID line="+source.line()+" actualSource="+recipe.id()+" output="+source.output()
                +" naturalTicks="+(legalHost.observedServerTicks()-begin[0])+" rate="+source.rate()+" paid="+paid[0]
                +" packets="+packets[0]+" retained="+runtime.energyBuffer().storedUnits()
                +" fluid="+source.fluid()+" fluidConsumed="+(source.press()?0:72)+" fluidRetained="+(source.press()?0:1)
                +" actualTake=1 repeatedTake=0 control="+source.control()+" suppliedInputs=true PASS");
        }).thenIdle(3).thenExecute(()->{
            require(runtime.state().phase()==ProcessingPhase.IDLE,"source repeated work without input");
            for(int slot=0;slot<output.getSlots();slot++)require(output.getStackInSlot(slot).isEmpty(),"source repeated free output");
        }).thenSucceed();
    }

    private static boolean exactSourceLine(UniversalProcessingRecipe recipe, int line) {
        String padded = "source_%04d".formatted(line);
        String plain = "source_" + line;
        for (String segment : recipe.id().value().path().split("/")) {
            if (segment.equals(padded) || segment.equals(plain)) return true;
        }
        return false;
    }

    private static List<ItemStack> legalInputs(GameTestHelper helper,Source s) {
        if (s.line() >= 674 && s.line() <= 691) {
            int index = s.line() - 674;
            return List.of(tech(30002 + 2 * (index / 6), 1), tech(30101 + index % 6, 4));
        }
        if (s.line() >= 720 && s.line() <= 737) {
            return List.of(tech(30201 + (s.line() - 720) / 3, 1));
        }
        return switch(s.line()){
            case 574 -> List.of(tech(30000, 1), tech(30003, 1));
            case 613,616 -> List.of(form(helper,s.line()==613?"gold":"platinum","wire_fine"),
                form(helper,"signalum","wire_fine"),form(helper,"redstone_alloy","plate_gem_tiny"));
            case 767,768,769,770 -> List.of(tech(30500,1),tech(30401+s.line()-767,1));
            default -> throw new IllegalArgumentException("unsupported source line "+s.line());
        };
    }
    private static List<ItemStack> wrongInputs(Source s,List<ItemStack> legal) {
        if(!s.press()) return legal; // canonical fluid only 71 mB, not 72.
        if (s.line() == 574) return List.of(legal.getFirst().copy()); // Missing wiring.
        if(s.line()>=767 && s.line()<=770) return List.of(legal.getLast().copy()); // Missing socket.
        if(s.duration()==64) return List.of(legal.getFirst().copy(),legal.getLast().copyWithCount(3));
        return List.of(legal.get(0).copy(),legal.get(1).copy(),new ItemStack(Items.STICK));
    }

    private static Optional<UniversalProcessingRecipe> lookup(GameTestHelper helper,Source s,List<ItemStack> inputs,int amount) {
        var regs=helper.getLevel().registryAccess();
        var adapter=new ItemStackRecipeAdapter();
        var semantic=inputs.stream().map(stack->{
            require(!stack.isEmpty(),"registered physical input absent");
            return adapter.toRecipeInput(stack,regs).orElseThrow();
        }).toList();
        var fluids=s.press()?List.<FluidVolume>of():List.of(new FluidVolume(FluidId.gt6Modern(s.fluid()),amount));
        return UniversalProcessingRecipeManager.instance().index(regs)
            .findMachineDriven(s.press()?StarterRecipeMaps.PRESS:StarterRecipeMaps.BATH,0,semantic,fluids,s.rate())
            .map(match->match.recipe());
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

    private static Admission insert(Fixture f) {
        var runtime=f.host().basicProcessing();
        var input=runtime.inventory().inputView();
        List<ItemStack> accepted=new ArrayList<>(),returned=new ArrayList<>();
        for(int slot=0;slot<f.items().size();slot++){
            var offered=f.items().get(slot).copy();
            require(input.getStackInSlot(slot).isEmpty(),"actual admission destination occupied "+slot);
            var remainder=input.insertItem(slot,offered.copy(),false);
            var stored=input.getStackInSlot(slot).copy();
            require((remainder.isEmpty()||ItemStack.isSameItemSameComponents(offered,remainder))
                && (stored.isEmpty()||ItemStack.isSameItemSameComponents(offered,stored))
                && offered.getCount()==stored.getCount()+remainder.getCount(),
                "real input admission lost, invented or changed physical identity "+slot);
            accepted.add(stored);returned.add(remainder.copy());
            System.out.println(MARKER+"_ADMISSION slot="+slot+" offered="+offered+" accepted="+stored.getCount()
                +" returned="+remainder.getCount());
        }
        int fluidAccepted=0;
        if(f.fluid()!=null){
            var key=ResourceLocation.parse("gt6modern:"+f.fluid());
            var fluid=BuiltInRegistries.FLUID.get(key);
            require(BuiltInRegistries.FLUID.getKey(fluid).equals(key),"actual registered fluid absent "+key);
            var tank=runtime.fluids().inputView();
            fluidAccepted=tank.fill(new FluidStack(fluid,f.amount()),IFluidHandler.FluidAction.EXECUTE);
            require(fluidAccepted>=0&&fluidAccepted<=f.amount(),"actual fluid admission returned invalid amount");
            System.out.println(MARKER+"_FLUID_ADMISSION fluid="+key+" offered="+f.amount()
                +" accepted="+fluidAccepted+" returned="+(f.amount()-fluidAccepted));
        }
        assertFluid(f,fluidAccepted);
        return new Admission(List.copyOf(accepted),List.copyOf(returned),fluidAccepted,f.amount()-fluidAccepted);
    }

    private static void assertUnchanged(Fixture f,Admission admission) {
        var runtime=f.host().basicProcessing();
        var input=runtime.inventory().inputView();var output=runtime.inventory().outputView();
        require(runtime.state().phase()==ProcessingPhase.IDLE && runtime.state().selectedRecipeId().isEmpty()
            && runtime.energyBuffer().storedUnits()==0,"actual source did not remain unpaid idle");
        for(int slot=0;slot<input.getSlots();slot++)
            require(ItemStack.matches(slot<admission.accepted().size()?admission.accepted().get(slot):ItemStack.EMPTY,input.getStackInSlot(slot)),
                "actual absent source debited accepted item slot "+slot);
        for(int slot=0;slot<f.items().size();slot++){
            var offered=f.items().get(slot);
            var stored=admission.accepted().get(slot);
            var remainder=admission.returned().get(slot);
            require(offered.getCount()==stored.getCount()+remainder.getCount()
                && (remainder.isEmpty()||ItemStack.isSameItemSameComponents(offered,remainder)),
                "actual returned physical item not accounted "+slot);
        }
        for(int slot=0;slot<output.getSlots();slot++)require(output.getStackInSlot(slot).isEmpty(),"actual absent source produced output");
        assertFluid(f,admission.fluidAccepted());
        require(f.amount()==admission.fluidAccepted()+admission.fluidReturned(),"actual returned fluid not accounted");
    }

    private static void assertFluid(Fixture f,int expected) {
        var tank=f.host().basicProcessing().fluids().inputView();
        int total=0;
        for(int slot=0;slot<tank.getTanks();slot++){
            var fluid=tank.getFluidInTank(slot);
            if(fluid.isEmpty())continue;
            require(f.fluid()!=null && BuiltInRegistries.FLUID.getKey(fluid.getFluid()).equals(ResourceLocation.parse("gt6modern:"+f.fluid())),
                "actual input fluid identity drift");
            total+=fluid.getAmount();
        }
        require(total==expected,"actual retained fluid expected "+expected+" got "+total);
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
