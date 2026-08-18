// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.fluid;

import java.util.Objects;
import org.gt6modern.core.registry.NamespacedId;

/** One fixed full-item identity, its exact fluid content and its empty remainder. */
public record FixedFluidContainerDefinition(
    NamespacedId fullItemId,
    String legacyIdentity,
    FluidVolume contents,
    NamespacedId emptyItemId,
    String sourceEntryKey,
    int sourceLine
) {
    public FixedFluidContainerDefinition {
        Objects.requireNonNull(fullItemId, "fullItemId");
        requireText(legacyIdentity, "legacyIdentity");
        Objects.requireNonNull(contents, "contents");
        Objects.requireNonNull(emptyItemId, "emptyItemId");
        requireText(sourceEntryKey, "sourceEntryKey");
        if (sourceLine < 1) {
            throw new IllegalArgumentException("Container source line must be positive");
        }
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
    }
}
