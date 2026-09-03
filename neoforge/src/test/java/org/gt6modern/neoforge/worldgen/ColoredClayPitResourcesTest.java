// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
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
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import org.gt6modern.core.worldgen.ColoredClayPitDefinition;
import org.gt6modern.core.worldgen.OverworldColoredClayPits;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.junit.jupiter.api.Test;

class ColoredClayPitResourcesTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        Assumptions.assumeTrue(Files.isDirectory(repositoryRoot().resolve("legacy-reference/src")),
            "legacy-reference sources not present; skipping legacy re-derivation test");
    }
    private static final Set<String> REVIEWED_NETHER_CLAY_RESOURCES = Set.of(
        "neoforge/biome_modifier/add_nether_clay_red.json",
        "worldgen/configured_feature/nether_clay_red.json",
        "worldgen/placed_feature/nether_clay_red.json"
    );
    private static final Map<String, AssetLock> ASSET_LOCKS = Map.of(
        "brown", new AssetLock(505, "da41a22d561d56ab77557c3aba8c8dee8e659dd7fe4fe57db9297a00c96323a0"),
        "yellow", new AssetLock(428, "3fb4ce6729fd5ca99dcd64d7cbf22de82b59caa3e833736fdeb33672b543a67c"),
        "blue", new AssetLock(444, "4c2a70debbcf819e5318da77df4d2d58d3a1bb0cfe4b566519e720c46355fe04"),
        "white", new AssetLock(413, "e39c4fb3660f6c000390c06498a70010ef6f3594b6232b754cb39f891953beb1")
    );

    @Test
    void registrationsMapEachSolidBlockToAnOrdinaryBlockItemAndExistingDrop() {
        assertEquals(4, Gt6Blocks.coloredClayPitBlocks().size());
        assertEquals(4, Gt6Items.coloredClayPitBlockItems().size());
        assertEquals(4, Gt6Blocks.coloredClayPitDrops().size());
        for (ColoredClayPitDefinition definition : OverworldColoredClayPits.definitions()) {
            ResourceLocation blockId = id(definition.targetBlock().path());
            ResourceLocation dropId = id(definition.dropItem().path());
            var block = Gt6Blocks.coloredClayPitBlocks().get(blockId).get();
            var item = Gt6Items.coloredClayPitBlockItems().get(blockId).get();

            assertEquals(blockId, BuiltInRegistries.BLOCK.getKey(block));
            assertEquals(blockId, BuiltInRegistries.ITEM.getKey(item));
            assertSame(item, block.asItem());
            assertEquals(dropId, Gt6Blocks.coloredClayPitDrops().get(blockId));
            assertSame(Gt6Items.catalogStandaloneItems().get(dropId).get(),
                BuiltInRegistries.ITEM.get(dropId));
            assertTrue(block.defaultBlockState().canOcclude());
            assertEquals(
                0.5F,
                block.defaultBlockState().getDestroySpeed(
                    EmptyBlockGetter.INSTANCE,
                    BlockPos.ZERO
                )
            );
            assertEquals(0.5F, block.getExplosionResistance());
            assertEquals(0.5F, Blocks.DIRT.defaultBlockState().getDestroySpeed(
                EmptyBlockGetter.INSTANCE,
                BlockPos.ZERO
            ));
            assertEquals(0.5F, Blocks.DIRT.getExplosionResistance());
            assertEquals(0.6F, Blocks.CLAY.defaultBlockState().getDestroySpeed(
                EmptyBlockGetter.INSTANCE,
                BlockPos.ZERO
            ));
            assertEquals(0.6F, Blocks.CLAY.getExplosionResistance());
        }
    }

    @Test
    void fourConfiguredPlacedAndBiomeModifierGraphsHaveNoSecondRarityGate()
            throws IOException {
        List<String> modifierIds = List.of(
            "add_vanilla_clay_pit",
            "add_vanilla_clay_pit_01_brown",
            "add_vanilla_clay_pit_02_yellow",
            "add_vanilla_clay_pit_03_blue",
            "add_vanilla_clay_pit_04_white"
        );
        assertEquals(modifierIds, modifierIds.stream().sorted().toList());
        JsonObject vanillaModifier = loadJson(
            "/data/gt6modern/neoforge/biome_modifier/" + modifierIds.getFirst() + ".json"
        );
        assertEquals(
            "gt6modern:vanilla_clay_pit",
            vanillaModifier.get("features").getAsString()
        );
        for (int index = 0; index < OverworldColoredClayPits.definitions().size(); index++) {
            ColoredClayPitDefinition definition =
                OverworldColoredClayPits.definitions().get(index);
            String color = definition.legacyRegistration().substring(
                definition.legacyRegistration().lastIndexOf('.') + 1
            );
            String feature = color + "_clay_pit";
            JsonObject configured = loadJson(
                "/data/gt6modern/worldgen/configured_feature/" + feature + ".json"
            );
            assertEquals("gt6modern:vanilla_clay_pit", configured.get("type").getAsString());
            JsonObject config = configured.getAsJsonObject("config");
            assertEquals(1, config.get("chance").getAsInt());
            assertEquals(320, config.get("divider").getAsInt());
            assertEquals(7, config.get("maximum_layers").getAsInt());
            assertEquals(16, config.get("upper_sea_level_offset").getAsInt());
            assertEquals(8, config.get("lower_sea_level_offset").getAsInt());
            assertEquals(definition.targetBlock().toString(), config.get("target_block").getAsString());
            assertEquals(definition.selectionSalt(), config.get("selection_salt").getAsLong());

            JsonObject placed = loadJson(
                "/data/gt6modern/worldgen/placed_feature/" + feature + ".json"
            );
            assertEquals("gt6modern:" + feature, placed.get("feature").getAsString());
            assertTrue(placed.getAsJsonArray("placement").isEmpty());

            JsonObject modifier = loadJson(
                "/data/gt6modern/neoforge/biome_modifier/"
                    + modifierIds.get(index + 1) + ".json"
            );
            assertEquals("neoforge:add_features", modifier.get("type").getAsString());
            assertEquals("#minecraft:is_overworld", modifier.get("biomes").getAsString());
            assertEquals("gt6modern:" + feature, modifier.get("features").getAsString());
            assertEquals("top_layer_modification", modifier.get("step").getAsString());
        }
    }

    @Test
    void resourceTreeContainsExactlyTheReviewedClayPitGraphs() throws IOException {
        Path repository = repositoryRoot();
        Set<String> expectedModifiers = Set.of(
            "add_vanilla_clay_pit.json",
            "add_vanilla_clay_pit_01_brown.json",
            "add_vanilla_clay_pit_02_yellow.json",
            "add_vanilla_clay_pit_03_blue.json",
            "add_vanilla_clay_pit_04_white.json"
        );
        Set<String> expectedFeatures = Set.of(
            "vanilla_clay_pit.json",
            "brown_clay_pit.json",
            "yellow_clay_pit.json",
            "blue_clay_pit.json",
            "white_clay_pit.json"
        );
        Set<String> expectedColoredFeatures = Set.of(
            "brown_clay_pit.json",
            "yellow_clay_pit.json",
            "blue_clay_pit.json",
            "white_clay_pit.json"
        );
        Path dataRoot = repository.resolve("neoforge/src/main/resources/data/gt6modern");

        assertEquals(
            expectedModifiers,
            matchingJsonFiles(
                dataRoot.resolve("neoforge/biome_modifier"),
                json -> json.has("features")
                    && json.get("features").toString().contains("clay_pit")
            )
        );
        Set<String> configuredFeatures = matchingJsonFiles(
            dataRoot.resolve("worldgen/configured_feature"),
            json -> json.has("type")
                && json.get("type").getAsString().equals("gt6modern:vanilla_clay_pit")
        );
        assertEquals(expectedFeatures, configuredFeatures);
        assertEquals(
            expectedColoredFeatures,
            configuredFeatures.stream()
                .filter(name -> !name.equals("vanilla_clay_pit.json"))
                .collect(java.util.stream.Collectors.toUnmodifiableSet())
        );
        Set<String> placedFeatures = matchingJsonFiles(
            dataRoot.resolve("worldgen/placed_feature"),
            json -> json.has("feature")
                && json.get("feature").getAsString().contains("clay_pit")
        );
        assertEquals(expectedFeatures, placedFeatures);
        assertEquals(
            expectedColoredFeatures,
            placedFeatures.stream()
                .filter(name -> !name.equals("vanilla_clay_pit.json"))
                .collect(java.util.stream.Collectors.toUnmodifiableSet())
        );

        try (Stream<Path> resources = Files.walk(dataRoot)) {
            resources.filter(Files::isRegularFile)
                .filter(path -> path.getFileName().toString().endsWith(".json"))
                .forEach(path -> assertNoExcludedClayPitIdentity(dataRoot, path));
        }
    }

    @Test
    void blockLootModelsLocalizationAndShovelTagAreComplete() throws IOException {
        JsonObject enUs = loadJson("/assets/gt6modern/lang/en_us.json");
        JsonObject zhCn = loadJson("/assets/gt6modern/lang/zh_cn.json");
        JsonObject shovel = loadJson("/data/minecraft/tags/block/mineable/shovel.json");
        List<String> shovelValues = shovel.getAsJsonArray("values").asList().stream()
            .map(value -> value.getAsString()).toList();

        for (ColoredClayPitDefinition definition : OverworldColoredClayPits.definitions()) {
            String blockPath = definition.targetBlock().path();
            String blockId = definition.targetBlock().toString();
            String key = "block.gt6modern." + blockPath;
            assertTrue(enUs.has(key));
            assertTrue(zhCn.has(key));
            assertTrue(shovelValues.contains(blockId));

            JsonObject blockstate = loadJson(
                "/assets/gt6modern/blockstates/" + blockPath + ".json"
            );
            assertEquals(
                "gt6modern:block/" + blockPath,
                blockstate.getAsJsonObject("variants").getAsJsonObject("")
                    .get("model").getAsString()
            );
            JsonObject blockModel = loadJson(
                "/assets/gt6modern/models/block/" + blockPath + ".json"
            );
            assertEquals("minecraft:block/cube_all", blockModel.get("parent").getAsString());
            assertEquals(
                "gt6modern:block/" + blockPath,
                blockModel.getAsJsonObject("textures").get("all").getAsString()
            );
            JsonObject itemModel = loadJson(
                "/assets/gt6modern/models/item/" + blockPath + ".json"
            );
            assertEquals("gt6modern:block/" + blockPath, itemModel.get("parent").getAsString());

            JsonObject loot = loadJson(
                "/data/gt6modern/loot_table/blocks/" + blockPath + ".json"
            );
            assertEquals(Set.of("type", "pools", "random_sequence"), loot.keySet());
            assertEquals("minecraft:block", loot.get("type").getAsString());
            assertEquals("gt6modern:blocks/" + blockPath,
                loot.get("random_sequence").getAsString());
            assertEquals(1, loot.getAsJsonArray("pools").size());
            JsonObject pool = loot.getAsJsonArray("pools").get(0).getAsJsonObject();
            assertEquals(
                Set.of("bonus_rolls", "conditions", "entries", "rolls"),
                pool.keySet()
            );
            assertEquals(0.0F, pool.get("bonus_rolls").getAsFloat());
            assertEquals(1.0F, pool.get("rolls").getAsFloat());
            assertEquals(1, pool.getAsJsonArray("conditions").size());
            assertEquals(
                Set.of("condition"),
                pool.getAsJsonArray("conditions").get(0).getAsJsonObject().keySet()
            );
            assertEquals(
                "minecraft:survives_explosion",
                pool.getAsJsonArray("conditions").get(0).getAsJsonObject()
                    .get("condition").getAsString()
            );
            assertEquals(1, pool.getAsJsonArray("entries").size());
            JsonObject entry = pool.getAsJsonArray("entries").get(0).getAsJsonObject();
            assertEquals(Set.of("type", "functions", "name"), entry.keySet());
            assertEquals("minecraft:item", entry.get("type").getAsString());
            assertEquals(definition.dropItem().toString(), entry.get("name").getAsString());
            assertEquals(1, entry.getAsJsonArray("functions").size());
            JsonObject function = entry.getAsJsonArray("functions").get(0).getAsJsonObject();
            assertEquals(Set.of("count", "function"), function.keySet());
            assertEquals("minecraft:set_count", function.get("function").getAsString());
            assertEquals(
                4,
                function.get("count").getAsInt()
            );
        }
    }

    @Test
    void importedTextureBytesExactlyMatchPinnedLegacySourcesAndLocks()
            throws IOException, NoSuchAlgorithmException {
        Path repository = repositoryRoot();
        for (var entry : ASSET_LOCKS.entrySet()) {
            String color = entry.getKey();
            AssetLock lock = entry.getValue();
            Path source = repository.resolve(
                "legacy-reference/src/main/resources/assets/gregtech/textures/blocks/iconsets/CLAY_"
                    + color.toUpperCase(java.util.Locale.ROOT) + ".png"
            );
            byte[] sourceBytes = Files.readAllBytes(source);
            byte[] destinationBytes;
            try (InputStream destination = getResource(
                    "/assets/gt6modern/textures/block/" + color + "_clay.png")) {
                assertNotNull(destination);
                destinationBytes = destination.readAllBytes();
            }

            assertEquals(lock.bytes(), sourceBytes.length);
            assertEquals(lock.sha256(), sha256(sourceBytes));
            assertEquals(lock.sha256(), sha256(destinationBytes));
            assertArrayEquals(sourceBytes, destinationBytes);
        }
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("gt6modern", path);
    }

    private static JsonObject loadJson(String path) throws IOException {
        try (InputStream input = getResource(path)) {
            assertNotNull(input, "Missing resource: " + path);
            return JsonParser.parseReader(
                new InputStreamReader(input, StandardCharsets.UTF_8)
            ).getAsJsonObject();
        }
    }

    private static Set<String> matchingJsonFiles(
        Path directory,
        Predicate<JsonObject> predicate
    ) throws IOException {
        Set<String> names = new TreeSet<>();
        try (Stream<Path> resources = Files.list(directory)) {
            for (Path path : resources.filter(Files::isRegularFile).toList()) {
                JsonObject json = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
                if (predicate.test(json)) {
                    names.add(path.getFileName().toString());
                }
            }
        }
        return names;
    }

    private static void assertNoExcludedClayPitIdentity(Path dataRoot, Path path) {
        try {
            String relativePath = dataRoot.relativize(path).toString().replace('\\', '/');
            String evidence = relativePath + "\n" + Files.readString(path);
            String normalized = evidence.toLowerCase(java.util.Locale.ROOT);
            boolean excludedIdentity = normalized.contains("red_clay")
                || normalized.contains("pit.clay.red")
                || normalized.contains("pfaa")
                || normalized.contains("nether");
            boolean clayPitResource = normalized.contains("clay_pit")
                || normalized.contains("pit.clay")
                || normalized.contains("clay") && excludedIdentity;
            if (!clayPitResource) {
                return;
            }
            if (REVIEWED_NETHER_CLAY_RESOURCES.contains(relativePath)) {
                return;
            }
            assertFalse(normalized.contains("red_clay"), evidence);
            assertFalse(normalized.contains("pit.clay.red"), evidence);
            assertFalse(normalized.contains("pfaa"), evidence);
            assertFalse(normalized.contains("nether"), evidence);
        } catch (IOException exception) {
            throw new AssertionError("Could not inspect clay-pit resource " + path, exception);
        }
    }

    private static InputStream getResource(String path) {
        return ColoredClayPitResourcesTest.class.getResourceAsStream(path);
    }

    private static String sha256(byte[] bytes) throws NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private static Path repositoryRoot() {
        Path candidate = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        while (candidate != null && !Files.isDirectory(candidate.resolve("legacy-reference"))) {
            candidate = candidate.getParent();
        }
        assertNotNull(candidate, "Could not locate repository root from user.dir");
        return candidate;
    }

    private record AssetLock(int bytes, String sha256) {
    }
}
