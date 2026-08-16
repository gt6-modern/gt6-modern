// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.gt6modern.neoforge.registration.MaterialFormRegistration;
import org.gt6modern.neoforge.registration.StarterRegistrationPlan;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.gt6modern.core.recipe.StarterProcessingRecipes;
import org.gt6modern.neoforge.recipe.ProcessingRecipeJson;
import org.gt6modern.core.recipe.FluidProcessingRecipe;
import org.gt6modern.core.recipe.StarterFluidProcessingRecipes;
import org.gt6modern.neoforge.recipe.FluidProcessingRecipeJson;
import org.junit.jupiter.api.Test;

class GeneratedStarterResourcesTest {
    @Test
    void everyStarterRegistrationHasAnInventoryModel() throws IOException {
        for (MaterialFormRegistration registration : StarterRegistrationPlan.materialFormItems()) {
            JsonObject model = loadJson(
                "/assets/gt6modern/models/item/" + registration.itemId().getPath() + ".json"
            );
            assertTrue(model.has("parent"));
        }
    }

    @Test
    void everyStarterOreHasBlockstateModelAndSelfDropLoot() throws IOException {
        for (String block : new String[] {"copper_ore", "iron_ore", "tin_ore"}) {
            JsonObject blockstate = loadJson(
                "/assets/gt6modern/blockstates/" + block + ".json"
            );
            assertTrue(blockstate.has("variants"));

            JsonObject model = loadJson(
                "/assets/gt6modern/models/block/" + block + ".json"
            );
            assertEquals("minecraft:block/cube_all", model.get("parent").getAsString());

            JsonObject loot = loadJson(
                "/data/gt6modern/loot_table/blocks/" + block + ".json"
            );
            String drop = loot.getAsJsonArray("pools")
                .get(0).getAsJsonObject()
                .getAsJsonArray("entries")
                .get(0).getAsJsonObject()
                .get("name").getAsString();
            assertEquals("gt6modern:" + block, drop);
        }
    }

    @Test
    void generatedSimplifiedChineseCoverageIsComplete() throws IOException {
        JsonObject coverage = loadJson(
            "/assets/gt6modern/lang/coverage/zh_cn.json"
        );
        assertEquals(43, coverage.get("canonical_keys").getAsInt());
        assertEquals(43, coverage.get("translated_keys").getAsInt());
        assertTrue(coverage.getAsJsonArray("missing_keys").isEmpty());
        assertTrue(coverage.getAsJsonArray("extra_keys").isEmpty());
    }

    @Test
    void kineticCrusherHasCompleteStaticWorldResources() throws IOException {
        JsonObject blockstate = loadJson(
            "/assets/gt6modern/blockstates/kinetic_crusher.json"
        );
        JsonObject model = loadJson(
            "/assets/gt6modern/models/block/kinetic_crusher.json"
        );
        JsonObject itemModel = loadJson(
            "/assets/gt6modern/models/item/kinetic_crusher.json"
        );
        JsonObject loot = loadJson(
            "/data/gt6modern/loot_table/blocks/kinetic_crusher.json"
        );

        assertTrue(blockstate.has("variants"));
        assertEquals("minecraft:block/cube_all", model.get("parent").getAsString());
        assertEquals(
            "gt6modern:block/kinetic_crusher",
            itemModel.get("parent").getAsString()
        );
        assertEquals(
            "gt6modern:kinetic_crusher",
            loot.getAsJsonArray("pools").get(0).getAsJsonObject()
                .getAsJsonArray("entries").get(0).getAsJsonObject()
                .get("name").getAsString()
        );
    }

    @Test
    void bronzeSteamEngineHasCompleteStaticWorldResources() throws IOException {
        JsonObject blockstate = loadJson(
            "/assets/gt6modern/blockstates/bronze_steam_engine.json"
        );
        JsonObject model = loadJson(
            "/assets/gt6modern/models/block/bronze_steam_engine.json"
        );
        JsonObject itemModel = loadJson(
            "/assets/gt6modern/models/item/bronze_steam_engine.json"
        );
        JsonObject loot = loadJson(
            "/data/gt6modern/loot_table/blocks/bronze_steam_engine.json"
        );

        assertTrue(blockstate.has("variants"));
        assertEquals("minecraft:block/cube_all", model.get("parent").getAsString());
        assertEquals(
            "gt6modern:block/bronze_steam_engine",
            itemModel.get("parent").getAsString()
        );
        assertEquals(
            "gt6modern:bronze_steam_engine",
            loot.getAsJsonArray("pools").get(0).getAsJsonObject()
                .getAsJsonArray("entries").get(0).getAsJsonObject()
                .get("name").getAsString()
        );
    }

    @Test
    void everyFluidBucketHasAClientInventoryModel() throws IOException {
        for (String bucket : new String[] {
            "steam_bucket",
            "distilled_water_bucket",
            "molten_copper_bucket",
            "molten_tin_bucket",
            "molten_bronze_bucket"
        }) {
            JsonObject model = loadJson("/assets/gt6modern/models/item/" + bucket + ".json");
            assertEquals("minecraft:item/generated", model.get("parent").getAsString());
            assertEquals(
                "minecraft:item/bucket",
                model.getAsJsonObject("textures").get("layer0").getAsString()
            );
        }
    }

    @Test
    void generatedFluidTagsContainOnlyTheApprovedBatch() throws IOException {
        assertTag(
            "/data/gt6modern/tags/fluid/distilled_water.json",
            "gt6modern:distilled_water"
        );
        assertTag("/data/gt6modern/tags/fluid/steam.json", "gt6modern:steam");
        JsonObject molten = loadJson("/data/gt6modern/tags/fluid/molten_metal.json");
        assertEquals(3, molten.getAsJsonArray("values").size());
        assertTag("/data/c/tags/fluid/molten_copper.json", "gt6modern:molten_copper");
        assertTag("/data/c/tags/fluid/molten_tin.json", "gt6modern:molten_tin");
        assertTag("/data/c/tags/fluid/molten_bronze.json", "gt6modern:molten_bronze");
    }

    private static void assertTag(String path, String expectedValue) throws IOException {
        JsonObject tag = loadJson(path);
        assertEquals(expectedValue, tag.getAsJsonArray("values").get(0).getAsString());
    }

    @Test
    void everyStarterProcessingRecipeHasEquivalentGeneratedData() throws IOException {
        for (ProcessingRecipe expected : StarterProcessingRecipes.all()) {
            String resourcePath = "/data/" + expected.id().value().namespace()
                + "/gt6modern/processing_recipes/" + expected.id().value().path() + ".json";
            assertEquals(
                expected,
                ProcessingRecipeJson.decode(
                    net.minecraft.resources.ResourceLocation.parse(expected.id().toString()),
                    loadJson(resourcePath)
                )
            );
        }
    }

    @Test
    void everyStarterFluidRecipeHasEquivalentGeneratedData() throws IOException {
        for (FluidProcessingRecipe expected : StarterFluidProcessingRecipes.all()) {
            String resourcePath = "/data/" + expected.id().value().namespace()
                + "/gt6modern/fluid_processing_recipes/"
                + expected.id().value().path() + ".json";
            assertEquals(
                expected,
                FluidProcessingRecipeJson.decode(
                    net.minecraft.resources.ResourceLocation.parse(expected.id().toString()),
                    loadJson(resourcePath)
                )
            );
        }
    }

    private static JsonObject loadJson(String path) throws IOException {
        try (InputStream stream = GeneratedStarterResourcesTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, "Missing generated resource: " + path);
            return JsonParser.parseReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8)
            ).getAsJsonObject();
        }
    }
}
