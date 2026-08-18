// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.attachment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.stream.Collectors;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class CompleteAttachmentCatalogTest {
    @Test
    void loadsAllConcreteCoverBehaviorsAndItemVariants() {
        CompleteAttachmentCatalog catalog = CompleteAttachmentCatalog.loadDefault();

        assertEquals(83, catalog.entries().size());
        assertEquals(77, catalog.itemBackedEntries().size());
        assertEquals(51, catalog.entries().stream().map(AttachmentCatalogEntry::legacyClass)
            .collect(Collectors.toSet()).size());
        assertEquals(83, catalog.createBehaviorRegistry().behaviors().size());
        assertTrue(catalog.entries().stream().allMatch(entry -> entry.sourceLine() > 0));
    }

    @Test
    void canonicalExistingCoversAndParameterizedVariantsKeepStableIdentity() {
        CompleteAttachmentCatalog catalog = CompleteAttachmentCatalog.loadDefault();
        assertEquals("CoverRedstoneEmitter", catalog.get(
            AttachmentId.gt6Modern("redstone_emitter_cover")
        ).orElseThrow().legacyClass());
        assertEquals("CoverFilterItem", catalog.get(
            AttachmentId.gt6Modern("item_filter_cover")
        ).orElseThrow().legacyClass());

        Set<Long> pumpRates = catalog.entries().stream()
            .filter(entry -> entry.legacyClass().equals("CoverPump"))
            .map(AttachmentCatalogEntry::parameterValue).collect(Collectors.toSet());
        assertEquals(Set.of(
            250L, 1_000L, 4_000L, 16_000L, 64_000L, 256_000L, 1_024_000L,
            4_096_000L, 16_384_000L, 65_536_000L
        ), pumpRates);
        assertTrue(catalog.byItem(NamespacedId.parse(
            "gt6modern:standalone_multi_item_technological_1000"
        )).isPresent());
    }
}
