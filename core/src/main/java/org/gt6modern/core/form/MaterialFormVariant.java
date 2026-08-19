// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.form;

import java.util.Objects;
import org.gt6modern.core.material.Material;
import org.gt6modern.core.material.MaterialId;

/** A validated material/form combination, still independent of a Minecraft Item. */
public record MaterialFormVariant(Material material, MaterialForm form) {
    public MaterialFormVariant {
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(form, "form");
        if (!form.supports(material)) {
            throw new IllegalArgumentException(
                "Material " + material.id() + " does not support form " + form.id()
            );
        }
    }

    public MaterialId materialId() {
        return material.id();
    }

    public MaterialFormId formId() {
        return form.id();
    }
}
