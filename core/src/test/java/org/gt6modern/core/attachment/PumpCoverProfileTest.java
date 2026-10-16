// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import static org.junit.jupiter.api.Assertions.*;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

class PumpCoverProfileTest {
    @Test void tenLiteralSourceRowsMatchProfilesAndRegisteredIdentities() throws Exception {
        var rows = sourceRows();
        assertEquals(10, rows.size());
        assertEquals(10, PumpCoverProfile.all().size());
        var seen = new HashSet<AttachmentId>();
        var catalog = CompleteAttachmentCatalog.loadDefault();
        for (var row : rows) {
            var id = AttachmentId.parse(row[3]);
            var profile = PumpCoverProfile.find(id).orElseThrow();
            assertTrue(seen.add(id));
            assertEquals(Integer.parseInt(row[0]), profile.tier());
            assertEquals(Integer.parseInt(row[1]), profile.legacyMeta());
            assertEquals(row[2], profile.tierName());
            assertEquals(row[4], profile.itemId().toString());
            assertEquals(Integer.parseInt(row[5]), profile.throughput());
            assertEquals(Integer.parseInt(row[6]), PumpCoverProfile.PERIOD);
            assertEquals(Integer.parseInt(row[7]), PumpCoverProfile.PHASE);
            assertEquals(Boolean.parseBoolean(row[8]), profile.defaultOutward(false));
            assertEquals(Boolean.parseBoolean(row[9]), profile.defaultOutward(true));
            assertEquals(Long.parseLong(row[10]), PumpCoverProfile.SCREWDRIVER_WORK);
            assertEquals(Long.parseLong(row[11]), PumpCoverProfile.CROWBAR_WORK);
            var entry = catalog.get(id).orElseThrow();
            assertEquals(profile.itemId(), entry.itemId().orElseThrow());
            assertEquals(profile.throughput(), entry.parameterValue());
        }
        assertEquals(seen, new HashSet<>(PumpCoverProfile.all().stream().map(PumpCoverProfile::id).toList()));
    }

    @Test void phaseIsFiveOfTwentyForEveryTierAndUsesOnlySuppliedServerTick() {
        for (var profile : PumpCoverProfile.all()) {
            for (long tick = 0; tick < 200; tick++) assertEquals(tick % 20 == 5, profile.due(tick));
            assertFalse(profile.due(0)); // a new server does not inherit world age
            assertTrue(profile.due(5));
            assertTrue(profile.due(2_147_483_645L));
            assertFalse(profile.due(2_147_483_646L));
            assertTrue(profile.due(-15)); // floorMod contract for the platform's signed counter
        }
    }

    @Test void ordinaryScrewdriverTogglesButFluidPipesAlwaysImport() {
        for (var profile : PumpCoverProfile.all()) {
            assertFalse(profile.configuredOutward(true, false));
            assertTrue(profile.configuredOutward(false, false));
            assertFalse(profile.configuredOutward(true, true));
            assertFalse(profile.configuredOutward(false, true));
        }
    }

    @Test void exactIdentityAndConstructorRejectNonPumpOrUnpinnedValues() {
        for (String path : List.of("cover_pump_12019", "cover_pump_12030", "cover_pump_012020",
                "cover_pump_12020_extra", "cover_conveyor_12040", "cover_drain", "cover_robot_arm_12080")) {
            assertTrue(PumpCoverProfile.find(AttachmentId.gt6Modern(path)).isEmpty());
        }
        assertTrue(PumpCoverProfile.find(AttachmentId.parse("other:cover_pump_12020")).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> new PumpCoverProfile(-1, 12019, 250));
        assertThrows(IllegalArgumentException.class, () -> new PumpCoverProfile(10, 12030, 250));
        assertThrows(IllegalArgumentException.class, () -> new PumpCoverProfile(0, 12021, 250));
        assertThrows(IllegalArgumentException.class, () -> new PumpCoverProfile(0, 12020, 1000));
        assertThrows(UnsupportedOperationException.class, () -> PumpCoverProfile.all().clear());
    }

    private static List<String[]> sourceRows() throws Exception {
        try (var input = PumpCoverProfileTest.class.getResourceAsStream("pump-source.tsv")) {
            assertNotNull(input);
            try (var reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                return reader.lines().filter(line -> !line.isBlank() && !line.startsWith("#"))
                    .map(line -> line.split("\t", -1)).toList();
            }
        }
    }
}
