// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Oracle locks for legacy WorldgenStoneLayers L75-L78 and L193-L196. */
class StoneLayerNoDeepSubstitutionTest {
    @Test
    void initialSevenSlotsReplaceEveryNoDeepLayerWithoutAYGate() {
        StoneLayerDefinition sulfur = byId("granite_sulfur");
        StoneLayerDefinition granite = byId("granite_topaz");

        // Legacy L75-L78 applies no Y condition while filling every initial
        // tScan slot. This specifically rejects an incorrect y < 24-only port.
        assertEquals(
            StoneLayerNoDeepSubstitution.DEEPSLATE,
            StoneLayerNoDeepSubstitution.initialMaterial(sulfur)
        );
        assertEquals(
            granite.material(),
            StoneLayerNoDeepSubstitution.initialMaterial(granite)
        );
    }

    @Test
    void rollingEntryUsesTheStrictLegacyBoundary() {
        StoneLayerDefinition nitrate = byId("granite_kno3");

        assertEquals(
            StoneLayerNoDeepSubstitution.DEEPSLATE,
            StoneLayerNoDeepSubstitution.rollingMaterial(nitrate, 23)
        );
        assertEquals(
            nitrate.material(),
            StoneLayerNoDeepSubstitution.rollingMaterial(nitrate, 24)
        );
        assertEquals(
            nitrate.material(),
            StoneLayerNoDeepSubstitution.rollingMaterial(nitrate, 80)
        );
    }

    @Test
    void cleanInstallSliceKeepsLoaderOrderAndDoesNotInventMaterialStoneBlocks() {
        var layers = OverworldStoneLayers.layers();
        int sulfur = indexOf(layers, "granite_sulfur");
        int nitrate = indexOf(layers, "granite_kno3");
        int lignite = indexOf(layers, "granite_lignite");

        // Loader_Worldgen.java L367/L369/L371: global list order is semantic.
        assertTrue(sulfur < nitrate);
        assertTrue(nitrate < lignite);
        assertEquals(MaterialId.gt6Modern("sulfur"), layers.get(sulfur).material());
        assertEquals(
            MaterialId.gt6Modern("potassium_nitrate"),
            layers.get(nitrate).material()
        );
        assertEquals(MaterialId.gt6Modern("lignite"), layers.get(lignite).material());
        assertEquals("gt6modern:granite", layers.get(sulfur).stoneBlock().toString());
        assertEquals("gt6modern:granite", layers.get(nitrate).stoneBlock().toString());
        assertEquals("gt6modern:granite", layers.get(lignite).stoneBlock().toString());
        assertFalse(layers.get(sulfur).stoneBlock().toString().contains("sulfur"));
        assertFalse(layers.get(nitrate).stoneBlock().toString().contains("nitrate"));
        assertFalse(layers.get(lignite).stoneBlock().toString().contains("lignite"));
    }

    @Test
    void sameNamespaceFallbackMismatchIsIndependentFromNoDeep() {
        StoneLayerDefinition ordinaryFallback = assertDoesNotThrow(() ->
            new StoneLayerDefinition(
                "marble_talc_fixture",
                MaterialId.gt6Modern("talc"),
                NamespacedId.parse("gt6modern:marble"),
                NamespacedId.parse("gt6modern:deepslate_marble"),
                List.of(),
                false,
                true
            )
        );
        assertFalse(ordinaryFallback.noDeep());
        assertEquals(MaterialId.gt6Modern("talc"), ordinaryFallback.material());
        assertEquals("gt6modern:marble", ordinaryFallback.stoneBlock().toString());
        assertEquals(
            MaterialId.gt6Modern("talc"),
            StoneLayerNoDeepSubstitution.initialMaterial(ordinaryFallback)
        );
        assertEquals(
            MaterialId.gt6Modern("talc"),
            StoneLayerNoDeepSubstitution.rollingMaterial(ordinaryFallback, -60)
        );

        assertThrows(IllegalArgumentException.class, () -> new StoneLayerDefinition(
            "bad_namespace",
            MaterialId.gt6Modern("sulfur"),
            NamespacedId.parse("gt6modern:granite"),
            NamespacedId.parse("example:deepslate_granite"),
            List.of(),
            true,
            true
        ));
        assertThrows(IllegalArgumentException.class, () -> new StoneLayerDefinition(
            "bad_deepslate_pair",
            MaterialId.gt6Modern("talc"),
            NamespacedId.parse("gt6modern:marble"),
            NamespacedId.parse("gt6modern:deepslate_granite"),
            List.of(),
            false,
            true
        ));
        assertThrows(IllegalArgumentException.class, () -> new StoneLayerDefinition(
            "bad_material_namespace",
            new MaterialId(NamespacedId.parse("example:granite")),
            NamespacedId.parse("gt6modern:granite"),
            NamespacedId.parse("gt6modern:deepslate_granite"),
            List.of(),
            false,
            true
        ));
    }

    private static StoneLayerDefinition byId(String layerId) {
        return OverworldStoneLayers.layers().stream()
            .filter(layer -> layer.layerId().equals(layerId))
            .findFirst()
            .orElseThrow();
    }

    private static int indexOf(java.util.List<StoneLayerDefinition> layers, String layerId) {
        for (int index = 0; index < layers.size(); index++) {
            if (layers.get(index).layerId().equals(layerId)) {
                return index;
            }
        }
        return -1;
    }
}
