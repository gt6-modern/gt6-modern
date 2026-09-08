// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * Catalog-driven blockstate/block-model/item-model generation for every T127E machine
 * block, including the '/' paths inside the registry id (e.g. machine/autotool/15001).
 */
public final class MachineBlockAssetsProvider implements DataProvider {
    private static final String PLACEHOLDER_TEXTURE = "minecraft:block/iron_block";

    private final PackOutput output;

    public MachineBlockAssetsProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        MachineCatalog catalog = MachineCatalog.loadDefault();
        for (MachineCatalogEntry entry : catalog.entries()) {
            if (Gt6Blocks.isTreeHole(entry) || Gt6Blocks.isSapBag(entry)) continue; // Specialized CC0 tree geometry provider.
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path()
            );
            String path = id.getPath(); // e.g. machine/autotool/15001
            writes.add(DataProvider.saveStable(
                cache,
                blockstateJson(id),
                output.getOutputFolder(net.minecraft.data.PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID)
                    .resolve("blockstates").resolve(path + ".json")
            ));
            writes.add(DataProvider.saveStable(
                cache,
                Gt6Blocks.isMeasuringPot(entry) ? measuringPotJson() : cubeAllJson(),
                output.getOutputFolder(net.minecraft.data.PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID)
                    .resolve("models/block").resolve(path + ".json")
            ));
            writes.add(DataProvider.saveStable(
                cache,
                itemJson(id),
                output.getOutputFolder(net.minecraft.data.PackOutput.Target.RESOURCE_PACK).resolve(Gt6ModernCore.MOD_ID)
                    .resolve("models/item").resolve(path + ".json")
            ));
        }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Machine block assets: " + Gt6ModernCore.MOD_ID;
    }

    static JsonObject blockstateJson(ResourceLocation id) {
        JsonObject root = new JsonObject();
        JsonObject variants = new JsonObject();
        JsonObject variant = new JsonObject();
        variant.addProperty("model", Gt6ModernCore.MOD_ID + ":block/" + id.getPath());
        variants.add("", variant); // default variant applies to every FACING state
        root.add("variants", variants);
        return root;
    }

    private static JsonObject cubeAllJson() {
        JsonObject textures = new JsonObject();
        textures.addProperty("all", PLACEHOLDER_TEXTURE);
        JsonObject root = new JsonObject();
        root.add("parent", new com.google.gson.JsonPrimitive("minecraft:block/cube_all"));
        root.add("textures", textures);
        return root;
    }

    private static JsonObject measuringPotJson() {
        JsonObject textures = new JsonObject();
        textures.addProperty("all", PLACEHOLDER_TEXTURE);
        JsonObject element = new JsonObject();
        JsonArray from = new JsonArray(); from.add(4); from.add(0); from.add(4);
        JsonArray to = new JsonArray(); to.add(12); to.add(8); to.add(12);
        element.add("from", from); element.add("to", to);
        JsonObject faces = new JsonObject();
        for (String face : List.of("down", "up", "north", "south", "west", "east")) {
            JsonObject faceValue = new JsonObject(); faceValue.addProperty("texture", "#all");
            faces.add(face, faceValue);
        }
        element.add("faces", faces);
        JsonArray elements = new JsonArray(); elements.add(element);
        JsonObject root = new JsonObject(); root.add("textures", textures); root.add("elements", elements);
        return root;
    }

    private static JsonObject itemJson(ResourceLocation id) {
        JsonObject root = new JsonObject();
        root.add("parent", new com.google.gson.JsonPrimitive(
            Gt6ModernCore.MOD_ID + ":block/" + id.getPath()
        ));
        return root;
    }
}
