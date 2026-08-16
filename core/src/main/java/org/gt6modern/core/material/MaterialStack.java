// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.Objects;

/** A concrete material identity paired with an exact non-negative amount. */
public record MaterialStack(MaterialId materialId, MaterialAmount amount) {
    public MaterialStack {
        Objects.requireNonNull(materialId, "materialId");
        Objects.requireNonNull(amount, "amount");
    }

    public MaterialStack plus(MaterialStack other) {
        requireSameMaterial(other);
        return new MaterialStack(materialId, amount.plus(other.amount));
    }

    public MaterialStack minus(MaterialStack other) {
        requireSameMaterial(other);
        return new MaterialStack(materialId, amount.minus(other.amount));
    }

    private void requireSameMaterial(MaterialStack other) {
        Objects.requireNonNull(other, "other");
        if (!materialId.equals(other.materialId)) {
            throw new IllegalArgumentException(
                "Cannot combine different materials: " + materialId + " and " + other.materialId
            );
        }
    }
}
