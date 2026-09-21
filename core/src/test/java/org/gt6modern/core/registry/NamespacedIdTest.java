// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class NamespacedIdTest {
    @Test
    void parseReturnsCanonicalInstancePerDistinctValue() {
        NamespacedId first = NamespacedId.parse("gt6modern:material_id");
        NamespacedId second = NamespacedId.parse("gt6modern:material_id");
        assertSame(first, second, "parse must return the shared canonical instance");
        NamespacedId constructed = new NamespacedId("gt6modern", "material_id");
        assertEquals(first, constructed);
        assertEquals(first.hashCode(), constructed.hashCode());
        assertNotSame(first, NamespacedId.parse("minecraft:stone"));
    }

    @Test
    void parseStillRejectsInvalidIdentifiers() {
        assertThrows(IllegalArgumentException.class, () -> NamespacedId.parse("no-separator"));
        assertThrows(IllegalArgumentException.class, () -> NamespacedId.parse("a:b:c"));
        assertThrows(IllegalArgumentException.class, () -> NamespacedId.parse("a:"));
        assertThrows(NullPointerException.class, () -> NamespacedId.parse(null));
    }
}