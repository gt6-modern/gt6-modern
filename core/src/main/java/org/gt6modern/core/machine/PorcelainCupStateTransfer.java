// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;

/**
 * Atomic semantic hand-off used when a placed cup becomes its portable item representation.
 * The receiving state must be empty: overwriting a carried fluid would be a loss path.
 */
public final class PorcelainCupStateTransfer {
    private PorcelainCupStateTransfer() { }

    public static void move(PorcelainCupState source, PorcelainCupState destination) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(destination, "destination");
        if (destination.contents().isPresent()) {
            throw new IllegalStateException("Porcelain cup transfer destination is not empty");
        }
        PorcelainCupSnapshot snapshot = source.snapshot();
        // Validate/restore the output first. If that fails the source is still unchanged.
        destination.restore(snapshot);
        source.restore(PorcelainCupSnapshot.empty());
    }
}
