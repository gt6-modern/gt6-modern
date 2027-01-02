// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Pinned Loader L1095/1099: actual source workbench for two empty single-block portable cells. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03PortablePowerCellAcquisitionGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B03_PORTABLE_POWER_CELL_ACQUISITION";
    private static final B03AcquisitionWorkbenchTestSupport BENCH = new B03AcquisitionWorkbenchTestSupport(MARKER);
    private static final int HYDROGEN_EMPTY = 14700;
    private static final int HELIUM_EMPTY = 14600;
    private static final List<String> PLASTIC_FOILS=List.of("plastic","hard_plastic","pvc","teflon","bakelite");
    private static final List<Integer> CIRCUITS=List.of(30304,30305,30306);
    private record Wrong(String label,int slot,ItemStack item) {}

    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void portablePowerCell14700EmptyActualSource(GameTestHelper h) {
        observe(h,HYDROGEN_EMPTY);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void portablePowerCell14600EmptyActualSource(GameTestHelper h) {
        observe(h,HELIUM_EMPTY);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void portablePowerCellHeaterPaidControl(GameTestHelper h) {
        BENCH.positive(h,true);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void portablePowerCellBronzeLathePaidControl(GameTestHelper h) {
        BENCH.positive(h,false);
    }

    private static void observe(GameTestHelper h,int id) {
        boolean hydrogen=id==HYDROGEN_EMPTY;
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        try {
            var menu=BENCH.open(h,actor);
            BENCH.paidControl(actor,menu,true,"target-"+id);
            BENCH.paidControl(actor,menu,false,"target-"+id);
            var canonical=hydrogen?hydrogenGrid("plastic",30304):heliumGrid();
            var wrongs=hydrogen?List.of(
                new Wrong("lower-circuit",1,component(30303)),
                new Wrong("missing-circuit",7,ItemStack.EMPTY),
                new Wrong("wrong-small-casing",0,BENCH.typed("steel","casing_small")),
                new Wrong("normal-casing",2,BENCH.typed("aluminium","casing_machine")),
                new Wrong("wrong-metal-foil",4,BENCH.typed("gold","foil")),
                new Wrong("missing-plastic-foil",3,ItemStack.EMPTY),
                new Wrong("rubber-not-in-plastic-family",3,BENCH.typed("rubber","foil"))):List.of(
                new Wrong("wrong-processor",1,component(30504)),
                new Wrong("lower-field",4,component(12104)),
                new Wrong("missing-field",4,ItemStack.EMPTY),
                new Wrong("wrong-crystal-plate",0,BENCH.typed("ruby","plate_gem_tiny")),
                new Wrong("wrong-graphene-foil",3,BENCH.typed("platinum","foil")),
                new Wrong("missing-graphene",7,ItemStack.EMPTY));
            var expected=BENCH.item(hydrogen?"machine/battery_box/14700":"machine/multiblock_processor/14600");
            int negative=0,unexpected=0;
            for(var wrong:wrongs) {
                BENCH.fixture(!ItemStack.matches(canonical.get(wrong.slot()),wrong.item()),"distinct wrong input");
                var altered=new ArrayList<>(canonical.stream().map(ItemStack::copy).toList());
                altered.set(wrong.slot(),wrong.item());
                var before=BENCH.transfer(actor,menu,altered);
                var preview=menu.getSlot(0).getItem().copy();
                if(preview.isEmpty()){BENCH.emptyTake(actor,menu,before);negative++;}
                else {BENCH.unchanged(menu,before);unexpected++;}
                BENCH.recover(actor,menu,before);
                System.out.println(MARKER+"_WRONG id="+id+" label="+wrong.label()+" preview="+BENCH.key(preview)
                    +" take="+(preview.isEmpty()?"0":"NOT_ATTEMPTED")+" debit=0");
            }
            var sources=hydrogen?hydrogenSources():List.of(canonical);
            int paid=0,absent=0,other=0;
            for(var source:sources) {
                var before=BENCH.transfer(actor,menu,source);
                if(menu.getSlot(0).getItem().isEmpty()){
                    BENCH.emptyTake(actor,menu,before);BENCH.recover(actor,menu,before);absent++;
                }else if(BENCH.matchesResult(menu,expected)){
                    var earned=BENCH.actualPay(actor,menu,before,expected,Map.of(),9);
                    BENCH.fixture(ItemStack.matches(expected,earned),"earned empty source identity");
                    paid++;
                }else{
                    var preview=menu.getSlot(0).getItem().copy();
                    BENCH.unchanged(menu,before);BENCH.recover(actor,menu,before);other++;
                    System.out.println(MARKER+"_OTHER id="+id+" preview="+BENCH.key(preview)+" debit=0");
                }
            }
            boolean pass=paid==sources.size()&&negative==wrongs.size();
            String result=pass?"PASS":other>0||unexpected>0?"OTHER_PREVIEW_NOT_TAKEN":"SOURCE_ACQUISITION_RED";
            System.out.println(MARKER+"_SUMMARY id="+id+" lawful="+sources.size()+" paid="+paid+" absentNoDebit="+absent
                +" other="+other+" wrongNoDebit="+negative+" unexpectedWrong="+unexpected
                +" controlsPaid=2 suppliedComponents=true result="+result);
            if(!pass) throw new GameTestAssertException("actual portable power cell source "+id+" "+result);
            h.succeed();
        } finally {
            B04FilterTestSupport.closePlayer(actor);
        }
    }


    // Loader L1096/1100: U*200 gas; FL.createGas amount per U = 1,000 mB.
    private static final int SOURCE_GAS = 200_000;
    private static final int CANNER = 20162;
    private static final int CANNER_PACKET = 128;
    private static final int FILL_RATE = 16;
    private static final int FILL_TICKS = 256;
    private static final long FILL_ENERGY = (long) FILL_RATE * FILL_TICKS;
    private static final String FILL = "B03_PORTABLE_POWER_CELL_FILL";

    @GameTest(template=TEMPLATE,timeoutTicks=900)
    public void portablePowerCellEarnedHydrogenFilling(GameTestHelper helper) {
        observeFilling(helper,true);
    }

    @GameTest(template=TEMPLATE,timeoutTicks=900)
    public void portablePowerCellEarnedHelium3Filling(GameTestHelper helper) {
        observeFilling(helper,false);
    }

    private static void observeFilling(GameTestHelper h,boolean hydrogen) {
        var level=h.getLevel();
        var actor=B04FilterTestSupport.player(h,h.absolutePos(new BlockPos(1,1,1)));
        int sourceId=hydrogen?HYDROGEN_EMPTY:HELIUM_EMPTY;
        String path=hydrogen?"machine/battery_box/":"machine/multiblock_processor/";
        var source=BENCH.item(path+sourceId);
        var expectedFilled=BENCH.item(path+(sourceId+1));
        long capacity=hydrogen?3_200_000L:1_024_000_000L;
        var gasId=FluidId.gt6Modern(hydrogen?"hydrogen":"helium_3");
        var gas=BuiltInRegistries.FLUID.get(ResourceLocation.parse(gasId.toString()));
        try {
            BENCH.fixture(BuiltInRegistries.FLUID.getKey(gas).toString().equals(gasId.toString()),"registered exact gas");
            var workbench=BENCH.open(h,actor);
            var before=BENCH.transfer(actor,workbench,hydrogen?hydrogenGrid("plastic",30304):heliumGrid());
            BENCH.fixture(BENCH.matchesResult(workbench,source),"known earned empty cell");
            var earned=BENCH.actualPay(actor,workbench,before,source,Map.of(),9);
            actor.closeContainer();
            var pos=h.absolutePos(new BlockPos(3,1,3));
            var canner=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/basic_processing/"+CANNER));
            level.setBlockAndUpdate(pos,canner.defaultBlockState());
            BENCH.fixture(level.getBlockEntity(pos) instanceof MachineBlockEntity,"registered MV Canner host");
            var host=(MachineBlockEntity)level.getBlockEntity(pos);
            var registries=level.registryAccess();
            var adapter=new ItemStackRecipeAdapter();
            var index=UniversalProcessingRecipeManager.instance().index(registries);
            var inputs=List.of(adapter.toRecipeInput(earned,registries).orElseThrow());
            var matched=index.findMachineDriven(RecipeMapId.gt6Modern("canner"),0,inputs,
                List.of(new FluidVolume(gasId,SOURCE_GAS)),CANNER_PACKET*2L);
            BENCH.fixture(index.findMachineDriven(RecipeMapId.gt6Modern("canner"),0,inputs,
                List.of(new FluidVolume(gasId,SOURCE_GAS-1)),CANNER_PACKET*2L).isEmpty(),"underfilled live source cannot match");
            var recipe=matched.map(value->value.recipe()).orElse(null);
            if(recipe!=null){
                var result=adapter.toMinecraftOutput(recipe.itemOutputs().getFirst(),registries);
                BENCH.fixture(recipe.durationTicks()==FILL_TICKS&&recipe.energy().unitsPerTick()==FILL_RATE
                    &&recipe.fluidInputs().equals(List.of(new FluidVolume(gasId,SOURCE_GAS)))
                    &&recipe.itemOutputs().size()==1&&result.is(expectedFilled.getItem())&&result.getCount()==1,
                    "exact live L1096/1100 fill duration, gas, energy and identity");
            }
            h.startSequence().thenWaitUntil(()->waitFor(host.observedServerTicks()>0,"waiting for live Canner binding"))
                .thenExecute(()->runFilling(h,actor,host,earned,expectedFilled,capacity,gasId,gas,recipe));
        } catch(RuntimeException failure) {
            B04FilterTestSupport.closePlayer(actor);
            throw failure;
        }
    }

    private static void runFilling(GameTestHelper h,ServerPlayer actor,MachineBlockEntity host,
            ItemStack earned,ItemStack expectedFilled,long capacity,FluidId gasId,
            net.minecraft.world.level.material.Fluid gas,UniversalProcessingRecipe recipe) {
        var pos=host.getBlockPos();
        var level=h.getLevel();
        var runtime=host.basicProcessing();
        BENCH.fixture(runtime!=null&&runtime.config().recipeMapId().equals(RecipeMapId.gt6Modern("canner")),"live Canner runtime");
        actor.setPos(pos.getCenter().add(2,0,0));
        actor.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        B04FilterTestSupport.click(actor,pos,Direction.NORTH);
        BENCH.fixture(actor.containerMenu instanceof BasicProcessingMenu,"ordinary Canner menu");
        var menu=(BasicProcessingMenu)actor.containerMenu;
        var expectedEmpty=earned.copy();
        menu.setCarried(earned);
        menu.clicked(0,0,ClickType.PICKUP,actor);
        boolean accepted=menu.getCarried().isEmpty()&&ItemStack.matches(expectedEmpty,menu.getSlot(0).getItem());
        BENCH.fixture(accepted||ItemStack.matches(expectedEmpty,menu.getCarried())&&menu.getSlot(0).getItem().isEmpty(),"exact empty cell cursor or input");
        var inlet=level.getCapability(Capabilities.FluidHandler.BLOCK,pos,Direction.UP);
        BENCH.fixture(inlet!=null,"real Canner fluid inlet");
        int initial=inlet.fill(new FluidStack(gas,SOURCE_GAS-1),FluidAction.EXECUTE);
        int[] admitted={initial};
        long start=host.observedServerTicks();
        var sequence=h.startSequence().thenIdle(68).thenExecute(()->{
            BENCH.fixture(host.observedServerTicks()-start>=64,"natural underfill ticks");
            verifyUnspent(host,menu,expectedEmpty,accepted,initial);
            admitted[0]+=inlet.fill(new FluidStack(gas,2),FluidAction.EXECUTE);
            BENCH.fixture(admitted[0]<=SOURCE_GAS+1,"accounted physical gas admission");
        });
        if(recipe==null){
            sequence.thenIdle(68).thenExecute(()->{
                try {
                    verifyUnspent(host,menu,expectedEmpty,accepted,admitted[0]);
                    System.out.println(FILL+"_SUMMARY gas="+gasId+" supplied="+(SOURCE_GAS+1)+" admitted="+admitted[0]
                        +" gasRetained="+gasAmount(host)+" earnedEmpty=1 inputAdmitted="+accepted
                        +" emptyRetained=1 matched=false energyDebit=0 output=0 result=SOURCE_ACQUISITION_RED");
                    throw new GameTestAssertException("missing live Canner source "+gasId);
                } finally {
                    B04FilterTestSupport.closePlayer(actor);
                }
            }).thenSucceed();
            return;
        }
        var energy=level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,host.facing().getOpposite());
        BENCH.fixture(energy!=null&&energy.energyType().equals(StarterEnergyTypes.ELECTRICITY),"actual rear EU port");
        long[] paid={0},fillStart={0};
        sequence.thenExecute(()->{
            BENCH.fixture(accepted&&admitted[0]==SOURCE_GAS+1,"actual physical fill input and gas admitted");
            fillStart[0]=host.observedServerTicks();
        }).thenWaitUntil(()->{
            if(!menu.getSlot(12).getItem().isEmpty())return;
            if(paid[0]<FILL_ENERGY&&runtime.energyBuffer().storedUnits()<FILL_RATE){
                long before=runtime.energyBuffer().storedUnits();
                var receipt=energy.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,CANNER_PACKET,1),false);
                BENCH.fixture(receipt.acceptedPackets()==1&&!receipt.overcharged()
                    &&runtime.energyBuffer().storedUnits()-before==CANNER_PACKET,"actual MV Canner packet");
                paid[0]+=CANNER_PACKET;
            }
            waitFor(false,"awaiting actual filled cell");
        }).thenExecute(()->{
            BENCH.fixture(host.observedServerTicks()-fillStart[0]>=FILL_TICKS
                &&paid[0]==FILL_ENERGY&&runtime.energyBuffer().storedUnits()==0
                &&menu.getSlot(0).getItem().isEmpty()&&gasAmount(host)==1,"exact 4096 EU / 200000 mB debit and natural duration");
            menu.clicked(12,0,ClickType.PICKUP,actor);
            var result=menu.getCarried();
            BENCH.fixture(result.is(expectedFilled.getItem())&&result.getCount()==1&&menu.getSlot(12).getItem().isEmpty(),"actual filled cell TAKE");
            menu.setCarried(ItemStack.EMPTY);
            menu.clicked(12,0,ClickType.PICKUP,actor);
            BENCH.fixture(menu.getCarried().isEmpty(),"no repeated filled payout");
            actor.closeContainer();
            var destination=h.absolutePos(new BlockPos(5,1,3));
            level.setBlockAndUpdate(destination.below(),Blocks.STONE.defaultBlockState());
            actor.setPos(destination.getCenter().add(0,0,2));
            actor.setItemInHand(InteractionHand.MAIN_HAND,result);
            var hit=new BlockHitResult(destination.below().getCenter().add(0,.5,0),Direction.UP,destination.below(),false);
            BENCH.fixture(result.getItem() instanceof BlockItem block
                &&block.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,result,hit)).consumesAction()
                &&actor.getMainHandItem().isEmpty()&&level.getBlockEntity(destination) instanceof PassiveBatteryBlockEntity,
                "real obtained filled-cell placement and spend");
            var battery=(PassiveBatteryBlockEntity)level.getBlockEntity(destination);
            BENCH.fixture(battery.capacity()==capacity&&battery.energyStored()==capacity,"exact active energy at earned placement");
            System.out.println(FILL+"_SUMMARY gas="+gasId+" earnedEmpty=1 gasPaid="+SOURCE_GAS+" gasRetained=1 paidEU="+paid[0]
                +" activeCapacity="+capacity+" stored="+battery.energyStored()+" repeat=0 result=PASS");
            B04FilterTestSupport.closePlayer(actor);
        }).thenSucceed();
    }

    private static int gasAmount(MachineBlockEntity host) {
        var tank=host.basicProcessing().fluids().inputView();
        int retained=0;
        for(int i=0;i<tank.getTanks();i++)retained+=tank.getFluidInTank(i).getAmount();
        return retained;
    }

    private static void verifyUnspent(MachineBlockEntity host,BasicProcessingMenu menu,
            ItemStack expectedEmpty,boolean accepted,int admitted) {
        var runtime=host.basicProcessing();
        BENCH.fixture(runtime.state().phase()==ProcessingPhase.IDLE&&runtime.energyBuffer().storedUnits()==0,"no active plan or energy debit");
        BENCH.fixture(accepted?ItemStack.matches(expectedEmpty,menu.getSlot(0).getItem()):ItemStack.matches(expectedEmpty,menu.getCarried()),"empty cell retained");
        BENCH.fixture(gasAmount(host)==admitted,"exact admitted gas retained");
        for(int i=12;i<24;i++)BENCH.fixture(menu.getSlot(i).getItem().isEmpty(),"no unpaid output");
    }

    private static void waitFor(boolean condition,String detail) {
        if(!condition)throw new GameTestAssertException(detail);
    }

    private static List<List<ItemStack>> hydrogenSources() {
        var sources=new ArrayList<List<ItemStack>>();
        // Source L1095: each of the two plastic foil keys may independently pay any actual ANY.Plastic form.
        for(String left:PLASTIC_FOILS) {
            for(String right:PLASTIC_FOILS) {
                sources.add(hydrogenGrid(left,right,30304,30304));
            }
        }
        // The circuit4 tag independently accepts four and higher actual registered circuits in each slot.
        // The 4/4 plastic pair is already witnessed by the foil matrix above.
        for(int top:CIRCUITS) {
            for(int bottom:CIRCUITS) {
                if(top==30304&&bottom==30304)continue;
                sources.add(hydrogenGrid("plastic","plastic",top,bottom));
            }
        }
        return List.copyOf(sources);
    }

    private static List<ItemStack> hydrogenGrid(String plastic,int circuit) {
        return hydrogenGrid(plastic,plastic,circuit,circuit);
    }

    private static List<ItemStack> hydrogenGrid(String left,String right,int top,int bottom) {
        var casing=BENCH.typed("aluminium","casing_small");
        return List.of(casing.copy(),component(top),casing.copy(),BENCH.typed(left,"foil"),
            BENCH.typed("platinum","foil"),BENCH.typed(right,"foil"),casing.copy(),component(bottom),casing.copy());
    }

    private static List<ItemStack> heliumGrid() {
        var crystal=BENCH.typed("vibranium","plate_gem_tiny");
        var graphene=BENCH.typed("graphene","foil");
        return List.of(crystal.copy(),component(30502),crystal.copy(),graphene.copy(),component(12105),
            graphene.copy(),crystal.copy(),graphene.copy(),crystal.copy());
    }

    private static ItemStack component(int id) {
        return BENCH.item("standalone_multi_item_technological_"+id);
    }
}
