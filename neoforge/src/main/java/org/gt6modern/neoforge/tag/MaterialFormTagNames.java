// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.tag;

import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import org.gt6modern.core.form.MaterialFormId;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;

/** Canonical common-tag names that replace starter OreDictionary names. */
public final class MaterialFormTagNames {
    public static final String COMMON_NAMESPACE = "c";

    private static final Map<MaterialFormId, String> FORM_FAMILIES = Map.of(
        StarterMaterialForms.ORE.id(), "ores",
        StarterMaterialForms.CRUSHED.id(), "crushed_ores",
        StarterMaterialForms.DUST.id(), "dusts",
        StarterMaterialForms.SMALL_DUST.id(), "small_dusts",
        StarterMaterialForms.TINY_DUST.id(), "tiny_dusts",
        StarterMaterialForms.INGOT.id(), "ingots",
        StarterMaterialForms.NUGGET.id(), "nuggets"
    );

    private MaterialFormTagNames() {
    }

    public static TagKey<Item> itemTag(MaterialFormVariant variant) {
        String family = FORM_FAMILIES.get(variant.formId());
        if (family == null) {
            throw new IllegalArgumentException(
                "No common Item tag family for material form: " + variant.formId()
            );
        }
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
            COMMON_NAMESPACE,
            family + "/" + variant.materialId().value().path()
        );
        return TagKey.create(Registries.ITEM, id);
    }
}
