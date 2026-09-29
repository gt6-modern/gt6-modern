// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import org.junit.jupiter.api.Test;

/**
 * Issue #324 acceptance hardening: a loot-modifier JSON resource is only real
 * if the actual serializer codec can decode it. The original guard asserted
 * field presence only, so a modifier without the mandatory {@code conditions}
 * key shipped while every real dedicated server logged
 * {@code No key conditions in MapLike[...]} and silently dropped the behavior.
 *
 * <p>This guard decodes every modifier JSON under the data resource roots
 * ({@code data/<ns>/loot_modifiers/<name>.json})
 * through the production {@link Gt6Loot#serializers()} registry
 * snapshot (same codecs the DeferredRegister installs), and cross-checks the
 * NeoForge registry file so an unregistered or misspelled modifier fails the
 * unit gate instead of a live server.</p>
 */
class GlobalLootModifierDecodeTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    /** Every modifier JSON under {@code data/<namespace>/loot_modifiers/}. */
    private static List<Path> modifierJsons() throws Exception {
        Path dataRoot = Path.of(
            System.getProperty("gt6modern.repoRoot"),
            "neoforge", "src", "main", "resources", "data");
        assertTrue(Files.isDirectory(dataRoot), "missing data resource root " + dataRoot);
        try (Stream<Path> files = Files.walk(dataRoot)) {
            List<Path> found = files.filter(path -> {
                    Path relative = dataRoot.relativize(path);
                    return relative.getNameCount() == 3
                        && relative.getName(1).toString().equals("loot_modifiers")
                        && path.toString().endsWith(".json")
                        && !relative.getName(0).toString().equals("neoforge");
                })
                .toList();
            assertTrue(found.size() >= 1, "no loot modifier JSON resources found");
            return found;
        }
    }

    private static JsonObject readModifier(Path path) throws Exception {
        try (InputStream input = Files.newInputStream(path)) {
            return JsonParser.parseReader(
                new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test
    void everyModifierJsonDecodesWithItsRealSerializerCodec() throws Exception {
        Map<ResourceLocation, com.mojang.serialization.MapCodec<? extends IGlobalLootModifier>>
            serializers = Gt6Loot.serializers();
        for (Path path : modifierJsons()) {
            JsonObject json = readModifier(path);
            assertTrue(json.has("type"), "modifier " + path + " has no type");
            ResourceLocation type = ResourceLocation.parse(json.get("type").getAsString());
            var codec = serializers.get(type);
            assertNotNull(codec,
                () -> type + " in " + path.getFileName() + " is not a registered modifier serializer");
            try {
                codec.codec().parse(
                    REGISTRIES.createSerializationContext(JsonOps.INSTANCE), json).getOrThrow();
            } catch (RuntimeException decodeError) {
                throw new AssertionError(
                    type + " in " + path.getFileName() + " failed to decode: " + decodeError.getMessage(),
                    decodeError);
            }
        }
    }

    /**
     * The exact defect of issue #324: without the mandatory {@code conditions}
     * key the real codec must reject the JSON, so this guard goes red on the
     * original broken payload instead of letting a server fail silently.
     */
    @Test
    void missingConditionsKeyMustFailTheRealCodec() throws Exception {
        Path modifier = modifierJsons().stream()
            .filter(path -> path.getFileName().toString().equals("small_ore_drop.json"))
            .findFirst().orElseThrow();
        JsonObject broken = readModifier(modifier);
        broken.remove("conditions");
        var codec = Gt6Loot.serializers()
            .get(ResourceLocation.parse(broken.get("type").getAsString()));
        assertNotNull(codec, "gt6modern:small_ore_drop must stay registered");
        try {
            codec.codec().parse(
                REGISTRIES.createSerializationContext(JsonOps.INSTANCE), broken).getOrThrow();
            org.junit.jupiter.api.Assertions.fail(
                "a modifier without 'conditions' must fail the real codec (NeoForge "
                    + "LootModifier.codecStart declares the key mandatory)");
        } catch (RuntimeException decodeError) {
            assertTrue(String.valueOf(decodeError.getMessage()).contains("conditions"),
                () -> "expected a conditions-related decode error, got: " + decodeError.getMessage());
        }
    }

    /**
     * Every discovered modifier JSON must be listed in the NeoForge registry
     * file, and every listed entry must resolve to a known serializer: the
     * load path silently ignores both kinds of drift.
     */
    @Test
    void registryFileAndModifierResourcesStayInSync() throws Exception {
        JsonObject registry;
        try (InputStream input = GlobalLootModifierDecodeTest.class.getResourceAsStream(
                "/data/neoforge/loot_modifiers/global_loot_modifiers.json")) {
            assertNotNull(input, "missing /data/neoforge/loot_modifiers/global_loot_modifiers.json");
            registry = JsonParser.parseReader(
                new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        var listed = registry.getAsJsonArray("entries").asList().stream()
            .map(element -> ResourceLocation.parse(element.getAsString()))
            .toList();
        var serializers = Gt6Loot.serializers();
        List<Path> resources = modifierJsons();

        // Registry entries address modifier resources by their resource id
        // (data/<ns>/loot_modifiers/<name>.json -> <ns>:<name>), while each
        // resource's "type" selects the serializer that must decode it.
        Map<ResourceLocation, ResourceLocation> idToType = new LinkedHashMap<>();
        for (Path path : resources) {
            String fileName = path.getFileName().toString();
            ResourceLocation id = ResourceLocation.parse(
                path.getParent().getParent().getFileName().toString()
                    + ":" + fileName.substring(0, fileName.length() - ".json".length()));
            ResourceLocation type = ResourceLocation.parse(readModifier(path).get("type").getAsString());
            idToType.put(id, type);
        }

        assertEquals(idToType.keySet().size(), listed.size(),
            "every modifier JSON must be listed exactly once in the registry file");
        for (Map.Entry<ResourceLocation, ResourceLocation> entry : idToType.entrySet()) {
            assertTrue(listed.contains(entry.getKey()),
                () -> entry.getKey() + " exists as a resource but is not listed in global_loot_modifiers.json");
            assertTrue(serializers.containsKey(entry.getValue()),
                () -> entry.getValue() + " (referenced by " + entry.getKey() + ") has no registered serializer");
        }
        for (ResourceLocation id : listed) {
            assertTrue(idToType.containsKey(id),
                () -> id + " is listed in global_loot_modifiers.json but has no modifier resource");
        }
    }
}
