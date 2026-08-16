// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.registry;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;

/** A small bootstrap registry with strict duplicate checks and deterministic ordering. */
public final class DomainRegistry<I extends Comparable<? super I>, V> {
    private final Function<V, I> idExtractor;
    private final TreeMap<I, V> entries = new TreeMap<>();

    public DomainRegistry(Function<V, I> idExtractor) {
        this.idExtractor = Objects.requireNonNull(idExtractor, "idExtractor");
    }

    public V register(V value) {
        Objects.requireNonNull(value, "value");
        I id = Objects.requireNonNull(idExtractor.apply(value), "entry id");
        V existing = entries.putIfAbsent(id, value);
        if (existing != null) {
            throw new IllegalArgumentException("Duplicate domain identifier: " + id);
        }
        return value;
    }

    public Optional<V> get(I id) {
        return Optional.ofNullable(entries.get(Objects.requireNonNull(id, "id")));
    }

    public V require(I id) {
        return get(id).orElseThrow(() -> new NoSuchElementException("Unknown domain identifier: " + id));
    }

    public List<V> values() {
        return List.copyOf(entries.values());
    }

    public Map<I, V> snapshot() {
        return Collections.unmodifiableMap(new TreeMap<>(entries));
    }

    public int size() {
        return entries.size();
    }
}
