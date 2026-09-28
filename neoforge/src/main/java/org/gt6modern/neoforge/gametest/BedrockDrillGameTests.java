// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import com.mojang.logging.LogUtils;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.multiblock.BedrockDrillDeposit;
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

        // Legacy unformed multiblocks accept nothing (P12-E09 S4), so the energy and
        // lubricant are offered once the tower has formed.
        helper.runAfterDelay(4, () -> {
            MachineBlockEntity machine = (MachineBlockEntity) level.getBlockEntity(controller);
            helper.assertTrue(machine != null && machine.multiblockFormedState().formed(),
                "the tower must form before it accepts energy");
            var energy = level.getCapability(
                Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, controller, Direction.UP);
            helper.assertTrue(energy != null, "the drill exposes its RU input");
            long injected = 4096L * 1024L;
            energy.receive(new EnergyPacket(energy.energyType(), 4096, 1024), false);

            var tank = level.getCapability(Capabilities.FluidHandler.BLOCK, controller, Direction.UP);
            helper.assertTrue(tank != null, "the drill exposes its lubricant tank");
            int filled = tank.fill(new FluidStack(
                BuiltInRegistries.FLUID.get(BedrockDrillRuntime.LUBRICANT), 1000),
                IFluidHandler.FluidAction.EXECUTE);
            helper.assertTrue(filled == 1000, "the tank accepts lubricant: " + filled);

            // The rng(128) ore selector only hits on a minority of runs, so the
            // assertions cover the invariant pair (energy + lubricant) and require the
            // sampled material to appear at least once across many runs. The gametest
            // timeout is 100 ticks, hence 4 + 80.
            helper.runAfterDelay(80, () -> {
                BedrockDrillRuntime drill = machine.bedrockDrill();
                helper.assertTrue(drill != null, "the drill runtime must exist");
                long spent = injected - drill.state().energy();
                helper.assertTrue(spent % org.gt6modern.core.multiblock.BedrockDrillRunState
                    .ENERGY_PER_RUN == 0, "energy is spent in whole 32768 runs, spent " + spent);
                int runs = (int) (spent
                    / org.gt6modern.core.multiblock.BedrockDrillRunState.ENERGY_PER_RUN);
                helper.assertTrue(runs >= 1, "at least one extraction must have run");
                helper.assertTrue(drill.state().lubricant() == 1000 - 100 * runs,
                    "each run pays 100 mB: runs=" + runs + " lubricant=" + drill.state().lubricant());

                var content = level.getCapability(
                    Capabilities.ItemHandler.BLOCK, chestPos, Direction.DOWN);
                helper.assertTrue(content != null, "the chest above exposes an item handler");
                int oreItems = 0;
                int stoneItems = 0;
                int dustItems = 0;
                int foreign = 0;
                for (int slot = 0; slot < content.getSlots(); slot++) {
                    ItemStack stack = content.getStackInSlot(slot);
                    if (stack.isEmpty()) {
                        continue;
                    }
                    if (stack.is(Blocks.COBBLESTONE.asItem())
                        || stack.is(Blocks.COBBLED_DEEPSLATE.asItem())
                        || stack.is(Blocks.NETHERRACK.asItem())) {
                        stoneItems += stack.getCount();
                        continue;
                    }
                    MaterialId material = MaterialFormStacks.material(stack);
                    if (DEPOSIT.primaryMaterial().equals(material)) {
                        oreItems += stack.getCount();
                    } else if (MaterialId.gt6Modern("bedrock").equals(material)) {
                        dustItems += stack.getCount();
                    } else {
                        foreign += stack.getCount();
                    }
                }
                helper.assertTrue(stoneItems + oreItems > 0,
                    "the drill must have produced something");
                helper.assertTrue(oreItems > 0,
                    "over " + runs + " runs the sampled material must appear");
                helper.assertTrue(foreign == 0,
                    "no unrelated materials may be produced, got " + foreign);
                LOGGER.info(
                    "BEDROCK-DRILL-EXTRACT-GAMETEST-OK runs={} energy={} lubricant={} ore={} stone={} dust={}",
                    runs, drill.state().energy(), drill.state().lubricant(),
                    oreItems, stoneItems, dustItems);
                helper.succeed();
            });
        });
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
