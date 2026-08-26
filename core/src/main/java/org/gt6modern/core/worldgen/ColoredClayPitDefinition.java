// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Objects;
import org.gt6modern.core.registry.NamespacedId;

/** Platform-neutral identity and drop contract for one legacy colored clay pit. */
public record ColoredClayPitDefinition(
    String legacyRegistration,
    int legacyLine,
    NamespacedId targetBlock,
    NamespacedId dropItem,
    long selectionSalt
) {
    public ColoredClayPitDefinition {
        Objects.requireNonNull(legacyRegistration, "legacyRegistration");
        Objects.requireNonNull(targetBlock, "targetBlock");
        Objects.requireNonNull(dropItem, "dropItem");
        if (!legacyRegistration.startsWith("pit.clay.")) {
            throw new IllegalArgumentException(
                "Colored clay registration must use the pit.clay namespace"
            );
        }
        if (legacyLine <= 0) {
            throw new IllegalArgumentException("Legacy line must be positive");
        }
        if (selectionSalt == 0L) {
            throw new IllegalArgumentException("Selection salt must not be zero");
        }
    }
}
