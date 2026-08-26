// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/**
 * T127G-W-I3b (D102): literal value locks for the Nether surface-rack
 * 24-branch table (WorldgenRacks.java L65-L90) and registration constants.
 */
class NetherRacksTest {
    @Test
    void registrationConstantsAreLocked() {
        assertEquals("gt6modern:nether_rocks", NetherRacks.CATALOG_ID.toString());
        assertEquals(2, NetherRacks.CHUNK_DICE_ONE_IN);
        assertEquals(24, NetherRacks.BranchTable.BRANCH_COUNT);
    }

    @Test
    void allTwentyFourBranchesMatchTheLiteralLegacyOracleForEveryContact() {
        assertBranches(NetherRacks.Contact.NETHER_BRICK, List.of(
            q(), glow(), debris(), debris(), debris(), debris(),
            flint(), flint(), flint(), flint(), flint(), flint(),
            obsidian(), basalt(), basalt(), basalt(),
            blackstone(), blackstone(), blackstone(), blackstone(),
            blackstone(), blackstone(), blackstone(), blackstone()
        ));
        assertBranches(NetherRacks.Contact.SOUL_SAND, List.of(
            q(), glow(), debris(), q(), glow(), obsidian(),
            gloom(), gloom(), q(), q(), q(), q(),
            obsidian(), basalt(), basalt(), basalt(),
            blackstone(), blackstone(), blackstone(), blackstone(),
            blackstone(), blackstone(), blackstone(), blackstone()
        ));
        assertBranches(NetherRacks.Contact.GRAVEL, List.of(
            q(), glow(), debris(), q(), glow(), obsidian(),
            flint(), flint(), flint(), flint(), flint(), flint(),
            obsidian(), basalt(), basalt(), basalt(),
            flint(), flint(), flint(), flint(), flint(), flint(), flint(), flint()
        ));
        assertBranches(NetherRacks.Contact.OTHER_ROCK, List.of(
            q(), glow(), debris(), q(), glow(), obsidian(),
            flint(), flint(), flint(), flint(), flint(), flint(),
            obsidian(), basalt(), basalt(), basalt(),
            blackstone(), blackstone(), blackstone(), blackstone(),
            blackstone(), blackstone(), blackstone(), blackstone()
        ));

        assertSame(NetherRackPayload.EMPTY,
            payload(24, NetherRacks.Contact.OTHER_ROCK, 1));
    }

    @Test
    void debrisSubRollIsConsumedOnlyByLiteralDebrisBranches() {
        assertSubRollBranches(NetherRacks.Contact.NETHER_BRICK, Set.of(2, 3, 4, 5));
        assertSubRollBranches(NetherRacks.Contact.SOUL_SAND, Set.of(2));
        assertSubRollBranches(NetherRacks.Contact.GRAVEL, Set.of(2));
        assertSubRollBranches(NetherRacks.Contact.OTHER_ROCK, Set.of(2));

        assertSame(NetherRackPayload.ANCIENT_DEBRIS_RAW_ORE,
            payload(2, NetherRacks.Contact.OTHER_ROCK, 0));
        for (int branch : List.of(3, 4, 5)) {
            assertSame(NetherRackPayload.ANCIENT_DEBRIS_RAW_ORE,
                payload(branch, NetherRacks.Contact.NETHER_BRICK, 0));
        }
    }

    private static NetherRackPayload payload(
        int branch, NetherRacks.Contact contact, int debrisRoll
    ) {
        return NetherRacks.BranchTable.payloadFor(branch, contact, bound -> debrisRoll);
    }

    private static void assertBranches(
        NetherRacks.Contact contact,
        List<NetherRackPayload> expected
    ) {
        assertEquals(24, expected.size());
        for (int branch = 0; branch < 24; branch++) {
            assertSame(expected.get(branch), payload(branch, contact, 1),
                contact + " branch " + branch);
        }
    }

    private static void assertSubRollBranches(
        NetherRacks.Contact contact,
        Set<Integer> expectedBranches
    ) {
        for (int branch = 0; branch < 24; branch++) {
            AtomicInteger draws = new AtomicInteger();
            NetherRacks.BranchTable.payloadFor(branch, contact, bound -> {
                assertEquals(4, bound);
                draws.incrementAndGet();
                return 1;
            });
            assertEquals(expectedBranches.contains(branch) ? 1 : 0, draws.get(),
                contact + " branch " + branch);
        }
    }

    private static NetherRackPayload q() {
        return NetherRackPayload.NETHER_QUARTZ_GEM;
    }

    private static NetherRackPayload glow() {
        return NetherRackPayload.GLOWSTONE_GEM;
    }

    private static NetherRackPayload gloom() {
        return NetherRackPayload.GLOOMSTONE_GEM;
    }

    private static NetherRackPayload debris() {
        return NetherRackPayload.ANCIENT_DEBRIS_ROCK;
    }

    private static NetherRackPayload obsidian() {
        return NetherRackPayload.OBSIDIAN_ROCK;
    }

    private static NetherRackPayload basalt() {
        return NetherRackPayload.BASALT_ROCK;
    }

    private static NetherRackPayload blackstone() {
        return NetherRackPayload.BLACKSTONE_ROCK;
    }

    private static NetherRackPayload flint() {
        return NetherRackPayload.FLINT;
    }
}
