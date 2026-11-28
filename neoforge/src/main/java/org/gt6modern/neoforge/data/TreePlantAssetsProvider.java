// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.common.hash.Hashing;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import javax.imageio.ImageIO;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.worldgen.BushBerryCatalog;
import org.gt6modern.core.worldgen.TreeProductRules;

/** CC0 legacy tree-hole and berry geometry/textures; no logo assets. */
public final class TreePlantAssetsProvider implements DataProvider {
    private final Path assets;
    public TreePlantAssetsProvider(PackOutput output) {
        assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK).resolve("gt6modern");
    }
    @Override public String getName() { return "GT6 tree and plant assets"; }
    @Override public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        try {
            surfaceModels(writes, cache);
            JsonObject rainbow = box("leaves_rainbowood", new int[] {0, 0, 0, 16, 16, 16}, false);
            rainbow.getAsJsonArray("elements").get(0).getAsJsonObject().getAsJsonObject("faces")
                .entrySet().forEach(entry -> entry.getValue().getAsJsonObject().addProperty("tintindex", 0));
            save(writes, cache, "models/block/rainbowood_leaves", rainbow);
            JsonObject rainbowVariants = new JsonObject();
            JsonObject rainbowVariant = new JsonObject(); rainbowVariant.addProperty("model", "gt6modern:block/rainbowood_leaves");
            rainbowVariants.add("", rainbowVariant); JsonObject rainbowState = new JsonObject(); rainbowState.add("variants", rainbowVariants);
            save(writes, cache, "blockstates/rainbowood_leaves", rainbowState);
            save(writes, cache, "models/item/rainbowood_leaves", parent("gt6modern:block/rainbowood_leaves"));
            JsonObject bushVariants = new JsonObject();
            var berries = new ArrayList<>(BushBerryCatalog.ENTRIES);
            berries.add(new BushBerryCatalog.Berry("empty", "", "", 0x22cc22, 0, 0, 0));
            for (var berry : berries) for (int age = 0; age <= 3; age++) {
                String texture = "bush_" + berry.id() + "_" + age;
                BufferedImage pixels = tinted("bush_colored_bush", berry.bush());
                overlay(pixels, source("bush_overlay_bush"));
                if (age > 0 && !berry.id().equals("empty")) {
                    String kind = age == 3 ? "berries" : "berries_immature";
                    int color = age == 1 ? berry.bloom() : age == 2 ? berry.immature() : berry.mature();
                    overlay(pixels, tinted("bush_colored_" + kind, color));
                    overlay(pixels, source("bush_overlay_" + kind));
                }
                saveImage(cache, texture, pixels);
                for (String facing : List.of("core", "down", "up", "north", "south", "west", "east")) {
                    String model = texture + "_" + facing;
                    save(writes, cache, "models/block/tree/" + model, box(texture, bounds(facing), false));
                    for (String direction : facing.equals("core")
                            ? List.of("down", "up", "north", "south", "west", "east") : List.of(facing)) {
                        JsonObject variant = new JsonObject(); variant.addProperty("model", "gt6modern:block/tree/" + model);
                        bushVariants.add("age=" + age + ",attached=" + !facing.equals("core")
                            + ",berry=" + berry.id() + ",facing=" + direction, variant);
                    }
                }
            }
            JsonObject bushState = new JsonObject(); bushState.add("variants", bushVariants);
            save(writes, cache, "blockstates/bush", bushState);
            save(writes, cache, "models/item/bush", parent("gt6modern:block/tree/bush_empty_0_core"));
            JsonObject bagVariants = new JsonObject();
            for (boolean full : List.of(false, true)) {
                String name = "sapbag_" + (full ? "full" : "empty");
                for (String side : List.of("side", "top", "bottom")) {
                    BufferedImage pixels = tinted("sapbag_colored_" + side, 0x8d4125); // MT.Leather RGB141,65,37.
                    overlay(pixels, source("sapbag_" + (full ? "overlay_full_" : "overlay_") + side));
                    saveImage(cache, name + "_" + side, pixels);
                }
                JsonObject model = box(name + "_side", new int[] {5, 0, 0, 11, 7, 6}, false);
                model.getAsJsonObject("textures").addProperty("top", "gt6modern:block/tree/" + name + "_top");
                model.getAsJsonObject("textures").addProperty("bottom", "gt6modern:block/tree/" + name + "_bottom");
                var faces = model.getAsJsonArray("elements").get(0).getAsJsonObject().getAsJsonObject("faces");
                faces.getAsJsonObject("up").addProperty("texture", "#top");
                faces.getAsJsonObject("down").addProperty("texture", "#bottom");
                save(writes, cache, "models/block/tree/" + name, model);
                int angle = 0;
                for (String face : List.of("north", "east", "south", "west")) {
                    JsonObject variant = new JsonObject(); variant.addProperty("model", "gt6modern:block/tree/" + name);
                    variant.addProperty("y", angle); angle += 90;
                    bagVariants.add("facing=" + face + ",full=" + full, variant);
                }
            }
            JsonObject bagState = new JsonObject(); bagState.add("variants", bagVariants);
            save(writes, cache, "blockstates/machine/placeable/32736", bagState);
            // No block model here: every variant above points straight at gt6modern:block/tree/…,
            // so a models/block/machine/placeable/32736.json would be written and never read.
            save(writes, cache, "models/item/machine/placeable/32736", parent("gt6modern:block/tree/sapbag_empty"));
            for (var type : TreeProductRules.Type.values()) {
                String species = type.species().name().toLowerCase(java.util.Locale.ROOT);
                String path = "machine/placeable/" + type.legacyId();
                JsonObject variants = new JsonObject();
                for (boolean ready : List.of(false, true)) {
                    String name = "hole_" + species + (ready ? "_ready" : "_empty");
                    BufferedImage pixels = resource("/assets/gt6modern/textures/block/tree/log_side_" + species + ".png");
                    overlay(pixels, source("log_hole_" + species));
                    if (ready) overlay(pixels, source("log_" + (species.equals("rubber") ? "resin_" : "sap_") + species));
                    saveImage(cache, name, pixels);
                    JsonObject model = parent("minecraft:block/cube");
                    JsonObject textures = new JsonObject();
                    textures.addProperty("particle", "gt6modern:block/tree/log_side_" + species);
                    for (String face : List.of("north", "south", "east", "west", "up", "down")) {
                        textures.addProperty(face, "gt6modern:block/tree/" + (face.equals("north") ? name
                            : (face.equals("up") || face.equals("down") ? "log_top_" : "log_side_") + species));
                    }
                    model.add("textures", textures);
                    save(writes, cache, "models/block/tree/" + name, model);
                    int[] rotations = {0, 90, 180, 270}; int index = 0;
                    for (String face : List.of("north", "east", "south", "west")) {
                        JsonObject variant = new JsonObject(); variant.addProperty("model", "gt6modern:block/tree/" + name);
                        variant.addProperty("y", rotations[index++]);
                        variants.add("facing=" + face + ",product=" + ready, variant);
                    }
                }
                JsonObject state = new JsonObject(); state.add("variants", variants);
                save(writes, cache, "blockstates/" + path, state);
                // Same as the sap bag above: the variants name the tree model directly, so a
                // block model under machine/placeable/ would be dead output.
                save(writes, cache, "models/item/" + path, parent("gt6modern:block/tree/hole_" + species + "_empty"));
            }
        } catch (IOException e) { return CompletableFuture.failedFuture(e); }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }
    private static int[] bounds(String face) {
        return switch (face) {
            case "down" -> new int[] {2, 0, 2, 14, 4, 14};
            case "up" -> new int[] {2, 12, 2, 14, 16, 14};
            case "north" -> new int[] {2, 2, 0, 14, 14, 4};
            case "south" -> new int[] {2, 2, 12, 14, 14, 16};
            case "west" -> new int[] {0, 2, 2, 4, 14, 14};
            case "east" -> new int[] {12, 2, 2, 16, 14, 14};
            default -> new int[] {0, 0, 0, 16, 16, 16};
        };
    }
    private static JsonObject box(String texture, int[] bounds, boolean solid) {
        JsonObject root = parent("minecraft:block/block"); root.addProperty("render_type", solid ? "minecraft:solid" : "minecraft:cutout");
        JsonObject textures = new JsonObject(); textures.addProperty("particle", "gt6modern:block/tree/" + texture);
        textures.addProperty("all", "gt6modern:block/tree/" + texture); root.add("textures", textures);
        JsonObject element = new JsonObject(); JsonArray from = new JsonArray(); JsonArray to = new JsonArray();
        for (int i = 0; i < 3; i++) { from.add(bounds[i]); to.add(bounds[i + 3]); }
        element.add("from", from); element.add("to", to);
        JsonObject faces = new JsonObject();
        for (String direction : List.of("down", "up", "north", "south", "west", "east")) {
            JsonObject face = new JsonObject(); face.addProperty("texture", "#all"); faces.add(direction, face);
        }
        element.add("faces", faces); JsonArray elements = new JsonArray(); elements.add(element); root.add("elements", elements);
        return root;
    }
    private void surfaceModels(List<CompletableFuture<?>> writes, CachedOutput cache) {
        String[] colors = {"black", "red", "green", "brown", "blue", "purple", "cyan", "light_gray", "gray", "pink", "lime", "yellow", "light_blue", "magenta", "orange", "white"};
        JsonObject lilyVariants = new JsonObject(); JsonArray overrides = new JsonArray();
        for (int color = 0; color < colors.length; color++) {
            String modelPath = "gt6modern:block/glowtus_" + colors[color];
            JsonObject model = box("unused", new int[] {0, 0, 0, 16, 0, 16}, false);
            model.getAsJsonObject("textures").addProperty("all", "gt6modern:block/glowtus/" + colors[color]);
            model.getAsJsonObject("textures").addProperty("particle", "#all");
            model.addProperty("render_type", "minecraft:cutout");
            var element = model.getAsJsonArray("elements").get(0).getAsJsonObject();
            element.getAsJsonArray("to").set(1, new com.google.gson.JsonPrimitive(0.25));
            var faces = element.getAsJsonObject("faces");
            for (String face : List.of("north", "south", "west", "east")) faces.remove(face);
            save(writes, cache, "models/block/glowtus_" + colors[color], model);
            JsonObject variant = new JsonObject(); variant.addProperty("model", modelPath); lilyVariants.add("variant=" + color, variant);
            JsonObject override = new JsonObject(); JsonObject predicate = new JsonObject(); predicate.addProperty("custom_model_data", color);
            override.add("predicate", predicate); override.addProperty("model", modelPath); overrides.add(override);
        }
        JsonObject lilyState = new JsonObject(); lilyState.add("variants", lilyVariants); save(writes, cache, "blockstates/glowtus", lilyState);
        JsonObject lilyItem = parent("gt6modern:block/glowtus_black"); lilyItem.add("overrides", overrides); save(writes, cache, "models/item/glowtus", lilyItem);
        JsonObject stickVariants = new JsonObject();
        for (boolean z : List.of(false, true)) for (int small = 0; small < 15; small++) for (int large = 0; large < 3; large++) {
            String name = "stick_" + z + "_" + small + "_" + large;
            int[] bounds = z ? new int[] {small, 0, large, small + 2, 2, large + 14} : new int[] {large, 0, small, large + 14, 2, small + 2};
            JsonObject model = box("unused", bounds, false);
            model.getAsJsonObject("textures").addProperty("all", "minecraft:block/oak_log");
            model.getAsJsonObject("textures").addProperty("particle", "#all");
            save(writes, cache, "models/block/tree/" + name, model);
            JsonObject variant = new JsonObject(); variant.addProperty("model", "gt6modern:block/tree/" + name);
            stickVariants.add("along_z=" + z + ",long_offset=" + large + ",short_offset=" + small, variant);
        }
        JsonObject stickState = new JsonObject(); stickState.add("variants", stickVariants); save(writes, cache, "blockstates/sticks", stickState);
        save(writes, cache, "models/item/sticks", parent("gt6modern:block/tree/stick_true_7_1"));
    }
    private static JsonObject parent(String name) { JsonObject result = new JsonObject(); result.addProperty("parent", name); return result; }
    private void save(List<CompletableFuture<?>> writes, CachedOutput cache, String path, JsonObject json) {
        writes.add(DataProvider.saveStable(cache, json, assets.resolve(path + ".json")));
    }
    private static BufferedImage resource(String path) throws IOException {
        try (var stream = TreePlantAssetsProvider.class.getResourceAsStream(path)) {
            if (stream == null) throw new IOException("Missing pinned CC0 texture " + path);
            return ImageIO.read(stream);
        }
    }
    private static BufferedImage source(String name) throws IOException {
        return resource("/assets/gt6modern/textures/block/tree/source/" + name + ".png");
    }
    private static BufferedImage tinted(String name, int color) throws IOException {
        BufferedImage image = source(name);
        for (int y = 0; y < image.getHeight(); y++) for (int x = 0; x < image.getWidth(); x++) {
            int pixel = image.getRGB(x, y);
            int r = ((pixel >>> 16) & 255) * ((color >>> 16) & 255) / 255;
            int g = ((pixel >>> 8) & 255) * ((color >>> 8) & 255) / 255;
            int b = (pixel & 255) * (color & 255) / 255;
            image.setRGB(x, y, (pixel & 0xff000000) | r << 16 | g << 8 | b);
        }
        return image;
    }
    private static void overlay(BufferedImage target, BufferedImage layer) {
        var graphics = target.createGraphics(); graphics.drawImage(layer, 0, 0, null); graphics.dispose();
    }
    private void saveImage(CachedOutput cache, String name, BufferedImage image) throws IOException {
        var bytes = new ByteArrayOutputStream(); ImageIO.write(image, "png", bytes);
        byte[] data = bytes.toByteArray();
        cache.writeIfNeeded(assets.resolve("textures/block/tree/" + name + ".png"), data, Hashing.sha1().hashBytes(data));
    }
}
