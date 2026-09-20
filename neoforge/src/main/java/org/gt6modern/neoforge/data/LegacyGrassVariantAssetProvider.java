// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.common.hash.Hashing;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

/** Generates the six source grass states and imports their pinned CC0 textures. */
public final class LegacyGrassVariantAssetProvider implements DataProvider {
    private static final String[] SOURCE_VARIANTS = {
        "MEDIUM", "LIGHT", "DARK", "NORMAL", "YELLOW", "BROWN"
    };
    private static final String LEGACY_TEXTURE_DIRECTORY =
        "legacy-reference/src/main/resources/assets/gregtech/textures/blocks/iconsets";
    private final PackOutput output;

    public LegacyGrassVariantAssetProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        try {
            List<CompletableFuture<?>> writes = new ArrayList<>();
            writes.add(DataProvider.saveStable(cache, blockState(), resourcePath("blockstates/grass.json")));
            writes.add(DataProvider.saveStable(cache, itemModel(), resourcePath("models/item/grass.json")));
            Path legacyTextures = findLegacyTextureDirectory();
            for (int variant = 0; variant < SOURCE_VARIANTS.length; variant++) {
                String sourceName = SOURCE_VARIANTS[variant];
                String pathName = sourceName.toLowerCase(Locale.ROOT);
                writes.add(DataProvider.saveStable(
                    cache, blockModel(pathName),
                    resourcePath("models/block/grass_variant_" + variant + ".json")
                ));
                writes.add(copyTexture(cache, legacyTextures, "TOP", sourceName, "top", pathName));
                writes.add(copyTexture(cache, legacyTextures, "SIDE", sourceName, "side", pathName));
            }
            return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
        } catch (IOException exception) {
            return CompletableFuture.failedFuture(exception);
        }
    }

    private CompletableFuture<?> copyTexture(
        CachedOutput cache, Path legacyTextures, String sourceFace, String sourceVariant,
        String targetFace, String targetVariant
    ) throws IOException {
        byte[] bytes = Files.readAllBytes(legacyTextures.resolve(
            "GRASSBLOCK_" + sourceFace + "_" + sourceVariant + ".png"
        ));
        Path target = resourcePath(
            "textures/block/legacy/grass/" + targetFace + "_" + targetVariant + ".png"
        );
        cache.writeIfNeeded(target, bytes, Hashing.sha1().hashBytes(bytes));
        return CompletableFuture.completedFuture(null);
    }

    private static JsonObject blockState() {
        JsonObject variants = new JsonObject();
        for (int variant = 0; variant < SOURCE_VARIANTS.length; variant++) {
            JsonObject model = new JsonObject();
            model.addProperty("model", "gt6modern:block/grass_variant_" + variant);
            variants.add("variant=" + variant, model);
        }
        JsonObject root = new JsonObject();
        root.add("variants", variants);
        return root;
    }

    private static JsonObject blockModel(String sourceVariant) {
        JsonObject textures = new JsonObject();
        textures.addProperty("bottom", "minecraft:block/dirt");
        textures.addProperty("top", "gt6modern:block/legacy/grass/top_" + sourceVariant);
        textures.addProperty("side", "gt6modern:block/legacy/grass/side_" + sourceVariant);
        JsonObject root = new JsonObject();
        root.addProperty("parent", "minecraft:block/cube_bottom_top");
        root.add("textures", textures);
        return root;
    }

    private static JsonObject itemModel() {
        JsonObject root = new JsonObject();
        root.addProperty("parent", "gt6modern:block/grass_variant_0");
        return root;
    }

    private Path resourcePath(String relativePath) {
        return output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve("gt6modern").resolve(relativePath);
    }

    private static Path findLegacyTextureDirectory() throws IOException {
        Path current = Path.of("").toAbsolutePath().normalize();
        while (current != null) {
            Path direct = current.resolve(LEGACY_TEXTURE_DIRECTORY);
            if (Files.isDirectory(direct)) return direct;
            Path workspaceCheckout = current.resolve("repo").resolve(LEGACY_TEXTURE_DIRECTORY);
            if (Files.isDirectory(workspaceCheckout)) return workspaceCheckout;
            current = current.getParent();
        }
        throw new IOException("Pinned legacy grass textures are unavailable from the data-run directory");
    }

    @Override
    public String getName() {
        return "Pinned legacy grass variant assets";
    }
}

