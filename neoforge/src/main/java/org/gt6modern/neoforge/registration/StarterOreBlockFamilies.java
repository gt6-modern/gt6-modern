// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.Material;
import org.gt6modern.core.material.StarterMaterials;

/** The complete host-aware ore block family required by starter world generation. */
public final class StarterOreBlockFamilies {
    public record Family(
        Material material,
        ResourceLocation stoneId,
        ResourceLocation deepslateId
    ) {
    }

    private static final List<Family> FAMILIES = StarterMaterials.createRegistry().values()
        .stream()
        .filter(material -> StarterMaterialForms.ORE.supports(material))
        .map(StarterOreBlockFamilies::family)
        .toList();

    private StarterOreBlockFamilies() {
    }

    public static List<Family> entries() {
        return FAMILIES;
    }

    private static Family family(Material material) {
        ResourceLocation stoneId = RegistryNames.materialFormItem(
            new MaterialFormVariant(material, StarterMaterialForms.ORE)
        );
        return new Family(
            material,
            stoneId,
            ResourceLocation.fromNamespaceAndPath(
                Gt6ModernCore.MOD_ID,
                "deepslate_" + material.id().value().path() + "_ore"
            )
        );
    }
}
