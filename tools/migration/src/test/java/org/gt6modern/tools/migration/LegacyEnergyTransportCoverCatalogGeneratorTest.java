// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import org.junit.jupiter.api.BeforeAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.Test;

class LegacyEnergyTransportCoverCatalogGeneratorTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    @Test
    void completeCatalogIsDeterministicAndHasExactExpandedCounts() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        var first = LegacyEnergyTransportCoverCatalogGenerator.generate(root);
        var second = LegacyEnergyTransportCoverCatalogGenerator.generate(root);
        assertEquals(first.files(), second.files());

        JsonObject summary = JsonParser.parseString(first.files().get(
            "migration/generated/energy-transport-cover-catalog-summary.json"
        )).getAsJsonObject();
        assertEquals(4, summary.get("energyFamilyCount").getAsInt());
        assertEquals(1_096, summary.get("transportDefinitionCount").getAsInt());
        assertEquals(83, summary.get("attachmentDefinitionCount").getAsInt());
        assertEquals(77, summary.get("itemBackedAttachmentCount").getAsInt());
        assertEquals(480, summary.getAsJsonObject("transportKinds")
            .get("ELECTRIC_WIRE").getAsInt());
        assertEquals(280, summary.getAsJsonObject("transportKinds")
            .get("FLUID_PIPE").getAsInt());
        JsonObject catalog = JsonParser.parseString(first.files().get(
            "migration/generated/energy-transport-cover-catalog.json"
        )).getAsJsonObject();
        catalog.getAsJsonArray("transportDefinitions").forEach(element -> {
            JsonObject definition = element.getAsJsonObject();
            List<String> flags = new ArrayList<>();
            definition.getAsJsonArray("flags").forEach(flag -> flags.add(flag.getAsString()));
            assertEquals(flags.stream().sorted(Comparator.naturalOrder()).toList(), flags);
            if (definition.get("kind").getAsString().equals("FLUID_PIPE")) {
                assertTrue(
                    definition.get("maximumTemperature").getAsLong() > 0,
                    () -> definition.get("id").getAsString() + " has no temperature limit"
                );
            }
        });
        assertTrue(first.files().get(
            "core/src/main/resources/org/gt6modern/core/attachment/generated/attachment-catalog.tsv"
        ).startsWith("schemaVersion\t1\n"));
    }
}
