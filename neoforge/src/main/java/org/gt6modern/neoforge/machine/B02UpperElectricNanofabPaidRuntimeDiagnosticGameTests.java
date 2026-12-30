// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.player;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.form;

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

/** Supplied registered upper Nanofabs, independent from their physical workbench acquisition. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02UpperElectricNanofabPaidRuntimeDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B02_UPPER_NANOFAB_RUNTIME";
    private static final RecipeMapId MAP = RecipeMapId.gt6Modern("nanofab");
    private static final RecipeId RECIPE = RecipeId.gt6Modern("f04/other/nanofab/source_0825");
    private static final int SELECTOR_SLOT = 5;
    private static final int WRONG_SELECTOR = 24;
    private record Source(int id, int nominal, int initialSign) {}

    @GameTest(template = TEMPLATE, timeoutTicks = 600)
    public void suppliedAluminiumElectricNanofabPaysActualGraphenePlate(GameTestHelper helper) {
        verify(helper, new Source(20442,128,1));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 600)
    public void suppliedStainlessSteelElectricNanofabPaysActualGraphenePlate(GameTestHelper helper) {
        verify(helper, new Source(20443,512,-1));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 600)
    public void suppliedChromiumElectricNanofabPaysActualGraphenePlate(GameTestHelper helper) {
        verify(helper, new Source(20444,2048,1));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 600)
    public void suppliedTitaniumElectricNanofabPaysActualGraphenePlate(GameTestHelper helper) {
        verify(helper, new Source(20445,8192,-1));
    }

    private static MachineBlockEntity place(GameTestHelper helper, ServerPlayer actor, BlockPos pos, int id) {
        var level = helper.getLevel();
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/basic_processing/" + id)).get();
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2,0,0));
        actor.setYRot(0); actor.setXRot(0);
        var supplied = new ItemStack(block);
        actor.setItemInHand(InteractionHand.MAIN_HAND, supplied);
        var hit = new BlockHitResult(pos.below().getCenter().add(0,.5,0), Direction.UP, pos.below(), false);
        require(!actor.getAbilities().instabuild && supplied.getItem() instanceof BlockItem item
            && item.place(new BlockPlaceContext(actor, InteractionHand.MAIN_HAND, supplied, hit)).consumesAction()
            && supplied.isEmpty() && actor.getMainHandItem().isEmpty() && level.getBlockState(pos).is(block)
            && level.getBlockEntity(pos) instanceof MachineBlockEntity, "actual supplied Nanofab placement fixture failed");
        var host = (MachineBlockEntity) level.getBlockEntity(pos);
        require(host.entry().legacyId() == id && host.basicProcessing() != null, "actual placed Nanofab identity missing");
        return host;
    }

    private static void verify(GameTestHelper helper, Source source) {
        var level = helper.getLevel();
        var actor = player(helper);
        var pos = helper.absolutePos(new BlockPos(3,1,3));
        var host = place(helper, actor, pos, source.id());
        var runtime = host.basicProcessing();
        var config = runtime.config();
        int id=source.id(), nominal=source.nominal();
        require(config.recipeMapId().equals(MAP) && config.acceptedEnergyType().equals(StarterEnergyTypes.ELECTRICITY)
            && config.minimumInputUnits() == nominal / 2L && config.recommendedInputUnits() == nominal
            && config.maximumInputUnits() == nominal * 2L && config.efficiencyBasisPoints() == 10000
            && config.parallelLimit() == 1, "actual source Nanofab config differs " + id);
        System.out.println(MARKER + "_PLACED id=" + id + " suppliedRegisteredSpent=1 upstreamEarned=false");

        var rear = host.facing().getOpposite();
        var port = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,rear);
        require(port != null && port.energyType().equals(StarterEnergyTypes.ELECTRICITY), "actual rear EU absent");
        for (var side : Direction.values()) if (side != rear)
            require(level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side) == null, "unexpected energy face " + side);
        for (int sign : new int[]{1,-1}) {
            var quote = port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,(long) nominal * sign,1),true);
            require(quote.acceptedPackets() == 1 && !quote.overcharged()
                && runtime.energyBuffer().storedUnits() == 0 && runtime.energyBuffer().lastSign() == 0,
                "rated simulation changed stored EU or sign");
            for (boolean simulate : new boolean[]{true,false}) {
                require(port.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH,(long) nominal * sign,1),simulate).acceptedPackets() == 0
                    && port.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,(long) nominal * sign,1),simulate).acceptedPackets() == 0
                    && port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,(nominal / 2L - 1) * sign,1),simulate).acceptedPackets() == 0
                    && runtime.energyBuffer().storedUnits() == 0 && runtime.energyBuffer().lastSign() == 0,
                    "wrong family/undersized input debited");
            }
        }
        var carbon = form("carbon","dust");
        var graphene = form("graphene","plate");
        var wrong = new ItemStack(Items.STICK);
        var wrongTag = selector(WRONG_SELECTOR);
        var plateTag = selector(1);
        require(!carbon.isEmpty() && !graphene.isEmpty(),"physical Nanofab material fixtures absent");
        var reg = level.registryAccess();
        var adapter = new ItemStackRecipeAdapter();
        var index = UniversalProcessingRecipeManager.instance().index(reg);
        var sourceInput = List.of(adapter.toRecipeInput(carbon,reg).orElseThrow());
        var live = index.findMachineDriven(MAP,1,sourceInput,List.of(),nominal * 2L)
            .map(match -> match.recipe()).orElse(null);
        require(index.findMachineDriven(MAP,WRONG_SELECTOR,sourceInput,List.of(),nominal * 2L).isEmpty(),
            "wrong physical selector resolves a legitimate recipe; fixture coverage blocked");
        require(live != null && live.id().equals(RECIPE) && live.selector() == 1
            && live.durationTicks() == 256 && live.energy().unitsPerTick() == 16
            && live.energy().energyType().equals(StarterEnergyTypes.ELECTRICITY)
            && live.itemInputs().size() == 1 && live.itemInputs().getFirst().itemCount() == 1
            && live.itemOutputs().size() == 1 && live.outputChances().equals(List.of(10000))
            && live.fluidInputs().isEmpty() && live.fluidOutputs().isEmpty()
            && ItemStack.matches(graphene,adapter.toMinecraftOutput(live.itemOutputs().getFirst(),reg)),
            "actual published L825 Nanofab source missing or differs");
        System.out.println(MARKER + "_SOURCE id=" + id + " actual=" + RECIPE
            + " selector=1 duration=256 rate=16 wrongSelectorLookup=NONE");

        BasicProcessingMenu[] menu={null};
        boolean[] wrongAdmitted={false};
        long[] paid={0}, start={0}, lastTick={0}, progress={0}, natural={0};
        int[] packets={0}, plus={0}, minus={0};
        helper.startSequence().thenIdle(7).thenExecute(() -> {
            actor.setPos(pos.getCenter().add(2,0,0));
            actor.gameMode.useItemOn(actor,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,
                new BlockHitResult(pos.getCenter().add(0,.5,0),Direction.UP,pos,false));
            require(actor.containerMenu instanceof BasicProcessingMenu, "actual supplied Nanofab menu missing");
            menu[0]=(BasicProcessingMenu)actor.containerMenu;
            require(insert(menu[0], actor, SELECTOR_SLOT, wrongTag), "actual wrong physical selector cannot enter slot5");
            require(insert(menu[0], actor, 0, carbon), "actual carbon source rejected");
        }).thenIdle(5).thenExecute(() -> {
            idle(runtime, menu[0], WRONG_SELECTOR, wrongTag);
            require(ItemStack.matches(menu[0].getSlot(0).getItem(),carbon), "wrong selector consumed carbon");
            remove(menu[0],actor,0,carbon,true);
            remove(menu[0],actor,SELECTOR_SLOT,wrongTag,true);
            require(insert(menu[0],actor,SELECTOR_SLOT,plateTag), "actual plate selector rejected slot5");
            wrongAdmitted[0]=insert(menu[0],actor,0,wrong);
        }).thenIdle(5).thenExecute(() -> {
            idle(runtime,menu[0],1,plateTag);
            remove(menu[0],actor,0,wrong,wrongAdmitted[0]);
            require(insert(menu[0],actor,0,carbon),"legal source carbon rejected after wrong input");
            System.out.println(MARKER + "_NEGATIVE id=" + id
                + " wrongSelectorCarbonNoDebit=true wrongItemNoDebit=true wrongEnergyFaceNoDebit=true "
                + "wrongFamilyNoDebit=true undersizedNoDebit=true");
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
                +" carbonDustConsumed=1 exactPhysicalTagPreserved=true graphenePlate=1 repeat=0 suppliedHost=true PASS");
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

    private static void remove(BasicProcessingMenu menu, ServerPlayer actor, int slot, ItemStack input, boolean admitted) {
        if (admitted) {
            require(ItemStack.matches(menu.getSlot(slot).getItem(),input),"actual unpaid physical input debited");
            menu.clicked(slot,0,ClickType.PICKUP,actor);
            require(ItemStack.matches(menu.getCarried(),input) && menu.getSlot(slot).getItem().isEmpty(),"actual returned physical input mismatch");
            menu.setCarried(ItemStack.EMPTY);
        } else require(menu.getSlot(slot).getItem().isEmpty() && menu.getCarried().isEmpty(),"rejected input changed");
    }

    private static void idle(BasicProcessingMachineRuntime runtime, BasicProcessingMenu menu, int expectedSelector, ItemStack tag) {
        require(runtime.state().phase()==ProcessingPhase.IDLE && runtime.state().selectedRecipeId().isEmpty()
            && runtime.energyBuffer().storedUnits()==0 && runtime.recipeSelector()==expectedSelector
            && ItemStack.matches(menu.getSlot(SELECTOR_SLOT).getItem(),tag) && outputsEmpty(menu),
            "unpaid wrong Nanofab source debited or produced output");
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
