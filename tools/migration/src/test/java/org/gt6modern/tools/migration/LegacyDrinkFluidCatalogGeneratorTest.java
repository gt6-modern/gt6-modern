// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class LegacyDrinkFluidCatalogGeneratorTest {
    @Test
    void allSourceRegistrationsAreAuditedAndOwnedResourceIsDeterministic() {
        LegacyReferenceAvailability.assumePresent();
        var root = Path.of(System.getProperty("gt6modern.repoRoot"));
        var first = LegacyDrinkFluidCatalogGenerator.generate(root);
        assertEquals(first, LegacyDrinkFluidCatalogGenerator.generate(root));
        var audit = first.get("migration/generated/drink-fluid-source-audit.tsv");
        assertNotNull(audit, "Every DrinksGT registration requires an explicit source resolution");
        assertEquals(346, audit.lines().count());
        assertTrue(audit.contains("minecraft:water"));
        assertTrue(audit.contains("PHASE_13_COMPAT"));
        assertTrue(first.get("core/src/main/resources/org/gt6modern/core/machine/generated/drink-fluid-catalog.tsv")
            .startsWith("schemaVersion\t1\n"));
    }
}
