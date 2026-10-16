// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import com.mojang.logging.LogUtils;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.multiblock.BedrockDrillDeposit;
import org.gt6modern.core.multiblock.BedrockDrillRunState;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.BedrockDrillRuntime;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.worldgen.BedrockOreFloorBlockEntity;
import org.slf4j.Logger;

/**
 * B01 drill regression against the real normal world and the real Nether,
 * never a synthetic or manually planted bedrock floor. The suite pins the
 * world seed 602214076000, samples the actual natural deposit at the
 * verification hint coordinates, forms a real 3x3x4 dense-titanium tower over
 * the existing floor, forces a far chunk to drive a genuine unload/reload
 * cycle, then charges exactly one run (8x4096 RU plus 100 mB) through the real
 * capabilities and verifies that the extraction yields exactly one ore of the
 * sampled material, which the next tick moves upward.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B01NaturalBedrockLifecycleGameTests {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    /** Fixed natural-world regression seed this suite verifies against. */
    private static final long NATURAL_SEED = 602214076000L;
    private static final ResourceLocation CONTROLLER =
        ResourceLocation.parse("gt6modern:machine/multiblock_processor/17999");
    private static final ResourceLocation WALL =
        ResourceLocation.parse("gt6modern:machine/multiblock_part/18026");
    private static final ResourceLocation HEAD =
        ResourceLocation.parse("gt6modern:machine/multiblock_part/18103");
    private static final ResourceLocation ORE_FORM =
        ResourceLocation.fromNamespaceAndPath("gt6modern", "form_ore");
    /** Overworld verification hint: controller at 1188,-59,1029, material powellite. */
    private static final BlockPos OW_CONTROLLER = new BlockPos(1188, -59, 1029);
    private static final MaterialId OW_EXPECTED_MATERIAL =
        MaterialId.gt6Modern("powellite");
    /** Nether verification hint: controller at 1204,5,1204, material quartz. */
    private static final BlockPos NETHER_CONTROLLER = new BlockPos(1204, 5, 1204);
    private static final MaterialId NETHER_EXPECTED_MATERIAL =
        MaterialId.gt6Modern("nether_quartz");

    public void naturalOverworldDepositLifecycle(GameTestHelper helper) {
        runNaturalLifecycle(helper, Level.OVERWORLD, OW_CONTROLLER, OW_EXPECTED_MATERIAL);
    }

    public void naturalNetherDepositLifecycle(GameTestHelper helper) {
        runNaturalLifecycle(helper, Level.NETHER, NETHER_CONTROLLER, NETHER_EXPECTED_MATERIAL);
    }

    private static void runNaturalLifecycle(
        GameTestHelper helper,
        ResourceKey<Level> dimension,
        BlockPos controller,
        MaterialId expectedMaterial
    ) {
        ServerLevel level = helper.getLevel().getServer().getLevel(dimension);
        if (level == null) {
            throw new GameTestAssertException(
                "the normal " + dimension.location() + " world is not loaded");
        }
        if (level.getSeed() != NATURAL_SEED) {
            throw new GameTestAssertException(
                "not the natural world seed: expected " + NATURAL_SEED
                    + " got " + level.getSeed());
        }

        ChunkPos chunk = new ChunkPos(controller);
        level.setChunkForced(chunk.x, chunk.z, true);

        // Natural deposits must already exist; never plant a floor here.
        List<BedrockDrillDeposit.Sample> samples =
            BedrockDrillRuntime.worldSamples(level, controller);
        BedrockDrillDeposit.Result deposit = BedrockDrillDeposit.evaluate(
            controller.getY() - level.getMinBuildHeight(), samples);
        if (!deposit.valid()) {
            level.setChunkForced(chunk.x, chunk.z, false);
            throw new GameTestAssertException(
                "natural deposit at " + controller + " is not a valid bedrock floor: "
                    + deposit.failure());
        }
        if (deposit.materials().isEmpty()) {
            level.setChunkForced(chunk.x, chunk.z, false);
            throw new GameTestAssertException(
                "natural deposit at " + controller + " produced no weighted materials");
        }
        if (!deposit.materials().contains(expectedMaterial)) {
            level.setChunkForced(chunk.x, chunk.z, false);
            throw new GameTestAssertException(
                "natural deposit weighted list " + deposit.materials()
                    + " does not contain expected " + expectedMaterial);
        }

        // Find an actual floor BE carrying the expected material within the 3x3
        // layer; do not assume the center cell is the ore.
        BlockPos oreFloorPos = null;
        BedrockOreFloorBlockEntity oldFloor = null;
        for (int i = -1; i <= 1 && oreFloorPos == null; i++) {
            for (int j = -1; j <= 1; j++) {
                BlockPos candidate = controller.offset(i, -5, j);
                if (level.getBlockEntity(candidate)
                        instanceof BedrockOreFloorBlockEntity floor
                    && floor.state() != null
                    && expectedMaterial.equals(floor.state().material())) {
                    oreFloorPos = candidate;
                    oldFloor = floor;
                    break;
                }
            }
        }
        if (oldFloor == null) {
            level.setChunkForced(chunk.x, chunk.z, false);
            throw new GameTestAssertException(
                "no natural floor block entity carries " + expectedMaterial
                    + " in the 3x3 layer around " + controller);
        }

        // Build the real tower above the existing deposit; do not touch the floor.
        buildTower(level, controller);
        BlockPos chestPos = controller.above();
        level.setBlockAndUpdate(chestPos, Blocks.CHEST.defaultBlockState());

        final BlockPos floorOrePos = oreFloorPos;
        final BedrockOreFloorBlockEntity floorBefore = oldFloor;
        final MachineBlockEntity[] oldMachine = new MachineBlockEntity[1];

        helper.startSequence()
            .thenWaitUntil(() -> {
                // The remote forced chunk ticks independently; global idle ticks do not
                // prove this controller's BE ticker has run. Require 5 observed ticks,
                // which covers the legacy recheck at observedServerTicks==1 and %600==5.
                MachineBlockEntity machine = requireController(level, controller);
                if (machine.observedServerTicks() < 5L) {
                    throw new GameTestAssertException(
                        "waiting for remote drill ticks: dimension="
                            + dimension.location() + " controller=" + controller
                            + " observedServerTicks=" + machine.observedServerTicks());
                }
            })
            .thenExecute(() -> {
                MachineBlockEntity machine = requireController(level, controller);
                if (!machine.multiblockFormedState().formed()) {
                    throw new GameTestAssertException(
                        "the tower over the natural deposit did not form");
                }
                if (machine.bedrockDrill() == null) {
                    throw new GameTestAssertException(
                        "the formed drill has no bedrock runtime");
                }
                oldMachine[0] = machine;

                level.getChunkSource().save(true);
                level.setChunkForced(chunk.x, chunk.z, false);
            })
            .thenIdle(200)
            .thenExecute(() -> {
                if (level.hasChunkAt(controller)) {
                    throw new GameTestAssertException("forced chunk did not unload");
                }
                level.setChunkForced(chunk.x, chunk.z, true);
            })
            .thenIdle(40)
            .thenWaitUntil(() -> {
                // The reloaded controller is a new BE in the remote forced chunk;
                // require a distinct instance that has itself ticked at least 5 times.
                MachineBlockEntity reloaded = requireController(level, controller);
                if (reloaded == oldMachine[0]) {
                    throw new GameTestAssertException(
                        "waiting for reloaded drill: same instance as before, dimension="
                            + dimension.location() + " controller=" + controller);
                }
                if (reloaded.observedServerTicks() < 5L) {
                    throw new GameTestAssertException(
                        "waiting for reloaded drill ticks: dimension="
                            + dimension.location() + " controller=" + controller
                            + " observedServerTicks=" + reloaded.observedServerTicks());
                }
            })
            .thenExecute(() -> {
                if (!level.hasChunkAt(controller)) {
                    throw new GameTestAssertException("forced chunk did not reload");
                }

                if (!(level.getBlockEntity(floorOrePos)
                        instanceof BedrockOreFloorBlockEntity floorAfter)) {
                    throw new GameTestAssertException(
                        "natural floor did not reload at " + floorOrePos);
                }
                if (floorAfter == floorBefore) {
                    throw new GameTestAssertException(
                        "the reloaded floor BE is the same instance, not a new one");
                }
                if (floorAfter.state() == null
                    || !expectedMaterial.equals(floorAfter.state().material())) {
                    throw new GameTestAssertException(
                        "reloaded floor material changed: " + floorAfter.state());
                }
                if (!floorAfter.getBlockState().equals(floorBefore.getBlockState())
                    || !floorAfter.getBlockState().equals(level.getBlockState(floorOrePos))) {
                    throw new GameTestAssertException(
                        "reloaded floor blockstate changed");
                }

                // Re-sample the reloaded world; the samples must equal the old ones.
                List<BedrockDrillDeposit.Sample> samplesAfter =
                    BedrockDrillRuntime.worldSamples(level, controller);
                if (!samplesAfter.equals(samples)) {
                    throw new GameTestAssertException(
                        "reloaded deposit samples changed: " + samplesAfter + " vs " + samples);
                }

                MachineBlockEntity reloaded = requireController(level, controller);
                if (reloaded == oldMachine[0]) {
                    throw new GameTestAssertException(
                        "the reloaded machine is the same instance, not a new one");
                }
                if (!reloaded.multiblockFormedState().formed()) {
                    throw new GameTestAssertException(
                        "the reloaded machine did not form");
                }
                if (reloaded.bedrockDrill() == null) {
                    throw new GameTestAssertException(
                        "the reloaded drill has no bedrock runtime");
                }

                MachineBlockEntity.serverTick(level, controller,
                    level.getBlockState(controller), reloaded);
                BedrockDrillRuntime drill = reloaded.bedrockDrill();
                if (drill.state().energy() != 0L || drill.state().lubricant() != 0) {
                    throw new GameTestAssertException(
                        "the reloaded drill was not empty before charging: energy="
                            + drill.state().energy() + " lubricant=" + drill.state().lubricant());
                }

                // Charge exactly 8x4096 RU plus 100 mB through the real capabilities.
                var energy = level.getCapability(
                    Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, controller, Direction.UP);
                if (energy == null) {
                    throw new GameTestAssertException("the drill exposes no RU input");
                }
                EnergyReception reception = energy.receive(
                    new EnergyPacket(
                        energy.energyType(), BedrockDrillRuntime.MAX_PACKET_SIZE, 8),
                    false);
                if (reception.acceptedPackets() != 8
                    || reception.storedUnits() != BedrockDrillRunState.ENERGY_PER_RUN) {
                    throw new GameTestAssertException(
                        "could not charge exactly one run of RU: accepted="
                            + reception.acceptedPackets() + " stored=" + reception.storedUnits());
                }
                if (reloaded.bedrockDrill().state().energy()
                        != BedrockDrillRunState.ENERGY_PER_RUN) {
                    throw new GameTestAssertException(
                        "stored RU is not exactly one run: "
                            + reloaded.bedrockDrill().state().energy());
                }

                var tank = level.getCapability(
                    Capabilities.FluidHandler.BLOCK, controller, Direction.UP);
                if (tank == null) {
                    throw new GameTestAssertException("the drill exposes no lubricant tank");
                }
                int filled = tank.fill(new FluidStack(
                    BuiltInRegistries.FLUID.get(BedrockDrillRuntime.LUBRICANT),
                    BedrockDrillRunState.LUBRICANT_PER_RUN),
                    IFluidHandler.FluidAction.EXECUTE);
                if (filled != BedrockDrillRunState.LUBRICANT_PER_RUN) {
                    throw new GameTestAssertException(
                        "the tank did not accept one run of lubricant: " + filled);
                }
                if (reloaded.bedrockDrill().state().lubricant()
                        != BedrockDrillRunState.LUBRICANT_PER_RUN) {
                    throw new GameTestAssertException(
                        "stored lubricant is not exactly one run: "
                            + reloaded.bedrockDrill().state().lubricant());
                }

                long seed = findOreSeed(deposit.materials(), expectedMaterial);
                if (seed < 0L) {
                    throw new GameTestAssertException(
                        "no seed selects the expected material for the natural deposit");
                }

                level.random.setSeed(seed);
                MachineBlockEntity.serverTick(level, controller,
                    level.getBlockState(controller), reloaded);

                drill = reloaded.bedrockDrill();
                ItemStack produced = drill.outputStack().copy();
                if (produced.isEmpty() || produced.getCount() != 1) {
                    throw new GameTestAssertException(
                        "expected exactly one ore item: " + produced);
                }
                if (!ORE_FORM.equals(BuiltInRegistries.ITEM.getKey(produced.getItem()))) {
                    throw new GameTestAssertException(
                        "produced item is not the ore form: "
                            + BuiltInRegistries.ITEM.getKey(produced.getItem()));
                }
                if (!expectedMaterial.equals(MaterialFormStacks.material(produced))) {
                    throw new GameTestAssertException(
                        "produced material " + MaterialFormStacks.material(produced)
                            + " does not match " + expectedMaterial);
                }
                if (drill.state().energy() != 0L || drill.state().lubricant() != 0) {
                    throw new GameTestAssertException(
                        "the run did not spend exactly the resources: energy="
                            + drill.state().energy() + " lubricant=" + drill.state().lubricant());
                }

                // Next production tick moves it into the chest without spending more.
                MachineBlockEntity.serverTick(level, controller,
                    level.getBlockState(controller), reloaded);
                if (!drill.outputStack().isEmpty()) {
                    throw new GameTestAssertException("output was not moved upward");
                }
                var content = level.getCapability(
                    Capabilities.ItemHandler.BLOCK, chestPos, Direction.DOWN);
                if (content == null) {
                    throw new GameTestAssertException(
                        "the chest above exposes no item handler");
                }
                int moved = 0;
                boolean exactMatch = false;
                for (int slot = 0; slot < content.getSlots(); slot++) {
                    ItemStack stack = content.getStackInSlot(slot);
                    if (stack.isEmpty()) {
                        continue;
                    }
                    moved += stack.getCount();
                    if (ItemStack.isSameItemSameComponents(stack, produced)) {
                        exactMatch = true;
                    }
                }
                if (moved != 1 || !exactMatch) {
                    throw new GameTestAssertException(
                        "chest did not receive the exact item: count=" + moved
                            + " exactMatch=" + exactMatch);
                }
                if (drill.state().energy() != 0L || drill.state().lubricant() != 0) {
                    throw new GameTestAssertException(
                        "the move tick spent resources");
                }

                // An extra production tick must not duplicate the output.
                MachineBlockEntity.serverTick(level, controller,
                    level.getBlockState(controller), reloaded);
                if (!drill.outputStack().isEmpty()) {
                    throw new GameTestAssertException("duplicate output after an extra tick");
                }
                int after = 0;
                for (int slot = 0; slot < content.getSlots(); slot++) {
                    after += content.getStackInSlot(slot).getCount();
                }
                if (after != 1) {
                    throw new GameTestAssertException(
                        "the chest duplicated output: " + after);
                }
                if (drill.state().energy() != 0L || drill.state().lubricant() != 0) {
                    throw new GameTestAssertException(
                        "resources were not fully spent");
                }

                level.setChunkForced(chunk.x, chunk.z, false);
                LOGGER.info(
                    "B01-NATURAL-LIFECYCLE-GAMETEST-OK dimension={} controller={} material={} seed={}",
                    dimension.location(), controller, expectedMaterial, seed);
            })
            .thenSucceed();
    }

    private static MachineBlockEntity requireController(Level level, BlockPos controller) {
        if (!(level.getBlockEntity(controller) instanceof MachineBlockEntity machine)) {
            throw new GameTestAssertException("no machine block entity at " + controller);
        }
        if (!machine.isMultiblockController()) {
            throw new GameTestAssertException(
                "legacy 17999 is not a multiblock controller at " + controller);
        }
        return machine;
    }

    /**
     * Finds a seed whose exact production draws skip the stone reroll and the
     * byproduct substitution and select the expected material at an index below
     * the real weighted list size: nextInt(1000) != 0, selector = nextInt(128)
     * < list size with the expected material at that index, nextInt(32) != 0.
     */
    private static long findOreSeed(List<MaterialId> materials, MaterialId expected) {
        for (long seed = 1L; seed < 1_000_000L; seed++) {
            RandomSource rng = RandomSource.create(seed);
            if (rng.nextInt(BedrockDrillRunState.STONE_REROLL_DENOMINATOR) == 0) {
                continue;
            }
            int selector = rng.nextInt(BedrockDrillRunState.SELECTOR_BOUND);
            if (selector >= materials.size() || !expected.equals(materials.get(selector))) {
                continue;
            }
            if (rng.nextInt(BedrockDrillRunState.BYPRODUCT_DENOMINATOR) != 0) {
                return seed;
            }
        }
        return -1L;
    }

    /** Controller at the tower top plus the 44 part cells; the floor is left untouched. */
    private static void buildTower(Level level, BlockPos controller) {
        level.setBlockAndUpdate(controller, Gt6Blocks.machineBlocks().get(CONTROLLER).get()
            .defaultBlockState());
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                level.setBlockAndUpdate(controller.offset(i, -4, j),
                    Gt6Blocks.machineBlocks().get(HEAD).get().defaultBlockState());
                for (int dy = -3; dy <= -1; dy++) {
                    level.setBlockAndUpdate(controller.offset(i, dy, j),
                        Gt6Blocks.machineBlocks().get(WALL).get().defaultBlockState());
                }
                if (i != 0 || j != 0) {
                    level.setBlockAndUpdate(controller.offset(i, 0, j),
                        Gt6Blocks.machineBlocks().get(WALL).get().defaultBlockState());
                }
            }
        }
    }

    /** Required execution-profile cases; original bodies and identities stay unchanged. */
    @net.minecraft.gametest.framework.GameTestGenerator
    public static java.util.Collection<net.minecraft.gametest.framework.TestFunction> requiredProfileTests() {
        if (!org.gt6modern.neoforge.gametest.RequiredGameTestProfiles.enabled("ordinary")) return java.util.List.of();
        return java.util.List.of(
            new net.minecraft.gametest.framework.TestFunction("b01_natural",
                "naturaloverworlddepositlifecycle", "gt6modern:" + TEMPLATE,
                net.minecraft.world.level.block.Rotation.NONE, 600, 0L, true, false, 1, 1, false,
                new B01NaturalBedrockLifecycleGameTests()::naturalOverworldDepositLifecycle),
            new net.minecraft.gametest.framework.TestFunction("b01_natural",
                "naturalnetherdepositlifecycle", "gt6modern:" + TEMPLATE,
                net.minecraft.world.level.block.Rotation.NONE, 600, 0L, true, false, 1, 1, false,
                new B01NaturalBedrockLifecycleGameTests()::naturalNetherDepositLifecycle));
    }
}

