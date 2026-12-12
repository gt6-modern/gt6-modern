// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;

class ReviewedContentGeneratorTest {
    @TempDir(cleanup = CleanupMode.NEVER)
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
        assertEquals("batch-001-metals", manifest.getAsJsonArray("batchIds").get(0).getAsString());
        assertEquals(
            "batch-002-ore-processing",
            manifest.getAsJsonArray("batchIds").get(1).getAsString()
        );
        assertEquals(
            "batch-003-chem-fluids",
            manifest.getAsJsonArray("batchIds").get(2).getAsString()
        );
        assertEquals(1, manifest.getAsJsonArray("recipeBatchIds").size());
        assertEquals(
            "batch-002-ore-processing",
            manifest.getAsJsonArray("recipeBatchIds").get(0).getAsString()
        );
        assertEquals(7, manifest.getAsJsonArray("fluidRecipeBatchIds").size());
        var universalRecipeBatchIds = manifest.getAsJsonArray("batchIds");
        assertTrue(universalRecipeBatchIds.asList().stream()
            .map(JsonElement::getAsString).toList().contains("batch-022-b01-bedrock-wall"));
        int expectedUniversalRecipeCount = 0;
        Path reviewedDir = root.resolve("migration/reviewed");
        try (var paths = Files.list(reviewedDir)) {
            for (Path batchFile : paths.filter(path -> path.toString().endsWith(".json")).toList()) {
                JsonObject reviewedBatch = JsonParser.parseString(
                    Files.readString(batchFile, StandardCharsets.UTF_8)
                ).getAsJsonObject();
                if (reviewedBatch.has("universalRecipes")) {
                    expectedUniversalRecipeCount +=
                        reviewedBatch.getAsJsonArray("universalRecipes").size();
                }
            }
        }
        assertEquals(manifest.get("universalRecipeCount").getAsInt(),
            expectedUniversalRecipeCount);
        JsonObject b01WallBatch = JsonParser.parseString(Files.readString(
            reviewedDir.resolve("batch-022-b01-bedrock-wall.json"), StandardCharsets.UTF_8
        )).getAsJsonObject();
        assertEquals(1, b01WallBatch.getAsJsonArray("universalRecipes").size());
        assertEquals(
            "batch-003-chem-fluids",
            manifest.getAsJsonArray("fluidRecipeBatchIds").get(0).getAsString()
        );
        assertEquals(
            "batch-006-potions-fluids",
            manifest.getAsJsonArray("fluidRecipeBatchIds").get(1).getAsString()
        );
        assertEquals(
            "batch-007-food-fluids",
            manifest.getAsJsonArray("fluidRecipeBatchIds").get(2).getAsString()
        );
        assertEquals(100, manifest.get("formVariantCount").getAsInt());
        assertEquals(4, manifest.get("recipeCount").getAsInt());
        assertEquals(259, manifest.get("fluidRecipeCount").getAsInt());
        // T127F batch D2 (D082): the twelve generalized Autoclave recipes of batch-004;
        // T127G (D087): the fifteen generalized CokeOven recipes of batch-005;
        // P12-F03: the sixteen generalized Mixer hydration recipes of batch-010;
        // P12-F03 batch-012: the twelve Mixer alkali-hydration recipes;
        // P12-F03 batch-013: the sixteen Mixer Si/Mn hydration + Ca/Mg
        // carbonation recipes;
        // P12-F06 batch-021: the reviewed fuel-entries batch.
        assertEquals(26, manifest.get("batchCount").getAsInt());
        assertEquals(83, manifest.get("generalizedRecipeCount").getAsInt());
        assertEquals(120, manifest.get("fuelEntryCount").getAsInt());
        assertEquals(1, manifest.getAsJsonArray("fuelEntryBatchIds").size());
        assertEquals(
            "batch-021-fuels",
            manifest.getAsJsonArray("fuelEntryBatchIds").get(0).getAsString()
        );
        assertEquals(83, manifest.get("generalizedRecipeCount").getAsInt());
        assertEquals(6, manifest.getAsJsonArray("generalizedRecipeBatchIds").size());
        assertEquals(
            "batch-004-autoclave-bauxite",
            manifest.getAsJsonArray("generalizedRecipeBatchIds").get(0).getAsString()
        );
        assertEquals(
            "batch-005-coke-oven",
            manifest.getAsJsonArray("generalizedRecipeBatchIds").get(1).getAsString()
        );
        assertEquals(
            "batch-010-mixer-hydration",
            manifest.getAsJsonArray("generalizedRecipeBatchIds").get(2).getAsString()
        );
        assertEquals(
            "batch-012-alkali-hydration",
            manifest.getAsJsonArray("generalizedRecipeBatchIds").get(3).getAsString()
        );
        assertEquals(
            "batch-013-si-mn-hydration-ca-mg-carbonation",
            manifest.getAsJsonArray("generalizedRecipeBatchIds").get(4).getAsString()
        );
        assertEquals(
            "batch-004-autoclave-bauxite",
            manifest.getAsJsonArray("batchIds").get(3).getAsString()
        );
        assertEquals(
            "batch-005-coke-oven",
            manifest.getAsJsonArray("batchIds").get(4).getAsString()
        );
        assertEquals(
            "batch-006-potions-fluids",
            manifest.getAsJsonArray("batchIds").get(5).getAsString()
        );
        assertEquals(
            "batch-007-food-fluids",
            manifest.getAsJsonArray("batchIds").get(6).getAsString()
        );
        assertEquals(
            "batch-008-electrolyzer-water",
            manifest.getAsJsonArray("batchIds").get(7).getAsString()
        );
        assertEquals(
            "batch-009-sluice-juice-processing",
            manifest.getAsJsonArray("batchIds").get(8).getAsString()
        );
        assertEquals(
            "batch-010-mixer-hydration",
            manifest.getAsJsonArray("batchIds").get(9).getAsString()
        );
        assertEquals(
            "batch-011-distillery-distilled-water",
            manifest.getAsJsonArray("batchIds").get(10).getAsString()
        );
        assertEquals(
            "batch-012-alkali-hydration",
            manifest.getAsJsonArray("batchIds").get(11).getAsString()
        );
        assertEquals(
            "batch-013-si-mn-hydration-ca-mg-carbonation",
            manifest.getAsJsonArray("batchIds").get(12).getAsString()
        );
        assertEquals(
            "batch-014-handler-rules",
            manifest.getAsJsonArray("batchIds").get(13).getAsString()
        );
        assertEquals(45, manifest.get("handlerRuleCount").getAsInt());
        assertEquals(1, manifest.getAsJsonArray("handlerRuleBatchIds").size());
        assertEquals("batch-014-handler-rules",
            manifest.getAsJsonArray("handlerRuleBatchIds").get(0).getAsString());
        assertEquals(List.of("gt6modern:handler_material_conversion"),
            manifest.getAsJsonArray("runtimeRecipeCarriers").asList().stream()
                .map(element -> element.getAsString()).toList());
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
            "core/src/main/java/org/gt6modern/core/material/GeneratedBulkMaterials.java"
        ).contains("MaterialId.gt6Modern(\"tungsten\")"));
        // T127G tasks 4 and 6 (D089/D092): reviewed extraTags grant ORE_FORMS to
        // the nine vein/small-ore bulk metals (silver/lead/neodymium/palladium/
        // iridium/molybdenum/nickel plus bismuth/zinc) without widening the
        // required metal triple; W-END (D122) adds platinum for the End
        // small-ore primary family.
        String bulkJava = first.files().get(
            "core/src/main/java/org/gt6modern/core/material/GeneratedBulkMaterials.java"
        );
        assertTrue(bulkJava.contains("MaterialTags.ORE_FORMS"));
        assertTrue(bulkJava.contains("MaterialId.gt6Modern(\"silver\"),"));
        assertEquals(10, bulkJava.split("MaterialTags.ORE_FORMS", -1).length - 1);
        // T127G (D087) batch-005 CokeOven lock: the map whitelist admits coke_oven, the
        // empty fluid-input side serializes as List.of(), and Oil resolves by legacy name.
        String generalizedJava = first.files().get(
            "core/src/main/java/org/gt6modern/core/recipe/generated/"
                + "GeneratedReviewedGeneralizedRecipes.java"
        );
        assertTrue(generalizedJava.contains("StarterRecipeMaps.COKE_OVEN"));
        assertTrue(generalizedJava.contains("RecipeId.gt6Modern(\"coke_oven/coal_nugget\")"));
        assertTrue(generalizedJava.contains(
            "new FluidVolume(FluidId.parse(\"gt6modern:creosote\"), 500)"));
        assertTrue(generalizedJava.contains(
            "new FluidVolume(FluidId.parse(\"gt6modern:oil\"), 250)"));
        assertTrue(generalizedJava.contains("List.of(),\n"));
        // T128-RCP-SRC-FOOD: the only migrated food row is the item-free L742
        // coffee mix, with verbatim D080 mB amounts and the existing Mixer map.
        String fluidJava = first.files().get(
            "core/src/main/java/org/gt6modern/core/recipe/generated/"
                + "GeneratedReviewedFluidProcessingRecipes.java"
        );
        assertTrue(fluidJava.contains("RecipeId.gt6Modern(\"mixer/coffee_with_milk\")"));
        assertTrue(fluidJava.contains(
            "new FluidVolume(FluidId.parse(\"gt6modern:potion_darkcoffee\"), 125)"));
        assertTrue(fluidJava.contains(
            "new FluidVolume(FluidId.parse(\"gt6modern:milk\"), 125)"));
        assertTrue(fluidJava.contains(
            "new FluidVolume(FluidId.parse(\"gt6modern:potion_coffee\"), 250)"));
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
            "core/src/main/java/org/gt6modern/core/material/GeneratedBulkMaterials.java"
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

    @Test
    void oreProcessingProfilesAreGeneratedDeterministicallyAndValidated() throws IOException {
        Path sourceRoot = Path.of(System.getProperty("gt6modern.repoRoot"));
        Path root = temporaryDirectory.resolve("ore-profile-repository");
        for (String relative : List.of(
            "migration/generated/legacy-inventory.json",
            "neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json",
            "neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json",
            "neoforge/src/test/resources/assets/gt6modern/lang/en_ud.json",
            "localization/mappings/legacy_gt6_keys.json",
            "migration/reviewed/batch-002-ore-processing.json"
        )) {
            copyRequiredInput(sourceRoot, root, relative);
        }

        Path reviewed = root.resolve("migration/reviewed");
        var first = ReviewedContentGenerator.generate(root, reviewed);
        var second = ReviewedContentGenerator.generate(root, reviewed);
        assertEquals(first.files(), second.files());

        String generatedPath = "core/src/main/java/org/gt6modern/core/recipe/ore/generated/"
            + "GeneratedReviewedOreProcessingProfiles.java";
        String source = first.files().get(generatedPath);
        assertNotNull(source);
        String processingSource = first.files().get(
            "core/src/main/java/org/gt6modern/core/recipe/generated/"
                + "GeneratedReviewedProcessingRecipes.java"
        );
        assertNotNull(processingSource);
        assertTrue(processingSource.contains(
            "stack(materials, forms, \"hematite\", \"crushed\", 6)"
        ));
        assertTrue(processingSource.contains(
            "stack(materials, forms, \"cinnabar\", \"gem\", 1)"
        ));
        assertTrue(processingSource.contains("List.of(10000, 500)"));
        assertTrue(processingSource.contains("                1152,"));
        JsonObject manifest = JsonParser.parseString(
            first.files().get("migration/generated/reviewed-content-manifest.json")
        ).getAsJsonObject();
        assertEquals(8, manifest.get("oreProfileCount").getAsInt());

        String profileStart = "new OreProcessingProfile(\n"
            + "                MaterialId.gt6Modern(\"";
        int bauxite = source.indexOf(profileStart + "bauxite\")");
        int copper = source.indexOf(profileStart + "copper\")");
        int gold = source.indexOf(profileStart + "gold\")");
        int ilmenite = source.indexOf(profileStart + "ilmenite\")");
        int iron = source.indexOf(profileStart + "iron\")");
        int oilShale = source.indexOf(profileStart + "oil_shale\")");
        int rutile = source.indexOf(profileStart + "rutile\")");
        int tin = source.indexOf(profileStart + "tin\")");
        assertTrue(bauxite >= 0 && bauxite < copper && copper < gold && gold < ilmenite
            && ilmenite < iron && iron < oilShale && oilShale < rutile && rutile < tin);

        String copperProfile = source.substring(copper, gold);
        assertTrue(copperProfile.indexOf("gt6Modern(\"cobaltite\")")
            < copperProfile.indexOf("gt6Modern(\"gold\")"));
        assertTrue(copperProfile.indexOf("gt6Modern(\"gold\")")
            < copperProfile.indexOf("gt6Modern(\"nickel\")"));
        assertTrue(copperProfile.indexOf("gt6Modern(\"nickel\")")
            < copperProfile.indexOf("gt6Modern(\"malachite\")"));
        assertTrue(copperProfile.indexOf("gt6Modern(\"malachite\")")
            < copperProfile.indexOf("gt6Modern(\"arsenic\")"));
        assertTrue(copperProfile.contains("OreProcessingWash.PERSULFATE"));
        assertTrue(source.substring(gold, ilmenite).contains("OreProcessingWash.MERCURY"));
        assertTrue(source.substring(ilmenite, iron).contains("OreProcessingWash.FIRESTONE"));

        Path batchPath = reviewed.resolve("batch-002-ore-processing.json");
        String original = Files.readString(batchPath, StandardCharsets.UTF_8);

        IllegalArgumentException duplicate = generateInvalidOreProfileBatch(
            root, batchPath, original, batch -> {
                JsonArray profiles = batch.getAsJsonArray("oreProfiles");
                profiles.add(profiles.get(0).deepCopy());
            }
        );
        assertTrue(duplicate.getMessage().contains("Duplicate ore-processing profile material"));

        IllegalArgumentException multiplier = generateInvalidOreProfileBatch(
            root, batchPath, original,
            batch -> batch.getAsJsonArray("oreProfiles").get(0).getAsJsonObject()
                .addProperty("oreMultiplier", -1)
        );
        assertTrue(multiplier.getMessage().contains("positive multipliers"));

        IllegalArgumentException quality = generateInvalidOreProfileBatch(
            root, batchPath, original,
            batch -> batch.getAsJsonArray("oreProfiles").get(0).getAsJsonObject()
                .addProperty("toolQuality", -1)
        );
        assertTrue(quality.getMessage().contains("tool quality"));

        IllegalArgumentException provenance = generateInvalidOreProfileBatch(
            root, batchPath, original,
            batch -> batch.getAsJsonArray("oreProfiles").get(0).getAsJsonObject()
                .remove("legacyProvenance")
        );
        assertTrue(provenance.getMessage().contains("legacy provenance"));

        IllegalArgumentException wash = generateInvalidOreProfileBatch(
            root, batchPath, original, batch -> batch.getAsJsonArray("oreProfiles")
                .get(0).getAsJsonObject().getAsJsonArray("specialWashes").add("UNKNOWN")
        );
        assertTrue(wash.getMessage().contains("Unknown ore-processing wash"));
    }

    @Test
    void fluidRecipeBatchCarriesLockedFluidRecipesAndProvenance() throws IOException {
        Path sourceRoot = Path.of(System.getProperty("gt6modern.repoRoot"));
        Path root = temporaryDirectory.resolve("fluid-batch-repository");
        for (String relative : List.of(
            "migration/generated/legacy-inventory.json",
            "neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json",
            "neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json",
            "neoforge/src/test/resources/assets/gt6modern/lang/en_ud.json",
            "localization/mappings/legacy_gt6_keys.json",
            "migration/reviewed/batch-001-metals.json",
            "migration/reviewed/batch-002-ore-processing.json",
            "migration/reviewed/batch-003-chem-fluids.json"
        )) {
            copyRequiredInput(sourceRoot, root, relative);
        }

        Path reviewed = root.resolve("migration/reviewed");
        var first = ReviewedContentGenerator.generate(root, reviewed);
        var second = ReviewedContentGenerator.generate(root, reviewed);
        assertEquals(first.files(), second.files());
        assertEquals(
            first.files().get(
                "core/src/main/java/org/gt6modern/core/recipe/generated/"
                    + "GeneratedReviewedFluidProcessingRecipes.java"
            ),
            second.files().get(
                "core/src/main/java/org/gt6modern/core/recipe/generated/"
                    + "GeneratedReviewedFluidProcessingRecipes.java"
            )
        );
        String fluidRecipesJava = first.files().get(
            "core/src/main/java/org/gt6modern/core/recipe/generated/"
                + "GeneratedReviewedFluidProcessingRecipes.java"
        );
        assertTrue(fluidRecipesJava.contains("RecipeId.gt6Modern(\"mixer/aqua_regia\")"));
        assertTrue(fluidRecipesJava.contains(
            "new FluidVolume(FluidId.parse(\"gt6modern:nitric_acid\"), 5000)"));
        assertTrue(fluidRecipesJava.contains("StarterRecipeMaps.STEAM_CRACKING"));
        assertTrue(fluidRecipesJava.contains("StarterEnergyTypes.KINETIC_ROTATION, 64"));
        assertTrue(fluidRecipesJava.contains("StarterEnergyTypes.HEAT, 16"));

        // t94/t95 regression lock: every item output declared in a reviewed
        // fluid batch MUST appear in the generated source (the same-shape
        // silent-drop bug found in review round 1).
        assertBatchItemOutputsReachGeneratedSource(reviewed, fluidRecipesJava);

        // A fluid recipe without legacy provenance is rejected, never guessed.
        JsonObject batch = JsonParser.parseString(Files.readString(
            reviewed.resolve("batch-003-chem-fluids.json"), StandardCharsets.UTF_8
        )).getAsJsonObject();
        batch.getAsJsonArray("fluidRecipes").get(0).getAsJsonObject().remove("legacyProvenance");
        batch.addProperty("batchId", "batch-004-broken-fluid");
        Files.writeString(
            reviewed.resolve("batch-004-broken-fluid.json"),
            new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(batch) + "\n",
            StandardCharsets.UTF_8
        );
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> ReviewedContentGenerator.generate(root, reviewed)
        );
        assertTrue(exception.getMessage().contains("legacy provenance"));

        // A non-gt6modern fluid identity is rejected.
        Files.delete(reviewed.resolve("batch-004-broken-fluid.json"));
        JsonObject batch2 = JsonParser.parseString(Files.readString(
            reviewed.resolve("batch-003-chem-fluids.json"), StandardCharsets.UTF_8
        )).getAsJsonObject();
        batch2.getAsJsonArray("fluidRecipes").get(0).getAsJsonObject()
            .getAsJsonArray("fluidInputs").get(0).getAsJsonObject()
            .addProperty("fluid", "minecraft:lava");
        batch2.addProperty("batchId", "batch-005-broken-fluid-id");
        Files.writeString(
            reviewed.resolve("batch-005-broken-fluid-id.json"),
            new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(batch2) + "\n",
            StandardCharsets.UTF_8
        );
        IllegalArgumentException fluidException = assertThrows(
            IllegalArgumentException.class,
            () -> ReviewedContentGenerator.generate(root, reviewed)
        );
        assertTrue(fluidException.getMessage().contains("gt6modern identity"));
    }

    @Test
    void generalizedRecipeBatchCarriesLockedChanceAndFluidSemantics() throws IOException {
        Path sourceRoot = Path.of(System.getProperty("gt6modern.repoRoot"));
        Path root = temporaryDirectory.resolve("generalized-batch-repository");
        for (String relative : List.of(
            "migration/generated/legacy-inventory.json",
            "neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json",
            "neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json",
            "neoforge/src/test/resources/assets/gt6modern/lang/en_ud.json",
            "localization/mappings/legacy_gt6_keys.json",
            "migration/reviewed/batch-004-autoclave-bauxite.json"
        )) {
            copyRequiredInput(sourceRoot, root, relative);
        }

        Path reviewed = root.resolve("migration/reviewed");
        var first = ReviewedContentGenerator.generate(root, reviewed);
        var second = ReviewedContentGenerator.generate(root, reviewed);
        assertEquals(first.files(), second.files());
        String java = first.files().get(
            "core/src/main/java/org/gt6modern/core/recipe/generated/"
                + "GeneratedReviewedGeneralizedRecipes.java"
        );
        assertTrue(java.contains("RecipeId.gt6Modern(\"autoclave/bauxite_koh_dust\")"));
        assertTrue(java.contains("List.of(10000, 5000, 5000)"));
        assertTrue(java.contains(
            "new FluidVolume(FluidId.parse(\"gt6modern:steam\"), 48000)"));
        assertTrue(java.contains(
            "new FluidVolume(FluidId.parse(\"gt6modern:distilled_water\"), 1050)"));
        assertTrue(java.contains("StarterEnergyTypes.ELECTRICITY, 0"));

        // Chance out of basis-point range is rejected.
        JsonObject batch = JsonParser.parseString(Files.readString(
            reviewed.resolve("batch-004-autoclave-bauxite.json"), StandardCharsets.UTF_8)
        ).getAsJsonObject();
        batch.getAsJsonArray("generalizedRecipes").get(0).getAsJsonObject()
            .getAsJsonArray("outputChances").set(1, new com.google.gson.JsonPrimitive(10001));
        batch.addProperty("batchId", "batch-005-broken-chance");
        Files.writeString(
            reviewed.resolve("batch-005-broken-chance.json"),
            new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(batch) + "\n",
            StandardCharsets.UTF_8
        );
        IllegalArgumentException chanceException = assertThrows(
            IllegalArgumentException.class,
            () -> ReviewedContentGenerator.generate(root, reviewed)
        );
        assertTrue(chanceException.getMessage().contains("basis-point"));

        // Missing provenance is rejected, never guessed.
        Files.delete(reviewed.resolve("batch-005-broken-chance.json"));
        JsonObject batch2 = JsonParser.parseString(Files.readString(
            reviewed.resolve("batch-004-autoclave-bauxite.json"), StandardCharsets.UTF_8)
        ).getAsJsonObject();
        batch2.getAsJsonArray("generalizedRecipes").get(0).getAsJsonObject()
            .remove("legacyProvenance");
        batch2.addProperty("batchId", "batch-006-broken-provenance");
        Files.writeString(
            reviewed.resolve("batch-006-broken-provenance.json"),
            new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(batch2) + "\n",
            StandardCharsets.UTF_8
        );
        IllegalArgumentException provenanceException = assertThrows(
            IllegalArgumentException.class,
            () -> ReviewedContentGenerator.generate(root, reviewed)
        );
        assertTrue(provenanceException.getMessage().contains("legacy provenance"));

        // Extra tags outside the reviewed capability whitelist are rejected (D089);
        // MOLTEN is a legal core tag but not a legal extraTag.
        Files.delete(reviewed.resolve("batch-006-broken-provenance.json"));
        Path extraTagsRoot = temporaryDirectory.resolve("extra-tags-repository");
        copyRequiredInput(
            sourceRoot, extraTagsRoot, "migration/generated/legacy-inventory.json"
        );
        copyRequiredInput(
            sourceRoot, extraTagsRoot,
            "neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json"
        );
        copyRequiredInput(
            sourceRoot, extraTagsRoot,
            "neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json"
        );
        copyRequiredInput(
            sourceRoot, extraTagsRoot,
            "neoforge/src/test/resources/assets/gt6modern/lang/en_ud.json"
        );
        copyRequiredInput(
            sourceRoot, extraTagsRoot, "localization/mappings/legacy_gt6_keys.json"
        );
        Path extraTagsReviewed = extraTagsRoot.resolve("migration/reviewed");
        Files.createDirectories(extraTagsReviewed);
        JsonObject batch3 = JsonParser.parseString(Files.readString(
            sourceRoot.resolve("migration/reviewed/batch-001-metals.json"),
            StandardCharsets.UTF_8
        )).getAsJsonObject();
        JsonArray moltenExtra = new JsonArray();
        moltenExtra.add("MOLTEN");
        batch3.getAsJsonArray("materials").get(0).getAsJsonObject()
            .add("extraTags", moltenExtra);
        Files.writeString(
            extraTagsReviewed.resolve("batch-001-metals.json"),
            new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(batch3) + "\n",
            StandardCharsets.UTF_8
        );
        IllegalArgumentException extraTagsException = assertThrows(
            IllegalArgumentException.class,
            () -> ReviewedContentGenerator.generate(extraTagsRoot, extraTagsReviewed)
        );
        assertTrue(extraTagsException.getMessage().contains("Invalid extra tags"));

        // Extra tags overlapping the required metal triple are rejected on the
        // disjoint branch (D089 fix review): "METAL" is both an allowed core
        // tag and a required one, so it must never be duplicated via extraTags.
        JsonObject batch4 = JsonParser.parseString(Files.readString(
            sourceRoot.resolve("migration/reviewed/batch-001-metals.json"),
            StandardCharsets.UTF_8
        )).getAsJsonObject();
        JsonArray metalExtra = new JsonArray();
        metalExtra.add("METAL");
        batch4.getAsJsonArray("materials").get(0).getAsJsonObject()
            .add("extraTags", metalExtra);
        Files.writeString(
            extraTagsReviewed.resolve("batch-001-metals.json"),
            new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(batch4) + "\n",
            StandardCharsets.UTF_8
        );
        IllegalArgumentException disjointException = assertThrows(
            IllegalArgumentException.class,
            () -> ReviewedContentGenerator.generate(extraTagsRoot, extraTagsReviewed)
        );
        assertTrue(disjointException.getMessage().contains("Invalid extra tags"));
    }

    private static void copyRequiredInput(Path sourceRoot, Path targetRoot, String relative)
            throws IOException {
        Path target = targetRoot.resolve(relative);
        Files.createDirectories(target.getParent());
        Files.copy(sourceRoot.resolve(relative), target);
    }

    private static IllegalArgumentException generateInvalidOreProfileBatch(
        Path root,
        Path batchPath,
        String original,
        java.util.function.Consumer<JsonObject> mutation
    ) throws IOException {
        JsonObject batch = JsonParser.parseString(original).getAsJsonObject();
        mutation.accept(batch);
        Files.writeString(
            batchPath,
            new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(batch)
                + "\n",
            StandardCharsets.UTF_8
        );
        return assertThrows(
            IllegalArgumentException.class,
            () -> ReviewedContentGenerator.generate(root, root.resolve("migration/reviewed"))
        );
    }
    /**
     * t94 regression guard: for every reviewed fluid batch with item outputs,
     * the generated fluid-recipe source must carry the matching stack(...) and
     * chance emissions - declared-but-dropped fields cannot pass silently.
     */
    private static void assertBatchItemOutputsReachGeneratedSource(
        Path reviewed, String fluidRecipesJava
    ) throws IOException {
        Path batchFile = reviewed.resolve("batch-009-sluice-juice-processing.json");
        if (!java.nio.file.Files.exists(batchFile)) {
            return;
        }
        JsonObject batch = JsonParser.parseString(
            Files.readString(batchFile, StandardCharsets.UTF_8)
        ).getAsJsonObject();
        for (JsonElement element : batch.getAsJsonArray("fluidRecipes")) {
            JsonObject recipe = element.getAsJsonObject();
            if (!recipe.has("item_outputs")) {
                continue;
            }
            for (JsonElement outputElement : recipe.getAsJsonArray("item_outputs")) {
                JsonObject output = outputElement.getAsJsonObject();
                String expected = "stack(materials, forms, " + '"' + output.get("material").getAsString() + '"' + ", " + '"' + output.get("form").getAsString() + '"' + ", " + output.get("count").getAsString() + ");";
                assertTrue(
                    fluidRecipesJava.contains(expected),
                    "item output dropped from generated source: " + expected
                );
            }
        }
    }
}