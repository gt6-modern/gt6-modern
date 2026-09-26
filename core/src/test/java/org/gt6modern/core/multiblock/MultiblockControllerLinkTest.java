// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.multiblock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

class MultiblockControllerLinkTest {

    @Test
    void bindThenUnbindRoundTrip() {
        MultiblockControllerLink link = new MultiblockControllerLink();
        assertTrue(link.bind(10L), "first bind must report a change");
        assertFalse(link.bind(10L), "re-bind is a no-op");
        assertTrue(link.isBound(10L));
        assertEquals(1, link.size());
        assertTrue(link.unbind(10L));
        assertFalse(link.unbind(10L), "unbinding an unbound part is a no-op");
        assertFalse(link.isBound(10L));
    }

    @Test
    void reconcileReportsAddedAndRemoved() {
        MultiblockControllerLink link = new MultiblockControllerLink();
        link.bind(1L);
        link.bind(2L);

        MultiblockControllerLink.Diff d = link.reconcile(Set.of(2L, 3L));
        assertFalse(d.empty());
        assertEquals(Set.of(3L), d.added());
        assertEquals(Set.of(1L), d.removed());
        assertEquals(Set.of(2L, 3L), link.boundParts());
    }

    @Test
    void reconcileWithNoChangeIsEmpty() {
        MultiblockControllerLink link = new MultiblockControllerLink();
        link.reconcile(Set.of(7L, 8L));
        assertTrue(link.reconcile(Set.of(8L, 7L)).empty());
    }

    @Test
    void reconcileToEmptyClearsEverything() {
        MultiblockControllerLink link = new MultiblockControllerLink();
        link.reconcile(Set.of(1L, 2L, 3L));
        MultiblockControllerLink.Diff d = link.reconcile(Set.of());
        assertEquals(Set.of(1L, 2L, 3L), d.removed());
        assertEquals(0, link.size());
    }

    @Test
    void clearAllReturnsRemovedPositions() {
        MultiblockControllerLink link = new MultiblockControllerLink();
        link.bind(4L);
        link.bind(5L);
        assertEquals(Set.of(4L, 5L), Set.copyOf(link.clearAll()));
        assertEquals(0, link.size());
    }

    @Test
    void boundPartsViewIsUnmodifiable() {
        MultiblockControllerLink link = new MultiblockControllerLink();
        link.bind(1L);
        assertThrows(UnsupportedOperationException.class, () -> link.boundParts().add(2L));
    }
}
