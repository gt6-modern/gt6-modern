// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.Gt6ModernCore;

/**
 * One copy of the low-profile indicator block assets: the 4..12 x 0..4 x 4..12
 * single-element model and the resource-pack paths that carry it. The surface rock
 * and nether rack providers used to hand-write this JSON twice (issue #293).
 */
final class IndicatorBlockAssets {
    private static final List<String> FACES =
        List.of("down", "up", "north", "south", "west", "east");

    private IndicatorBlockAssets() {
    }

    /**
     * Low-profile cube. {@code end} is the up/down texture of a cube_column host;
     * {@code null} means one texture covers every face.
     */
    static JsonObject lowProfileModel(String side, String end) {
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", side);
        textures.addProperty("all", side);
        if (end != null) {
            textures.addProperty("end", end);
        }

        JsonObject element = new JsonObject();
        element.add("from", vector(4, 0, 4));
        element.add("to", vector(12, 4, 12));
        JsonObject faces = new JsonObject();
        for (String direction : FACES) {
            JsonObject face = new JsonObject();
            boolean vertical = direction.equals("up") || direction.equals("down");
            face.addProperty("texture", end != null && vertical ? "#end" : "#all");
            faces.add(direction, face);
        }
        element.add("faces", faces);

        JsonArray elements = new JsonArray();
        elements.add(element);
        JsonObject root = new JsonObject();
        root.addProperty("parent", "minecraft:block/block");
        root.addProperty("ambientocclusion", false);
        root.add("textures", textures);
        root.add("elements", elements);
        return root;
    }

    static JsonArray vector(int x, int y, int z) {
        JsonArray vector = new JsonArray();
        vector.add(x);
        vector.add(y);
        vector.add(z);
        return vector;
    }

    static Path blockstatePath(PackOutput output, String blockPath) {
        return output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve(Gt6ModernCore.MOD_ID)
            .resolve("blockstates")
            .resolve(blockPath + ".json");
    }

    static Path blockModelPath(PackOutput output, String modelName) {
        return output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve(Gt6ModernCore.MOD_ID)
            .resolve("models/block")
            .resolve(modelName + ".json");
    }
}
