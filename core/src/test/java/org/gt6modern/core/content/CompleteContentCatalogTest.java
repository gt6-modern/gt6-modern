// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.worldgen.NetherCrystalCatalog;
import org.junit.jupiter.api.Test;

class CompleteContentCatalogTest {
    @Test
    void sourceForcedRedstoneAlloyBouleAdmitsOnlyTheTwoReviewedGemPlateForms() {
        var catalog = CompleteContentCatalog.loadDefault();
        var redstoneAlloy = MaterialId.gt6Modern("redstone_alloy");
        assertTrue(catalog.supports(redstoneAlloy, "boule_gt"));
        assertTrue(catalog.supports(redstoneAlloy, "plate_gem"));
        assertTrue(catalog.supports(redstoneAlloy, "plate_gem_tiny"));
        assertFalse(catalog.supports(MaterialId.gt6Modern("tungstensteel"), "plate_gem"));
        assertFalse(catalog.supports(MaterialId.gt6Modern("silicon"), "plate_gem_tiny"),
            "this bounded addition is not a global prefix-condition repair");
    }

    @Test
    void loadsCompleteReviewedCatalogWithoutCartesianExpansion() {
        CompleteContentCatalog catalog = CompleteContentCatalog.loadDefault();

        assertEquals(452, catalog.forms().size());
        assertEquals(326, catalog.activeForms().size());
        assertEquals(78_684, catalog.variantCount());
        assertEquals(1_397, catalog.standaloneItems().size());
        assertEquals(111, catalog.standaloneBlocks().size());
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

    @Test
    void schema1FormRowWithoutWeightLeavesWeightUnknown() {
        CompleteContentCatalog catalog = parse(
            "schemaVersion\t1\n"
                + "FORM\t" + encode("ore_raw") + "\t" + encode("ore_raw")
                + "\t" + encode("true") + "\t" + encode("ORES")
                + "\t-\t-\t-\t" + encode("-1") + "\t" + encode("64")
                + "\t" + encode("BLOCK") + "\t-\t" + encode("ore_raw") + "\n"
        );
        FormCatalogEntry form = catalog.form("ore_raw").orElseThrow();
        assertTrue(form.materialWeightExpression().isBlank());
        assertEquals("-1", form.materialAmountExpression());
        assertTrue(form.legacyTags().isEmpty());
    }

    @Test
    void schema2FormRowPreservesWeightExpression() {
        CompleteContentCatalog catalog = parse(
            "schemaVersion\t2\n"
                + "FORM\t" + encode("ore_raw") + "\t" + encode("ore_raw")
                + "\t" + encode("true") + "\t" + encode("ORES")
                + "\t-\t-\t-\t" + encode("-1") + "\t" + encode("64")
                + "\t" + encode("BLOCK") + "\t-\t" + encode("ore_raw")
                + "\t" + encode("2*U") + "\n"
        );
        FormCatalogEntry form = catalog.form("ore_raw").orElseThrow();
        assertEquals("2*U", form.materialWeightExpression());
        assertEquals("-1", form.materialAmountExpression());
    }

    @Test
    void schema1FormRowWithWrongArityIsRejected() {
        assertThrows(IllegalStateException.class, () -> parse(
            "schemaVersion\t1\n"
                + "FORM\t" + encode("ore_raw") + "\t" + encode("ore_raw")
                + "\t" + encode("true") + "\t" + encode("ORES")
                + "\t-\t-\t-\t" + encode("-1") + "\t" + encode("64")
                + "\t" + encode("BLOCK") + "\t-\t" + encode("ore_raw")
                + "\t" + encode("2*U") + "\n"
        ));
    }

    @Test
    void oldTwelveArgumentConstructorHasUnknownWeight() {
        FormCatalogEntry form = new FormCatalogEntry(
            "ore_raw", "ore_raw", true, "ORES", "", "", "", "-1", 64,
            ContentKind.BLOCK, java.util.Set.of(), "ore_raw"
        );
        assertTrue(form.materialWeightExpression().isBlank());
    }

    private static CompleteContentCatalog parse(String tsv) {
        byte[] bytes = tsv.getBytes(StandardCharsets.UTF_8);
        return CompleteContentCatalog.parse(new ByteArrayInputStream(bytes));
    }

    private static String encode(String value) {
        if (value == null || value.isEmpty()) return "-";
        return Base64.getUrlEncoder().withoutPadding()
            .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
}
