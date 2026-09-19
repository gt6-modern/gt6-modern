// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertTrue;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class FormingSourceFlagsTest {
    @Test void actualReviewedGravelEmissionKeepsTheSourcePlainInputNoNbtFlag() throws Exception {
        var path = Path.of(System.getProperty("gt6modern.repoRoot"))
            .resolve("migration/reviewed/batch-017-forming-thermal-wood-vanilla.json");
        var batch = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        var row = batch.getAsJsonArray("universalRecipes").get(0).getAsJsonObject();
        var generated = UniversalReviewedRecipes.generate(List.of(row));
        String java = generated.get(
            "core/src/main/java/org/gt6modern/core/recipe/generated/GeneratedReviewedUniversalRecipes.java");
        String identity = "RecipeId.parse(\"gt6modern:mortar/vanilla_gravel_to_flint\")";
        int start = java.indexOf(identity);
        assertTrue(start >= 0, "Reviewed gravel recipe must be present in generated Java");
        int next = java.indexOf("new UniversalProcessingRecipe(", start + identity.length());
        String recipe = java.substring(start, next < 0 ? java.length() : next);
        assertTrue(recipe.contains("new RecipeFlags(false, true, true)"),
            "Vanilla681 gravel has no source NBT; Recipe942-945 emitted flag must be true");
    }
}
