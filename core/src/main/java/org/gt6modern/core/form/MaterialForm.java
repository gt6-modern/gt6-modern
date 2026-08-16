// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.form;

import java.util.Collections;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import org.gt6modern.core.material.Material;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialTag;

/** A material form and the semantic material capabilities it requires. */
public record MaterialForm(
    MaterialFormId id,
    Set<MaterialTag> requiredMaterialTags,
    Optional<MaterialAmount> materialPerItem
) {
    public MaterialForm(MaterialFormId id, Set<MaterialTag> requiredMaterialTags) {
        this(id, requiredMaterialTags, Optional.empty());
    }

    public MaterialForm {
        Objects.requireNonNull(id, "id");
        requiredMaterialTags = Collections.unmodifiableSet(
            new TreeSet<>(Objects.requireNonNull(requiredMaterialTags, "requiredMaterialTags"))
        );
        if (requiredMaterialTags.isEmpty()) {
            throw new IllegalArgumentException("A material form must declare a capability rule");
        }
        Objects.requireNonNull(materialPerItem, "materialPerItem");
        if (materialPerItem.filter(MaterialAmount.ZERO::equals).isPresent()) {
            throw new IllegalArgumentException("Exact material-per-item amount must be positive");
        }
    }

    public boolean supports(Material material) {
        Objects.requireNonNull(material, "material");
        return material.tags().containsAll(requiredMaterialTags);
    }
}
