// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.Direction;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Generates multipart center/arm models for connection-aware transport blocks. */
public final class TransportConnectionModelProvider implements DataProvider {
    private final PackOutput output;

    public TransportConnectionModelProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        for (ResourceLocation id : ownedConnectionPipeIds()) {
            addTransport(
                cache,
                writes,
                id,
                id.equals(Gt6Blocks.BRONZE_FLUID_PIPE_ID)
                    ? "minecraft:block/cut_copper"
                    : "minecraft:block/yellow_terracotta"
            );
        }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    /**
     * ISSUE-182: the only two blockstates this provider owns — the shared
     * single-writer guarantee is locked by
     * {@code TransportPipeBlockstateOwnershipTest}.
     */
    public static List<ResourceLocation> ownedConnectionPipeIds() {
        return List.of(Gt6Blocks.BRONZE_FLUID_PIPE_ID, Gt6Blocks.BRASS_ITEM_PIPE_ID);
    }

    @Override
    public String getName() {
        return "Transport connection models: " + Gt6ModernCore.MOD_ID;
    }

    private void addTransport(
        CachedOutput cache,
        List<CompletableFuture<?>> writes,
        ResourceLocation id,
        String texture
    ) {
        writes.add(DataProvider.saveStable(cache, blockstate(id), blockstatePath(id)));
        writes.add(DataProvider.saveStable(
            cache,
            cuboidModel(texture, 4, 4, 4, 12, 12, 12),
            blockModelPath(id.getPath() + "_center")
        ));
        for (Direction direction : Direction.values()) {
            int[] bounds = armBounds(direction);
            writes.add(DataProvider.saveStable(
                cache,
                cuboidModel(
                    texture,
                    bounds[0], bounds[1], bounds[2],
                    bounds[3], bounds[4], bounds[5]
                ),
                blockModelPath(id.getPath() + "_arm_" + direction.getName())
            ));
        }
        writes.add(DataProvider.saveStable(
            cache,
            cuboidModel(texture, 4, 4, 0, 12, 12, 16),
            blockModelPath(id.getPath())
        ));
        JsonObject itemModel = new JsonObject();
        itemModel.addProperty("parent", id.getNamespace() + ":block/" + id.getPath());
        writes.add(DataProvider.saveStable(cache, itemModel, itemModelPath(id)));
    }

    private JsonObject blockstate(ResourceLocation id) {
        JsonArray multipart = new JsonArray();
        JsonObject center = new JsonObject();
        center.add("apply", modelReference(id.getPath() + "_center"));
        multipart.add(center);
        for (Direction direction : Direction.values()) {
            JsonObject when = new JsonObject();
            when.addProperty(direction.getName(), "true");
            JsonObject part = new JsonObject();
            part.add("when", when);
            part.add("apply", modelReference(
                id.getPath() + "_arm_" + direction.getName()
            ));
            multipart.add(part);

        }
        JsonObject state = new JsonObject();
        state.add("multipart", multipart);
        return state;
    }

    private static JsonObject modelReference(String modelPath) {
        JsonObject apply = new JsonObject();
        apply.addProperty("model", Gt6ModernCore.MOD_ID + ":block/" + modelPath);
        return apply;
    }

    private static JsonObject cuboidModel(
        String texture,
        int fromX,
        int fromY,
        int fromZ,
        int toX,
        int toY,
        int toZ
    ) {
        JsonObject textures = new JsonObject();
        textures.addProperty("all", texture);
        textures.addProperty("particle", texture);
        JsonArray from = coordinates(fromX, fromY, fromZ);
        JsonArray to = coordinates(toX, toY, toZ);
        JsonObject faces = new JsonObject();
        for (Direction direction : Direction.values()) {
            JsonObject face = new JsonObject();
            face.addProperty("texture", "#all");
            faces.add(direction.getName(), face);
        }
        JsonObject element = new JsonObject();
        element.add("from", from);
        element.add("to", to);
        element.add("faces", faces);
        JsonArray elements = new JsonArray();
        elements.add(element);
        JsonObject model = new JsonObject();
        model.addProperty("parent", "minecraft:block/block");
        model.addProperty("ambientocclusion", false);
        model.add("textures", textures);
        model.add("elements", elements);
        return model;
    }

    private static JsonArray coordinates(int x, int y, int z) {
        JsonArray coordinates = new JsonArray();
        coordinates.add(x);
        coordinates.add(y);
        coordinates.add(z);
        return coordinates;
    }

    private static int[] armBounds(Direction direction) {
        return switch (direction) {
            case DOWN -> new int[] {4, 0, 4, 12, 4, 12};
            case UP -> new int[] {4, 12, 4, 12, 16, 12};
            case NORTH -> new int[] {4, 4, 0, 12, 12, 4};
            case SOUTH -> new int[] {4, 4, 12, 12, 12, 16};
            case WEST -> new int[] {0, 4, 4, 4, 12, 12};
            case EAST -> new int[] {12, 4, 4, 16, 12, 12};
        };
    }

    private Path blockstatePath(ResourceLocation id) {
        return output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve(id.getNamespace())
            .resolve("blockstates")
            .resolve(id.getPath() + ".json");
    }

    private Path blockModelPath(String path) {
        return output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve(Gt6ModernCore.MOD_ID)
            .resolve("models")
            .resolve("block")
            .resolve(path + ".json");
    }

    private Path itemModelPath(ResourceLocation id) {
        return output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve(id.getNamespace())
            .resolve("models")
            .resolve("item")
            .resolve(id.getPath() + ".json");
    }
}
