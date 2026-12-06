// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Direct unit coverage for {@link DomainRegistry} (previously reached only indirectly). */
class DomainRegistryTest {
    private record Item(String id, int weight) {}

    private static DomainRegistry<String, Item> registry() {
        return new DomainRegistry<>(Item::id);
    }

    @Test
    void registerGetRequireAndSize() {
        DomainRegistry<String, Item> registry = registry();
        Item b = new Item("b", 2);
        Item a = new Item("a", 1);
        assertSame(b, registry.register(b));
        assertSame(a, registry.register(a));
        assertEquals(2, registry.size());
        assertEquals(Optional.of(b), registry.get("b"));
        assertSame(a, registry.require("a"));
    }

    @Test
    void duplicateIdentifierIsRejected() {
        DomainRegistry<String, Item> registry = registry();
        registry.register(new Item("x", 1));
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> registry.register(new Item("x", 2)));
        assertTrue(failure.getMessage().contains("x"));
        assertEquals(1, registry.size());
    }

    @Test
    void missingLookupsAreEmptyAndFailClosed() {
        DomainRegistry<String, Item> registry = registry();
        assertEquals(Optional.empty(), registry.get("nope"));
        assertThrows(NoSuchElementException.class, () -> registry.require("nope"));
    }

    @Test
    void valuesAreDeterministicallyOrderedAndImmutable() {
        DomainRegistry<String, Item> registry = registry();
        registry.register(new Item("c", 3));
        registry.register(new Item("a", 1));
        registry.register(new Item("b", 2));
        List<Item> values = registry.values();
        assertEquals(List.of("a", "b", "c"), values.stream().map(Item::id).toList());
        assertThrows(UnsupportedOperationException.class, () -> values.add(new Item("d", 4)));
    }

    @Test
    void nullInputsAreRejected() {
        DomainRegistry<String, Item> registry = registry();
        assertThrows(NullPointerException.class, () -> registry.register(null));
        assertThrows(NullPointerException.class, () -> registry.get(null));
        assertThrows(NullPointerException.class, () -> registry.require(null));
        assertThrows(NullPointerException.class,
                () -> new DomainRegistry<String, Item>(value -> null).register(new Item("x", 1)));
    }
}
