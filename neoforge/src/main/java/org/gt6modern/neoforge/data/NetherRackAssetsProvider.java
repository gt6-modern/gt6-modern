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
                modelJson(texture(payload), endTexture(payload)),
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

    /**
     * D185: the rack is a low-profile cube, so a {@code cube_column} source block
     * (basalt, ancient debris) needs its end texture on {@code up}/{@code down}
     * and its side texture elsewhere. {@code minecraft:block/basalt} and
     * {@code minecraft:block/ancient_debris} do not exist in 1.21.1 — referencing
     * them produced a magenta low-profile rack that only a client could report.
     *
     * @param side {@code all} texture, or the side texture of a column host
     * @param end  {@code up}/{@code down} texture; {@code null} means "same as side"
     */
    static JsonObject modelJson(String side, String end) {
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
        for (String direction : List.of("down", "up", "north", "south", "west", "east")) {
            JsonObject face = new JsonObject();
            boolean vertical = direction.equals("up") || direction.equals("down");
            face.addProperty(
                "texture", end != null && vertical ? "#end" : "#all");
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

    /** Side (and {@code all}) texture for the payload. */
    private static String texture(NetherRackPayload payload) {
        return switch (payload) {
            case NETHER_QUARTZ_GEM -> "minecraft:block/nether_quartz_ore";
            case GLOWSTONE_GEM -> "minecraft:block/glowstone";
            case ANCIENT_DEBRIS_RAW_ORE, ANCIENT_DEBRIS_ROCK ->
                "minecraft:block/ancient_debris_side";
            case OBSIDIAN_ROCK -> "minecraft:block/obsidian";
            case GLOOMSTONE_GEM -> "minecraft:block/soul_sand";
            case BASALT_ROCK -> "minecraft:block/basalt_side";
            case BLACKSTONE_ROCK -> "minecraft:block/blackstone";
            case FLINT -> "minecraft:block/deepslate";
            case EMPTY -> "minecraft:block/netherrack";
        };
    }

    /**
     * {@code up}/{@code down} texture for a {@code cube_column} host, or
     * {@code null} when the source block is {@code cube_all} and one texture
     * covers every face.
     */
    private static String endTexture(NetherRackPayload payload) {
        return switch (payload) {
            case ANCIENT_DEBRIS_RAW_ORE, ANCIENT_DEBRIS_ROCK ->
                "minecraft:block/ancient_debris_top";
            case BASALT_ROCK -> "minecraft:block/basalt_top";
            default -> null;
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
