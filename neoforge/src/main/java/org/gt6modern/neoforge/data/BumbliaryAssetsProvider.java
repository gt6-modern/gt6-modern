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

/**
 * P12-G08 S4/S2: generates blockstate, block model and item models for the two Bumbliary
 * variants and the five Bumblelyzer voltage tiers.
 *
 * <p>The five Bumblelyzer tiers render with the imported pinned-legacy
 * {@code machines/basicmachines/bumblelyzer} art: a tintable colored base plus the static
 * overlay on all six faces, the same layered shape {@code MachineBlockAssetsProvider} emits
 * for the basic-machines family (legacy {@code MultiTileEntityBasicMachine} resolves
 * {@code colored/<face>} and {@code overlay/<face>}). The imported animated
 * {@code overlay_active/front.png.mcmeta} sheet is not wired: these blockstates carry no
 * machine-state channel yet, so idle and running share the static overlay (D183).</p>
 *
 * <p>The two Bumbliary tool blocks are a different legacy art family
 * ({@code machines/tools/bumbliary}, MTEs 32741/32007) that this batch does not import, so
 * they keep the vanilla beehive placeholder.</p>
 */
public final class BumbliaryAssetsProvider implements DataProvider {

    private static final List<String> BUMBLIARY_VARIANTS = List.of("bumbliary", "bumbliary_advanced");

    private static final List<String> BUMBLELYZER_TIERS = List.of(
        "bumblelyzer", "bumblelyzer_tier_2", "bumblelyzer_tier_3",
        "bumblelyzer_tier_4", "bumblelyzer_tier_5"
    );

    private static final List<String> FACES = List.of("bottom", "top", "front", "back", "left", "right");

    private final PackOutput output;

    public BumbliaryAssetsProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        for (String path : BUMBLIARY_VARIANTS) {
            writes.add(DataProvider.saveStable(cache, blockstateJson(path), blockstatePath(path)));
            writes.add(DataProvider.saveStable(cache, placeholderBlockModelJson(), blockModelPath(path)));
            writes.add(DataProvider.saveStable(cache, itemModelJson(path), itemModelPath(path)));
        }
        for (String path : BUMBLELYZER_TIERS) {
            writes.add(DataProvider.saveStable(cache, blockstateJson(path), blockstatePath(path)));
            writes.add(DataProvider.saveStable(cache, bumblelyzerBlockModelJson(), blockModelPath(path)));
            writes.add(DataProvider.saveStable(cache, itemModelJson(path), itemModelPath(path)));
        }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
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

    /** Vanilla beehive placeholder for the two Bumbliary tool blocks. */
    private static JsonObject placeholderBlockModelJson() {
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

    /**
     * Legacy {@code machines/basicmachines/bumblelyzer} layered model: the colored base plus
     * the static overlay, both on all six faces (legacy NBT_TEXTURE {@code bumblelyzer},
     * MTE 20541-20545).
     */
    private static JsonObject bumblelyzerBlockModelJson() {
        String base = "gt6modern:block/machine/basicmachines/bumblelyzer/";
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", base + "colored/front");
        for (String side : FACES) {
            textures.addProperty(side, base + "colored/" + side);
            textures.addProperty("overlay_" + side, base + "overlay/" + side);
        }
        JsonObject root = new JsonObject();
        root.addProperty("render_type", "minecraft:cutout_mipped");
        root.add("textures", textures);
        JsonArray elements = new JsonArray();
        for (boolean overlay : new boolean[]{false, true}) {
            elements.add(cubeElement(overlay));
        }
        root.add("elements", elements);
        return root;
    }

    private static JsonObject cubeElement(boolean overlay) {
        JsonObject element = new JsonObject();
        JsonArray from = new JsonArray();
        JsonArray to = new JsonArray();
        for (int axis = 0; axis < 3; axis++) {
            from.add(0);
            to.add(16);
        }
        element.add("from", from);
        element.add("to", to);
        JsonObject faces = new JsonObject();
        for (String side : List.of("north", "south", "west", "east", "up", "down")) {
            String textureName = side.equals("north") ? "front" : side.equals("south") ? "back"
                : side.equals("up") ? "top" : side.equals("down") ? "bottom"
                : side.equals("east") ? "left" : "right";
            JsonObject face = new JsonObject();
            face.addProperty("texture", "#" + (overlay ? "overlay_" : "") + textureName);
            face.addProperty("cullface", side);
            faces.add(side, face);
        }
        element.add("faces", faces);
        return element;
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
