// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.material.StoneLayerOreMaterials;
import org.junit.jupiter.api.Test;

/**
 * B10 (D213): the legacy material colour keeps its RGBA value in core and in
 * {@link StarterMaterialTextureCatalog.Profile#colorHex()}, but a model tint must
 * not inherit the legacy alpha. The legacy renderer forced opaque
 * ({@code RenderHelper.color} uses alpha 1.0; {@code ITexture.Util.prepareRender*}
 * writes 255 unless {@code aAllowAlpha} is set), whereas modern
 * {@code minecraft:cutout_mipped} discards every fragment with
 * {@code alpha < 0.5} (rendertype_cutout_mipped.fsh). Gems such as
 * alexandrite/amber/opal carry legacy alpha 0x7F (=127/255, just under 0.5), so
 * their ore overlays and dust/crushed item layers rendered invisible.
 */
class MaterialRenderTintContractTest {
    private static Path modelsRoot() {
        Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        while (dir != null && !Files.exists(dir.resolve("settings.gradle"))) {
            dir = dir.getParent();
        }
        if (dir == null) {
            throw new IllegalStateException("repository root not found above " + System.getProperty("user.dir"));
        }
        return dir.resolve("neoforge/src/generated/resources/assets/gt6modern/models");
    }

    private static JsonObject resource(String path) throws Exception {
        try (InputStream stream = MaterialRenderTintContractTest.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new AssertionError("Missing resource " + path);
            }
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                .getAsJsonObject();
        }
    }

    @Test
    void legacyRgbaIsPreservedWhileTheRenderedTintIsOpaque() {
        var alexandrite = StarterMaterialTextureCatalog.profile(StoneLayerOreMaterials.ALEXANDRITE);
        assertEquals("7FC8FFAA", alexandrite.colorHex());
        assertEquals("FFC8FFAA", alexandrite.renderColorHex());
        var dioptase = StarterMaterialTextureCatalog.profile(StoneLayerOreMaterials.DIOPTASE);
        assertEquals("7F00B4B4", dioptase.colorHex());
        assertEquals("FF00B4B4", dioptase.renderColorHex());
        var bronze = StarterMaterialTextureCatalog.profile(StarterMaterials.BRONZE);
        assertEquals(bronze.colorHex(), bronze.renderColorHex());
        assertEquals(
            "FFC8FFAA",
            StarterMaterialTextureCatalog.tintForMaterialName("alexandrite").orElseThrow()
        );
        // Every catalog profile renders with alpha FF, whatever its data alpha is.
        long nonOpaque = StarterMaterialTextureCatalog.profiles().values().stream()
            .filter(profile -> !profile.renderColorHex().startsWith("FF"))
            .count();
        assertEquals(0, nonOpaque);
        long legacyAlphaBelowCutout = StarterMaterialTextureCatalog.profiles().values().stream()
            .filter(profile -> Integer.parseInt(profile.colorHex().substring(0, 2), 16) < 0x80)
            .count();
        assertTrue(legacyAlphaBelowCutout >= 1,
            "the catalog still records the legacy sub-0.5 alpha that motivated opaque render tints");
    }

    @Test
    void alexandriteOreOverlayAndDustUseTheOpaqueTint() throws Exception {
        JsonObject ore = resource("/assets/gt6modern/models/block/alexandrite_ore.json");
        assertEquals("minecraft:cutout_mipped", ore.get("render_type").getAsString());
        JsonArray elements = ore.getAsJsonArray("elements");
        assertEquals(2, elements.size());
        for (String face : List.of("north", "south", "east", "west", "up", "down")) {
            assertEquals("FFC8FFAA", elements.get(1).getAsJsonObject()
                .getAsJsonObject("faces").getAsJsonObject(face)
                .getAsJsonObject("neoforge_data").get("color").getAsString(),
                "alexandrite_ore overlay face " + face);
        }
        JsonObject amber = resource("/assets/gt6modern/models/block/amber_ore.json");
        assertEquals("FFFFB400", amber.getAsJsonArray("elements").get(1).getAsJsonObject()
            .getAsJsonObject("faces").getAsJsonObject("north")
            .getAsJsonObject("neoforge_data").get("color").getAsString());
        JsonObject dust = resource("/assets/gt6modern/models/item/alexandrite_dust.json");
        assertEquals("FFC8FFAA", dust.getAsJsonObject("neoforge_data")
            .getAsJsonObject("layers").getAsJsonObject("0").get("color").getAsString());
        JsonObject crushed = resource("/assets/gt6modern/models/item/alexandrite_crushed.json");
        assertEquals("FFC8FFAA", crushed.getAsJsonObject("neoforge_data")
            .getAsJsonObject("layers").getAsJsonObject("0").get("color").getAsString());
    }

    @Test
    void everyGeneratedModelTintClearsTheCutoutThreshold() throws Exception {
        List<String> failures = new ArrayList<>();
        int checked = 0;
        int opaqueForced = 0;
        Path models = modelsRoot();
        for (String kind : List.of("block", "item")) {
            Path root = models.resolve(kind);
            try (var paths = Files.walk(root)) {
                for (Path path : paths.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
                    JsonObject model = JsonParser.parseString(
                        Files.readString(path, StandardCharsets.UTF_8)
                    ).getAsJsonObject();
                    for (JsonElement element : collectColors(model)) {
                        String color = element.getAsString();
                        checked++;
                        if (!color.matches("[0-9A-Fa-f]{8}")) {
                            failures.add(path + ": malformed tint " + color);
                            continue;
                        }
                        if (Integer.parseInt(color.substring(0, 2), 16) < 0x80) {
                            failures.add(path + ": tint " + color + " is below the 0.5 cutout threshold");
                        }
                        if (color.endsWith("C8FFAA")) {
                            opaqueForced++;
                        }
                    }
                }
            }
        }
        assertTrue(failures.isEmpty(), () -> String.join("\n", failures));
        assertTrue(checked > 60_000, "all generated model tints were scanned: " + checked);
        assertTrue(opaqueForced >= 20,
            "alexandrite ore overlays and dust/crushed layers now carry FFC8FFAA: " + opaqueForced);
        assertTrue(!Files.readString(models.resolve("block/alexandrite_ore.json"), StandardCharsets.UTF_8)
            .toUpperCase(Locale.ROOT).contains("7FC8FFAA"));
    }

    private static List<JsonElement> collectColors(JsonElement element) {
        List<JsonElement> colors = new ArrayList<>();
        collectColors(element, colors);
        return colors;
    }

    private static void collectColors(JsonElement element, List<JsonElement> out) {
        if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) {
                collectColors(child, out);
            }
        } else if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            for (var entry : object.entrySet()) {
                if (entry.getKey().equals("color") && entry.getValue().isJsonPrimitive()) {
                    out.add(entry.getValue());
                } else {
                    collectColors(entry.getValue(), out);
                }
            }
        }
    }
}
