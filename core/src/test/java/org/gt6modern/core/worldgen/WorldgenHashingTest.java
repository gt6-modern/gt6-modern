// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link WorldgenHashing} (zero test references): the deterministic mix64
 * finalizer and FNV-1a stable-identity hash shared by the worldgen planners. The class says
 * changing either sequence would shift worldgen placement, so the pinned values are a tripwire. */
class WorldgenHashingTest {
    @Test
    void mix64MatchesPinnedSequence() {
        assertEquals(0x0000000000000000L, WorldgenHashing.mix64(0L));
        assertEquals(0x5692161D100B05E5L, WorldgenHashing.mix64(1L));
        assertEquals(0xA759EA27D4727622L, WorldgenHashing.mix64(42L));
        assertEquals(0xB4D055FCF2CBBD7BL, WorldgenHashing.mix64(-1L));
        assertEquals(0xB2C058E4EBB5112CL, WorldgenHashing.mix64(0x0123456789ABCDEFL));
    }

    @Test
    void mix64IsDeterministicAndDistinctForDistinctInputs() {
        assertEquals(WorldgenHashing.mix64(42L), WorldgenHashing.mix64(42L));
        assertNotEquals(WorldgenHashing.mix64(1L), WorldgenHashing.mix64(2L));
    }

    @Test
    void stableIdHashMatchesPinnedFnv1aValues() {
        assertEquals(0xCBF29CE484222325L, WorldgenHashing.stableIdHash(""));
        assertEquals(0xAF63DC4C8601EC8CL, WorldgenHashing.stableIdHash("a"));
        assertEquals(0xB4DDBA3304FC6373L, WorldgenHashing.stableIdHash("gt6modern:test"));
    }

    @Test
    void namespacedIdOverloadHashesItsStringForm() {
        NamespacedId id = new NamespacedId("gt6modern", "test");
        assertEquals(WorldgenHashing.stableIdHash(id.toString()), WorldgenHashing.stableIdHash(id));
        assertEquals(0xB4DDBA3304FC6373L, WorldgenHashing.stableIdHash(id));
    }

    @Test
    void stableIdHashIsDeterministicAndIdentitySensitive() {
        assertEquals(WorldgenHashing.stableIdHash("gt6modern:ore_vein"),
                WorldgenHashing.stableIdHash("gt6modern:ore_vein"));
        assertNotEquals(WorldgenHashing.stableIdHash("gt6modern:ore_vein"),
                WorldgenHashing.stableIdHash("gt6modern:ore_vein2"));
    }
}
