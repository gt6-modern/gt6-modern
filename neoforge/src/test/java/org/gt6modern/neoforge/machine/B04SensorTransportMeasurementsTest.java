// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.transport.energy.ElectricWireState;
import org.gt6modern.core.transport.energy.LaserWireState;
import org.junit.jupiter.api.Test;

/**
 * Deterministic tests for transport-flow measurement. Uses real core wire
 * states with their account/inject/advance APIs; no mocking, no Minecraft
 * server. A null level must short-circuit to ZERO before any source access.
 */
class B04SensorTransportMeasurementsTest {

    private static ElectricWireState electricState() {
        return new ElectricWireState(32L, 8L, 0L);
    }

    private static LaserWireState laserState() {
        return new LaserWireState();
    }

    private static EnergyPacket eu(long magnitude, long packets) {
        return new EnergyPacket(StarterEnergyTypes.ELECTRICITY, magnitude, packets);
    }

    private static EnergyPacket lu(long magnitude, long packets) {
        return new EnergyPacket(StarterEnergyTypes.LIGHT, magnitude, packets);
    }

    @Test
    void electricReadingReflectsPreviousTickLastWattage() {
        ElectricWireState state = electricState();
        state.advanceTick(100L);
        state.accountAccepted(eu(10L, 3L), 3L, false);
        state.advanceTick(101L);

        assertEquals(30L, state.lastWattage());
        SensorReading reading = SensorTransportMeasurements.electricReading(state);
        assertEquals(30L, reading.value());
        assertEquals(32L * 8L, reading.max());
    }

    @Test
    void electricReadingMaxUsesPacketSizeTimesBandwidth() {
        ElectricWireState state = new ElectricWireState(1024L, 4L, 0L);
        SensorReading reading = SensorTransportMeasurements.electricReading(state);
        assertEquals(0L, reading.value(), "no accounting yet -> last wattage is zero");
        assertEquals(4096L, reading.max());
    }

    @Test
    void laserReadingReportsLastTransferredAndPinned65535Max() {
        LaserWireState state = laserState();
        state.advanceTick(1L);
        state.accountAccepted(lu(700L, 1L), 1L, false);
        state.advanceTick(2L);

        SensorReading reading = SensorTransportMeasurements.laserReading(state);
        assertEquals(700L, reading.value());
        assertEquals(65535L, reading.max());
    }

    @Test
    void laserReadingDoesNotClampReadingsAbove65535() {
        LaserWireState state = laserState();
        state.advanceTick(1L);
        state.accountAccepted(lu(100_000L, 1L), 1L, false);
        state.advanceTick(2L);

        SensorReading reading = SensorTransportMeasurements.laserReading(state);
        assertEquals(100_000L, reading.value(), "reading is reported as-is, not clamped to max");
        assertEquals(65535L, reading.max());
    }

    @Test
    void nullStateYieldsZero() {
        assertEquals(SensorReading.ZERO, SensorTransportMeasurements.electricReading(null));
        assertEquals(SensorReading.ZERO, SensorTransportMeasurements.laserReading(null));
    }

    @Test
    void helperDoesNotChangeElectricCounters() {
        ElectricWireState state = electricState();
        state.advanceTick(10L);
        state.accountAccepted(eu(16L, 2L), 2L, false);

        long packetsBefore = state.packetsThisTick();
        long wattsBefore = state.wattsThisTick();
        long lastBefore = state.lastWattage();
        int burnBefore = state.burnCounter();

        SensorTransportMeasurements.electricReading(state);

        assertEquals(packetsBefore, state.packetsThisTick());
        assertEquals(wattsBefore, state.wattsThisTick());
        assertEquals(lastBefore, state.lastWattage());
        assertEquals(burnBefore, state.burnCounter());
    }

    @Test
    void helperDoesNotChangeLaserCounters() {
        LaserWireState state = laserState();
        state.advanceTick(1L);
        state.accountAccepted(lu(500L, 1L), 1L, false);

        long thisTickBefore = state.transferredThisTick();
        long lastBefore = state.lastTransferred();

        SensorTransportMeasurements.laserReading(state);

        assertEquals(thisTickBefore, state.transferredThisTick());
        assertEquals(lastBefore, state.lastTransferred());
    }

    @Test
    void nonTransportKindIsRejected() {
        assertThrows(IllegalArgumentException.class, () ->
            SensorTransportMeasurements.measure(SensorMeasurementKind.ITEMOMETER, null, null, null));
        assertThrows(IllegalArgumentException.class, () ->
            SensorTransportMeasurements.measure(SensorMeasurementKind.THERMOMETER, null, null, null));
    }

    @Test
    void nullLevelYieldsZeroForSupportedKinds() {
        assertEquals(SensorReading.ZERO, SensorTransportMeasurements.measure(
            SensorMeasurementKind.ELECTROMETER, null, null, net.minecraft.core.Direction.NORTH));
        assertEquals(SensorReading.ZERO, SensorTransportMeasurements.measure(
            SensorMeasurementKind.LASEROMETER, null, null, net.minecraft.core.Direction.NORTH));
    }
}
