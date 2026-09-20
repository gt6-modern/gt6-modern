// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

class RuleMaterialFormByproductsTest {
    @Test
    void restrictivePipeAndCableKeepTechnicalMaterialsAndExactAmounts() {
        // OP639-648; ring=U4 (210), plate=U (196). No ANY member substitution.
        assertEquals(List.of(any("steel", 1, 4)), RuleMaterialProfiles.formByproducts("pipe_restrictive_tiny"));
        assertEquals(List.of(any("steel", 5, 4)), RuleMaterialProfiles.formByproducts("pipe_restrictive_huge"));
        assertEquals(List.of(any("rubber", 1, 1)), RuleMaterialProfiles.formByproducts("cable_gt01"));
        assertEquals(List.of(any("rubber", 4, 1)), RuleMaterialProfiles.formByproducts("cable_gt12"));
    }

    @Test
    void containerByproductsDoNotRequireAPositivePrimaryAmount() {
        // OP650-652; a cell's content amount is separate from its curved tin plate.
        assertEquals(List.of(material("Sn", 1, 1)), RuleMaterialProfiles.formByproducts("cell"));
        assertEquals(List.of(material("Glass", 1, 1)), RuleMaterialProfiles.formByproducts("bottle"));
        assertEquals(List.of(material("Glass", 1, 3)), RuleMaterialProfiles.formByproducts("chemtube"));
    }

    @Test
    void laterOreHostAndToolAndCrateDeclarationsAreRetained() {
        // OP659,707-708,718-719,724; consumers decide whether to include ore hosts.
        assertEquals(List.of(material("Stone", 4, 1)), RuleMaterialProfiles.formByproducts("ore_vanillastone"));
        assertEquals(List.of(material("Netherrack", 4, 1)), RuleMaterialProfiles.formByproducts("ore_netherrack"));
        assertEquals(List.of(material("Netherrack", 2, 1)), RuleMaterialProfiles.formByproducts("ore_nether"));
        assertEquals(List.of(any("steel", 9, 2)), RuleMaterialProfiles.formByproducts("tool_head_chainsaw"));
        assertEquals(List.of(any("steel", 17, 36)), RuleMaterialProfiles.formByproducts("tool_head_wrench"));
        assertEquals(List.of(any("wood", 1, 1)), RuleMaterialProfiles.formByproducts("crate_gt_plate_gem"));
    }

    @Test
    void ammunitionRetainsBothComponentsInSourceAppendOrder() {
        // OP733 and736 append Brass before Gunpowder to the same prefix.
        var parts = RuleMaterialProfiles.formByproducts("bullet_gt_small");
        assertEquals(List.of(material("Brass", 1, 9), material("Gunpowder", 1, 9)), parts);
        assertThrows(UnsupportedOperationException.class, () -> parts.add(any("wood", 1, 1)));
    }

    @Test
    void completeByproductDomainDoesNotIncludeTheCommentedBucket() {
        // OP639-738: 99 active append statements over96 prefixes; bucket649 is commented.
        var lists = CompleteContentCatalog.loadDefault().forms().stream()
            .map(form -> RuleMaterialProfiles.formByproducts(form.path())).toList();
        assertEquals(96, lists.stream().filter(parts -> !parts.isEmpty()).count());
        assertEquals(99, lists.stream().mapToInt(List::size).sum());
        assertEquals(List.of(), RuleMaterialProfiles.formByproducts("bucket"));
        assertEquals(List.of(), RuleMaterialProfiles.formByproducts("ingot"));
        assertThrows(IllegalArgumentException.class, () -> RuleMaterialProfiles.formByproducts("form_ingot"));
        assertThrows(IllegalArgumentException.class, () -> RuleMaterialProfiles.formByproducts("unknown_form"));
    }

    private static RuleMaterialTarget any(String path, long numerator, long denominator) {
        return new RuleMaterialTarget(MaterialId.gt6Modern("any/" + path),
            MaterialAmount.ofWholeFraction(numerator, denominator));
    }
    private static RuleMaterialTarget material(String symbol, long numerator, long denominator) {
        return new RuleMaterialTarget(MaterialCatalog.loadDefault().resolveLegacySymbol("MT." + symbol)
            .orElseThrow().id(), MaterialAmount.ofWholeFraction(numerator, denominator));
    }
}
