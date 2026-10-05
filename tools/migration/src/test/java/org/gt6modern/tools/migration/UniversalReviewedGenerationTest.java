// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class UniversalReviewedGenerationTest {
    @TempDir Path root;

    @Test
    void reviewedActualItemSourceProducesUnifiedCatalogAndProvenanceManifest() throws Exception {
        LegacyReferenceAvailability.assumePresent();
        Path source = Path.of(System.getProperty("gt6modern.repoRoot"));
        for (String relative : List.of("migration/generated/legacy-inventory.json",
            "neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json",
            "neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json",
            "neoforge/src/test/resources/assets/gt6modern/lang/en_ud.json",
            "localization/mappings/legacy_gt6_keys.json",
            "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Potions.java")) {
            Path target = root.resolve(relative);
            Files.createDirectories(target.getParent());
            Files.copy(source.resolve(relative), target);
        }
        Path reviewed = root.resolve("migration/reviewed/batch-018-universal.json");
        Files.createDirectories(reviewed.getParent());
        Files.writeString(reviewed, """
            {"schemaVersion":2,"batchId":"batch-018-universal","kind":"universal-recipes",
             "domain":"F05 nether wart",
             "legacyCommit":"3703e40308c8c030763fd6297dea8b210d2a77b1","reviewStatus":"APPROVED_FOR_GENERATION",
             "universalRecipes":[{"sourceEntryKey":"recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-35-c16-addrecipe1-494a1f6234da0769",
               "modernId":"gt6modern:distillery/awkward","recipeMap":"gt6modern:distillery",
               "itemInputs":[{"selector":{"kind":"item","id":"minecraft:nether_wart","components":{}},"count":1}],
               "outputs":[],"outputChances":[],
               "fluidInputs":[{"fluid":"gt6modern:distilled_water","amountMb":750}],
               "fluidOutputs":[{"fluid":"gt6modern:potion_awkward","amountMb":750}],
               "durationTicks":48,"energyType":"gt6modern:heat","energyUnitsPerTick":16,
               "legacyProvenance":{"legacyFile":"legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Potions.java",
                 "legacyLines":"35,36","legacySymbol":"RM.Distillery.addRecipe1",
                 "legacyCommit":"3703e40308c8c030763fd6297dea8b210d2a77b1"}}]}
            """);
        var generated = ReviewedContentGenerator.generate(root, reviewed);
        var manifest = JsonParser.parseString(generated.files().get(
            "migration/generated/reviewed-content-manifest.json")).getAsJsonObject();
        assertEquals(1, manifest.get("universalRecipeCount").getAsInt());
        assertEquals(generated.files(), ReviewedContentGenerator.generate(root, reviewed).files());
        String javaPath = "core/src/main/java/org/gt6modern/core/recipe/generated/GeneratedReviewedUniversalRecipes.java";
        Path emitted = root.resolve(javaPath);
        Files.createDirectories(emitted.getParent());
        Files.writeString(emitted, generated.files().get(javaPath));
        Path classes = root.resolve("compiled-universal");
        Files.createDirectories(classes);
        String coreClasses = Path.of(org.gt6modern.core.recipe.UniversalProcessingRecipe.class
            .getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
        assertEquals(0, javax.tools.ToolProvider.getSystemJavaCompiler().run(null, null, null,
            "-classpath", coreClasses, "-d", classes.toString(), emitted.toString()));
        String valid = Files.readString(reviewed);
        // Merged provenance semantics (main-side F05): comma groups are independent
        // selected ranges; only malformed and out-of-range lists are rejected.
        for (String invalidLines : List.of("35,,36", "35,999999")) {
            Files.writeString(reviewed, valid.replace(
                "\"legacyLines\":\"35,36\"", "\"legacyLines\":\"" + invalidLines + "\""));
            assertThrows(IllegalArgumentException.class, () -> ReviewedContentGenerator.generate(root, reviewed),
                "Malformed, out-of-range, or unselected gap lines must not join source provenance: " + invalidLines);
        }
        Files.writeString(reviewed, valid.replace(
            "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-35-c16-addrecipe1-494a1f6234da0769",
            "potion-nether-wart-source"));
        assertThrows(IllegalArgumentException.class, () -> ReviewedContentGenerator.generate(root, reviewed),
            "A nonempty invented source key must not bypass the real source/inventory join");
    }
}
