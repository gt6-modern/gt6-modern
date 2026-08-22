// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ReviewedContentGeneratorTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void approvedBatchGenerationIsDeterministicAndComplete() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        Path batch = root.resolve("migration/reviewed");

        var first = ReviewedContentGenerator.generate(root, batch);
        var second = ReviewedContentGenerator.generate(root, batch);

        assertEquals(first.files(), second.files());
        JsonObject manifest = JsonParser.parseString(
            first.files().get("migration/generated/reviewed-content-manifest.json")
        ).getAsJsonObject();
        assertEquals(20, manifest.get("materialCount").getAsInt());
        assertEquals(2, manifest.get("batchCount").getAsInt());
        assertEquals("batch-001-metals", manifest.getAsJsonArray("batchIds").get(0).getAsString());
        assertEquals(
            "batch-002-ore-processing",
            manifest.getAsJsonArray("batchIds").get(1).getAsString()
        );
        assertEquals(1, manifest.getAsJsonArray("recipeBatchIds").size());
        assertEquals(
            "batch-002-ore-processing",
            manifest.getAsJsonArray("recipeBatchIds").get(0).getAsString()
        );
        assertEquals(100, manifest.get("formVariantCount").getAsInt());
        assertEquals(4, manifest.get("recipeCount").getAsInt());
        assertEquals(100, manifest.get("translationKeyCount").getAsInt());
        JsonObject translationDiff = JsonParser.parseString(
            first.files().get("migration/generated/bulk-translation-diff.json")
        ).getAsJsonObject();
        assertTrue(translationDiff.getAsJsonArray("missingEnUs").isEmpty());
        assertTrue(translationDiff.getAsJsonArray("missingZhCn").isEmpty());
        assertTrue(translationDiff.getAsJsonArray("staleEnUs").isEmpty());
        assertTrue(translationDiff.getAsJsonArray("staleZhCn").isEmpty());
        assertEquals(100, translationDiff.get("preservedExistingZhCount").getAsInt());
        assertEquals(0, translationDiff.get("collisionCount").getAsInt());
        assertTrue(first.files().get(
            "core/src/main/java/org/gt6modern/core/material/generated/GeneratedBulkMaterials.java"
        ).contains("MaterialId.gt6Modern(\"tungsten\")"));
    }

    @Test
    void trackedOutputVerificationRejectsDrift() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        Path batch = root.resolve("migration/reviewed");
        var generated = ReviewedContentGenerator.generate(root, batch);

        generated.writeTo(temporaryDirectory);
        generated.verifyAgainst(temporaryDirectory);
        Path report = temporaryDirectory.resolve(
            "migration/generated/bulk-content-catalog.json"
        );
        Files.writeString(report, "{}\n", StandardCharsets.UTF_8);

        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> generated.verifyAgainst(temporaryDirectory)
        );
        assertTrue(exception.getMessage().contains("Stale reviewed generated file"));
    }

    @Test
    void laterReviewedBatchesAccumulateWithoutReplacingTheFirst() throws IOException {
        Path sourceRoot = Path.of(System.getProperty("gt6modern.repoRoot"));
        Path root = temporaryDirectory.resolve("multi-batch-repository");
        copyRequiredInput(
            sourceRoot,
            root,
            "migration/generated/legacy-inventory.json"
        );
        copyRequiredInput(
            sourceRoot,
            root,
            "neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json"
        );
        copyRequiredInput(
            sourceRoot,
            root,
            "neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json"
        );
        copyRequiredInput(
            sourceRoot,
            root,
            "neoforge/src/test/resources/assets/gt6modern/lang/en_ud.json"
        );
        copyRequiredInput(
            sourceRoot,
            root,
            "localization/mappings/legacy_gt6_keys.json"
        );

        Path reviewed = root.resolve("migration/reviewed");
        Files.createDirectories(reviewed);
        Path firstSource = sourceRoot.resolve("migration/reviewed/batch-001-metals.json");
        Files.copy(firstSource, reviewed.resolve("batch-001-metals.json"));

        JsonObject second = JsonParser.parseString(
            Files.readString(firstSource, StandardCharsets.UTF_8)
        ).getAsJsonObject();
        second.addProperty("batchId", "batch-002-test-metals");
        second.add("recipes", new JsonArray());
        JsonObject inventory = JsonParser.parseString(Files.readString(
            root.resolve("migration/generated/legacy-inventory.json"),
            StandardCharsets.UTF_8
        )).getAsJsonObject();
        var usedSources = new java.util.HashSet<String>();
        second.getAsJsonArray("materials").forEach(element ->
            usedSources.add(element.getAsJsonObject().get("sourceEntryKey").getAsString())
        );
        var replacementSources = inventory.getAsJsonObject("categories")
            .getAsJsonArray("materials").asList().stream()
            .map(element -> element.getAsJsonObject().get("entryKey").getAsString())
            .filter(key -> !usedSources.contains(key))
            .limit(20)
            .toList();
        assertEquals(20, replacementSources.size());
        for (int index = 0; index < second.getAsJsonArray("materials").size(); index++) {
            JsonObject material = second.getAsJsonArray("materials").get(index).getAsJsonObject();
            String originalId = material.get("modernId").getAsString();
            material.addProperty("sourceEntryKey", replacementSources.get(index));
            material.addProperty("modernId", "test_" + originalId);
            material.addProperty("legacyTranslationStem", "Test" + index);
            material.addProperty("enUs", "Test " + index);
            material.addProperty("zhCn", "测试" + index);
            material.addProperty("symbol", "Q" + (char) ('a' + index));
        }
        Files.writeString(
            reviewed.resolve("batch-002-test-metals.json"),
            new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(second) + "\n",
            StandardCharsets.UTF_8
        );

        var generated = ReviewedContentGenerator.generate(root, reviewed);
        JsonObject manifest = JsonParser.parseString(
            generated.files().get("migration/generated/reviewed-content-manifest.json")
        ).getAsJsonObject();
        assertEquals(2, manifest.get("batchCount").getAsInt());
        assertEquals(40, manifest.get("materialCount").getAsInt());
        assertEquals(200, manifest.get("formVariantCount").getAsInt());
        assertTrue(generated.files().get(
            "core/src/main/java/org/gt6modern/core/material/generated/GeneratedBulkMaterials.java"
        ).contains("MaterialId.gt6Modern(\"test_tungsten\")"));
    }

    @Test
    void processingRecipeBatchCarriesLockedRecipesAndProvenance() throws IOException {
        Path sourceRoot = Path.of(System.getProperty("gt6modern.repoRoot"));
        Path root = temporaryDirectory.resolve("processing-batch-repository");
        copyRequiredInput(
            sourceRoot,
            root,
            "migration/generated/legacy-inventory.json"
        );
        copyRequiredInput(
            sourceRoot,
            root,
            "neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json"
        );
        copyRequiredInput(
            sourceRoot,
            root,
            "neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json"
        );
        copyRequiredInput(
            sourceRoot,
            root,
            "neoforge/src/test/resources/assets/gt6modern/lang/en_ud.json"
        );
        copyRequiredInput(
            sourceRoot,
            root,
            "localization/mappings/legacy_gt6_keys.json"
        );
        copyRequiredInput(
            sourceRoot,
            root,
            "migration/reviewed/batch-001-metals.json"
        );

        Path reviewed = root.resolve("migration/reviewed");
        Files.createDirectories(reviewed);
        Files.copy(
            sourceRoot.resolve("migration/reviewed/batch-002-ore-processing.json"),
            reviewed.resolve("batch-002-ore-processing.json")
        );

        var first = ReviewedContentGenerator.generate(root, reviewed);
        var second = ReviewedContentGenerator.generate(root, reviewed);
        assertEquals(first.files(), second.files());
        JsonObject manifest = JsonParser.parseString(
            first.files().get("migration/generated/reviewed-content-manifest.json")
        ).getAsJsonObject();
        assertEquals(2, manifest.get("batchCount").getAsInt());
        assertEquals(4, manifest.get("recipeCount").getAsInt());
        assertEquals(
            "batch-002-ore-processing",
            manifest.getAsJsonArray("recipeBatchIds").get(0).getAsString()
        );
        assertTrue(first.files().get(
            "core/src/main/java/org/gt6modern/core/recipe/generated/GeneratedReviewedProcessingRecipes.java"
        ).contains("RecipeId.gt6Modern(\"crusher/copper_ore\")"));

        // A processing-recipe entry without legacy provenance is rejected, never guessed.
        JsonObject batch = JsonParser.parseString(Files.readString(
            reviewed.resolve("batch-002-ore-processing.json"), StandardCharsets.UTF_8
        )).getAsJsonObject();
        batch.getAsJsonArray("recipes").get(0).getAsJsonObject().remove("legacyProvenance");
        batch.addProperty("batchId", "batch-003-broken");
        Files.writeString(
            reviewed.resolve("batch-003-broken.json"),
            new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(batch) + "\n",
            StandardCharsets.UTF_8
        );
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> ReviewedContentGenerator.generate(root, reviewed)
        );
        assertTrue(exception.getMessage().contains("legacy provenance"));
    }

    private static void copyRequiredInput(Path sourceRoot, Path targetRoot, String relative)
            throws IOException {
        Path target = targetRoot.resolve(relative);
        Files.createDirectories(target.getParent());
        Files.copy(sourceRoot.resolve(relative), target);
    }
}
