// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;

class ItemToFluidReviewedGenerationTest {
    @TempDir(cleanup = CleanupMode.NEVER) Path root;

    @Test
    void generalizedBatchAcceptsOnlyFluidOutputButRejectsNeitherOutput() throws Exception {
        Path source = Path.of(System.getProperty("gt6modern.repoRoot"));
        for (String relative : List.of(
            "migration/generated/legacy-inventory.json",
            "neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json",
            "neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json",
            "neoforge/src/test/resources/assets/gt6modern/lang/en_ud.json",
            "localization/mappings/legacy_gt6_keys.json",
            "migration/reviewed/batch-004-autoclave-bauxite.json"
        )) {
            Path target = root.resolve(relative);
            Files.createDirectories(target.getParent());
            Files.copy(source.resolve(relative), target);
        }
        Path input = root.resolve("migration/reviewed/batch-004-autoclave-bauxite.json");
        var batch = JsonParser.parseString(Files.readString(input)).getAsJsonObject();
        var row = batch.getAsJsonArray("generalizedRecipes").get(0).getAsJsonObject();
        row.add("outputs", new JsonArray());
        row.add("outputChances", new JsonArray());
        Files.writeString(input, batch.toString());
        assertDoesNotThrow(() -> ReviewedContentGenerator.generate(root, input));
        row.add("fluidOutputs", new JsonArray());
        Files.writeString(input, batch.toString());
        assertThrows(IllegalArgumentException.class,
            () -> ReviewedContentGenerator.generate(root, input));
    }
}