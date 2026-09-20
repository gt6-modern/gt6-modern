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
                cache, oreModel(FormOreHostCatalog.hostTexture(id)), blockModelPath(id)
            ));
        }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Form ore host models: " + Gt6ModernCore.MOD_ID;
    }

    private static JsonObject oreModel(String host) {
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", host);
        textures.addProperty("host", host);
        textures.addProperty("ore", FormOreHostCatalog.ORE_MASK_TEXTURE);

        JsonArray elements = new JsonArray();
        elements.add(cubeElement("#host"));
        elements.add(cubeElement("#ore"));

        JsonObject model = new JsonObject();
        model.addProperty("parent", "minecraft:block/block");
        model.addProperty("render_type", "minecraft:cutout_mipped");
        model.add("textures", textures);
        model.add("elements", elements);
        return model;
    }

    private static JsonObject cubeElement(String texture) {
        JsonObject faces = new JsonObject();
        for (Direction direction : Direction.values()) {
            JsonObject face = new JsonObject();
            face.addProperty("texture", texture);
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
