// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.nio.file.Path;
import net.minecraft.core.Direction;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * P12-H02 C1-second (T-H02-20): replaces the iron placeholder for the
 * {@code form_ore_<host>} catalog form blocks with the established host-aware
 * ore presentation (vanilla stone-family host + untinted GT6 ore mask, D136).
 */
public final class FormOreHostModelProvider implements DataProvider {
    private final PackOutput output;

    public FormOreHostModelProvider(PackOutput output) {
        this.output = output;
    }

    /** Catalog form block ids owned by this provider. */
    public static List<String> ownedFormOreBlocks() {
        List<String> owned = new ArrayList<>();
        Gt6Blocks.catalogFormBlocks().keySet().stream()
            .map(ResourceLocation::getPath)
            .filter(FormOreHostCatalog::isFormOreBlock)
            .sorted()
            .forEach(owned::add);
        return owned;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        for (String id : ownedFormOreBlocks()) {
            writes.add(DataProvider.saveStable(
                cache, oreModel(FormOreHostCatalog.hostTextures(id)), blockModelPath(id)
            ));
        }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Form ore host models: " + Gt6ModernCore.MOD_ID;
    }

    /**
     * D185: the host cube carries the vanilla host's own face split. A
     * {@code cube_column} host (basalt, ancient debris) has separate end and side
     * textures and no single {@code block/<name>} texture; collapsing it to one
     * name produced a missing-texture model. {@code cube_all} hosts get the same
     * name on every face, so their models are byte-identical to before.
     */
    private static JsonObject oreModel(FormOreHostCatalog.HostTextures host) {
        boolean column = !host.end().equals(host.side());
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", host.particle());
        textures.addProperty("host", host.side());
        if (column) {
            // Only a genuine cube_column host needs the second slot; keeping it out
            // of cube_all models leaves every existing generated model byte-identical.
            textures.addProperty("host_end", host.end());
        }
        textures.addProperty("ore", FormOreHostCatalog.ORE_MASK_TEXTURE);

        JsonArray elements = new JsonArray();
        elements.add(cubeElement("#host", column));
        elements.add(cubeElement("#ore", false));

        JsonObject model = new JsonObject();
        model.addProperty("parent", "minecraft:block/block");
        model.addProperty("render_type", "minecraft:cutout_mipped");
        model.add("textures", textures);
        model.add("elements", elements);
        return model;
    }

    /**
     * A full cube whose {@code up}/{@code down} faces draw {@code texture + "_end"}
     * when {@code column} is set (a {@code cube_column} host), otherwise the same
     * {@code texture} on all six faces (a {@code cube_all} host / the ore mask).
     */
    private static JsonObject cubeElement(String texture, boolean column) {
        JsonObject faces = new JsonObject();
        for (Direction direction : Direction.values()) {
            JsonObject face = new JsonObject();
            boolean vertical = direction == Direction.UP || direction == Direction.DOWN;
            face.addProperty(
                "texture", column && vertical ? texture + "_end" : texture);
            face.addProperty("cullface", direction.getName());
            faces.add(direction.getName(), face);
        }
        JsonObject element = new JsonObject();
        element.add("from", coordinates(0, 0, 0));
        element.add("to", coordinates(16, 16, 16));
        element.add("faces", faces);
        return element;
    }

    private static JsonArray coordinates(int x, int y, int z) {
        JsonArray coordinates = new JsonArray();
        coordinates.add(x);
        coordinates.add(y);
        coordinates.add(z);
        return coordinates;
    }

    private Path blockModelPath(String id) {
        return output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve(Gt6ModernCore.MOD_ID)
            .resolve("models")
            .resolve("block")
            .resolve(id + ".json");
    }

    private Path itemModelPath(String id) {
        return output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve(Gt6ModernCore.MOD_ID)
            .resolve("models")
            .resolve("item")
            .resolve(id + ".json");
    }
}
