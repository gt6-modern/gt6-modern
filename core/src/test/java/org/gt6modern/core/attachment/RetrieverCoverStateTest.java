// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Map;
import org.gt6modern.core.machine.filter.FilterState.ItemIdentity;
import org.junit.jupiter.api.Test;

class RetrieverCoverStateTest {
    private static final AttachmentId ID = AttachmentId.gt6Modern("cover_retriever_item");
    @Test void exactLegacyShapeMigratesWithoutOverwritingConfigurationOrSignedSlot() {
        var old = new SideAttachment(ID, new AttachmentFields(Map.of("inverted", "1", "outward", "0")),
            new AttachmentFields(Map.of("signal", "+15", "mode", "07", "slot", "-32768")));
        var migrated = RetrieverCoverState.validate(old);
        assertEquals(old.configuration(), migrated.configuration());
        for (String key : old.state().values().keySet()) assertEquals(old.state().require(key), migrated.state().require(key));
        assertEquals(0, RetrieverCoverState.pending(migrated));
        assertEquals(3, old.state().values().size());
        assertEquals(migrated, RetrieverCoverState.validate(migrated));
    }
    @Test void partialUnknownFutureAndNoncanonicalShapesAreRejected() {
        var value = RetrieverCoverState.fresh(ID);
        assertThrows(IllegalArgumentException.class, () -> RetrieverCoverState.validate(value.withState(value.state().with("retriever_schema", "2"))));
        assertThrows(IllegalArgumentException.class, () -> RetrieverCoverState.validate(value.withState(value.state().with("pending", "32768"))));
        assertThrows(IllegalArgumentException.class, () -> RetrieverCoverState.validate(value.withState(value.state().with("pending", "+1"))));
        assertThrows(IllegalArgumentException.class, () -> RetrieverCoverState.validate(value.withConfiguration(value.configuration().with("unknown", "x"))));
        assertThrows(IllegalArgumentException.class, () -> RetrieverCoverState.validate(value.withConfiguration(value.configuration().with("sample_raw", "broken"))));
        assertThrows(IllegalArgumentException.class, () -> RetrieverCoverState.fresh(AttachmentId.gt6Modern("cover_item_filter")));
    }
    @Test void sampleCaptureIsSingleGhostAndResetRetainsInversion() {
        var identity = new ItemIdentity("minecraft:stone", "{damage:0}", Map.of("name", "irrelevant"));
        var first = RetrieverCoverState.capture(RetrieverCoverState.fresh(ID), identity, "opaque source text");
        assertEquals(Map.of(), RetrieverCoverState.sample(first).optionalData());
        assertEquals(first, RetrieverCoverState.capture(first, new ItemIdentity("minecraft:dirt", "0", Map.of()), "other"));
        var inverted = RetrieverCoverState.toggle(first);
        assertTrue(RetrieverCoverState.inverted(inverted));
        var cleared = RetrieverCoverState.clear(inverted);
        assertTrue(RetrieverCoverState.inverted(cleared));
        assertNull(RetrieverCoverState.sample(cleared));
        assertEquals("opaque source text", RetrieverCoverState.rawSample(first));
    }
    @Test void pendingSurvivesEveryStateOperationAndVisualsContainNoSample() {
        var value = RetrieverCoverState.pending(RetrieverCoverState.fresh(ID), Short.MIN_VALUE);
        assertEquals(Short.MIN_VALUE, RetrieverCoverState.pending(RetrieverCoverState.toggle(value)));
        assertEquals(Short.MIN_VALUE, RetrieverCoverState.pending(RetrieverCoverState.clear(value)));
        RetrieverCoverState.validateVisual(AttachmentFields.of("inverted", "1"));
        assertThrows(IllegalArgumentException.class, () -> RetrieverCoverState.validateVisual(AttachmentFields.of("inverted", "2")));
        assertThrows(IllegalArgumentException.class, () -> RetrieverCoverState.validateVisual(new AttachmentFields(Map.of("inverted", "0", "sample_raw", "secret"))));
    }
}
