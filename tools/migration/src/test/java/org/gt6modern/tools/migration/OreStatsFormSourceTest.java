// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** OP133 and OreDictPrefix174-179, not a registry-name substitute for source availability. */
class OreStatsFormSourceTest {
    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }

    @Test void setOreStatsInheritsOrePredicateTagsAndSignedAmountInsteadOfItsWeight() throws IOException {
        var catalog = catalog();
        var raw = catalog.getAsJsonArray("forms").asList().stream().map(element -> element.getAsJsonObject())
            .filter(form -> form.get("modernPath").getAsString().equals("ore_raw")).findFirst().orElseThrow();
        assertEquals("ORES", raw.get("condition").getAsString(), "setOreStats installs the source ORES predicate");
        assertEquals("-1", raw.get("amountExpression").getAsString(), "setOreStats argument 2U is weight, while source mAmount remains -1");
        var tags = raw.getAsJsonArray("tags").asList().stream().map(element -> element.getAsString()).collect(Collectors.toSet());
        assertTrue(tags.containsAll(Set.of("MATERIAL_BASED", "UNIFICATABLE", "ORE", "TOOLTIP_ENCHANTS", "STANDARD_ORE")));
    }

    @Test void inheritedOrePredicateDoesNotAuthorizeBulkHostPrefixRegistration() throws IOException {
        var catalog = catalog();
        assertFalse(supports(catalog, "iron", "ore_raw"), "setOreStats metadata is not a registry approval for iron ore_raw");
        assertFalse(supports(catalog, "hematite", "ore_raw"), "setOreStats metadata is not a registry approval for hematite ore_raw");
        assertFalse(supports(catalog, "paper", "ore_raw"), "setOreStats is ORES, not permission for every material");
        assertFalse(supports(catalog, "iron", "block_raw"), "an oreRaw condition cannot indirectly approve its storage block");
        assertFalse(supports(catalog, "iron", "crate_gt_raw"), "an oreRaw condition cannot indirectly approve its partial crate");
        assertFalse(supports(catalog, "iron", "crate_gt64_raw"), "a chained crate condition retains the same approval boundary");
    }

    @Test void restoredSourceAvailabilityKeepsAllFourteenReviewedWorldgenProvenanceRecords() throws IOException {
        var catalog = catalog();
        var proofs = catalog.getAsJsonArray("reviewedVariantAdditions");
        assertEquals(14, proofs.size());
        for (var element : proofs) {
            var proof = element.getAsJsonObject();
            String id = proof.get("materialId").getAsString();
            assertEquals("ore_raw", proof.get("formPath").getAsString());
            assertTrue(supports(catalog, id.substring("gt6modern:".length()), "ore_raw"), id);
            assertFalse(proof.get("reason").getAsString().isBlank());
        }
    }

    private static boolean supports(JsonObject catalog, String material, String form) {
        return catalog.getAsJsonArray("materialFormVariants").asList().stream().map(element -> element.getAsJsonObject())
            .filter(row -> row.get("materialId").getAsString().equals("gt6modern:" + material))
            .anyMatch(row -> row.getAsJsonArray("formPaths").asList().stream()
                .anyMatch(candidate -> candidate.getAsString().equals(form)));
    }
    private static JsonObject catalog() throws IOException {
        return JsonParser.parseString(LegacyFormContentCatalogGenerator.generate(Path.of(System.getProperty("gt6modern.repoRoot")))
            .files().get("migration/generated/form-item-block-catalog.json")).getAsJsonObject();
    }
}
