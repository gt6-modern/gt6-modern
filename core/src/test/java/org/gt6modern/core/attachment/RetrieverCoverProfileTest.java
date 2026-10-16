// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import static org.junit.jupiter.api.Assertions.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.gt6modern.core.machine.filter.FilterState.ItemIdentity;
import org.junit.jupiter.api.Test;

class RetrieverCoverProfileTest {
    private final RetrieverCoverProfile profile = RetrieverCoverProfile.all().getFirst();

    @Test void literalSourceRowMatchesActualCatalogIdentityAndCosts() throws IOException {
        try (var input = getClass().getResourceAsStream("retriever-cover-source.tsv")) {
            assertNotNull(input);
            var rows = new String(input.readAllBytes(), StandardCharsets.UTF_8).lines()
                .filter(line -> !line.isBlank() && !line.startsWith("#")).toList();
            assertEquals(1, rows.size());
            var f = rows.getFirst().split("\t");
            assertEquals(Integer.parseInt(f[0]), RetrieverCoverProfile.LEGACY_META);
            assertEquals(f[1], profile.id().toString());
            assertSame(profile, RetrieverCoverProfile.find(AttachmentId.parse(f[1])).orElseThrow());
            assertEquals(f[2], profile.itemId().toString());
            assertEquals(f[3], profile.hostRequirement().name());
            assertEquals(List.of(20L, 15L, 64L, 1000L, 10000L, 1L, 10000L),
                java.util.stream.IntStream.rangeClosed(4, 10).mapToObj(i -> Long.parseLong(f[i])).toList());
            assertEquals(List.of(20L, 15L, 64L, 1000L, 10000L, 1L, 10000L), List.of(
                (long) RetrieverCoverProfile.PERIOD, (long) RetrieverCoverProfile.PHASE,
                (long) RetrieverCoverProfile.TRANSFER_LIMIT, RetrieverCoverProfile.SCREWDRIVER_WORK,
                RetrieverCoverProfile.SOFT_HAMMER_WORK, RetrieverCoverProfile.MAGNIFYING_GLASS_WORK,
                RetrieverCoverProfile.CROWBAR_WORK));
            var entry = CompleteAttachmentCatalog.loadDefault().get(profile.id()).orElseThrow();
            assertEquals(f[2], entry.itemId().orElseThrow().toString());
            assertEquals("CoverRetrieverItem", entry.legacyClass());
            assertEquals(AttachmentKind.ITEM_MOVER, entry.kind());
            assertEquals(profile.hostRequirement(), entry.hostRequirement());
            assertEquals(0, entry.parameterValue());
        }
        assertEquals(1, RetrieverCoverProfile.all().size());
        for (var id : List.of("other:cover_retriever_item", "gt6modern:cover_retriever_item_1031",
                "gt6modern:cover_filter_item", "gt6modern:cover_robot_arm_12081")) {
            assertTrue(RetrieverCoverProfile.find(AttachmentId.parse(id)).isEmpty());
        }
        for (boolean ticking : List.of(false, true)) for (boolean pipe : List.of(false, true)) {
            assertEquals(ticking && pipe, profile.canAttach(ticking, pipe));
        }
    }

    @Test void serverPhaseAndResumeMarkerAreGatedAndConsumedBeforeTransfer() {
        for (long tick = -80; tick <= 80; tick++) assertEquals(tick % 20 == 15, profile.due(tick));
        for (long tick : new long[] {Long.MIN_VALUE, Long.MAX_VALUE, Integer.MIN_VALUE, Integer.MAX_VALUE}) {
            assertEquals(tick % 20 == 15, profile.due(tick));
        }
        assertFalse(profile.due(-5)); // Do not silently substitute floorMod for the source remainder.
        assertEquals(1, profile.onStoppedUpdate((short) 0, false));
        assertEquals(-2, profile.onStoppedUpdate((short) -2, true));
        for (boolean server : List.of(false, true)) for (boolean stopped : List.of(false, true))
            for (boolean pipe : List.of(false, true)) for (boolean capacity : List.of(false, true))
                for (short pending : new short[] {0, 1, -2}) for (long tick : new long[] {14, 15}) {
                    boolean run = server && !stopped && pipe && capacity && (tick == 15 || pending != 0);
                    var attempt = profile.beginAttempt(tick, pending, server, stopped, pipe, capacity);
                    assertEquals(run, attempt.run());
                    assertEquals(run ? 0 : pending, attempt.pending());
                }
        var resumed = profile.beginAttempt(14, (short) 1, true, false, true, true);
        assertTrue(resumed.run());
        // A failed scan must not grant another off-phase attempt.
        assertFalse(profile.beginAttempt(14, resumed.pending(), true, false, true, true).run());
    }

    @Test void sampleAndInversionPreserveMetadataButIgnoreOptionalData() {
        var sample = new ItemIdentity("form_plate", "electrum", Map.of("name", "first"));
        var same = new ItemIdentity("form_plate", "electrum", Map.of("name", "second"));
        var variant = new ItemIdentity("form_plate", "gold", Map.of());
        var carrier = new ItemIdentity("form_ingot", "electrum", Map.of());
        for (boolean inverted : List.of(false, true)) {
            var empty = new RetrieverCoverProfile.Configuration(null, inverted);
            assertTrue(empty.accepts(sample)); assertTrue(empty.accepts(variant));
            assertFalse(empty.accepts(null)); assertSame(empty, empty.configureIfEmpty(null));
            var configured = empty.configureIfEmpty(sample);
            assertTrue(configured.sample().optionalData().isEmpty());
            assertEquals(!inverted, configured.accepts(same));
            assertEquals(inverted, configured.accepts(variant));
            assertEquals(inverted, configured.accepts(carrier));
            assertSame(configured, configured.configureIfEmpty(variant));
            assertEquals(configured, configured.screwdriver().screwdriver());
            assertEquals(!inverted, configured.screwdriver().inverted());
            var cleared = configured.softHammer();
            assertNull(cleared.sample()); assertEquals(inverted, cleared.inverted());
            assertTrue(cleared.accepts(sample));
        }
    }
}
