// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class CustomGearboxTranslationsTest {
    @Test void bothLocalesContainEveryDiagnosticDirectionAndTooltipWithMatchingPlaceholders() {
        var english = StarterTranslations.catalog("en_us"); var chinese = StarterTranslations.catalog("zh_cn");
        for (String prefix : new String[]{"message.gt6modern.custom_gearbox.", "tooltip.gt6modern.custom_gearbox.", "direction.gt6modern."}) {
            var keys = english.keySet().stream().filter(key -> key.startsWith(prefix)).toList(); assertFalse(keys.isEmpty());
            for (String key : keys) {
                assertNotNull(chinese.get(key)); assertFalse(chinese.get(key).isBlank());
                assertEquals(english.get(key).chars().filter(c -> c == '%').count(), chinese.get(key).chars().filter(c -> c == '%').count());
            }
        }
    }
}
