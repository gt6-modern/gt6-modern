// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class LightEnergyGenerationTest {
    @Test void pinnedLightFamilyIsEmittedForLaserWelderConsumers() throws Exception {
        LegacyReferenceAvailability.assumePresent();
        var generated = LegacyEnergyTransportCoverCatalogGenerator.generate(Path.of(System.getProperty("gt6modern.repoRoot")));
        var catalog = generated.files().get("migration/generated/energy-transport-cover-catalog.json");
        assertTrue(catalog.contains("gt6modern:light"));
        assertTrue(catalog.contains("BEAM_STRENGTH"));
        assertTrue(catalog.contains("FREQUENCY"));
    }
}
