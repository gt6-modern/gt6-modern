// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class Gt6BlocksTest {
    private static final Set<String> ORE_PATHS = Set.of(
        "iron_ore",
        "deepslate_iron_ore",
        "copper_ore",
        "deepslate_copper_ore",
        "gold_ore",
        "deepslate_gold_ore",
        "tin_ore",
        "deepslate_tin_ore"
    );

    @Test
    void onlyStarterElementOreVariantsBecomeBlocks() {
        assertEquals(
            ORE_PATHS,
            Gt6Blocks.oreBlocks().keySet().stream()
                .map(ResourceLocation::getPath)
                .collect(java.util.stream.Collectors.toUnmodifiableSet())
        );
        assertEquals(8, Gt6Blocks.oreBlocks().size());
        assertThrows(UnsupportedOperationException.class, Gt6Blocks.oreBlocks()::clear);
    }

    @Test
    void everyStarterOreBlockHasAnExplosionSafeSelfDropTable() throws Exception {
        for (String path : ORE_PATHS) {
            String resource = "data/gt6modern/loot_table/blocks/" + path + ".json";
            try (InputStream input = getClass().getClassLoader().getResourceAsStream(resource)) {
                if (input == null) {
                    throw new AssertionError("Missing loot table: " + resource);
                }
                String json = new String(input.readAllBytes(), StandardCharsets.UTF_8);
                org.junit.jupiter.api.Assertions.assertTrue(
                    json.contains("\"name\": \"gt6modern:" + path + "\"")
                );
                org.junit.jupiter.api.Assertions.assertTrue(
                    json.contains("\"condition\": \"minecraft:survives_explosion\"")
                );
            }
        }
    }

    @Test
    void kineticCrusherHasAStableWorldIdentity() {
        assertEquals("kinetic_crusher", Gt6Blocks.KINETIC_CRUSHER_ID.getPath());
        assertEquals("bronze_steam_engine", Gt6Blocks.BRONZE_STEAM_ENGINE_ID.getPath());
        assertEquals("bronze_fluid_pipe", Gt6Blocks.BRONZE_FLUID_PIPE_ID.getPath());
        assertEquals("brass_item_pipe", Gt6Blocks.BRASS_ITEM_PIPE_ID.getPath());
        assertEquals(113, Gt6Blocks.selfDroppingBlockIds().size());
        assertEquals(119, Gt6Blocks.catalogFormBlocks().size());
        assertEquals(101, Gt6Blocks.catalogStandaloneBlocks().size());
        assertThrows(
            UnsupportedOperationException.class,
            () -> Gt6Blocks.selfDroppingBlockIds().clear()
        );
    }
}
