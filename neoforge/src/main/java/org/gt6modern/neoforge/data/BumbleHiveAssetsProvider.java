// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.Gt6ModernCore;

/** Generates the blockstate, block model and item model for the bumble hive. */
public final class BumbleHiveAssetsProvider implements DataProvider {
    private static final String BLOCK_PATH = "bumble_hive";

    private final PackOutput output;

    public BumbleHiveAssetsProvider(PackOutput output) {
        this.output = output;
    }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        writes.add(DataProvider.saveStable(cache, blockstateJson(), blockstatePath()));
        writes.add(DataProvider.saveStable(cache, blockModelJson(), blockModelPath()));
        writes.add(DataProvider.saveStable(cache, itemModelJson(), itemModelPath()));
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override public String getName() {
        return "Bumble-hive block assets: " + Gt6ModernCore.MOD_ID;
    }

    static JsonObject blockstateJson() {
        JsonObject variant = new JsonObject();
        variant.addProperty("model", Gt6ModernCore.MOD_ID + ":block/" + BLOCK_PATH);
        JsonObject variants = new JsonObject();
        variants.add("", variant);
        JsonObject root = new JsonObject();
        root.add("variants", variants);
        return root;
    }

    static JsonObject blockModelJson() {
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", texture("side"));
        textures.addProperty("bottom", texture("bottom"));
        textures.addProperty("top", texture("top"));
        textures.addProperty("side", texture("side"));
        JsonObject root = new JsonObject();
        root.addProperty("parent", "minecraft:block/cube_bottom_top");
        root.add("textures", textures);
        return root;
    }

    static JsonObject itemModelJson() {
        JsonObject root = new JsonObject();
        root.addProperty("parent", Gt6ModernCore.MOD_ID + ":block/" + BLOCK_PATH);
        return root;
    }

    private static String texture(String face) {
        return Gt6ModernCore.MOD_ID + ":block/bumble_hive/" + face;
    }

    private Path blockstatePath() {
        return resourceRoot().resolve("blockstates").resolve(BLOCK_PATH + ".json");
    }

    private Path blockModelPath() {
        return resourceRoot().resolve("models/block").resolve(BLOCK_PATH + ".json");
    }

    private Path itemModelPath() {
        return resourceRoot().resolve("models/item").resolve(BLOCK_PATH + ".json");
    }

    private Path resourceRoot() {
        return output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve(Gt6ModernCore.MOD_ID);
    }
}
