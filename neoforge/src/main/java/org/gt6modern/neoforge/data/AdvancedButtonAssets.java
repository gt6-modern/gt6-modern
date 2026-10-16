// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

/** Six physical orientations; designs and glow are model data, never blockstate properties. */
public final class AdvancedButtonAssets {
    private AdvancedButtonAssets() { }
    public static JsonObject blockstate(ResourceLocation id) {
        var variants = new JsonObject();
        for (Direction facing : Direction.values()) {
            var variant = new JsonObject();
            variant.addProperty("model", id.getNamespace() + ":block/" + id.getPath() + "_" + facing.getName());
            variants.add("button_facing=" + facing.getName(), variant);
        }
        var result = new JsonObject(); result.add("variants", variants); return result;
    }
    public static JsonObject model(Direction facing) {
        var result = new JsonObject(); result.addProperty("parent", "minecraft:block/block");
        result.addProperty("render_type", "minecraft:cutout");
        var textures = new JsonObject();
        String root = "gt6modern:block/machine/advanced_button/0/0/";
        textures.addProperty("particle", root + "colored_off");
        var elements = new JsonArray();
        int layerIndex = 0;
        for (String layer : new String[]{"colored", "overlay", "glowing", "glowverlay"}) {
            textures.addProperty(layer, root + layer + "_off");
            var element = new JsonObject();
            var from = new JsonArray(); var to = new JsonArray();
            for (Direction.Axis axis : Direction.Axis.values()) {
                boolean parallel = facing.getAxis() == axis;
                int min = parallel ? (facing.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? 14 : 0) : 4;
                from.add(min); to.add(min + (parallel ? 2 : 8));
            }
            element.add("from", from); element.add("to", to);
            var faces = new JsonObject();
            for (Direction side : Direction.values()) {
                var face = new JsonObject(); face.addProperty("texture", "#" + layer);
                if (layerIndex % 2 == 0) face.addProperty("tintindex", 0);
                if (side == Direction.DOWN) {
                    // Legacy ITexture.renderFixedNegativeYFacing maps z=max to v=min.
                    // Vanilla's implicit DOWN UV instead uses 16-maxZ and 16-minZ.
                    var uv = new JsonArray();
                    uv.add(from.get(0).getAsInt()); uv.add(from.get(2).getAsInt());
                    uv.add(to.get(0).getAsInt()); uv.add(to.get(2).getAsInt());
                    face.add("uv", uv);
                }
                faces.add(side.getName(), face);
            }
            element.add("faces", faces); elements.add(element); layerIndex++;
        }
        result.add("textures", textures); result.add("elements", elements); return result;
    }
}
