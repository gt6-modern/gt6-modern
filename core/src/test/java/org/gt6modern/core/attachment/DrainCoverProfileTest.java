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
class DrainCoverProfileTest {
    private final DrainCoverProfile profile = DrainCoverProfile.all().getFirst();
    @Test void sourceRowsAndActualCatalogIdentity() throws IOException {
        Map<String, Integer> values;
        try (var input = getClass().getResourceAsStream("drain-cover-source.tsv")) {
            assertNotNull(input);
            values = new String(input.readAllBytes(), StandardCharsets.UTF_8).lines()
                .filter(line -> !line.isBlank() && !line.startsWith("#"))
                .map(line -> line.split("\t", -1))
                .collect(Collectors.toMap(f -> f[0], f -> Integer.parseInt(f[1])));
        }
        assertEquals(DrainCoverProfile.LEGACY_META, values.get("identity").intValue());
        assertEquals(DrainCoverProfile.CROWBAR_WORK, values.get("crowbar_work").longValue());
        assertEquals(DrainCoverProfile.SPECIAL_WATER_AMOUNT, values.get("special_water_amount").intValue());
        assertTrue(profile.rainDue(values.get("rain_period") + values.get("rain_phase")));
        assertTrue(profile.xpDue(values.get("xp_period") + values.get("xp_phase")));
        assertTrue(profile.worldFluidDue(values.get("world_period") + values.get("world_phase"), false));
        assertEquals(1, DrainCoverProfile.all().size());
        assertEquals("gt6modern:cover_drain", profile.id().toString());
        assertSame(profile, DrainCoverProfile.find(profile.id()).orElseThrow());
        assertTrue(DrainCoverProfile.find(AttachmentId.parse("other:cover_drain" )).isEmpty());
        assertTrue(DrainCoverProfile.find(AttachmentId.gt6Modern("cover_vent")).isEmpty());
        var entry = CompleteAttachmentCatalog.loadDefault().get(profile.id()).orElseThrow();
        assertEquals("gt6modern:standalone_multi_item_technological_1020", profile.itemId().toString());
        assertEquals(profile.itemId(), entry.itemId().orElseThrow());
        assertEquals("CoverDrain", entry.legacyClass());
    }

    @Test void hostAuthorityAndIndependentSignedPhases() {
        for (boolean ticking : List.of(false, true)) for (boolean fluid : List.of(false, true))
            assertEquals(ticking && fluid, profile.canAttach(ticking, fluid));
        for (boolean server : List.of(false, true)) for (boolean stopped : List.of(false, true))
            for (boolean fluid : List.of(false, true)) assertEquals(server && !stopped && fluid, profile.active(server, stopped, fluid));
        for (long tick = -200; tick < 200; tick++) {
            assertEquals(tick % 100 == 10, profile.rainDue(tick));
            assertEquals(tick % 100 == 50, profile.xpDue(tick));
            assertEquals(tick % 20 == 5, profile.worldFluidDue(tick, false));
            assertTrue(profile.worldFluidDue(tick, true));
            assertEquals(tick % 20 == 5, profile.entityDue(tick));
            assertEquals(tick % 5 == 0, profile.playerXpDue(tick));
        }
        assertFalse(profile.rainDue(-90)); assertFalse(profile.xpDue(-50));
        assertFalse(profile.worldFluidDue(-15, false));
        for (long tick : new long[] {Long.MIN_VALUE, Long.MAX_VALUE}) {
            assertEquals(tick % 100 == 10, profile.rainDue(tick));
            assertEquals(tick % 100 == 50, profile.xpDue(tick));
            assertEquals(tick % 20 == 5, profile.worldFluidDue(tick, false));
        }
    }
    @Test void rainAndEntityQuantitiesDoNotClaimEnvironmentalEligibility() {
        assertEquals(0, profile.rainAmount(0, 1, false));
        assertEquals(0, profile.rainAmount(1, 0.199F, true));
        assertEquals(5000, profile.rainAmount(0.5F, 0.2F, false));
        assertEquals(10000, profile.rainAmount(0.5F, 0.2F, true));
        assertEquals(1, profile.rainAmount(0.00001F, 1, false));
        assertEquals(1, profile.slimeAmount(0)); assertEquals(4, profile.slimeAmount(4));
        assertEquals(1, profile.sewageAmount(0.1F, 0.1F)); assertEquals(160, profile.sewageAmount(2, 2));
    }
    @Test void ordinaryGravityAndQuantaDensityStaySeparate() {
        for (int side = 0; side < 6; side++) for (boolean light : List.of(false, true)) {
            assertTrue(profile.ordinaryFluidDirection(side, true, light));
            assertEquals(side >= 2 || side == (light ? 0 : 1), profile.ordinaryFluidDirection(side, false, light));
            assertEquals(side >= 2 || side == (light ? 0 : 1), profile.quantaDirection(side, light ? 1 : -1));
        }
        for (int side : new int[] {-1, 6}) {
            assertFalse(profile.ordinaryFluidDirection(side, true, true)); assertFalse(profile.quantaDirection(side, 1));
        }
    }
    @Test void exactDrainKeepsWorldFluidKindAndSixSideDefaultsButHasNoGenericActions() {
        var entry = CompleteAttachmentCatalog.loadDefault().get(profile.id()).orElseThrow();
        assertEquals(AttachmentKind.WORLD_FLUID, entry.kind());
        var behavior = new CatalogAttachmentBehavior(entry);
        var installed = behavior.defaultAttachment();
        for (AttachmentSide side : AttachmentSide.values()) {
            assertEquals(AttachmentAccessPolicy.ALLOW_ALL, behavior.accessPolicy(side, installed));
            var use = behavior.interact(side, installed, AttachmentInteraction.use(8, 8, true));
            assertFalse(use.handled()); assertEquals(installed, use.attachment());
            var tool = behavior.interact(side, installed, AttachmentInteraction.tool(
                org.gt6modern.core.registry.NamespacedId.parse("gt6modern:screwdriver"), 8, 8, false));
            assertFalse(tool.handled()); assertEquals(installed, tool.attachment());
        }
        var metrics = new AttachmentMetrics(1, 1, 1, 1, true, 0, 105);
        for (boolean outward : List.of(false, true)) for (boolean inverted : List.of(false, true)) {
            var result = CatalogAttachmentRuntime.evaluate(entry, metrics, inverted, outward);
            assertEquals(AttachmentRuntimeAction.NONE, result.action());
            assertEquals(AttachmentTransferDirection.NONE, result.direction());
        }
    }
}
