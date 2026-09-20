// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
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
 * P12-E08 S3b: the redstone relay channel registry and the runtime output
 * accessors. Cross-dimension staging goes through the node-id registry (the
 * modern equivalent of the legacy direct writes into the paired portal's
 * staged arrays), so the world-free tests exercise exactly that path.
 */
class PortalRedstoneChannelsTest {

    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final BlockPos POS = new BlockPos(7, 64, -3);
    private static final int NORTH = 2;

    @AfterEach
    void resetChannels() {
        PortalChannels.resetAll();
        PortalRedstoneChannels.resetAll();
    }

    private static MachineCatalogEntry portalEntry() {
        return MachineCatalog.loadDefault().ofFamily(MachineFamily.PORTAL).stream()
                .filter(entry -> entry.legacyId() == 32001)
                .findFirst().orElseThrow();
    }

    @Test
    void stagingWritesTheRegisteredTargetAndDropsUnknownNodes() {
        PortalRedstoneChannels.register(11);
        PortalRedstoneChannels.stage(11, NORTH, 9, 4);
        PortalRedstoneChannels.stage(999, NORTH, 15, 15);

        PortalRedstoneRelay relay = PortalRedstoneChannels.relay(11);
        assertTrue(relay.commitTick());
        assertEquals(9, relay.redstoneOut(NORTH));
        assertEquals(4, relay.comparatorOut(NORTH));
        assertEquals(0, relay.redstoneOut(NORTH + 1), "unknown-node writes must not leak anywhere");
    }

    @Test
    void unregisterRemovesTheRelayState() {
        PortalRedstoneRelay relay = PortalRedstoneChannels.register(11);
        PortalRedstoneChannels.unregister(11);
        assertNull(PortalRedstoneChannels.relay(11));
        PortalRedstoneChannels.stage(11, NORTH, 9, 4);
        assertEquals(0, relay.redstoneOut(NORTH), "a removed state no longer receives samples");
        PortalRedstoneRelay fresh = PortalRedstoneChannels.register(11);
        org.junit.jupiter.api.Assertions.assertNotSame(relay, fresh, "re-registration starts a fresh state");
    }

    @Test
    void runtimeOutputsAreZeroBeforeRegistrationAndInactivity() {
        PortalRuntime portal = new PortalRuntime(portalEntry(), () -> { });
        assertNull(portal.redstoneRelay(), "no state before the first registration tick");
        assertEquals(0, portal.redstoneOutput(NORTH));
        assertEquals(0, portal.comparatorOutput());
        assertEquals(-1, portal.targetNodeId(), "inactive portals hold no target");

        portal.activateByPlayer(true);
        assertEquals(-1, portal.targetNodeId(), "activation alone pairs nothing");
        assertEquals(0, portal.redstoneOutput(NORTH), "inactive/registered-less portals emit nothing");
    }

    @Test
    void pairedPortsStageIntoEachOtherThroughTheRegistry() {
        // Mirrors two PortalRuntime instances sharing one channel: world side
        // and twilight side pair through the endpoints, each samples face 2
        // (north) and writes the partner's relay at the same face index.
        PortalChannels.pairingFor("twilight").register(
                new PortalEndpoint(1, "twilight", PortalSide.A, "minecraft:overworld", 0, 64, 0, true));
        PortalChannels.pairingFor("twilight").register(
                new PortalEndpoint(2, "twilight", PortalSide.B, "twilightforest:twilight_forest", 40, 64, 0, true));
        PortalRedstoneRelay relayA = PortalRedstoneChannels.register(1);
        PortalRedstoneRelay relayB = PortalRedstoneChannels.register(2);

        // A samples its north input and stages B's north face; B samples nothing.
        PortalRedstoneChannels.stage(2, NORTH, 12, 5);
        assertTrue(relayB.commitTick());
        assertEquals(12, relayB.redstoneOut(NORTH));
        assertEquals(5, relayB.comparatorOut(NORTH));
        assertEquals(0, relayA.redstoneOut(NORTH), "the silent side stays silent");
    }

    @Test
    void machineBlockEntityCarriesTheRuntimeForRelayWiring() {
        var be = new MachineBlockEntity(
                BlockEntityType.FURNACE, POS, Blocks.FURNACE.defaultBlockState(), portalEntry());
        assertNull(be.portal().redstoneRelay(), "no relay state before the first registration tick");
        be.activatePortalByPlayer(true);
        assertTrue(be.portal().active());
        assertNull(be.portal().redstoneRelay(), "activation alone registers nothing (needs a live tick)");
        assertEquals(0, be.portal().comparatorOutput());
        assertEquals(0, be.portal().redstoneOutput(NORTH));
        be.saveAdditional(new net.minecraft.nbt.CompoundTag(), REGISTRIES);
    }
}
