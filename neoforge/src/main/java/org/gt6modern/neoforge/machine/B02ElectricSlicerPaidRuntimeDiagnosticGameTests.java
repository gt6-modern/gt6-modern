// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.player;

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
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Actual supplied five-tier Electric Slicer placement and source runtime; not workbench acquisition. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02ElectricSlicerPaidRuntimeDiagnosticGameTests {
    private static final RecipeId RECIPE = RecipeId.gt6Modern("f04/other_mid/source_0420/paper_grid");
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B02_ELECTRIC_SLICER";
    private record Source(int id, int nominal, int initialSign) {}

    @GameTest(template = TEMPLATE, timeoutTicks = 240)
    public void suppliedGalvanizedSteelElectricSlicerPaysActualPaperGrid(GameTestHelper helper) {
        verify(helper, new Source(20381, 32, 1));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 240)
    public void suppliedAluminiumElectricSlicerPaysActualPaperGrid(GameTestHelper helper) {
        verify(helper, new Source(20382, 128, 1));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 240)
    public void suppliedStainlessSteelElectricSlicerPaysActualPaperGrid(GameTestHelper helper) {
        verify(helper, new Source(20383, 512, -1));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 240)
    public void suppliedChromiumElectricSlicerPaysActualPaperGrid(GameTestHelper helper) {
        verify(helper, new Source(20384, 2048, 1));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 240)
    public void suppliedTitaniumElectricSlicerPaysActualPaperGrid(GameTestHelper helper) {
        verify(helper, new Source(20385, 8192, -1));
    }

    private static void verify(GameTestHelper helper, Source source) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(3, 1, 3));
        var key = ResourceLocation.parse("gt6modern:machine/basic_processing/" + source.id());
        var block = Gt6Blocks.machineBlocks().get(key).get();
        var player = player(helper);
        var stack = new ItemStack(block);
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        player.setPos(pos.getCenter().add(2, 0, 0));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
        require(!player.getAbilities().instabuild && stack.getItem() instanceof BlockItem item
            && item.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit)).consumesAction()
            && player.getMainHandItem().isEmpty() && level.getBlockState(pos).is(block),
            "actual supplied Electric Slicer placement did not spend host");
        verifyPlaced(helper, source, player, pos);
    }

    static void verifyPlaced(GameTestHelper helper, int id, int nominal, int initialSign,
                             ServerPlayer actor, BlockPos pos) {
        verifyPlaced(helper, new Source(id, nominal, initialSign), actor, pos);
    }

    private static void verifyPlaced(GameTestHelper helper, Source source, ServerPlayer player, BlockPos pos) {
        var level = helper.getLevel();
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity, "actual placed Electric Slicer missing");
        var host = (MachineBlockEntity) level.getBlockEntity(pos);
        var runtime = host.basicProcessing();
        int nominal = source.nominal();
        require(host.entry().legacyId() == source.id() && runtime != null, "actual source Slicer runtime missing " + source.id());
        var paper = new ItemStack(Items.PAPER);
        var blade = registered("standalone_multi_item_technological_10902");
        var frame = registered("standalone_multi_item_technological_10900");
        var wrong = new ItemStack(Items.STICK);
        var output = MaterialFormStacks.create(MaterialId.gt6Modern("paper"), "plate_tiny", 9);
        require(!output.isEmpty(), "registered tiny paper plate fixture missing");
        var adapter = new ItemStackRecipeAdapter();
        var reg = level.registryAccess();
        var index = UniversalProcessingRecipeManager.instance().index(reg);
        var recipe = index.findMachineDriven(RecipeMapId.gt6Modern("slicer"), 0,
            List.of(adapter.toRecipeInput(paper, reg).orElseThrow(), adapter.toRecipeInput(blade, reg).orElseThrow()),
            List.of(), nominal * 2L).map(match -> match.recipe()).orElse(null);
        for (var pair : List.of(List.of(paper), List.of(paper, frame), List.of(wrong, blade))) {
            var inputs = pair.stream().map(input -> adapter.toRecipeInput(input, reg).orElseThrow()).toList();
            var unexpected = index.findMachineDriven(RecipeMapId.gt6Modern("slicer"), 0, inputs,
                List.of(), nominal * 2L);
            System.out.println(MARKER + "_NEGATIVE_LOOKUP id=" + source.id() + " inputs=" + pair
                + " match=" + unexpected.map(m -> m.recipe().id().toString()).orElse("NONE"));
            require(unexpected.isEmpty(), "negative fixture matches another actual recipe; coverage blocked");
        }
        System.out.println(MARKER + "_OBSERVED_RECIPE id=" + source.id() + " actualSource="
            + (recipe == null ? "MISSING" : recipe.id()) + " rawDuration=" + (recipe == null ? -1 : recipe.durationTicks())
            + " rawRate=" + (recipe == null ? -1 : recipe.energy().unitsPerTick()));
        // Require the pinned paper-grid source work, not an assumed overclock.
        final long expectedWork = 256, expectedDuration = 16, rate = 16;
        var config = runtime.config();
        System.out.println(MARKER + "_OBSERVED_HOST id=" + source.id() + " actualConfig=" + config);
        require(config.recipeMapId().equals(RecipeMapId.gt6Modern("slicer")) && runtime.recipeSelector() == 0
            && config.acceptedEnergyType().equals(StarterEnergyTypes.ELECTRICITY)
            && config.minimumInputUnits() == nominal / 2 && config.recommendedInputUnits() == nominal
            && config.maximumInputUnits() == nominal * 2L && config.efficiencyBasisPoints() == 10000
            && config.parallelLimit() == 1,
            "source Slicer hardware contract changed " + source.id());

        var facing = level.getBlockState(pos).getValue(HorizontalDirectionalBlock.FACING);
        var rear = facing.getOpposite();
        var port = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, rear);
        require(port != null && port.energyType().equals(StarterEnergyTypes.ELECTRICITY),
            "actual rear source energy port missing");
        for (var side : Direction.values()) if (side != rear)
            require(level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side) == null,
                "wrong energy face " + side);
        for (int sign : new int[]{1, -1}) {
            var sim = port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, (long) nominal * sign, 1), true);
            require(sim.acceptedPackets() == 1 && !sim.overcharged() && runtime.energyBuffer().storedUnits() == 0
                && runtime.energyBuffer().lastSign() == 0, "correct signed simulation rejected or changed energy");
            for (boolean simulate : new boolean[]{true, false}) {
                require(port.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, (long) nominal * sign, 1),
                    simulate).acceptedPackets() == 0
                    && port.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, (long) nominal * sign, 1),
                    simulate).acceptedPackets() == 0
                    && port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, (nominal / 2L - 1) * sign, 1),
                    simulate).acceptedPackets() == 0 && runtime.energyBuffer().storedUnits() == 0
                    && runtime.energyBuffer().lastSign() == 0, "wrong family/undersized signed packets debited");
            }
        }
        System.out.println(MARKER + "_HOST id=" + source.id() + " placementSpent=true rearEU=true nominal=" + nominal
            + " rear=" + rear + " signedSimulation=2/2 wrongFaces=0 wrongKU=0 wrongRU=0 undersizedEU=0 simulationDebit=0");

        BasicProcessingMenu[] menu = {null};
        boolean[] admitted = new boolean[2];
        long[] paid = {0}, startTicks = {0}, lastProgress = {0}, lastTick = {0}, elapsedTicks = {0};
        int[] packets = {0}, positive = {0}, negative = {0};
        var sequence = helper.startSequence().thenIdle(7).thenExecute(() -> {
            player.setPos(pos.getCenter().add(2,0,0));
            player.gameMode.useItemOn(player,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,
                new BlockHitResult(pos.getCenter().add(0,.5,0),Direction.UP,pos,false));
            require(player.containerMenu instanceof BasicProcessingMenu,"actual survival Slicer menu did not open");
            menu[0] = (BasicProcessingMenu) player.containerMenu;
            admitted[0] = insert(menu[0], player, 0, paper);
        }).thenIdle(4).thenExecute(() -> {
            requireIdleUnpaid(runtime.state().phase(), runtime.state().selectedRecipeId().isEmpty(),
                runtime.energyBuffer().storedUnits(), menu[0]);
            require(admitted[0] && ItemStack.matches(menu[0].getSlot(0).getItem(), paper),
                "legal paper not admitted or missing blade consumed paper");
            admitted[1] = insert(menu[0], player, 1, frame);
        }).thenIdle(4).thenExecute(() -> {
            requireIdleUnpaid(runtime.state().phase(), runtime.state().selectedRecipeId().isEmpty(),
                runtime.energyBuffer().storedUnits(), menu[0]);
            removeUnchanged(menu[0], player, 1, frame, admitted[1]);
            removeUnchanged(menu[0], player, 0, paper, admitted[0]);
            admitted[0] = insert(menu[0], player, 0, wrong);
            admitted[1] = insert(menu[0], player, 1, blade);
        }).thenIdle(4).thenExecute(() -> {
            requireIdleUnpaid(runtime.state().phase(), runtime.state().selectedRecipeId().isEmpty(),
                runtime.energyBuffer().storedUnits(), menu[0]);
            removeUnchanged(menu[0], player, 0, wrong, admitted[0]);
            removeUnchanged(menu[0], player, 1, blade, admitted[1]);
            System.out.println(MARKER + "_NEGATIVE id=" + source.id()
                + " missingBladeNoDebit=true wrongFrameNoDebit=true wrongPaperNoDebit=true wrongFacePort=false"
                + " wrongFamilyPackets=0 undersizedPackets=0");
            admitted[0] = insert(menu[0], player, 0, paper);
            admitted[1] = insert(menu[0], player, 1, blade);
            System.out.println(MARKER + "_LEGAL_ADMISSION id=" + source.id() + " paper=" + admitted[0] + " blade=" + admitted[1]);
        });
        if (recipe == null) {
            sequence.thenIdle(8).thenExecute(() -> {
                requireIdleUnpaid(runtime.state().phase(), runtime.state().selectedRecipeId().isEmpty(),
                    runtime.energyBuffer().storedUnits(), menu[0]);
                removeUnchanged(menu[0], player, 0, paper, admitted[0]);
                removeUnchanged(menu[0], player, 1, blade, admitted[1]);
                System.out.println(MARKER + "_SOURCE_MISSING id=" + source.id() + " actualLegalInputsUnchanged=true");
                require(false, "actual source L420 missing; legal paper/grid remained unpaid and unchanged");
            }).thenSucceed();
            return;
        }
        sequence.thenWaitUntil(()->{
            var actual = runtime.state();
            System.out.println(MARKER + "_OBSERVED_PLAN id=" + source.id() + " actualPlan=" + actual);
            require(recipe.id().equals(RECIPE)&&recipe.durationTicks()==16&&recipe.energy().unitsPerTick()==16
                &&recipe.itemInputs().size()==2&&recipe.itemInputs().get(0).itemCount()==1
                &&recipe.itemInputs().get(1).itemCount()==0&&recipe.itemOutputs().size()==1
                &&recipe.energy().energyType().equals(StarterEnergyTypes.ELECTRICITY)
                &&recipe.fluidInputs().isEmpty()&&recipe.fluidOutputs().isEmpty()
                &&recipe.outputChances().equals(List.of(10000))
                &&ItemStack.matches(output,adapter.toMinecraftOutput(recipe.itemOutputs().getFirst(),reg)),
                "actual loaded source L420 contract changed");
            require(admitted[0] && admitted[1], "actual legal paper/grid admission rejected");
            var plan=runtime.state();
            require(plan.phase()==ProcessingPhase.PROCESSING,"waiting actual source Slicer plan");
            require(plan.selectedRecipeId().orElseThrow().equals(RECIPE)&&plan.batchCount()==1
                &&plan.durationTicks()==expectedDuration&&plan.energyUnitsPerTick()==rate
                &&plan.progressTicks()==0&&runtime.energyBuffer().storedUnits()==0,"wrong unpaid source plan "+plan);
            require(outputsEmpty(menu[0]),"unpaid source Slicer produced output");
            startTicks[0]=host.observedServerTicks();lastTick[0]=startTicks[0];
            System.out.println(MARKER + "_PLAN id="+source.id()+" selected="+plan.selectedRecipeId().orElseThrow()
                +" duration="+plan.durationTicks()+" rate="+plan.energyUnitsPerTick()+" efficiency=10000"
                +" expectedSourceWork="+expectedWork+" batch="+plan.batchCount());
        }).thenWaitUntil(()->{
            var active=runtime.state();
            if(ItemStack.matches(menu[0].getSlot(12).getItem(),output))return;
            long now=host.observedServerTicks();
            require(active.phase()==ProcessingPhase.PROCESSING&&active.progressTicks()>=lastProgress[0]
                &&active.progressTicks()-lastProgress[0]<=now-lastTick[0],"source progression exceeded natural host ticks");
            lastProgress[0]=active.progressTicks();lastTick[0]=now;
            if (paid[0] < expectedWork && runtime.energyBuffer().storedUnits() < rate) {
                int sign = packets[0] % 2 == 0 ? source.initialSign() : -source.initialSign();
                long before = runtime.energyBuffer().storedUnits();
                var receipt = port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, (long) nominal * sign, 1), false);
                long debit = runtime.energyBuffer().storedUnits() - before;
                require(receipt.acceptedPackets() == 1 && !receipt.overcharged() && debit == nominal
                    && runtime.energyBuffer().lastSign() == sign, "actual rated signed rear packet rejected or counted incorrectly");
                paid[0] += debit;
                packets[0]++;
                if (sign > 0) positive[0]++; else negative[0]++;
            }
            require(false,"waiting actual source Slicer output");
        }).thenExecute(()->{
            long retained=runtime.energyBuffer().storedUnits();
            long elapsed=host.observedServerTicks()-startTicks[0];
            elapsedTicks[0] = elapsed;
            long expectedPackets = (expectedWork + nominal - 1) / nominal;
            long expectedPaid = expectedPackets * nominal;
            long expectedPositive = source.initialSign() > 0 ? (expectedPackets + 1) / 2 : expectedPackets / 2;
            System.out.println(MARKER + "_OBSERVED_PAYMENT id=" + source.id() + " naturalTicks=" + elapsed
                + " paid=" + paid[0] + " retained=" + retained + " packets=" + packets[0]
                + " plus/minus=" + positive[0] + "/" + negative[0]);
            require(elapsed >= expectedDuration && runtime.state().phase() == ProcessingPhase.IDLE
                && paid[0] == expectedPaid && retained == expectedPaid - expectedWork
                && packets[0] == expectedPackets && positive[0] == expectedPositive
                && negative[0] == expectedPackets - expectedPositive && paid[0]-retained==expectedWork,
                "actual signed source work/time not conserved");
            require(menu[0].getSlot(0).getItem().isEmpty() && ItemStack.matches(menu[0].getSlot(1).getItem(), blade),
                "actual paper consumption or exact Grid Blade retention failed");
            for(int i=2;i<12;i++)require(menu[0].getSlot(i).getItem().isEmpty(),"unexpected input remained "+i);
            for(int i=13;i<24;i++)require(menu[0].getSlot(i).getItem().isEmpty(),"unexpected output "+i);
            menu[0].clicked(12,0,ClickType.PICKUP,player);
            require(ItemStack.matches(menu[0].getCarried(),output)&&menu[0].getSlot(12).getItem().isEmpty(),"wrong actual paid output");
            var obtained=menu[0].getCarried().copy();menu[0].setCarried(ItemStack.EMPTY);
            menu[0].clicked(12,0,ClickType.PICKUP,player);
            require(menu[0].getCarried().isEmpty()&&outputsEmpty(menu[0])&&player.getInventory().add(obtained),"duplicate/lost source output");
        }).thenIdle(5).thenExecute(() -> {
            long retained = runtime.energyBuffer().storedUnits();
            require(runtime.state().phase() == ProcessingPhase.IDLE && outputsEmpty(menu[0])
                && retained == paid[0] - expectedWork && ItemStack.matches(menu[0].getSlot(1).getItem(), blade), "unexpected repeat processing or excess energy loss");
            System.out.println(MARKER + "_PAID id=" + source.id() + " actualSource=" + RECIPE
                + " naturalTicks=" + elapsedTicks[0] + " sourceDuration=" + expectedDuration
                + " sourceRate=" + rate + " energyFamily=EU paid=" + paid[0] + " retained=" + retained
                + " used=" + (paid[0] - retained) + " rearPackets=" + packets[0]
                + " positive/negative=" + positive[0] + "/" + negative[0]
                + " consumedPaper=1 retainedGridBlade10902=1 actualTinyPaperPlates=9 duplicate=0 PASS");
            player.closeContainer();
        }).thenSucceed();
    }

    private static boolean insert(BasicProcessingMenu menu, ServerPlayer actor, int slot, ItemStack input) {
        require(menu.getCarried().isEmpty() && menu.getSlot(slot).getItem().isEmpty(), "source slot/cursor not empty");
        menu.setCarried(input.copy());
        menu.clicked(slot, 0, ClickType.PICKUP, actor);
        boolean admitted = ItemStack.matches(menu.getSlot(slot).getItem(), input);
        require(admitted ? menu.getCarried().isEmpty() :
            menu.getSlot(slot).getItem().isEmpty() && ItemStack.matches(menu.getCarried(), input),
            "actual source input changed or duplicated " + slot);
        if (!admitted) menu.setCarried(ItemStack.EMPTY);
        return admitted;
    }

    private static void removeUnchanged(BasicProcessingMenu menu, ServerPlayer actor, int slot, ItemStack input, boolean admitted) {
        if (admitted) {
            require(ItemStack.matches(menu.getSlot(slot).getItem(), input), "invalid source input consumed");
            menu.clicked(slot, 0, ClickType.PICKUP, actor);
            require(ItemStack.matches(menu.getCarried(), input) && menu.getSlot(slot).getItem().isEmpty(),
                "invalid source input return mismatch");
            menu.setCarried(ItemStack.EMPTY);
        } else require(menu.getSlot(slot).getItem().isEmpty() && menu.getCarried().isEmpty(), "rejected input entered inventory");
    }

    private static void requireIdleUnpaid(ProcessingPhase phase, boolean noSelectedRecipe, long stored, BasicProcessingMenu menu) {
        require(phase == ProcessingPhase.IDLE && noSelectedRecipe && stored == 0 && outputsEmpty(menu),
            "missing/wrong paper grid paid or produced output");
    }

    private static ItemStack registered(String path) {
        var key = ResourceLocation.parse("gt6modern:" + path);
        var item = BuiltInRegistries.ITEM.get(key);
        require(item != Items.AIR && BuiltInRegistries.ITEM.getKey(item).equals(key), "registered source item absent " + key);
        return new ItemStack(item);
    }
    private static boolean outputsEmpty(BasicProcessingMenu menu) {
        for(int i=12;i<24;i++)if(!menu.getSlot(i).getItem().isEmpty())return false;
        return true;
    }
    private static void require(boolean condition,String message){if(!condition)throw new GameTestAssertException(message);}
}
