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

    private static final Map<MaterialFormId, String> FORM_FAMILIES = Map.ofEntries(
        Map.entry(StarterMaterialForms.ORE.id(), "ores"),
        Map.entry(StarterMaterialForms.CRUSHED.id(), "crushed_ores"),
        // T127G coal-family prefix (legacy OP.java L136 crushedTiny naming).
        Map.entry(StarterMaterialForms.CRUSHED_TINY.id(), "tiny_crushed_ores"),
        // T127F batch D2 processed-ore prefixes (legacy OP.java L137-140 naming).
        Map.entry(StarterMaterialForms.CRUSHED_PURIFIED.id(), "purified_ores"),
        Map.entry(StarterMaterialForms.CRUSHED_PURIFIED_TINY.id(), "tiny_purified_ores"),
        Map.entry(StarterMaterialForms.CRUSHED_CENTRIFUGED.id(), "refined_ores"),
        Map.entry(StarterMaterialForms.CRUSHED_CENTRIFUGED_TINY.id(), "tiny_refined_ores"),
        Map.entry(StarterMaterialForms.DUST.id(), "dusts"),
        Map.entry(StarterMaterialForms.DUST_DIV72.id(), "dusts_1_72"),
        Map.entry(StarterMaterialForms.SMALL_DUST.id(), "small_dusts"),
        Map.entry(StarterMaterialForms.TINY_DUST.id(), "tiny_dusts"),
        Map.entry(StarterMaterialForms.GEM.id(), "gems"),
        Map.entry(StarterMaterialForms.INGOT.id(), "ingots"),
        Map.entry(StarterMaterialForms.NUGGET.id(), "nuggets")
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
