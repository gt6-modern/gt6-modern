// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import org.gt6modern.core.worldgen.NetherRackPayload;
import org.junit.jupiter.api.Test;

class NetherRackWorldgenResourcesTest {
    private static final String KNOWN_VANILLA_TEXTURE = "minecraft:block/stone";

    @Test
    void threeResourcesFormOneExactNetherActivationGraph() throws IOException {
        JsonObject configured = load(
            "/data/gt6modern/worldgen/configured_feature/nether_rocks.json"
        );
        assertEquals("gt6modern:nether_rocks", configured.get("type").getAsString());
        assertEquals(new JsonObject(), configured.getAsJsonObject("config"));

        JsonObject placed = load(
            "/data/gt6modern/worldgen/placed_feature/nether_rocks.json"
        );
        assertEquals("gt6modern:nether_rocks", placed.get("feature").getAsString());
        assertEquals(0, placed.getAsJsonArray("placement").size());

        JsonObject modifier = load(
            "/data/gt6modern/neoforge/biome_modifier/add_nether_quartz_surface_rocks.json"
        );
        assertEquals("neoforge:add_features", modifier.get("type").getAsString());
        assertEquals("#minecraft:is_nether", modifier.get("biomes").getAsString());
        assertEquals("gt6modern:nether_rocks", modifier.get("features").getAsString());
        assertEquals("underground_ores", modifier.get("step").getAsString());
        assertEquals(Set.of("type", "biomes", "features", "step"), modifier.keySet());
        assertFalse(resourceExists(
            "/data/gt6modern/neoforge/biome_modifier/add_nether_surface_rocks.json"
        ));
    }

    @Test
    void oneBlockstateReferencesExactlyTenPersistedBlockModels() throws IOException {
        JsonObject blockstate = load(
            "/assets/gt6modern/blockstates/nether_rock_indicator.json"
        );
        JsonObject variants = blockstate.getAsJsonObject("variants");
        Set<String> expectedKeys = new TreeSet<>();
        Set<String> expectedModels = new TreeSet<>();
        for (NetherRackPayload payload : NetherRackPayload.values()) {
            String serialized = payload.serializedName();
            expectedKeys.add("variant=" + serialized);
            expectedModels.add("gt6modern:block/nether_rock_indicator_" + serialized);
            assertNotNull(load(
                "/assets/gt6modern/models/block/nether_rock_indicator_"
                    + serialized + ".json"
            ));
        }
        assertEquals(expectedKeys, variants.keySet());
        assertEquals(expectedModels, variants.entrySet().stream()
            .map(entry -> entry.getValue().getAsJsonObject().get("model").getAsString())
            .collect(java.util.stream.Collectors.toCollection(TreeSet::new)));
    }

    /**
     * D185: every texture referenced by a rack model must exist in the pinned
     * vanilla resource pack. The old suite only asserted that ten model files
     * exist, so {@code minecraft:block/basalt} and
     * {@code minecraft:block/ancient_debris} — neither a real 1.21.1 texture —
     * shipped unnoticed until a real client logged the missing textures.
     */
    @Test
    void everyRackTextureResolvesInTheVanillaResourcePack() throws IOException {
        assertTrue(
            org.gt6modern.neoforge.data.VanillaResourcePackTextures
                .blockTextureExists(KNOWN_VANILLA_TEXTURE),
            "vanilla resource pack did not yield its control texture; the resolution "
                + "check below would be vacuous");
        Set<String> missing = new TreeSet<>();
        for (NetherRackPayload payload : NetherRackPayload.values()) {
            String serialized = payload.serializedName();
            JsonObject textures = load(
                "/assets/gt6modern/models/block/nether_rock_indicator_"
                    + serialized + ".json"
            ).getAsJsonObject("textures");
            for (String key : textures.keySet()) {
                String value = textures.get(key).getAsString();
                if (value.startsWith("minecraft:block/")
                    && !org.gt6modern.neoforge.data.VanillaResourcePackTextures
                        .blockTextureExists(value)) {
                    missing.add(serialized + " -> " + key + " = " + value);
                }
            }
        }
        assertEquals(Set.of(), missing,
            "Nether rack models reference vanilla textures that do not exist; a real "
                + "client renders these as missing (magenta):");
    }

    /**
     * D185: the two {@code cube_column} payloads must use their side texture for
     * the four sides and their top texture for {@code up}/{@code down}; the
     * {@code cube_all} payloads must keep a single {@code all} texture so their
     * models stay byte-identical.
     */
    @Test
    void columnPayloadsSplitEndAndSideTextures() throws IOException {
        JsonObject basalt = load(
            "/assets/gt6modern/models/block/nether_rock_indicator_basalt_rock.json"
        );
        JsonObject basaltTextures = basalt.getAsJsonObject("textures");
        assertEquals("minecraft:block/basalt_side",
            basaltTextures.get("all").getAsString());
        assertEquals("minecraft:block/basalt_top",
            basaltTextures.get("end").getAsString());

        JsonObject faces = basalt.getAsJsonArray("elements").get(0)
            .getAsJsonObject().getAsJsonObject("faces");
        assertEquals("#end", faces.getAsJsonObject("up").get("texture").getAsString());
        assertEquals("#end", faces.getAsJsonObject("down").get("texture").getAsString());
        for (String side : Set.of("north", "south", "east", "west")) {
            assertEquals("#all", faces.getAsJsonObject(side).get("texture").getAsString());
        }

        for (String payload : Set.of("ancient_debris_raw_ore", "ancient_debris_rock")) {
            JsonObject textures = load(
                "/assets/gt6modern/models/block/nether_rock_indicator_"
                    + payload + ".json"
            ).getAsJsonObject("textures");
            assertEquals("minecraft:block/ancient_debris_side",
                textures.get("all").getAsString(), payload);
            assertEquals("minecraft:block/ancient_debris_top",
                textures.get("end").getAsString(), payload);
        }

        for (String payload : Set.of("obsidian_rock", "nether_quartz_gem", "empty", "glowstone_gem", "blackstone_rock", "flint")) {
            JsonObject textures = load(
                "/assets/gt6modern/models/block/nether_rock_indicator_"
                    + payload + ".json"
            ).getAsJsonObject("textures");
            assertFalse(textures.has("end"),
                payload + " is a cube_all payload and must not gain an end texture");
        }
    }

    @Test
    void rackHasNoItemModelOrStaticLootTable() throws IOException {
        assertFalse(resourceExists(
            "/assets/gt6modern/models/item/nether_rock_indicator.json"
        ));
        assertFalse(resourceExists(
            "/data/gt6modern/loot_table/blocks/nether_rock_indicator.json"
        ));
        Path generated = Path.of(System.getProperty("gt6modern.repoRoot"))
            .resolve("neoforge/src/generated/resources");
        try (var paths = Files.walk(generated)) {
            Set<String> rackFiles = paths.filter(Files::isRegularFile)
                .map(path -> generated.relativize(path).toString().replace('\\', '/'))
                .filter(path -> path.contains("nether_rock_indicator"))
                .collect(java.util.stream.Collectors.toCollection(TreeSet::new));
            Set<String> expected = new TreeSet<>();
            expected.add("assets/gt6modern/blockstates/nether_rock_indicator.json");
            for (NetherRackPayload payload : NetherRackPayload.values()) {
                expected.add("assets/gt6modern/models/block/nether_rock_indicator_"
                    + payload.serializedName() + ".json");
            }
            assertEquals(expected, rackFiles);
        }
    }

    private static boolean resourceExists(String path) throws IOException {
        try (InputStream input = NetherRackWorldgenResourcesTest.class
                .getResourceAsStream(path)) {
            return input != null;
        }
    }

    private static JsonObject load(String path) throws IOException {
        try (InputStream input = NetherRackWorldgenResourcesTest.class
                .getResourceAsStream(path)) {
            assertNotNull(input, "Missing Nether rack resource: " + path);
            return JsonParser.parseReader(
                new InputStreamReader(input, StandardCharsets.UTF_8)
            ).getAsJsonObject();
        }
    }
}
