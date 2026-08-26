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
import org.gt6modern.core.worldgen.NetherRackPayload;

/**
 * T127G-W-I3b (D102): generates the blockstate and low-profile models for the
 * reviewed Nether surface-rack payloads (decorative, R6 boundary / D098).
 */
public final class NetherRackAssetsProvider implements DataProvider {
    private static final String BLOCK_PATH = "nether_rock_indicator";

    private final PackOutput output;

    public NetherRackAssetsProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        writes.add(DataProvider.saveStable(cache, blockstateJson(), blockstatePath()));
        for (NetherRackPayload payload : NetherRackPayload.values()) {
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
        return "Nether-rack block assets: " + Gt6ModernCore.MOD_ID;
    }

    static JsonObject blockstateJson() {
        JsonObject variants = new JsonObject();
        for (NetherRackPayload payload : NetherRackPayload.values()) {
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

    private static JsonArray vector(int x, int y, int z) {
        JsonArray vector = new JsonArray();
        vector.add(x);
        vector.add(y);
        vector.add(z);
        return vector;
    }

    private static String texture(NetherRackPayload payload) {
        return switch (payload) {
            case NETHER_QUARTZ_GEM -> "minecraft:block/nether_quartz_ore";
            case GLOWSTONE_GEM -> "minecraft:block/glowstone";
            case ANCIENT_DEBRIS_RAW_ORE, ANCIENT_DEBRIS_ROCK -> "minecraft:block/ancient_debris";
            case OBSIDIAN_ROCK -> "minecraft:block/obsidian";
            case GLOOMSTONE_GEM -> "minecraft:block/soul_sand";
            case BASALT_ROCK -> "minecraft:block/basalt";
            case BLACKSTONE_ROCK -> "minecraft:block/blackstone";
            case FLINT -> "minecraft:block/deepslate";
            case EMPTY -> "minecraft:block/netherrack";
        };
    }

    private static String modelName(NetherRackPayload payload) {
        return BLOCK_PATH + "_" + payload.serializedName();
    }

    private Path blockstatePath() {
        return output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve(Gt6ModernCore.MOD_ID)
            .resolve("blockstates")
            .resolve(BLOCK_PATH + ".json");
    }

    private Path blockModelPath(NetherRackPayload payload) {
        return output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve(Gt6ModernCore.MOD_ID)
            .resolve("models/block")
            .resolve(modelName(payload) + ".json");
    }
}
