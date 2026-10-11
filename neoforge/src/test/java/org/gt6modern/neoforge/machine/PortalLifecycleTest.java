// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.machine.portal.PortalEndpoint;
import org.gt6modern.core.machine.portal.PortalRedstoneRelay;
import org.gt6modern.core.machine.portal.PortalSide;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * P12-E08 lifecycle cleanup: legacy {@code onServerStart/onServerStop} clears
 * the static portal lists (MultiTileEntityMiniPortal L209-210); the modern
 * equivalents are the channel pairing registry and the relay registry. The
 * block-entity teardown path (setRemoved/onChunkUnloaded) unregisters the
 * portal like legacy disableThisPortal.
 */
class PortalLifecycleTest {

    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final BlockPos POS = new BlockPos(7, 64, -3);
    private static final int NORTH = 2;

    @AfterEach
    void resetChannels() {
        PortalLifecycleCleanup.resetPortalState();
    }

    private static MachineCatalogEntry portalEntry() {
        return MachineCatalog.loadDefault().ofFamily(MachineFamily.PORTAL).stream()
                .filter(entry -> entry.legacyId() == 32001)
                .findFirst().orElseThrow();
    }

    private static MachineBlockEntity portalBlockEntity() {
        return new MachineBlockEntity(
                BlockEntityType.FURNACE, POS, Blocks.FURNACE.defaultBlockState(), portalEntry());
    }

    @Test
    void serverLifecycleResetEmptiesBothRegistries() {
        // Seed both registries exactly as live portals would.
        PortalChannels.pairingFor("twilight").register(
                new PortalEndpoint(1, "twilight", PortalSide.A, "minecraft:overworld", 0, 64, 0, true));
        PortalChannels.pairingFor("twilight").register(
                new PortalEndpoint(2, "twilight", PortalSide.B, "twilightforest:twilight_forest", 40, 64, 0, true));
        PortalRedstoneRelay relay = PortalRedstoneChannels.register(1);
        PortalRedstoneChannels.stage(1, NORTH, 9, 4);
        relay.commitTick();
        assertEquals(9, PortalRedstoneChannels.relay(1).redstoneOut(NORTH));

        PortalLifecycleCleanup.resetPortalState();

        assertNull(PortalRedstoneChannels.relay(1), "relay states are cleared on server start/stop");
        assertNull(PortalChannels.pairingFor("twilight").targetOf(1),
                "pairing endpoints are cleared on server start/stop (legacy list clear)");
        assertNull(PortalChannels.pairingFor("twilight").targetOf(2));
        PortalRedstoneRelay fresh = PortalRedstoneChannels.register(1);
        org.junit.jupiter.api.Assertions.assertNotSame(relay, fresh,
                "post-reset registration starts fresh state (rebuildable, never persisted)");
    }

    @Test
    void registeredEndpointIsReadOnlyIdentityAccessor() {
        MachineBlockEntity be = portalBlockEntity();
        assertNull(be.portal().registeredEndpoint(), "inactive runtime has no live endpoint");

        be.activatePortalByPlayer(true);
        assertNull(be.portal().registeredEndpoint(), "active but unregistered runtime has no endpoint");

        be.portal().registerForTest(55);
        PortalChannels.pairingFor(be.portal().channel()).register(
                new PortalEndpoint(55, be.portal().channel(), PortalSide.A, "minecraft:overworld", 7, 64, -3, true));
        PortalEndpoint endpoint = be.portal().registeredEndpoint();
        assertNotNull(endpoint, "registered active runtime exposes its live endpoint");
        assertEquals(55, endpoint.nodeId());
        assertEquals(be.portal().channel(), endpoint.channel());
        assertEquals(7, endpoint.x());
        assertEquals(64, endpoint.y());
        assertEquals(-3, endpoint.z());

        // Read-only accessor: no registry mutation.
        assertEquals(55, be.portal().registeredEndpoint().nodeId());
    }

    @Test
    void blockEntityTeardownUnregistersPairingAndRelayAndDropsOutputs() {
        MachineBlockEntity be = portalBlockEntity();
        be.activatePortalByPlayer(true);
        be.portal().registerForTest(42);
        // The paired portal on the opposite side shares the channel.
        PortalChannels.pairingFor(be.portal().channel()).register(
                new PortalEndpoint(42, be.portal().channel(), PortalSide.A, "minecraft:overworld", 7, 64, -3, true));
        PortalChannels.pairingFor(be.portal().channel()).register(
                new PortalEndpoint(43, be.portal().channel(), PortalSide.B, "twilightforest:twilight_forest", 40, 64, 0, true));

        // A live sample staged through the registry must be visible before teardown.
        PortalRedstoneChannels.stage(42, NORTH, 12, 5);
        assertTrue(be.portal().redstoneRelay().commitTick());
        assertEquals(12, be.portal().redstoneOutput(NORTH), "committed relay face drives the block signal");
        assertEquals(43, be.portal().targetNodeId(), "the paired endpoint is visible");

        be.setRemoved();

        assertNull(be.portal().redstoneRelay(), "teardown drops the relay registry slot");
        assertEquals(0, be.portal().redstoneOutput(NORTH), "the emitted signal falls to zero");
        assertEquals(-1, be.portal().targetNodeId(), "teardown drops the pairing endpoint");
        assertNull(PortalChannels.pairingFor(be.portal().channel()).targetOf(42));
        assertTrue(PortalChannels.pairingFor(be.portal().channel()).endpoint(43) != null,
                "the partner keeps its own endpoint (legacy per-portal disable); its target re-evaluates to null");
        assertNull(PortalRedstoneChannels.relay(42));
    }

    @Test
    void runtimeUnregisterReleasesPairingAndZeroesPartnerPendingNotCurrent() {
        // Physical-level-free fixture: two registered runtimes plus their
        // partner-registered endpoints, a committed current and a fresh
        // nonzero pending on the partner.
        MachineBlockEntity source = portalBlockEntity();
        source.activatePortalByPlayer(true);
        source.portal().registerForTest(201);
        MachineBlockEntity partner = portalBlockEntity();
        partner.activatePortalByPlayer(true);
        partner.portal().registerForTest(202);

        String channel = source.portal().channel();
        PortalChannels.pairingFor(channel).register(
                new PortalEndpoint(201, channel, PortalSide.A, "minecraft:overworld", 7, 64, -3, true));
        PortalChannels.pairingFor(channel).register(
                new PortalEndpoint(202, channel, PortalSide.B, "twilightforest:twilight_forest", 40, 64, 0, true));

        PortalRedstoneRelay partnerRelay = PortalRedstoneChannels.relay(202);
        for (int face = 0; face < PortalRedstoneRelay.FACES; face++) {
            partnerRelay.stage(face, 15, 15);
        }
        partnerRelay.commitTick();
        for (int face = 0; face < PortalRedstoneRelay.FACES; face++) {
            assertEquals(15, partnerRelay.redstoneOut(face), "partner current nonzero before unregister");
            assertEquals(15, partnerRelay.comparatorOut(face), "partner comparator current nonzero before unregister");
        }
        // Fresh nonzero pending that a disconnect must overwrite.
        for (int face = 0; face < PortalRedstoneRelay.FACES; face++) {
            partnerRelay.stage(face, 15, 15);
        }

        // Goes through Runtime.unregister, not stageFreshZero directly.
        source.portal().unregister();

        assertNull(PortalRedstoneChannels.relay(201), "source relay slot released");
        assertNull(PortalChannels.pairingFor(channel).targetOf(201), "source pairing released");
        for (int face = 0; face < PortalRedstoneRelay.FACES; face++) {
            assertEquals(15, partnerRelay.redstoneOut(face), "partner current remains same until its own nextcommit");
            assertEquals(15, partnerRelay.comparatorOut(face), "partner comparator current remains until nextcommit");
        }
        partnerRelay.commitTick();
        for (int face = 0; face < PortalRedstoneRelay.FACES; face++) {
            assertEquals(0, partnerRelay.redstoneOut(face), "partner pending zeroes on its nextcommit");
            assertEquals(0, partnerRelay.comparatorOut(face), "partner comparator pending zeroes on nextcommit");
        }
    }

    @Test
    void chunkUnloadPathAlsoUnregistersWithoutReschedulingOutputs() {
        MachineBlockEntity be = portalBlockEntity();
        be.activatePortalByPlayer(true);
        be.portal().registerForTest(77);
        PortalRedstoneChannels.stage(77, NORTH, 8, 2);
        assertTrue(be.portal().redstoneRelay().commitTick());
        assertEquals(8, be.portal().redstoneOutput(NORTH));

        // Chunk unload: unregister only, no neighbour rescheduling (world-free test
        // cannot observe the scheduled update itself; the observable contract is
        // that the relay slot is gone and the emitted output is zero).
        be.onChunkUnloaded();

        assertNull(be.portal().redstoneRelay());
        assertEquals(0, be.portal().redstoneOutput(NORTH));
        assertNull(PortalRedstoneChannels.relay(77));
        // setRemoved after an unload is a no-op on the (already empty) registries.
        be.setRemoved();
        assertNull(PortalRedstoneChannels.relay(77));
    }

    @Test
    void teardownAfterServerStopResetDoesNotRebuildEmptyPairingShell() {
        MachineBlockEntity be = portalBlockEntity();
        be.portal().registerForTest(99);

        // Server stop already cleared the channel registry.
        PortalLifecycleCleanup.resetPortalState();
        assertNull(PortalChannels.getExisting(be.portal().channel()),
                "stop cleanup empties the channel registry");

        // The unload-path teardown must not resurrect an empty pairing shell.
        be.portal().unregister();

        assertNull(PortalChannels.getExisting(be.portal().channel()),
                "unregister after stop cleanup must not recreate the pairing");
    }
}
