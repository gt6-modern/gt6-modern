// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorState;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.MachineBlock;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * P12-E08 S2 redstone propagation: a real sensor in a real {@code Level} must
 * notify its neighbours whenever the emitted weak redstone changes.
 *
 * <p>Legacy {@code MultiTileEntitySensorTE} L154-157 calls
 * {@code causeBlockUpdate()} (full {@code notifyBlocksOfNeighborChange} plus
 * the comparator update) when the recomputed level differs, and its screwdriver
 * mode cycling does the same when the level drops to 0 (L238). The registered
 * {@code MachineBlock#isSignalSource} declaration only makes {@code getSignal}
 * queryable; consumers keep their previous power until a neighbour update
 * arrives, which is what these tests observe through a real redstone lamp.</p>
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class SensorRedstoneNeighbourGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    private static final MaterialId STEEL = MaterialId.gt6Modern("steel");
    private static final MaterialId SPRUCE = MaterialId.gt6Modern("spruce");

    private static final BlockPos SENSOR = new BlockPos(3, 2, 3);
    /** Connection side of the sensor ({@code FACING}); the sensor samples this neighbour. */
    private static final BlockPos CONTAINER = SENSOR.north();
    /** Not the connection side, so the sensor's weak redstone reaches this consumer. */
    private static final BlockPos LAMP = SENSOR.east();

    /** A sampled value crossing the set point must notify the adjacent lamp. */
    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public void risingSampledValueNotifiesTheAdjacentLamp(GameTestHelper helper) {
        SensorState state = placeSensorFixture(helper, SensorMode.GREATER);
        state.setSetPoint(0);
        if (lampLit(helper)) {
            throw new GameTestAssertException("fixture lamp was lit before the sensor emitted anything");
        }
        helper.startSequence()
            .thenIdle(2)
            .thenExecute(() -> addOneItem(helper))
            .thenIdle(2)
            .thenExecute(() -> {
                int emitted = helper.getLevel().getSignal(helper.absolutePos(SENSOR), Direction.EAST);
                if (emitted != 15) throw new GameTestAssertException(
                    "sensor did not emit 15 toward its non-connection face after the sampled value rose, saw " + emitted);
                if (!lampLit(helper)) throw new GameTestAssertException(
                    "the adjacent lamp kept its previous state after the sensor level rose");
            })
            .thenSucceed();
    }

    /** Cycling the mode so the level drops must notify the adjacent lamp as well. */
    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public void modeCycleThatDropsTheLevelNotifiesTheAdjacentLamp(GameTestHelper helper) {
        SensorState state = placeSensorFixture(helper, SensorMode.EQUAL);
        state.setSetPoint(0);
        helper.startSequence()
            .thenIdle(2)
            .thenExecute(() -> {
                int emitted = helper.getLevel().getSignal(helper.absolutePos(SENSOR), Direction.EAST);
                if (emitted != 15 || !lampLit(helper)) throw new GameTestAssertException(
                    "an EQUAL sensor on an empty container did not light the adjacent lamp, saw signal "
                        + emitted + " and lit=" + lampLit(helper));
            })
            .thenExecute(() -> {
                ServerPlayer player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
                try {
                    player.setGameMode(GameType.SURVIVAL);
                    player.setPos(helper.absolutePos(SENSOR).getX() + 2.0,
                        helper.absolutePos(SENSOR).getY(),
                        helper.absolutePos(SENSOR).getZ());
                    ItemStack screwdriver = tool("screwdriver", 5000L);
                    interactCenter(helper, player, screwdriver, Direction.SOUTH);
                    if (damageOf(screwdriver) != 5100L) throw new GameTestAssertException(
                        "one successful screwdriver action must add 100 wear, saw " + damageOf(screwdriver));
                } finally {
                    helper.getLevel().getServer().getPlayerList().remove(player);
                    player.discard();
                }
            })
            .thenIdle(6)
            .thenExecute(() -> {
                if (state.mode() != SensorMode.SMALLER) throw new GameTestAssertException(
                    "screwdriver cycling did not advance EQUAL to SMALLER, saw " + state.mode());
                int emitted = helper.getLevel().getSignal(helper.absolutePos(SENSOR), Direction.EAST);
                if (emitted != 0) throw new GameTestAssertException(
                    "sensor kept emitting after the mode cycle dropped its level, saw " + emitted);
                if (lampLit(helper)) throw new GameTestAssertException(
                    "the adjacent lamp was not re-evaluated after the sensor level dropped");
            })
            .thenSucceed();
    }

    /** Places container/lamp/sensor and returns the live sensor state in the given mode. */
    private static SensorState placeSensorFixture(GameTestHelper helper, SensorMode mode) {
        helper.setBlock(CONTAINER, Blocks.CHEST);
        helper.setBlock(LAMP, Blocks.REDSTONE_LAMP);
        helper.setBlock(SENSOR, sensorBlock().defaultBlockState()
            .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        if (helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
            helper.absolutePos(CONTAINER), Direction.SOUTH) == null) {
            throw new GameTestAssertException("the fixture chest exposes no item handler capability to sample");
        }
        MachineBlockEntity sensor = (MachineBlockEntity) helper.getBlockEntity(SENSOR);
        SensorState state = sensor.sensorState();
        if (state == null) throw new GameTestAssertException("the placed sensor carries no sensor runtime");
        while (state.mode() != mode) state.cycleMode();
        return state;
    }

    private static ItemStack tool(String form, long damage) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_tool_" + form)));
        ToolItemStateAdapter.write(stack, new ToolItemState(
            1, STEEL, SPRUCE, 100000L, damage, 0L, 0L, 0L, "default"));
        return stack;
    }

    private static long damageOf(ItemStack stack) {
        Optional<ToolItemState> state = ToolItemStateAdapter.read(stack);
        if (state.isEmpty()) throw new GameTestAssertException("tool stack carries no tool state");
        return state.get().damage();
    }

    private static void interactCenter(GameTestHelper helper, ServerPlayer player, ItemStack stack,
        Direction side) {
        BlockPos abs = helper.absolutePos(SENSOR);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
            new BlockHitResult(
                new Vec3(abs.getX() + 0.5 + side.getStepX() * 0.5,
                    abs.getY() + 0.5 + side.getStepY() * 0.5,
                    abs.getZ() + 0.5 + side.getStepZ() * 0.5),
                side, abs, false));
    }

    private static void addOneItem(GameTestHelper helper) {
        Container container = (Container) helper.getBlockEntity(CONTAINER);
        container.setItem(0, new ItemStack(Items.STONE));
        container.setChanged();
    }

    private static boolean lampLit(GameTestHelper helper) {
        return helper.getBlockState(LAMP).getValue(BlockStateProperties.LIT);
    }

    private static MachineBlock sensorBlock() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(31004).stream()
            .findFirst().orElseThrow();
        Block block = Gt6Blocks.machineBlocks()
            .get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path()))
            .get();
        if (!(block instanceof MachineBlock machineBlock)) {
            throw new GameTestAssertException("the catalog sensor block is not a MachineBlock");
        }
        return machineBlock;
    }
}
