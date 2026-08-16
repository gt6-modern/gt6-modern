// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.form;

import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialStack;

/** A positive item count of one validated material/form variant. */
public record MaterialFormStack(MaterialFormVariant variant, long itemCount) {
    public MaterialFormStack {
        Objects.requireNonNull(variant, "variant");
        if (itemCount <= 0) {
            throw new IllegalArgumentException("Form stack item count must be positive");
        }
    }

    public Optional<MaterialStack> materialContent() {
        return variant.form().materialPerItem().map(
            amount -> new MaterialStack(variant.materialId(), amount.times(itemCount))
        );
    }

    public MaterialStack requireMaterialContent() {
        return materialContent().orElseThrow(
            () -> new IllegalStateException(
                "Form has no exact material-per-item amount: " + variant.formId()
            )
        );
    }

    public MaterialFormStack convertExactly(MaterialForm targetForm) {
        MaterialFormVariant targetVariant = new MaterialFormVariant(variant.material(), targetForm);
        MaterialAmount total = requireMaterialContent().amount();
        MaterialAmount targetPerItem = targetForm.materialPerItem().orElseThrow(
            () -> new IllegalArgumentException(
                "Target form has no exact material-per-item amount: " + targetForm.id()
            )
        );
        if (total.units() % targetPerItem.units() != 0) {
            throw new IllegalArgumentException(
                "Material amount cannot be converted exactly from "
                    + variant.formId() + " to " + targetForm.id()
            );
        }
        long targetCount = total.units() / targetPerItem.units();
        return new MaterialFormStack(targetVariant, targetCount);
    }
}
