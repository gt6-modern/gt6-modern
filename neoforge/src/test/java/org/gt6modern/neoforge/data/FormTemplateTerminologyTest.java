// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * P12-H05 S3: form-template terminology invariants. The Chinese form patterns
 * must keep every modifier the English pattern encodes (no collapsing), must
 * never fall back to the former {@code ·形态（…）} placeholder, and must be a
 * complete coverage of the generated {@code form.gt6modern.*} template keys.
 */
class FormTemplateTerminologyTest {
    @Test
    void zhFormPatternsCoverEveryTemplateAndKeepModifiers() {
        var english = StarterTranslations.catalog(StarterTranslations.EN_US);
        var chinese = StarterTranslations.catalog(StarterTranslations.ZH_CN);

        Map<String, String> enForms = new HashMap<>();
        Map<String, String> zhForms = new HashMap<>();
        for (String key : english.keySet()) {
            if (!key.startsWith("form.gt6modern.")) {
                continue;
            }
            enForms.put(key, english.get(key));
            zhForms.put(key, chinese.get(key));
        }
        assertEquals(enForms.size(), zhForms.size(), "zh form template key coverage");
        assertFalse(zhForms.isEmpty());

        for (Map.Entry<String, String> entry : enForms.entrySet()) {
            String zh = zhForms.get(entry.getKey());
            assertTrue(zh != null && !zh.isBlank(), "missing zh form value: " + entry.getKey());
            assertFalse(zh.contains("形态（"), "placeholder zh form value: " + entry.getKey());
            // Mirror semantics: literal-name keys contributed by other domains
            // (e.g. form.gt6modern.mold.* mold-shape names from main) carry no
            // template placeholder in either locale; H05's discipline is that zh
            // keeps %1$s wherever the English template encodes it.
            if (entry.getValue().contains("%1$s")) {
                assertTrue(zh.contains("%1$s"), "zh form pattern must keep %1$s: " + entry.getKey());
            }
        }
    }

    @Test
    void distinctEnglishTemplatesKeepDistinctChineseTemplates() {
        var english = StarterTranslations.catalog(StarterTranslations.EN_US);
        var chinese = StarterTranslations.catalog(StarterTranslations.ZH_CN);

        // Where legacy English itself reuses one template for two form paths
        // (arrow / arrow_gt_wood, chunk / chunk_gt, scrap / scrap_gt), the Chinese
        // side may keep the same text or disambiguate; both are accepted.
        Map<String, String> enByZh = new HashMap<>();
        for (String key : english.keySet()) {
            if (!key.startsWith("form.gt6modern.")) {
                continue;
            }
            String zh = chinese.get(key);
            String previous = enByZh.put(zh, english.get(key));
            if (previous != null) {
                assertEquals(
                    previous,
                    english.get(key),
                    "distinct English form templates collapsed to one Chinese template: "
                        + previous
                        + " vs "
                        + english.get(key)
                        + " -> "
                        + zh
                );
            }
        }
    }
}
