// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.gt6modern.core.form.MaterialFormId;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

class StableIdentityTest {
    @Test
    void namespacedIdsHaveStableValueEqualityAndHashing() {
        MaterialId first = MaterialId.parse("gt6modern:iron");
        MaterialId second = MaterialId.gt6Modern("iron");

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertEquals("gt6modern:iron", first.toString());
        assertNotEquals(first, MaterialFormId.gt6Modern("iron"));
    }

    @Test
    void invalidOrUnnamespacedIdsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> MaterialId.parse("iron"));
        assertThrows(IllegalArgumentException.class, () -> MaterialId.parse("GT6Modern:iron"));
        assertThrows(IllegalArgumentException.class, () -> MaterialId.parse("gt6modern:Iron"));
        assertThrows(IllegalArgumentException.class, () -> MaterialId.parse("gt6modern:iron:extra"));
    }

    @Test
    void registryRejectsDuplicatesAndIteratesByStableId() {
        record Entry(MaterialId id) {}
        DomainRegistry<MaterialId, Entry> registry = new DomainRegistry<>(Entry::id);

        Entry tin = registry.register(new Entry(MaterialId.gt6Modern("tin")));
        Entry copper = registry.register(new Entry(MaterialId.gt6Modern("copper")));
        Entry iron = registry.register(new Entry(MaterialId.gt6Modern("iron")));

        assertEquals(List.of(copper, iron, tin), registry.values());
        assertEquals(iron, registry.require(MaterialId.gt6Modern("iron")));
        IllegalArgumentException duplicate = assertThrows(
            IllegalArgumentException.class,
            () -> registry.register(new Entry(MaterialId.gt6Modern("iron")))
        );
        assertEquals("Duplicate domain identifier: gt6modern:iron", duplicate.getMessage());
    }
}
