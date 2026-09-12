// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import java.util.List;
import org.gt6modern.core.material.MaterialId;

/** Source two-sided sixteen-row engraving shared by the mold and its existing coin item. */
public record CoinItemState(int schemaVersion, MaterialId materialId, boolean unique,
    List<Integer> frontRows, List<Integer> backRows) {
    public CoinItemState {
        java.util.Objects.requireNonNull(materialId);
        frontRows = List.copyOf(frontRows);
        backRows = List.copyOf(backRows);
        if (schemaVersion != 1 || frontRows.size() != 16 || backRows.size() != 16
            || frontRows.stream().anyMatch(row -> row < 0 || row > 65535)
            || backRows.stream().anyMatch(row -> row < 0 || row > 65535)) {
            throw new IllegalArgumentException("Invalid versioned two-face coin engraving");
        }
    }
}
