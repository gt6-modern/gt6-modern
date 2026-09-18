// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class WoodSlabCatalogSourceTest {
    @Test
    void sourceCreatedWoodHalfBlocksHaveFourCanonicalCatalogIdentities() throws IOException {
        LegacyReferenceAvailability.assumePresent();
        var generated = LegacyFormContentCatalogGenerator.generate(
            Path.of(System.getProperty("gt6modern.repoRoot")));
        var catalog = JsonParser.parseString(generated.files().get(
            "migration/generated/form-item-block-catalog.json")).getAsJsonObject();
        var paths = catalog.getAsJsonArray("standaloneBlocks").asList().stream()
            .map(element -> element.getAsJsonObject().get("registryId").getAsString())
            .collect(Collectors.toSet());
        assertTrue(paths.containsAll(Set.of("gt6modern:planks_slab", "gt6modern:planks_fireproof_slab",
            "gt6modern:planks2_slab", "gt6modern:planks2_fireproof_slab")),
            "BlockMetaType.makeSlab source-created wood halves need canonical identities, not full cubes");
    }
}
