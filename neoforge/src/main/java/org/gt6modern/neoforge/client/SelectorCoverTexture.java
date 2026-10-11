// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import java.util.List;
import org.gt6modern.core.attachment.AttachmentVisual;
import org.gt6modern.neoforge.attachment.Gt6Attachments;

/** Pinned legacy selector texture plan; pure selection logic for unit testing. */
final class SelectorCoverTexture {
    private static final String MODE = "mode";
    private static final String SIGNAL = "signal";
    private static final String BUTTON_DESIGN = "button_design";

    record Layer(String path, int index) {
    }

    record Plan(List<Layer> layers) {
    }

    private SelectorCoverTexture() {
    }

    /** Returns the texture plan for a selector cover, or null for non-selector covers. */
    static Plan plan(AttachmentVisual visual) {
        String legacyClass = Gt6Attachments.CATALOG
            .get(visual.id())
            .map(entry -> entry.legacyClass())
            .orElse(null);
        if (legacyClass == null) {
            return null;
        }
        return switch (legacyClass) {
            case "CoverSelectorManual" ->
                single("manualselector/underlay", "manualselector/" + mode(visual));
            case "CoverSelectorTag" ->
                single("selectortag/underlay", "selectortag/" + mode(visual));
            case "CoverSelectorRedstone" ->
                single("redstoneselector/underlay", "redstoneselector/" + mode(visual));
            case "CoverSelectorButtonPanel" -> {
                int design = buttonDesign(visual);
                String base = switch (design) {
                    case 1 -> "underlay_0_to_15";
                    case 2 -> "underlay_0_to_f";
                    case 3 -> "underlay_1_to_16";
                    case 4 -> "underlay_16_1_to_15";
                    case 5 -> "underlay_keypad_1_to_9";
                    case 6 -> "underlay_keypad_9_to_1";
                    case 7 -> "underlay_bits";
                    default -> "underlay";
                };
                yield new Plan(List.of(
                    new Layer("buttonselector/" + base, 1),
                    new Layer("buttonselector/" + mode(visual), 2)
                ));
            }
            default -> null;
        };
    }

    private static Plan single(String underlay, String surface) {
        return new Plan(List.of(
            new Layer(underlay, 1),
            new Layer(surface, 2)
        ));
    }

    private static int mode(AttachmentVisual visual) {
        return clamp(visual.fields().value(MODE).map(SelectorCoverTexture::parse).orElse(0), 0, 15);
    }

    private static int signal(AttachmentVisual visual) {
        return clamp(visual.fields().value(SIGNAL).map(SelectorCoverTexture::parse).orElse(0), 0, 15);
    }

    private static int buttonDesign(AttachmentVisual visual) {
        return clamp(visual.fields().value(BUTTON_DESIGN).map(SelectorCoverTexture::parse).orElse(0), 0, 7);
    }

    private static int parse(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    private static int clamp(int value, int min, int max) {
        return value < min ? min : value > max ? max : value;
    }
}
