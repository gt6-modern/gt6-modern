// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.machine.MachineCatalogEntry;

/** Source-faithful seven-pass model definitions for the five fixed Mortar designs. */
final class MortarBlockAssets {
    private static final String MORTAR_CLASS = "MultiTileEntityMortar";
    private static final String TEXTURE_ROOT =
        "gt6modern:block/legacy/machines/tools/mortar/colored/";
    private static final Set<Integer> SUPPORTED_IDS = Set.of(32735, 32094, 32075, 32076, 32089);
    private static final Map<Integer, String> PESTLE_TEXTURES = Map.of(
        32735, "pestle_steel",
        32094, "pestle_netherite",
        32075, "pestle_sapphire",
        32076, "pestle_diamond",
        32089, "pestle_amethyst"
    );

    private MortarBlockAssets() {}

    static boolean supports(MachineCatalogEntry entry) {
        return entry != null && MORTAR_CLASS.equals(entry.legacyClass())
            && SUPPORTED_IDS.contains(entry.legacyId());
    }

    static JsonObject blockModel(MachineCatalogEntry entry) {
        if (!supports(entry)) {
            throw new IllegalArgumentException("Unsupported Mortar catalog entry: " + entry);
        }

        JsonObject textures = new JsonObject();
        textures.addProperty("sides", TEXTURE_ROOT + "body_sides");
        textures.addProperty("insides", TEXTURE_ROOT + "body_insides");
        textures.addProperty("top", TEXTURE_ROOT + "body_top");
        textures.addProperty("bottom", TEXTURE_ROOT + "body_bottom");
        textures.addProperty("pestle", TEXTURE_ROOT + PESTLE_TEXTURES.get(entry.legacyId()));
        textures.addProperty("recipe_corner", TEXTURE_ROOT + "recipe_corner_nei");
        textures.addProperty("particle", TEXTURE_ROOT + "body_sides");

        JsonArray elements = new JsonArray();
        elements.add(element(2, 0, 2, 4, 6, 14,
            "east", "#insides", "west", "#sides", "up", "#top"));
        elements.add(element(2, 0, 2, 14, 6, 4,
            "south", "#insides", "north", "#sides", "up", "#top"));
        elements.add(element(12, 0, 2, 14, 6, 14,
            "west", "#insides", "east", "#sides", "up", "#top"));
        elements.add(element(2, 0, 12, 14, 6, 14,
            "north", "#insides", "south", "#sides", "up", "#top"));
        elements.add(element(2, 0, 2, 14, 1, 14,
            "up", "#top", "down", "#bottom"));
        elements.add(element(6, 0, 6, 10, 9, 10,
            "up", "#pestle", "north", "#pestle", "south", "#pestle",
            "west", "#pestle", "east", "#pestle"));
        JsonObject recipeCorner = element(2, 0, 2, 4, 6.016, 4,
            "up", "#recipe_corner");
        recipeCorner.addProperty("shade", false);
        elements.add(recipeCorner);

        JsonObject root = new JsonObject();
        root.addProperty("ambientocclusion", true);
        root.add("textures", textures);
        root.add("elements", elements);
        return root;
    }

    private static JsonObject element(double fromX, double fromY, double fromZ,
            double toX, double toY, double toZ, String... facesAndTextures) {
        JsonObject element = new JsonObject();
        element.add("from", vector(fromX, fromY, fromZ));
        element.add("to", vector(toX, toY, toZ));
        JsonObject faces = new JsonObject();
        for (int index = 0; index < facesAndTextures.length; index += 2) {
            JsonObject face = new JsonObject();
            face.add("uv", vector(0, 0, 16, 16));
            face.addProperty("texture", facesAndTextures[index + 1]);
            faces.add(facesAndTextures[index], face);
        }
        element.add("faces", faces);
        return element;
    }

    private static JsonArray vector(double... values) {
        JsonArray vector = new JsonArray();
        for (double value : values) vector.add(value);
        return vector;
    }
}
