// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.gt6modern.core.Gt6ModernCore;

/**
 * D184: the coloured + overlay cube model shared by the bee blocks that legacy renders as
 * {@code sColoreds[FACES_TBS[aSide]]} over {@code sOverlays[FACES_TBS[aSide]]}.
 *
 * <p>Small stateless factory: the two providers that need this shape
 * ({@link BumbliaryAssetsProvider}, {@link BumbleHiveAssetsProvider}) otherwise would
 * hand-write the same two-element JSON twice. The legacy face triple is per family
 * ({@code top/bottom/sides} for the two bumbliaries, {@code top/bottom/side} for the hive),
 * so the leaf names are parameters and are never normalised.</p>
 */
final class BeeCubeModel {

    private BeeCubeModel() {
    }

    /**
     * @param dir    repository texture directory under {@code textures/block/machine}, e.g.
     *               {@code tools/bumbliary}
     * @param top    leaf name of the up texture
     * @param bottom leaf name of the down texture
     * @param side   leaf name of the four lateral textures
     */
    static JsonObject coloredOverlayCube(String dir, String top, String bottom, String side) {
        String base = Gt6ModernCore.MOD_ID + ":block/machine/" + dir + "/";
        JsonObject root = new JsonObject();
        // The three BlockItems delegate straight to this model (models/item/<id>.json has
        // parent models/block/<id>.json), so the root has to keep the standard block display
        // transforms. A model with `elements` but no parent inherits NOTHING, and the item
        // then renders untransformed in the GUI, on the ground, in the hand and in item
        // frames. The previous cube_bottom_top parent supplied those; minecraft:block/block
        // supplies exactly the same set without contributing any elements of its own.
        root.addProperty("parent", "minecraft:block/block");
        root.addProperty("render_type", "minecraft:cutout_mipped");
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", base + "colored/" + side);
        textures.addProperty("bottom", base + "colored/" + bottom);
        textures.addProperty("top", base + "colored/" + top);
        textures.addProperty("side", base + "colored/" + side);
        textures.addProperty("overlay_bottom", base + "overlay/" + bottom);
        textures.addProperty("overlay_top", base + "overlay/" + top);
        textures.addProperty("overlay_side", base + "overlay/" + side);
        root.add("textures", textures);

        JsonArray elements = new JsonArray();
        for (boolean overlay : new boolean[]{false, true}) {
            JsonObject element = new JsonObject();
            JsonArray from = new JsonArray();
            JsonArray to = new JsonArray();
            for (int axis = 0; axis < 3; axis++) {
                from.add(0);
                to.add(16);
            }
            element.add("from", from);
            element.add("to", to);
            JsonObject faces = new JsonObject();
            for (String face : new String[]{"down", "up", "north", "south", "west", "east"}) {
                String leaf = face.equals("down") ? "bottom" : face.equals("up") ? "top" : "side";
                JsonObject entry = new JsonObject();
                entry.addProperty("texture",
                    "#" + (overlay ? "overlay_" : "") + leaf);
                entry.addProperty("cullface", face);
                faces.add(face, entry);
            }
            element.add("faces", faces);
            elements.add(element);
        }
        root.add("elements", elements);
        return root;
    }
}
