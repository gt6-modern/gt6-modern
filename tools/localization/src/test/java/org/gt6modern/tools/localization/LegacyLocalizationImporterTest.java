// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.tools.localization;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LegacyLocalizationImporterTest {
    @Test
    void emitsModernJsonAndExhaustivelyClassifiesEveryInputEntry() throws Exception {
        List<LegacyLangEntry> entries;
        try (InputStreamReader reader = new InputStreamReader(
                getClass().getResourceAsStream("/representative-GregTech.lang"),
                StandardCharsets.UTF_8
        )) {
            entries = new LegacyLangParser().parse(reader);
        }

        LegacyKeyMapping mapping = new LegacyKeyMapping(
            new JsonObject(),
            new JsonObject(),
            Map.of(
                "oredict.dustCopper", List.of("item.gt6modern.copper_dust"),
                "oredict.ingotTin", List.of("item.gt6modern.tin_ingot"),
                "legacy.duplicate", List.of("message.gt6modern.duplicate"),
                "legacy.ambiguous", List.of("message.gt6modern.ambiguous"),
                "gt.lang.quoted", List.of("message.gt6modern.quoted")
            ),
            Set.of("legacy.obsolete")
        );
        Map<String, String> canonical = Map.of(
            "item.gt6modern.copper_dust", "Copper Dust",
            "item.gt6modern.tin_ingot", "Tin Ingot",
            "message.gt6modern.duplicate", "Duplicate",
            "message.gt6modern.ambiguous", "Ambiguous",
            "message.gt6modern.quoted", "Quoted",
            "message.gt6modern.missing", "Missing"
        );

        LegacyLocalizationImporter.MigrationResult first =
            LegacyLocalizationImporter.migrate(entries, mapping, canonical);
        LegacyLocalizationImporter.MigrationResult second =
            LegacyLocalizationImporter.migrate(entries, mapping, canonical);

        assertEquals(first.catalog(), second.catalog());
        assertEquals(first.report(), second.report());
        assertEquals(4, first.catalog().size());
        assertEquals("测试铜粉", first.catalog().get("item.gt6modern.copper_dust").getAsString());
        assertEquals(
            entries.size(),
            first.report().getAsJsonArray("input_entries").size(),
            "every parsed property must appear in the report"
        );
        assertEquals(2, first.report().getAsJsonArray("duplicates").size());
        assertEquals(1, first.report().getAsJsonArray("ambiguous_keys").size());
        assertEquals(1, first.report().getAsJsonArray("obsolete_keys").size());
        assertEquals(
            1,
            first.report().getAsJsonArray("legacy_translations_without_modern_target").size()
        );
        assertTrue(
            first.report().getAsJsonArray("modern_keys_lacking_translation").asList()
                .stream()
                .anyMatch(value -> value.getAsString().equals("message.gt6modern.missing"))
        );
    }
}
