// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertTrue;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class CryoEnergyGenerationTest {
    @Test
    void generatorEmitsPinnedTdCryoFamily() throws Exception {
        LegacyReferenceAvailability.assumePresent();
        var generated = LegacyEnergyTransportCoverCatalogGenerator.generate(
            Path.of(System.getProperty("gt6modern.repoRoot")));
        assertTrue(generated.files().get("migration/generated/energy-transport-cover-catalog.json").contains("gt6modern:cryo"));
    }
}
