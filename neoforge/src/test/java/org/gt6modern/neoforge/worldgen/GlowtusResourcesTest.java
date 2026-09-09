// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.EmptyBlockGetter;
import org.gt6modern.neoforge.block.GlowtusBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/** D140 restores source lily geometry while retaining every D109 exact CC0 texture lock. */
class GlowtusResourcesTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        Assumptions.assumeTrue(Files.isDirectory(repositoryRoot().resolve("legacy-reference/src")),
            "legacy-reference sources not present; skipping legacy re-derivation test");
    }
    private static final List<String> COLORS = List.of(
        "black", "red", "green", "brown", "blue", "purple", "cyan",
        "light_gray", "gray", "pink", "lime", "yellow", "light_blue",
        "magenta", "orange", "white"
    );
    private static final Map<String, AssetLock> ASSET_LOCKS = Map.ofEntries(
        Map.entry("black", new AssetLock("862ccd951d8521a36a449035457343cd57a616bb0361be5bdca7fc2b346c18ba")),
        Map.entry("red", new AssetLock("905791fa84f360b0c34e5baddfcc43455a6206cf20864d84b154a05cb3fc6b4d")),
        Map.entry("green", new AssetLock("52986651284823b3f253cbd6a7165c3ed8fb2ecee8567cb4b38e043ee32e48f7")),
        Map.entry("brown", new AssetLock("f36b9d1dd7740bc1b84e78be3d4388ddaa4b33a8449014a1b9b618f3e5e2fd3f")),
        Map.entry("blue", new AssetLock("a2490641e78642e21e6934395ca6d2e07d7bf4be736a05d1c5d787d19bf931c9")),
        Map.entry("purple", new AssetLock("5f9e2f8df7dcc8b3713c4df31682b8340b9928707c5813c5ceda5ad97c74ac37")),
        Map.entry("cyan", new AssetLock("09dd946b27258f0718a6db15f30c7c387c4dcf3fc3105087ca5a310caba9b894")),
        Map.entry("light_gray", new AssetLock("f543df2d480bec55486f70f6aa09f5659787272c6f6e65a713643ed557f5c470")),
        Map.entry("gray", new AssetLock("93cd63048436a25c3a096cce38d7df54485a93e8af6a3aecbceff3e9a44c08f4")),
        Map.entry("pink", new AssetLock("27699752c7a59bbc5702564129f58a471896116e9d6493176a73fa46d84b4745")),
        Map.entry("lime", new AssetLock("70ded381419441ee4dee76b2381f501528b3a82e87b34c7adc914ea54692ddd6")),
        Map.entry("yellow", new AssetLock("724da7d31c0c1795a8cb815950a69c4f9bb0c97176ff9b824a43866547bd557a")),
        Map.entry("light_blue", new AssetLock("a719b4209aab347aad33eb1c4a1837c96dd3e0417927085a3a4b818c1d925eff")),
        Map.entry("magenta", new AssetLock("195e2827790fcddff190b4bd0ba28290773b5272f5413614cd83ac86396070b7")),
        Map.entry("orange", new AssetLock("b4ce4f7761ca4f22270d8a1131f5706be7096d6cd273f0e3f1795e47137fc284")),
        Map.entry("white", new AssetLock("4fd8e422eba637edacfee6259056dda4cf653262df70644e87eaa4ca2b5e9540"))
    );

    @Test
    void allSixteenStatesEmitFullLightAndRetainSourceThinLilyCollision() {
        GlowtusBlock glowtus = (GlowtusBlock) Gt6Blocks.decorBlocks().get(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "glowtus")
        ).get();
        assertFalse(glowtus.defaultBlockState().canOcclude());
        for (int variant = 0; variant < COLORS.size(); variant++) {
            var state = glowtus.defaultBlockState().setValue(GlowtusBlock.VARIANT, variant);
            assertEquals(15, state.getLightEmission());
            assertEquals(1.0 / 64, state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).bounds().getYsize());
        }
    }

    @Test
    void exactLegacyAssetsAndOneToOneStateModelsAreLocked() throws Exception {
        verifyResourceContract(repositoryRoot());
    }

    @Test
    void oracleRejectsSharedModelMutation() throws Exception {
        Path temporary = Files.createTempDirectory("gt6modern-glowtus-oracle-");
        try {
            copyGlowtusResources(repositoryRoot(), temporary);
            Path blockstate = temporary.resolve(
                "neoforge/src/generated/resources/assets/gt6modern/blockstates/glowtus.json"
            );
            String mutated = Files.readString(blockstate, StandardCharsets.UTF_8).replace(
                "gt6modern:block/glowtus_red", "gt6modern:block/glowtus_black"
            );
            Files.writeString(blockstate, mutated, StandardCharsets.UTF_8);
            assertThrows(AssertionError.class, () -> verifyResourceContract(temporary));
        } finally {
            deleteTree(temporary);
        }
    }

    private static void verifyResourceContract(Path repository) throws Exception {
        Path textureDirectory = repository.resolve(
            "neoforge/src/main/resources/assets/gt6modern/textures/block/glowtus"
        );
        Path legacyDirectory = repository.resolve(
            "legacy-reference/src/main/resources/assets/gregtech/textures/blocks/iconsets"
        );
        assertEquals(Set.copyOf(COLORS), pngNames(textureDirectory));
        for (String color : COLORS) {
            byte[] source = Files.readAllBytes(legacyDirectory.resolve(
                "GLOWTUS_" + color.toUpperCase(java.util.Locale.ROOT) + ".png"
            ));
            byte[] destination = Files.readAllBytes(textureDirectory.resolve(color + ".png"));
            assertEquals(ASSET_LOCKS.get(color).sha256(), sha256(source));
            assertEquals(ASSET_LOCKS.get(color).sha256(), sha256(destination));
            assertArrayEquals(source, destination);
        }

        Path assets = repository.resolve("neoforge/src/generated/resources/assets/gt6modern");
        JsonObject variants = parse(assets.resolve("blockstates/glowtus.json"))
            .getAsJsonObject("variants");
        assertEquals(
            COLORS.stream().map(color -> "variant=" + COLORS.indexOf(color))
                .collect(java.util.stream.Collectors.toCollection(TreeSet::new)),
            variants.keySet()
        );
        assertEquals(
            COLORS.stream().map(color -> "glowtus_" + color + ".json")
                .collect(java.util.stream.Collectors.toCollection(TreeSet::new)),
            modelNames(assets.resolve("models/block"))
        );
        for (int variant = 0; variant < COLORS.size(); variant++) {
            String color = COLORS.get(variant);
            assertEquals("gt6modern:block/glowtus_" + color,
                variants.getAsJsonObject("variant=" + variant).get("model").getAsString());
            JsonObject model = parse(assets.resolve("models/block/glowtus_" + color + ".json"));
            assertEquals("gt6modern:block/glowtus/" + color,
                model.getAsJsonObject("textures").get("all").getAsString());
            assertEquals("minecraft:cutout", model.get("render_type").getAsString());
            assertEquals("#all", model.getAsJsonObject("textures").get("particle").getAsString(), "lily particle must resolve to its real color texture");
            var element = model.getAsJsonArray("elements").get(0).getAsJsonObject();
            assertEquals(0.25, element.getAsJsonArray("to").get(1).getAsDouble());
            assertEquals(Set.of("up", "down"), element.getAsJsonObject("faces").keySet());
        }
        assertEquals("gt6modern:block/glowtus_black",
            parse(assets.resolve("models/item/glowtus.json")).get("parent").getAsString());
        var overrides = parse(assets.resolve("models/item/glowtus.json")).getAsJsonArray("overrides");
        assertEquals(16, overrides.size());
        for (int color = 0; color < 16; color++) {
            assertEquals(color, overrides.get(color).getAsJsonObject().getAsJsonObject("predicate").get("custom_model_data").getAsInt());
            assertEquals("gt6modern:block/glowtus_" + COLORS.get(color), overrides.get(color).getAsJsonObject().get("model").getAsString());
        }
        try (var models = Files.list(assets.resolve("models/block/tree"))) {
            for (var file : models.filter(path -> path.getFileName().toString().startsWith("stick_")).toList()) {
                var textures = parse(file).getAsJsonObject("textures");
                assertEquals("minecraft:block/oak_log", textures.get("all").getAsString());
                assertEquals("#all", textures.get("particle").getAsString(), "stick particle must resolve to the real oak texture");
            }
        }
    }

    private static Set<String> pngNames(Path directory) throws IOException {
        try (Stream<Path> files = Files.list(directory)) {
            return files.filter(Files::isRegularFile).map(path -> path.getFileName().toString())
                .filter(name -> name.endsWith(".png"))
                .map(name -> name.substring(0, name.length() - 4))
                .collect(java.util.stream.Collectors.toCollection(TreeSet::new));
        }
    }

    private static Set<String> modelNames(Path directory) throws IOException {
        try (Stream<Path> files = Files.list(directory)) {
            return files.filter(Files::isRegularFile).map(path -> path.getFileName().toString())
                .filter(name -> name.startsWith("glowtus_") && name.endsWith(".json"))
                .collect(java.util.stream.Collectors.toCollection(TreeSet::new));
        }
    }

    private static JsonObject parse(Path path) throws IOException {
        return JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static String sha256(byte[] bytes) throws NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private static void copyGlowtusResources(Path source, Path destination) throws IOException {
        copyTree(source.resolve("legacy-reference/src/main/resources/assets/gregtech/textures/blocks/iconsets"),
            destination.resolve("legacy-reference/src/main/resources/assets/gregtech/textures/blocks/iconsets"),
            path -> path.getFileName().toString().startsWith("GLOWTUS_"));
        copyTree(source.resolve("neoforge/src/main/resources/assets/gt6modern/textures/block/glowtus"),
            destination.resolve("neoforge/src/main/resources/assets/gt6modern/textures/block/glowtus"), path -> true);
        copyTree(source.resolve("neoforge/src/generated/resources/assets/gt6modern/blockstates"),
            destination.resolve("neoforge/src/generated/resources/assets/gt6modern/blockstates"),
            path -> path.getFileName().toString().equals("glowtus.json"));
        copyTree(source.resolve("neoforge/src/generated/resources/assets/gt6modern/models/block"),
            destination.resolve("neoforge/src/generated/resources/assets/gt6modern/models/block"),
            path -> path.getFileName().toString().startsWith("glowtus_"));
        copyTree(source.resolve("neoforge/src/generated/resources/assets/gt6modern/models/item"),
            destination.resolve("neoforge/src/generated/resources/assets/gt6modern/models/item"),
            path -> path.getFileName().toString().equals("glowtus.json"));
    }

    private static void copyTree(Path source, Path destination,
            java.util.function.Predicate<Path> include) throws IOException {
        Files.createDirectories(destination);
        try (Stream<Path> files = Files.list(source)) {
            for (Path file : files.filter(Files::isRegularFile).filter(include).toList()) {
                Files.copy(file, destination.resolve(file.getFileName()));
            }
        }
    }

    private static void deleteTree(Path root) throws IOException {
        try (Stream<Path> files = Files.walk(root)) {
            for (Path path : files.sorted(java.util.Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        }
    }

    private static Path repositoryRoot() {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot")).toAbsolutePath();
        assertTrue(Files.isDirectory(root.resolve("legacy-reference")));
        return root;
    }

    private record AssetLock(String sha256) {
    }
}
