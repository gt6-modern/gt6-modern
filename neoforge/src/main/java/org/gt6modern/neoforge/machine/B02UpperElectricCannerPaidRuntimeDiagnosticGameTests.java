// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.player;

import java.util.ArrayList;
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
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Supplied five Canners: isolated real source fluid-side controls and independent paid L401 processing. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02UpperElectricCannerPaidRuntimeDiagnosticGameTests {
    private static final RecipeId RECIPE = RecipeId.gt6Modern("b02/advanced/source_0401/helium_neon_laser");
    private static final RecipeMapId MAP = RecipeMapId.gt6Modern("canner");
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B02_UPPER_CANNER_RUNTIME";
    private record Source(int id, int nominal, int tankCapacity, int initialSign) {}

    @GameTest(template = TEMPLATE, timeoutTicks = 460)
    public void suppliedGalvanizedSteelElectricCannerPaysActualHeliumNeonLaser(GameTestHelper helper) {
        verify(helper, new Source(20161, 32, 128000, 1));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 460)
    public void suppliedAluminiumElectricCannerPaysActualHeliumNeonLaser(GameTestHelper helper) {
        verify(helper, new Source(20162, 128, 512000, 1));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 460)
    public void suppliedStainlessSteelElectricCannerPaysActualHeliumNeonLaser(GameTestHelper helper) {
        verify(helper, new Source(20163, 512, 2048000, -1));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 460)
    public void suppliedChromiumElectricCannerPaysActualHeliumNeonLaser(GameTestHelper helper) {
        verify(helper, new Source(20164, 2048, 8192000, 1));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 460)
    public void suppliedTitaniumElectricCannerPaysActualHeliumNeonLaser(GameTestHelper helper) {
        verify(helper, new Source(20165, 8192, 32768000, -1));
    }

    private static MachineBlockEntity place(GameTestHelper helper, ServerPlayer actor, BlockPos pos, int id, Direction facing) {
        var level = helper.getLevel();
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/basic_processing/" + id)).get();
        // Clear only the test template's target cell; the machine itself is always a paid survival placement.
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(2, 0, 0));
        actor.setYRot(facing.getOpposite().toYRot()); actor.setXRot(0);
        var stack = new ItemStack(block);
        actor.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(pos.below().getCenter().add(0, .5, 0), Direction.UP, pos.below(), false);
        require(!actor.getAbilities().instabuild && stack.getItem() instanceof BlockItem item
            && item.place(new BlockPlaceContext(actor, InteractionHand.MAIN_HAND, stack, hit)).consumesAction()
            && stack.isEmpty() && actor.getMainHandItem().isEmpty() && level.getBlockState(pos).is(block)
            && level.getBlockEntity(pos) instanceof MachineBlockEntity, "actual supplied Canner placement fixture failed");
        var host = (MachineBlockEntity) level.getBlockEntity(pos);
        require(host.entry().legacyId() == id && host.basicProcessing() != null && host.facing() == facing, "actual placed Canner identity missing");
        return host;
    }

    private static void verify(GameTestHelper helper, Source source) {
        var level = helper.getLevel();
        var actor = player(helper);
        var controlPos = helper.absolutePos(new BlockPos(1, 1, 3));
        var pos = helper.absolutePos(new BlockPos(3, 1, 3));
        var host = place(helper, actor, pos, source.id(), Direction.NORTH);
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
        var issues = new ArrayList<String>();
        var liveMap = UniversalProcessingRecipeManager.instance().index(level.registryAccess());
        long currentGasInput = liveMap.maxIndividualFluidInputAmount(MAP, gas);
        // This real published map currently needs only a small amount of the lawful L401 gas.
        // A future recipe changing its source-sized capacity is not evidence of a sided regression.
        require(currentGasInput >= 1000 && currentGasInput <= source.tankCapacity() / 2L,
            "current live Canner map requires a different helium-neon capacity fixture");
        long catalogCapacity = host.entry().tankCapacity();
        if (catalogCapacity != source.tankCapacity()) issues.add("catalog-capacity");
        // Each facing is a freshly supplied, actually paid survival placement at an isolated control cell.
        // The previous observed control is removed only between fixtures, never to alter the lawful host.
        int wrongAdmissions = 0;
        int controls = 0;
        for (var facing : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
            var control = place(helper, actor, controlPos, source.id(), facing);
            require(control != host, "isolated wrong-side control physically missing");
            var inputView = control.basicProcessing().fluids().inputView();
            var initialTop = level.getCapability(Capabilities.FluidHandler.BLOCK, controlPos, Direction.UP);
            var initialDown = level.getCapability(Capabilities.FluidHandler.BLOCK, controlPos, Direction.DOWN);
            int initialInputCapacity = initialTop == null ? -1 : initialTop.getTankCapacity(0);
            int initialOutputCapacity = initialDown == null ? -1 : initialDown.getTankCapacity(0);
            if (initialInputCapacity != source.tankCapacity() || initialOutputCapacity != Integer.MAX_VALUE)
                issues.add("capacity-" + facing);
            for (var side : Direction.values()) {
                var cap = level.getCapability(Capabilities.FluidHandler.BLOCK, controlPos, side);
                // Independent source oracle: looking from front, left is clockwise from the FRONT vector.
                boolean expectedInput = side == Direction.UP || side == facing.getClockWise();
                boolean expectedOutput = side == Direction.DOWN || side == facing.getCounterClockWise();
                boolean expectedPresent = expectedInput || expectedOutput;
                int before = amount(inputView, one);
                int simulation = cap == null ? 0 : cap.fill(one.copy(), FluidAction.SIMULATE);
                require(amount(inputView, one) == before, "fluid simulation unexpectedly debited isolated control " + side);
                int actual = cap == null ? 0 : cap.fill(one.copy(), FluidAction.EXECUTE);
                int delta = amount(inputView, one) - before;
                require(delta == actual, "actual isolated fluid ledger mismatch " + facing + "/" + side);
                int advertised = cap == null ? -1 : cap.getTankCapacity(0);
                int expectedCapacity = expectedInput ? source.tankCapacity() : expectedOutput ? Integer.MAX_VALUE : -1;
                boolean drainEmpty = cap == null || cap.drain(one.copy(), FluidAction.SIMULATE).isEmpty()
                    && cap.drain(one.copy(), FluidAction.EXECUTE).isEmpty();
                require(amount(inputView, one) == before + actual, "input control unexpectedly drained");
                boolean correct = (cap != null) == expectedPresent && advertised == expectedCapacity && drainEmpty
                    && (expectedInput ? simulation == 1 && actual == 1 : simulation == 0 && actual == 0);
                if (!correct) {
                    issues.add("fluid-face-" + facing + "-" + side);
                    if (!expectedInput && actual != 0) wrongAdmissions++;
                }
                System.out.println(MARKER + "_FLUID_FACE id=" + id + " face=" + side + " facing=" + facing
                    + " expectedInput=" + expectedInput + " expectedOutput=" + expectedOutput + " actualPresent=" + (cap != null)
                    + " advertised=" + advertised + " expectedCapacity=" + expectedCapacity
                    + " simulation=" + simulation + " actual=" + actual + " storedDelta=" + delta
                    + " sourceMatch=" + correct + " isolatedControl=true outputRecipeClaim=false");
            }
            if (amount(inputView, one) != 2) issues.add("isolated-total-" + facing);
            controls++;
        }
        require(amount(runtime.fluids().inputView(), one) == 0, "isolated controls contaminated lawful host");
        System.out.println(MARKER + "_FLUID_SIDE_SUMMARY id=" + id + " physicalFacings=" + controls
            + " wrongActualAdmissions=" + wrongAdmissions + " lawfulHostBefore="
            + amount(runtime.fluids().inputView(), one) + " outputRoleOnly=true liveMapGasMax=" + currentGasInput);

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
            System.out.println(MARKER + "_SUMMARY id=" + id + " lawfulRuntime=PASS sourceParityIssues=" + issues
                + " result=" + (issues.isEmpty() ? "PASS" : "SOURCE_BOUNDARY_RED"));
            actor.closeContainer();
            require(issues.isEmpty(), "actual source capacity/side discrepancy; lawful paid runtime separately observed");
        });
        sequence.thenSucceed();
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
