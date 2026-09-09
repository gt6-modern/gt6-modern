// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.gt6modern.core.material.StarterMaterials;
import org.junit.jupiter.api.Test;

class CompleteSchistReadinessTest {
    @Test
    void dynamicAuditRecognizesAllExecutableSourceLayersWithoutEnablingOptionalSites() {
        var summary = SchistStoneLayerAuditCatalog.summarize(StarterMaterials.createRegistry());
        assertEquals(12, summary.runtimeReadyLayers());
        assertEquals(6, summary.runtimeExecutableInlineSites());
        assertEquals(2, summary.externalGatedInlineSites());
    }
}
