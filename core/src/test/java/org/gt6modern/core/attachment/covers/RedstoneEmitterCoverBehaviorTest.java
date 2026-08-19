// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment.covers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.junit.jupiter.api.Test;

class RedstoneEmitterCoverBehaviorTest {
    private final RedstoneEmitterCoverBehavior behavior =
        new RedstoneEmitterCoverBehavior();

    @Test
    void defaultsToZeroWeakOutput() {
        SideAttachment attachment = behavior.defaultAttachment();
        assertEquals(0, behavior.weakSignal(attachment));
        assertEquals(0, behavior.strongSignal(attachment));
        assertFalse(behavior.strong(attachment));
        assertEquals("0", behavior.visualState(attachment).require("signal"));
    }

    @Test
    void legacyIncrementDecrementAndBitRegionsMatchTheSixteenCellPanel() {
        SideAttachment state = behavior.defaultAttachment();
        state = use(state, 12, 1);
        assertEquals(1, behavior.weakSignal(state));
        state = use(state, 1, 1);
        assertEquals(0, behavior.weakSignal(state));
        state = use(state, 1, 1);
        assertEquals(15, behavior.weakSignal(state));
        state = use(state, 12, 1);
        assertEquals(0, behavior.weakSignal(state));

        state = use(state, 2, 9);
        assertEquals(8, behavior.weakSignal(state));
        state = use(state, 6, 9);
        assertEquals(12, behavior.weakSignal(state));
        state = use(state, 9, 9);
        assertEquals(14, behavior.weakSignal(state));
        state = use(state, 12, 9);
        assertEquals(15, behavior.weakSignal(state));
        state = use(state, 7, 7);
        assertEquals(15, behavior.weakSignal(state));
    }

    @Test
    void shearsAdapterTogglesStrongOutputWithoutChangingSignal() {
        SideAttachment state = behavior.defaultAttachment().withState(
            AttachmentFields.of("signal", "9")
        );
        var result = behavior.interact(
            AttachmentSide.EAST,
            state,
            AttachmentInteraction.tool(
                RedstoneEmitterCoverBehavior.CUTTER_TOOL,
                8,
                8,
                false
            )
        );
        assertTrue(result.handled());
        assertEquals(9, behavior.weakSignal(result.attachment()));
        assertEquals(9, behavior.strongSignal(result.attachment()));
        assertTrue(behavior.strong(result.attachment()));
    }

    @Test
    void malformedFieldsFailClosed() {
        SideAttachment invalidSignal = behavior.defaultAttachment().withState(
            AttachmentFields.of("signal", "16")
        );
        assertThrows(IllegalArgumentException.class, () -> behavior.validate(invalidSignal));
        SideAttachment extra = new SideAttachment(
            RedstoneEmitterCoverBehavior.ID,
            new AttachmentFields(java.util.Map.of("strong", "0", "extra", "1")),
            AttachmentFields.of("signal", "0")
        );
        assertThrows(IllegalArgumentException.class, () -> behavior.validate(extra));
    }

    private SideAttachment use(SideAttachment attachment, int faceU, int faceV) {
        var result = behavior.interact(
            AttachmentSide.NORTH,
            attachment,
            AttachmentInteraction.use(faceU, faceV, false)
        );
        return result.attachment();
    }
}
