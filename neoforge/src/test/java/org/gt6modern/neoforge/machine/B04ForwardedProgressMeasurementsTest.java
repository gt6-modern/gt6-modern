// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.machine.ExtenderRuntime.Profile;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.BrassItemPipeBlockEntity;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;
import org.junit.jupiter.api.Test;

/**
 * B04 progressmeter one-hop extender/bridge forwarding checks against the
 * production qualification seam {@link ExtenderTargetResolver#acceptsProgressTarget}
 * and the real registered relay/machine/transport block entities. Real relay hosts
 * are constructed from the registered exact profile entries so that
 * {@link MachineBlockEntity#extender()} is produced by production code. No mocks,
 * no reflection and no invented level are used; world identity, unload, natural
 * post and real routing coverage lives in the native world tests.
 */
class B04ForwardedProgressMeasurementsTest {

    // ---- fixtures ---------------------------------------------------

    private static CatalogTransportBlockEntity newTransport(TransportKind kind, BlockPos pos) {
        TransportCatalogEntry entry = CompleteTransportCatalog.loadDefault().entries(kind).stream()
                .findFirst()
                .orElseThrow(() -> new AssertionError("no registered transport entry for " + kind));
        Block block = Gt6Blocks.catalogTransportBlocks()
                .get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path()))
                .get();
        return new CatalogTransportBlockEntity(pos, block.defaultBlockState());
    }

    private static BrassItemPipeBlockEntity newBrassPipe(BlockPos pos) {
        return new BrassItemPipeBlockEntity(pos, brassState());
    }

    private static BlockState brassState() {
        return Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState();
    }

    private static BlockEntity newMachine(int legacyId) {
        List<MachineCatalogEntry> entries = MachineCatalog.loadDefault().getByLegacyId(legacyId);
        if (entries.isEmpty()) {
            throw new AssertionError("no registered machine entry " + legacyId);
        }
        MachineCatalogEntry entry = entries.get(0);
        Block block = Gt6Blocks.machineBlocks()
                .get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path())).get();
        return ((EntityBlock) block).newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }

    private static MachineBlockEntity newRelay(int legacyId) {
        BlockEntity host = newMachine(legacyId);
        assertTrue(host instanceof MachineBlockEntity, "relay host type for " + legacyId);
        return (MachineBlockEntity) host;
    }

    /** Registered mass-storage host; its profile is not a relay, so extender() stays null. */
    private static MachineBlockEntity massStorageHost() {
        return (MachineBlockEntity) newMachine(6998);
    }

    private static BlockEntity barrelHost() {
        return newMachine(32715);
    }

    private static final int[] RELAY_IDS = {30000, 30001, 30002, 30255, 30500, 30501, 30502, 30755};

    private static final Profile[] ITEM_PROFILES = {
            Profile.EXTENDER_INVENTORY, Profile.EXTENDER_BOTH,
            Profile.BRIDGE_INVENTORY, Profile.BRIDGE_BOTH};

    private static final Profile[] FLUID_PROFILES = {
            Profile.EXTENDER_FLUID, Profile.BRIDGE_FLUID};

    private static final Profile[] UNIVERSAL_PROFILES = {
            Profile.EXTENDER_UNIVERSAL, Profile.BRIDGE_UNIVERSAL};

    // ---- real relay construction -----------------------------------

    @Test
    void registeredRelayEntriesProduceExactProfilesAndRuntimes() {
        assertEquals(8, RELAY_IDS.length, "relay profile count");
        for (int id : RELAY_IDS) {
            MachineBlockEntity host = newRelay(id);
            ExtenderRuntime runtime = host.extender();
            assertNotNull(runtime, "production runtime for relay " + id);
            Profile profile = Profile.lookup(id, host.entry().legacyClass());
            assertNotNull(profile, "exact profile id+class " + id);
            assertEquals(profile, runtime.profile(), "profile matches entry " + id);
            assertEquals(id, runtime.profile().legacyId(), "profile id " + id);
        }
    }

    // ---- profile qualification -------------------------------------

    @Test
    void itemPipeAndBrassPipeQualifyForItemAndUniversalProfiles() {
        CatalogTransportBlockEntity catalogPipe =
                newTransport(TransportKind.ITEM_PIPE, BlockPos.ZERO);
        BrassItemPipeBlockEntity brassPipe = newBrassPipe(BlockPos.ZERO);
        for (Profile profile : ITEM_PROFILES) {
            assertTrue(ExtenderTargetResolver.acceptsProgressTarget(profile, catalogPipe),
                    "catalog item pipe " + profile);
            assertTrue(ExtenderTargetResolver.acceptsProgressTarget(profile, brassPipe),
                    "brass item pipe " + profile);
        }
        for (Profile profile : UNIVERSAL_PROFILES) {
            assertTrue(ExtenderTargetResolver.acceptsProgressTarget(profile, catalogPipe),
                    "catalog item pipe " + profile);
            assertTrue(ExtenderTargetResolver.acceptsProgressTarget(profile, brassPipe),
                    "brass item pipe " + profile);
        }
        for (Profile profile : FLUID_PROFILES) {
            assertFalse(ExtenderTargetResolver.acceptsProgressTarget(profile, catalogPipe),
                    "catalog item pipe " + profile);
            assertFalse(ExtenderTargetResolver.acceptsProgressTarget(profile, brassPipe),
                    "brass item pipe " + profile);
        }
        // The real provider exists, but an unplaced terminal has no authoritative server epoch.
        assertEquals(new SensorReading(0, 64), brassPipe.progressSensorReading(42));
        assertEquals(SensorReading.ZERO,
                presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, brassPipe)));
    }

    @Test
    void nonItemTerminalsRejectedByAllNonUniversalProfiles() {
        CatalogTransportBlockEntity fluid = newTransport(TransportKind.FLUID_PIPE, BlockPos.ZERO);
        CatalogTransportBlockEntity electric = newTransport(TransportKind.ELECTRIC_WIRE, BlockPos.ZERO);
        CatalogTransportBlockEntity redstone = newTransport(TransportKind.REDSTONE_WIRE, BlockPos.ZERO);
        CatalogTransportBlockEntity logistics = newTransport(TransportKind.LOGISTICS_WIRE, BlockPos.ZERO);
        BlockEntity mass = massStorageHost();
        BlockEntity barrel = barrelHost();
        SpawnerBlockEntity spawner =
                new SpawnerBlockEntity(BlockPos.ZERO, Blocks.SPAWNER.defaultBlockState());
        ChestBlockEntity chest =
                new ChestBlockEntity(BlockPos.ZERO, Blocks.CHEST.defaultBlockState());
        BlockEntity[] terminals = {fluid, electric, redstone, logistics, mass, barrel, spawner, chest};

        for (BlockEntity terminal : terminals) {
            for (Profile profile : ITEM_PROFILES) {
                assertFalse(ExtenderTargetResolver.acceptsProgressTarget(profile, terminal),
                        "non-item terminal accepted by " + profile + ": " + terminal.getClass().getName());
            }
            for (Profile profile : FLUID_PROFILES) {
                assertFalse(ExtenderTargetResolver.acceptsProgressTarget(profile, terminal),
                        "non-item terminal accepted by " + profile + ": " + terminal.getClass().getName());
            }
            for (Profile profile : UNIVERSAL_PROFILES) {
                assertTrue(ExtenderTargetResolver.acceptsProgressTarget(profile, terminal),
                        "universal must accept " + terminal.getClass().getName());
            }
        }
    }

    @Test
    void fluidOnlyProfilesNeverForwardAnyTerminal() {
        CatalogTransportBlockEntity pipe = newTransport(TransportKind.ITEM_PIPE, BlockPos.ZERO);
        BrassItemPipeBlockEntity brassPipe = newBrassPipe(BlockPos.ZERO);
        SpawnerBlockEntity spawner =
                new SpawnerBlockEntity(BlockPos.ZERO, Blocks.SPAWNER.defaultBlockState());
        for (Profile profile : FLUID_PROFILES) {
            assertFalse(ExtenderTargetResolver.acceptsProgressTarget(profile, pipe));
            assertFalse(ExtenderTargetResolver.acceptsProgressTarget(profile, brassPipe));
            assertFalse(ExtenderTargetResolver.acceptsProgressTarget(profile, spawner));
        }
    }

    @Test
    void nullProfileOrTargetNeverQualifies() {
        CatalogTransportBlockEntity pipe = newTransport(TransportKind.ITEM_PIPE, BlockPos.ZERO);
        assertFalse(ExtenderTargetResolver.acceptsProgressTarget(null, pipe));
        assertFalse(ExtenderTargetResolver.acceptsProgressTarget(Profile.EXTENDER_UNIVERSAL, null));
        assertFalse(ExtenderTargetResolver.acceptsProgressTarget(null, null));
    }

    @Test
    void removedTargetNeverQualifies() {
        CatalogTransportBlockEntity pipe = newTransport(TransportKind.ITEM_PIPE, BlockPos.ZERO);
        pipe.setRemoved();
        assertFalse(ExtenderTargetResolver.acceptsProgressTarget(Profile.EXTENDER_UNIVERSAL, pipe));
        assertFalse(ExtenderTargetResolver.acceptsProgressTarget(Profile.EXTENDER_INVENTORY, pipe));
    }

    // ---- pure side helper ------------------------------------------

    @Test
    void targetSideCoversAllSixSidesAndFrontEqualsSecond() {
        for (Direction front : Direction.values()) {
            for (Direction second : Direction.values()) {
                for (Direction access : Direction.values()) {
                    Direction expected = access == front ? second : front;
                    assertEquals(expected, ExtenderTargetResolver.targetSide(front, second, access),
                            "targetSide " + front + "/" + second + "/" + access);
                }
            }
        }
        // front == second: access equal to front returns second (== front).
        assertEquals(Direction.SOUTH,
                ExtenderTargetResolver.targetSide(Direction.SOUTH, Direction.SOUTH, Direction.SOUTH));
        assertEquals(Direction.SOUTH,
                ExtenderTargetResolver.targetSide(Direction.SOUTH, Direction.SOUTH, Direction.NORTH));
        assertEquals(Direction.NORTH,
                ExtenderTargetResolver.targetSide(Direction.NORTH, Direction.NORTH, Direction.NORTH));
    }

    // ---- unresolved one-hop target ----------------------------------

    @Test
    void nullAccessOrNoRuntimeResolveToNoTarget() {
        MachineBlockEntity relay = newRelay(30255);
        assertNotNull(relay.extender(), "production runtime attached for the universal relay");
        assertNull(ExtenderTargetResolver.progressTarget(relay, null), "null access");
        assertNull(ExtenderTargetResolver.progressTarget(null, Direction.NORTH), "null host");

        // Real mass-storage host is not a relay: production extender() stays null.
        MachineBlockEntity mass = massStorageHost();
        assertNull(mass.extender(), "non-relay machine has no runtime");
        assertNull(ExtenderTargetResolver.progressTarget(mass, Direction.NORTH),
                "non-relay host has no target");
    }

    @Test
    void relayWithoutLoadedWorldResolvesToNoTarget() {
        MachineBlockEntity relay = newRelay(30000);
        assertNotNull(relay.extender(), "production runtime attached");
        assertNull(relay.getLevel(), "registered relay has no world in this fixture");
        assertNull(ExtenderTargetResolver.progressTarget(relay, Direction.NORTH),
                "no server level => no target");
    }

    @Test
    void removedRelayHostResolvesToNoTarget() {
        MachineBlockEntity relay = newRelay(30255);
        assertNotNull(relay.extender(), "production runtime attached");
        relay.setRemoved();
        // This unit fixture has no level, so this proves removed-host rejection
        // alongside the no-world path; loaded removed identity is native coverage.
        assertNull(ExtenderTargetResolver.progressTarget(relay, Direction.NORTH),
                "removed host => no target");
    }

    // ---- relay/leaf behaviour --------------------------------------

    @Test
    void measureSourceOnRelayItselfRemainsZero() {
        for (int id : RELAY_IDS) {
            MachineBlockEntity relay = newRelay(id);
            assertNotNull(relay.extender(), "runtime for relay " + id);
            assertEquals(SensorReading.ZERO,
                    presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, relay)),
                    "relay leaf ZERO " + id);
        }
    }

    @Test
    void unsupportedLeavesRemainZEROThroughMeasureSource() {
        ChestBlockEntity chest =
                new ChestBlockEntity(BlockPos.ZERO, Blocks.CHEST.defaultBlockState());
        assertEquals(SensorReading.ZERO,
                presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, chest)));
    }

    // ---- world entry argument gates --------------------------------

    @Test
    void worldEntryRejectsNullAndWrongKind() {
        Level none = null;
        assertThrows(IllegalArgumentException.class,
                () -> presentProgressReading(SensorProgressMeasurements.measure(null, none, null, null)));
        assertThrows(IllegalArgumentException.class, () -> presentProgressReading(SensorProgressMeasurements.measure(
                SensorMeasurementKind.FLUIDOMETER, none, null, null)));
    }

    private static org.gt6modern.core.machine.sensor.SensorReading presentProgressReading(
            java.util.Optional<org.gt6modern.core.machine.sensor.SensorReading> reading) {
        org.junit.jupiter.api.Assertions.assertTrue(reading.isPresent(),
            "existing progress source must remain representable");
        return reading.orElseThrow();
    }
}
