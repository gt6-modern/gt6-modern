// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class ConveyorCoverProfileTest {
    record Expected(int tier, String name, int meta, int timing, String id, String item) {
        @Override public String toString() { return name; }
    }

    static Stream<Expected> sourceRows() throws IOException {
        try (var input = ConveyorCoverProfileTest.class.getResourceAsStream("conveyor-source.tsv")) {
            assertNotNull(input);
            return new String(input.readAllBytes(), StandardCharsets.UTF_8).lines()
                .filter(line -> !line.isBlank() && !line.startsWith("#"))
                .map(line -> line.split("\t", -1)).map(f -> new Expected(
                    Integer.parseInt(f[0]), f[1], Integer.parseInt(f[2]), Integer.parseInt(f[3]), f[4], f[5]
                )).toList().stream();
        }
    }

    @ParameterizedTest(name = "{0}: exact identity, source clock and direction")
    @MethodSource("sourceRows")
    void eachLiteralSourceRowMatchesTheActualCatalogAndGlobalPhase(Expected expected) {
        var profile = ConveyorCoverProfile.find(AttachmentId.parse(expected.id())).orElseThrow();
        var entry = CompleteAttachmentCatalog.loadDefault().get(profile.id()).orElseThrow();
        assertEquals(expected.tier(), profile.tier());
        assertEquals(expected.meta(), profile.legacyMeta());
        assertEquals(expected.timing(), profile.timing());
        assertEquals(expected.item(), profile.itemId().toString());
        assertEquals(expected.item(), entry.itemId().orElseThrow().toString());
        assertEquals(expected.timing(), entry.parameterValue());
        assertEquals("CoverConveyor", entry.legacyClass());
        assertEquals(AttachmentKind.ITEM_MOVER, entry.kind());
        assertEquals(AttachmentHostRequirement.ITEM, entry.hostRequirement());
        for (long serverTick = -1024; serverTick <= 1024; serverTick++) {
            assertEquals(Math.floorMod(serverTick, expected.timing()) == 0, profile.due(serverTick));
        }
        for (long serverTick : List.of((long) Integer.MAX_VALUE, (long) Integer.MIN_VALUE,
                Long.MIN_VALUE, Long.MAX_VALUE)) {
            assertEquals(Math.floorMod(serverTick, expected.timing()) == 0, profile.due(serverTick));
        }
        assertTrue(profile.defaultOutward(false));
        assertFalse(profile.defaultOutward(true));
        assertFalse(profile.configuredOutward(true, false));
        assertTrue(profile.configuredOutward(false, false));
        assertFalse(profile.configuredOutward(true, true));
        assertFalse(profile.configuredOutward(false, true));
    }

    @Test void onlyTenExactIdsAndSourceCostsAreSupported() throws IOException {
        var expected = sourceRows().toList();
        assertEquals(10, expected.size());
        assertEquals(expected.stream().map(Expected::id).toList(), ConveyorCoverProfile.all().stream()
            .map(profile -> profile.id().toString()).toList());
        for (String id : List.of("gt6modern:cover_conveyor", "gt6modern:cover_conveyor_12039",
                "gt6modern:cover_conveyor_12050", "other:cover_conveyor_12040",
                "gt6modern:cover_robot_arm_12080", "gt6modern:cover_pump_12020")) {
            assertTrue(ConveyorCoverProfile.find(AttachmentId.parse(id)).isEmpty(), id);
        }
        assertEquals(64, ConveyorCoverProfile.TRANSFER_LIMIT);
        assertEquals(1000, ConveyorCoverProfile.SCREWDRIVER_WORK);
        assertEquals(10000, ConveyorCoverProfile.CROWBAR_WORK);
        assertThrows(IllegalArgumentException.class, () -> new ConveyorCoverProfile(0, 12040, 1));
        assertThrows(IllegalArgumentException.class, () -> new ConveyorCoverProfile(10, 12050, 1));
    }
}
