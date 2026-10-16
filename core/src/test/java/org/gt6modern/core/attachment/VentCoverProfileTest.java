// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Authored source contracts; execution NOT_RUN in the source preparation window. */
class VentCoverProfileTest {
    private final VentCoverProfile profile = VentCoverProfile.all().getFirst();

    @Test void exactIdentityAndTickingFluidHost() {
        assertEquals(1, VentCoverProfile.all().size());
        assertEquals(1022, VentCoverProfile.LEGACY_META);
        assertEquals("gt6modern:standalone_multi_item_technological_1022", profile.itemId().toString());
        assertSame(profile, VentCoverProfile.find(AttachmentId.gt6Modern("cover_vent")).orElseThrow());
        assertTrue(VentCoverProfile.find(AttachmentId.gt6Modern("cover_drain")).isEmpty());
        assertEquals(AttachmentHostRequirement.FLUID, profile.hostRequirement());
        assertTrue(profile.canAttach(true, true));
        assertFalse(profile.canAttach(false, true));
        assertFalse(profile.canAttach(true, false));
        assertEquals(10_000, VentCoverProfile.CROWBAR_WORK);
    }
    @Test void sourceRowsPinSixGlobalPhasesAndSignedRemainder() throws Exception {
        try (var input = getClass().getResourceAsStream("vent-cover-source.tsv")) {
            assertNotNull(input);
            var rows = new String(input.readAllBytes(), StandardCharsets.UTF_8).lines()
                .filter(line -> !line.startsWith("#") && !line.isBlank()).toList();
            assertEquals(6, rows.size());
            for (int side = 0; side < 6; side++) {
                String[] fields = rows.get(side).split("\t");
                assertEquals(side, Integer.parseInt(fields[0]));
                int phase = Integer.parseInt(fields[1]);
                assertEquals(360, Integer.parseInt(fields[2]));
                assertEquals(VentCoverProfile.AIR_AMOUNT, Integer.parseInt(fields[3]));
                for (long tick = -360; tick < 720; tick++) {
                    assertEquals(tick >= 0 && tick % 360 == phase, profile.due(tick, side));
                }
                assertTrue(profile.canCollect(phase, side, true, false, true, true));
                assertFalse(profile.canCollect(phase, side, false, false, true, true));
                assertFalse(profile.canCollect(phase, side, true, true, true, true));
                assertFalse(profile.canCollect(phase, side, true, false, false, true));
                assertFalse(profile.canCollect(phase, side, true, false, true, false));
            }
        }
        assertThrows(IllegalArgumentException.class, () -> profile.due(30, 6));
    }
    @Test void nativeAirUsesRealThreeFluidIdsAndLeavesCustomDimensionsUnresolved() {
        String[] dimensions = {"overworld", "the_nether", "the_end"};
        String[] fluids = {"air", "netherair", "enderair"};
        for (int i = 0; i < 3; i++) assertEquals("gt6modern:" + fluids[i],
            profile.nativeAir(new NamespacedId("minecraft", dimensions[i])).orElseThrow().toString());
        assertTrue(profile.nativeAir(new NamespacedId("example", "moon")).isEmpty());
    }
    @Test void coveredFaceFirstAndAnyOnlyAfterZeroWithNoPartialTopUp() {
        for (int side = 0; side < 6; side++) {
            List<Integer> calls = new ArrayList<>();
            assertEquals(17, profile.firstAcceptedFill(side, (face, amount) -> {
                calls.add(face); assertEquals(256_000, amount); return 17;
            }));
            assertEquals(List.of(side), calls);
            calls.clear();
            assertEquals(41, profile.firstAcceptedFill(side, (face, amount) -> {
                calls.add(face); assertEquals(256_000, amount); return face == 6 ? 41 : 0;
            }));
            assertEquals(List.of(side, 6), calls);
            calls.clear();
            assertEquals(0, profile.firstAcceptedFill(side, (face, amount) -> { calls.add(face); return 0; }));
            assertEquals(List.of(side, 6), calls);
        }
    }
    @Test void installedVentIsTransparentAndNeverInventsDirectionOrToolModes() {
        var behavior = new CatalogAttachmentBehavior(CompleteAttachmentCatalog.loadDefault().get(profile.id()).orElseThrow());
        for (boolean outward : new boolean[]{false, true}) {
            var installed = behavior.withOutward(behavior.defaultAttachment(), outward);
            for (AttachmentSide side : AttachmentSide.values()) {
                assertEquals(AttachmentAccessPolicy.ALLOW_ALL, behavior.accessPolicy(side, installed));
                for (boolean sneak : new boolean[]{false, true}) {
                    var result = behavior.interact(side, installed, AttachmentInteraction.use(8, 8, sneak));
                    assertFalse(result.handled()); assertEquals(installed, result.attachment());
                    for (String tool : new String[]{"screwdriver", "softhammer", "monkeywrench", "crowbar"}) {
                        result = behavior.interact(side, installed,
                            AttachmentInteraction.tool(new NamespacedId("gt6modern", tool), 8, 8, sneak));
                        assertFalse(result.handled()); assertEquals(installed, result.attachment());
                    }
                }
            }
        }
    }
}
