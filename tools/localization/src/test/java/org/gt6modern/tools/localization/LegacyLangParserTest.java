// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.localization;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.StringReader;
import java.util.List;
import org.junit.jupiter.api.Test;

class LegacyLangParserTest {
    @Test
    void parsesForgeConfigurationStringPropertiesAndNormalizesNameSuffix()
            throws IOException {
        String input = """
            # Configuration file
            enablelangfile {
                B:UseThisFileAsLanguageFile=true
            }
            languagefile {
                S:oredict.dustCopper.name=铜粉
                S:"key with spaces.name"="值=仍被保留"
            }
            """;

        List<LegacyLangEntry> entries = new LegacyLangParser().parse(new StringReader(input));

        assertEquals(2, entries.size());
        assertEquals("oredict.dustCopper", entries.get(0).normalizedKey());
        assertEquals("key with spaces", entries.get(1).normalizedKey());
        assertEquals("值=仍被保留", entries.get(1).value());
    }

    @Test
    void rejectsUnknownNonStructuralSyntaxInsteadOfDroppingIt() {
        String input = "languagefile {\n    unexpected data\n}\n";

        assertThrows(
            IllegalArgumentException.class,
            () -> new LegacyLangParser().parse(new StringReader(input))
        );
    }
}
