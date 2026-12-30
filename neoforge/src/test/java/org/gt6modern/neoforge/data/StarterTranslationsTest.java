// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Set;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class StarterTranslationsTest {
    @Test void foamTooltipsHaveExactlyFiveBilingualKeysAndMatchingArguments() {
        var expected = Set.of("tooltip.gt6modern.foam_spray.uses", "tooltip.gt6modern.foam_spray.single",
            "tooltip.gt6modern.foam.wet", "tooltip.gt6modern.foam.dry", "tooltip.gt6modern.foam.owned");
        var english = StarterTranslations.catalog(StarterTranslations.EN_US);
        var chinese = StarterTranslations.catalog(StarterTranslations.ZH_CN);
        var placeholders = Pattern.compile("%(?:[0-9]+\\$)?s");
        for (var catalog : java.util.List.of(english, chinese)) {
            assertEquals(expected, catalog.keySet().stream().filter(key -> key.startsWith("tooltip.gt6modern.foam"))
                .collect(java.util.stream.Collectors.toSet()));
            for (String key : expected) {
                assertFalse(catalog.get(key).isBlank());
                assertEquals(key.endsWith(".uses") ? 1 : 0, placeholders.matcher(catalog.get(key)).results().count(), key);
            }
        }
        assertEquals("Remaining uses: 255", String.format(java.util.Locale.ROOT,
            english.get("tooltip.gt6modern.foam_spray.uses"), 255));
        assertEquals("剩余使用次数：255", String.format(java.util.Locale.ROOT,
            chinese.get("tooltip.gt6modern.foam_spray.uses"), 255));
        assertNotEquals(english.get("tooltip.gt6modern.foam.wet"), chinese.get("tooltip.gt6modern.foam.wet"));
        assertNotEquals(english.get("tooltip.gt6modern.foam.dry"), chinese.get("tooltip.gt6modern.foam.dry"));
    }
}
