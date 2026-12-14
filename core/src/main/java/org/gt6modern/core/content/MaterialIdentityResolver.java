// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.content;

import java.util.Objects;
import org.gt6modern.core.material.MaterialId;

/**
 * Single query entry for "does this material exist in this form?" (issue #392, D158).
 *
 * <p>Three authorities meet here and are normalized in one place: the runtime material id
 * is mapped to the catalog material id ({@link CatalogMaterialBindings#catalogId}), the
 * form path is mapped to the catalog dialect ({@link CatalogFormVocabulary#catalogPath}),
 * and a form the catalog does not carry is still supported when
 * {@link CatalogMaterialBindings#vanillaItem} declares a vanilla provider for it.</p>
 *
 * <p>Existing direct catalog lookups stay as they are during the migration period; new
 * code must ask this resolver instead.</p>
 */
public final class MaterialIdentityResolver {
    private MaterialIdentityResolver() {
    }

    /** Returns whether the catalog or a declared vanilla provider supplies the form. */
    public static boolean supportsForm(MaterialId materialId, String formPath) {
        Objects.requireNonNull(materialId, "materialId");
        Objects.requireNonNull(formPath, "formPath");
        MaterialId canonical = CatalogMaterialBindings.catalogId(materialId);
        String catalogForm = CatalogFormVocabulary.catalogPath(formPath);
        return CompleteContentCatalog.loadDefault().supports(canonical, catalogForm)
            || CatalogMaterialBindings.vanillaItem(canonical, catalogForm).isPresent();
    }
}
