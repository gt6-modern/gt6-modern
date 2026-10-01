// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.Gt6ModernCore;
import org.gt6modern.core.loot.Gt6LootTables;
import org.gt6modern.neoforge.loot.LootRefResolver;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.junit.jupiter.api.Test;

/**
 * Platform lock for the loot bags and the eight dungeon loot tables
 * (P12-G08 S3, GAP-6 + GAP-8).
 */
class LootBagItemTest {

    private static Item bag(String path) {
        return Gt6Items.catalogStandaloneItems()
            .get(ResourceLocation.fromNamespaceAndPath(Gt6ModernCore.MOD_ID, path)).get();
    }

    @Test
    void theFourLegacyBagsCarryTheLegacyBehaviorMapping() {
        LootBagItem sapling = assertInstanceOf(LootBagItem.class,
            bag("standalone_multi_item_random_tools_13000"));
        assertEquals(List.of("gt.saplings"), sapling.lootTables());

        LootBagItem seeds = assertInstanceOf(LootBagItem.class,
            bag("standalone_multi_item_random_tools_13001"));
        assertEquals(List.of("gt.seeds"), seeds.lootTables());

        // MultiItemRandomTools L585: one flawless plus two random gems.
        LootBagItem gems = assertInstanceOf(LootBagItem.class,
            bag("standalone_multi_item_random_tools_13002"));
        assertEquals(List.of("gt.flawless", "gt.gems", "gt.gems"), gems.lootTables());

        LootBagItem misc = assertInstanceOf(LootBagItem.class,
            bag("standalone_multi_item_random_tools_13003"));
        assertEquals(List.of("gt.misc"), misc.lootTables());
    }

    @Test
    void everyResolvableLootRefResolvesAgainstTheLiveRegistry() {
        int checked = 0;
        for (Gt6LootTables.LootTable table : Gt6LootTables.tables()) {
            for (Gt6LootTables.LootEntry entry : table.entries()) {
                if (!Gt6LootTables.resolvable(entry)) {
                    continue;
                }
                ItemStack stack = LootRefResolver.resolve(entry.ref());
                assertNotNull(stack, table.name() + " line " + entry.legacyLine()
                    + " " + entry.ref());
                checked++;
            }
        }
        // Sanity floor: the resolvable set is in the high 100s (185 on the
        // current catalog; the guarded PHASE_13/not-yet-ported tail is excluded).
        assertTrue(checked >= 150, "only " + checked + " resolvable entries");
    }

    @Test
    void theEightGeneratedLootTablesMatchTheCoreCatalogShape() {
        for (Gt6LootTables.LootTable table : Gt6LootTables.tables()) {
            String file = "/data/gt6modern/loot_table/gt/"
                + table.name().substring("gt.".length()) + ".json";
            JsonObject root = read(file);
            assertEquals("minecraft:chest", root.get("type").getAsString(), table.name());
            JsonObject pool = root.getAsJsonArray("pools").get(0).getAsJsonObject();
            JsonObject rolls = pool.getAsJsonObject("rolls");
            assertEquals("minecraft:uniform", rolls.get("type").getAsString());
            assertEquals(8.0f, rolls.get("min").getAsFloat());
            assertEquals(24.0f, rolls.get("max").getAsFloat());
            long expected = table.entries().stream().filter(Gt6LootTables::resolvable).count();
            assertEquals(expected, pool.getAsJsonArray("entries").size(), table.name());
        }
    }

    private static JsonObject read(String resource) {
        InputStream stream = LootBagItemTest.class.getResourceAsStream(resource);
        assertNotNull(stream, resource + " missing from generated resources");
        return JsonParser.parseReader(new InputStreamReader(stream,
            java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static void assertTrue(boolean condition, String message) {
        org.junit.jupiter.api.Assertions.assertTrue(condition, message);
    }
}
