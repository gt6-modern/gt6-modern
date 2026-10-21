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

/**
 * P12-G08 S4/S2: generates blockstate, block model and item models for the two Bumbliary
 * variants and the five Bumblelyzer voltage tiers.
 *
 * <p>D184: the two Bumbliary variants are the player-facing host for the legacy
 * 32741 / 32007 blocks, and {@code MultiTileEntityBumbliary[Advanced].getTexture2}
 * composites {@code sColoreds[FACES_TBS[aSide]]} (multiplied by the row's {@code mRGBa})
 * with {@code sOverlays[FACES_TBS[aSide]]}. Their block model therefore uses the pinned
 * legacy art imported under {@code textures/block/machine/tools/bumbliary[ _adv]}, with a
 * coincident overlay element, instead of the vanilla beehive placeholder. The five
 * Bumblelyzer tiers are unchanged here: their own art is registered by the B10
 * bumblelyzer batch, so touching them in this provider would duplicate that window.
 */
public final class BumbliaryAssetsProvider implements DataProvider {

    private static final String[] BUMBLELYZER_TIERS = {
        "bumblelyzer", "bumblelyzer_tier_2", "bumblelyzer_tier_3",
        "bumblelyzer_tier_4", "bumblelyzer_tier_5"
    };

    private final PackOutput output;

    public BumbliaryAssetsProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        for (String path : machinePaths()) {
            writes.add(DataProvider.saveStable(cache, blockstateJson(path), blockstatePath(path)));
            writes.add(DataProvider.saveStable(cache, blockModelJson(path), blockModelPath(path)));
            writes.add(DataProvider.saveStable(cache, itemModelJson(path), itemModelPath(path)));
        }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    private static String[] machinePaths() {
        String[] paths = new String[2 + BUMBLELYZER_TIERS.length];
        paths[0] = "bumbliary";
        paths[1] = "bumbliary_advanced";
        System.arraycopy(BUMBLELYZER_TIERS, 0, paths, 2, BUMBLELYZER_TIERS.length);
        return paths;
    }

    @Override
    public String getName() {
        return "Bumbliary block assets: " + Gt6ModernCore.MOD_ID;
    }

    private static JsonObject blockstateJson(String path) {
        JsonObject variant = new JsonObject();
        variant.addProperty("model", Gt6ModernCore.MOD_ID + ":block/" + path);
        JsonObject variants = new JsonObject();
        variants.add("", variant);
        JsonObject root = new JsonObject();
        root.add("variants", variants);
        return root;
    }

    /**
     * Legacy art directory for a Bumbliary variant, or {@code null} when this path keeps the
     * pre-existing vanilla-beehive placeholder (the five Bumblelyzer tiers, owned by the
     * separate bumblelyzer batch).
     */
    private static String legacyArtDirectory(String path) {
        return switch (path) {
            case "bumbliary" -> "tools/bumbliary";
            case "bumbliary_advanced" -> "tools/bumbliary_adv";
            default -> null;
        };
    }

    static JsonObject blockModelJson(String path) {
        String dir = legacyArtDirectory(path);
        if (dir != null) {
            // Legacy leaf names are top/bottom/sides for both bumbliary variants.
            return BeeCubeModel.coloredOverlayCube(dir, "top", "bottom", "sides");
        }
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", "minecraft:block/beehive_side");
        textures.addProperty("bottom", "minecraft:block/beehive_end");
        textures.addProperty("top", "minecraft:block/beehive_end");
        textures.addProperty("side", "minecraft:block/beehive_side");
        JsonObject root = new JsonObject();
        root.addProperty("parent", "minecraft:block/cube_bottom_top");
        root.add("textures", textures);
        return root;
    }

    private static JsonObject itemModelJson(String path) {
        JsonObject root = new JsonObject();
        root.addProperty("parent", Gt6ModernCore.MOD_ID + ":block/" + path);
        return root;
    }

    private Path blockstatePath(String path) {
        return resourceRoot().resolve("blockstates").resolve(path + ".json");
    }

    private Path blockModelPath(String path) {
        return resourceRoot().resolve("models/block").resolve(path + ".json");
    }

    private Path itemModelPath(String path) {
        return resourceRoot().resolve("models/item").resolve(path + ".json");
    }

    private Path resourceRoot() {
        return output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
            .resolve(Gt6ModernCore.MOD_ID);
    }
}
