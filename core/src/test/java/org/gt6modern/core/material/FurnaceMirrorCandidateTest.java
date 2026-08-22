// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * T127F batch E: locks the furnace-mirror candidate set derived from the
 * legacy {@code Loader_Recipes_Furnace.java} semantics.
 *
 * <p>Legacy GT6 mirrors the vanilla furnace table and re-adds proper smelting
 * through {@code Listener_Furnace_Smelting} (L143-L170): every material with
 * {@code TD.Processing.FURNACE} gets dust-family -> ingot entries. The modern
 * mirror itself stays deferred (D083, corrected): the blocker is the INPUT
 * side — 1.21.1 vanilla smelting ingredients cannot filter by data component
 * value, so the component-backed single-item {@code gt6modern:form_dust}/
 * {@code form_ingot} ids cannot be routed per material; the result side has
 * supported components since 1.20.5 and is not the blocker. This test locks
 * the candidate set the future mirror batch will consume, so catalog drift
 * cannot silently change it.</p>
 */
class FurnaceMirrorCandidateTest {
    private static List<String> furnaceMirrorCandidates() {
        return StarterMaterials.createRegistry().values().stream()
            .filter(material -> material.hasTag(MaterialTags.FURNACE_SMELTABLE))
            .filter(material -> material.hasTag(MaterialTags.DUST_FORMS))
            .filter(material -> material.hasTag(MaterialTags.INGOT_FORMS))
            .map(material -> material.id().toString())
            .sorted()
            .toList();
    }

    @Test
    void furnaceMirrorCandidateSetIsLocked() {
        assertEquals(
            List.of("gt6modern:bronze", "gt6modern:copper", "gt6modern:tin"),
            furnaceMirrorCandidates()
        );
    }

    @Test
    void ironIsNeverFurnaceAndExcluded() {
        MaterialRegistry registry = StarterMaterials.createRegistry();
        Material iron = registry.require(MaterialId.gt6Modern("iron"));
        assertTrue(iron.hasTag(MaterialTags.NEVER_FURNACE));
        assertFalse(iron.hasTag(MaterialTags.FURNACE_SMELTABLE));
        assertFalse(furnaceMirrorCandidates().contains("gt6modern:iron"));
    }

    @Test
    void goldCurrentlyLacksTheFurnaceTagAndStaysExcluded() {
        // Gold carries neither FURNACE_SMELTABLE nor NEVER_FURNACE in the
        // current catalog: it stays outside the mirror set until a reviewed
        // material batch decides its legacy furnace behaviour.
        Material gold = StarterMaterials.createRegistry().require(MaterialId.gt6Modern("gold"));
        assertFalse(gold.hasTag(MaterialTags.FURNACE_SMELTABLE));
        assertFalse(gold.hasTag(MaterialTags.NEVER_FURNACE));
        assertFalse(furnaceMirrorCandidates().contains("gt6modern:gold"));
    }
}
