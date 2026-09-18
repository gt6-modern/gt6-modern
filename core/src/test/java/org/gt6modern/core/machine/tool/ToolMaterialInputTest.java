// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialAmount;
import org.junit.jupiter.api.Test;

class ToolMaterialInputTest {
    private static final MaterialId IRON = MaterialId.gt6Modern("iron");
    private static final MaterialId HEMATITE = MaterialId.gt6Modern("hematite");
    private List<MoltenMaterialState> expected(MaterialId material, long units) {
        return List.of(new MoltenMaterialState(material, new MaterialAmount(units)));
    }
    @Test void ordinaryPrimaryFormsKeepExactAmountsAndDoNotApplyOreCrushing() {
        assertEquals(expected(IRON, 72072000L), ToolMaterialInput.fromForm(IRON, "nugget"));
        assertEquals(expected(IRON, 162162000L), ToolMaterialInput.fromForm(IRON, "dust_small"));
        assertEquals(expected(IRON, 486486000L), ToolMaterialInput.fromForm(IRON, "lens"));
        assertEquals(expected(IRON, 5837832000L), ToolMaterialInput.fromForm(IRON, "block_ingot"));
    }
    @Test void rawOreAndBundlesUseCrushingAndMultiplierNotPrefixWeight() {
        // TECH Fe.setOreMultiplier(3).setCrushing(Fe2O3,U); source Smeltery raw factors 1,9,16,64.
        assertEquals(expected(HEMATITE, 1945944000L), ToolMaterialInput.fromForm(IRON, "ore_raw"));
        assertEquals(expected(HEMATITE, 17513496000L), ToolMaterialInput.fromForm(IRON, "block_raw"));
        assertEquals(expected(HEMATITE, 31135104000L), ToolMaterialInput.fromForm(IRON, "crate_gt_raw"));
        assertEquals(expected(HEMATITE, 124540416000L), ToolMaterialInput.fromForm(IRON, "crate_gt64_raw"));
    }
    @Test void actualPrefixTagsSelectStandardAndDoubleDenseOreAmounts() {
        assertEquals(expected(HEMATITE, 1945944000L), ToolMaterialInput.fromForm(IRON, "ore"));
        assertEquals(expected(HEMATITE, 1945944000L), ToolMaterialInput.fromForm(IRON, "ore_netherrack"));
        assertEquals(expected(HEMATITE, 3891888000L), ToolMaterialInput.fromForm(IRON, "ore_dense"));
    }
    @Test void missingMaterialOrNonQuantifiedOrdinaryFormNeverCreatesInventedUnits() {
        assertThrows(IllegalArgumentException.class, () -> ToolMaterialInput.fromForm(IRON, "missing_form"));
        assertThrows(IllegalArgumentException.class, () -> ToolMaterialInput.fromForm(IRON, "armor"));
        assertThrows(IllegalArgumentException.class, () -> ToolMaterialInput.fromForm(MaterialId.gt6Modern("missing_material"), "ingot"));
    }
    @Test void ordinaryCableRetainsItsCopperAndTechnicalRubberJacket() {
        assertEquals(List.of(
            new MoltenMaterialState(MaterialId.gt6Modern("copper"), new MaterialAmount(324324000L)),
            new MoltenMaterialState(MaterialId.gt6Modern("any/rubber"), new MaterialAmount(648648000L))),
            ToolMaterialInput.fromForm(MaterialId.gt6Modern("copper"), "cable_gt01"));
    }
    @Test void smallBulletRetainsBothPositiveByproductsInSourceOrder() {
        assertEquals(List.of(
            new MoltenMaterialState(MaterialId.gt6Modern("lead"), new MaterialAmount(72072000L)),
            new MoltenMaterialState(MaterialId.gt6Modern("brass"), new MaterialAmount(72072000L)),
            new MoltenMaterialState(MaterialId.gt6Modern("gunpowder"), new MaterialAmount(72072000L))),
            ToolMaterialInput.fromForm(MaterialId.gt6Modern("lead"), "bullet_gt_small"));
    }
    @Test void nonQuantifiedCellStillRetainsItsRealTinContainerMaterial() {
        assertEquals(expected(MaterialId.gt6Modern("tin"), 648648000L),
            ToolMaterialInput.fromForm(MaterialId.gt6Modern("oxygen"), "cell"));
    }
}
