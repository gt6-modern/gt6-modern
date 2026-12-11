// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link CompleteTransportCatalog}'s construction contract, which the
 * load-default count test does not exercise: sorting, the four lookup indexes, duplicate rejection and
 * defensive immutability. */
class CompleteTransportCatalogValidationTest {
    private static TransportCatalogEntry entry(String path, TransportKind kind, String material,
            int legacyId, String variant) {
        return new TransportCatalogEntry(NamespacedId.parse("gt6modern:" + path), kind,
                MaterialId.gt6Modern(material), legacyId, variant, 0, 0, 0, 0, 0, 1, 0, 1,
                Set.of("INSULATED"), "Loader.L1", 1);
    }

    @Test
    void entriesAreSortedByIdAndAllFourIndexesWork() {
        var catalog = new CompleteTransportCatalog(List.of(
                entry("pipe_b", TransportKind.ITEM_PIPE, "brass", 2, "medium"),
                entry("pipe_a", TransportKind.ITEM_PIPE, "copper", 1, "small")));
        assertEquals(List.of(NamespacedId.parse("gt6modern:pipe_a"), NamespacedId.parse("gt6modern:pipe_b")),
                catalog.entries().stream().map(TransportCatalogEntry::id).toList());
        assertEquals(1, catalog.get(NamespacedId.parse("gt6modern:pipe_a")).orElseThrow().legacyId());
        assertEquals("pipe_b", catalog.byLegacyId(2).orElseThrow().id().path());
        assertEquals(List.of(NamespacedId.parse("gt6modern:pipe_a"), NamespacedId.parse("gt6modern:pipe_b")),
                catalog.entries(TransportKind.ITEM_PIPE).stream().map(TransportCatalogEntry::id).toList(),
                "the kind index must return both entries, in id order, not merely the right count");
        assertTrue(catalog.entries(TransportKind.ELECTRIC_WIRE).isEmpty());
        assertEquals("pipe_a", catalog.find(TransportKind.ITEM_PIPE, MaterialId.gt6Modern("copper"), "small")
                .orElseThrow().id().path());
        assertTrue(catalog.find(TransportKind.ITEM_PIPE, MaterialId.gt6Modern("copper"), "medium").isEmpty());
        assertTrue(catalog.find(TransportKind.FLUID_PIPE, MaterialId.gt6Modern("copper"), "small").isEmpty(),
                "the variant key is kind-scoped");
    }

    @Test
    void duplicateIdentitiesAreRejected() {
        var first = entry("pipe_a", TransportKind.ITEM_PIPE, "copper", 1, "small");
        IllegalArgumentException duplicateId = assertThrows(IllegalArgumentException.class,
                () -> new CompleteTransportCatalog(List.of(first, first)));
        assertTrue(duplicateId.getMessage().contains("Duplicate transport ID"));
        IllegalArgumentException duplicateLegacy = assertThrows(IllegalArgumentException.class,
                () -> new CompleteTransportCatalog(List.of(first,
                        entry("pipe_b", TransportKind.ITEM_PIPE, "brass", 1, "medium"))));
        assertTrue(duplicateLegacy.getMessage().contains("Duplicate legacy transport ID"));
        IllegalArgumentException duplicateVariant = assertThrows(IllegalArgumentException.class,
                () -> new CompleteTransportCatalog(List.of(first,
                        entry("pipe_c", TransportKind.ITEM_PIPE, "copper", 3, "small"))));
        assertTrue(duplicateVariant.getMessage().contains("Duplicate transport variant"));
    }

    @Test
    void constructorSnapshotsItsInput() {
        var mutable = new java.util.ArrayList<TransportCatalogEntry>();
        mutable.add(entry("pipe_a", TransportKind.ITEM_PIPE, "copper", 1, "small"));
        var catalog = new CompleteTransportCatalog(mutable);
        mutable.clear();
        assertEquals(1, catalog.entries().size(), "the catalog keeps its own snapshot");
        assertEquals("pipe_a", catalog.get(NamespacedId.parse("gt6modern:pipe_a")).orElseThrow().id().path());
    }

    @Test
    void indexesAreUnmodifiableAndNullArgumentsAreRejected() {
        var catalog = new CompleteTransportCatalog(List.of(
                entry("pipe_a", TransportKind.ITEM_PIPE, "copper", 1, "small")));
        assertThrows(UnsupportedOperationException.class, () -> catalog.entries().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> catalog.entries(TransportKind.ITEM_PIPE).clear());
        assertThrows(NullPointerException.class, () -> catalog.get(null));
        assertThrows(NullPointerException.class, () -> catalog.entries(null));
        assertThrows(NullPointerException.class,
                () -> catalog.find(null, MaterialId.gt6Modern("copper"), "small"));
        assertThrows(NullPointerException.class,
                () -> catalog.find(TransportKind.ITEM_PIPE, null, "small"));
        assertThrows(NullPointerException.class,
                () -> catalog.find(TransportKind.ITEM_PIPE, MaterialId.gt6Modern("copper"), null));
    }
}
