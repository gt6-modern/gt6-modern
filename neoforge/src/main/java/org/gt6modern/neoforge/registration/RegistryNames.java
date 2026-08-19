// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.registry.NamespacedId;

/** Canonical adapters from domain IDs to Minecraft registry IDs. */
public final class RegistryNames {
    private RegistryNames() {
    }

    public static ResourceLocation materialFormItem(MaterialFormVariant variant) {
        requireLocal(variant.materialId().value(), "material");
        requireLocal(variant.formId().value(), "form");
        return ResourceLocation.fromNamespaceAndPath(
            Gt6ModernCore.MOD_ID,
            variant.materialId().value().path() + "_" + variant.formId().value().path()
        );
    }

    private static void requireLocal(NamespacedId id, String kind) {
        if (!Gt6ModernCore.MOD_ID.equals(id.namespace())) {
            throw new IllegalArgumentException(
                "Cannot assign a GT6 Modern registry ID to foreign " + kind + ": " + id
            );
        }
        if (id.path().contains("/")) {
            throw new IllegalArgumentException(
                "Material/form registry naming requires a flat " + kind + " path: " + id
            );
        }
    }
}
