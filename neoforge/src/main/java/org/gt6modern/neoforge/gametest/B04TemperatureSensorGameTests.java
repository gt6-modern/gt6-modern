// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.machine.tool.ToolThermalCatalog;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.ToolMoldBlockEntity;
import org.gt6modern.neoforge.machine.ToolThermalEnvironment;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04TemperatureSensorGameTests {

    private static final BlockPos SENSOR = new BlockPos(3, 2, 3);
    private static final BlockPos TARGET = SENSOR.north();

    private static MachineCatalogEntry entry(int id) {
        return MachineCatalog.loadDefault().getByLegacyId(id).stream().findFirst()
                .orElseThrow(() -> new GameTestAssertException("no machine for legacy id " + id));
    }

    private static void setMachine(GameTestHelper helper, BlockPos pos, MachineCatalogEntry entry, Direction facing) {
        var block = Gt6Blocks.machineBlocks()
                .get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path())).get();
        var state = block.defaultBlockState();
        if (state.hasProperty(HorizontalDirectionalBlock.FACING)) {
            state = state.setValue(HorizontalDirectionalBlock.FACING, facing);
        }
        helper.setBlock(pos, state);
    }

    private static SensorReading sample(GameTestHelper helper, BlockPos pos) {
        MachineBlockEntity be = (MachineBlockEntity) helper.getBlockEntity(pos);
        MachineBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(pos), helper.getBlockState(pos), be);
        return be.sensorReading().orElseThrow(() -> new GameTestAssertException("no sensor reading"));
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 40)
    public void thermometerReadsAmbientThenFire(GameTestHelper helper) {
        setMachine(helper, SENSOR, entry(31000), Direction.NORTH);

        float ambient = ToolThermalEnvironment.ambientKelvin(helper.getLevel(), helper.absolutePos(TARGET));

        SensorReading baseline = sample(helper, SENSOR);
        require(Math.abs(baseline.value() - ambient) <= 0.01f,
                "ambient " + baseline.value() + " != " + ambient);
        require(baseline.max() == 0.0f, "baseline max " + baseline.max());

        helper.setBlock(TARGET.below(), Blocks.NETHERRACK);
        helper.setBlock(TARGET, Blocks.FIRE);
        SensorReading onFire = sample(helper, SENSOR);
        require(Math.abs(onFire.value() - 473.0f) <= 0.01f, "fire value " + onFire.value());
        require(onFire.max() == 0.0f, "fire max " + onFire.max());

        helper.setBlock(TARGET, Blocks.AIR);
        helper.setBlock(TARGET.north(), Blocks.LAVA);
        SensorReading onLava = sample(helper, SENSOR);
        require(Math.abs(onLava.value() - 773.0f) <= 0.01f, "lava value " + onLava.value());
        require(onLava.max() == 0.0f, "lava max " + onLava.max());

        helper.setBlock(TARGET.north(), Blocks.AIR);
        helper.setBlock(TARGET, Blocks.NETHERRACK);
        helper.setBlock(TARGET.above(), Blocks.FIRE);
        require(helper.getBlockState(TARGET.above()).is(Blocks.FIRE), "fire did not place above target");
        SensorReading aboveFire = sample(helper, SENSOR);
        require(Math.abs(aboveFire.value() - 473.0f) <= 0.01f, "above fire value " + aboveFire.value());
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 40)
    public void basinProviderPriorityOverLava(GameTestHelper helper) {
        setMachine(helper, SENSOR, entry(31000), Direction.NORTH);

        MachineCatalogEntry basin = entry(1755);
        setMachine(helper, TARGET, basin, Direction.NORTH);
        ToolMoldBlockEntity mold = (ToolMoldBlockEntity) helper.getBlockEntity(TARGET);
        float baseline = mold.temperatureKelvin();

        helper.setBlock(TARGET.north(), Blocks.LAVA);

        SensorReading reading = sample(helper, SENSOR);
        require(Math.abs(reading.value() - baseline) <= 0.01f,
                "provider priority broken: " + reading.value() + " != " + baseline);
        float profileMax = ToolThermalCatalog.all().get(basin.id()).maximumTemperatureKelvin();
        require(profileMax > baseline, "catalog max invalid: " + profileMax);
        require(Math.abs(reading.max() - profileMax) <= 0.01f,
                "reading max " + reading.max() + " != " + profileMax);
        helper.succeed();
    }
}
