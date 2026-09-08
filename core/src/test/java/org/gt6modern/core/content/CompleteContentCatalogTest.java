// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.worldgen.NetherCrystalCatalog;
import org.junit.jupiter.api.Test;

class CompleteContentCatalogTest {
    @Test
    void loadsCompleteReviewedCatalogWithoutCartesianExpansion() {
        CompleteContentCatalog catalog = CompleteContentCatalog.loadDefault();

        assertEquals(452, catalog.forms().size());
        assertEquals(326, catalog.activeForms().size());
        assertEquals(125_005, catalog.variantCount());
        assertEquals(1_397, catalog.standaloneItems().size());
        assertEquals(101, catalog.standaloneBlocks().size());
        assertTrue(catalog.supports(MaterialId.gt6Modern("copper"), "ingot"));
        assertFalse(catalog.supports(MaterialId.gt6Modern("water"), "ingot"));
        assertTrue(catalog.variantCount() < 1_373L * catalog.activeForms().size());
        assertTrue(catalog.supports(
            MaterialId.gt6Modern("meteoric_iron"),
            "ore_raw"
        ));
        assertTrue(catalog.supports(
            MaterialId.gt6Modern("ancient_debris"),
            "ore_raw"
        ));
        NetherCrystalCatalog.MATERIAL_IDS.forEach(material -> assertTrue(
            catalog.supports(MaterialId.gt6Modern(material), "ore_raw"), material
        ));
        assertEquals(
            "9*U4",
            catalog.form("rock_gt").orElseThrow().materialAmountExpression()
        );
        assertTrue(catalog.standaloneItems().stream().allMatch(item ->
            !item.obtainability().isBlank() && !item.commonTag().isBlank()
                && !item.enUs().isBlank() && !item.zhCn().isBlank()
        ));
    }
}
