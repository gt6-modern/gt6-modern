// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.Collections;
import java.util.Set;
import org.gt6modern.core.energy.EnergyTypeId;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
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
import org.gt6modern.core.worldgen.BedrockOreDefinition;
import org.gt6modern.core.worldgen.OverworldBedrockOres;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.BedrockDrillRuntime;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.worldgen.BedrockOreFloorBlockEntity;
import org.slf4j.Logger;

/**
 * P12-G03 S4 gap 5 acceptance: the Bedrock Mining Drill (legacy 17999) works
 * against a real level — the deposit sampler reads the legacy floor kinds, the
 * 3x3x4 dense-titanium tower forms and the controller assigns design 3 to
 * exactly the four y-1 edge midpoints, and one extraction pays 32,768 RU plus
 * 100 mB and hands the sampled material to the container above.
 *
 * <p>The gametest level places everything at absolute coordinates derived from
 * the structure origin so the tower can reach five blocks below the controller
 * (legacy {@code (i, -5, j)} deposit layer) without a custom template.</p>
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class BedrockDrillGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    /** Gametests write no report file; these markers are the positive execution evidence. */
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceLocation CONTROLLER =
        ResourceLocation.parse("gt6modern:machine/multiblock_processor/17999");
    private static final ResourceLocation WALL =
        ResourceLocation.parse("gt6modern:machine/multiblock_part/18026");
    private static final ResourceLocation HEAD =
        ResourceLocation.parse("gt6modern:machine/multiblock_part/18103");
    private static final BedrockOreDefinition DEPOSIT =
        OverworldBedrockOres.catalog().definitions().get(0);

    @GameTest(template = TEMPLATE)
    public void depositSamplerClassifiesTheLegacyFloorKinds(GameTestHelper helper) {
        Level level = helper.getLevel();
        BlockPos controller = helper.absolutePos(new BlockPos(1, 70, 1));
        fillBedrock(level, controller);
        BlockPos largePos = controller.offset(0, -5, 0);
        BlockPos smallPos = controller.offset(1, -5, 0);
        BlockPos foreignPos = controller.offset(0, -5, 1);
        placeFloor(level, largePos, Gt6Blocks.BEDROCK_ORE_FLOOR.get());
        placeFloor(level, smallPos, Gt6Blocks.BEDROCK_SMALL_ORE_FLOOR.get());
        level.setBlockAndUpdate(foreignPos, Blocks.STONE.defaultBlockState());

        List<BedrockDrillDeposit.Sample> samples = BedrockDrillRuntime.worldSamples(level, controller);

        helper.assertTrue(samples.size() == BedrockDrillDeposit.CELL_COUNT, "nine deposit cells");
        helper.assertTrue(cell(samples, 0, 0) == BedrockDrillDeposit.Cell.LARGE_ORE,
            "the large floor kind is legacy oreBedrock: " + cell(samples, 0, 0));
        helper.assertTrue(cell(samples, 1, 0) == BedrockDrillDeposit.Cell.SMALL_ORE,
            "the small floor kind is legacy oreSmallBedrock: " + cell(samples, 1, 0));
        helper.assertTrue(cell(samples, -1, -1) == BedrockDrillDeposit.Cell.PLAIN_BEDROCK,
            "plain bedrock is valid: " + cell(samples, -1, -1));
        helper.assertTrue(cell(samples, 0, 1) == BedrockDrillDeposit.Cell.FOREIGN,
            "stone is not bedrock: " + cell(samples, 0, 1));

        BedrockDrillDeposit.Result invalid = BedrockDrillDeposit.evaluate(controller.getY(), samples);
        helper.assertTrue(!invalid.valid(), "a foreign deposit cell must fail the pass");
        helper.assertTrue(invalid.failure() == BedrockDrillDeposit.Failure.FOREIGN_BLOCK,
            "failure reason " + invalid.failure());

        level.setBlockAndUpdate(foreignPos, Blocks.BEDROCK.defaultBlockState());
        BedrockDrillDeposit.Result valid = BedrockDrillDeposit.evaluate(
            controller.getY(), BedrockDrillRuntime.worldSamples(level, controller));
        helper.assertTrue(valid.valid(), "an all-bedrock deposit with one floor cell is valid");
        helper.assertTrue(valid.materials().size() == 3,
            "one large cell weighs two plus one small cell: " + valid.materials());
        LOGGER.info("BEDROCK-DRILL-SAMPLING-GAMETEST-OK y={} weighted={} material={}",
            controller.getY(), valid.materials().size(), DEPOSIT.primaryMaterial());
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void drillFormsWithExactlyFourEnergyDesignParts(GameTestHelper helper) {
        Level level = helper.getLevel();
        BlockPos controller = buildTower(helper);

        helper.assertTrue(controller.getY() >= BedrockDrillDeposit.MIN_CONTROLLER_Y,
            "the drill needs y >= 5, got " + controller.getY());

        helper.runAfterDelay(6, () -> {
            MachineBlockEntity machine = (MachineBlockEntity) level.getBlockEntity(controller);
            helper.assertTrue(machine != null && machine.isMultiblockController(),
                "legacy 17999 must be a multiblock controller");
            helper.assertTrue(machine.multiblockFormedState().formed(),
                "the complete dense-titanium tower must form");

            int energyDesigns = 0;
            int plainDesigns = 0;
            for (int i = -1; i <= 1; i++) {
                for (int j = -1; j <= 1; j++) {
                    MachineBlockEntity part =
                        (MachineBlockEntity) level.getBlockEntity(controller.offset(i, -1, j));
                    helper.assertTrue(part != null, "y-1 wall at " + i + "," + j);
                    int design = part.multiblockPartRuntime().binding().design();
                    if ((i == 0) != (j == 0)) {
                        helper.assertTrue(design
                                == org.gt6modern.core.multiblock.StarterMultiblockStructures
                                    .DENSE_WALL_ENERGY_DESIGN,
                            "edge midpoint " + i + "," + j + " carries design " + design);
                        energyDesigns++;
                    } else {
                        helper.assertTrue(design == 0,
                            "non-edge y-1 cell " + i + "," + j + " carries design " + design);
                        plainDesigns++;
                    }
                }
            }
            helper.assertTrue(energyDesigns == 4, "exactly four energy designs: " + energyDesigns);
            LOGGER.info("BEDROCK-DRILL-FORMATION-GAMETEST-OK y={} energyDesigns={} plainDesigns={}",
                controller.getY(), energyDesigns, plainDesigns);
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public void formedDrillExtractsTheSampledMaterialAndMovesItUp(GameTestHelper helper) {
        Level level = helper.getLevel();
        BlockPos controller = buildTower(helper);
        BlockPos chestPos = controller.above();
        level.setBlockAndUpdate(chestPos, Blocks.CHEST.defaultBlockState());

        // the nine large floor cells weigh two each: 18 weighted entries back the selector
        BedrockDrillDeposit.Result deposit = BedrockDrillDeposit.evaluate(
            controller.getY(), BedrockDrillRuntime.worldSamples(level, controller));
        helper.assertTrue(deposit.valid(), "the built tower deposit is valid");
        helper.assertTrue(deposit.materials().size() == 18,
            "nine large cells weigh two each: " + deposit.materials().size());
        MaterialId sampled = DEPOSIT.primaryMaterial();
        ResourceLocation oreForm = ResourceLocation.fromNamespaceAndPath("gt6modern", "form_ore");

        // Legacy unformed multiblocks accept nothing (P12-E09 S4), so the energy and
        // lubricant are offered once the tower has formed.
        helper.runAfterDelay(4, () -> {
            MachineBlockEntity machine = (MachineBlockEntity) level.getBlockEntity(controller);
            helper.assertTrue(machine != null && machine.multiblockFormedState().formed(),
                "the tower must form before it accepts energy");
            var energy = level.getCapability(
                Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, controller, Direction.UP);
            helper.assertTrue(energy != null, "the drill exposes its RU input");

            // Exactly one run of RU (32768), offered as eight accepted 4096 packets:
            // a single 32768 packet exceeds MAX_PACKET_SIZE 4096 and would explode.
            EnergyReception reception = energy.receive(
                new EnergyPacket(energy.energyType(), BedrockDrillRuntime.MAX_PACKET_SIZE, 8), false);
            helper.assertTrue(reception.acceptedPackets() == 8,
                "eight packets accepted: " + reception.acceptedPackets());
            helper.assertTrue(reception.storedUnits() == BedrockDrillRunState.ENERGY_PER_RUN,
                "one run of RU stored: " + reception.storedUnits());
            helper.assertTrue(!reception.overcharged(), "no overcharge on a single run");

            var tank = level.getCapability(Capabilities.FluidHandler.BLOCK, controller, Direction.UP);
            helper.assertTrue(tank != null, "the drill exposes its lubricant tank");
            int filled = tank.fill(new FluidStack(
                BuiltInRegistries.FLUID.get(BedrockDrillRuntime.LUBRICANT),
                BedrockDrillRunState.LUBRICANT_PER_RUN),
                IFluidHandler.FluidAction.EXECUTE);
            helper.assertTrue(filled == BedrockDrillRunState.LUBRICANT_PER_RUN,
                "the tank accepts the one run of lubricant: " + filled);

            // Fixed seed 42 verified against the exact production order: the first
            // nextInt(1000) must skip the stone reroll, nextInt(128) must land inside
            // 18 weighted entries (selecting an ore, not stone), and the byproduct
            // roll nextInt(32) must be non-zero.
            long seed = 42L;
            RandomSource verify = RandomSource.create(seed);
            helper.assertTrue(verify.nextInt(BedrockDrillRunState.STONE_REROLL_DENOMINATOR) != 0,
                "seed 42 skips the stone reroll");
            int selector = verify.nextInt(BedrockDrillRunState.SELECTOR_BOUND);
            helper.assertTrue(selector < deposit.materials().size(),
                "seed 42 selects a sampled ore cell: selector=" + selector);
            helper.assertTrue(verify.nextInt(BedrockDrillRunState.BYPRODUCT_DENOMINATOR) != 0,
                "seed 42 does not substitute a byproduct");

            BedrockDrillRuntime drill = machine.bedrockDrill();
            helper.assertTrue(drill != null, "the drill runtime must exist");

            // Seed the actual level RNG and run the real production tick synchronously.
            level.random.setSeed(seed);
            MachineBlockEntity.serverTick(level, controller,
                level.getBlockState(controller), machine);

            helper.assertTrue(drill.state().energy() == 0,
                "one run consumed the full RU: " + drill.state().energy());
            helper.assertTrue(drill.state().lubricant() == 0,
                "one run consumed the full lubricant: " + drill.state().lubricant());

            ItemStack produced = drill.outputStack().copy();
            helper.assertTrue(!produced.isEmpty(), "the drill produced one item");
            helper.assertTrue(produced.getCount() == 1,
                "exactly one item is produced: " + produced.getCount());
            helper.assertTrue(BuiltInRegistries.ITEM.getKey(produced.getItem()).equals(oreForm),
                "the produced item is the ore form: "
                    + BuiltInRegistries.ITEM.getKey(produced.getItem()));
            helper.assertTrue(sampled.equals(MaterialFormStacks.material(produced)),
                "the produced item is the sampled material");

            // Next production tick moves it into the chest without spending more.
            MachineBlockEntity.serverTick(level, controller,
                level.getBlockState(controller), machine);
            helper.assertTrue(drill.outputStack().isEmpty(),
                "the runtime output is empty after the move");
            helper.assertTrue(drill.state().energy() == 0, "the move tick does not spend RU");
            helper.assertTrue(drill.state().lubricant() == 0, "the move tick does not spend lubricant");

            var content = level.getCapability(
                Capabilities.ItemHandler.BLOCK, chestPos, Direction.DOWN);
            helper.assertTrue(content != null, "the chest above exposes an item handler");
            int oreItems = 0;
            boolean exactMatch = false;
            for (int slot = 0; slot < content.getSlots(); slot++) {
                ItemStack stack = content.getStackInSlot(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                oreItems += stack.getCount();
                if (ItemStack.isSameItemSameComponents(stack, produced)) {
                    exactMatch = true;
                }
            }
            helper.assertTrue(oreItems == 1, "exactly one item in the chest: " + oreItems);
            helper.assertTrue(exactMatch,
                "the moved item matches the produced item exactly");

            // A further production tick must not duplicate the output.
            MachineBlockEntity.serverTick(level, controller,
                level.getBlockState(controller), machine);
            helper.assertTrue(drill.outputStack().isEmpty(),
                "no duplicate output after an extra tick");
            helper.assertTrue(drill.state().energy() == 0
                && drill.state().lubricant() == 0, "resources stay spent");
            int oreAfter = 0;
            for (int slot = 0; slot < content.getSlots(); slot++) {
                oreAfter += content.getStackInSlot(slot).getCount();
            }
            helper.assertTrue(oreAfter == 1, "the chest still holds exactly one item: " + oreAfter);

            LOGGER.info(
                "BEDROCK-DRILL-EXTRACT-GAMETEST-OK seed={} energy={} lubricant={} controller={}",
                seed, drill.state().energy(), drill.state().lubricant(), controller);
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public void bedrockDrillInsufficientClearanceStopsExtraction(GameTestHelper helper) {
        for (var key : List.of(Level.OVERWORLD, Level.NETHER, Level.END)) {
            var level = helper.getLevel().getServer().getLevel(key);
            helper.assertTrue(level != null, "level must exist: " + key);
            for (int clearance : List.of(4, 5)) {
                BedrockDrillRuntime runtime = new BedrockDrillRuntime(
                        EnergyTypeId.gt6Modern("rotation"),
                        Set.of(BedrockDrillRuntime.LUBRICANT),
                        pos -> Collections.nCopies(9, BedrockDrillDeposit.Sample.plainBedrock()),
                        (pos, stack) -> stack,
                        () -> { throw new AssertionError("explosion"); },
                        () -> {});
                var reception = runtime.energyHandler().receive(
                        new EnergyPacket(runtime.energyHandler().energyType(), 4096, 8), false);
                helper.assertTrue(reception.acceptedPackets() == 8, "accepted packets");
                helper.assertTrue(runtime.fluidHandler().fill(
                        new FluidStack(BuiltInRegistries.FLUID.get(BedrockDrillRuntime.LUBRICANT), 100),
                        IFluidHandler.FluidAction.EXECUTE) == 100, "lubricant filled");
                runtime.tickServer(level,
                        new BlockPos(1, level.getMinBuildHeight() + clearance, 1), true);
                if (clearance == 4) {
                    helper.assertTrue(runtime.state().energy() == 32768, "energy retained");
                    helper.assertTrue(runtime.state().lubricant() == 100, "lubricant retained");
                    helper.assertTrue(runtime.outputStack().isEmpty(), "output empty");
                } else {
                    helper.assertTrue(runtime.state().energy() == 0, "energy consumed");
                    helper.assertTrue(runtime.state().lubricant() == 0, "lubricant consumed");
                    helper.assertTrue(runtime.outputStack().getCount() == 1, "one output");
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void bedrockOreFloorBlockEntityStateReset(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(1, 70, 1));
        var original = level.getBlockState(pos);
        try {
            for (var floorKind : List.of(
                    Gt6Blocks.BEDROCK_ORE_FLOOR,
                    Gt6Blocks.BEDROCK_SMALL_ORE_FLOOR)) {
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                helper.assertTrue(level.getBlockState(pos).isAir(), "air placed");
                level.setBlockAndUpdate(pos, floorKind.get().defaultBlockState());
                var be = level.getBlockEntity(pos);
                helper.assertTrue(be instanceof BedrockOreFloorBlockEntity, "floor block entity");
                helper.assertTrue(((BedrockOreFloorBlockEntity) be).state() == null, "state null");
                helper.assertTrue(
                        BedrockDrillRuntime.sampleAt(level, pos).cell()
                                == BedrockDrillDeposit.Cell.FOREIGN,
                        "foreign cell");
            }
        } finally {
            level.setBlockAndUpdate(pos, original);
        }
        helper.succeed();
    }

    private static BedrockDrillDeposit.Cell cell(
        List<BedrockDrillDeposit.Sample> samples, int i, int j
    ) {
        return samples.get(BedrockDrillDeposit.indexOf(i, j)).cell();
    }

    /** Controller at the tower top plus the 44 part cells and one ore deposit cell. */
    private static BlockPos buildTower(GameTestHelper helper) {
        Level level = helper.getLevel();
        // The gametest structures sit near y=-60, so the tower is raised until the
        // legacy `yCoord < 5` precondition and the y-5 deposit layer are meaningful.
        BlockPos controller = helper.absolutePos(new BlockPos(1, 70, 1));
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
                level.setBlockAndUpdate(controller.offset(i, -5, j),
                    Blocks.BEDROCK.defaultBlockState());
            }
        }
        // Nine sampled cells keep the rng(128) ore selector meaningful within the
        // 100-tick gametest budget (18/128 per run).
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                placeFloor(level, controller.offset(i, -5, j), Gt6Blocks.BEDROCK_ORE_FLOOR.get());
            }
        }
        return controller;
    }

    private static void fillBedrock(Level level, BlockPos controller) {
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                level.setBlockAndUpdate(controller.offset(i, -5, j),
                    Blocks.BEDROCK.defaultBlockState());
            }
        }
    }

    private static void placeFloor(Level level, BlockPos pos, net.minecraft.world.level.block.Block block) {
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        if (level.getBlockEntity(pos) instanceof BedrockOreFloorBlockEntity floor) {
            floor.initialize(DEPOSIT);
        }
    }
}
