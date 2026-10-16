// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import static org.junit.jupiter.api.Assertions.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** Authored source-only tests; NOT_RUN until serial validation is authorized. */
class PressureValveCoverProfileTest {
    private final PressureValveCoverProfile profile = PressureValveCoverProfile.all().getFirst();
    @Test void sourceRowsAndActualCatalogIdentity() throws IOException {
        Map<String, Integer> values;
        try (var input = getClass().getResourceAsStream("pressure-valve-cover-source.tsv")) {
            assertNotNull(input);
            values = new String(input.readAllBytes(), StandardCharsets.UTF_8).lines()
                .filter(line -> !line.isBlank() && !line.startsWith("#"))
                .map(line -> line.split("\t", -1))
                .collect(Collectors.toMap(f -> f[0], f -> Integer.parseInt(f[1])));
        }
        assertEquals(PressureValveCoverProfile.LEGACY_META, values.get("identity").intValue());
        assertEquals(PressureValveCoverProfile.CROWBAR_WORK, values.get("crowbar_work").longValue());
        assertEquals(1, values.get("single_tank").intValue());
        assertEquals(3, values.get("minimum_active_age").intValue());
        assertTrue(profile.active(true, false, values.get("minimum_active_age"), true));
        assertEquals(0, profile.thermalDamage(values.get("cold_exclusive")));
        assertEquals(0, profile.thermalDamage(values.get("hot_exclusive")));
        assertEquals(values.get("thermal_cap").floatValue(), profile.thermalDamage(1000));
        assertEquals(1, PressureValveCoverProfile.all().size());
        assertEquals("gt6modern:cover_pressure_valve", profile.id().toString());
        assertSame(profile, PressureValveCoverProfile.find(profile.id()).orElseThrow());
        assertTrue(PressureValveCoverProfile.find(AttachmentId.parse("other:cover_pressure_valve" )).isEmpty());
        assertTrue(PressureValveCoverProfile.find(AttachmentId.gt6Modern("cover_vent")).isEmpty());
        var entry = CompleteAttachmentCatalog.loadDefault().get(profile.id()).orElseThrow();
        assertEquals("gt6modern:standalone_multi_item_technological_2000", profile.itemId().toString());
        assertEquals(profile.itemId(), entry.itemId().orElseThrow());
        assertEquals("CoverPressureValve", entry.legacyClass());
    }

    @Test void exactPipePlacementAndPostTickGates() {
        for (boolean pipe : List.of(false, true)) for (int tanks : new int[] {-1, 0, 1, 2})
            for (boolean neighbor : List.of(false, true))
                assertEquals(pipe && tanks == 1 && !neighbor, profile.canAttach(pipe, tanks, neighbor));
        assertTrue(profile.interceptConnect(true)); assertFalse(profile.interceptConnect(false));
        for (boolean server : List.of(false, true)) for (boolean stopped : List.of(false, true))
            for (boolean pipe : List.of(false, true)) for (long age : new long[] {-1, 0, 2, 3, 20, Long.MAX_VALUE})
                assertEquals(server && !stopped && pipe && age > 2, profile.active(server, stopped, age, pipe));
    }
    @Test void fullOnlyTankPriorityNeverFallsBackToGasExhaust() {
        for (boolean full : List.of(false, true)) for (boolean tank : List.of(false, true))
            for (boolean gas : List.of(false, true)) for (boolean collision : List.of(false, true)) {
                var expected = !full ? PressureValveCoverProfile.Destination.NONE : tank
                    ? PressureValveCoverProfile.Destination.ADJACENT_TANK : gas && !collision
                    ? PressureValveCoverProfile.Destination.GAS_EXHAUST : PressureValveCoverProfile.Destination.NONE;
                assertEquals(expected, profile.destination(full, tank, gas, collision));
            }
    }
    @Test void fluidTemperatureBoundariesAndCapAreLiteral() {
        assertEquals(0, profile.thermalDamage(260)); assertEquals(0, profile.thermalDamage(320));
        assertEquals(1, profile.thermalDamage(259)); assertEquals(1, profile.thermalDamage(321));
        assertEquals(4, profile.thermalDamage(400)); assertEquals(4, profile.thermalDamage(220));
        assertEquals(10, profile.thermalDamage(1000)); assertEquals(10, profile.thermalDamage(0));
    }
    @Test void exactValveHasNoGenericConsumerOrFreeModeAndDelegatesConnectionToHost() {
        var definition = CompleteAttachmentCatalog.loadDefault().get(profile.id()).orElseThrow();
        var behavior = new CatalogAttachmentBehavior(definition);
        var installed = behavior.defaultAttachment();
        for (AttachmentSide side : AttachmentSide.values()) {
            assertEquals(AttachmentAccessPolicy.ALLOW_ALL, behavior.accessPolicy(side, installed));
            var use = behavior.interact(side, installed, AttachmentInteraction.use(8, 8, false));
            assertFalse(use.handled()); assertEquals(installed, use.attachment());
        }
        var metrics = new AttachmentMetrics(1, 1, 1, 1, true, 0, 365);
        var result = CatalogAttachmentRuntime.evaluate(definition, metrics, false, true);
        assertEquals(AttachmentRuntimeAction.NONE, result.action()); assertFalse(result.activeThisTick());
    }
}
