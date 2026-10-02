// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Map;
import net.minecraft.util.RandomSource;
import org.gt6modern.core.loot.Gt6VanillaChestLoot;
import org.junit.jupiter.api.Test;

/**
 * Platform lock for the GAP-7 vanilla-chest injection (global loot modifiers)
 * and the D-4 replacement mapping (pinned legacy {@code 3703e403}).
 */
class Gt6ChestInjectionTest {

    @Test
    void everyCategoryHasAModifierJsonBoundToTheVanillaTable() {
        for (Map.Entry<String, String> mapping : Gt6VanillaChestLoot.VANILLA_TABLES.entrySet()) {
            JsonObject root = read("/data/gt6modern/loot_modifiers/chest_injection_"
                + mapping.getKey() + ".json");
            assertEquals("gt6modern:chest_injection", root.get("type").getAsString(),
                mapping.getKey());
            assertEquals(mapping.getKey(), root.get("category").getAsString(), mapping.getKey());
            String bound = root.getAsJsonArray("conditions").get(0).getAsJsonObject()
                .get("loot_table_id").getAsString();
            assertEquals(mapping.getValue(), bound, mapping.getKey());
        }
    }

    @Test
    void theGlobalModifierRegistryListsAllTenInjections() {
        JsonObject root = read("/data/neoforge/loot_modifiers/global_loot_modifiers.json");
        assertEquals(11, root.getAsJsonArray("entries").size(),
            "small_ore_drop + the ten chest injections");
    }

    @Test
    void theWeightedPickRespectsResolvabilityAndTheCountBand() {
        var pool = Gt6VanillaChestLoot.injections("dungeonChest");
        RandomSource random = RandomSource.create(42L);
        for (int i = 0; i < 500; i++) {
            var roll = Gt6ChestInjectionModifier.pick("dungeonChest", pool, random);
            var injection = pool.stream()
                .filter(candidate -> candidate.ref() == roll.ref())
                .findFirst().orElseThrow();
            assertTrue(Gt6VanillaChestLoot.resolvable(injection),
                "guarded entries must never be picked: " + injection);
            assertTrue(roll.count() >= injection.minCount()
                && roll.count() <= injection.maxCount(), roll.toString());
        }
    }

    @Test
    void picksAreDeterministicForASeededRandom() {
        var pool = Gt6VanillaChestLoot.injections("villageBlacksmith");
        var a = Gt6ChestInjectionModifier.pick("villageBlacksmith", pool, RandomSource.create(20261002L));
        var b = Gt6ChestInjectionModifier.pick("villageBlacksmith", pool, RandomSource.create(20261002L));
        assertEquals(a.ref(), b.ref());
        assertEquals(a.count(), b.count());
    }

    @Test
    void theReplacementReverseMapResolvesEveryReplacedCategory() {
        for (String category : Gt6VanillaChestLoot.REPLACED) {
            String table = Gt6VanillaChestLoot.VANILLA_TABLES.get(category);
            assertNotNull(table, category);
            assertEquals(category, Gt6ChestReplacement.categoryFor(
                net.minecraft.resources.ResourceLocation.parse(table)), category);
        }
        assertEquals(null, Gt6ChestReplacement.categoryFor(
            net.minecraft.resources.ResourceLocation.parse("minecraft:chests/shipwreck_treasure")));
    }

    private static JsonObject read(String resource) {
        InputStream stream = Gt6ChestInjectionTest.class.getResourceAsStream(resource);
        assertNotNull(stream, resource + " missing");
        return JsonParser.parseReader(new InputStreamReader(stream,
            java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
    }
}
