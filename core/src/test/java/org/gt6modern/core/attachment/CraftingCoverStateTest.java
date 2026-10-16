// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CraftingCoverStateTest {
    @Test void exactCatalogIdentityAndPinnedToolCosts() {
        var definition = CompleteAttachmentCatalog.loadDefault().get(CraftingCoverState.ID).orElseThrow();
        assertEquals("CoverCrafting", definition.legacyClass());
        assertEquals(CraftingCoverState.ITEM_ID, definition.itemId().orElseThrow());
        assertEquals(100, CraftingCoverState.CHISEL_COST);
        assertEquals(10_000, CraftingCoverState.CROWBAR_COST);
        assertFalse(CraftingCoverState.isCrafting(AttachmentId.gt6Modern("cover_texture_multi")));
    }

    @Test void everyOldLegalModeDisplaysAndCyclesWithoutLosingOtherFields() {
        var behavior = new CatalogAttachmentBehavior(CompleteAttachmentCatalog.loadDefault().get(CraftingCoverState.ID).orElseThrow());
        for (int mode = 0; mode <= 15; mode++) {
            var original = behavior.defaultAttachment()
                .withConfiguration(new AttachmentFields(Map.of("inverted", "1", "outward", "0")))
                .withState(new AttachmentFields(Map.of("signal", "15", "mode", Integer.toString(mode), "slot", "32767")));
            assertSame(original, behavior.validate(original));
            assertEquals(mode % 6, CraftingCoverState.design(original));
            assertEquals(Integer.toString(mode), original.state().require("mode"));
            var changed = CraftingCoverState.cycle(original);
            assertEquals((mode + 1) % 6, CraftingCoverState.design(changed));
            assertEquals(original.configuration(), changed.configuration());
            assertEquals("15", changed.state().require("signal"));
            assertEquals("32767", changed.state().require("slot"));
            assertEquals(original.id(), changed.id());
            assertSame(changed, behavior.validate(changed));
        }
    }

    @Test void cyclePreservesUnrelatedFieldsAndCompatibleIntegerSpelling() {
        var value = new SideAttachment(CraftingCoverState.ID, AttachmentFields.of("opaque", "configuration"),
            new AttachmentFields(Map.of("mode", "+0015", "opaque", "state")));
        assertEquals(3, CraftingCoverState.design(value));
        var changed = CraftingCoverState.cycle(value);
        assertEquals("state", changed.state().require("opaque"));
        assertEquals(value.configuration(), changed.configuration());
        assertEquals("4", changed.state().require("mode"));
    }

    @Test void invalidModesAndWrongIdentityCannotBeCycled() {
        for (int mode : new int[]{-1, 16, Integer.MAX_VALUE})
            assertThrows(IllegalArgumentException.class, () -> CraftingCoverState.design(mode));
        assertThrows(IllegalArgumentException.class, () -> CraftingCoverState.cycle(new SideAttachment(
            AttachmentId.gt6Modern("cover_drain"), AttachmentFields.empty(), AttachmentFields.of("mode", "0"))));
    }
}
