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

/** Actual paid supplied electric Sifter hosts; no workbench acquisition claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02ElectricSifterPaidRuntimeDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B02_ELECTRIC_SIFTER_RUNTIME";
    private static final RecipeMapId MAP = RecipeMapId.gt6Modern("sifting");
    private static final RecipeId SOURCE = RecipeId.gt6Modern("forming/handlers_62/copper");
    private static final long SOURCE_RATE = 16, SOURCE_DURATION = 1536, PAID_DURATION = 3072, REQUIRED = 49152;

    @GameTest(template = TEMPLATE, timeoutTicks = 4000)
    public void suppliedGalvanizedSteelElectricSifterPaysActualCopperDust(GameTestHelper helper) {
        supplied(helper, 20371, 32);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 4000)
    public void suppliedAluminiumElectricSifterPaysActualCopperDust(GameTestHelper helper) {
        supplied(helper, 20372, 128);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 4000)
    public void suppliedStainlessSteelElectricSifterPaysActualCopperDust(GameTestHelper helper) {
        supplied(helper, 20373, 512);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 4000)
    public void suppliedChromiumElectricSifterPaysActualCopperDust(GameTestHelper helper) {
        supplied(helper, 20374, 2048);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 4000)
    public void suppliedTitaniumElectricSifterPaysActualCopperDust(GameTestHelper helper) {
        supplied(helper, 20375, 8192);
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
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity, "actual placed sifter missing");
        var host = (MachineBlockEntity) level.getBlockEntity(pos);
        var runtime = host.basicProcessing();
        require(host.entry().legacyId() == id && runtime != null && !actor.getAbilities().instabuild,
            "actual source host identity mismatch");
        var config = runtime.config();
        require(config.recipeMapId().equals(MAP) && runtime.recipeSelector() == 0
            && config.acceptedEnergyType().equals(StarterEnergyTypes.ELECTRICITY)
            && config.minimumInputUnits() == nominal / 2 && config.recommendedInputUnits() == nominal
            && config.maximumInputUnits() == nominal * 2L && config.efficiencyBasisPoints() == 5000
            && config.parallelLimit() == 1, "actual electric sifter source tier/efficiency differs");
        var facing = level.getBlockState(pos).getValue(HorizontalDirectionalBlock.FACING);
        var rear = facing.getOpposite();
        var port = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, rear);
        require(port != null && port.energyType().equals(StarterEnergyTypes.ELECTRICITY), "actual rear EU unavailable");
        for (var side : Direction.values()) {
            if (side != rear) require(level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side) == null,
                "unexpected source EU side " + side);
        }
        for (int sign : new int[]{1, -1}) {
            var simulation = port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, (long) nominal * sign, 1), true);
            require(simulation.acceptedPackets() == 1 && !simulation.overcharged()
                && runtime.energyBuffer().storedUnits() == 0 && runtime.energyBuffer().lastSign() == 0,
                "real rear signed simulation mutated or rejected input");
        }
        for (boolean simulate : new boolean[]{true, false}) {
            require(port.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, nominal, 1), simulate).acceptedPackets() == 0
                && port.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, nominal, 1), simulate).acceptedPackets() == 0
                && port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, nominal / 2 - 1, 1), simulate).acceptedPackets() == 0
                && runtime.energyBuffer().storedUnits() == 0 && runtime.energyBuffer().lastSign() == 0,
                "real wrong family or undersized packet changed energy");
        }
        System.out.println(MARKER + "_HOST id=" + id + " placementSpent=true facing=" + facing
            + " rear=" + rear + " nominal=" + nominal + " efficiency=5000"
            + " signedSimulation=2/2 wrongFaces=0 wrongKU=0 wrongRU=0 undersizedEU=0 simulationDebit=0");
        var reg = level.registryAccess();
        var adapter = new ItemStackRecipeAdapter();
        var legal = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "pebbles", 1);
        var wrong = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 1);
        var output = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "dust", 3);
        require(!legal.isEmpty() && !wrong.isEmpty() && !output.isEmpty(), "registered copper source fixture missing");
        var index = UniversalProcessingRecipeManager.instance().index(reg);
        var live = index.findMachineDriven(MAP, 0, List.of(adapter.toRecipeInput(legal, reg).orElseThrow()), List.of(), nominal * 2L);
        var invalid = index.findMachineDriven(MAP, 0, List.of(adapter.toRecipeInput(wrong, reg).orElseThrow()), List.of(), nominal * 2L);
        System.out.println(MARKER + "_LOOKUP id=" + id + " actualSource=" + live.map(m -> m.recipe().id().toString()).orElse("NONE")
            + " wrongIngot=" + invalid.map(m -> m.recipe().id().toString()).orElse("NONE"));
        var recipe = live.map(m -> m.recipe()).orElse(null);
        if (recipe != null) System.out.println(MARKER + "_LIVE id=" + id + " actualSource=" + recipe.id()
            + " duration=" + recipe.durationTicks() + " rate=" + recipe.energy().unitsPerTick()
            + " energyFamily=" + recipe.energy().energyType());

        BasicProcessingMenu[] menu = {null};
        boolean[] wrongAdmitted = {false}, validAdmitted = {false};
        long[] paid = {0}, start = {0}, lastTick = {0}, lastProgress = {0}, reportedProgress = {0};
        int[] packets = {0}, positive = {0}, negative = {0};
        var sequence = helper.startSequence().thenIdle(5).thenExecute(() -> {
            actor.setPos(pos.getCenter().add(2, 0, 0));
            actor.gameMode.useItemOn(actor, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                new BlockHitResult(pos.getCenter().add(0, .5, 0), Direction.UP, pos, false));
            require(actor.containerMenu instanceof BasicProcessingMenu, "actual electric sifter menu absent");
            menu[0] = (BasicProcessingMenu) actor.containerMenu;
            require(runtime.state().phase() == ProcessingPhase.IDLE && runtime.energyBuffer().storedUnits() == 0
                && outputsEmpty(menu[0]), "empty source fixture produced or paid");
            wrongAdmitted[0] = insert(menu[0], actor, wrong);
        }).thenIdle(5).thenExecute(() -> {
            require(invalid.isEmpty() && runtime.state().phase() == ProcessingPhase.IDLE
                && runtime.state().selectedRecipeId().isEmpty() && runtime.energyBuffer().storedUnits() == 0
                && outputsEmpty(menu[0]), "wrong source item generated selected plan, payment or payout");
            removeUnchanged(menu[0], actor, wrong, wrongAdmitted[0]);
            System.out.println(MARKER + "_WRONG id=" + id + " copperIngotAdmitted=" + wrongAdmitted[0]
                + " actualInputUnchanged=true selectedPlan=NONE noDebit=true actualPayout=0");
            validAdmitted[0] = insert(menu[0], actor, legal);
        });
        if (recipe == null) {
            sequence.thenIdle(5).thenExecute(() -> {
                require(runtime.state().phase() == ProcessingPhase.IDLE && runtime.state().selectedRecipeId().isEmpty()
                    && runtime.energyBuffer().storedUnits() == 0 && outputsEmpty(menu[0]), "unexpected runtime plan without source match");
                removeUnchanged(menu[0], actor, legal, validAdmitted[0]);
                System.out.println(MARKER + "_ABSENT id=" + id + " copperPebblesAdmitted=" + validAdmitted[0]
                    + " actualInputUnchanged=true selectedPlan=NONE noDebit=true actualPayout=0 result=RED");
                require(false, "actual live sifter source absent " + id);
            }).thenSucceed();
            return;
        }

        sequence.thenWaitUntil(() -> require(runtime.state().phase() == ProcessingPhase.PROCESSING,
            "waiting actual unpaid sifter plan")).thenExecute(() -> {
            require(validAdmitted[0], "actual copper pebbles source fixture not admitted");
            require(recipe.id().equals(SOURCE) && recipe.recipeMapId().equals(MAP) && recipe.selector() == 0
                && recipe.durationTicks() == SOURCE_DURATION && recipe.energy().unitsPerTick() == SOURCE_RATE
                && recipe.energy().energyType().equals(StarterEnergyTypes.KINETIC_PUSH)
                && recipe.itemInputs().size() == 1 && recipe.itemInputs().getFirst().itemCount() == 1
                && recipe.itemOutputs().size() == 1 && recipe.outputChances().equals(List.of(10000))
                && recipe.fluidInputs().isEmpty() && recipe.fluidOutputs().isEmpty()
                && ItemStack.matches(output, adapter.toMinecraftOutput(recipe.itemOutputs().getFirst(), reg)),
                "live recipe not exact pinned source");
            var plan = runtime.state();
            System.out.println(MARKER + "_OBSERVED_PLAN id=" + id + " actualPlan=" + plan);
            require(plan.phase() == ProcessingPhase.PROCESSING && plan.selectedRecipeId().orElseThrow().equals(SOURCE) && plan.batchCount() == 1
                && plan.durationTicks() == PAID_DURATION && plan.energyUnitsPerTick() == SOURCE_RATE
                && plan.progressTicks() == 0 && runtime.energyBuffer().storedUnits() == 0 && outputsEmpty(menu[0]),
                "actual efficiency-scaled plan differs " + plan);
            start[0] = host.observedServerTicks();
            lastTick[0] = start[0];
            System.out.println(MARKER + "_PLAN id=" + id + " source=" + SOURCE + " catalogueFamily=KU actualFamily=EU"
                + " rawDuration=" + SOURCE_DURATION + " actualDuration=" + PAID_DURATION + " rate=" + SOURCE_RATE);
        }).thenWaitUntil(() -> {
            if (ItemStack.matches(output, menu[0].getSlot(12).getItem())) return;
            var active = runtime.state();
            long now = host.observedServerTicks();
            require(active.phase() == ProcessingPhase.PROCESSING && active.progressTicks() >= lastProgress[0]
                && active.progressTicks() - lastProgress[0] <= now - lastTick[0], "actual source progression exceeded natural ticks");
            lastProgress[0] = active.progressTicks();
            lastTick[0] = now;
            if (active.progressTicks() - reportedProgress[0] >= 256) {
                reportedProgress[0] = active.progressTicks();
                System.out.println(MARKER + "_PROGRESS id=" + id + " naturalTicks=" + (now - start[0])
                    + " progress=" + reportedProgress[0] + " paidEU=" + paid[0]
                    + " retainedEU=" + runtime.energyBuffer().storedUnits() + " packets=" + packets[0]);
            }
            if (paid[0] < REQUIRED && runtime.energyBuffer().storedUnits() < SOURCE_RATE) {
                int sign = packets[0] % 2 == 0 ? 1 : -1;
                long before = runtime.energyBuffer().storedUnits();
                var receipt = port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, (long) nominal * sign, 1), false);
                long debit = runtime.energyBuffer().storedUnits() - before;
                require(receipt.acceptedPackets() == 1 && !receipt.overcharged() && debit == nominal
                    && runtime.energyBuffer().lastSign() == sign, "rated signed packet rejected or counted incorrectly");
                paid[0] += debit;
                packets[0]++;
                if (sign > 0) positive[0]++; else negative[0]++;
            }
            require(false, "waiting natural paid electric sifter output");
        }).thenExecute(() -> {
            long elapsed = host.observedServerTicks() - start[0];
            long retained = runtime.energyBuffer().storedUnits();
            require(runtime.state().phase() == ProcessingPhase.IDLE && elapsed >= PAID_DURATION
                && paid[0] == REQUIRED && retained == 0 && packets[0] == REQUIRED / nominal,
                "actual source efficiency/payment mismatch " + id);
            require(positive[0] == negative[0] && positive[0] + negative[0] == packets[0],
                "actual alternating signed rear packet count changed");
            for (int slot = 0; slot < 12; slot++) require(menu[0].getSlot(slot).getItem().isEmpty(), "unpaid source ingredient");
            for (int slot = 13; slot < 24; slot++) require(menu[0].getSlot(slot).getItem().isEmpty(), "unexpected extra output");
            menu[0].clicked(12, 0, ClickType.PICKUP, actor);
            require(ItemStack.matches(menu[0].getCarried(), output) && menu[0].getSlot(12).getItem().isEmpty(), "actual source payout incorrect");
            var earned = menu[0].getCarried().copy();
            menu[0].setCarried(ItemStack.EMPTY);
            menu[0].clicked(12, 0, ClickType.PICKUP, actor);
            require(menu[0].getCarried().isEmpty() && outputsEmpty(menu[0]) && actor.getInventory().add(earned)
                && actor.getInventory().countItem(output.getItem()) == 3, "source duplicate or missing payout");
            System.out.println(MARKER + "_PAID id=" + id + " recipe=" + SOURCE + " naturalTicks=" + elapsed
                + " sourceRate=" + SOURCE_RATE + " paidEU=" + paid[0] + " retainedEU=" + retained
                + " usedEU=" + (paid[0] - retained) + " positive/negative=" + positive[0] + "/" + negative[0]
                + " rearPackets=" + packets[0] + " consumed=copper_pebbles1 actualOutput=copper_dust3 duplicate=0 PASS");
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
