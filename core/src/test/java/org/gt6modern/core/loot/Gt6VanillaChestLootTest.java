// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Data lock for the GAP-7 vanilla-chest injection pools and roll boosts
 * (pinned legacy {@code 3703e403}, {@code Loader_Loot.java} L410-L552 and
 * {@code GT6_Main.java} L411-L423).
 */
class Gt6VanillaChestLootTest {

    @Test
    void theTenVanillaCategoriesCarryTheLegacyInjectionCounts() {
        Map<String, List<Gt6VanillaChestLoot.Injection>> pools = Gt6VanillaChestLoot.injections();
        assertEquals(10, pools.size());
        assertEquals(5, pools.get("bonusChest").size());
        assertEquals(26, pools.get("dungeonChest").size());
        assertEquals(20, pools.get("mineshaftCorridor").size());
        assertEquals(6, pools.get("pyramidDesertyChest").size());
        assertEquals(10, pools.get("pyramidJungleChest").size());
        assertEquals(3, pools.get("pyramidJungleDispenser").size());
        assertEquals(7, pools.get("strongholdCorridor").size());
        assertEquals(17, pools.get("strongholdCrossing").size());
        assertEquals(11, pools.get("strongholdLibrary").size());
        assertEquals(25, pools.get("villageBlacksmith").size());
    }

    @Test
    void everyInjectionCarriesPositiveWeightsAndACountBand() {
        for (List<Gt6VanillaChestLoot.Injection> pool : Gt6VanillaChestLoot.injections().values()) {
            for (Gt6VanillaChestLoot.Injection injection : pool) {
                assertTrue(injection.weight() > 0, injection.toString());
                assertTrue(injection.minCount() >= 1 && injection.minCount() <= injection.maxCount(),
                    injection.toString());
            }
        }
    }

    @Test
    void guardedEntriesStayInTheDataAndAreSkippedByTheGuard() {
        int total = 0;
        int resolvable = 0;
        int coins = 0;
        int papers = 0;
        for (List<Gt6VanillaChestLoot.Injection> pool : Gt6VanillaChestLoot.injections().values()) {
            for (Gt6VanillaChestLoot.Injection injection : pool) {
                total++;
                if (Gt6VanillaChestLoot.resolvable(injection)) {
                    resolvable++;
                    continue;
                }
                if (injection.ref() instanceof Gt6LootTables.UnavailableRef unavailable
                    && unavailable.legacyName().startsWith("coin_")) {
                    coins++;
                } else if (injection.ref() instanceof Gt6LootTables.UnavailableRef unavailable
                    && unavailable.legacyName().startsWith("Paper_Magic_Research")) {
                    papers++;
                }
            }
        }
        assertEquals(130, total);
        assertEquals(110, resolvable);
        // 11 MTE coin piles (S8 wires the coin lane) + 9 ThaumCraft research papers.
        assertEquals(11, coins);
        assertEquals(9, papers);
    }

    @Test
    void theDungeonPoolMixesBagsBottlesBooksCoinsAndFormItems() {
        List<Gt6VanillaChestLoot.Injection> pool = Gt6VanillaChestLoot.injections("dungeonChest");
        long formItems = pool.stream().filter(i -> i.ref() instanceof Gt6LootTables.FormMaterialRef).count();
        long bags = pool.stream().filter(i -> i.ref() instanceof Gt6LootTables.ModernRef modern
            && modern.path().startsWith("standalone_multi_item_random_tools_130")).count();
        assertTrue(formItems >= 10, "expected the steel/bronze/brass family, got " + formItems);
        assertEquals(4, bags, "the four loot bags are dungeon loot");
    }

    @Test
    void everyCategoryMapsToItsVanillaLootTable() {
        Map<String, String> tables = Gt6VanillaChestLoot.VANILLA_TABLES;
        assertEquals(10, tables.size());
        assertEquals("minecraft:chests/simple_dungeon", tables.get("dungeonChest"));
        assertEquals("minecraft:chests/abandoned_mineshaft", tables.get("mineshaftCorridor"));
        assertEquals("minecraft:chests/desert_pyramid", tables.get("pyramidDesertyChest"));
        assertEquals("minecraft:chests/jungle_pyramid", tables.get("pyramidJungleChest"));
        assertEquals("minecraft:chests/jungle_pyramid_dispenser", tables.get("pyramidJungleDispenser"));
        assertEquals("minecraft:chests/stronghold_corridor", tables.get("strongholdCorridor"));
        assertEquals("minecraft:chests/stronghold_crossing", tables.get("strongholdCrossing"));
        assertEquals("minecraft:chests/stronghold_library", tables.get("strongholdLibrary"));
        assertEquals("minecraft:chests/village/village_toolsmith", tables.get("villageBlacksmith"));
        assertEquals("minecraft:chests/bonus", tables.get("bonusChest"));
    }

    @Test
    void eightCategoriesAreChestReplacedButTheBonusChestAndDispenserAreNot() {
        assertEquals(8, Gt6VanillaChestLoot.REPLACED.size());
        for (String category : Gt6VanillaChestLoot.REPLACED) {
            assertTrue(Gt6VanillaChestLoot.VANILLA_TABLES.containsKey(category), category);
            assertTrue(!category.equals("bonusChest") && !category.equals("pyramidJungleDispenser"),
                category);
        }
    }

    @Test
    void theRollBoostsMatchTheLegacyIncreaseDungeonLootConfig() {
        List<Gt6VanillaChestLoot.RollBoost> boosts = Gt6VanillaChestLoot.boosts();
        assertEquals(10, boosts.size());
        // GT6_Main L413-L422, min delta first then max delta.
        assertEquals(new Gt6VanillaChestLoot.RollBoost("bonusChest", 4, 8), boosts.get(0));
        assertEquals(new Gt6VanillaChestLoot.RollBoost("dungeonChest", 6, 12), boosts.get(1));
        assertEquals(new Gt6VanillaChestLoot.RollBoost("strongholdLibrary", 8, 16), boosts.get(9));
    }
}
