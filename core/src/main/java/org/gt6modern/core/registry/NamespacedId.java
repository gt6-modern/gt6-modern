// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.registry;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** A platform-neutral, persistable identifier with ResourceLocation-compatible syntax. */
public record NamespacedId(String namespace, String path)
        implements Comparable<NamespacedId> {
    private static final Pattern NAMESPACE = Pattern.compile("[a-z0-9_.-]+");
    private static final Pattern PATH = Pattern.compile("[a-z0-9/._-]+");

    /**
     * Canonical-instance pool for parsed identifiers. Rule-catalog expansion parses the
     * same identifier strings millions of times; sharing one immutable instance per
     * distinct value keeps {@code equals}/{@code hashCode} semantics unchanged while
     * removing redundant copies. Bounded by the number of distinct valid identifiers
     * (a few thousand), so the pool is safe as a static lifetime structure.
     */
    private static final Map<NamespacedId, NamespacedId> CANONICAL = new ConcurrentHashMap<>();

    public NamespacedId {
        Objects.requireNonNull(namespace, "namespace");
        Objects.requireNonNull(path, "path");
        if (!NAMESPACE.matcher(namespace).matches()) {
            throw new IllegalArgumentException("Invalid identifier namespace: " + namespace);
        }
        if (!PATH.matcher(path).matches()) {
            throw new IllegalArgumentException("Invalid identifier path: " + path);
        }
    }

    public static NamespacedId parse(String value) {
        Objects.requireNonNull(value, "value");
        int separator = value.indexOf(':');
        if (separator <= 0 || separator != value.lastIndexOf(':')
                || separator == value.length() - 1) {
            throw new IllegalArgumentException(
                "Identifier must contain exactly one namespace separator: " + value
            );
        }
        var candidate =
            new NamespacedId(value.substring(0, separator), value.substring(separator + 1));
        NamespacedId existing = CANONICAL.putIfAbsent(candidate, candidate);
        return existing == null ? candidate : existing;
    }

    @Override
    public int compareTo(NamespacedId other) {
        int namespaceOrder = namespace.compareTo(other.namespace);
        return namespaceOrder != 0 ? namespaceOrder : path.compareTo(other.path);
    }

    @Override
    public String toString() {
        return namespace + ':' + path;
    }
}
