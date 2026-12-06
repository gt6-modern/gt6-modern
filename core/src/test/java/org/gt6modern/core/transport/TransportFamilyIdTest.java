// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link TransportFamilyId} (zero test references): the stable identity that
 * decides whether two transport types may physically connect, plus its deterministic ordering. */
class TransportFamilyIdTest {
    @Test
    void factoryBuildsTheGt6ModernIdentity() {
        TransportFamilyId family = TransportFamilyId.gt6Modern("pipe");
        assertEquals(new NamespacedId("gt6modern", "pipe"), family.value());
        assertEquals("gt6modern:pipe", family.toString());
    }

    @Test
    void compareToOrdersByNamespacedId() {
        TransportFamilyId cable = TransportFamilyId.gt6Modern("cable");
        TransportFamilyId pipe = TransportFamilyId.gt6Modern("pipe");
        TransportFamilyId pipeAgain = TransportFamilyId.gt6Modern("pipe");
        assertTrue(cable.compareTo(pipe) < 0);
        assertTrue(pipe.compareTo(cable) > 0);
        assertEquals(0, pipe.compareTo(pipeAgain));

        List<TransportFamilyId> sorted = new ArrayList<>(List.of(pipe, cable));
        sorted.sort(TransportFamilyId::compareTo);
        assertEquals(List.of(cable, pipe), sorted);
    }

    @Test
    void differentNamespacesAreOrderedNotEqual() {
        TransportFamilyId ours = TransportFamilyId.gt6Modern("pipe");
        TransportFamilyId theirs = new TransportFamilyId(NamespacedId.parse("minecraft:pipe"));
        assertTrue(ours.compareTo(theirs) < 0, "gt6modern sorts before minecraft lexically");
        assertNotEquals(ours, theirs, "different namespaces are different families");
        assertThrows(NullPointerException.class, () -> new TransportFamilyId(null));
    }
}
