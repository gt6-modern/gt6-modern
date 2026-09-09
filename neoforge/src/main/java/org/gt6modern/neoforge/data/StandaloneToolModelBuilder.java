// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.generators.CustomLoaderBuilder;
import net.neoforged.neoforge.client.model.generators.ModelBuilder;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public final class StandaloneToolModelBuilder<T extends ModelBuilder<T>> extends CustomLoaderBuilder<T> {
    private String tool;

    public StandaloneToolModelBuilder(T parent, ExistingFileHelper files) {
        super(ResourceLocation.fromNamespaceAndPath("gt6modern", "standalone_tool"), parent, files, false);
    }

    public StandaloneToolModelBuilder<T> tool(String tool) {
        StandaloneToolVisuals.require(tool);
        this.tool = tool;
        return this;
    }

    @Override
    public JsonObject toJson(JsonObject json) {
        if (tool == null) throw new IllegalStateException("Tool model lacks its source identity");
        json.addProperty("tool", tool);
        return super.toJson(json);
    }
}
