// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.RegistryAccess;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfile;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.junit.jupiter.api.Test;

/**
 * Real RED acquisition contract for the four long distance fluid pipeline segments.
 * Does not reference FluidPipelineCraftingRecipeProvider so it can run on old production.
 */
class FluidPipelineAcquisitionContractTest {
    private static final List<String> SEGMENTS = List.of(
        "stainless_steel",
        "tungsten",
        "adamantium",
        "draconium"
    );

    private static ResourceLocation blockId(String mat) {
        return ResourceLocation.parse("gt6modern:long_distance_fluid_pipeline/" + mat);
    }

    private static ResourceLocation itemId(String mat) {
        return ResourceLocation.parse("gt6modern:long_distance_fluid_pipeline/" + mat);
    }

    @Test
    void fourSegmentsSelfDropAndAreRegisteredItems() {
        Map<ResourceLocation, Supplier<Block>> segments = Gt6Blocks.LONG_DISTANCE_FLUID_SEGMENTS;
        assertNotNull(segments, "LONG_DISTANCE_FLUID_SEGMENTS must be registered");
        assertEquals(4, segments.size(), "exactly four long distance fluid segments");

        Set<ResourceLocation> selfDropIds = new HashSet<>(Gt6Blocks.selfDroppingBlockIds());
        for (String mat : SEGMENTS) {
            ResourceLocation id = blockId(mat);
            assertTrue(segments.containsKey(id), "segment block missing: " + id);
            assertTrue(selfDropIds.contains(id), "segment block not self dropping: " + id);

            ResourceLocation item = itemId(mat);
            assertTrue(Gt6Items.LONG_DISTANCE_FLUID_SEGMENT_ITEMS.containsKey(item),
                "segment item missing: " + item);
            Item registered = BuiltInRegistries.ITEM.get(item);
            assertNotNull(registered, "registered item null: " + item);
            assertFalse(registered == Items.AIR, "registered item is AIR: " + item);
        }
    }

    @Test
    void eachGeneratedLootDropsExactlyItselfAndSurvivesExplosion() throws Exception {
        for (String mat : SEGMENTS) {
            String path = "/data/gt6modern/loot_table/blocks/long_distance_fluid_pipeline/"
                + mat + ".json";
            JsonObject loot = readJson(path);
            assertNotNull(loot, "loot table missing: " + path);

            JsonArray pools = loot.getAsJsonArray("pools");
            assertNotNull(pools, "loot pools missing: " + path);
            assertFalse(pools.isEmpty(), "loot pools empty: " + path);
            assertEquals(1, pools.size(), "expected exactly one loot pool: " + path);
            JsonObject firstPool = pools.get(0).getAsJsonObject();
            assertEquals(1, firstPool.get("rolls").getAsInt(), "expected rolls 1: " + path);
            JsonArray firstEntries = firstPool.getAsJsonArray("entries");
            assertEquals(1, firstEntries.size(), "expected exactly one loot firstEntry: " + path);
            JsonObject firstEntry = firstEntries.get(0).getAsJsonObject();
            assertEquals("minecraft:item", firstEntry.get("type").getAsString(), "expected item firstEntry type: " + path);
            assertFalse(firstEntry.has("functions"), "expected no functions for default count 1: " + path);

            String expectedItem = itemId(mat).toString();
            boolean foundEntry = false;
            boolean foundSurvives = false;
            for (var poolElement : pools) {
                JsonObject pool = poolElement.getAsJsonObject();
                JsonArray conditions = pool.getAsJsonArray("conditions");
                if (conditions != null) {
                    for (var conditionElement : conditions) {
                        JsonObject condition = conditionElement.getAsJsonObject();
                        if (condition.has("condition")
                            && "minecraft:survives_explosion".equals(condition.get("condition").getAsString())) {
                            foundSurvives = true;
                        }
                    }
                }
                JsonArray entries = pool.getAsJsonArray("entries");
                if (entries == null) {
                    continue;
                }
                for (var entryElement : entries) {
                    JsonObject entry = entryElement.getAsJsonObject();
                    String name = entry.has("name") ? entry.get("name").getAsString() : null;
                    if (expectedItem.equals(name)) {
                        foundEntry = true;
                    }
                }
            }
            assertTrue(foundSurvives, "loot missing survives_explosion: " + path);
            assertTrue(foundEntry, "loot must drop exactly " + expectedItem + ": " + path);
        }
    }

    @Test
    void allSegmentsExposeKelvinTranslationKeys() {
        for (String mat : SEGMENTS) {
            String key = "block.gt6modern.long_distance_fluid_pipeline." + mat;
            String expectedKelvin = Long.toString(RuleMaterialProfiles.require(MaterialId.parse("gt6modern:" + mat)).meltingPointKelvin());
            assertNotNull(expectedKelvin, "no expected kelvin for " + mat);

            for (String locale : List.of("en_us", "zh_cn")) {
                String translation = StarterTranslations.catalog(locale).get(key);
                assertNotNull(translation,
                    "missing translation key " + key + " locale=" + locale);
                assertTrue(translation.contains(expectedKelvin),
                    "translation for " + key + " locale=" + locale
                        + " must contain kelvin " + expectedKelvin + " but was: " + translation);
            }
        }
    }

    @Test
    void mainCreativeTabShowsAllFourSegmentItems() {
        CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.get(ResourceLocation.parse("gt6modern:main"));
        assertNotNull(tab, "gt6modern:main creative tab must exist");

        RegistryAccess registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        tab.buildContents(new CreativeModeTab.ItemDisplayParameters(
            FeatureFlags.VANILLA_SET, true, registries));
        List<ItemStack> displayItems = List.copyOf(tab.getDisplayItems());

        Set<Item> present = new HashSet<>();
        for (ItemStack stack : displayItems) {
            present.add(stack.getItem());
        }

        for (String mat : SEGMENTS) {
            Item expected = BuiltInRegistries.ITEM.get(itemId(mat));
            assertNotNull(expected, "registered item null: " + itemId(mat));
            assertTrue(present.contains(expected),
                "creative tab missing segment item: " + itemId(mat));
        }
    }

    private static JsonObject readJson(String resourcePath) throws Exception {
        try (InputStream stream = FluidPipelineAcquisitionContractTest.class.getResourceAsStream(resourcePath)) {
            if (stream == null) {
                return null;
            }
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(reader).getAsJsonObject();
            }
        }
    }
}
