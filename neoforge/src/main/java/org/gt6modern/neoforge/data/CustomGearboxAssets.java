// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.Locale;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.CustomGearboxDefinition;
import org.gt6modern.core.material.MaterialId;

/** Three resources per real custom gearbox, emitted by MachineBlockAssetsProvider only. */
public final class CustomGearboxAssets {
    public static final String TEXTURE_ROOT = "gt6modern:block/machine/gearbox/";
    private CustomGearboxAssets() { }

    public static boolean handles(MachineCatalogEntry entry) {
        return CustomGearboxDefinition.handles(entry);
    }

    public static JsonObject blockstate(ResourceLocation id) {
        var result = new JsonObject(); var variants = new JsonObject(); var model = new JsonObject();
        model.addProperty("model", id.getNamespace() + ":block/" + id.getPath());
        variants.add("", model); result.add("variants", variants); return result;
    }

    public static JsonObject item(ResourceLocation id) {
        var result = new JsonObject();
        result.addProperty("parent", id.getNamespace() + ":block/" + id.getPath());
        return result;
    }

    public static JsonObject model(MachineCatalogEntry entry) {
        if (!handles(entry)) throw new IllegalArgumentException("Not a real custom gearbox: " + entry.id());
        var result = new JsonObject(); var textures = new JsonObject();
        result.addProperty("parent", "minecraft:block/block");
        result.addProperty("render_type", "minecraft:cutout_mipped");
        textures.addProperty("particle", TEXTURE_ROOT + "gearbox");
        // Declare the dynamic installed-gear and axle sprites alongside the empty-box
        // fallback. All are packaged under the vanilla block atlas directory source.
        for (String name : new String[]{"gearbox", "gearbox_axle", "gear", "gear_clockwise", "gear_counterclockwise"}) {
            textures.addProperty(name, TEXTURE_ROOT + name);
        }
        result.add("textures", textures);
        var element = new JsonObject(); var from = new JsonArray(); var to = new JsonArray();
        for (int i = 0; i < 3; i++) { from.add(0); to.add(16); }
        element.add("from", from); element.add("to", to);
        var faces = new JsonObject();
        String argb = String.format(Locale.ROOT, "%08X",
            CompleteMaterialAppearance.require(MaterialId.parse(entry.materialId())).argb());
        for (Direction side : Direction.values()) {
            var face = new JsonObject(); var color = new JsonObject();
            face.addProperty("texture", "#gearbox"); face.addProperty("cullface", side.getName());
            color.addProperty("color", argb); face.add("neoforge_data", color);
            faces.add(side.getName(), face);
        }
        element.add("faces", faces); var elements = new JsonArray(); elements.add(element);
        result.add("elements", elements); return result;
    }
}
