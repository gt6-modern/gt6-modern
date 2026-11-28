// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;
import org.junit.jupiter.api.Test;

class B04TachometerMeasurementsTest {
    private static final SensorMeasurementKind KIND = SensorMeasurementKind.TACHOMETER;
    private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static CatalogTransportBlockEntity axle(int id) {
        var state = Gt6Blocks.catalogTransportBlocks().get(ResourceLocation.parse(
            "gt6modern:transport/rotational_axle/" + id)).get().defaultBlockState();
        return new CatalogTransportBlockEntity(BlockPos.ZERO, state);
    }

    @Test void everyRealAxleProfileReadsIdleRatedUnitsWithoutMutation() {
        for (var profile : CompleteTransportCatalog.loadDefault().entries(TransportKind.ROTATIONAL_AXLE)) {
            var owner = axle(profile.legacyId());
            var before = owner.saveWithoutMetadata(REGISTRIES);
            SensorReading expected = new SensorReading(0, profile.maximumPacketSize() * profile.bandwidth());
            assertTrue(expected.max() > 0);
            for (int repeat = 0; repeat < 5; repeat++) {
                assertEquals(expected, SensorTransportMeasurements.measureSource(KIND, owner));
                assertEquals(owner.axleRotationReading().orElseThrow(), SensorTransportMeasurements.measureSource(KIND, owner));
            }
            assertEquals(before, owner.saveWithoutMetadata(REGISTRIES));
            assertEquals(0, owner.axleRuntime().rotation());
        }
    }

    @Test void absentWrongAndGenericGearboxSourcesCannotInventMechanicalRating() {
        assertEquals(SensorReading.ZERO, SensorTransportMeasurements.measureSource(KIND, null));
        BlockEntity chest = ((EntityBlock) Blocks.CHEST).newBlockEntity(BlockPos.ZERO, Blocks.CHEST.defaultBlockState());
        assertEquals(SensorReading.ZERO, SensorTransportMeasurements.measureSource(KIND, chest));
        for (String path : new String[]{"electric_cable/28066", "laser_wire/24900"}) {
            var state = Gt6Blocks.catalogTransportBlocks().get(ResourceLocation.parse("gt6modern:transport/" + path))
                .get().defaultBlockState();
            assertEquals(SensorReading.ZERO, SensorTransportMeasurements.measureSource(KIND,
                new CatalogTransportBlockEntity(BlockPos.ZERO, state)));
        }
        // #485 / #456: the generic axle shells this used to exercise are no longer registered -
        // a dedicated transport block owns those identities now. The property under test is that
        // an ordinary catalogue machine cannot invent a mechanical rating, so any remaining
        // generic shell serves the same purpose.
        var genericShells = MachineCatalog.loadDefault().entries().stream()
            .filter(org.gt6modern.neoforge.registration.Gt6Blocks::ownsItsCatalogShell)
            .filter(entry -> entry.family() == org.gt6modern.core.machine.MachineFamily.BASIC_PROCESSING)
            .limit(3).toList();
        assertFalse(genericShells.isEmpty(), "generic catalogue shells must be exercised");
        for (var entry : genericShells) {
            var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(entry.id().toString())).get();
            var host = ((EntityBlock) block).newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
            assertEquals(SensorReading.ZERO, SensorTransportMeasurements.measureSource(KIND, host));
        }
        assertEquals(SensorReading.ZERO, SensorTransportMeasurements.measure(KIND, null, BlockPos.ZERO, Direction.UP));
        for (var kind : SensorMeasurementKind.values()) if (!kind.isTransportFlowFamily())
            assertThrows(IllegalArgumentException.class, () -> SensorTransportMeasurements.measureSource(kind, axle(24810)));
    }

    @Test void removedAndQuarantinedAxlesAreAbsentUntilValidStateReturns() {
        var owner = axle(24810);
        var valid = owner.saveWithoutMetadata(REGISTRIES);
        var unknown = valid.copy();
        unknown.getCompound("gt6modern_axle").putInt("schema", 900);
        owner.loadWithComponents(unknown, REGISTRIES);
        assertTrue(owner.hasUnreadableAxleState());
        assertEquals(SensorReading.ZERO, SensorTransportMeasurements.measureSource(KIND, owner));
        assertEquals(unknown.get("gt6modern_axle"), owner.saveWithoutMetadata(REGISTRIES).get("gt6modern_axle"));
        owner.loadWithComponents(valid, REGISTRIES);
        assertEquals(new SensorReading(0, 128), SensorTransportMeasurements.measureSource(KIND, owner));
        owner.setRemoved();
        assertEquals(SensorReading.ZERO, SensorTransportMeasurements.measureSource(KIND, owner));
    }

    @Test void existingElectricAndLaserMetersNeverTreatAxleAsTheirSource() {
        var owner = axle(24810);
        assertEquals(SensorReading.ZERO, SensorTransportMeasurements.measureSource(SensorMeasurementKind.ELECTROMETER, owner));
        assertEquals(SensorReading.ZERO, SensorTransportMeasurements.measureSource(SensorMeasurementKind.LASEROMETER, owner));
    }
    @Test void thirteenCustomGearboxesExposeSourceSpeedTimesSixteenAndActualOutput() {
        int[] ids = {24779,24789,24799,24809,24819,24829,24839,24849,24859,24869,24879,24889,24899};
        long[] speeds = {64,64,64,16,64,256,1024,4096,16384,65536,262144,1048576,4194304};
        assertEquals(13, MachineCatalog.loadDefault().entries().stream()
            .filter(entry -> entry.legacyClass().equals("MultiTileEntityGearBox")).count());
        for (int i = 0; i < ids.length; i++) {
            var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/gear_box/" + ids[i])).get();
            var host = assertInstanceOf(CustomGearboxBlockEntity.class,
                ((EntityBlock) block).newBlockEntity(BlockPos.ZERO, block.defaultBlockState()));
            assertEquals(new SensorReading(0, speeds[i] * 16), SensorTransportMeasurements.measureSource(KIND, host));
            host.configure(1 | 4);
            host.state().inject(0, 8, 3, false, (side, speed, packets) -> 0);
            host.state().tick((side, speed, packets) -> packets);
            assertEquals(new SensorReading(24, speeds[i] * 16), SensorTransportMeasurements.measureSource(KIND, host));
            assertEquals(SensorReading.ZERO, SensorTransportMeasurements.measureSource(SensorMeasurementKind.ELECTROMETER, host));
        }
    }
}
