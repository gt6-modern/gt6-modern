// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.imageio.ImageIO;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.material.RgbaColor;
import org.junit.jupiter.api.Test;

class B01VisualResourcesTest {

    private static final String HANDLE_LAYER =
            "gt6modern:item/b01/prospector_handle";
    private static final String STICK_OVERLAY_LAYER =
            "gt6modern:item/material_family/wood/stick_overlay";
    private static final String HEAD_LAYER =
            "gt6modern:item/b01/prospector_head";
    private static final String HAMMER_OVERLAY_LAYER =
            "gt6modern:item/material_family/metallic/toolheadhammer_overlay";

    private static final int HANDLE_TINT = 0xFF643200;
    private static final int HEAD_TINT = 0xFFC8C8C8;

    private static final String HANDLE_SOURCE =
            "assets/gt6modern/textures/item/material_family/wood/stick.png";
    private static final String HEAD_SOURCE =
            "assets/gt6modern/textures/item/material_family/metallic/toolheadhammer.png";
    private static final String HANDLE_GENERATED =
            "assets/gt6modern/textures/item/b01/prospector_handle.png";
    private static final String HEAD_GENERATED =
            "assets/gt6modern/textures/item/b01/prospector_head.png";

    private static final String SPRING_SOURCE =
            "assets/gt6modern/textures/block/fluid/still.png";

    private static final String PROSPECTOR_MODEL =
            "assets/gt6modern/models/item/prospector.json";

    @Test
    void prospectorModelHasExactParentAndFourLayers() throws Exception {
        JsonObject model = readJson(PROSPECTOR_MODEL);
        assertEquals("minecraft:item/handheld", model.get("parent").getAsString(),
                "prospector model parent must be minecraft:item/handheld");

        JsonObject textures = model.getAsJsonObject("textures");
        assertNotNull(textures, "prospector model must declare a textures object");
        assertEquals(4, textures.size(),
                "prospector model must declare exactly four textures");
        assertEquals(HANDLE_LAYER, textures.get("layer0").getAsString(),
                "layer0 must reference the generated handle texture");
        assertEquals(STICK_OVERLAY_LAYER, textures.get("layer1").getAsString(),
                "layer1 must reference the stick overlay texture");
        assertEquals(HEAD_LAYER, textures.get("layer2").getAsString(),
                "layer2 must reference the generated head texture");
        assertEquals(HAMMER_OVERLAY_LAYER, textures.get("layer3").getAsString(),
                "layer3 must reference the toolheadhammer overlay texture");
    }

    @Test
    void prospectorGeneratedTexturesMatchTintedOriginals() throws Exception {
        assertTint(HANDLE_SOURCE, HANDLE_GENERATED, HANDLE_TINT);
        assertTint(HEAD_SOURCE, HEAD_GENERATED, HEAD_TINT);
    }

    @Test
    void springGeneratedTexturesMatchCatalogColorTintedSource() throws Exception {
        List<String> names = List.of(
                "liquid_extra_heavy_oil",
                "liquid_heavy_oil",
                "liquid_medium_oil",
                "liquid_light_oil",
                "gas_natural_gas",
                "watergeothermal");

        for (String name : names) {
            RgbaColor color = CompleteFluidCatalog.loadDefault()
                    .get(FluidId.gt6Modern(name))
                    .orElseThrow(() -> new AssertionError(
                            "missing catalog entry " + name))
                    .definition()
                    .color();
            int tint = 0xFF000000
                    | (color.red() << 16)
                    | (color.green() << 8)
                    | color.blue();

            assertTint(SPRING_SOURCE,
                    "assets/gt6modern/textures/block/b01/spring_" + name + ".png",
                    tint);
        }
    }

    @Test
    void overlayResourcesResolveFromClasspath() {
        assertNotNull(B01VisualResourcesTest.class.getClassLoader().getResource(
                "assets/gt6modern/textures/item/material_family/wood/stick_overlay.png"));
        assertNotNull(B01VisualResourcesTest.class.getClassLoader().getResource(
                "assets/gt6modern/textures/item/material_family/metallic/toolheadhammer_overlay.png"));
        assertNotNull(B01VisualResourcesTest.class.getClassLoader().getResource(
                "assets/gt6modern/textures/block/machine/placeablesets/fluid_spring.png"));
    }

    private static void assertTint(String sourcePath, String generatedPath,
            int expectedTint) throws Exception {
        BufferedImage source = readImage(sourcePath);
        BufferedImage generated = readImage(generatedPath);

        assertEquals(source.getWidth(), generated.getWidth(),
                "width mismatch " + generatedPath);
        assertEquals(source.getHeight(), generated.getHeight(),
                "height mismatch " + generatedPath);

        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                int src = source.getRGB(x, y);
                int alpha = (src >>> 24) & 0xFF;
                int red = (((src >>> 16) & 0xFF) * ((expectedTint >>> 16) & 0xFF)) / 255;
                int green = (((src >>> 8) & 0xFF) * ((expectedTint >>> 8) & 0xFF)) / 255;
                int blue = ((src & 0xFF) * (expectedTint & 0xFF)) / 255;
                int expected = (alpha << 24) | (red << 16) | (green << 8) | blue;
                int actual = generated.getRGB(x, y);
                assertEquals(expected, actual,
                        "pixel mismatch at (" + x + "," + y + ") in " + generatedPath);
            }
        }
    }

    private static BufferedImage readImage(String path) throws Exception {
        try (InputStream in = openResource(path)) {
            BufferedImage image = ImageIO.read(in);
            assertNotNull(image, "no decodable image at " + path);
            return image;
        }
    }

    private static JsonObject readJson(String path) throws Exception {
        try (InputStream in = openResource(path);
                InputStreamReader reader =
                        new InputStreamReader(in, StandardCharsets.UTF_8)) {
            JsonObject parsed = JsonParser.parseReader(reader).getAsJsonObject();
            assertNotNull(parsed, "no JSON object at " + path);
            return parsed;
        }
    }

    private static InputStream openResource(String path) {
        ClassLoader loader = B01VisualResourcesTest.class.getClassLoader();
        InputStream in = loader == null ? null : loader.getResourceAsStream(path);
        assertNotNull(in, "resource not found on classpath: " + path);
        return in;
    }
}
