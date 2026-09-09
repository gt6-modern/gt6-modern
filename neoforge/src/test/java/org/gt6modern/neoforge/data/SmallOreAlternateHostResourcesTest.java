// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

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
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.gt6modern.neoforge.registration.StarterOreBlockFamilies;
import org.junit.jupiter.api.Test;

/** Resource and deterministic-enumeration locks for WD.setSmallOre alt hosts. */
class SmallOreAlternateHostResourcesTest {
    @Test
    void exactHostFamiliesUseTheLegacyToolClassesWithoutCrossContamination()
            throws IOException {
        Set<String> shovel = values(
            "/data/minecraft/tags/block/mineable/shovel.json"
        ).stream().collect(Collectors.toUnmodifiableSet());
        Set<String> pickaxe = values(
            "/data/minecraft/tags/block/mineable/pickaxe.json"
        ).stream().collect(Collectors.toUnmodifiableSet());

        for (StarterOreBlockFamilies.Family family : StarterOreBlockFamilies.entries()) {
            if (family.hasGravelSmallOre()) {
                assertTaggedOnly(
                    family.gravelSmallId().toString(), shovel, pickaxe, "gravel"
                );
            }
            if (family.hasSandSmallOre()) {
                assertTaggedOnly(
                    family.sandSmallId().toString(), shovel, pickaxe, "sand"
                );
            }
            if (family.hasNetherrackSmallOre()) {
                assertTaggedOnly(
                    family.netherrackSmallId().toString(), pickaxe, shovel, "netherrack"
                );
            }
            if (family.hasEndStoneSmallOre()) {
                assertTaggedOnly(
                    family.endStoneSmallId().toString(), pickaxe, shovel, "end stone"
                );
            }
        }
    }

    @Test
    void generatedCommonTagsPreserveTheDeclaredHostEnumerationOrder()
            throws IOException {
        assertEquals(withLayerHosts("cooperite", List.of(
            "gt6modern:gravel_small_cooperite_ore",
            "gt6modern:sand_small_cooperite_ore",
            "gt6modern:netherrack_small_cooperite_ore",
            "gt6modern:end_stone_small_cooperite_ore"
        )), values("/data/c/tags/item/small_ores/cooperite.json"));

        assertEquals(withLayerHosts("copper", List.of(
            "gt6modern:small_copper_ore",
            "gt6modern:deepslate_small_copper_ore",
            "gt6modern:gravel_small_copper_ore",
            "gt6modern:sand_small_copper_ore",
            "gt6modern:netherrack_small_copper_ore"
        )), values("/data/c/tags/item/small_ores/copper.json"));

        assertEquals(withLayerHosts("endium", List.of(
            "gt6modern:gravel_small_endium_ore",
            "gt6modern:sand_small_endium_ore",
            "gt6modern:end_stone_small_endium_ore"
        )), values("/data/c/tags/item/small_ores/endium.json"));

        assertEquals(withLayerHosts("ferberite", List.of(
            "gt6modern:gravel_small_ferberite_ore",
            "gt6modern:sand_small_ferberite_ore",
            "gt6modern:netherrack_small_ferberite_ore"
        )), values("/data/c/tags/item/small_ores/ferberite.json"));

        assertEquals(withLayerHosts("brown_aventurine", List.of(
            "gt6modern:small_brown_aventurine_ore",
            "gt6modern:deepslate_small_brown_aventurine_ore",
            "gt6modern:gravel_small_brown_aventurine_ore",
            "gt6modern:sand_small_brown_aventurine_ore"
        )), values("/data/c/tags/item/small_ores/brown_aventurine.json"));

        assertEquals(withLayerHosts("red_jasper", List.of(
            "gt6modern:small_red_jasper_ore",
            "gt6modern:deepslate_small_red_jasper_ore",
            "gt6modern:gravel_small_red_jasper_ore",
            "gt6modern:sand_small_red_jasper_ore"
        )), values("/data/c/tags/item/small_ores/red_jasper.json"));

        assertEquals(withLayerHosts("hawk_s_eye", List.of(
            "gt6modern:small_hawk_s_eye_ore",
            "gt6modern:deepslate_small_hawk_s_eye_ore",
            "gt6modern:gravel_small_hawk_s_eye_ore",
            "gt6modern:sand_small_hawk_s_eye_ore"
        )), values("/data/c/tags/item/small_ores/hawk_s_eye.json"));

        assertEquals(withLayerHosts("black_eye", List.of(
            "gt6modern:small_black_eye_ore",
            "gt6modern:deepslate_small_black_eye_ore",
            "gt6modern:gravel_small_black_eye_ore",
            "gt6modern:sand_small_black_eye_ore"
        )), values("/data/c/tags/item/small_ores/black_eye.json"));

        assertEquals(withLayerHosts("tiger_iron", List.of(
            "gt6modern:small_tiger_iron_ore",
            "gt6modern:deepslate_small_tiger_iron_ore",
            "gt6modern:gravel_small_tiger_iron_ore",
            "gt6modern:sand_small_tiger_iron_ore"
        )), values("/data/c/tags/item/small_ores/tiger_iron.json"));
    }

    private static List<String> withLayerHosts(String material, List<String> ordinary) {
        // This is a cross-consumer contract: the generated tag must contain
        // exactly the separately source-verified host catalog, after the legacy
        // ordinary host list. No filtering of actual resource values is allowed.
        return java.util.stream.Stream.concat(ordinary.stream(),
            org.gt6modern.core.worldgen.StoneLayerOreHosts.entries().stream()
                .filter(entry -> entry.small() && entry.material().value().path().equals(material))
                .map(entry -> entry.id().toString())).toList();
    }

    private static void assertTaggedOnly(
        String id,
        Set<String> expected,
        Set<String> forbidden,
        String host
    ) {
        assertTrue(expected.contains(id), () -> host + " carrier missing tool tag: " + id);
        assertFalse(forbidden.contains(id), () -> host + " carrier has wrong tool tag: " + id);
    }

    private static List<String> values(String path) throws IOException {
        try (InputStream input = SmallOreAlternateHostResourcesTest.class
                .getResourceAsStream(path)) {
            assertNotNull(input, "Missing generated resource: " + path);
            JsonObject object = JsonParser.parseReader(
                new InputStreamReader(input, StandardCharsets.UTF_8)
            ).getAsJsonObject();
            return object.getAsJsonArray("values").asList().stream()
                .map(element -> element.getAsString())
                .toList();
        }
    }
}
