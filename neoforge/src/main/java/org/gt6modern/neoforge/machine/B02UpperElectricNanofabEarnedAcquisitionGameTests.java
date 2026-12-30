// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.player;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.form;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.bench;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.take;

import java.util.List;
import java.util.Map;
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
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Real paid compact components transfer through survival workbench into an earned Nanofab. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02UpperElectricNanofabEarnedAcquisitionGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B02_UPPER_NANOFAB_EARNED";
    private static final RecipeMapId MAP = RecipeMapId.gt6Modern("nanofab");
    private static final RecipeId RECIPE = RecipeId.gt6Modern("f04/other/nanofab/source_0825");
    private static final int SELECTOR_SLOT = 5;
    private record Source(int id, int nominal, int initialSign) {}

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public void earnedAluminiumElectricNanofabPaysActualGraphenePlate(GameTestHelper helper) {
        verify(helper, new Source(20442,128,1));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public void earnedStainlessSteelElectricNanofabPaysActualGraphenePlate(GameTestHelper helper) {
        verify(helper, new Source(20443,512,-1));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public void earnedChromiumElectricNanofabPaysActualGraphenePlate(GameTestHelper helper) {
        verify(helper, new Source(20444,2048,1));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public void earnedTitaniumElectricNanofabPaysActualGraphenePlate(GameTestHelper helper) {
        verify(helper, new Source(20445,8192,-1));
    }

    private static ItemStack earn(GameTestHelper helper,ServerPlayer actor,int id) {
        int tier=id-20442;
        String[] materials={"aluminium","stainless_steel","chromium","titanium"};
        int[] quad={28353,28703,29003,29253}, single={28350,28700,29000,29250};
        int[] cable={28366,28716,29016,29266};
        var phase=new ItemStack(switch(tier) {case 0->Items.QUARTZ;case 1->Items.EMERALD;
            case 2->Items.ENDER_PEARL;case 3->Items.ENDER_EYE;default->throw new IllegalArgumentException();});
        var plate=form(materials[tier],"plate_curved");
        var circuit=registered(tech(30302+tier));
        var qwire=registered("transport/electric_wire/"+quad[tier]);
        var swire=registered("transport/electric_wire/"+single[tier]);
        var insulated=registered("transport/electric_cable/"+cable[tier]);
        var bench=bench(helper,actor);
        var emitterSource=List.of(qwire,plate,circuit,insulated,phase,plate,circuit,insulated,qwire);
        var sensorSource=List.of(plate,ItemStack.EMPTY,phase,plate,swire,ItemStack.EMPTY,circuit,plate,plate);
        require(emitterSource.stream().allMatch(s->s.getCount()==1)
            && sensorSource.stream().filter(s->!s.isEmpty()).count()==7
            && sensorSource.stream().allMatch(s->s.isEmpty()||s.getCount()==1), "physical compact input fixture missing");
        var emitter=take(actor,bench,tech(12122+tier),emitterSource,Map.of());
        var sensor=take(actor,bench,tech(12142+tier),sensorSource,Map.of());
        require(emitter.getCount()==1 && sensor.getCount()==1,"actual compact workbench payments absent");
        // Supply only the seven other registered fixture parts. Move each actual paid stack from cursor to its source slot.
        var circuit6=registered(tech(30306));
        var other=List.of(registered(tech(11004)),registered(tech(11003)),registered(tech(11005)),ItemStack.EMPTY,
            form(materials[tier],"casing_machine"),ItemStack.EMPTY,circuit6,registered(tech(30504)),circuit6);
        for(int slot=0;slot<9;slot++) {
            require(bench.getSlot(slot+1).getItem().isEmpty(),"paid compact grid not cleared");
            if(slot!=3 && slot!=5) {
                require(other.get(slot).getCount()==1,"supplied Nanofab part missing at "+slot);
                bench.getSlot(slot+1).set(other.get(slot).copy());
            }
        }
        transfer(actor,bench,4,sensor);
        transfer(actor,bench,6,emitter);
        var before=java.util.stream.IntStream.range(1,10).mapToObj(slot->bench.getSlot(slot).getItem().copy()).toList();
        var expected=registered("machine/basic_processing/"+id);
        require(before.stream().allMatch(s->s.getCount()==1) && ItemStack.matches(bench.getSlot(0).getItem(),expected),
            "actual earned component Nanofab preview missing");
        for(int slot=0;slot<9;slot++)require(ItemStack.matches(before.get(slot),bench.getSlot(slot+1).getItem()),
            "preview debited actual earned grid");
        bench.clicked(0,0,ClickType.PICKUP,actor);
        var paid=bench.getCarried();
        require(ItemStack.matches(paid,expected),"actual Nanofab source payment missing");
        bench.setCarried(ItemStack.EMPTY);
        for(int slot=1;slot<=9;slot++)require(bench.getSlot(slot).getItem().isEmpty(),"paid Nanofab part not consumed");
        bench.clicked(0,0,ClickType.PICKUP,actor);
        require(bench.getCarried().isEmpty() && bench.getSlot(0).getItem().isEmpty(),"actual free repeat Nanofab");
        actor.closeContainer();
        System.out.println(MARKER+"_ACQUISITION id="+id+" actualEmitter="+(12122+tier)+" actualSensor="+(12142+tier)
            +" emitterPaidParts=9 sensorPaidParts=7 actualCursorTransfer=true nanofabPaidParts=9 duplicate=0 otherRawFixturesSupplied=true");
        return paid;
    }

    private static void transfer(ServerPlayer actor,CraftingMenu menu,int slot,ItemStack paid) {
        var expected=paid.copy();
        require(menu.getCarried().isEmpty() && menu.getSlot(slot).getItem().isEmpty(),"actual transfer destination occupied");
        menu.setCarried(paid);
        menu.clicked(slot,0,ClickType.PICKUP,actor);
        require(menu.getCarried().isEmpty() && ItemStack.matches(menu.getSlot(slot).getItem(),expected),
            "actual paid compact cursor transfer failed "+slot);
    }
    private static String tech(int id){return "standalone_multi_item_technological_"+id;}
    private static ItemStack registered(String path){
        var key=ResourceLocation.parse("gt6modern:"+path);
        var item=BuiltInRegistries.ITEM.get(key);
        require(item!=Items.AIR && BuiltInRegistries.ITEM.getKey(item).equals(key),"registered source fixture missing "+key);
        return new ItemStack(item);
    }

    private static MachineBlockEntity place(GameTestHelper helper, ServerPlayer actor, BlockPos pos, int id, ItemStack paid) {
        var level = helper.getLevel();
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/basic_processing/" + id)).get();
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2,0,0));
        actor.setYRot(0); actor.setXRot(0);
        require(paid.getCount()==1 && paid.getItem() instanceof BlockItem candidate && candidate.getBlock()==block,
            "earned workbench output is not the actual machine BlockItem");
        actor.setItemInHand(InteractionHand.MAIN_HAND, paid);
        var hit = new BlockHitResult(pos.below().getCenter().add(0,.5,0), Direction.UP, pos.below(), false);
        require(!actor.getAbilities().instabuild && paid.getItem() instanceof BlockItem item
            && item.place(new BlockPlaceContext(actor, InteractionHand.MAIN_HAND, paid, hit)).consumesAction()
            && paid.isEmpty() && actor.getMainHandItem().isEmpty() && level.getBlockState(pos).is(block)
            && level.getBlockEntity(pos) instanceof MachineBlockEntity, "actual earned Nanofab placement failed");
        var host = (MachineBlockEntity) level.getBlockEntity(pos);
        require(host.entry().legacyId() == id && host.basicProcessing() != null, "actual placed Nanofab identity missing");
        return host;
    }

    private static void verify(GameTestHelper helper, Source source) {
        var level = helper.getLevel();
        var actor = player(helper);
        var pos = helper.absolutePos(new BlockPos(3,1,3));
        var machine = earn(helper, actor, source.id());
        var host = place(helper, actor, pos, source.id(), machine);
        var runtime = host.basicProcessing();
        var config = runtime.config();
        int id=source.id(), nominal=source.nominal();
        require(config.recipeMapId().equals(MAP) && config.acceptedEnergyType().equals(StarterEnergyTypes.ELECTRICITY)
            && config.minimumInputUnits() == nominal / 2L && config.recommendedInputUnits() == nominal
            && config.maximumInputUnits() == nominal * 2L && config.efficiencyBasisPoints() == 10000
            && config.parallelLimit() == 1, "actual source Nanofab config differs " + id);
        System.out.println(MARKER + "_PLACED id=" + id + " earnedRegisteredSpent=1 compactEmitterSensorEarned=true suppliedOtherRawInputs=true");

        var rear = host.facing().getOpposite();
        var port = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,rear);
        require(port != null && port.energyType().equals(StarterEnergyTypes.ELECTRICITY), "actual rear EU absent");
        for (var side : Direction.values()) if (side != rear)
            require(level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side) == null, "unexpected energy face " + side);
        var carbon = form("carbon","dust");
        var graphene = form("graphene","plate");
        var plateTag = selector(1);
        require(!carbon.isEmpty() && !graphene.isEmpty(),"physical Nanofab material fixtures absent");
        var reg = level.registryAccess();
        var adapter = new ItemStackRecipeAdapter();
        var index = UniversalProcessingRecipeManager.instance().index(reg);
        var sourceInput = List.of(adapter.toRecipeInput(carbon,reg).orElseThrow());
        var live = index.findMachineDriven(MAP,1,sourceInput,List.of(),nominal * 2L)
            .map(match -> match.recipe()).orElse(null);
        require(live != null && live.id().equals(RECIPE) && live.selector() == 1
            && live.durationTicks() == 256 && live.energy().unitsPerTick() == 16
            && live.energy().energyType().equals(StarterEnergyTypes.ELECTRICITY)
            && live.itemInputs().size() == 1 && live.itemInputs().getFirst().itemCount() == 1
            && live.itemOutputs().size() == 1 && live.outputChances().equals(List.of(10000))
            && live.fluidInputs().isEmpty() && live.fluidOutputs().isEmpty()
            && ItemStack.matches(graphene,adapter.toMinecraftOutput(live.itemOutputs().getFirst(),reg)),
            "actual published L825 Nanofab source missing or differs");
        System.out.println(MARKER + "_SOURCE id=" + id + " actual=" + RECIPE
            + " selector=1 duration=256 rate=16");

        BasicProcessingMenu[] menu={null};
        long[] paid={0}, start={0}, lastTick={0}, progress={0}, natural={0};
        int[] packets={0}, plus={0}, minus={0};
        helper.startSequence().thenIdle(7).thenExecute(() -> {
            actor.setPos(pos.getCenter().add(2,0,0));
            actor.gameMode.useItemOn(actor,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,
                new BlockHitResult(pos.getCenter().add(0,.5,0),Direction.UP,pos,false));
            require(actor.containerMenu instanceof BasicProcessingMenu, "actual earned Nanofab menu missing");
            menu[0]=(BasicProcessingMenu)actor.containerMenu;
            require(insert(menu[0],actor,SELECTOR_SLOT,plateTag), "actual physical plate selector rejected slot5");
            require(insert(menu[0],actor,0,carbon), "actual earned host carbon source rejected");
        }).thenWaitUntil(() -> {
            var state=runtime.state();
            require(state.phase()==ProcessingPhase.PROCESSING && state.selectedRecipeId().orElseThrow().equals(RECIPE),
                "waiting for actual lawful Nanofab plan");
            require(state.batchCount()==1 && state.durationTicks()==256 && state.energyUnitsPerTick()==16
                && state.progressTicks()==0 && runtime.energyBuffer().storedUnits()==0
                && ItemStack.matches(menu[0].getSlot(SELECTOR_SLOT).getItem(),plateTag)
                && outputsEmpty(menu[0]), "actual unpaid Nanofab plan differs");
            start[0]=host.observedServerTicks();lastTick[0]=start[0];
        }).thenWaitUntil(() -> {
            if (ItemStack.matches(menu[0].getSlot(12).getItem(),graphene)) return;
            var state=runtime.state();
            long now=host.observedServerTicks();
            require(state.phase()==ProcessingPhase.PROCESSING && state.progressTicks()>=progress[0]
                && state.progressTicks()-progress[0]<=now-lastTick[0], "Nanofab work did not follow natural host ticks");
            require(ItemStack.matches(menu[0].getSlot(SELECTOR_SLOT).getItem(),plateTag), "source selector changed during work");
            progress[0]=state.progressTicks();lastTick[0]=now;
            if (paid[0]<4096 && runtime.energyBuffer().storedUnits()<16) {
                int sign=packets[0]%2==0 ? source.initialSign() : -source.initialSign();
                long before=runtime.energyBuffer().storedUnits();
                var receipt=port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,(long)nominal*sign,1),false);
                long debit=runtime.energyBuffer().storedUnits()-before;
                require(receipt.acceptedPackets()==1 && !receipt.overcharged() && debit==nominal
                    && runtime.energyBuffer().lastSign()==sign,"actual rated Nanofab payment rejected");
                paid[0]+=debit;packets[0]++;
                if(sign>0)plus[0]++;else minus[0]++;
            }
            require(false,"waiting for actual paid Nanofab output");
        }).thenExecute(() -> {
            long retained=runtime.energyBuffer().storedUnits();
            natural[0]=host.observedServerTicks()-start[0];
            long expectedPackets=(4096L+nominal-1)/nominal;
            long expectedPlus=source.initialSign()>0 ? (expectedPackets+1)/2 : expectedPackets/2;
            require(natural[0]>=256 && runtime.state().phase()==ProcessingPhase.IDLE
                && paid[0]==expectedPackets*nominal && paid[0]-retained==4096
                && packets[0]==expectedPackets && plus[0]==expectedPlus && minus[0]==expectedPackets-expectedPlus,
                "actual source Nanofab work/payment not conserved");
            for(int slot=0;slot<12;slot++) if(slot!=SELECTOR_SLOT)
                require(menu[0].getSlot(slot).getItem().isEmpty(),"actual source input remains at "+slot);
            require(ItemStack.matches(menu[0].getSlot(SELECTOR_SLOT).getItem(),plateTag),"physical tag not preserved");
            for(int slot=13;slot<24;slot++)require(menu[0].getSlot(slot).getItem().isEmpty(),"unexpected source output");
            menu[0].clicked(12,0,ClickType.PICKUP,actor);
            require(ItemStack.matches(menu[0].getCarried(),graphene) && menu[0].getSlot(12).getItem().isEmpty(),"actual graphene payout mismatch");
            var obtained=menu[0].getCarried().copy();menu[0].setCarried(ItemStack.EMPTY);
            menu[0].clicked(12,0,ClickType.PICKUP,actor);
            require(menu[0].getCarried().isEmpty() && outputsEmpty(menu[0]) && actor.getInventory().add(obtained),"duplicate or lost physical graphene");
        }).thenIdle(5).thenExecute(() -> {
            long retained=runtime.energyBuffer().storedUnits();
            require(runtime.state().phase()==ProcessingPhase.IDLE && outputsEmpty(menu[0])
                && retained==paid[0]-4096 && ItemStack.matches(menu[0].getSlot(SELECTOR_SLOT).getItem(),plateTag),
                "repeat or retained physical selector/energy changed");
            System.out.println(MARKER + "_PAID id="+id+" actualSource="+RECIPE+" naturalTicks="+natural[0]
                +" sourceRate=16 sourceDuration=256 paid="+paid[0]+" retained="+retained+" used="+(paid[0]-retained)
                +" packets="+packets[0]+" signs="+plus[0]+"/"+minus[0]
                +" carbonDustConsumed=1 exactPhysicalTagPreserved=true graphenePlate=1 repeat=0 earnedHost=true suppliedOtherRawInputs=true PASS");
            actor.closeContainer();
        }).thenSucceed();
    }

    private static boolean insert(BasicProcessingMenu menu, ServerPlayer actor, int slot, ItemStack input) {
        require(menu.getCarried().isEmpty() && menu.getSlot(slot).getItem().isEmpty(),"actual menu slot/cursor not empty");
        menu.setCarried(input.copy());menu.clicked(slot,0,ClickType.PICKUP,actor);
        boolean admitted=ItemStack.matches(menu.getSlot(slot).getItem(),input);
        require(admitted ? menu.getCarried().isEmpty() : menu.getSlot(slot).getItem().isEmpty()
            && ItemStack.matches(menu.getCarried(),input),"actual menu input mutated");
        if(!admitted)menu.setCarried(ItemStack.EMPTY);
        return admitted;
    }

    private static boolean outputsEmpty(BasicProcessingMenu menu) {
        for(int slot=12;slot<24;slot++)if(!menu.getSlot(slot).getItem().isEmpty())return false;
        return true;
    }

    private static ItemStack selector(int value) {
        var key=ResourceLocation.parse("gt6modern:selector_tag");
        var item=BuiltInRegistries.ITEM.get(key);
        require(item!=Items.AIR && BuiltInRegistries.ITEM.getKey(item).equals(key),"actual physical selector absent");
        var tag=new ItemStack(item);
        tag.set(Gt6DataComponents.SELECTOR_CONFIGURATION.get(),value);
        return tag;
    }

    private static void require(boolean condition, String message) {
        if(!condition)throw new GameTestAssertException(message);
    }
}
