// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.worldgen.SurfaceRockPayload;

/** Generates the blockstate and low-profile models for the four reviewed rock payloads. */
public final class SurfaceRockAssetsProvider implements DataProvider {
    private static final String BLOCK_PATH = "surface_rock";
    private static final String STONE_LAYER_INDICATOR_PATH =
        "stone_layer_indicator_rock";

    private final PackOutput output;

    public SurfaceRockAssetsProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        writes.add(DataProvider.saveStable(cache, blockstateJson(), blockstatePath()));
        writes.add(DataProvider.saveStable(
            cache,
            stoneLayerIndicatorBlockstateJson(),
            stoneLayerIndicatorBlockstatePath()
        ));
        for (SurfaceRockPayload payload : SurfaceRockPayload.values()) {
            writes.add(DataProvider.saveStable(
                cache,
                modelJson(texture(payload)),
                blockModelPath(payload)
            ));
        }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Surface-rock block assets: " + Gt6ModernCore.MOD_ID;
    }

    static JsonObject blockstateJson() {
        JsonObject variants = new JsonObject();
        for (SurfaceRockPayload payload : SurfaceRockPayload.values()) {
            JsonObject variant = new JsonObject();
            variant.addProperty(
                "model",
                Gt6ModernCore.MOD_ID + ":block/" + modelName(payload)
            );
            variants.add("variant=" + payload.serializedName(), variant);
        }
        JsonObject root = new JsonObject();
        root.add("variants", variants);
        return root;
    }

    static JsonObject modelJson(String texture) {
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", texture);
        textures.addProperty("all", texture);

        JsonObject element = new JsonObject();
        element.add("from", vector(4, 0, 4));
        element.add("to", vector(12, 4, 12));
        JsonObject faces = new JsonObject();
        for (String direction : List.of("down", "up", "north", "south", "west", "east")) {
            JsonObject face = new JsonObject();
            face.addProperty("texture", "#all");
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

    static JsonObject stoneLayerIndicatorBlockstateJson() {
        JsonObject variant = new JsonObject();
        // Reuse the existing generic rock geometry. Exact material identity
        // belongs to the persisted rock_gt payload rather than a closed model enum.
        variant.addProperty(
            "model",
            Gt6ModernCore.MOD_ID + ":block/surface_rock_stone_rock"
        );
        JsonObject variants = new JsonObject();
        variants.add("", variant);
        JsonObject root = new JsonObject();
        root.add("variants", variants);
        return root;
    }

    private static JsonArray vector(int x, int y, int z) {
        JsonArray vector = new JsonArray();
        vector.add(x);
        vector.add(y);
        vector.add(z);
        return vector;
    }

    private static String texture(SurfaceRockPayload payload) {
        return switch (payload) {
            case STONE_ROCK -> "minecraft:block/stone";
            case FLINT -> "minecraft:block/deepslate";
            case METEORIC_IRON_ROCK -> "minecraft:block/iron_ore";
            case METEORIC_IRON_RAW_ORE -> "minecraft:block/raw_iron_block";
        };
    }

    private static String modelName(SurfaceRockPayload payload) {
        return BLOCK_PATH + "_" + payload.serializedName();
    }

    private Path blockstatePath() {
        return output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve(Gt6ModernCore.MOD_ID)
            .resolve("blockstates")
            .resolve(BLOCK_PATH + ".json");
    }

    private Path blockModelPath(SurfaceRockPayload payload) {
        return output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve(Gt6ModernCore.MOD_ID)
            .resolve("models/block")
            .resolve(modelName(payload) + ".json");
    }

    private Path stoneLayerIndicatorBlockstatePath() {
        return output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve(Gt6ModernCore.MOD_ID)
            .resolve("blockstates")
            .resolve(STONE_LAYER_INDICATOR_PATH + ".json");
    }
}
