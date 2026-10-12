// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class BookshelfVariantTest {
    @Test
    void sixSourceIndicesRetainTheirSpeciesAndModernIds() {
        String[] woods = {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak"};
        BookshelfVariant[] variants = BookshelfVariant.values();
        assertEquals(6, variants.length);
        for (int index = 0; index < variants.length; index++) {
            BookshelfVariant variant = variants[index];
            assertEquals(7000 + index, variant.legacyId());
            assertEquals(woods[index], variant.woodName());
            assertEquals("minecraft:" + woods[index] + "_planks", variant.planksId().toString());
            assertEquals("gt6modern:machine/storage_item/" + (index == 0 ? "7000226" : 7000 + index),
                variant.id().toString());
        }
    }

    @Test
    void historicalOakStackSizeIsPreservedAndOnlyNewItemsUseSourceSixteen() {
        assertEquals(64, BookshelfVariant.OAK.maxItemStack());
        for (BookshelfVariant variant : BookshelfVariant.values()) {
            if (variant != BookshelfVariant.OAK) assertEquals(16, variant.maxItemStack());
        }
    }

    @Test
    void dispatchRecognizesExactlyTheSixCatalogIdentities() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        Set<NamespacedId> expected = Arrays.stream(BookshelfVariant.values())
            .map(BookshelfVariant::id).collect(Collectors.toSet());
        Set<NamespacedId> supported = catalog.entries().stream()
            .filter(entry -> BookshelfVariant.forEntry(entry).isPresent())
            .map(MachineCatalogEntry::id).collect(Collectors.toSet());
        assertEquals(expected, supported);
        for (BookshelfVariant variant : BookshelfVariant.values()) {
            MachineCatalogEntry entry = catalog.get(variant.id()).orElseThrow();
            assertSame(variant, BookshelfVariant.forEntry(entry).orElseThrow());
            assertEquals(variant.legacyId(), entry.legacyId());
            assertEquals("", entry.materialExpression());
            assertEquals("", entry.materialId());
            assertEquals("minecraft:block/" + variant.woodName() + "_planks", entry.texture());
            assertFalse(entry.hidden());
        }
    }

    @Test
    void otherWoodAndMaterialRepresentativesRemainUnsupported() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        for (String tail : new String[] {"7100188", "7900227", "7800228"}) {
            MachineCatalogEntry entry = catalog.get(
                NamespacedId.parse("gt6modern:machine/storage_item/" + tail)).orElseThrow();
            assertEquals("MultiTileEntityBookShelf", entry.legacyClass());
            assertTrue(BookshelfVariant.forEntry(entry).isEmpty());
        }
    }
}
