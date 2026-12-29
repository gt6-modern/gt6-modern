// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.Direction;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.neoforge.machine.CrusherVisualState;
import org.gt6modern.neoforge.machine.SteamEngineVisualState;

/** Generates static layered machine models for facing and server-owned state variants. */
public final class MachineStateModelProvider implements DataProvider {
    private static final String BRONZE_COLOR = StarterMaterialTextureCatalog
        .profile(StarterMaterials.BRONZE)
        .renderColorHex();

    private final PackOutput output;

    public MachineStateModelProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        for (CrusherVisualState state : CrusherVisualState.values()) {
            writes.add(DataProvider.saveStable(
                cache,
                crusherModel(state),
                blockModelPath("kinetic_crusher_" + state.getSerializedName())
            ));
        }
        for (SteamEngineVisualState state : SteamEngineVisualState.values()) {
            writes.add(DataProvider.saveStable(
                cache,
                steamEngineModel(state),
                blockModelPath("bronze_steam_engine_" + state.getSerializedName())
            ));
        }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Static machine state models: " + Gt6ModernCore.MOD_ID;
    }

    private static JsonObject crusherModel(CrusherVisualState state) {
        Map<Direction, String> faces = new EnumMap<>(Direction.class);
        faces.put(Direction.DOWN, "bottom");
        faces.put(Direction.UP, "top");
        faces.put(Direction.NORTH, "front");
        faces.put(Direction.SOUTH, "back");
        faces.put(Direction.WEST, "left");
        faces.put(Direction.EAST, "right");

        String overlayDirectory = switch (state) {
            case IDLE -> "overlay";
            case PROCESSING -> "overlay_active";
            case OUTPUT_BLOCKED -> "overlay_running";
        };
        JsonObject textures = layeredTextures(
            "machine/crusher/colored/",
            "machine/crusher/" + overlayDirectory + "/",
            "front",
            faces
        );

        JsonArray elements = new JsonArray();
        elements.add(layeredCubeElement("base", BRONZE_COLOR));
        elements.add(layeredCubeElement("overlay", null));
        return model(textures, elements);
    }

    private static JsonObject steamEngineModel(SteamEngineVisualState state) {
        Map<Direction, String> faces = new EnumMap<>(Direction.class);
        faces.put(Direction.NORTH, "front");
        faces.put(Direction.SOUTH, "back");
        faces.put(Direction.DOWN, "side");
        faces.put(Direction.UP, "side");
        faces.put(Direction.WEST, "side");
        faces.put(Direction.EAST, "side");

        JsonObject textures = layeredTextures(
            "machine/bronze_steam_engine/colored/",
            "machine/bronze_steam_engine/overlay/",
            "side",
            faces
        );
        textures.addProperty(
            "status_base",
            texture("machine/bronze_steam_engine/colored/engine_hull")
        );
        textures.addProperty(
            "status_overlay",
            texture("machine/bronze_steam_engine/overlay/engine_hull")
        );

        JsonArray elements = new JsonArray();
        elements.add(layeredCubeElement("base", BRONZE_COLOR));
        elements.add(layeredCubeElement("overlay", null));
        elements.add(frontStatusElement(-0.04, -0.03, "#status_base", statusColor(state)));
        elements.add(frontStatusElement(-0.05, -0.04, "#status_overlay", null));
        return model(textures, elements);
    }

    private static JsonObject layeredTextures(
        String baseDirectory,
        String overlayDirectory,
        String particle,
        Map<Direction, String> faces
    ) {
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", texture(baseDirectory + particle));
        for (Map.Entry<Direction, String> face : faces.entrySet()) {
            textures.addProperty(
                "base_" + face.getKey().getName(),
                texture(baseDirectory + face.getValue())
            );
            textures.addProperty(
                "overlay_" + face.getKey().getName(),
                texture(overlayDirectory + face.getValue())
            );
        }
        return textures;
    }

    private static JsonObject layeredCubeElement(String texturePrefix, String color) {
        JsonObject faces = new JsonObject();
        for (Direction direction : Direction.values()) {
            JsonObject face = new JsonObject();
            face.addProperty("texture", "#" + texturePrefix + "_" + direction.getName());
            face.addProperty("cullface", direction.getName());
            addColor(face, color);
            faces.add(direction.getName(), face);
        }

        JsonObject element = new JsonObject();
        element.add("from", coordinates(0, 0, 0));
        element.add("to", coordinates(16, 16, 16));
        element.add("faces", faces);
        return element;
    }

    private static JsonObject frontStatusElement(
        double fromZ,
        double toZ,
        String texture,
        String color
    ) {
        JsonObject face = new JsonObject();
        face.addProperty("texture", texture);
        face.addProperty("cullface", Direction.NORTH.getName());
        face.add("uv", coordinates(0, 0, 16, 16));
        addColor(face, color);

        JsonObject faces = new JsonObject();
        faces.add(Direction.NORTH.getName(), face);
        JsonObject element = new JsonObject();
        element.add("from", coordinates(4, 4, fromZ));
        element.add("to", coordinates(12, 12, toZ));
        element.add("faces", faces);
        return element;
    }

    private static String statusColor(SteamEngineVisualState state) {
        return switch (state) {
            case STOPPED -> "FF555555";
            case READY -> "FF0000FF";
            case RUNNING -> "FF00FF00";
        };
    }

    private static void addColor(JsonObject face, String color) {
        if (color == null) {
            return;
        }
        JsonObject neoForgeData = new JsonObject();
        neoForgeData.addProperty("color", color);
        face.add("neoforge_data", neoForgeData);
    }

    private static JsonObject model(JsonObject textures, JsonArray elements) {
        JsonObject model = new JsonObject();
        model.addProperty("parent", "minecraft:block/block");
        model.addProperty("render_type", "minecraft:cutout_mipped");
        model.add("textures", textures);
        model.add("elements", elements);
        return model;
    }

    private static String texture(String path) {
        return Gt6ModernCore.MOD_ID + ":block/" + path;
    }

    private static JsonArray coordinates(Number... values) {
        JsonArray coordinates = new JsonArray();
        for (Number value : values) {
            coordinates.add(value);
        }
        return coordinates;
    }

    private Path blockModelPath(String modelName) {
        return output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve(Gt6ModernCore.MOD_ID)
            .resolve("models")
            .resolve("block")
            .resolve(modelName + ".json");
    }
}
