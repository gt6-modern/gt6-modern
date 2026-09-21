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
import org.gt6modern.core.machine.portal.PortalSide;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * P12-E08 lifecycle cleanup: legacy {@code onServerStart/onServerStop} clears
 * the static portal lists (MultiTileEntityMiniPortal L209-210); the modern
 * equivalent is the channel pairing registry. The block-entity teardown path
 * (setRemoved/onChunkUnloaded) unregisters the portal like legacy
 * disableThisPortal. (Conflict resolution: the #272-side redstone relay
 * registry is not part of the #268 line, so relay assertions are dropped.)
 */
class PortalLifecycleTest {

    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final BlockPos POS = new BlockPos(7, 64, -3);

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
    void serverLifecycleResetEmptiesThePairingRegistry() {
        PortalChannels.pairingFor("twilight").register(
                new PortalEndpoint(1, "twilight", PortalSide.A, "minecraft:overworld", 0, 64, 0, true));
        PortalChannels.pairingFor("twilight").register(
                new PortalEndpoint(2, "twilight", PortalSide.B, "twilightforest:twilight_forest", 40, 64, 0, true));

        PortalLifecycleCleanup.resetPortalState();

        assertNull(PortalChannels.pairingFor("twilight").targetOf(1),
                "pairing endpoints are cleared on server start/stop (legacy list clear)");
        assertNull(PortalChannels.pairingFor("twilight").targetOf(2));
    }

    @Test
    void blockEntityTeardownUnregistersThePairing() {
        MachineBlockEntity be = portalBlockEntity();
        be.activatePortalByPlayer(true);
        be.portal().registerForTest(42);
        // The paired portal on the opposite side shares the channel.
        PortalChannels.pairingFor(be.portal().channel()).register(
                new PortalEndpoint(42, be.portal().channel(), PortalSide.A, "minecraft:overworld", 7, 64, -3, true));
        PortalChannels.pairingFor(be.portal().channel()).register(
                new PortalEndpoint(43, be.portal().channel(), PortalSide.B, "twilightforest:twilight_forest", 40, 64, 0, true));
        assertEquals(43, be.portal().targetNodeId(), "the paired endpoint is visible");

        be.setRemoved();

        assertEquals(-1, be.portal().targetNodeId(), "teardown drops the pairing endpoint");
        assertNull(PortalChannels.pairingFor(be.portal().channel()).targetOf(42));
        assertNotNull(PortalChannels.pairingFor(be.portal().channel()).endpoint(43),
                "the partner keeps its own endpoint (legacy per-portal disable); its target re-evaluates to null");
        assertTrue(be.portal().isRegistered() == false,
                "teardown releases the registry slot");
    }

    @Test
    void chunkUnloadPathAlsoUnregisters() {
        MachineBlockEntity be = portalBlockEntity();
        be.activatePortalByPlayer(true);
        be.portal().registerForTest(77);
        PortalChannels.pairingFor(be.portal().channel()).register(
                new PortalEndpoint(77, be.portal().channel(), PortalSide.A, "minecraft:overworld", 7, 64, -3, true));
        assertTrue(be.portal().isRegistered());

        be.onChunkUnloaded();

        assertNull(PortalChannels.pairingFor(be.portal().channel()).targetOf(77));
        assertTrue(be.portal().isRegistered() == false);
        // setRemoved after an unload is a no-op on the (already empty) registries.
        be.setRemoved();
        assertNull(PortalChannels.pairingFor(be.portal().channel()).targetOf(77));
    }
}
