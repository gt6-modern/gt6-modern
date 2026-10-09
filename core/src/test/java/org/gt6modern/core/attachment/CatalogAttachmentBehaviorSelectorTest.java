// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.Optional;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class CatalogAttachmentBehaviorSelectorTest {
    private static final CompleteAttachmentCatalog CATALOG = CompleteAttachmentCatalog.loadDefault();

    private static CatalogAttachmentBehavior behaviorFor(String legacyClass) {
        return CATALOG.entries().stream()
            .filter(entry -> entry.legacyClass().equals(legacyClass))
            .findFirst()
            .map(CatalogAttachmentBehavior::new)
            .orElseThrow(() -> new IllegalStateException(
                "Missing catalog entry for " + legacyClass));
    }

    @Test
    void tagSelectorUsesSelectedModeNotParameterValue() {
        CatalogAttachmentBehavior tag = behaviorFor("CoverSelectorTag");
        SideAttachment attachment = tag.validate(new SideAttachment(
            tag.id(),
            new AttachmentFields(Map.of("inverted", "0", "outward", "1")),
            new AttachmentFields(Map.of("signal", "0", "mode", "7", "slot", "-1"))
        ));
        AttachmentMetrics metrics = new AttachmentMetrics(
            0, 0, 0, 0, false, 0, 0).withSelectedMode(9);
        AttachmentEvaluation evaluation = CatalogAttachmentRuntime.evaluate(
            tag.definition(), metrics, false, true
        );
        assertEquals(9, evaluation.selectedMode());
    }

    @Test
    void buttonPanelVisualStateIncludesValidatedDesign() {
        CatalogAttachmentBehavior panel = behaviorFor("CoverSelectorButtonPanel");
        SideAttachment attachment = panel.validate(new SideAttachment(
            panel.id(),
            new AttachmentFields(Map.of("inverted", "0", "outward", "1")),
            new AttachmentFields(Map.of(
                "signal", "3", "mode", "5", "slot", "-1",
                "selector_schema", "1", "button_value", "0", "button_design", "6"
            ))
        ));
        AttachmentFields visual = panel.visualState(attachment);
        assertEquals("3", visual.require("signal"));
        assertEquals("5", visual.require("mode"));
        assertEquals("6", visual.require("button_design"));
    }

    @Test
    void buttonPanelVisualStateLegacyDefaultDesignZero() {
        CatalogAttachmentBehavior panel = behaviorFor("CoverSelectorButtonPanel");
        SideAttachment attachment = panel.validate(new SideAttachment(
            panel.id(),
            new AttachmentFields(Map.of("inverted", "0", "outward", "1")),
            new AttachmentFields(Map.of("signal", "0", "mode", "0", "slot", "-1"))
        ));
        AttachmentFields visual = panel.visualState(attachment);
        assertEquals("0", visual.require("button_design"));
    }

    @Test
    void nonButtonVisualStateKeepsExactSignalAndMode() {
        CatalogAttachmentBehavior tag = behaviorFor("CoverSelectorTag");
        SideAttachment attachment = tag.validate(new SideAttachment(
            tag.id(),
            new AttachmentFields(Map.of("inverted", "0", "outward", "1")),
            new AttachmentFields(Map.of("signal", "11", "mode", "4", "slot", "-1"))
        ));
        AttachmentFields visual = tag.visualState(attachment);
        assertEquals(Map.of("signal", "11", "mode", "4"), visual.values());
    }
}
