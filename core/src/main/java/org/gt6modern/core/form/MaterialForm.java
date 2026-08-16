// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.form;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import org.gt6modern.core.material.Material;
import org.gt6modern.core.material.MaterialTag;

/** A material form and the semantic material capabilities it requires. */
public record MaterialForm(MaterialFormId id, Set<MaterialTag> requiredMaterialTags) {
    public MaterialForm {
        Objects.requireNonNull(id, "id");
        requiredMaterialTags = Collections.unmodifiableSet(
            new TreeSet<>(Objects.requireNonNull(requiredMaterialTags, "requiredMaterialTags"))
        );
        if (requiredMaterialTags.isEmpty()) {
            throw new IllegalArgumentException("A material form must declare a capability rule");
        }
    }

    public boolean supports(Material material) {
        Objects.requireNonNull(material, "material");
        return material.tags().containsAll(requiredMaterialTags);
    }
}
