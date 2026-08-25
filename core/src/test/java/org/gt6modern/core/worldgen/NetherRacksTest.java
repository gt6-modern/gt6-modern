// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * T127G-W-I3b (D102): value locks for the Nether surface-rack 24-branch
 * table (WorldgenRacks.java L65-L90) and the registration constants.
 */
class NetherRacksTest {
    @Test
    void registrationConstantsAreLocked() {
        // Loader_Worldgen.java L619: one registration, 50% chunk dice.
        assertEquals("gt6modern:nether_rocks", NetherRacks.CATALOG_ID.toString());
        assertEquals(2, NetherRacks.CHUNK_DICE_ONE_IN);
        assertEquals(24, NetherRacks.BranchTable.BRANCH_COUNT);
    }

    @Test
    void branchTableMatchesLegacySwitch() {
        // Fixed payloads (legacy L66-L67, L69-L71).
        assertSame(NetherRackPayload.NETHER_QUARTZ_GEM, payload(0, NetherRacks.Contact.OTHER_ROCK, 1));
        assertSame(NetherRackPayload.GLOWSTONE_GEM, payload(1, NetherRacks.Contact.OTHER_ROCK, 1));
        assertSame(NetherRackPayload.OBSIDIAN_ROCK, payload(12, NetherRacks.Contact.OTHER_ROCK, 1));
        assertSame(NetherRackPayload.BASALT_ROCK, payload(13, NetherRacks.Contact.OTHER_ROCK, 1));
        assertSame(NetherRackPayload.BASALT_ROCK, payload(14, NetherRacks.Contact.OTHER_ROCK, 1));
        assertSame(NetherRackPayload.BASALT_ROCK, payload(15, NetherRacks.Contact.OTHER_ROCK, 1));
        // Debris 1/4 sub-roll (L68: nextInt(4)==0 ? oreRaw : rockGt).
        assertSame(NetherRackPayload.ANCIENT_DEBRIS_RAW_ORE, payload(2, NetherRacks.Contact.OTHER_ROCK, 0));
        assertSame(NetherRackPayload.ANCIENT_DEBRIS_ROCK, payload(2, NetherRacks.Contact.OTHER_ROCK, 1));
        // Nether-brick contact flips 3/4/5 to debris (L69-L71).
        assertSame(NetherRackPayload.ANCIENT_DEBRIS_ROCK, payload(3, NetherRacks.Contact.NETHER_BRICK, 1));
        assertSame(NetherRackPayload.NETHER_QUARTZ_GEM, payload(3, NetherRacks.Contact.OTHER_ROCK, 1));
        assertSame(NetherRackPayload.ANCIENT_DEBRIS_RAW_ORE, payload(4, NetherRacks.Contact.NETHER_BRICK, 0));
        assertSame(NetherRackPayload.GLOWSTONE_GEM, payload(4, NetherRacks.Contact.OTHER_ROCK, 1));
        assertSame(NetherRackPayload.ANCIENT_DEBRIS_ROCK, payload(5, NetherRacks.Contact.NETHER_BRICK, 1));
        assertSame(NetherRackPayload.OBSIDIAN_ROCK, payload(5, NetherRacks.Contact.OTHER_ROCK, 1));
        // Soul sand contact (L72-L77: 6/7 gloomstone, 8-11 quartz; flint else).
        assertSame(NetherRackPayload.GLOOMSTONE_GEM, payload(6, NetherRacks.Contact.SOUL_SAND, 1));
        assertSame(NetherRackPayload.GLOOMSTONE_GEM, payload(7, NetherRacks.Contact.SOUL_SAND, 1));
        assertSame(NetherRackPayload.FLINT, payload(6, NetherRacks.Contact.OTHER_ROCK, 1));
        assertSame(NetherRackPayload.NETHER_QUARTZ_GEM, payload(8, NetherRacks.Contact.SOUL_SAND, 1));
        assertSame(NetherRackPayload.NETHER_QUARTZ_GEM, payload(11, NetherRacks.Contact.SOUL_SAND, 1));
        assertSame(NetherRackPayload.FLINT, payload(9, NetherRacks.Contact.OTHER_ROCK, 1));
        // Gravel contact (L82-L89: 16-23 flint on gravel, blackstone else).
        assertSame(NetherRackPayload.FLINT, payload(16, NetherRacks.Contact.GRAVEL, 1));
        assertSame(NetherRackPayload.FLINT, payload(23, NetherRacks.Contact.GRAVEL, 1));
        assertSame(NetherRackPayload.BLACKSTONE_ROCK, payload(16, NetherRacks.Contact.OTHER_ROCK, 1));
        assertSame(NetherRackPayload.BLACKSTONE_ROCK, payload(23, NetherRacks.Contact.OTHER_ROCK, 1));
        // Out-of-range roll: the legacy default places an empty rack.
        assertSame(NetherRackPayload.EMPTY, payload(24, NetherRacks.Contact.OTHER_ROCK, 1));
    }

    @Test
    void rollSourceDrawsOnlyTheDebrisSubRoll() {
        // The fixed branches must not consume a sub-roll (deterministic core
        // seam): recording the source proves the draw happens only for the
        // debris branches.
        Map<String, Integer> draws = new HashMap<>();
        NetherRacks.RollSource recorder = bound -> {
            draws.merge("nextInt(" + bound + ")", 1, Integer::sum);
            return 1;
        };
        payload(0, NetherRacks.Contact.OTHER_ROCK, recorder);
        assertEquals(Map.of(), draws);
        payload(2, NetherRacks.Contact.OTHER_ROCK, recorder);
        assertEquals(Map.of("nextInt(4)", 1), draws);
    }

    private static NetherRackPayload payload(
        int branch, NetherRacks.Contact contact, int debrisRoll
    ) {
        return NetherRacks.BranchTable.payloadFor(branch, contact, bound -> debrisRoll);
    }

    private static NetherRackPayload payload(
        int branch, NetherRacks.Contact contact, NetherRacks.RollSource source
    ) {
        return NetherRacks.BranchTable.payloadFor(branch, contact, source);
    }
}
