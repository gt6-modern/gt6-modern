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
 * <p>D184: the two Bumbliary variants are the player-facing host for the legacy
 * 32741 / 32007 blocks, and {@code MultiTileEntityBumbliary[Advanced].getTexture2}
 * composites {@code sColoreds[FACES_TBS[aSide]]} (multiplied by the row's {@code mRGBa})
 * with {@code sOverlays[FACES_TBS[aSide]]}. Their block model therefore uses the pinned
 * legacy art imported under {@code textures/block/machine/tools/bumbliary[ _adv]}, with a
 * coincident overlay element, instead of the vanilla beehive placeholder.</p>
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
            // D187: BumbliaryBlock declares no FACING property, so a facing-keyed blockstate
            // would have no state to match. These two keep the single default variant.
            writes.add(DataProvider.saveStable(cache, defaultBlockstateJson(path), blockstatePath(path)));
            // D184: the two Bumbliary variants use the pinned legacy art imported by
            // the bumbliary/bumblehive batch, so blockModelJson(path) resolves their directory.
            JsonObject variantModel = blockModelJson(path);
            writes.add(DataProvider.saveStable(cache, variantModel, blockModelPath(path)));
            writes.add(DataProvider.saveStable(cache, itemModelJson(path, variantModel), itemModelPath(path)));
        }
        for (String path : BUMBLELYZER_TIERS) {
            JsonObject tierModel = bumblelyzerBlockModelJson();
            writes.add(DataProvider.saveStable(cache, blockstateJson(path), blockstatePath(path)));
            writes.add(DataProvider.saveStable(cache, tierModel, blockModelPath(path)));
            writes.add(DataProvider.saveStable(cache, itemModelJson(path, tierModel), itemModelPath(path)));
        }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Bumbliary block assets: " + Gt6ModernCore.MOD_ID;
    }

    /**
     * D187: the body art has distinct front/back/left/right sprites, so the blockstate
     * rotates the single model through the four horizontal facings instead of pinning
     * `front` to north. Y rotation follows the vanilla convention for a north-authored
     * model: north 0, east 90, south 180, west 270.
     */
    /** Single default variant for a block with no facing property. */
    static JsonObject defaultBlockstateJson(String path) {
        JsonObject variant = new JsonObject();
        variant.addProperty("model", Gt6ModernCore.MOD_ID + ":block/" + path);
        JsonObject variants = new JsonObject();
        variants.add("", variant);
        JsonObject root = new JsonObject();
        root.add("variants", variants);
        return root;
    }

    static JsonObject blockstateJson(String path) {
        JsonObject variants = new JsonObject();
        String[] facings = {"north", "east", "south", "west"};
        int[] rotations = {0, 90, 180, 270};
        for (int i = 0; i < facings.length; i++) {
            JsonObject variant = new JsonObject();
            variant.addProperty("model", Gt6ModernCore.MOD_ID + ":block/" + path);
            if (rotations[i] != 0) {
                variant.addProperty("y", rotations[i]);
            }
            variants.add("facing=" + facings[i], variant);
        }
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

    /**
     * Legacy {@code machines/basicmachines/bumblelyzer} layered model: the colored base plus
     * the static overlay, both on all six faces (legacy NBT_TEXTURE {@code bumblelyzer},
     * MTE 20541-20545).
     */
    private static JsonObject bumblelyzerBlockModelJson() {
        return layeredBlockModelJson("basicmachines/bumblelyzer");
    }

    /**
     * Layered colored+overlay model over one imported art directory under
     * {@code textures/block/machine}. Shared by the five Bumblelyzer tiers and the two
     * Bumbliary variants, which render the same shape over different directories.
     */
    static JsonObject layeredBlockModelJson(String artDirectory) {
        String base = "gt6modern:block/machine/" + artDirectory + "/";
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
            if (!overlay) {
                // D187: only the base pass is tinted. The colored/* sprites are greyscale
                // masks meant to be multiplied by the body material colour; the overlay is
                // composited without a material multiplier in legacy, so it stays untinted.
                face.addProperty("tintindex", 0);
            }
            faces.add(side, face);
        }
        element.add("faces", faces);
        return element;
    }

    /**
     * D209: the five Bumblelyzer tiers point at a parentless layered element model and used to
     * inherit no display transforms; their item model carries the standard block display set.
     * The two Bumbliary variants already inherit it through BeeCubeModel's
     * {@code minecraft:block/block} parent and keep a parent-only item model.
     */
    private static JsonObject itemModelJson(String path, JsonObject blockModel) {
        JsonObject root = new JsonObject();
        root.addProperty("parent", Gt6ModernCore.MOD_ID + ":block/" + path);
        if (blockModel.has("elements") && !blockModel.has("parent") && !blockModel.has("display")) {
            root.add("display", StandardItemDisplay.display());
        }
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
