// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestAssertException;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04LightSensorGameTests {

    private static final String TEMPLATE =
            "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos SENSOR = new BlockPos(3, 2, 3);
    private static final BlockPos TARGET = new BlockPos(3, 2, 2);

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void luminometerReadsTargetLight(GameTestHelper helper) {
        // Dark, enclosed stone box with air interior.
        for (int x = 0; x <= 6; x++) {
            for (int y = 0; y <= 5; y++) {
                for (int z = 0; z <= 6; z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    boolean shell = x == 0 || x == 6 || y == 0 || y == 5 || z == 0 || z == 6;
                    helper.setBlock(p, shell ? Blocks.STONE : Blocks.AIR);
                }
            }
        }

        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(31002).stream().findFirst().orElseThrow();
        var sensorBlock = Gt6Blocks.machineBlocks().get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path())).get();
        helper.setBlock(SENSOR, sensorBlock.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        MachineBlockEntity be = (MachineBlockEntity) helper.getBlockEntity(SENSOR);

        var state = be.sensorState();
        int guard = 0;
        while (state.mode() != SensorMode.GREATER) {
            state.cycleMode();
            if (++guard > SensorMode.values().length) {
                throw new GameTestAssertException("Could not select SensorMode.GREATER");
            }
        }
        state.setSetPoint(7);

        helper.startSequence()
                .thenIdle(10)
                .thenExecute(() -> {
                    tick(helper, be);
                    var reading = be.sensorReading()
                            .orElseThrow(() -> new GameTestAssertException("no reading (dark)"));
                    if (reading.value() != 0) {
                        throw new GameTestAssertException("dark target value " + reading.value());
                    }
                    if (be.sensorState().redstone() != 0) {
                        throw new GameTestAssertException("dark redstone " + be.sensorState().redstone());
                    }
                })
                .thenExecute(() -> helper.setBlock(TARGET, Blocks.GLOWSTONE))
                .thenIdle(10)
                .thenExecute(() -> {
                    tick(helper, be);
                    var reading = be.sensorReading()
                            .orElseThrow(() -> new GameTestAssertException("no reading (lit)"));
                    if (reading.value() != 15 || reading.max() != 15) {
                        throw new GameTestAssertException(
                                "lit reading " + reading.value() + "/" + reading.max());
                    }
                    if (be.sensorState().redstone() != 15) {
                        throw new GameTestAssertException("lit redstone " + be.sensorState().redstone());
                    }
                    int atSensor = helper.getLevel()
                            .getBrightness(net.minecraft.world.level.LightLayer.BLOCK,
                                    helper.absolutePos(SENSOR));
                    if (atSensor >= 15) {
                        throw new GameTestAssertException(
                                "sensor cell brightness " + atSensor + " not < 15");
                    }
                })
                .thenExecute(() -> helper.setBlock(TARGET, Blocks.AIR))
                .thenIdle(10)
                .thenExecute(() -> {
                    tick(helper, be);
                    var reading = be.sensorReading()
                            .orElseThrow(() -> new GameTestAssertException("no reading (cleared)"));
                    if (reading.value() != 0) {
                        throw new GameTestAssertException("cleared reading " + reading.value());
                    }
                    if (be.sensorState().redstone() != 0) {
                        throw new GameTestAssertException("cleared redstone " + be.sensorState().redstone());
                    }
                })
                .thenSucceed();
    }

    private static void tick(GameTestHelper helper, MachineBlockEntity be) {
        MachineBlockEntity.serverTick(
                helper.getLevel(),
                helper.absolutePos(SENSOR),
                helper.getBlockState(SENSOR),
                be);
    }
}
