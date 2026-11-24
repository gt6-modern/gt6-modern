// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.gson.JsonArray;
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
            MaterialFamilyTextures.itemLocation("wood", "stick_overlay");
    private static final String HEAD_LAYER =
            "gt6modern:item/b01/prospector_head";
    private static final String HAMMER_OVERLAY_LAYER =
            MaterialFamilyTextures.itemLocation("metallic", "toolheadhammer_overlay");

    private static final int HANDLE_TINT = 0xFF643200;
    private static final int HEAD_TINT = 0xFFC8C8C8;

    // S3a: the B01 tint sources resolve through the content-addressed map.
    private static final String HANDLE_SOURCE =
            "assets/gt6modern/textures/" + MaterialFamilyTextures.itemPath("wood", "stick") + ".png";
    private static final String HEAD_SOURCE =
            "assets/gt6modern/textures/"
                + MaterialFamilyTextures.itemPath("metallic", "toolheadhammer") + ".png";
    private static final String HANDLE_GENERATED =
            "assets/gt6modern/textures/item/b01/prospector_handle.png";
    private static final String HEAD_GENERATED =
            "assets/gt6modern/textures/item/b01/prospector_head.png";

    private static final String SPRING_SOURCE =
            "assets/gt6modern/textures/block/fluid/still.png";

    private static final String PROSPECTOR_MODEL =
            "assets/gt6modern/models/item/prospector.json";

    private static final List<String> MODEL_DIRECTIONS =
            List.of("down", "up", "north", "south", "west", "east");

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
                "assets/gt6modern/textures/"
                    + MaterialFamilyTextures.itemPath("wood", "stick_overlay") + ".png"));
        assertNotNull(B01VisualResourcesTest.class.getClassLoader().getResource(
                "assets/gt6modern/textures/"
                    + MaterialFamilyTextures.itemPath("metallic", "toolheadhammer_overlay")
                    + ".png"));
        assertNotNull(B01VisualResourcesTest.class.getClassLoader().getResource(
                "assets/gt6modern/textures/block/machine/placeablesets/fluid_spring.png"));
    }

    @Test
    void gtInitializedSpringModelsUseTranslucentTwoLayerFluidThenOverlay()
            throws Exception {
        List<String> names = List.of(
                "liquid_extra_heavy_oil",
                "liquid_heavy_oil",
                "liquid_medium_oil",
                "liquid_light_oil",
                "gas_natural_gas",
                "watergeothermal");

        for (String name : names) {
            assertTwoLayerSpringModel(
                    "assets/gt6modern/models/block/fluid_spring_" + name + ".json",
                    "minecraft:translucent",
                    "gt6modern:block/b01/spring_" + name);
        }
    }

    @Test
    void lavaSpringModelStaysCutoutWithVanillaStillBacking() throws Exception {
        assertTwoLayerSpringModel(
                "assets/gt6modern/models/block/fluid_spring_lava.json",
                "minecraft:cutout",
                "minecraft:block/lava_still");
    }

    @Test
    void uninitializedSpringModelRemainsCubeAllBedrockWithoutCustomRenderType()
            throws Exception {
        JsonObject model = readJson(
                "assets/gt6modern/models/block/fluid_spring_uninitialized.json");
        assertEquals("minecraft:block/cube_all", model.get("parent").getAsString(),
                "uninitialized spring model parent must be minecraft:block/cube_all");
        JsonObject textures = model.getAsJsonObject("textures");
        assertNotNull(textures, "uninitialized spring model must declare textures");
        assertEquals(1, textures.size(),
                "uninitialized spring model must declare exactly one texture");
        assertEquals("minecraft:block/bedrock", textures.get("all").getAsString(),
                "uninitialized spring model must use vanilla bedrock texture");
        assertNull(model.get("render_type"),
                "uninitialized spring model must not declare a custom render_type");
        assertNull(model.get("elements"),
                "uninitialized spring model must not declare custom elements");
    }

    private static void assertTwoLayerSpringModel(String modelPath,
            String expectedRenderType, String expectedFluidTexture)
            throws Exception {
        JsonObject model = readJson(modelPath);
        assertEquals(expectedRenderType, model.get("render_type").getAsString(),
                "unexpected render_type in " + modelPath);

        JsonObject textures = model.getAsJsonObject("textures");
        assertNotNull(textures, "missing textures in " + modelPath);
        assertEquals(3, textures.size(),
                "unexpected texture count in " + modelPath);
        assertEquals(expectedFluidTexture, textures.get("fluid").getAsString(),
                "unexpected fluid texture in " + modelPath);
        assertEquals("gt6modern:block/machine/placeablesets/fluid_spring",
                textures.get("overlay").getAsString(),
                "unexpected overlay texture in " + modelPath);
        assertEquals("#fluid", textures.get("particle").getAsString(),
                "unexpected particle texture in " + modelPath);

        JsonArray elements = model.getAsJsonArray("elements");
        assertNotNull(elements, "missing elements in " + modelPath);
        assertEquals(2, elements.size(),
                "expected exactly two layers in " + modelPath);
        assertFullCubeElement(elements.get(0).getAsJsonObject(), "#fluid", modelPath);
        assertFullCubeElement(elements.get(1).getAsJsonObject(), "#overlay", modelPath);
    }

    private static void assertFullCubeElement(JsonObject element,
            String expectedTexture, String modelPath) {
        assertVector(element.getAsJsonArray("from"), 0, "from", modelPath);
        assertVector(element.getAsJsonArray("to"), 16, "to", modelPath);
        JsonObject faces = element.getAsJsonObject("faces");
        assertNotNull(faces, "missing faces in " + modelPath);
        assertEquals(6, faces.size(), "expected six faces in " + modelPath);
        for (String direction : MODEL_DIRECTIONS) {
            JsonObject face = faces.getAsJsonObject(direction);
            assertNotNull(face,
                    "missing " + direction + " face in " + modelPath);
            assertEquals(expectedTexture, face.get("texture").getAsString(),
                    "unexpected " + direction + " texture in " + modelPath);
            assertEquals(direction, face.get("cullface").getAsString(),
                    "unexpected " + direction + " cullface in " + modelPath);
        }
    }

    private static void assertVector(JsonArray vector, double expected,
            String label, String modelPath) {
        assertNotNull(vector, "missing " + label + " in " + modelPath);
        assertEquals(3, vector.size(),
                "unexpected " + label + " length in " + modelPath);
        for (int i = 0; i < 3; i++) {
            assertEquals(expected, vector.get(i).getAsDouble(), 0.0,
                    "unexpected " + label + "[" + i + "] in " + modelPath);
        }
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
