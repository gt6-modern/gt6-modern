// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Map;
import org.gt6modern.core.attachment.AttachmentCatalogEntry;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentVisual;
import org.gt6modern.core.attachment.CompleteAttachmentCatalog;
import org.junit.jupiter.api.Test;

class SelectorCoverTextureTest {
    private static final CompleteAttachmentCatalog CATALOG = CompleteAttachmentCatalog.loadDefault();

    private static AttachmentId idForLegacyClass(String legacyClass) {
        return CATALOG.entries().stream()
            .filter(entry -> entry.legacyClass().equals(legacyClass))
            .map(AttachmentCatalogEntry::id)
            .findFirst()
            .orElseThrow(() -> new IllegalStateException(
                "Missing catalog entry for " + legacyClass));
    }

    private static AttachmentVisual visual(AttachmentId id, Map<String, String> fields) {
        return new AttachmentVisual(id, new AttachmentFields(fields));
    }

    @Test
    void manualSelectorUsesUnderlayAndMode0To15() {
        AttachmentId id = idForLegacyClass("CoverSelectorManual");
        for (int mode = 0; mode < 16; mode++) {
            var plan = SelectorCoverTexture.plan(visual(id, Map.of("mode", Integer.toString(mode))));
            assertNotNull(plan);
            assertEquals("manualselector/underlay", plan.layers().get(0).path());
            assertEquals("manualselector/" + mode, plan.layers().get(1).path());
        }
    }

    @Test
    void tagSelectorUsesUnderlayAndMode0To15() {
        AttachmentId id = idForLegacyClass("CoverSelectorTag");
        for (int mode = 0; mode < 16; mode++) {
            var plan = SelectorCoverTexture.plan(visual(id, Map.of("mode", Integer.toString(mode))));
            assertNotNull(plan);
            assertEquals("selectortag/underlay", plan.layers().get(0).path());
            assertEquals("selectortag/" + mode, plan.layers().get(1).path());
        }
    }

    @Test
    void redstoneSelectorUsesUnderlayAndMode0To15() {
        AttachmentId id = idForLegacyClass("CoverSelectorRedstone");
        for (int mode = 0; mode < 16; mode++) {
            var plan = SelectorCoverTexture.plan(visual(id, Map.of("mode", Integer.toString(mode))));
            assertNotNull(plan);
            assertEquals("redstoneselector/underlay", plan.layers().get(0).path());
            assertEquals("redstoneselector/" + mode, plan.layers().get(1).path());
        }
    }

    @Test
    void buttonPanelUsesEightDesignsInExactOrder() {
        AttachmentId id = idForLegacyClass("CoverSelectorButtonPanel");
        String[] bases = {
            "underlay",
            "underlay_0_to_15",
            "underlay_0_to_f",
            "underlay_1_to_16",
            "underlay_16_1_to_15",
            "underlay_keypad_1_to_9",
            "underlay_keypad_9_to_1",
            "underlay_bits"
        };
        for (int design = 0; design < bases.length; design++) {
            var plan = SelectorCoverTexture.plan(visual(id, Map.of(
                "mode", "0", "button_design", Integer.toString(design))));
            assertNotNull(plan);
            assertEquals("buttonselector/" + bases[design], plan.layers().get(0).path());
            assertEquals("buttonselector/0", plan.layers().get(1).path());
        }
    }

    @Test
    void buttonPanelLegacyDefaultDesignIsZero() {
        AttachmentId id = idForLegacyClass("CoverSelectorButtonPanel");
        var plan = SelectorCoverTexture.plan(visual(id, Map.of("mode", "0")));
        assertNotNull(plan);
        assertEquals("buttonselector/underlay", plan.layers().get(0).path());
    }

    @Test
    void unknownCoverReturnsNull() {
        assertNull(SelectorCoverTexture.plan(visual(
            AttachmentId.gt6Modern("cover/unknown"), Map.of("mode", "0"))));
    }
}
