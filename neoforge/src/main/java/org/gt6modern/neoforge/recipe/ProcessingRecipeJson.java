// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.form.MaterialFormRegistry;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.MaterialRegistry;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.recipe.ProcessingRecipe;

/** Strict JSON codec adapter with resource-aware error messages. */
public final class ProcessingRecipeJson {
    private ProcessingRecipeJson() {
    }

    public static ProcessingRecipe decode(ResourceLocation resourceId, JsonElement json) {
        return decode(
            resourceId,
            json,
            StarterMaterials.createRegistry(),
            StarterMaterialForms.createRegistry()
        );
    }

    static ProcessingRecipe decode(
        ResourceLocation resourceId,
        JsonElement json,
        MaterialRegistry materials,
        MaterialFormRegistry forms
    ) {
        try {
            ProcessingRecipeData data = ProcessingRecipeData.CODEC
                .parse(JsonOps.INSTANCE, json)
                .getOrThrow(message -> new IllegalArgumentException(message));
            return data.toCore(resourceId, materials, forms);
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException(
                "Invalid GT6 Modern processing recipe " + resourceId + ": "
                    + exception.getMessage(),
                exception
            );
        }
    }

    public static JsonElement encode(ProcessingRecipe recipe) {
        return ProcessingRecipeData.CODEC
            .encodeStart(JsonOps.INSTANCE, ProcessingRecipeData.fromCore(recipe))
            .getOrThrow(message -> new IllegalArgumentException(
                "Cannot encode GT6 Modern processing recipe " + recipe.id() + ": " + message
            ));
    }
}
