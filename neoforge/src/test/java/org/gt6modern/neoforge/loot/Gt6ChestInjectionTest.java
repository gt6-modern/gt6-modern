// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import org.gt6modern.core.loot.Gt6VanillaChestLoot;
import org.junit.jupiter.api.Test;

/**
 * Platform lock for the GAP-7 vanilla-chest injection (global loot modifiers)
 * and the D-4 replacement mapping (pinned legacy {@code 3703e403}).
 *
 * <p>B00 repair: the ten chest-injection resource paths and manifest IDs were
 * invalid {@link ResourceLocation}s because of their camelCase suffixes. The
 * legacy category keys stay camelCase; only the resource path suffix is
 * lowercase-ASCII. This test therefore carries an explicit legacy-category to
 * resource-suffix mapping and never reconstructs gameplay keys from
 * normalized IDs.</p>
 */
class Gt6ChestInjectionTest {

    /**
     * The explicit legacy category key to lowercase resource-path suffix
     * mapping. Verified to cover exactly
     * {@link Gt6VanillaChestLoot#VANILLA_TABLES}'s keys.
     */
    private static final Map<String, String> CATEGORY_TO_RESOURCE_SUFFIX = Map.ofEntries(
        Map.entry("bonusChest", "bonuschest"),
        Map.entry("dungeonChest", "dungeonchest"),
        Map.entry("mineshaftCorridor", "mineshaftcorridor"),
        Map.entry("pyramidDesertyChest", "pyramiddesertychest"),
        Map.entry("pyramidJungleChest", "pyramidjunglechest"),
        Map.entry("pyramidJungleDispenser", "pyramidjungledispenser"),
        Map.entry("strongholdCorridor", "strongholdcorridor"),
        Map.entry("strongholdCrossing", "strongholdcrossing"),
        Map.entry("strongholdLibrary", "strongholdlibrary"),
        Map.entry("villageBlacksmith", "villageblacksmith"));

    @Test
    void theExplicitMappingCoversExactlyTheVanillaTableCategories() {
        assertEquals(Gt6VanillaChestLoot.VANILLA_TABLES.keySet(),
            CATEGORY_TO_RESOURCE_SUFFIX.keySet(),
            "mapping must cover exactly the legacy category keys");
        assertEquals(Gt6VanillaChestLoot.VANILLA_TABLES.size(), CATEGORY_TO_RESOURCE_SUFFIX.size());
    }

    @Test
    void everyCategoryHasAModifierJsonBoundToTheVanillaTable() {
        for (Map.Entry<String, String> mapping : Gt6VanillaChestLoot.VANILLA_TABLES.entrySet()) {
            String category = mapping.getKey();
            String suffix = CATEGORY_TO_RESOURCE_SUFFIX.get(category);
            assertNotNull(suffix, "no resource suffix for " + category);
            JsonObject root = read("/data/gt6modern/loot_modifiers/chest_injection_"
                + suffix + ".json");
            assertEquals("gt6modern:chest_injection", root.get("type").getAsString(),
                category);
            assertEquals(category, root.get("category").getAsString(), category);
            var conditions = root.getAsJsonArray("conditions");
            assertEquals(1, conditions.size(), category + " must gate on exactly one condition");
            JsonObject condition = conditions.get(0).getAsJsonObject();
            assertEquals("neoforge:loot_table_id", condition.get("condition").getAsString(),
                category);
            assertEquals(mapping.getValue(), condition.get("loot_table_id").getAsString(),
                category);
            assertFalse(Gt6VanillaChestLoot.injections(category).isEmpty(),
                "core injection pool must be nonempty: " + category);
            assertTrue(Gt6VanillaChestLoot.injections(category).stream()
                    .anyMatch(Gt6VanillaChestLoot::resolvable),
                "core injection pool must have a resolvable entry: " + category);
        }
    }

    @Test
    void theGlobalModifierRegistryListsAllTenInjections() {
        JsonObject root = read("/data/neoforge/loot_modifiers/global_loot_modifiers.json");
        assertFalse(root.get("replace").getAsBoolean(), "replace must stay false");
        assertEquals(11, root.getAsJsonArray("entries").size(),
            "small_ore_drop + the ten chest injections");
    }

    @Test
    void everyManifestIdParsesAndResolvesToAClasspathJson() {
        JsonObject root = read("/data/neoforge/loot_modifiers/global_loot_modifiers.json");
        var entries = root.getAsJsonArray("entries");
        Set<String> expected = new HashSet<>();
        expected.add("gt6modern:small_ore_drop");
        for (String suffix : CATEGORY_TO_RESOURCE_SUFFIX.values()) {
            expected.add("gt6modern:chest_injection_" + suffix);
        }
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < entries.size(); i++) {
            String id = entries.get(i).getAsString();
            // ResourceLocation.parse throws on invalid paths (e.g. camelCase suffixes).
            ResourceLocation location = ResourceLocation.parse(id);
            assertEquals("gt6modern", location.getNamespace(), id);
            assertNotNull(read("/data/" + location.getNamespace() + "/loot_modifiers/"
                + location.getPath() + ".json"), id + " has no classpath json");
            assertTrue(seen.add(id), "duplicate manifest id: " + id);
        }
        assertEquals(expected, seen, "manifest id set must match exactly");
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
    void aPoolWhoseEntriesAreAllGuardedYieldsNoRoll() {
        // D-6: guarded entries are skipped at roll time. When that leaves nothing to
        // pick, the roll must yield nothing instead of indexing an empty candidate list.
        var guarded = java.util.List.of(
            new Gt6VanillaChestLoot.Injection("dungeonChest", 40, 16, 64,
                new org.gt6modern.core.loot.Gt6LootTables.UnavailableRef(
                    "coin_cu MTE coin wired in S8", "not yet ported; guarded by D-6"), 434)
        );
        assertNull(Gt6ChestInjectionModifier.pick("dungeonChest", guarded, RandomSource.create(42L)),
            "an all-guarded pool has no roll to make");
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
