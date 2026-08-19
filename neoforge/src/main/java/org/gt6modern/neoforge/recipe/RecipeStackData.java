// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.form.MaterialForm;
import org.gt6modern.core.form.MaterialFormId;
import org.gt6modern.core.form.MaterialFormRegistry;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.material.Material;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialRegistry;

/** Plain serialized representation of one counted material/form recipe stack. */
public record RecipeStackData(
    ResourceLocation material,
    ResourceLocation form,
    int count
) {
    public static final Codec<RecipeStackData> CODEC = RecordCodecBuilder.create(instance ->
        instance.group(
            ResourceLocation.CODEC.fieldOf("material").forGetter(RecipeStackData::material),
            ResourceLocation.CODEC.fieldOf("form").forGetter(RecipeStackData::form),
            Codec.intRange(1, 64).fieldOf("count").forGetter(RecipeStackData::count)
        ).apply(instance, RecipeStackData::new)
    );

    public MaterialFormStack toCore(
        MaterialRegistry materials,
        MaterialFormRegistry forms
    ) {
        MaterialId materialId = new MaterialId(material.getNamespace(), material.getPath());
        MaterialFormId formId = new MaterialFormId(form.getNamespace(), form.getPath());
        Material resolvedMaterial = materials.get(materialId).orElseThrow(
            () -> new IllegalArgumentException("Unknown recipe material: " + material)
        );
        MaterialForm resolvedForm = forms.get(formId).orElseThrow(
            () -> new IllegalArgumentException("Unknown recipe material form: " + form)
        );
        return new MaterialFormStack(
            new MaterialFormVariant(resolvedMaterial, resolvedForm),
            count
        );
    }

    public static RecipeStackData fromCore(MaterialFormStack stack) {
        return new RecipeStackData(
            ResourceLocation.parse(stack.variant().materialId().toString()),
            ResourceLocation.parse(stack.variant().formId().toString()),
            Math.toIntExact(stack.itemCount())
        );
    }
}
