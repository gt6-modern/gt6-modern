// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.gt6modern.core.attachment.AttachmentCatalogEntry;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentVisual;
import org.gt6modern.core.attachment.CompleteAttachmentCatalog;
import org.gt6modern.neoforge.data.StarterTranslations;
import org.junit.jupiter.api.Test;

/**
 * Resource contract test: pins the classpath PNG coverage of
 * {@link SelectorCoverTexture} plans and the two selector feedback locale keys.
 */
class SelectorCoverTextureResourceContractTest {
    private static final String RESOURCE_PREFIX = "assets/gt6modern/textures/block/legacy/cover/";
    private static final String PNG_SUFFIX = ".png";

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

    private static String resourcePath(String layerPath) {
        String resource = RESOURCE_PREFIX + layerPath + PNG_SUFFIX;
        assertEquals(resource.toLowerCase(java.util.Locale.ROOT), resource,
            "layer path must be lowercase: " + layerPath);
        return resource;
    }

    @Test
    void allSelectorPlanLayerTexturesExistOnClasspath() {
        Set<String> paths = new TreeSet<>();

        for (String legacyClass : new String[] {
            "CoverSelectorManual", "CoverSelectorTag", "CoverSelectorRedstone"
        }) {
            AttachmentId id = idForLegacyClass(legacyClass);
            for (int mode = 0; mode < 16; mode++) {
                var plan = SelectorCoverTexture.plan(
                    visual(id, Map.of("mode", Integer.toString(mode))));
                assertNotNull(plan, legacyClass + " mode " + mode);
                for (var layer : plan.layers()) {
                    paths.add(resourcePath(layer.path()));
                }
            }
        }

        AttachmentId buttonId = idForLegacyClass("CoverSelectorButtonPanel");
        for (int mode = 0; mode < 16; mode++) {
            for (int design = 0; design < 8; design++) {
                var plan = SelectorCoverTexture.plan(visual(buttonId, Map.of(
                    "mode", Integer.toString(mode),
                    "button_design", Integer.toString(design))));
                assertNotNull(plan, "button mode " + mode + " design " + design);
                for (var layer : plan.layers()) {
                    paths.add(resourcePath(layer.path()));
                }
            }
        }

        assertEquals(75, paths.size(), "unexpected selector texture count: " + paths);

        var loader = SelectorCoverTextureResourceContractTest.class.getClassLoader();
        for (String path : paths) {
            assertNotNull(loader.getResource(path), "missing classpath resource: " + path);
        }
    }

    @Test
    void selectorFeedbackLocaleKeysHaveExactStrings() {
        Map<String, String> en = StarterTranslations.catalog(StarterTranslations.EN_US);
        Map<String, String> zh = StarterTranslations.catalog(StarterTranslations.ZH_CN);

        assertEquals("Buttons will reset.",
            en.get("message.gt6modern.cover.selector.reset_enabled"));
        assertEquals("Buttons stay pressed.",
            en.get("message.gt6modern.cover.selector.reset_disabled"));

        assertEquals("按钮将自动复位。",
            zh.get("message.gt6modern.cover.selector.reset_enabled"));
        assertEquals("按钮将保持按下。",
            zh.get("message.gt6modern.cover.selector.reset_disabled"));
    }
}
