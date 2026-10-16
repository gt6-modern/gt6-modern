// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.Arrays;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorState;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.MachineBlock;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.SensorPanelCodec;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * B04 sensor panel stage: in-game coverage driven through
 * {@code player.gameMode.useItemOn} and the production {@link MachineBlock}.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04SensorPanelGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    private static final BlockPos SENSOR = new BlockPos(3, 3, 3);
    private static final MaterialId STEEL = MaterialId.gt6Modern("steel");
    private static final MaterialId SPRUCE = MaterialId.gt6Modern("spruce");

    // ------------------------------------------------------------------
    // 1. Real tools, set point and mode cycling.
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void sensorPanelActualToolsAndSetpoint(GameTestHelper helper) {
        MachineBlockEntity be = placeSensor(helper);
        ServerPlayer player = mockPlayer(helper, GameType.SURVIVAL);

        ItemStack screw = tool("screwdriver", 5000L);

        interactCenter(helper, player, screw, Direction.SOUTH);
        require(be.sensorState().mode() == SensorMode.PERCENT,
            "center screwdriver hit must cycle DISPLAY->PERCENT, saw " + be.sensorState().mode());
        interactCenter(helper, player, screw, Direction.SOUTH);
        require(be.sensorState().mode() == SensorMode.GREATER,
            "second center hit must cycle PERCENT->GREATER, saw " + be.sensorState().mode());
        require(damageOf(screw) == 5200L,
            "two mode cycles must add 200 wear, saw " + damageOf(screw));

        interactRaw(helper, player, ItemStack.EMPTY, Direction.SOUTH, 13.0 / 16.0, 9.0 / 16.0, 1.0);
        require(be.sensorState().setPoint() == 100,
            "top-plus click must add decimal 100, saw " + be.sensorState().setPoint());
        require(be.sensorState().averagingLength() == 1,
            "set point change must not touch averaging, saw " + be.sensorState().averagingLength());
        require(damageOf(screw) == 5200L,
            "empty-hand click must not change screwdriver wear, saw " + damageOf(screw));

        long before = damageOf(screw);
        interactRaw(helper, player, screw, Direction.SOUTH, 13.0 / 16.0, 9.0 / 16.0, 1.0);
        require(be.sensorState().averagingLength() == 101,
            "screwdriver top-plus step must go 1->101, saw " + be.sensorState().averagingLength());
        require(be.sensorState().setPoint() == 100,
            "screwdriver top-plus must not change set point, saw " + be.sensorState().setPoint());
        require(damageOf(screw) == before + 10L,
            "averaging step must add 10 wear, saw " + damageOf(screw));

        long afterAveraging = damageOf(screw);
        interactRaw(helper, player, screw, Direction.SOUTH, 0.5, 13.0 / 16.0, 1.0);
        require(be.sensorState().hexadecimal(),
            "display click must toggle hexadecimal on");
        require(damageOf(screw) == afterAveraging + 100L,
            "hex toggle must add 100 wear, saw " + damageOf(screw));

        interactRaw(helper, player, screw, Direction.SOUTH, 13.0 / 16.0, 9.0 / 16.0, 1.0);
        require(be.sensorState().averagingLength() == 357,
            "hex-mode top-plus must extend the window, saw " + be.sensorState().averagingLength());
        require(be.sensorState().setPoint() == 100,
            "screwdriver must never change set point, saw " + be.sensorState().setPoint());

        ItemStack broken = tool("screwdriver", 100000L);
        SensorMode modeBefore = be.sensorState().mode();
        int setPointBefore = be.sensorState().setPoint();
        int averagingBefore = be.sensorState().averagingLength();
        boolean hexBefore = be.sensorState().hexadecimal();
        interactCenter(helper, player, broken, Direction.SOUTH);
        require(be.sensorState().mode() == modeBefore, "broken screwdriver must not change mode");
        require(be.sensorState().setPoint() == setPointBefore, "broken screwdriver must not change set point");
        require(be.sensorState().averagingLength() == averagingBefore, "broken screwdriver must not change averaging");
        require(be.sensorState().hexadecimal() == hexBefore, "broken screwdriver must not change hex");
        require(damageOf(broken) == 100000L, "broken screwdriver must not gain wear");

        ItemStack soft = tool("softhammer", 5000L);
        Direction frontBefore = be.sensorFrontFacing();
        Direction inputBefore = be.sensorInputFacing();
        interactCenter(helper, player, soft, Direction.SOUTH);
        SensorState state = be.sensorState();
        require(state.mode() == SensorMode.DISPLAY, "soft hammer must reset mode, saw " + state.mode());
        require(state.setPoint() == 0, "soft hammer must reset set point, saw " + state.setPoint());
        require(state.averagingLength() == 1, "soft hammer must reset averaging, saw " + state.averagingLength());
        require(!state.hexadecimal(), "soft hammer must reset hex flag");
        require(state.displayed() == 0, "soft hammer must reset displayed, saw " + state.displayed());
        require(state.currentValue() == 0, "soft hammer must reset current value, saw " + state.currentValue());
        require(state.currentMax() == 0, "soft hammer must reset max, saw " + state.currentMax());
        require(be.sensorFrontFacing() == frontBefore && be.sensorInputFacing() == inputBefore,
            "soft hammer must not change facings");
        require(damageOf(soft) == 5100L, "soft hammer reset must add 100 wear, saw " + damageOf(soft));

        helper.succeed();
    }

    // ------------------------------------------------------------------
    // 2. Dual facing tools and container sampling.
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void sensorPanelDualFacingToolsAndSampling(GameTestHelper helper) {
        MachineBlockEntity be = placeSensor(helper);
        ServerPlayer player = mockPlayer(helper, GameType.SURVIVAL);

        ItemStack wrench = tool("wrench", 5000L);
        for (Direction d : Direction.values()) {
            interactCenter(helper, player, wrench, d);
            require(be.sensorFrontFacing() == d,
                "wrench on " + d + " must set front to " + d + ", saw " + be.sensorFrontFacing());
            require(be.sensorInputFacing() == d.getOpposite(),
                "wrench on " + d + " must set input to " + d.getOpposite()
                    + ", saw " + be.sensorInputFacing());
            require(be.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.NORTH,
                "wrench must not change the block facing");
        }
        interactCenter(helper, player, wrench, Direction.SOUTH);
        require(be.sensorFrontFacing() == Direction.SOUTH,
            "wrench on SOUTH must restore front SOUTH, saw " + be.sensorFrontFacing());
        require(be.sensorInputFacing() == Direction.NORTH,
            "wrench on SOUTH must set input NORTH, saw " + be.sensorInputFacing());

        BlockPos north = SENSOR.north();
        BlockPos up = SENSOR.above();
        helper.setBlock(north, Blocks.CHEST);
        helper.setBlock(up, Blocks.CHEST);
        fillChest(helper, north, 32);
        fillChest(helper, up, 7);

        MachineBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(SENSOR),
            helper.getBlockState(SENSOR), be);
        require(be.sensorState().currentValue() == 32,
            "itemometer must read the NORTH container (32), saw " + be.sensorState().currentValue());

        ItemStack monkey = tool("monkey_wrench", 5000L);
        interactCenter(helper, player, monkey, Direction.UP);
        require(be.sensorFrontFacing() == Direction.SOUTH,
            "monkey wrench must keep front SOUTH, saw " + be.sensorFrontFacing());
        require(be.sensorInputFacing() == Direction.UP,
            "monkey wrench on UP must set input UP, saw " + be.sensorInputFacing());
        MachineBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(SENSOR),
            helper.getBlockState(SENSOR), be);
        require(be.sensorState().currentValue() == 7,
            "itemometer must read the UP container (7), saw " + be.sensorState().currentValue());

        long monkeyBefore = damageOf(monkey);
        Direction inputBefore = be.sensorInputFacing();
        interactCenter(helper, player, monkey, Direction.SOUTH);
        require(be.sensorInputFacing() == inputBefore,
            "front-face monkey wrench must be rejected, saw " + be.sensorInputFacing());
        require(damageOf(monkey) == monkeyBefore,
            "rejected monkey wrench must not gain wear, saw " + damageOf(monkey));

        require(slotCount(helper, north, 0) == 32,
            "sampling must not change NORTH chest, saw " + slotCount(helper, north, 0));
        require(slotCount(helper, up, 0) == 7,
            "sampling must not change UP chest, saw " + slotCount(helper, up, 0));

        helper.succeed();
    }

    // ------------------------------------------------------------------
    // 3. Permission, persistence and visual snapshot.
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void sensorPanelPermissionPersistenceAndVisual(GameTestHelper helper) {
        MachineBlockEntity be = placeSensor(helper);
        be.sensorState().cycleMode();
        be.sensorState().cycleMode();
        be.sensorState().setSetPoint(64);
        be.sensorState().setAveragingLength(3);

        ServerPlayer restricted = mockPlayer(helper, GameType.ADVENTURE);
        ItemStack screw = tool("screwdriver", 5000L);
        SensorMode modeBefore = be.sensorState().mode();
        int setPointBefore = be.sensorState().setPoint();
        int averagingBefore = be.sensorState().averagingLength();

        interactCenter(helper, restricted, screw, Direction.SOUTH);
        require(be.sensorState().mode() == modeBefore, "restricted player must not change mode");
        require(be.sensorState().setPoint() == setPointBefore, "restricted player must not change set point");
        require(be.sensorState().averagingLength() == averagingBefore, "restricted player must not change averaging");
        require(damageOf(screw) == 5000L, "restricted player must not consume wear, saw " + damageOf(screw));

        restricted.setGameMode(GameType.SPECTATOR);
        interactRaw(helper, restricted, ItemStack.EMPTY, Direction.SOUTH, 13.0 / 16.0, 9.0 / 16.0, 1.0);
        require(be.sensorState().setPoint() == setPointBefore, "spectator must not change set point");
        require(be.sensorState().mode() == modeBefore, "spectator must not change mode");

        ServerPlayer permitted = mockPlayer(helper, GameType.SURVIVAL);
        interactRaw(helper, permitted, ItemStack.EMPTY, Direction.SOUTH, 13.0 / 16.0, 9.0 / 16.0, 1.0);
        require(be.sensorState().setPoint() == 164,
            "permitted player must change set point to 164, saw " + be.sensorState().setPoint());

        SensorState state = be.sensorState();
        state.toggleHexadecimal();
        state.tick(9, 100);
        state.tick(12, 200);
        be.setSensorFacings(Direction.EAST, Direction.UP);

        SensorState.Snapshot snapshot = state.snapshot();
        CompoundTag saved = be.saveWithoutMetadata(helper.getLevel().registryAccess());
        BlockState blockState = helper.getBlockState(SENSOR);
        helper.setBlock(SENSOR, Blocks.AIR);
        helper.setBlock(SENSOR, blockState);
        MachineBlockEntity restored = (MachineBlockEntity) helper.getBlockEntity(SENSOR);
        if (restored == null) throw new GameTestAssertException("restored sensor has no block entity");
        restored.loadWithComponents(saved, helper.getLevel().registryAccess());
        SensorState restoredState = restored.sensorState();
        require(restoredState.mode() == snapshot.mode(),
            "persisted mode mismatch, saw " + restoredState.mode());
        require(restoredState.hexadecimal() == snapshot.hexadecimal(), "persisted hex mismatch");
        require(restoredState.displayed() == snapshot.displayed(),
            "persisted displayed mismatch, saw " + restoredState.displayed());
        require(restoredState.setPoint() == snapshot.setPoint(),
            "persisted set point mismatch, saw " + restoredState.setPoint());
        require(restoredState.currentValue() == snapshot.currentValue(),
            "persisted current value mismatch, saw " + restoredState.currentValue());
        require(restoredState.currentMax() == snapshot.currentMax(),
            "persisted current max mismatch, saw " + restoredState.currentMax());
        require(restoredState.averagingIndex() == snapshot.averagingIndex(),
            "persisted averaging index mismatch, saw " + restoredState.averagingIndex());
        require(Arrays.equals(restoredState.averagingValues(), snapshot.averagingValues()),
            "persisted averaging array mismatch");
        require(restored.sensorFrontFacing() == Direction.EAST,
            "persisted front facing mismatch, saw " + restored.sensorFrontFacing());
        require(restored.sensorInputFacing() == Direction.UP,
            "persisted input facing mismatch, saw " + restored.sensorInputFacing());

        CompoundTag updateTag = restored.getUpdateTag(helper.getLevel().registryAccess());
        CompoundTag visualTag = updateTag.getCompound("gt6modern_sensor_visual");
        if (visualTag.isEmpty() && !updateTag.contains("gt6modern_sensor_visual", Tag.TAG_COMPOUND)) {
            throw new GameTestAssertException("update tag must carry the compact sensor visual");
        }
        require(!visualTag.contains("averaging", Tag.TAG_INT_ARRAY),
            "visual payload must not carry the averaging array");
        require(visualTag.contains("averaging_length", Tag.TAG_INT),
            "visual payload must carry averaging_length");
        SensorPanelCodec.Visual visual = SensorPanelCodec.loadVisual(visualTag);
        SensorPanelCodec.Visual actual = restored.sensorPanelVisual();
        require(visual.equals(actual),
            "parsed visual must match actual sensor state, parsed " + visual + " actual " + actual);

        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Fixtures.
    // ------------------------------------------------------------------

    private static ServerPlayer mockPlayer(GameTestHelper helper, GameType gameType) {
        ServerPlayer player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(gameType);
        player.setPos(helper.absolutePos(SENSOR).getX() + 2.0,
            helper.absolutePos(SENSOR).getY(),
            helper.absolutePos(SENSOR).getZ());
        return player;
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
        interactRaw(helper, player, stack, side,
            0.5 + side.getStepX() * 0.5,
            0.5 + side.getStepY() * 0.5,
            0.5 + side.getStepZ() * 0.5);
    }

    private static void interactRaw(GameTestHelper helper, ServerPlayer player, ItemStack stack,
        Direction side, double x, double y, double z) {
        BlockPos abs = helper.absolutePos(SENSOR);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
            new BlockHitResult(new Vec3(abs.getX() + x, abs.getY() + y, abs.getZ() + z),
                side, abs, false));
    }

    private static MachineBlockEntity placeSensor(GameTestHelper helper) {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().ofFamily(org.gt6modern.core.machine.MachineFamily.SENSOR).stream()
            .filter(e -> "MultiTileEntityItemometer".equals(e.legacyClass()))
            .findFirst()
            .orElseThrow(() -> new GameTestAssertException(
                "no itemometer entry in the SENSOR family"));
        Block block = Gt6Blocks.machineBlocks()
            .get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path()))
            .get();
        if (!(block instanceof MachineBlock machineBlock)) {
            throw new GameTestAssertException("the catalog sensor block is not a MachineBlock");
        }
        helper.setBlock(SENSOR, machineBlock.defaultBlockState()
            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        MachineBlockEntity be = (MachineBlockEntity) helper.getBlockEntity(SENSOR);
        if (be == null) throw new GameTestAssertException("placed sensor carries no block entity");
        if (be.sensorState() == null) {
            throw new GameTestAssertException("the placed sensor carries no sensor runtime");
        }
        return be;
    }

    private static void fillChest(GameTestHelper helper, BlockPos pos, int count) {
        net.minecraft.world.Container container = (net.minecraft.world.Container) helper.getBlockEntity(pos);
        container.setItem(0, new ItemStack(Items.COBBLESTONE, count));
        container.setChanged();
    }

    private static int slotCount(GameTestHelper helper, BlockPos pos, int slot) {
        net.minecraft.world.Container container = (net.minecraft.world.Container) helper.getBlockEntity(pos);
        return container.getItem(slot).getCount();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
