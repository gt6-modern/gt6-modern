// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.player;
import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.require;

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
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Actual paid supplied electric Loom hosts; no workbench acquisition claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02ElectricLoomPaidRuntimeDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B02_ELECTRIC_LOOM_RUNTIME";
    private static final RecipeMapId MAP = RecipeMapId.gt6Modern("loom");
    private static final RecipeId SOURCE = RecipeId.gt6Modern("f04/vanilla_fixed/source_0744/loom");
    private static final long SOURCE_RATE = 16, SOURCE_DURATION = 16, PAID_DURATION = 32, REQUIRED = 512;

    @GameTest(template = TEMPLATE, timeoutTicks = 240)
    public void suppliedGalvanizedSteelElectricLoomPaysActualWhiteWool(GameTestHelper helper) {
        supplied(helper, 20361, 32);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 240)
    public void suppliedAluminiumElectricLoomPaysActualWhiteWool(GameTestHelper helper) {
        supplied(helper, 20362, 128);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 240)
    public void suppliedStainlessSteelElectricLoomPaysActualWhiteWool(GameTestHelper helper) {
        supplied(helper, 20363, 512);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 240)
    public void suppliedChromiumElectricLoomPaysActualWhiteWool(GameTestHelper helper) {
        supplied(helper, 20364, 2048);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 240)
    public void suppliedTitaniumElectricLoomPaysActualWhiteWool(GameTestHelper helper) {
        supplied(helper, 20365, 8192);
    }

    private static void supplied(GameTestHelper helper, int id, int nominal) {
        var actor = player(helper);
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(3, 1, 3));
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/basic_processing/" + id)).get();
        var stack = new ItemStack(block);
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2, 0, 0));
        actor.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
        require(stack.getItem() instanceof BlockItem item
            && item.place(new BlockPlaceContext(actor, InteractionHand.MAIN_HAND, stack, hit)).consumesAction()
            && actor.getMainHandItem().isEmpty() && level.getBlockState(pos).is(block), "actual supplied placement did not spend host");
        verifyPlaced(helper, id, nominal, actor, pos);
    }

    private static void verifyPlaced(GameTestHelper helper, int id, int nominal, ServerPlayer actor, BlockPos pos) {
        var level = helper.getLevel();
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity, "actual placed loom missing");
        var host = (MachineBlockEntity) level.getBlockEntity(pos);
        var runtime = host.basicProcessing();
        require(host.entry().legacyId() == id && runtime != null && !actor.getAbilities().instabuild,
            "actual source host identity mismatch");
        var config = runtime.config();
        require(config.recipeMapId().equals(MAP) && runtime.recipeSelector() == 0
            && config.acceptedEnergyType().equals(StarterEnergyTypes.ELECTRICITY)
            && config.minimumInputUnits() == nominal / 2 && config.recommendedInputUnits() == nominal
            && config.maximumInputUnits() == nominal * 2L && config.efficiencyBasisPoints() == 5000
            && config.parallelLimit() == 1, "actual electric loom source tier/efficiency differs");
        var facing = level.getBlockState(pos).getValue(HorizontalDirectionalBlock.FACING);
        var clockwise = facing.getClockWise();
        var counterclockwise = facing.getCounterClockWise();
        var left = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, clockwise);
        var right = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, counterclockwise);
        require(left != null && right != null && left.energyType().equals(StarterEnergyTypes.ELECTRICITY)
            && right.energyType().equals(StarterEnergyTypes.ELECTRICITY), "actual relative lateral EU unavailable");
        for (var side : Direction.values()) {
            if (side != clockwise && side != counterclockwise) {
                require(level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side) == null,
                    "unexpected source EU side " + side);
            }
        }
        for (var port : List.of(left, right)) {
            for (int sign : new int[]{1, -1}) {
                var simulation = port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, (long) nominal * sign, 1), true);
                require(simulation.acceptedPackets() == 1 && !simulation.overcharged()
                    && runtime.energyBuffer().storedUnits() == 0 && runtime.energyBuffer().lastSign() == 0,
                    "real lateral signed simulation mutated or rejected input");
            }
            require(port.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, nominal, 1), false).acceptedPackets() == 0
                && port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, nominal / 2 - 1, 1), false).acceptedPackets() == 0
                && runtime.energyBuffer().storedUnits() == 0 && runtime.energyBuffer().lastSign() == 0,
                "real wrong family or undersized packet changed energy");
        }
        System.out.println(MARKER + "_HOST id=" + id + " placementSpent=true facing=" + facing
            + " left/right=" + clockwise + "/" + counterclockwise + " nominal=" + nominal + " efficiency=5000"
            + " signedSimulation=4/4 wrongFaces=0 wrongRU=0 undersizedEU=0 simulationDebit=0");
        var reg = level.registryAccess();
        var adapter = new ItemStackRecipeAdapter();
        var legal = new ItemStack(Items.STRING, 4);
        var wrong = new ItemStack(Items.STRING, 3);
        var output = new ItemStack(Items.WHITE_WOOL);
        var index = UniversalProcessingRecipeManager.instance().index(reg);
        var live = index.findMachineDriven(MAP, 0, List.of(adapter.toRecipeInput(legal, reg).orElseThrow()), List.of(), nominal * 2L);
        var invalid = index.findMachineDriven(MAP, 0, List.of(adapter.toRecipeInput(wrong, reg).orElseThrow()), List.of(), nominal * 2L);
        System.out.println(MARKER + "_LOOKUP id=" + id + " actualSource=" + live.map(m -> m.recipe().id().toString()).orElse("NONE")
            + " wrongCount=" + invalid.map(m -> m.recipe().id().toString()).orElse("NONE"));
        var recipe = live.map(m -> m.recipe()).orElse(null);

        BasicProcessingMenu[] menu = {null};
        boolean[] wrongAdmitted = {false}, validAdmitted = {false};
        long[] paid = {0}, start = {0}, lastTick = {0}, lastProgress = {0};
        int[] packets = {0}, positive = {0}, negative = {0}, leftPackets = {0}, rightPackets = {0};
        var sequence = helper.startSequence().thenIdle(5).thenExecute(() -> {
            actor.setPos(pos.getCenter().add(2, 0, 0));
            actor.gameMode.useItemOn(actor, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false));
            require(actor.containerMenu instanceof BasicProcessingMenu, "actual electric loom menu absent");
            menu[0] = (BasicProcessingMenu) actor.containerMenu;
            require(runtime.state().phase() == ProcessingPhase.IDLE && runtime.energyBuffer().storedUnits() == 0
                && outputsEmpty(menu[0]), "empty source fixture produced or paid");
            wrongAdmitted[0] = insert(menu[0], actor, wrong);
        }).thenIdle(5).thenExecute(() -> {
            require(invalid.isEmpty() && runtime.state().phase() == ProcessingPhase.IDLE
                && runtime.state().selectedRecipeId().isEmpty() && runtime.energyBuffer().storedUnits() == 0
                && outputsEmpty(menu[0]), "wrong source count generated selected plan, payment or payout");
            removeUnchanged(menu[0], actor, wrong, wrongAdmitted[0]);
            System.out.println(MARKER + "_WRONG id=" + id + " string3Admitted=" + wrongAdmitted[0]
                + " actualInputUnchanged=true selectedPlan=NONE noDebit=true actualPayout=0");
            validAdmitted[0] = insert(menu[0], actor, legal);
        });
        if (recipe == null) {
            sequence.thenIdle(5).thenExecute(() -> {
                require(runtime.state().phase() == ProcessingPhase.IDLE && runtime.state().selectedRecipeId().isEmpty()
                    && runtime.energyBuffer().storedUnits() == 0 && outputsEmpty(menu[0]), "unexpected runtime plan without source match");
                removeUnchanged(menu[0], actor, legal, validAdmitted[0]);
                System.out.println(MARKER + "_ABSENT id=" + id + " string4Admitted=" + validAdmitted[0]
                    + " actualInputUnchanged=true selectedPlan=NONE noDebit=true actualPayout=0 result=RED");
                require(false, "actual live loom source absent " + id);
            }).thenSucceed();
            return;
        }

        sequence.thenWaitUntil(() -> {
            require(wrongAdmitted[0] && validAdmitted[0], "actual registered string fixture not admitted");
            require(recipe.id().equals(SOURCE) && recipe.recipeMapId().equals(MAP) && recipe.selector() == 0
                && recipe.durationTicks() == SOURCE_DURATION && recipe.energy().unitsPerTick() == SOURCE_RATE
                && recipe.energy().energyType().equals(StarterEnergyTypes.KINETIC_ROTATION)
                && recipe.itemInputs().size() == 1 && recipe.itemInputs().getFirst().itemCount() == 4
                && recipe.itemOutputs().size() == 1 && recipe.outputChances().equals(List.of(10000))
                && recipe.fluidInputs().isEmpty() && recipe.fluidOutputs().isEmpty()
                && ItemStack.matches(output, adapter.toMinecraftOutput(recipe.itemOutputs().getFirst(), reg)),
                "live recipe not exact pinned source");
            var plan = runtime.state();
            require(plan.phase() == ProcessingPhase.PROCESSING, "waiting actual unpaid loom plan");
            require(plan.selectedRecipeId().orElseThrow().equals(SOURCE) && plan.batchCount() == 1
                && plan.durationTicks() == PAID_DURATION && plan.energyUnitsPerTick() == SOURCE_RATE
                && plan.progressTicks() == 0 && runtime.energyBuffer().storedUnits() == 0 && outputsEmpty(menu[0]),
                "actual efficiency-scaled plan differs " + plan);
            start[0] = host.observedServerTicks();
            lastTick[0] = start[0];
            System.out.println(MARKER + "_PLAN id=" + id + " source=" + SOURCE + " catalogueFamily=RU actualFamily=EU"
                + " rawDuration=" + SOURCE_DURATION + " actualDuration=" + PAID_DURATION + " rate=" + SOURCE_RATE);
        }).thenWaitUntil(() -> {
            if (ItemStack.matches(output, menu[0].getSlot(12).getItem())) return;
            var active = runtime.state();
            long now = host.observedServerTicks();
            require(active.phase() == ProcessingPhase.PROCESSING && active.progressTicks() >= lastProgress[0]
                && active.progressTicks() - lastProgress[0] <= now - lastTick[0], "actual source progression exceeded natural ticks");
            lastProgress[0] = active.progressTicks();
            lastTick[0] = now;
            if (paid[0] < REQUIRED && runtime.energyBuffer().storedUnits() < SOURCE_RATE) {
                boolean useLeft = nominal < 512 ? packets[0] % 2 == 0 : id == 20364;
                int sign = useLeft ? 1 : -1;
                Gt6EnergyHandler port = useLeft ? left : right;
                long before = runtime.energyBuffer().storedUnits();
                var receipt = port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, (long) nominal * sign, 1), false);
                long debit = runtime.energyBuffer().storedUnits() - before;
                require(receipt.acceptedPackets() == 1 && !receipt.overcharged() && debit == nominal
                    && runtime.energyBuffer().lastSign() == sign, "rated signed packet rejected or counted incorrectly");
                paid[0] += debit;
                packets[0]++;
                if (sign > 0) positive[0]++; else negative[0]++;
                if (useLeft) leftPackets[0]++; else rightPackets[0]++;
            }
            require(false, "waiting natural paid electric loom output");
        }).thenExecute(() -> {
            long elapsed = host.observedServerTicks() - start[0];
            long retained = runtime.energyBuffer().storedUnits();
            long expectedPaid = ((REQUIRED + nominal - 1) / nominal) * nominal;
            require(runtime.state().phase() == ProcessingPhase.IDLE && elapsed >= PAID_DURATION
                && paid[0] == expectedPaid && paid[0] - retained == REQUIRED && packets[0] == expectedPaid / nominal,
                "actual source efficiency/payment mismatch " + id);
            require(nominal < 512 ? positive[0] == negative[0] && leftPackets[0] == rightPackets[0]
                : (id == 20364 ? positive[0] == 1 && leftPackets[0] == 1 : negative[0] == 1 && rightPackets[0] == 1),
                "actual intended signed source side use changed");
            for (int slot = 0; slot < 12; slot++) require(menu[0].getSlot(slot).getItem().isEmpty(), "unpaid source ingredient");
            for (int slot = 13; slot < 24; slot++) require(menu[0].getSlot(slot).getItem().isEmpty(), "unexpected extra output");
            menu[0].clicked(12, 0, ClickType.PICKUP, actor);
            require(ItemStack.matches(menu[0].getCarried(), output) && menu[0].getSlot(12).getItem().isEmpty(), "actual source payout incorrect");
            var earned = menu[0].getCarried().copy();
            menu[0].setCarried(ItemStack.EMPTY);
            menu[0].clicked(12, 0, ClickType.PICKUP, actor);
            require(menu[0].getCarried().isEmpty() && outputsEmpty(menu[0]) && actor.getInventory().add(earned)
                && actor.getInventory().countItem(Items.WHITE_WOOL) == 1, "source duplicate or missing payout");
            System.out.println(MARKER + "_PAID id=" + id + " recipe=" + SOURCE + " naturalTicks=" + elapsed
                + " sourceRate=" + SOURCE_RATE + " paidEU=" + paid[0] + " retainedEU=" + retained
                + " usedEU=" + (paid[0] - retained) + " positive/negative=" + positive[0] + "/" + negative[0]
                + " left/rightPackets=" + leftPackets[0] + "/" + rightPackets[0]
                + " consumed=string4 actualOutput=white_wool1 duplicate=0 PASS");
        }).thenIdle(5).thenExecute(() -> {
            require(runtime.state().phase() == ProcessingPhase.IDLE && outputsEmpty(menu[0]), "source output repeated after idle");
            actor.closeContainer();
        }).thenSucceed();
    }

    private static boolean insert(BasicProcessingMenu menu, ServerPlayer actor, ItemStack input) {
        require(menu.getCarried().isEmpty() && menu.getSlot(0).getItem().isEmpty(), "actual source slot/cursor not empty");
        menu.setCarried(input.copy());
        menu.clicked(0, 0, ClickType.PICKUP, actor);
        boolean admitted = ItemStack.matches(menu.getSlot(0).getItem(), input);
        require(admitted ? menu.getCarried().isEmpty()
            : menu.getSlot(0).getItem().isEmpty() && ItemStack.matches(menu.getCarried(), input), "source input mutated");
        if (!admitted) menu.setCarried(ItemStack.EMPTY);
        return admitted;
    }

    private static void removeUnchanged(BasicProcessingMenu menu, ServerPlayer actor, ItemStack input, boolean admitted) {
        if (admitted) {
            require(ItemStack.matches(menu.getSlot(0).getItem(), input), "wrong source input consumed");
            menu.clicked(0, 0, ClickType.PICKUP, actor);
            require(ItemStack.matches(menu.getCarried(), input) && menu.getSlot(0).getItem().isEmpty(), "wrong source return mismatch");
            menu.setCarried(ItemStack.EMPTY);
        } else require(menu.getSlot(0).getItem().isEmpty() && menu.getCarried().isEmpty(), "rejected input entered inventory");
    }

    private static boolean outputsEmpty(BasicProcessingMenu menu) {
        for (int slot = 12; slot < 24; slot++) if (!menu.getSlot(slot).getItem().isEmpty()) return false;
        return true;
    }
}
