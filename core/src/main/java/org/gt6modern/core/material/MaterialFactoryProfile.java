// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.material;

/** Exact normalized legacy helper semantics referenced by catalog entries of one factory. */
public record MaterialFactoryProfile(
    String factory,
    int sourceLine,
    String normalizedSource,
    String sourceSha256
) {
    public MaterialFactoryProfile {
        if (factory == null || factory.isBlank()) {
            throw new IllegalArgumentException("Factory profile name must not be blank");
        }
        if (sourceLine < 1) {
            throw new IllegalArgumentException("Factory profile source line must be positive");
        }
        if (normalizedSource == null || normalizedSource.isBlank()) {
            throw new IllegalArgumentException("Factory profile source must not be blank");
        }
        if (sourceSha256 == null || !sourceSha256.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException("Invalid factory profile SHA-256");
        }
    }
}
