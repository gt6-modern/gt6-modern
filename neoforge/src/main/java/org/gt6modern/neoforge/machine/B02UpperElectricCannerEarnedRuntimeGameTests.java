// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.*;

import java.util.ArrayList;
import java.util.HashMap;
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
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Real acquired upper Canners and independent lawful L401 processing, not the separate fluid-boundary correction. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02UpperElectricCannerEarnedRuntimeGameTests {
    private static final RecipeId RECIPE = RecipeId.gt6Modern("b02/advanced/source_0401/helium_neon_laser");
    private static final RecipeMapId MAP = RecipeMapId.gt6Modern("canner");
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B02_UPPER_CANNER_EARNED_RUNTIME";
    private record Source(int id, int nominal, int initialSign) {}
    private static final List<String> TIERS = List.of("stainless_steel", "chromium", "titanium");
    private static final List<Integer> CABLES = List.of(28716, 29016, 29266);
    private static final List<Integer> WIRES = List.of(28352, 28403, 28404);
    private static final List<String> MAGNETS = List.of("steel_magnetic", "neodymium_magnetic", "neodymium_magnetic");

    @GameTest(template = TEMPLATE, timeoutTicks = 460)
    public void earnedStainlessSteelElectricCannerPaysActualHeliumNeonLaser(GameTestHelper helper) {
        verify(helper, new Source(20163, 512, -1));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 460)
    public void earnedChromiumElectricCannerPaysActualHeliumNeonLaser(GameTestHelper helper) {
        verify(helper, new Source(20164, 2048, 1));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 460)
    public void earnedTitaniumElectricCannerPaysActualHeliumNeonLaser(GameTestHelper helper) {
        verify(helper, new Source(20165, 8192, -1));
    }

    private static MachineBlockEntity place(GameTestHelper helper, ServerPlayer actor, BlockPos pos, int id, ItemStack acquired) {
        var level = helper.getLevel();
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/basic_processing/" + id)).get();
        // Clear only the test template's target cell; the machine itself is always a paid survival placement.
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2, 0, 0));
        var stack = acquired;
        require(ItemStack.matches(stack,new ItemStack(block)), "exact earned Canner payout missing");
        actor.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
        require(!actor.getAbilities().instabuild && stack.getItem() instanceof BlockItem item
            && item.place(new BlockPlaceContext(actor, InteractionHand.MAIN_HAND, stack, hit)).consumesAction()
            && stack.isEmpty() && actor.getMainHandItem().isEmpty() && level.getBlockState(pos).is(block)
            && level.getBlockEntity(pos) instanceof MachineBlockEntity, "actual earned Canner placement did not spend physical payout");
        var host = (MachineBlockEntity) level.getBlockEntity(pos);
        require(host.entry().legacyId() == id && host.basicProcessing() != null, "actual placed Canner identity missing");
        System.out.println(MARKER + "_PLACED id=" + id + " actualEarnedPhysicalPayoutSpent=1");
        return host;
    }

    private static void verify(GameTestHelper helper, Source source) {
        var level = helper.getLevel();
        var actor = player(helper);
        var pos = helper.absolutePos(new BlockPos(3, 1, 3));
        var acquired = earnCanner(helper, actor, source.id()-20163);
        var host = place(helper, actor, pos, source.id(), acquired);
        var runtime = host.basicProcessing();
        var config = runtime.config();
        int id = source.id(), nominal = source.nominal();
        require(config.recipeMapId().equals(MAP) && runtime.recipeSelector() == 0
            && config.acceptedEnergyType().equals(StarterEnergyTypes.ELECTRICITY)
            && config.minimumInputUnits() == nominal / 2 && config.recommendedInputUnits() == nominal
            && config.maximumInputUnits() == nominal * 2L && config.efficiencyBasisPoints() == 10000
            && config.parallelLimit() == 1, "actual source Canner tier/config mismatch " + id);

        var gas = CompleteFluidCatalog.loadDefault().resolveLegacyName("heliumneon").orElseThrow().id();
        var platform = BuiltInRegistries.FLUID.get(ResourceLocation.parse(gas.toString()));
        var one = new FluidStack(platform, 1);
        require(!one.isEmpty(), "registered helium-neon fixture missing");
        var top = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.UP);
        require(top != null && amount(runtime.fluids().inputView(), one) == 0,
            "lawful top Canner inlet or fresh fixture absent");
        // This product proves the known lawful top path only. The independently observed fluid-side
        // and input-capacity defects remain in the separate #1091 diagnostic until source correction.
        var rear = host.facing().getOpposite();
        var port = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, rear);
        require(port != null && port.energyType().equals(StarterEnergyTypes.ELECTRICITY), "actual rear EU missing");
        for (var side : Direction.values()) if (side != rear) {
            require(level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side) == null,
                "unexpected energy face " + side);
        }
        for (int sign : new int[]{1,-1}) {
            var simulated = port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, (long) nominal * sign, 1), true);
            require(simulated.acceptedPackets() == 1 && !simulated.overcharged()
                && runtime.energyBuffer().storedUnits() == 0 && runtime.energyBuffer().lastSign() == 0,
                "rated signed simulation debited or rejected");
            for (boolean simulate : new boolean[]{true,false}) {
                require(port.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, (long) nominal * sign, 1), simulate).acceptedPackets() == 0
                    && port.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, (long) nominal * sign, 1), simulate).acceptedPackets() == 0
                    && port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, (nominal / 2L - 1) * sign, 1), simulate).acceptedPackets() == 0
                    && runtime.energyBuffer().storedUnits() == 0 && runtime.energyBuffer().lastSign() == 0,
                    "wrong family or undersized signed packet debited");
            }
        }
        var input = registered("standalone_multi_item_technological_11000");
        var output = registered("standalone_multi_item_technological_11006");
        var wrong = new ItemStack(Items.STICK);
        var reg = level.registryAccess();
        var adapter = new ItemStackRecipeAdapter();
        var index = UniversalProcessingRecipeManager.instance().index(reg);
        var sourceInput = List.of(adapter.toRecipeInput(input,reg).orElseThrow());
        var live = index.findMachineDriven(MAP, 0, sourceInput, List.of(new FluidVolume(gas,1000)), nominal*2L)
            .map(match -> match.recipe()).orElse(null);
        var wrongGas = index.findMachineDriven(MAP, 0, sourceInput, List.of(new FluidVolume(StarterFluids.WATER,1000)), nominal*2L);
        System.out.println(MARKER + "_SOURCE id=" + id + " actual=" + (live == null ? "MISSING" : live.id())
            + " wrongGasLookup=" + wrongGas.map(match -> match.recipe().id().toString()).orElse("NONE")
            + " wrongGasNotFilled=true");
        require(wrongGas.isEmpty(), "wrong gas fixture matches another legitimate source; coverage blocked");
        require(live != null && live.id().equals(RECIPE) && live.durationTicks() == 128
            && live.energy().energyType().equals(StarterEnergyTypes.ELECTRICITY) && live.energy().unitsPerTick() == 16
            && live.itemInputs().size() == 1 && live.itemInputs().getFirst().itemCount() == 1
            && live.fluidInputs().equals(List.of(new FluidVolume(gas,1000))) && live.fluidOutputs().isEmpty()
            && live.itemOutputs().size() == 1 && live.outputChances().equals(List.of(10000))
            && ItemStack.matches(output, adapter.toMinecraftOutput(live.itemOutputs().getFirst(),reg)),
            "actual L401 source missing or differs");

        BasicProcessingMenu[] menu = {null};
        boolean[] admitted = {false};
        long[] paid = {0}, start = {0}, lastTick = {0}, progress = {0}, natural = {0};
        int[] packets = {0}, plus = {0}, minus = {0};
        var sequence = helper.startSequence().thenIdle(7).thenExecute(() -> {
            actor.setPos(pos.getCenter().add(2,0,0));
            actor.gameMode.useItemOn(actor, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                new BlockHitResult(pos.getCenter().add(0,.5,0), Direction.UP, pos, false));
            require(actor.containerMenu instanceof BasicProcessingMenu, "lawful real Canner menu did not open");
            menu[0] = (BasicProcessingMenu) actor.containerMenu;
            require(insert(menu[0], actor, input), "actual legal empty laser component rejected");
        }).thenIdle(5).thenExecute(() -> {
            idle(runtime, menu[0], one, 0);
            require(ItemStack.matches(menu[0].getSlot(0).getItem(), input), "no-gas source input changed");
            require(top.fill(one.copyWithAmount(999), FluidAction.SIMULATE) == 999
                && amount(runtime.fluids().inputView(), one) == 0, "legal top gas simulation changed tank");
            require(top.fill(one.copyWithAmount(999), FluidAction.EXECUTE) == 999
                && amount(runtime.fluids().inputView(), one) == 999, "actual top 999mB admission failed");
        }).thenIdle(5).thenExecute(() -> {
            idle(runtime, menu[0], one, 999);
            require(ItemStack.matches(menu[0].getSlot(0).getItem(), input), "insufficient gas source item changed");
            remove(menu[0], actor, input, true);
            admitted[0] = insert(menu[0], actor, wrong);
            require(top.fill(one.copyWithAmount(2), FluidAction.EXECUTE) == 2
                && amount(runtime.fluids().inputView(), one) == 1001, "actual top addition failed");
        }).thenIdle(5).thenExecute(() -> {
            idle(runtime, menu[0], one, 1001);
            remove(menu[0], actor, wrong, admitted[0]);
            require(insert(menu[0], actor, input), "legal source component rejected after wrong input");
            System.out.println(MARKER + "_NEGATIVE id=" + id
                + " missingGasNoDebit=true wrongItemWith1001mBNoDebit=true insufficient999mBNoDebit=true"
                + " wrongEnergyFaceNoDebit=true wrongFamilyNoDebit=true undersizedNoDebit=true");
        }).thenWaitUntil(() -> {
            var state = runtime.state();
            require(state.phase() == ProcessingPhase.PROCESSING, "waiting on actual legal Canner plan");
            require(state.selectedRecipeId().orElseThrow().equals(RECIPE) && state.batchCount() == 1
                && state.durationTicks() == 128 && state.energyUnitsPerTick() == 16 && state.progressTicks() == 0
                && runtime.energyBuffer().storedUnits() == 0 && outputsEmpty(menu[0]), "actual unpaid Canner plan differs");
            start[0] = host.observedServerTicks(); lastTick[0] = start[0];
        }).thenWaitUntil(() -> {
            if (ItemStack.matches(menu[0].getSlot(12).getItem(), output)) return;
            var state = runtime.state();
            long now = host.observedServerTicks();
            require(state.phase() == ProcessingPhase.PROCESSING && state.progressTicks() >= progress[0]
                && state.progressTicks() - progress[0] <= now - lastTick[0], "Canner work did not follow natural host ticks");
            progress[0] = state.progressTicks(); lastTick[0] = now;
            if (paid[0] < 2048 && runtime.energyBuffer().storedUnits() < 16) {
                int sign = packets[0] % 2 == 0 ? source.initialSign() : -source.initialSign();
                long before = runtime.energyBuffer().storedUnits();
                var receipt = port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, (long) nominal * sign, 1), false);
                long debit = runtime.energyBuffer().storedUnits() - before;
                require(receipt.acceptedPackets() == 1 && !receipt.overcharged() && debit == nominal
                    && runtime.energyBuffer().lastSign() == sign, "actual rated rear Canner payment rejected");
                paid[0] += debit; packets[0]++;
                if (sign > 0) plus[0]++; else minus[0]++;
            }
            require(false, "waiting for actual legal paid Canner output");
        }).thenExecute(() -> {
            long retained = runtime.energyBuffer().storedUnits();
            natural[0] = host.observedServerTicks() - start[0];
            long expectedPackets = (2048L + nominal - 1) / nominal;
            long expectedPlus = source.initialSign() > 0 ? (expectedPackets + 1) / 2 : expectedPackets / 2;
            require(natural[0] >= 128 && runtime.state().phase() == ProcessingPhase.IDLE
                && paid[0] == expectedPackets * nominal && paid[0] - retained == 2048
                && packets[0] == expectedPackets && plus[0] == expectedPlus && minus[0] == expectedPackets - expectedPlus,
                "actual source Canner work/payment not conserved");
            require(amount(runtime.fluids().inputView(), one) == 1, "actual typed helium-neon debit was not 1000mB");
            for (int slot=0;slot<12;slot++) require(menu[0].getSlot(slot).getItem().isEmpty(), "source Canner input remains");
            for (int slot=13;slot<24;slot++) require(menu[0].getSlot(slot).getItem().isEmpty(), "unexpected output");
            menu[0].clicked(12,0,ClickType.PICKUP,actor);
            require(ItemStack.matches(menu[0].getCarried(),output) && menu[0].getSlot(12).getItem().isEmpty(), "real output payout mismatch");
            var obtained = menu[0].getCarried().copy(); menu[0].setCarried(ItemStack.EMPTY);
            menu[0].clicked(12,0,ClickType.PICKUP,actor);
            require(menu[0].getCarried().isEmpty() && outputsEmpty(menu[0]) && actor.getInventory().add(obtained),
                "duplicate/lost actual source output");
        }).thenIdle(5).thenExecute(() -> {
            long retained = runtime.energyBuffer().storedUnits();
            require(runtime.state().phase() == ProcessingPhase.IDLE && outputsEmpty(menu[0])
                && retained == paid[0] - 2048 && amount(runtime.fluids().inputView(), one) == 1,
                "unwanted repeat or retained gas/energy changed");
            System.out.println(MARKER + "_PAID id=" + id + " actualSource=" + RECIPE + " naturalTicks=" + natural[0]
                + " sourceRate=16 sourceDuration=128 energyFamily=EU paid=" + paid[0] + " retained=" + retained
                + " used=" + (paid[0]-retained) + " packets=" + packets[0] + " signs=" + plus[0] + "/" + minus[0]
                + " input11000Consumed=1 heliumNeonPaid=1000 heliumNeonRetained=1 output11006=1 repeat=0 PAID_RUNTIME_PASS");
            System.out.println(MARKER + "_SUMMARY id=" + id + " earnedLawfulRuntime=PASS fluidBoundaryNotClaimed=true");
            actor.closeContainer();
        });
        sequence.thenSucceed();
    }

    private static ItemStack earnCanner(GameTestHelper helper, ServerPlayer actor, int tier) {
        require(tier >= 0 && tier < 3 && !actor.getAbilities().instabuild, "actual upper survival workbench fixture");
        var menu = bench(helper, actor);
        int id = 20163 + tier, motorId = 12003 + tier, pumpId = 12023 + tier;
        String material = TIERS.get(tier);
        var first = earnPump(actor, menu, tier);
        var second = earnPump(actor, menu, tier);
        var expectedPump = registered(techPath(pumpId));
        require(first != second && ItemStack.matches(first, expectedPump) && ItemStack.matches(second, expectedPump),
            "two independently paid compact Pumps missing");
        var pipe = registered("transport/fluid_pipe/" + (26162 + tier));
        var canner = earnWithComponents(actor, menu, "machine/basic_processing/" + id,
            List.of(tool(actor,"iron_wrench"),pipe,tool(actor,"iron_hardhammer"),ItemStack.EMPTY,
                form(material,"casing_machine"),ItemStack.EMPTY,registered(techPath(30303 + tier)),
                pipe,registered("transport/electric_cable/" + CABLES.get(tier))),
            Map.of(3,first,5,second),Map.of(0,800,2,400));
        actor.closeContainer();
        System.out.println(MARKER + "_CHAIN id=" + id + " independentlyPaidMotors=2x" + motorId
            + " paidMotorParts=18 paidPumps=2x" + pumpId + " earnedPumpTransfers=2 consumedPumps=2"
            + " otherCannerParts=5 wrenchWear=800 hammerWear=400 actualPayout=1 duplicate=0");
        return canner;
    }

    private static ItemStack earnPump(ServerPlayer actor, CraftingMenu menu, int tier) {
        String material = TIERS.get(tier);
        int motorId = 12003 + tier, pumpId = 12023 + tier;
        var cable = registered("transport/electric_cable/" + CABLES.get(tier));
        var wire = registered("transport/electric_wire/" + WIRES.get(tier));
        var rod = form(material,"stick");
        var magnet = form(MAGNETS.get(tier),"stick");
        var curved = form(material,"plate_curved");
        var motor = take(actor,menu,techPath(motorId),
            List.of(cable,wire,rod,wire,magnet,wire,curved,wire,cable),Map.of());
        require(ItemStack.matches(motor,registered(techPath(motorId))),"actual paid Motor missing");
        var screw = form(material,"screw");
        var rubber = form("rubber","ring");
        var pump = earnWithComponents(actor,menu,techPath(pumpId),
            List.of(screw,form(material,"rotor"),rubber,tool(actor,"iron_screwdriver"),curved,
                tool(actor,"iron_wrench"),rubber,ItemStack.EMPTY,screw),
            Map.of(7,motor),Map.of(3,400,5,800));
        System.out.println(MARKER + "_PUMP motor=" + motorId + " exactPaidMotorTransferAndConsumption=true"
            + " pump=" + pumpId + " otherPhysicalParts=6 screwdriverWear=400 wrenchWear=800"
            + " existingB04Source=true payout=1 duplicate=0 PASS");
        return pump;
    }

    /** Fill earned slots solely by live cursor transfers; snapshots below are comparisons, never input copies. */
    private static ItemStack earnWithComponents(ServerPlayer actor, CraftingMenu menu, String path,
                                                List<ItemStack> grid, Map<Integer, ItemStack> earned,
                                                Map<Integer, Integer> costs) {
        require(grid.size() == 9 && !earned.isEmpty() && menu.getCarried().isEmpty(), "invalid earned grid");
        var expectedInputs = new ArrayList<ItemStack>();
        for (int slot = 0; slot < 9; slot++) {
            require(menu.getSlot(slot + 1).getItem().isEmpty(), "previous paid input remained");
            if (earned.containsKey(slot)) {
                var part = earned.get(slot);
                require(grid.get(slot).isEmpty() && !part.isEmpty() && part.getCount() == 1 && !costs.containsKey(slot),
                    "earned slot had supplied or missing component");
                expectedInputs.add(part.copy());
            } else {
                var part = grid.get(slot);
                require(!part.isEmpty() && part.getCount() == 1, "registered fixture component missing");
                expectedInputs.add(part.copy());
                menu.getSlot(slot + 1).set(part.copy());
            }
        }
        for (int slot : earned.keySet().stream().sorted().toList()) {
            require(menu.getSlot(slot + 1).getItem().isEmpty() && menu.getCarried().isEmpty(),
                "earned slot/cursor previously populated");
            menu.setCarried(earned.get(slot));
            menu.clicked(slot + 1, 0, ClickType.PICKUP, actor);
            require(menu.getCarried().isEmpty() && ItemStack.matches(menu.getSlot(slot + 1).getItem(), expectedInputs.get(slot)),
                "actual earned compact component cursor transfer failed at " + slot);
        }
        var expected = registered(path);
        require(ItemStack.matches(expected, menu.getSlot(0).getItem()), "earned source preview missing " + path);
        for (int slot = 0; slot < 9; slot++) {
            require(ItemStack.matches(expectedInputs.get(slot), menu.getSlot(slot + 1).getItem()),
                "actual earned preview altered input " + slot);
        }
        var toolBefore = new HashMap<Integer, ToolItemState>();
        for (int slot : costs.keySet()) {
            toolBefore.put(slot, ToolItemStateAdapter.read(menu.getSlot(slot + 1).getItem()).orElseThrow());
        }
        menu.clicked(0, 0, ClickType.PICKUP, actor);
        var result = menu.getCarried();
        require(ItemStack.matches(expected, result), "actual earned paid output mismatch " + path);
        menu.setCarried(ItemStack.EMPTY);
        for (int slot = 0; slot < 9; slot++) {
            var remain = menu.getSlot(slot + 1).getItem();
            if (costs.containsKey(slot)) {
                require(remain.is(expectedInputs.get(slot).getItem()) && remain.getCount() == 1
                    && ToolItemStateAdapter.read(remain).orElseThrow().equals(toolBefore.get(slot).use(costs.get(slot), true).orElseThrow()),
                    "actual earned physical tool remainder incorrect at " + slot);
            } else require(remain.isEmpty(), "actual earned source component not consumed at " + slot);
        }
        menu.clicked(0, 0, ClickType.PICKUP, actor);
        require(menu.getCarried().isEmpty() && menu.getSlot(0).getItem().isEmpty(), "repeated free earned payout " + path);
        reset(menu);
        return result;
    }

    private static void reset(CraftingMenu menu) {
        menu.setCarried(ItemStack.EMPTY);
        for (int slot=0;slot<9;slot++) menu.getSlot(slot+1).set(ItemStack.EMPTY);
    }

    private static String techPath(int id) {
        return "standalone_multi_item_technological_" + id;
    }

    private static int amount(IFluidHandler handler, FluidStack typed) {
        int total=0;
        for(int tank=0;tank<handler.getTanks();tank++) {
            var stack=handler.getFluidInTank(tank);
            if(!stack.isEmpty()) {
                require(FluidStack.isSameFluidSameComponents(stack,typed), "unexpected stored gas identity");
                total+=stack.getAmount();
            }
        }
        return total;
    }

    private static boolean insert(BasicProcessingMenu menu, ServerPlayer actor, ItemStack input) {
        require(menu.getCarried().isEmpty() && menu.getSlot(0).getItem().isEmpty(), "actual source slot/cursor not empty");
        menu.setCarried(input.copy()); menu.clicked(0,0,ClickType.PICKUP,actor);
        boolean admitted=ItemStack.matches(menu.getSlot(0).getItem(),input);
        require(admitted ? menu.getCarried().isEmpty() : menu.getSlot(0).getItem().isEmpty()
            && ItemStack.matches(menu.getCarried(),input), "actual source input mutated");
        if(!admitted)menu.setCarried(ItemStack.EMPTY);
        return admitted;
    }

    private static void remove(BasicProcessingMenu menu, ServerPlayer actor, ItemStack input, boolean admitted) {
        if(admitted) {
            require(ItemStack.matches(menu.getSlot(0).getItem(),input), "invalid source input debited");
            menu.clicked(0,0,ClickType.PICKUP,actor);
            require(ItemStack.matches(menu.getCarried(),input) && menu.getSlot(0).getItem().isEmpty(), "actual input return mismatch");
            menu.setCarried(ItemStack.EMPTY);
        } else require(menu.getSlot(0).getItem().isEmpty() && menu.getCarried().isEmpty(), "rejected source input changed");
    }

    private static void idle(BasicProcessingMachineRuntime runtime, BasicProcessingMenu menu, FluidStack typed, int expected) {
        require(runtime.state().phase() == ProcessingPhase.IDLE && runtime.state().selectedRecipeId().isEmpty()
            && runtime.energyBuffer().storedUnits() == 0 && amount(runtime.fluids().inputView(),typed) == expected
            && outputsEmpty(menu), "unpaid missing/wrong Canner input debited or produced output");
    }

    private static boolean outputsEmpty(BasicProcessingMenu menu) {
        for(int slot=12;slot<24;slot++)if(!menu.getSlot(slot).getItem().isEmpty())return false;
        return true;
    }

    private static ItemStack registered(String path) {
        var key = ResourceLocation.parse("gt6modern:" + path);
        var item = BuiltInRegistries.ITEM.get(key);
        require(item != Items.AIR && BuiltInRegistries.ITEM.getKey(item).equals(key), "registered component absent " + key);
        return new ItemStack(item);
    }

    private static void require(boolean condition, String message) {
        if(!condition)throw new GameTestAssertException(message);
    }
}
