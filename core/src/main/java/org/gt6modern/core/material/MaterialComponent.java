// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.Objects;

/** One exact integer part in a material composition ratio. */
public record MaterialComponent(MaterialId materialId, long parts) {
    public MaterialComponent {
        Objects.requireNonNull(materialId, "materialId");
        if (parts <= 0) {
            throw new IllegalArgumentException("Composition parts must be positive");
        }
    }
}
