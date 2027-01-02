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
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.rule.RecipeRuleArithmetic;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.MachineBlockEntity;

/** Actual earned platinum wiring/plate/board followed by exact solder or tin output. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02EarnedUltimateCircuitChainGameTests {
    private static final String TEMPLATE = B02ToolManufacturingGameTests.TEMPLATE;
    private static final String MARKER = "B02_EARNED_ULTIMATE_CIRCUIT_CHAIN";
    private static final int LASER_TICKS = 64;
    private static final int LASER_RATE = 16;
    private static final int PRESS_TICKS = 64;
    private static final int PRESS_RATE = 16;
    private static final int PART_TICKS = 16;
    private static final int PART_COUNT = 4;

    private record Grade(String material,int wiring,int plate,int part,int board,int partLine,int boardLine) {}
    private static final Grade ULTIMATE = new Grade("platinum",30005,30006,30106,30206,616,691);
    private static final Grade ELITE = new Grade("gold",30003,30004,30104,30204,613,683);

    @GameTest(template=TEMPLATE, timeoutTicks=600)
    public void earnedPlatinumPlateToUltimateSolderedCircuit(GameTestHelper h) {
        chain(h,ULTIMATE,"molten_soldering_alloy",737,30306,false,null);
    }
    @GameTest(template=TEMPLATE, timeoutTicks=600)
    public void earnedPlatinumPlateToTinDowngradedCircuit(GameTestHelper h) {
        chain(h,ULTIMATE,"molten_tin",736,30305,false,null);
    }

    @GameTest(template=TEMPLATE, timeoutTicks=760)
    public void earnedPlatinumAndFourPartsToUltimateCircuit(GameTestHelper h) {
        chain(h,ULTIMATE,"molten_soldering_alloy",737,30306,true,null);
    }

    @GameTest(template=TEMPLATE, timeoutTicks=760)
    public void earnedGoldAndFourPartsToEliteCircuit(GameTestHelper h) {
        chain(h,ELITE,"molten_soldering_alloy",731,30304,true,null);
    }

    @GameTest(template=TEMPLATE, timeoutTicks=900)
    public void earnedSilicaBlankPlateAndFourPartsToUltimateCircuit(GameTestHelper h) {
        chain(h,ULTIMATE,"molten_soldering_alloy",737,30306,true,"silicon_dioxide");
    }

    @GameTest(template=TEMPLATE, timeoutTicks=900)
    public void earnedCertusBlankPlateAndFourPartsToEliteCircuit(GameTestHelper h) {
        chain(h,ELITE,"molten_soldering_alloy",731,30304,true,"certus_quartz");
    }

    @GameTest(template=TEMPLATE, timeoutTicks=3600)
    public void earnedMetalFoilsAndWiresToUltimateCircuit(GameTestHelper h) {
        chain(h,ULTIMATE,"molten_soldering_alloy",737,30306,true,"silicon_dioxide",true);
    }

    @GameTest(template=TEMPLATE, timeoutTicks=3600)
    public void earnedMetalFoilsAndWiresToEliteCircuit(GameTestHelper h) {
        chain(h,ELITE,"molten_soldering_alloy",731,30304,true,"certus_quartz",true);
    }

    @GameTest(template=TEMPLATE, timeoutTicks=6000)
    public void earnedIngotStockToUltimateCircuit(GameTestHelper h) {
        chain(h,ULTIMATE,"molten_soldering_alloy",737,30306,true,"silicon_dioxide",true,true);
    }

    @GameTest(template=TEMPLATE, timeoutTicks=6000)
    public void earnedIngotStockToEliteCircuit(GameTestHelper h) {
        chain(h,ELITE,"molten_soldering_alloy",731,30304,true,"certus_quartz",true,true);
    }

    private static void chain(GameTestHelper h,Grade grade,String solder,int solderLine,
                              int finishedCircuit,boolean earnParts,String blankSilica) {
        chain(h,grade,solder,solderLine,finishedCircuit,earnParts,blankSilica,false);
    }

    private static void chain(GameTestHelper h,Grade grade,String solder,int solderLine,
                              int finishedCircuit,boolean earnParts,String blankSilica,boolean earnMetal) {
        chain(h,grade,solder,solderLine,finishedCircuit,earnParts,blankSilica,earnMetal,false);
    }

    private static void chain(GameTestHelper h,Grade grade,String solder,int solderLine,
                              int finishedCircuit,boolean earnParts,String blankSilica,boolean earnMetal,
                              boolean earnStock) {
        String material=grade.material();
        int wiring=grade.wiring(),circuitPlate=grade.plate();
        var actor=GameTestPlayers.create(h);
        actor.setGameMode(GameType.SURVIVAL);
        actor.getAbilities().instabuild=false;
        var laser=place(h,actor,new BlockPos(1,1,2),20321);
        var press=place(h,actor,new BlockPos(4,1,2),20231);
        var bath=place(h,actor,new BlockPos(1,1,4),22002);
        var bathRun=bath.basicProcessing();
        var bathInput=bathRun.inventory().inputView();
        var bathOutput=bathRun.inventory().outputView();
        var bathFluid=bathRun.fluids().inputView();
        var laserRun=laser.basicProcessing();
        var pressRun=press.basicProcessing();
        var laserInput=laserRun.inventory().inputView();
        var laserOutput=laserRun.inventory().outputView();
        var pressInput=pressRun.inventory().inputView();
        var pressOutput=pressRun.inventory().outputView();
        var foil=MaterialFormStacks.create(MaterialId.gt6Modern(material),"foil",4);
        var lens=MaterialFormStacks.create(MaterialId.gt6Modern("ruby"),"lens",1);
        int[] lightPackets={0},kineticPackets={0};
        long[] ticks={0,0,0,0};
        int[] boardPackets={0},partPackets={0},blankPackets={0};
        ItemStack[] blank={ItemStack.EMPTY};
        ItemStack[] actualParts={ItemStack.EMPTY};
        ItemStack[] earned={ItemStack.EMPTY},product={ItemStack.EMPTY},board={ItemStack.EMPTY};
        require(!foil.isEmpty()&&!lens.isEmpty(),"physical material/lens missing");
        var registry=h.getLevel().registryAccess();
        var adapter=new ItemStackRecipeAdapter();
        var match=UniversalProcessingRecipeManager.instance().index(registry)
            .findMachineDriven(StarterRecipeMaps.LASER_ENGRAVER,0,List.of(foil,lens).stream()
                .map(stack->adapter.toRecipeInput(stack,registry).orElseThrow(
                    ()->new GameTestAssertException("physical engraving input adapter missing"))).toList(), List.of(),LASER_RATE);
        int line=switch(wiring){case 30001 ->158;case 30003 ->159;case 30005 ->160;
            default -> throw new IllegalArgumentException("Unsupported wiring");};
        require(match.isPresent(),"previously verified actual platinum red-lens route missing");
        var source=match.orElseThrow().recipe();
        require(source.id().value().path().contains("source_%04d/".formatted(line))
            && source.durationTicks()==LASER_TICKS && source.energy().unitsPerTick()==LASER_RATE
            && ItemStack.matches(component(wiring),adapter.toMinecraftOutput(source.itemOutputs().getFirst(),registry)),
            "live precise wiring engraving source mismatch");
        var sequence=h.startSequence().thenIdle(4);
        ItemStack[] earnedFoils={ItemStack.EMPTY},earnedGradeWires={ItemStack.EMPTY},earnedSignalumWires={ItemStack.EMPTY};
        long[] precursorRU={0};
        ItemStack[] earnedStockPlate={ItemStack.EMPTY},earnedGradeRod={ItemStack.EMPTY},earnedSignalumRod={ItemStack.EMPTY};
        ItemStack[] gradeResidue={ItemStack.EMPTY},signalumResidue={ItemStack.EMPTY};
        if(earnStock) {
            var roller=place(h,actor,new BlockPos(1,1,6),20111);
            var lathe=place(h,actor,new BlockPos(6,1,4),20041);
            if(!appendIngotStock(h,sequence,roller,material,true,earnedStockPlate,null,precursorRU)
                ||!appendIngotStock(h,sequence,lathe,material,false,earnedGradeRod,gradeResidue,precursorRU)
                ||!appendIngotStock(h,sequence,lathe,"signalum",false,earnedSignalumRod,signalumResidue,precursorRU)) {
                sequence.thenSucceed();
                return;
            }
        }
        if(earnMetal) {
            var cluster=place(h,actor,new BlockPos(4,1,4),20141);
            var wiremill=place(h,actor,new BlockPos(4,1,6),20151);
            appendMetalPrecursor(h,sequence,cluster,material,true,earnedFoils,precursorRU,earnStock?earnedStockPlate:null);
            appendMetalPrecursor(h,sequence,wiremill,material,false,earnedGradeWires,precursorRU,earnStock?earnedGradeRod:null);
            appendMetalPrecursor(h,sequence,wiremill,"signalum",false,earnedSignalumWires,precursorRU,earnStock?earnedSignalumRod:null);
        }
        if(blankSilica!=null) {
            var blankInputs=List.of(actualForm(h,"plastic","plate"),actualForm(h,blankSilica,"dust"));
            var liveBlank=UniversalProcessingRecipeManager.instance().index(registry)
                .findMachineDriven(StarterRecipeMaps.PRESS,0,blankInputs.stream()
                    .map(stack->adapter.toRecipeInput(stack,registry).orElseThrow()).toList(),List.of(),PRESS_RATE)
                .orElseThrow(()->new GameTestAssertException("live blank circuit plate source missing")).recipe();
            require(exactLine(liveBlank.id().value().path(),551)&&liveBlank.durationTicks()==PRESS_TICKS
                &&liveBlank.energy().unitsPerTick()==PRESS_RATE
                &&ItemStack.matches(component(30000),adapter.toMinecraftOutput(liveBlank.itemOutputs().getFirst(),registry)),
                "exact raw plastic and silica blank plate source");
            long[] startBlank={0};
            sequence.thenExecute(()->{
                require(pressRun.energyBuffer().storedUnits()==0&&pressOutput.getStackInSlot(0).isEmpty(),
                    "blank Press initially unpaid");
                for(int slot=0;slot<blankInputs.size();slot++){
                    var input=blankInputs.get(slot);
                    require(pressInput.getStackInSlot(slot).isEmpty()
                        &&pressInput.insertItem(slot,input,false).isEmpty()
                        &&ItemStack.matches(input,pressInput.getStackInSlot(slot)),"exact raw blank input");
                }
                startBlank[0]=press.observedServerTicks();
            }).thenWaitUntil(()->{
                if(!pressOutput.getStackInSlot(0).isEmpty())return;
                if(blankPackets[0]<PRESS_TICKS&&pressRun.energyBuffer().storedUnits()<PRESS_RATE){
                    var port=h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                        press.getBlockPos(),Direction.UP);
                    require(port!=null&&port.energyType().equals(StarterEnergyTypes.KINETIC_PUSH),"actual blank top KU port");
                    long before=pressRun.energyBuffer().storedUnits();
                    var receipt=port.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH,PRESS_RATE,1),false);
                    require(receipt.acceptedPackets()==1&&!receipt.overcharged()
                        &&pressRun.energyBuffer().storedUnits()-before==PRESS_RATE,"actual blank KU payment");
                    blankPackets[0]++;
                }
                require(false,"awaiting actual blank circuit plate");
            }).thenExecute(()->{
                require(blankPackets[0]==PRESS_TICKS&&pressRun.energyBuffer().storedUnits()==0
                    &&press.observedServerTicks()-startBlank[0]>=PRESS_TICKS,"blank exact paid energy and time");
                for(int slot=0;slot<pressInput.getSlots();slot++)require(pressInput.getStackInSlot(slot).isEmpty(),
                    "blank consumes both physical raw materials");
                blank[0]=pressOutput.extractItem(0,64,false);
                require(ItemStack.matches(component(30000),blank[0])
                    &&pressOutput.extractItem(0,64,false).isEmpty(),"actual raw blank output exactly once");
            }).thenIdle(2);
        }
        sequence.thenExecute(()->{
            require(laser.observedServerTicks()>0 && press.observedServerTicks()>0,"natural hosts not ticking");
            require(laserRun.energyBuffer().storedUnits()==0&&laserOutput.getStackInSlot(0).isEmpty(),"laser fixture not clean");
            var actualFoil=earnMetal?earnedFoils[0]:foil;
            require(ItemStack.matches(foil,actualFoil),"exact four earned or supplied foils");
            if(earnMetal)earnedFoils[0]=ItemStack.EMPTY;
            require(laserInput.insertItem(0,actualFoil,false).isEmpty()&&ItemStack.matches(foil,laserInput.getStackInSlot(0)),
                "actual four foil admission");
            require(laserInput.insertItem(1,lens,false).isEmpty()&&ItemStack.matches(lens,laserInput.getStackInSlot(1)),
                "actual retained red lens admission");
            ticks[0]=laser.observedServerTicks();
        }).thenWaitUntil(()->{
            if(!laserOutput.getStackInSlot(0).isEmpty())return;
            if(lightPackets[0]<LASER_TICKS&&laserRun.energyBuffer().storedUnits()<LASER_RATE){
                var port=h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,laser.getBlockPos(),Direction.UP);
                require(port!=null&&port.energyType().equals(StarterEnergyTypes.LIGHT),"actual top LU port missing");
                long before=laserRun.energyBuffer().storedUnits();
                var receipt=port.receive(new EnergyPacket(StarterEnergyTypes.LIGHT,LASER_RATE,1),false);
                require(receipt.acceptedPackets()==1&&!receipt.overcharged()&&laserRun.energyBuffer().storedUnits()-before==LASER_RATE,
                    "actual LU payment mismatch");
                lightPackets[0]++;
            }
            require(false,"awaiting named real laser output");
        }).thenExecute(()->{
            var expected=component(wiring);
            require(ItemStack.matches(expected,laserOutput.getStackInSlot(0))&&laserInput.getStackInSlot(0).isEmpty()
                &&ItemStack.matches(lens,laserInput.getStackInSlot(1))&&lightPackets[0]==LASER_TICKS
                &&laserRun.energyBuffer().storedUnits()==0&&laser.observedServerTicks()-ticks[0]>=LASER_TICKS,
                "laser output, retained lens or paid energy mismatch");
            earned[0]=laserOutput.extractItem(0,64,false);
            require(ItemStack.matches(earned[0],expected)&&laserOutput.extractItem(0,64,false).isEmpty(),"actual wiring extraction/repeat");
            require(pressInput.getStackInSlot(0).isEmpty()&&pressInput.getStackInSlot(1).isEmpty()
                &&pressOutput.getStackInSlot(0).isEmpty()&&pressRun.energyBuffer().storedUnits()==0,"Press fixture not clean");
            var emptyPlate=blankSilica==null?component(30000):blank[0];
            require(ItemStack.matches(component(30000),emptyPlate),"actual blank plate identity");
            blank[0]=ItemStack.EMPTY;
            var pressSource=UniversalProcessingRecipeManager.instance().index(registry)
                .findMachineDriven(StarterRecipeMaps.PRESS,0,List.of(emptyPlate,earned[0]).stream()
                    .map(stack->adapter.toRecipeInput(stack,registry).orElseThrow(
                        ()->new GameTestAssertException("physical Press input adapter missing"))).toList(), List.of(),PRESS_RATE)
                .orElseThrow(()->new GameTestAssertException("live earned Press source absent")).recipe();
            int pressLine=573+(circuitPlate-30002)/2;
            String pressPath=pressSource.id().value().path();
            require(List.of(pressPath.split("/")).contains("source_%04d".formatted(pressLine))
                || List.of(pressPath.split("/")).contains("source_"+pressLine), "live precise Press source line");
            require(pressSource.durationTicks()==PRESS_TICKS
                && pressSource.energy().unitsPerTick()==PRESS_RATE
                && ItemStack.matches(component(circuitPlate),adapter.toMinecraftOutput(pressSource.itemOutputs().getFirst(),registry)),
                "live precise earned Press source mismatch");
            require(pressInput.insertItem(0,emptyPlate,false).isEmpty()&&ItemStack.matches(emptyPlate,pressInput.getStackInSlot(0)),
                "actual blank plate admission");
            var actual=earned[0];
            earned[0]=ItemStack.EMPTY;
            require(pressInput.insertItem(1,actual,false).isEmpty()&&ItemStack.matches(actual,pressInput.getStackInSlot(1)),
                "transfer actual earned wiring, not replacement item");
            ticks[1]=press.observedServerTicks();
        }).thenWaitUntil(()->{
            if(!pressOutput.getStackInSlot(0).isEmpty())return;
            if(kineticPackets[0]<PRESS_TICKS&&pressRun.energyBuffer().storedUnits()<PRESS_RATE){
                var port=h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,press.getBlockPos(),Direction.UP);
                require(port!=null&&port.energyType().equals(StarterEnergyTypes.KINETIC_PUSH),"actual top KU port missing");
                long before=pressRun.energyBuffer().storedUnits();
                var receipt=port.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH,PRESS_RATE,1),false);
                require(receipt.acceptedPackets()==1&&!receipt.overcharged()&&pressRun.energyBuffer().storedUnits()-before==PRESS_RATE,
                    "actual KU payment mismatch");
                kineticPackets[0]++;
            }
            require(false,"awaiting real Press wiring plate");
        }).thenExecute(()->{
            var expected=component(circuitPlate);
            require(ItemStack.matches(expected,pressOutput.getStackInSlot(0))&&pressInput.getStackInSlot(0).isEmpty()
                &&pressInput.getStackInSlot(1).isEmpty()&&kineticPackets[0]==PRESS_TICKS
                &&pressRun.energyBuffer().storedUnits()==0&&press.observedServerTicks()-ticks[1]>=PRESS_TICKS
                &&earned[0].isEmpty(),"Press output, earned and supplied input or energy debit mismatch");
            product[0]=pressOutput.extractItem(0,64,false);
            require(ItemStack.matches(product[0],expected)&&pressOutput.extractItem(0,64,false).isEmpty(),"actual wiring plate extraction/repeat");
        }).thenIdle(3);
        if(earnParts) {
            var partIngredients=List.of(actualForm(h,grade.material(),"wire_fine"),
                actualForm(h,"signalum","wire_fine"),actualForm(h,"redstone_alloy","plate_gem_tiny"));
            var partMatch=UniversalProcessingRecipeManager.instance().index(registry)
                .findMachineDriven(StarterRecipeMaps.PRESS,0,partIngredients.stream()
                    .map(stack->adapter.toRecipeInput(stack,registry).orElseThrow()).toList(),List.of(),PRESS_RATE)
                .orElseThrow(()->new GameTestAssertException("live circuit part source missing")).recipe();
            require(exactLine(partMatch.id().value().path(),grade.partLine())
                && partMatch.durationTicks()==PART_TICKS&&partMatch.energy().unitsPerTick()==PRESS_RATE
                && ItemStack.matches(component(grade.part()),adapter.toMinecraftOutput(partMatch.itemOutputs().getFirst(),registry)),
                "actual circuit part source mismatch");
            for(int index=0;index<PART_COUNT;index++){
                int expectedCount=index+1;
                int expectedPackets=expectedCount*PART_TICKS;
                long[] startPart={0};
                sequence.thenExecute(()->{
                    require(pressRun.energyBuffer().storedUnits()==0&&pressOutput.getStackInSlot(0).isEmpty()
                        &&pressInput.getSlots()>=partIngredients.size(),"actual part press initially unpaid");
                    for(int slot=0;slot<partIngredients.size();slot++){
                        ItemStack supplied;
                        if(earnMetal&&slot<2){
                            var actualStock=slot==0?earnedGradeWires:earnedSignalumWires;
                            require(actualStock[0].getCount()==PART_COUNT-expectedCount+1,"one actual wire left per remaining part");
                            supplied=actualStock[0].split(1);
                            require(ItemStack.matches(partIngredients.get(slot),supplied),"physical earned wire identity");
                        } else supplied=partIngredients.get(slot).copy();
                        require(pressInput.getStackInSlot(slot).isEmpty()
                            &&pressInput.insertItem(slot,supplied,false).isEmpty()
                            &&ItemStack.matches(supplied,pressInput.getStackInSlot(slot)),"exact supplied part ingredient");
                    }
                    startPart[0]=press.observedServerTicks();
                }).thenWaitUntil(()->{
                    if(!pressOutput.getStackInSlot(0).isEmpty())return;
                    if(partPackets[0]<expectedPackets&&pressRun.energyBuffer().storedUnits()<PRESS_RATE){
                        var port=h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                            press.getBlockPos(),Direction.UP);
                        require(port!=null&&port.energyType().equals(StarterEnergyTypes.KINETIC_PUSH),"actual part top KU port");
                        long before=pressRun.energyBuffer().storedUnits();
                        var receipt=port.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH,PRESS_RATE,1),false);
                        require(receipt.acceptedPackets()==1&&!receipt.overcharged()
                            &&pressRun.energyBuffer().storedUnits()-before==PRESS_RATE,"actual part KU payment");
                        partPackets[0]++;
                    }
                    require(false,"awaiting earned real circuit part");
                }).thenExecute(()->{
                    require(pressRun.energyBuffer().storedUnits()==0&&partPackets[0]==expectedPackets
                        &&press.observedServerTicks()-startPart[0]>=PART_TICKS,"exact part energy/time");
                    for(int slot=0;slot<pressInput.getSlots();slot++)require(pressInput.getStackInSlot(slot).isEmpty(),
                        "actual part paid all ingredients");
                    var output=pressOutput.extractItem(0,64,false);
                    require(ItemStack.matches(component(grade.part()),output)
                        &&pressOutput.extractItem(0,64,false).isEmpty(),"actual earned part and no duplicate");
                    if(actualParts[0].isEmpty())actualParts[0]=output;
                    else {
                        require(ItemStack.isSameItemSameComponents(actualParts[0],output),"actual earned parts identity");
                        actualParts[0].grow(output.getCount());
                    }
                    require(actualParts[0].getCount()==expectedCount,"actual earned part count");
                }).thenIdle(2);
            }
        }
        sequence.thenExecute(()->{
            require(pressOutput.getStackInSlot(0).isEmpty()&&laserOutput.getStackInSlot(0).isEmpty()
                &&ItemStack.matches(product[0],component(circuitPlate))&&ItemStack.matches(lens,laserInput.getStackInSlot(1)),
                "free repeat or lens identity drift");
            var parts=earnParts?actualParts[0]:component(grade.part()).copyWithCount(PART_COUNT);
            require(ItemStack.matches(component(grade.part()).copyWithCount(PART_COUNT),parts),
                "four actual circuit parts");
            actualParts[0]=ItemStack.EMPTY;
            var boardRecipe=UniversalProcessingRecipeManager.instance().index(registry)
                .findMachineDriven(StarterRecipeMaps.PRESS,0,List.of(product[0],parts).stream()
                    .map(stack->adapter.toRecipeInput(stack,registry).orElseThrow()).toList(),List.of(),PRESS_RATE)
                .orElseThrow(()->new GameTestAssertException("live board recipe missing")).recipe();
            require(exactLine(boardRecipe.id().value().path(),grade.boardLine()),"exact grade board source");
            require(boardRecipe.durationTicks()==PRESS_TICKS&&boardRecipe.energy().unitsPerTick()==PRESS_RATE
                &&ItemStack.matches(component(grade.board()),adapter.toMinecraftOutput(boardRecipe.itemOutputs().getFirst(),registry)),
                "exact grade board source mismatch");
            var actualPlate=product[0];product[0]=ItemStack.EMPTY;
            require(pressInput.insertItem(0,actualPlate,false).isEmpty()&&ItemStack.matches(actualPlate,pressInput.getStackInSlot(0)),
                "actual earned plate reused, not a replacement");
            require(pressInput.insertItem(1,parts,false).isEmpty()&&ItemStack.matches(parts,pressInput.getStackInSlot(1)),
                "actual grade parts admitted");
            ticks[2]=press.observedServerTicks();
        }).thenWaitUntil(()->{
            if(!pressOutput.getStackInSlot(0).isEmpty())return;
            if(boardPackets[0]<PRESS_TICKS&&pressRun.energyBuffer().storedUnits()<PRESS_RATE){
                var port=h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,press.getBlockPos(),Direction.UP);
                require(port!=null&&port.energyType().equals(StarterEnergyTypes.KINETIC_PUSH),"board Press KU port");
                long before=pressRun.energyBuffer().storedUnits();
                var receipt=port.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH,PRESS_RATE,1),false);
                require(receipt.acceptedPackets()==1&&!receipt.overcharged()&&pressRun.energyBuffer().storedUnits()-before==PRESS_RATE,"board actual KU payment");
                boardPackets[0]++;
            }
            require(false,"awaiting actual populated board");
        }).thenExecute(()->{
            require(pressInput.getStackInSlot(0).isEmpty()&&pressInput.getStackInSlot(1).isEmpty()
                &&boardPackets[0]==PRESS_TICKS&&pressRun.energyBuffer().storedUnits()==0
                &&press.observedServerTicks()-ticks[2]>=PRESS_TICKS,"board materials/energy exact payment");
            board[0]=pressOutput.extractItem(0,64,false);
            require(ItemStack.matches(component(grade.board()),board[0])&&pressOutput.extractItem(0,64,false).isEmpty(),"actual board extracted once");
            var actualBoard=board[0]; board[0]=ItemStack.EMPTY;
            var semantic=List.of(adapter.toRecipeInput(actualBoard,registry).orElseThrow());
            var fluidId=FluidId.gt6Modern(solder);
            require(UniversalProcessingRecipeManager.instance().index(registry).findMachineDriven(StarterRecipeMaps.BATH,0,
                semantic,List.of(new FluidVolume(fluidId,71)),0).isEmpty(),"71mB cannot pay exact source");
            var solderRecipe=UniversalProcessingRecipeManager.instance().index(registry).findMachineDriven(StarterRecipeMaps.BATH,0,
                semantic,List.of(new FluidVolume(fluidId,73)),0).orElseThrow(()->new GameTestAssertException("actual solder source missing")).recipe();
            require((List.of(solderRecipe.id().value().path().split("/")).contains("source_"+solderLine)
                ||List.of(solderRecipe.id().value().path().split("/")).contains("source_%04d".formatted(solderLine)))
                && solderRecipe.durationTicks()==64&&solderRecipe.energy().unitsPerTick()==0
                && solderRecipe.fluidInputs().equals(List.of(new FluidVolume(fluidId,72)))
                && ItemStack.matches(component(finishedCircuit),adapter.toMinecraftOutput(solderRecipe.itemOutputs().getFirst(),registry)),
                "exact solder family/time/output source");
            require(bathInput.insertItem(0,actualBoard,false).isEmpty()&&ItemStack.matches(actualBoard,bathInput.getStackInSlot(0)),"actual earned board transferred to Bath");
            var key=ResourceLocation.parse("gt6modern:"+solder);var fluid=BuiltInRegistries.FLUID.get(key);
            require(BuiltInRegistries.FLUID.getKey(fluid).equals(key)&&bathFluid.fill(new FluidStack(fluid,71),IFluidHandler.FluidAction.EXECUTE)==71,"actual insufficient fluid supplied");
            ticks[3]=bath.observedServerTicks();
        }).thenIdle(68).thenExecute(()->{
            require(bath.observedServerTicks()-ticks[3]>=64&&ItemStack.matches(component(grade.board()),bathInput.getStackInSlot(0))
                &&bathOutput.getStackInSlot(0).isEmpty()&&fluidAmount(bathFluid)==71&&bathRun.energyBuffer().storedUnits()==0,"insufficient molten fluid does not consume earned board or debit fluid");
            var fluid=BuiltInRegistries.FLUID.get(ResourceLocation.parse("gt6modern:"+solder));
            require(bathFluid.fill(new FluidStack(fluid,2),IFluidHandler.FluidAction.EXECUTE)==2,"two physical mB added");
            ticks[3]=bath.observedServerTicks();
        }).thenWaitUntil(()->require(!bathOutput.getStackInSlot(0).isEmpty(),"awaiting actual finished circuit")).thenExecute(()->{
            require(bath.observedServerTicks()-ticks[3]>=64&&bathRun.energyBuffer().storedUnits()==0
                &&bathInput.getStackInSlot(0).isEmpty()&&fluidAmount(bathFluid)==1,"finished source exact fluid payment and timing");
            var actual=bathOutput.extractItem(0,64,false);
            require(ItemStack.matches(component(finishedCircuit),actual)&&bathOutput.extractItem(0,64,false).isEmpty(),"actual finished circuit payout once");
        }).thenIdle(3).thenExecute(()->{
            require(bathOutput.getStackInSlot(0).isEmpty()&&pressOutput.getStackInSlot(0).isEmpty()&&laserOutput.getStackInSlot(0).isEmpty()
                &&earned[0].isEmpty()&&product[0].isEmpty()&&board[0].isEmpty()&&actualParts[0].isEmpty()&&blank[0].isEmpty()
                &&earnedFoils[0].isEmpty()&&earnedGradeWires[0].isEmpty()&&earnedSignalumWires[0].isEmpty()
                &&earnedStockPlate[0].isEmpty()&&earnedGradeRod[0].isEmpty()&&earnedSignalumRod[0].isEmpty()
                &&ItemStack.matches(lens,laserInput.getStackInSlot(1)),"no duplicate production or free retained intermediates");
            if(earnStock) {
                var expectedGradeDust=actualForm(h,material,"dust_small");expectedGradeDust.setCount(2);
                var expectedSignalumDust=actualForm(h,"signalum","dust_small");expectedSignalumDust.setCount(2);
                require(ItemStack.matches(expectedGradeDust,gradeResidue[0])
                    &&ItemStack.matches(expectedSignalumDust,signalumResidue[0]),"actual two separate lathe residues retained");
            }
            System.out.println(MARKER+"_SUMMARY solder="+solder+" circuit="+finishedCircuit+" paidLU="+(long)lightPackets[0]*LASER_RATE
                +" paidKU="+(long)(kineticPackets[0]+boardPackets[0]+partPackets[0]+blankPackets[0])*PRESS_RATE+" actualWiring=1 actualPlate=1 actualBoard=1 actualFinished=1"
                +" earnedParts="+(earnParts?PART_COUNT:0)+" suppliedParts="+(earnParts?0:PART_COUNT)
                +" paidRU="+precursorRU[0]+" earnedFoils="+(earnMetal?4:0)+" earnedFineWires="+(earnMetal?8:0)
                +" suppliedFoils="+(earnMetal?0:4)+" suppliedFineWires="+(earnParts&&!earnMetal?8:0)
                +" suppliedMetalIngot="+(earnStock?3:0)+" earnedMetalPlate="+(earnStock?1:0)+" earnedMetalRods="+(earnStock?2:0)
                +" suppliedMetalPlate="+(earnMetal&&!earnStock?1:0)+" suppliedMetalRods="+(earnMetal&&!earnStock?2:0)
                +" actualLatheSmallDust="+(earnStock?4:0)
                +" earnedEmptyPlate="+(blankSilica!=null?1:0)+" suppliedEmptyPlate="+(blankSilica==null?1:0)+" silica="+blankSilica+" fluidConsumed=72 fluidRetained=1 insufficientNoDebit=true retainedLens=1 repeat=0 result=PASS");
        }).thenSucceed();
    }


    /** Exact L264/276 rolling and L377/389 lathe routes, including the latter's guaranteed dust. */
    private static boolean appendIngotStock(GameTestHelper h,GameTestSequence sequence,MachineBlockEntity host,
            String material,boolean plate,ItemStack[] earned,ItemStack[] residue,long[] totalPaidRU) {
        var profile=RuleMaterialProfiles.require(MaterialId.gt6Modern(material));
        boolean easy=profile.hasProperty("FURNACE")||profile.hasProperty("SOFT");
        String outputForm=plate?"plate":"stick";
        int line=plate?(easy?276:264):(easy?389:377);
        long duration=easy?16:RecipeRuleArithmetic.prefixDuration(
            RuleMaterialProfiles.formAmount("ingot"),RuleMaterialProfiles.formAmount(outputForm),plate?256:64,profile);
        var input=actualForm(h,material,"ingot");
        var result=actualForm(h,material,outputForm);
        var dust=plate?ItemStack.EMPTY:actualForm(h,material,"dust_small");
        if(!plate)dust.setCount(2);
        var reg=h.getLevel().registryAccess();
        var adapter=new ItemStackRecipeAdapter();
        var map=RecipeMapId.gt6Modern(plate?"rolling_mill":"lathe");
        var match=UniversalProcessingRecipeManager.instance().index(reg).findMachineDriven(map,0,
            List.of(adapter.toRecipeInput(input,reg).orElseThrow()),List.of(),32);
        var runtime=host.basicProcessing();
        var in=runtime.inventory().inputView();var out=runtime.inventory().outputView();
        if(match.isEmpty()) {
            ItemStack[] unpaid={ItemStack.EMPTY};long[] start={0};
            sequence.thenExecute(()->{
                require(in.getStackInSlot(0).isEmpty()&&out.getStackInSlot(0).isEmpty()
                    &&runtime.energyBuffer().storedUnits()==0,"stock diagnostic clean");
                unpaid[0]=in.insertItem(0,input.copy(),false);
                start[0]=host.observedServerTicks();
            }).thenIdle(68).thenExecute(()->{
                boolean retained=ItemStack.matches(input,unpaid[0])&&in.getStackInSlot(0).isEmpty()
                    ||unpaid[0].isEmpty()&&ItemStack.matches(input,in.getStackInSlot(0));
                require(retained&&host.observedServerTicks()-start[0]>=64
                    &&runtime.energyBuffer().storedUnits()==0,"absent source must retain actual ingot");
                for(int slot=0;slot<out.getSlots();slot++)require(out.getStackInSlot(slot).isEmpty(),"absent source no output");
                System.out.println(MARKER+"_STOCK_RED material="+material+" output="+outputForm+" source="+line
                    +" input="+BuiltInRegistries.ITEM.getKey(input.getItem())+" liveMatch=false ingotRetained=1 energyDebit=0 output=0 result=SOURCE_ACQUISITION_RED");
                throw new GameTestAssertException("missing live ingot stock source "+material+" "+outputForm);
            });
            return false;
        }
        var source=match.orElseThrow().recipe();
        require(source.id().value().path().equals("forming/handlers_"+line+"/"+material)
            &&source.durationTicks()==duration&&source.energy().unitsPerTick()==16
            &&source.itemOutputs().size()==(plate?1:2)
            &&ItemStack.matches(result,adapter.toMinecraftOutput(source.itemOutputs().getFirst(),reg))
            &&(plate||ItemStack.matches(dust,adapter.toMinecraftOutput(source.itemOutputs().get(1),reg)))
            &&source.outputChances().stream().allMatch(chance->chance==10000),
            "exact live material-specific ingot stock source "+material+" "+outputForm);
        long[] paid={0},start={0};
        sequence.thenExecute(()->{
            require(in.getStackInSlot(0).isEmpty()&&runtime.energyBuffer().storedUnits()==0
                &&earned[0].isEmpty()&&(plate||residue[0].isEmpty()),"stock starts clean");
            for(int slot=0;slot<out.getSlots();slot++)require(out.getStackInSlot(slot).isEmpty(),"stock output initially empty");
            require(in.insertItem(0,input,false).isEmpty()&&ItemStack.matches(input,in.getStackInSlot(0)),"actual ingot admission");
            start[0]=host.observedServerTicks();
        }).thenWaitUntil(()->{
            if(!out.getStackInSlot(0).isEmpty())return;
            if(paid[0]<duration&&runtime.energyBuffer().storedUnits()<16){
                var port=h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,host.getBlockPos(),host.facing().getOpposite());
                require(port!=null&&port.energyType().equals(StarterEnergyTypes.KINETIC_ROTATION),"actual rear stock RU port");
                long before=runtime.energyBuffer().storedUnits();
                var receipt=port.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,16,1),false);
                require(receipt.acceptedPackets()==1&&!receipt.overcharged()&&runtime.energyBuffer().storedUnits()-before==16,"actual stock RU debit");
                paid[0]++;
            }
            require(false,"awaiting actual "+material+" "+outputForm);
        }).thenExecute(()->{
            require(paid[0]==duration&&runtime.energyBuffer().storedUnits()==0
                &&host.observedServerTicks()-start[0]>=duration&&in.getStackInSlot(0).isEmpty(),"stock exact paid energy and time");
            earned[0]=out.extractItem(0,64,false);
            require(ItemStack.matches(result,earned[0]),"actual earned ingot stock");
            if(!plate){
                residue[0]=out.extractItem(1,64,false);
                require(ItemStack.matches(dust,residue[0]),"actual lathe two small dust");
            }
            for(int slot=0;slot<out.getSlots();slot++)require(out.extractItem(slot,64,false).isEmpty(),"stock no repeated payout");
            totalPaidRU[0]+=paid[0]*16;
            System.out.println(MARKER+"_STOCK material="+material+" output="+outputForm+" source="+line+" ticks="+duration
                +" paidRU="+paid[0]*16+" actualOutput=1 returnedSmallDust="+(plate?0:2)+" repeat=0 result=PASS");
        }).thenIdle(2);
        return true;
    }

    private static void appendMetalPrecursor(GameTestHelper h,GameTestSequence sequence,MachineBlockEntity host,
            String material,boolean foil,ItemStack[] earned,long[] totalPaidRU,ItemStack[] earnedStock) {
        String inputForm=foil?"plate":"stick";
        String outputForm=foil?"foil":"wire_fine";
        var profile=RuleMaterialProfiles.require(MaterialId.gt6Modern(material));
        boolean easy=profile.hasProperty("FURNACE")||profile.hasProperty("SOFT");
        int line=foil?(easy?311:309):(easy?292:287);
        long duration=easy?(foil?16:8):RecipeRuleArithmetic.prefixDuration(
            RuleMaterialProfiles.formAmount(inputForm),RuleMaterialProfiles.formAmount(outputForm).times(4),foil?256:128,profile);
        var input=actualForm(h,material,inputForm);
        var result=actualForm(h,material,outputForm);
        result.setCount(4);
        var reg=h.getLevel().registryAccess();
        var adapter=new ItemStackRecipeAdapter();
        var index=UniversalProcessingRecipeManager.instance().index(reg);
        var source=index.findMachineDriven(RecipeMapId.gt6Modern(foil?"cluster_mill":"wiremill"),0,
            List.of(adapter.toRecipeInput(input,reg).orElseThrow()),List.of(),32)
            .orElseThrow(()->new GameTestAssertException("missing live metal precursor "+material+" "+outputForm)).recipe();
        require(source.id().value().path().equals("forming/handlers_"+line+"/"+material)
            &&source.durationTicks()==duration&&source.energy().unitsPerTick()==16
            &&source.itemOutputs().size()==1&&ItemStack.matches(result,adapter.toMinecraftOutput(source.itemOutputs().getFirst(),reg)),
            "exact material-specific legacy forming source "+material+" "+outputForm);
        var runtime=host.basicProcessing();
        var in=runtime.inventory().inputView();var out=runtime.inventory().outputView();
        long[] paid={0},start={0};
        sequence.thenExecute(()->{
            require(in.getStackInSlot(0).isEmpty()&&out.getStackInSlot(0).isEmpty()
                &&runtime.energyBuffer().storedUnits()==0&&earned[0].isEmpty(),"metal precursor starts clean");
            var actualStock=earnedStock==null?input:earnedStock[0];
            require(ItemStack.matches(input,actualStock),"actual expected precursor stock");
            if(earnedStock!=null)earnedStock[0]=ItemStack.EMPTY;
            require(in.insertItem(0,actualStock,false).isEmpty()&&ItemStack.matches(input,in.getStackInSlot(0)),"exact physical metal precursor stock");
            start[0]=host.observedServerTicks();
        }).thenWaitUntil(()->{
            if(!out.getStackInSlot(0).isEmpty())return;
            if(paid[0]<duration&&runtime.energyBuffer().storedUnits()<16){
                var port=h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,host.getBlockPos(),host.facing().getOpposite());
                require(port!=null&&port.energyType().equals(StarterEnergyTypes.KINETIC_ROTATION),"actual rear RU port");
                long before=runtime.energyBuffer().storedUnits();
                var receipt=port.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,16,1),false);
                require(receipt.acceptedPackets()==1&&!receipt.overcharged()&&runtime.energyBuffer().storedUnits()-before==16,"actual precursor RU payment");
                paid[0]++;
            }
            require(false,"awaiting actual "+material+" "+outputForm);
        }).thenExecute(()->{
            require(paid[0]==duration&&runtime.energyBuffer().storedUnits()==0
                &&host.observedServerTicks()-start[0]>=duration&&in.getStackInSlot(0).isEmpty(),"metal precursor exact debit/time");
            earned[0]=out.extractItem(0,64,false);
            require(ItemStack.matches(result,earned[0])&&out.extractItem(0,64,false).isEmpty(),"actual metal precursor output once");
            totalPaidRU[0]+=paid[0]*16;
            System.out.println(MARKER+"_PRECURSOR material="+material+" output="+outputForm+" source="+line
                +" ticks="+duration+" paidRU="+paid[0]*16+" actualOutput=4 repeat=0 result=PASS");
        }).thenIdle(2);
    }

    private static boolean exactLine(String path,int line) {
        return List.of(path.split("/")).contains("source_"+line)
            ||List.of(path.split("/")).contains("source_%04d".formatted(line));
    }

    private static ItemStack actualForm(GameTestHelper helper,String material,String form) {
        var descriptor=CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(material),form,1)
            .orElseThrow(()->new GameTestAssertException("actual supplied form missing "+material+"/"+form));
        var actual=new ItemStackRecipeAdapter().toMinecraftOutput(descriptor,helper.getLevel().registryAccess());
        require(!actual.isEmpty(),"actual physical form missing "+material+"/"+form);
        return actual;
    }

    private static int fluidAmount(IFluidHandler tank) {
        int result=0;
        for(int slot=0;slot<tank.getTanks();slot++)result+=tank.getFluidInTank(slot).getAmount();
        return result;
    }

    private static MachineBlockEntity place(GameTestHelper helper,ServerPlayer actor,BlockPos relative,int id) {
        var level=helper.getLevel();
        var pos=helper.absolutePos(relative);
        var key=ResourceLocation.parse("gt6modern:machine/basic_processing/"+id);
        var block=BuiltInRegistries.BLOCK.get(key);
        require(block!=Blocks.AIR&&BuiltInRegistries.BLOCK.getKey(block).equals(key),"actual registered host missing");
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2,0,0));
        actor.setYRot(0);actor.setXRot(0);
        var paid=new ItemStack(block);
        actor.setItemInHand(InteractionHand.MAIN_HAND,paid);
        var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
        require(!actor.getAbilities().instabuild&&paid.getItem() instanceof BlockItem item
            &&item.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,paid,hit)).consumesAction()
            &&paid.isEmpty()&&actor.getMainHandItem().isEmpty()&&level.getBlockState(pos).is(block)
            &&level.getBlockEntity(pos) instanceof MachineBlockEntity,"actual supplied host placement failed");
        var host=(MachineBlockEntity)level.getBlockEntity(pos);
        require(host.entry().legacyId()==id&&host.basicProcessing()!=null,"supplied host identity mismatch");
        return host;
    }

    private static ItemStack component(int id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_multi_item_technological_"+id)));
    }
    private static void require(boolean ok,String message) {
        if(!ok)throw new GameTestAssertException(message);
    }
}
