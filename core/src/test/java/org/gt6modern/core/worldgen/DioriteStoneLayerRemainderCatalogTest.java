// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.StarterMaterials;
import org.junit.jupiter.api.Test;

class DioriteStoneLayerRemainderCatalogTest {

    @Test
    void sourceTotalsAndDispositionsConserveThePinnedParagraph() {
        assertEquals(18, DioriteStoneLayerRemainderCatalog.items().size());
        assertEquals(5, DioriteStoneLayerRemainderCatalog.count(
            DioriteStoneLayerRemainderCatalog.SourceKind.LAYER_ADD));
        assertEquals(13, DioriteStoneLayerRemainderCatalog.count(
            DioriteStoneLayerRemainderCatalog.SourceKind.INLINE_SITE));
        assertEquals(0, DioriteStoneLayerRemainderCatalog.count(
            DioriteStoneLayerRemainderCatalog.SourceKind.DIRECTED_SITE));

        assertEquals(4, DioriteStoneLayerRemainderCatalog.count(
            DioriteStoneLayerRemainderCatalog.SourceKind.LAYER_ADD,
            DioriteStoneLayerRemainderCatalog.Disposition.REPRESENTED_PREEXISTING));
        assertEquals(1, DioriteStoneLayerRemainderCatalog.count(
            DioriteStoneLayerRemainderCatalog.SourceKind.LAYER_ADD,
            DioriteStoneLayerRemainderCatalog.Disposition.MIGRATED_THIS_BATCH));
        assertEquals(12, DioriteStoneLayerRemainderCatalog.count(
            DioriteStoneLayerRemainderCatalog.SourceKind.INLINE_SITE,
            DioriteStoneLayerRemainderCatalog.Disposition.REPRESENTED_PREEXISTING));
        assertEquals(1, DioriteStoneLayerRemainderCatalog.count(
            DioriteStoneLayerRemainderCatalog.SourceKind.INLINE_SITE,
            DioriteStoneLayerRemainderCatalog.Disposition.MIGRATED_THIS_BATCH));
        assertEquals(0, DioriteStoneLayerRemainderCatalog.count(
            DioriteStoneLayerRemainderCatalog.SourceKind.INLINE_SITE,
            DioriteStoneLayerRemainderCatalog.Disposition.DEFERRED_MATERIAL));
    }

    @Test
    void sourceOrderAndForeignFallbacksAreExplicit() {
        assertEquals(
            List.of(384, 385, 386, 387, 388, 389, 390, 391, 392, 393, 394,
                396, 397, 398, 399, 400, 401, 402),
            DioriteStoneLayerRemainderCatalog.items().stream()
                .map(DioriteStoneLayerRemainderCatalog.Item::sourceLine)
                .toList()
        );
        assertEquals(
            List.of("layer-pfaa-very-strong", "layer-mineralogy-diorite"),
            DioriteStoneLayerRemainderCatalog.items().stream()
                .filter(item -> item.hostMode()
                    == DioriteStoneLayerRemainderCatalog.HostMode.CLEAN_INSTALL_FALLBACK)
                .map(DioriteStoneLayerRemainderCatalog.Item::id)
                .toList()
        );
    }

    @Test
    void mineralogyShareIsInsertedOnceBetweenItsLegacyNeighbours() {
        List<StoneLayerDefinition> layers = OverworldStoneLayers.layers();
        assertEquals(5, layers.stream()
            .filter(layer -> layer.material().equals(MaterialId.gt6Modern("diorite")))
            .count());
        assertEquals(1, layers.stream()
            .filter(layer -> layer.layerId().equals("diorite_mineralogy"))
            .count());

        int pfaaFallback = indexOf(layers, "diorite");
        int mineralogyFallback = indexOf(layers, "diorite_mineralogy");
        int primary = indexOf(layers, "diorite_primary");
        assertTrue(pfaaFallback < mineralogyFallback);
        assertTrue(mineralogyFallback < primary);

        StoneLayerDefinition definition = layers.get(mineralogyFallback);
        assertEquals("gt6modern:diorite", definition.stoneBlock().toString());
        assertEquals("gt6modern:deepslate_diorite", definition.deepslateBlock().toString());
        assertTrue(definition.inlineSites().isEmpty());
    }

    @Test
    void representedInlineGroupsIncludeReviewedAlexandrite() {
        assertEquals(
            List.of("sapphire", "green_sapphire", "yellow_sapphire", "orange_sapphire",
                "blue_sapphire", "purple_sapphire", "ruby"),
            byId("diorite_sapphire").inlineSites().stream()
                .map(site -> site.material().value().path())
                .toList()
        );
        assertEquals(
            List.of("garnierite", "pentlandite", "cobaltite", "craponite", "amethyst", "alexandrite"),
            byId("diorite_nickel").inlineSites().stream()
                .map(site -> site.material().value().path())
                .toList()
        );
        assertTrue(StarterMaterials.createRegistry()
            .get(MaterialId.gt6Modern("alexandrite"))
            .isPresent());
        assertTrue(byId("diorite_nickel").inlineSites().stream()
            .anyMatch(site -> site.material().equals(MaterialId.gt6Modern("alexandrite"))));

        DioriteStoneLayerRemainderCatalog.Item alexandrite =
            DioriteStoneLayerRemainderCatalog.items().get(17);
        assertEquals("site-alexandrite", alexandrite.id());
        assertEquals(DioriteStoneLayerRemainderCatalog.Disposition.MIGRATED_THIS_BATCH,
            alexandrite.disposition());
        assertEquals(DioriteStoneLayerRemainderCatalog.LegacyGate.HBM_ABSENT,
            alexandrite.gate());
    }

    private static int indexOf(List<StoneLayerDefinition> layers, String layerId) {
        for (int index = 0; index < layers.size(); index++) {
            if (layers.get(index).layerId().equals(layerId)) {
                return index;
            }
        }
        throw new AssertionError("missing layer: " + layerId);
    }

    private static StoneLayerDefinition byId(String layerId) {
        return OverworldStoneLayers.layers().stream()
            .filter(layer -> layer.layerId().equals(layerId))
            .findFirst()
            .orElseThrow();
    }
}
