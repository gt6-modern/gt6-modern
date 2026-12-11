// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link CompleteAttachmentCatalog}'s construction contract, which the
 * load-default count test does not exercise: sorting, both indexes, duplicate rejection, defensive
 * immutability and behavior-registry creation. */
class CompleteAttachmentCatalogValidationTest {
    private static AttachmentCatalogEntry entry(String path, String legacyClass, String item, int line) {
        return new AttachmentCatalogEntry(AttachmentId.gt6Modern(path), legacyClass,
                AttachmentKind.FILTER, AttachmentHostRequirement.ITEM,
                item == null ? Optional.empty() : Optional.of(NamespacedId.parse(item)),
                Optional.empty(), Optional.empty(), 0L, "Loader.L1", line);
    }

    @Test
    void entriesAreSortedAndBothIndexesWork() {
        var catalog = new CompleteAttachmentCatalog(List.of(
                entry("b_cover", "CoverB", "gt6modern:item_b", 2),
                entry("a_cover", "CoverA", "gt6modern:item_a", 1),
                entry("c_cover", "CoverC", null, 3)));
        assertEquals(List.of("a_cover", "b_cover", "c_cover"),
                catalog.entries().stream().map(entry -> entry.id().value().path()).toList());
        assertEquals("CoverA", catalog.get(AttachmentId.gt6Modern("a_cover")).orElseThrow().legacyClass());
        assertEquals("b_cover", catalog.byItem(NamespacedId.parse("gt6modern:item_b"))
                .orElseThrow().id().value().path());
        assertEquals(List.of(AttachmentId.gt6Modern("a_cover"), AttachmentId.gt6Modern("b_cover")),
                catalog.itemBackedEntries().stream().map(AttachmentCatalogEntry::id).toList(),
                "the item index must return exactly the item-backed entries, in id order,"
                    + " and exclude the entry without an item");
        assertTrue(catalog.get(AttachmentId.gt6Modern("missing")).isEmpty());
        assertTrue(catalog.byItem(NamespacedId.parse("gt6modern:item_missing")).isEmpty());
    }

    @Test
    void duplicateIdsAndDuplicateItemsAreRejected() {
        var first = entry("a_cover", "CoverA", "gt6modern:item_a", 1);
        IllegalArgumentException duplicateId = assertThrows(IllegalArgumentException.class,
                () -> new CompleteAttachmentCatalog(List.of(first, first)));
        assertTrue(duplicateId.getMessage().contains("Duplicate attachment ID"));
        IllegalArgumentException duplicateItem = assertThrows(IllegalArgumentException.class,
                () -> new CompleteAttachmentCatalog(List.of(first,
                        entry("b_cover", "CoverB", "gt6modern:item_a", 2))));
        assertTrue(duplicateItem.getMessage().contains("Duplicate attachment item"));
    }

    @Test
    void resultsAreImmutableAndNullArgumentsAreRejected() {
        var catalog = new CompleteAttachmentCatalog(List.of(
                entry("a_cover", "CoverA", "gt6modern:item_a", 1)));
        assertThrows(UnsupportedOperationException.class, () -> catalog.entries().clear());
        assertThrows(UnsupportedOperationException.class, () -> catalog.itemBackedEntries().clear());
        assertThrows(NullPointerException.class, () -> catalog.get(null));
        assertThrows(NullPointerException.class, () -> catalog.byItem(null));
    }

    @Test
    void behaviorRegistryCoversEveryEntry() {
        var catalog = new CompleteAttachmentCatalog(List.of(
                entry("a_cover", "CoverA", "gt6modern:item_a", 1),
                entry("b_cover", "CoverB", null, 2)));
        var behaviors = catalog.createBehaviorRegistry().behaviors();
        assertEquals(catalog.entries().size(), behaviors.size());
        assertEquals(catalog.entries().stream().map(AttachmentCatalogEntry::id)
                        .collect(java.util.stream.Collectors.toSet()),
                behaviors.keySet(), "the registry covers exactly the catalog ids");
        for (var entry : catalog.entries()) {
            AttachmentBehavior behavior = behaviors.get(entry.id());
            assertTrue(behavior instanceof CatalogAttachmentBehavior,
                "every catalog id must be served by the catalog-backed behavior: " + entry.id());
            assertEquals(entry.id(), behavior.defaultAttachment().id(),
                "the default attachment must be the catalog entry itself: " + entry.id());
            behavior.validate(behavior.defaultAttachment());
        }
    }

    @Test
    void constructorSnapshotsItsInputList() {
        var mutable = new java.util.ArrayList<AttachmentCatalogEntry>();
        mutable.add(entry("a_cover", "CoverA", "gt6modern:item_a", 1));
        var catalog = new CompleteAttachmentCatalog(mutable);
        mutable.clear();
        assertEquals(1, catalog.entries().size(), "the catalog must not observe later input mutation");
        assertTrue(catalog.get(AttachmentId.gt6Modern("a_cover")).isPresent());
    }
}
