// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.neoforge.machine.ExtenderRuntime.Profile;
import org.junit.jupiter.api.Test;

/**
 * Pure parameter tests for extender/bridge profile matching. These exercise the
 * production {@link Profile#lookup(int, String)} used by
untime construction and do
 * not require a running NeoForge server.
 */
class ExtenderRuntimeProfileTest {

    @Test
    void matchesAllFixedProfiles() {
        assertEquals(Profile.EXTENDER_INVENTORY, Profile.lookup(30000, "MultiTileEntityExtender"));
        assertEquals(Profile.EXTENDER_FLUID, Profile.lookup(30001, "MultiTileEntityExtender"));
        assertEquals(Profile.EXTENDER_BOTH, Profile.lookup(30002, "MultiTileEntityExtender"));
        assertEquals(Profile.EXTENDER_UNIVERSAL, Profile.lookup(30255, "MultiTileEntityExtenderController"));
        assertEquals(Profile.BRIDGE_INVENTORY, Profile.lookup(30500, "MultiTileEntityBridge"));
        assertEquals(Profile.BRIDGE_FLUID, Profile.lookup(30501, "MultiTileEntityBridge"));
        assertEquals(Profile.BRIDGE_BOTH, Profile.lookup(30502, "MultiTileEntityBridge"));
        assertEquals(Profile.BRIDGE_UNIVERSAL, Profile.lookup(30755, "MultiTileEntityBridgeController"));
    }

    @Test
    void rejectsWrongLegacyClassForKnownId() {
        assertNull(Profile.lookup(30000, "MultiTileEntityBridge"));
        assertNull(Profile.lookup(30500, "MultiTileEntityExtender"));
        assertNull(Profile.lookup(30255, "MultiTileEntityExtender"));
        assertNull(Profile.lookup(30755, "MultiTileEntityBridge"));
    }

    @Test
    void rejectsExcludedFilterIds() {
        assertNull(Profile.lookup(30256, "MultiTileEntityExtender"));
        assertNull(Profile.lookup(30257, "MultiTileEntityExtender"));
        assertNull(Profile.lookup(30258, "MultiTileEntityExtender"));
        assertNull(Profile.lookup(30259, "MultiTileEntityExtender"));
    }

    @Test
    void rejectsUnknownIdsAndNull() {
        assertNull(Profile.lookup(99999, "MultiTileEntityExtender"));
        assertNull(Profile.lookup(30000, null));
        assertNull(Profile.of(null));
    }

    @Test
    void profileFlagsAreExact() {
        Profile inv = Profile.lookup(30000, "MultiTileEntityExtender");
        assertTrue(inv.inventory);
        assertFalse(inv.fluid);
        assertFalse(inv.bridge);
        assertFalse(inv.control);
        assertFalse(inv.redstone);

        Profile fluid = Profile.lookup(30001, "MultiTileEntityExtender");
        assertFalse(fluid.inventory);
        assertTrue(fluid.fluid);
        assertFalse(fluid.bridge);

        Profile uni = Profile.lookup(30255, "MultiTileEntityExtenderController");
        assertTrue(uni.inventory);
        assertTrue(uni.fluid);
        assertTrue(uni.control);
        assertTrue(uni.redstone);
        assertFalse(uni.bridge);

        Profile bridge = Profile.lookup(30755, "MultiTileEntityBridgeController");
        assertTrue(bridge.bridge);
        assertTrue(bridge.control);
        assertTrue(bridge.redstone);
    }
}
