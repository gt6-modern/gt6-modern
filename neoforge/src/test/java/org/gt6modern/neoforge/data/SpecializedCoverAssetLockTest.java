// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.awt.image.ColorModel;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** Locks the 31 exact CC0 copies used by the five specialized covers. */
class SpecializedCoverAssetLockTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        Assumptions.assumeTrue(Files.isDirectory(repositoryRoot().resolve("legacy-reference/src")),
            "legacy-reference sources not present; skipping legacy re-derivation test");
    }
    private static final List<Asset> ASSETS = List.of(
        asset("textures/block/legacy/cover/base.png", "textures/blocks/machines/covers/base.png", "1e69e5b9205f64da1f3f24b6f717ce5e95d9b11394769cbccc820852789f8bdc"),
        asset("textures/block/legacy/cover/coverswitch/base.png", "textures/blocks/machines/covers/coverswitch/base.png", "29775ad9a45b231e3725fe4336a2f00b35b6ecf1568cf9f66b15b6d646a58db7"),
        asset("textures/block/legacy/cover/coverswitch/circuit.png", "textures/blocks/machines/covers/coverswitch/circuit.png", "c7a5e3ba9a69ee6c43146d098dec8d582be88aff2bc9d6222775bfc050e46bf6"),
        asset("textures/block/legacy/cover/filterfluid/inverted.png", "textures/blocks/machines/covers/filterfluid/inverted.png", "46232aae011f38ef95c897f32ee5f4e2d58577ad773022174d15acb014606600"),
        asset("textures/block/legacy/cover/filterfluid/normal.png", "textures/blocks/machines/covers/filterfluid/normal.png", "7b702c34170fe65b3f1998916fb054af02578835813ecd0f40d44999b07d04f8"),
        asset("textures/block/legacy/cover/filteritem/inverted.png", "textures/blocks/machines/covers/filteritem/inverted.png", "a61b9b8e49fbd86c10abe840264398de8c71f0f02f1a8ecb092d9231fe00bd39"),
        asset("textures/block/legacy/cover/filteritem/normal.png", "textures/blocks/machines/covers/filteritem/normal.png", "142c9ef5b8327f195273557ede3bb2e77b83a1a8881e1b81bd76e27f9c0c7d4c"),
        asset("textures/block/legacy/cover/redstoneemitter/0.png", "textures/blocks/machines/covers/redstoneemitter/0.png", "da225602274cd7769c7ce7c74e23d29f84cd6e08d77f3a6cedf5cc8f7efa1cc7"),
        asset("textures/block/legacy/cover/redstoneemitter/1.png", "textures/blocks/machines/covers/redstoneemitter/1.png", "a407c167ef8365400016a797e34577a8d9c9b6da6e7049d0b7a280307b7c0731"),
        asset("textures/block/legacy/cover/redstoneemitter/10.png", "textures/blocks/machines/covers/redstoneemitter/10.png", "b4025444ec680bc3cbc8f22bd66fb8c4c64294fbbea8ed932c83cbc917bbf23a"),
        asset("textures/block/legacy/cover/redstoneemitter/11.png", "textures/blocks/machines/covers/redstoneemitter/11.png", "cab01fef8674e5611ec99e5a87b0595ec1e4df8379a10b6c9f4806c30550a592"),
        asset("textures/block/legacy/cover/redstoneemitter/12.png", "textures/blocks/machines/covers/redstoneemitter/12.png", "1eba237ba18bd29f2800e326118adba65a39dbf0dca9fb037d3fd6bbc96aea85"),
        asset("textures/block/legacy/cover/redstoneemitter/13.png", "textures/blocks/machines/covers/redstoneemitter/13.png", "4d02bba819e7368ae9b8ef5441fca9d586ddc37f4a9b3b553af2802fa2e923c3"),
        asset("textures/block/legacy/cover/redstoneemitter/14.png", "textures/blocks/machines/covers/redstoneemitter/14.png", "3ac3ffc4f17a13b6ffdb9ed2c18f845100315854467acdec0c45b7ca772969d0"),
        asset("textures/block/legacy/cover/redstoneemitter/15.png", "textures/blocks/machines/covers/redstoneemitter/15.png", "797d94f589520541dfb74922a86e1f40b48454a3083880e23a78e620504caa48"),
        asset("textures/block/legacy/cover/redstoneemitter/2.png", "textures/blocks/machines/covers/redstoneemitter/2.png", "622d6f2a90b342366a98180f0a4b8a257b4c718908abd2b96deae4f6a9f1a0f1"),
        asset("textures/block/legacy/cover/redstoneemitter/3.png", "textures/blocks/machines/covers/redstoneemitter/3.png", "d0d30c15da3f7bcddadbd347a99756e3c59c17870ba00238dc9e771290ee2b3f"),
        asset("textures/block/legacy/cover/redstoneemitter/4.png", "textures/blocks/machines/covers/redstoneemitter/4.png", "ffb243256575a2e80a6a18cf1aa057241959b745ee02ce50b420a03933d94a6a"),
        asset("textures/block/legacy/cover/redstoneemitter/5.png", "textures/blocks/machines/covers/redstoneemitter/5.png", "751b8ced7db40f0a5b284d1763f4b1d03fb4a559f73277da8c389ca7502bb8bf"),
        asset("textures/block/legacy/cover/redstoneemitter/6.png", "textures/blocks/machines/covers/redstoneemitter/6.png", "bd47d5cd7bb3ed1fc17d30c4c405716c46246f359a276c56be8d5f0282ff33f5"),
        asset("textures/block/legacy/cover/redstoneemitter/7.png", "textures/blocks/machines/covers/redstoneemitter/7.png", "945780fdf0e036b853ac844fdd9e2fc17bb5740098a6b48786c6f1389391b9a2"),
        asset("textures/block/legacy/cover/redstoneemitter/8.png", "textures/blocks/machines/covers/redstoneemitter/8.png", "50577244ea9ba4406d6541eda6e042ec2f284bb1fce673293ae726faf0ab45cc"),
        asset("textures/block/legacy/cover/redstoneemitter/9.png", "textures/blocks/machines/covers/redstoneemitter/9.png", "e09830ea78842c0b11d1e9f0e9be0fb697859177be7e6ab684363c0fc7ab2b20"),
        asset("textures/block/legacy/cover/redstoneemitter/underlay.png", "textures/blocks/machines/covers/redstoneemitter/underlay.png", "5951db3704bfc3346837196c66207e99e58a26e9079abfaa2376fb3e87962c37"),
        asset("textures/block/legacy/cover/shutter/inverted.png", "textures/blocks/machines/covers/shutter/inverted.png", "f028857975fd9b231b9d4a79b5c2c18d6d95d41be6bbbecec85fa35ccb9a5db6"),
        asset("textures/block/legacy/cover/shutter/normal.png", "textures/blocks/machines/covers/shutter/normal.png", "ba4629fca0823fc13e82ae33ecf3fded2fa23ec27f6b9ff8b47fecd8df9caadd"),
        asset("textures/item/legacy/cover/cover_controller.png", "textures/items/gt.multiitem.technological/1025.png", "df3a646b093a73d21b71f6286b6255f4a01258a1534b6d2589a4c5e6ea1e9ba1"),
        asset("textures/item/legacy/cover/fluid_filter.png", "textures/items/gt.multiitem.technological/1024.png", "46eaf8bbd7af97f44fec13c490425cf2b741dac7d11630d32ce7137147afdcde"),
        asset("textures/item/legacy/cover/item_filter.png", "textures/items/gt.multiitem.technological/1023.png", "9cdba56ac64441e1da9bad03b98b1e12977ccf5952a1fca5648b718fc274dcb3"),
        asset("textures/item/legacy/cover/redstone_emitter.png", "textures/items/gt.multiitem.technological/1021.png", "f29f37723c614aa3d5aa9a8e0820314ee82ca782684e1511d5d671ac4798f066"),
        asset("textures/item/legacy/cover/shutter.png", "textures/items/gt.multiitem.technological/1026.png", "365daaef78dea93560bf8eec0b2d71fa05515c51a2b160509aee3b140a4c859b")
    );

    @Test
    void everySpecializedCoverPngIsAnExactDecodedPinnedLegacyCopy() throws Exception {
        Path root = repositoryRoot();
        assertEquals(31, ASSETS.size());
        assertEquals(ASSETS.stream().map(Asset::modern).sorted().toList(), ASSETS.stream().map(Asset::modern).toList());
        for (Asset asset : ASSETS) {
            Path modern = root.resolve("neoforge/src/main/resources/assets/gt6modern").resolve(asset.modern());
            Path legacy = root.resolve("legacy-reference/src/main/resources/assets/gregtech").resolve(asset.legacy());
            assertTrue(Files.isRegularFile(modern), "Missing modern asset: " + asset.modern());
            assertTrue(Files.isRegularFile(legacy), "Missing pinned legacy asset: " + asset.legacy());
            byte[] modernBytes = Files.readAllBytes(modern);
            byte[] legacyBytes = Files.readAllBytes(legacy);
            assertArrayEquals(legacyBytes, modernBytes, "Not an exact copy: " + asset.modern());
            assertEquals(asset.sha256(), sha256(modernBytes), "Modern digest drift: " + asset.modern());
            assertEquals(asset.sha256(), sha256(legacyBytes), "Legacy digest drift: " + asset.legacy());
            assertDecodedCompatibility(modern, legacy);
        }
    }

    @Test
    void specializedCoverPngInventoryHasExactlyTheDeclaredThirtyOneFiles() throws IOException {
        Path root = repositoryRoot();
        Path textures = root.resolve("neoforge/src/main/resources/assets/gt6modern/textures");
        Set<String> actual;
        try (var paths = Files.walk(textures.resolve("item/legacy/cover"))) {
            actual = paths.filter(Files::isRegularFile).filter(path -> path.toString().endsWith(".png"))
                .map(path -> textures.relativize(path).toString().replace('\\', '/')).collect(Collectors.toSet());
        }
        try (var paths = Files.walk(textures.resolve("block/legacy/cover"))) {
            actual.addAll(paths.filter(Files::isRegularFile).filter(path -> path.toString().endsWith(".png"))
                .map(path -> textures.relativize(path).toString().replace('\\', '/')).collect(Collectors.toSet()));
        }
        Set<String> expected = ASSETS.stream()
            .map(Asset::modern)
            .map(path -> path.substring("textures/".length()))
            .collect(Collectors.toSet());
        assertEquals(expected, actual, "Specialized-cover PNG inventory changed");
        assertEquals(31, actual.size());
    }

    @Test
    void specializedCoverModelsAndRendererSelectOnlyLockedModernPaths() throws IOException {
        Path root = repositoryRoot();
        assertModelTexture(root, "redstone_emitter_cover", "item/legacy/cover/redstone_emitter");
        assertModelTexture(root, "item_filter_cover", "item/legacy/cover/item_filter");
        assertModelTexture(root, "fluid_filter_cover", "item/legacy/cover/fluid_filter");
        assertModelTexture(root, "cover_controller", "item/legacy/cover/cover_controller");
        assertModelTexture(root, "shutter_cover", "item/legacy/cover/shutter");

        String renderer = Files.readString(root.resolve(
            "neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java"
        ));
        // This source oracle is deliberately exact: adding a texture call, swapping the two
        // filter branches, or widening a state helper's output domain fails this test.
        assertEquals(List.of(
            "\"base\"",
            "\"filteritem/\"+filterMode(visual)",
            "\"filterfluid/\"+filterMode(visual)",
            "\"coverswitch/base\"",
            "\"coverswitch/circuit\"",
            "\"shutter/\"+mode",
            "\"redstoneemitter/underlay\"",
            "\"redstoneemitter/\"+redstoneSignal(visual)"
        ), textureCalls(renderer));
        assertEquals(List.of("\"filteritem/\"+filterMode(visual)"), textureCalls(
            methodBody(renderer, "if (ItemFilterCoverBehavior.ID.equals(visual.id()))")
        ));
        assertEquals(List.of("\"filterfluid/\"+filterMode(visual)"), textureCalls(
            methodBody(renderer, "if (FluidFilterCoverBehavior.ID.equals(visual.id()))")
        ));
        assertEquals(List.of("\"coverswitch/base\"", "\"coverswitch/circuit\""), textureCalls(
            methodBody(renderer, "if (CoverControllerBehavior.ID.equals(visual.id()))")
        ));
        assertEquals(List.of("\"shutter/\"+mode"), textureCalls(
            methodBody(renderer, "if (ShutterCoverBehavior.ID.equals(visual.id()))")
        ));
        assertEquals(List.of("\"redstoneemitter/underlay\"", "\"redstoneemitter/\"+redstoneSignal(visual)"), textureCalls(
            methodBody(renderer, "if (RedstoneEmitterCoverBehavior.ID.equals(visual.id()))")
        ));
        assertEquals(
            "returnvisual.fields().value(ResourceFilterCoverBehavior.MODE_FIELD).map(ResourceFilterMode.BLACKLIST.serializedName()::equals).orElse(false)?\"inverted\":\"normal\";",
            withoutWhitespace(methodBody(renderer, "private static String filterMode("))
        );
        assertEquals(
            "Stringmode=visual.fields().value(ShutterCoverBehavior.MODE_FIELD).map(ShutterMode.INVERTED.serializedName()::equals).orElse(false)?\"inverted\":\"normal\";renderLayer(poseStack,buffers,texture(\"shutter/\"+mode),1,packedLight,packedOverlay);return;",
            withoutWhitespace(methodBody(
                renderer, "if (ShutterCoverBehavior.ID.equals(visual.id()))"
            ))
        );
        assertEquals(
            "returnvisual.fields().value(\"signal\").map(value->{try{returnMath.max(0,Math.min(15,Integer.parseInt(value)));}catch(NumberFormatExceptionexception){return0;}}).orElse(0);",
            withoutWhitespace(methodBody(renderer, "private static int redstoneSignal("))
        );
        assertEquals(
            "returnResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID,\"block/legacy/cover/\"+path);",
            withoutWhitespace(methodBody(renderer, "private static ResourceLocation texture("))
        );
    }

    private static Asset asset(String modern, String legacy, String sha256) {
        return new Asset(modern, legacy, sha256);
    }

    private static void assertDecodedCompatibility(Path modernPath, Path legacyPath) throws IOException {
        BufferedImage modern = ImageIO.read(modernPath.toFile());
        BufferedImage legacy = ImageIO.read(legacyPath.toFile());
        assertNotNull(modern, "Could not decode modern PNG: " + modernPath);
        assertNotNull(legacy, "Could not decode legacy PNG: " + legacyPath);
        assertEquals(legacy.getWidth(), modern.getWidth());
        assertEquals(legacy.getHeight(), modern.getHeight());
        ColorModel modernColor = modern.getColorModel();
        ColorModel legacyColor = legacy.getColorModel();
        assertEquals(legacyColor.getNumColorComponents(), modernColor.getNumColorComponents());
        assertEquals(legacyColor.hasAlpha(), modernColor.hasAlpha());
        assertEquals(legacyColor.getPixelSize(), modernColor.getPixelSize());
    }

    private static void assertModelTexture(Path root, String modelName, String expectedTexture) throws IOException {
        String json = Files.readString(root.resolve(
            "neoforge/src/generated/resources/assets/gt6modern/models/item/"
        ).resolve(modelName + ".json"));
        JsonObject model = JsonParser.parseReader(new StringReader(json)).getAsJsonObject();
        assertEquals(Set.of("parent", "textures"), model.keySet(), "Unexpected model keys: " + modelName);
        assertEquals("minecraft:item/generated", model.get("parent").getAsString());
        JsonObject textures = model.getAsJsonObject("textures");
        assertEquals(Set.of("layer0"), textures.keySet(), "Unexpected texture keys: " + modelName);
        assertEquals("gt6modern:" + expectedTexture, textures.get("layer0").getAsString());
    }

    private static List<String> textureCalls(String source) {
        var calls = new java.util.ArrayList<String>();
        int start = 0;
        while ((start = source.indexOf("texture(", start)) >= 0) {
            int opening = start + "texture".length();
            int closing = matchingDelimiter(source, opening, '(', ')');
            String call = withoutWhitespace(source.substring(opening + 1, closing));
            if (!call.equals("Stringpath")) {
                calls.add(call);
            }
            start = closing + 1;
        }
        return calls;
    }

    private static String methodBody(String source, String signature) {
        int signatureStart = source.indexOf(signature);
        assertTrue(signatureStart >= 0, "Missing source structure: " + signature);
        int opening = source.indexOf('{', signatureStart);
        assertTrue(opening >= 0, "Missing opening brace: " + signature);
        return source.substring(opening + 1, matchingDelimiter(source, opening, '{', '}'));
    }

    private static int matchingDelimiter(String source, int opening, char open, char close) {
        int depth = 0;
        for (int index = opening; index < source.length(); index++) {
            char current = source.charAt(index);
            if (current == open) {
                depth++;
            } else if (current == close && --depth == 0) {
                return index;
            }
        }
        throw new AssertionError("Unclosed source structure at index " + opening);
    }

    private static String withoutWhitespace(String source) {
        return source.replaceAll("\\s+", "");
    }

    private static Path repositoryRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isDirectory(current.resolve("legacy-reference"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("Could not locate repository root from the test working directory");
    }

    private static String sha256(byte[] bytes) {
        try {
            return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException exception) {
            throw new AssertionError("SHA-256 is required by the JRE", exception);
        }
    }

    private record Asset(String modern, String legacy, String sha256) {
    }
}
