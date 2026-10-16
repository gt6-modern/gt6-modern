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

class RobotArmCoverProfileTest {
    record Expected(int tier, String name, int meta, int timing, String id, String item) {
        @Override public String toString() { return name; }
    }

    static Stream<Expected> sourceRows() throws IOException {
        try (var input = RobotArmCoverProfileTest.class.getResourceAsStream("robot-arm-source.tsv")) {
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
        var profile = RobotArmCoverProfile.find(AttachmentId.parse(expected.id())).orElseThrow();
        var entry = CompleteAttachmentCatalog.loadDefault().get(profile.id()).orElseThrow();
        assertEquals(expected.tier(), profile.tier());
        assertEquals(expected.meta(), profile.legacyMeta());
        assertEquals(expected.timing(), profile.timing());
        assertEquals(expected.item(), profile.itemId().toString());
        assertEquals(expected.item(), entry.itemId().orElseThrow().toString());
        assertEquals(expected.timing(), entry.parameterValue());
        assertEquals("CoverRobotArm", entry.legacyClass());
        assertEquals(AttachmentKind.ITEM_MOVER, entry.kind());
        assertEquals(AttachmentHostRequirement.ITEM, entry.hostRequirement());
        for (long serverTick = -1024; serverTick <= 1024; serverTick++) {
            assertEquals(Math.floorMod(serverTick, expected.timing()) == 0, profile.due(serverTick));
        }
        for (long serverTick : List.of((long) Integer.MAX_VALUE, (long) Integer.MIN_VALUE,
                Long.MIN_VALUE, Long.MAX_VALUE)) {
            assertEquals(Math.floorMod(serverTick, expected.timing()) == 0, profile.due(serverTick));
        }
        assertEquals(new RobotArmCoverProfile.Configuration((short) 0, true), profile.initialConfiguration(false));
        assertEquals(new RobotArmCoverProfile.Configuration((short) -1, false), profile.initialConfiguration(true));
    }

    @Test void onlyTenExactIdsAndSourceCostsAreSupported() throws IOException {
        var expected = sourceRows().toList();
        assertEquals(10, expected.size());
        assertEquals(expected.stream().map(Expected::id).toList(), RobotArmCoverProfile.all().stream()
            .map(profile -> profile.id().toString()).toList());
        for (String id : List.of("gt6modern:cover_robot_arm", "gt6modern:cover_robot_arm_12079",
                "gt6modern:cover_robot_arm_12090", "other:cover_robot_arm_12080",
                "gt6modern:cover_conveyor_12040", "gt6modern:cover_pump_12020")) {
            assertTrue(RobotArmCoverProfile.find(AttachmentId.parse(id)).isEmpty(), id);
        }
        assertEquals(64, RobotArmCoverProfile.TRANSFER_LIMIT);
        assertEquals(200, RobotArmCoverProfile.SCREWDRIVER_WORK);
        assertEquals(10000, RobotArmCoverProfile.CROWBAR_WORK);
        assertThrows(IllegalArgumentException.class, () -> new RobotArmCoverProfile(0, 12080, 1));
        assertThrows(IllegalArgumentException.class, () -> new RobotArmCoverProfile(10, 12090, 1));
    }

    @Test void signedRawSlotAndDirectionAreIndependent() {
        for (boolean outward : List.of(false, true)) {
            for (short value : new short[] {Short.MIN_VALUE, -2, -1, 0, 1, Short.MAX_VALUE}) {
                var config = new RobotArmCoverProfile.Configuration(value, outward);
                assertEquals(value < 0, config.selectsSource());
                assertEquals(value < 0 ? -1 - value : value, config.rawSlot());
                assertEquals((value < 0) == outward, config.selectsHost());
                assertEquals(value, config.monkeywrench(false).selection());
                assertEquals(!outward, config.monkeywrench(false).outward());
                var pipe = config.monkeywrench(true);
                assertFalse(pipe.outward());
                assertTrue(pipe.selectsSource());
                assertEquals(config.rawSlot(), pipe.rawSlot());
                for (boolean sneaking : List.of(false, true)) {
                    var changed = config.screwdriver(sneaking, false);
                    assertEquals(Math.max(-32768, Math.min(32767, value + (sneaking ? -1 : 1))), changed.selection());
                    assertEquals(outward, changed.outward());
                    var pipeChanged = pipe.screwdriver(sneaking, true);
                    assertEquals(Math.max(-32768, Math.min(-1, pipe.selection() + (sneaking ? -1 : 1))), pipeChanged.selection());
                    assertFalse(pipeChanged.outward());
                }
            }
        }
        assertEquals(1000, RobotArmCoverProfile.MONKEYWRENCH_WORK);
        assertEquals(1, RobotArmCoverProfile.MAGNIFYING_GLASS_WORK);
    }
}
