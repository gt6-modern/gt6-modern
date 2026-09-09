// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.generators.CustomLoaderBuilder;
import net.neoforged.neoforge.client.model.generators.ModelBuilder;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/** Datagen entry point for component-backed item and placed-block models. */
public final class MaterialFormModelBuilder<T extends ModelBuilder<T>> extends CustomLoaderBuilder<T> {
    private String form;
    private boolean block;

    public MaterialFormModelBuilder(T parent, ExistingFileHelper files) {
        super(ResourceLocation.fromNamespaceAndPath("gt6modern", "material_form"), parent, files, false);
    }

    public MaterialFormModelBuilder<T> form(String form, boolean block) {
        this.form = form;
        this.block = block;
        return this;
    }

    @Override
    public JsonObject toJson(JsonObject json) {
        if (form == null) throw new IllegalStateException("Material form model has no form");
        json.addProperty("form", form);
        json.addProperty("block", block);
        return super.toJson(json);
    }
}
