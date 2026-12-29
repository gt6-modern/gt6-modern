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
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.neoforge.registration.MaterialFormRegistration;
import org.gt6modern.neoforge.registration.StarterOreBlockFamilies;
import org.gt6modern.neoforge.registration.StarterRegistrationPlan;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.gt6modern.core.recipe.StarterProcessingRecipes;
import org.gt6modern.neoforge.recipe.ProcessingRecipeJson;
import org.gt6modern.core.recipe.FluidProcessingRecipe;
import org.gt6modern.core.recipe.StarterFluidProcessingRecipes;
import org.gt6modern.neoforge.recipe.FluidProcessingRecipeJson;
import org.gt6modern.core.recipe.generated.GeneratedReviewedUniversalRecipes;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeJson;
import org.junit.jupiter.api.Test;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.ContentKind;
import org.gt6modern.core.transport.CompleteTransportCatalog;

class GeneratedStarterResourcesTest {
    static {
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void semanticNoDeepLayersReuseGranitePresentationKeys() {
        var english = StarterTranslations.catalog(StarterTranslations.EN_US);
        var chinese = StarterTranslations.catalog(StarterTranslations.ZH_CN);

        assertEquals("Granite", english.get("block.gt6modern.granite"));
        assertEquals("Deepslate Granite", english.get("block.gt6modern.deepslate_granite"));
        assertEquals("花岗岩", chinese.get("block.gt6modern.granite"));
        assertFalse(english.containsKey("block.gt6modern.sulfur"));
        assertFalse(english.containsKey("block.gt6modern.potassium_nitrate"));
        assertFalse(english.containsKey("block.gt6modern.lignite"));
    }

    @Test
    void cinnabarGemHasBilingualNameAndStaticInventoryModel() throws IOException {
        JsonObject enUs = loadJson("/assets/gt6modern/lang/en_us.json");
        JsonObject zhCn = loadJson("/assets/gt6modern/lang/zh_cn.json");

        assertEquals("Cinnabar Gem", enUs.get("item.gt6modern.cinnabar_gem").getAsString());
        assertEquals("朱砂宝石", zhCn.get("item.gt6modern.cinnabar_gem").getAsString());
        assertNotNull(loadJson("/assets/gt6modern/models/item/cinnabar_gem.json"));
        assertNotNull(loadJson("/data/c/tags/item/gems/cinnabar.json"));
    }

    @Test
    void spinelBalasBatchHasAllReviewedCarriersAndBilingualNames() throws IOException {
        JsonObject enUs = loadJson("/assets/gt6modern/lang/en_us.json");
        JsonObject zhCn = loadJson("/assets/gt6modern/lang/zh_cn.json");
        assertEquals("Balas Ruby Ore", enUs.get("block.gt6modern.balas_ruby_ore").getAsString());
        assertEquals("巴拉斯红宝石矿石", zhCn.get("block.gt6modern.balas_ruby_ore").getAsString());
        assertEquals("Small Spinel Ore", enUs.get("block.gt6modern.small_spinel_ore").getAsString());
        assertEquals("小尖晶石矿石", zhCn.get("block.gt6modern.small_spinel_ore").getAsString());

        for (String material : new String[] {"balas_ruby", "spinel"}) {
            for (String carrier : new String[] {
                material + "_ore",
                "deepslate_" + material + "_ore",
                "small_" + material + "_ore",
                "deepslate_small_" + material + "_ore",
                "gravel_small_" + material + "_ore",
                "sand_small_" + material + "_ore"
            }) {
                assertNotNull(loadJson("/assets/gt6modern/blockstates/" + carrier + ".json"));
                assertNotNull(loadJson("/assets/gt6modern/models/block/" + carrier + ".json"));
                assertNotNull(loadJson("/assets/gt6modern/models/item/" + carrier + ".json"));
                JsonObject loot = loadJson(
                    "/data/gt6modern/loot_table/blocks/" + carrier + ".json"
                );
                assertEquals(
                    "gt6modern:" + carrier,
                    loot.getAsJsonArray("pools").get(0).getAsJsonObject()
                        .getAsJsonArray("entries").get(0).getAsJsonObject()
                        .get("name").getAsString()
                );
            }
        }
    }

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
        for (StarterOreBlockFamilies.Family family : StarterOreBlockFamilies.entries()) {
            assertStarterOreResources(family, family.stoneId(), "minecraft:block/stone");
            assertStarterOreResources(
                family,
                family.deepslateId(),
                "minecraft:block/deepslate"
            );
            if (family.hasSmallOre()) {
                assertStarterOreResources(
                    family, family.smallStoneId(), "minecraft:block/stone"
                );
                assertStarterOreResources(
                    family, family.smallDeepslateId(), "minecraft:block/deepslate"
                );
            }
            if (family.hasNetherrackSmallOre()) {
                assertStarterOreResources(
                    family, family.netherrackSmallId(), "minecraft:block/netherrack"
                );
            }
            if (family.hasGravelSmallOre()) {
                assertStarterOreResources(
                    family, family.gravelSmallId(), "minecraft:block/gravel"
                );
            }
            if (family.hasSandSmallOre()) {
                assertStarterOreResources(
                    family, family.sandSmallId(), "minecraft:block/sand"
                );
            }
            if (family.hasEndStoneSmallOre()) {
                assertStarterOreResources(
                    family, family.endStoneSmallId(), "minecraft:block/end_stone"
                );
            }
        }
    }

    @Test
    void stoneSiteMaterialsHaveExactBilingualKeysAndNormalAndSmallOreResources() throws IOException {
        JsonObject enUs = loadJson("/assets/gt6modern/lang/en_us.json");
        JsonObject zhCn = loadJson("/assets/gt6modern/lang/zh_cn.json");
        String[][] names = {
            {"bromargyrite", "Bromargyrite", "溴银矿"},
            {"dioptase", "Dioptase", "透视石"},
            {"dolomite", "Dolomite", "白云石"},
            {"phosphorite", "Phosphorite", "磷块岩"},
            {"red_phosphorus", "Red Phosphorus", "红磷"},
            {"alexandrite", "Alexandrite", "变石"}
        };
        for (String[] name : names) {
            String path = name[0];
            assertEquals(name[1] + " Ore", enUs.get("block.gt6modern." + path + "_ore").getAsString());
            assertEquals("Deepslate " + name[1] + " Ore", enUs.get("block.gt6modern.deepslate_" + path + "_ore").getAsString());
            assertEquals(name[2] + "矿石", zhCn.get("block.gt6modern." + path + "_ore").getAsString());
            assertEquals("深层" + name[2] + "矿石", zhCn.get("block.gt6modern.deepslate_" + path + "_ore").getAsString());
            assertEquals("Small " + name[1] + " Ore", enUs.get("block.gt6modern.small_" + path + "_ore").getAsString());
            assertEquals("Deepslate Small " + name[1] + " Ore", enUs.get("block.gt6modern.deepslate_small_" + path + "_ore").getAsString());
            assertEquals("小" + name[2] + "矿石", zhCn.get("block.gt6modern.small_" + path + "_ore").getAsString());
            assertEquals("深层小" + name[2] + "矿石", zhCn.get("block.gt6modern.deepslate_small_" + path + "_ore").getAsString());
            assertTrue(enUs.has("item.gt6modern." + path + "_dust"));
            assertTrue(zhCn.has("item.gt6modern." + path + "_dust"));
            loadJson("/assets/gt6modern/blockstates/" + path + "_ore.json");
            loadJson("/assets/gt6modern/blockstates/deepslate_" + path + "_ore.json");
            loadJson("/data/gt6modern/loot_table/blocks/" + path + "_ore.json");
            loadJson("/data/gt6modern/loot_table/blocks/deepslate_" + path + "_ore.json");
            loadJson("/assets/gt6modern/blockstates/small_" + path + "_ore.json");
            loadJson("/assets/gt6modern/blockstates/deepslate_small_" + path + "_ore.json");
            loadJson("/data/gt6modern/loot_table/blocks/small_" + path + "_ore.json");
            loadJson("/data/gt6modern/loot_table/blocks/deepslate_small_" + path + "_ore.json");
        }
        assertTrue(enUs.has("block.gt6modern.white_fluorite_ore"));
        assertTrue(zhCn.has("block.gt6modern.white_fluorite_ore"));
    }

    @Test
    void everyNonOreMaterialFormUsesStaticTintedLegacyLayers() throws IOException {
        for (MaterialFormRegistration registration : StarterRegistrationPlan.materialFormItems()) {
            if (registration.variant().form().equals(StarterMaterialForms.ORE)) {
                continue;
            }
            JsonObject model = loadJson(
                "/assets/gt6modern/models/item/" + registration.itemId().getPath() + ".json"
            );
            var profile = StarterMaterialTextureCatalog.profile(
                registration.variant().material()
            );
            assertEquals("neoforge:item_layers", model.get("loader").getAsString());
            assertEquals("minecraft:item/generated", model.get("parent").getAsString());
            assertEquals(
                StarterMaterialTextureCatalog.itemTexture(
                    registration.variant().material(),
                    registration.variant().form()
                ).toString(),
                model.getAsJsonObject("textures").get("layer0").getAsString()
            );
            assertEquals(
                StarterMaterialTextureCatalog.itemOverlayTexture(
                    registration.variant().material(),
                    registration.variant().form()
                ).toString(),
                model.getAsJsonObject("textures").get("layer1").getAsString()
            );
            assertEquals(
                profile.renderColorHex(),
                model.getAsJsonObject("neoforge_data")
                    .getAsJsonObject("layers")
                    .getAsJsonObject("0")
                    .get("color")
                    .getAsString()
            );
        }
    }

    @Test
    void opalAndAmazoniteResourcesAndBilingualNamesAreStable() throws IOException {
        JsonObject enUs = loadJson("/assets/gt6modern/lang/en_us.json");
        JsonObject zhCn = loadJson("/assets/gt6modern/lang/zh_cn.json");
        assertEquals("Opal Ore", enUs.get("block.gt6modern.opal_ore").getAsString());
        assertEquals("蛋白石矿石", zhCn.get("block.gt6modern.opal_ore").getAsString());
        assertEquals("Amazonite Dust", enUs.get("item.gt6modern.amazonite_dust").getAsString());
        assertEquals("天河石粉", zhCn.get("item.gt6modern.amazonite_dust").getAsString());
        assertTrue(loadJson("/assets/gt6modern/blockstates/deepslate_small_opal_ore.json").has("variants"));
        assertTrue(loadJson("/assets/gt6modern/models/item/amazonite_crushed_tiny.json").has("loader"));
        assertEquals(
            "gt6modern:sand_small_amazonite_ore",
            loadJson("/data/gt6modern/loot_table/blocks/sand_small_amazonite_ore.json")
                .getAsJsonArray("pools").get(0).getAsJsonObject()
                .getAsJsonArray("entries").get(0).getAsJsonObject()
                .get("name").getAsString()
        );
    }

    @Test
    void generatedSimplifiedChineseCoverageIsComplete() throws IOException {
        JsonObject coverage = loadJson(
            "/assets/gt6modern/lang/coverage/zh_cn.json"
        );
        // T127G task 5 (D091): +84 keys (12 bedrock-ore primaries x 7 entries).
        // T127G task 7 (D093): +16 keys (8 rock layer blocks x 2 hosts).
        // T127G-W-F1 (D094): +1 surface-rock block key.
        // D100 contributes the W-I2 material/carrier keys; D105 adds four
        // colored clay block keys; D101 adds red_clay; D102 adds the rack.
        // T127E-MEASURING-POT adds the parameterized measuring-pot limit key;
        // T127G-W-E2 adds the dedicated fluid-spring indicator-grass key.
        // T127E-BAROMETER-GAS-CYLINDERS adds one bilingual adjustable-limit key.
        // PR #48 R1: +3 per-id surface-water block keys (sea/river/dirty water).
        // T127G-MC-TREE-GROWTH adds nine dedicated bilingual sapling keys.
        // T127G-MC-BEDROCK-FLOWERS adds the 17 used legacy flower identities.
        // Tiger-Eye-A adds 33 bilingual material, form and carrier keys.
        // Amazonite/Opal add 22 bilingual material, form and carrier keys.
        // P12-F02 publishes dustDiv72 plus the reviewed ore-byproduct/reagent
        // material forms, adding 326 bilingual canonical keys, then one
        // direct Cinnabar gem key required by Gold's reviewed chance output.
        // P12-G06: nine species beams, four tree-hole/bag names and sixteen Glowtus variants.
        // P12-G02: vein-indicator and sediment-carrier keys; the canonical key
        // count is asserted against the actual published catalog instead of a
        // stale hard-coded total after the rebase onto main.
        // P12-E07 adds 17 bilingual death/container/barrel/pipeline keys.
        // P12-E05 Survival M1 adds two machine names, fuel guidance and boiler status.
        // G04 publishes exact layer carrier/rock names and non-overlapping forms.
        JsonObject english = loadJson("/assets/gt6modern/lang/en_us.json");
        JsonObject chinese = loadJson("/assets/gt6modern/lang/zh_cn.json");
        assertEquals(english.keySet(), chinese.keySet(), "Every canonical key has an exact Chinese counterpart");
        for (var family : StarterOreBlockFamilies.entries()) {
            for (var id : family.oreIds()) {
                String key = "block." + id.getNamespace() + "." + id.getPath();
                assertTrue(english.has(key), "Missing canonical carrier name: " + key);
                assertTrue(chinese.has(key) && !chinese.get(key).getAsString().isBlank(),
                    "Missing translated carrier name: " + key);
            }
        }
        int expected = english.size();
        assertEquals(expected, coverage.get("canonical_keys").getAsInt());
        assertEquals(expected, coverage.get("translated_keys").getAsInt());
        assertTrue(coverage.getAsJsonArray("missing_keys").isEmpty());
        assertTrue(coverage.getAsJsonArray("extra_keys").isEmpty());
        var plantKeys = new java.util.TreeSet<String>();
        for (String species : new String[] {"rubber", "maple", "willow", "bluemahoe", "hazel",
                "cinnamon", "coconut", "rainbowood", "bluespruce"}) {
            plantKeys.add("block.gt6modern." + species + "_beam");
        }
        for (int id : new int[] {32736, 32760, 32761, 32762}) {
            plantKeys.add("machine.gt6modern.tree_product." + id);
        }
        for (int variant = 0; variant < 16; variant++) {
            plantKeys.add("block.gt6modern.glowtus.variant." + variant);
        }
        assertEquals(29, plantKeys.size());
        for (String locale : new String[] {"en_us", "zh_cn"}) {
            JsonObject translations = loadJson("/assets/gt6modern/lang/" + locale + ".json");
            for (String key : plantKeys) {
                assertTrue(translations.has(key), locale + ":" + key);
                assertFalse(translations.get(key).getAsString().isBlank(), locale + ":" + key);
            }
        }
    }

    @Test
    void tigerEyeAMaterialsHaveExactBilingualResourcesAndSixCarrierFamilies()
            throws IOException {
        JsonObject enUs = loadJson("/assets/gt6modern/lang/en_us.json");
        JsonObject zhCn = loadJson("/assets/gt6modern/lang/zh_cn.json");
        for (String[] expected : new String[][] {
            {"tiger_eye", "Tiger Eye", "虎眼石"},
            {"cat_s_eye", "Cat's Eye", "猫眼石"},
            {"dragon_eye", "Dragon Eye", "龙之眼"}
        }) {
            String path = expected[0];
            assertEquals(expected[1] + " Dust",
                enUs.get("item.gt6modern." + path + "_dust").getAsString());
            assertEquals(expected[2] + "粉",
                zhCn.get("item.gt6modern." + path + "_dust").getAsString());
            assertEquals(expected[1] + " Ore",
                enUs.get("block.gt6modern." + path + "_ore").getAsString());
            assertEquals(expected[2] + "矿石",
                zhCn.get("block.gt6modern." + path + "_ore").getAsString());

            StarterOreBlockFamilies.Family family = StarterOreBlockFamilies.entries().stream()
                .filter(candidate -> candidate.material().id().value().path().equals(path))
                .findFirst().orElseThrow();
            assertStarterOreResources(family, family.stoneId(), "minecraft:block/stone");
            assertStarterOreResources(family, family.deepslateId(), "minecraft:block/deepslate");
            assertStarterOreResources(family, family.smallStoneId(), "minecraft:block/stone");
            assertStarterOreResources(
                family, family.smallDeepslateId(), "minecraft:block/deepslate"
            );
            assertStarterOreResources(family, family.gravelSmallId(), "minecraft:block/gravel");
            assertStarterOreResources(family, family.sandSmallId(), "minecraft:block/sand");
        }
    }

    @Test
    void measuringPotResourcesAndBilingualLimitKeyAreExact() throws IOException {
        JsonObject enUs = loadJson("/assets/gt6modern/lang/en_us.json");
        JsonObject zhCn = loadJson("/assets/gt6modern/lang/zh_cn.json");
        assertEquals("Limit: %1$s L", enUs.get("message.gt6modern.measuring_pot.limit").getAsString());
        assertEquals("限额：%1$s L", zhCn.get("message.gt6modern.measuring_pot.limit").getAsString());
        for (int legacyId : new int[] {32738, 32743, 32744, 32077}) {
            String path = "machine/fluid_tank/" + legacyId;
            JsonObject blockstate = loadJson("/assets/gt6modern/blockstates/" + path + ".json");
            assertEquals("gt6modern:block/" + path,
                blockstate.getAsJsonObject("variants").getAsJsonObject("").get("model").getAsString());
            JsonObject model = loadJson("/assets/gt6modern/models/block/" + path + ".json");
            JsonObject element = model.getAsJsonArray("elements").get(0).getAsJsonObject();
            assertEquals(4, element.getAsJsonArray("from").get(0).getAsInt());
            assertEquals(0, element.getAsJsonArray("from").get(1).getAsInt());
            assertEquals(4, element.getAsJsonArray("from").get(2).getAsInt());
            assertEquals(12, element.getAsJsonArray("to").get(0).getAsInt());
            assertEquals(8, element.getAsJsonArray("to").get(1).getAsInt());
            assertEquals(12, element.getAsJsonArray("to").get(2).getAsInt());
            assertEquals("gt6modern:block/" + path,
                loadJson("/assets/gt6modern/models/item/" + path + ".json").get("parent").getAsString());
            assertEquals("gt6modern:" + path,
                loadJson("/data/gt6modern/loot_table/blocks/" + path + ".json")
                    .getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries")
                    .get(0).getAsJsonObject().get("name").getAsString());
        }
    }

    @Test
    void barometerGasCylinderLimitKeyIsBilingual() throws IOException {
        JsonObject enUs = loadJson("/assets/gt6modern/lang/en_us.json");
        JsonObject zhCn = loadJson("/assets/gt6modern/lang/zh_cn.json");
        assertEquals("Gas cylinder limit: %1$s mB",
            enUs.get("message.gt6modern.barometer_gas_cylinder.limit").getAsString());
        assertEquals("气瓶限额：%1$s mB",
            zhCn.get("message.gt6modern.barometer_gas_cylinder.limit").getAsString());
    }

    @Test
    void surfaceRockHasOnePersistentModelForEachPayload() throws IOException {
        JsonObject blockstate = loadJson(
            "/assets/gt6modern/blockstates/surface_rock.json"
        );
        JsonObject variants = blockstate.getAsJsonObject("variants");
        for (var payload : org.gt6modern.core.worldgen.SurfaceRockPayload.values()) {
            String name = payload.serializedName();
            assertEquals(
                "gt6modern:block/surface_rock_" + name,
                variants.getAsJsonObject("variant=" + name).get("model").getAsString()
            );
            JsonObject model = loadJson(
                "/assets/gt6modern/models/block/surface_rock_" + name + ".json"
            );
            assertEquals(1, model.getAsJsonArray("elements").size());
        }
    }

    @Test
    void everyT127dTransportHasMultipartBlockstateItemModelAndSelfDropResources() throws IOException {
        CompleteTransportCatalog catalog = CompleteTransportCatalog.loadDefault();
        assertEquals(1_096, catalog.entries().size());
        for (var entry : catalog.entries()) {
            String path = entry.id().path();
            JsonObject blockstate = loadJson("/assets/gt6modern/blockstates/" + path + ".json");
            JsonObject itemModel = loadJson(
                "/assets/gt6modern/models/item/" + path + ".json"
            );
            JsonObject loot = loadJson("/data/gt6modern/loot_table/blocks/" + path + ".json");
            // #566: the blockstate is a multipart driven by the six connection properties, and it
            // names a shared shell model per diameter. A single cube_all variant here was the
            // defect: it drew a solid block over a shape the collision box keeps thin.
            var multipart = blockstate.getAsJsonArray("multipart");
            assertNotNull(multipart, "transport blockstate must be multipart: " + path);
            assertEquals(7, multipart.size(), "centre plus six arms: " + path);
            String shellModel = multipart.get(0).getAsJsonObject()
                .getAsJsonObject("apply").get("model").getAsString();
            assertTrue(shellModel.contains(":block/transport/_shell/"),
                "expected a shared shell model, got " + shellModel);
            assertEquals(shellModel, itemModel.get("parent").getAsString(),
                "the item form shows the same centre shell: " + path);
            assertEquals(
                entry.id().toString(),
                loot.getAsJsonArray("pools").get(0).getAsJsonObject()
                    .getAsJsonArray("entries").get(0).getAsJsonObject()
                    .get("name").getAsString()
            );
        }
    }

    @Test
    void everyT127bRegistrationHasModelTagsLocalizationAndObtainability() throws IOException {
        CompleteContentCatalog catalog = CompleteContentCatalog.loadDefault();
        JsonObject enUs = loadJson("/assets/gt6modern/lang/en_us.json");
        JsonObject zhCn = loadJson("/assets/gt6modern/lang/zh_cn.json");

        for (var form : catalog.activeForms()) {
            String id = "gt6modern:" + form.registryPath();
            assertNotNull(loadJson("/assets/gt6modern/models/item/" + form.registryPath() + ".json"));
            assertTagContains("item", "forms/" + form.path(), id);
            assertTrue(enUs.has("form.gt6modern." + form.path()));
            assertTrue(zhCn.has("form.gt6modern." + form.path()));
            String domain = form.kind() == ContentKind.BLOCK ? "block" : "item";
            assertTrue(enUs.has(domain + ".gt6modern." + form.registryPath()));
            assertTrue(zhCn.has(domain + ".gt6modern." + form.registryPath()));
            if (form.kind() == ContentKind.BLOCK) {
                assertNotNull(loadJson("/assets/gt6modern/blockstates/" + form.registryPath() + ".json"));
                assertNotNull(loadJson("/assets/gt6modern/models/block/" + form.registryPath() + ".json"));
                assertTagContains("block", "forms/" + form.path(), id);
            }
        }
        for (var item : catalog.standaloneItems()) {
            String id = "gt6modern:" + item.registryPath();
            assertNotNull(loadJson("/assets/gt6modern/models/item/" + item.registryPath() + ".json"));
            assertTagContains("item", tagPath(item.commonTag()), id);
            assertTrue(enUs.has("item.gt6modern." + item.registryPath()));
            assertTrue(zhCn.has("item.gt6modern." + item.registryPath()));
            assertTrue(java.util.Set.of("DEFERRED_RECIPE", "HIDDEN").contains(item.obtainability()));
        }
        for (var block : catalog.standaloneBlocks()) {
            String id = "gt6modern:" + block.registryPath();
            assertNotNull(loadJson("/assets/gt6modern/models/item/" + block.registryPath() + ".json"));
            JsonObject blockstate = loadJson("/assets/gt6modern/blockstates/" + block.registryPath() + ".json");
            if (java.util.Set.of(
                    "asphalt", "cfoam", "concrete", "concrete_reinforced",
                    "glass", "glass_glow", "grass",
                    "asphalt_slab", "glass_slab", "glass_glow_slab", "cfoam_slab",
                    "concrete_slab", "concrete_reinforced_slab"
                ).contains(block.registryPath())) {
                var variants = blockstate.getAsJsonObject("variants");
                assertFalse(variants.isEmpty(), "Variant carrier must publish at least one model: " + id);
                for (var variant : variants.entrySet()) {
                    ResourceLocation model = ResourceLocation.parse(
                        variant.getValue().getAsJsonObject().get("model").getAsString()
                    );
                    assertNotNull(loadJson("/assets/" + model.getNamespace() + "/models/"
                        + model.getPath() + ".json"));
                }
            } else {
                assertNotNull(loadJson("/assets/gt6modern/models/block/" + block.registryPath() + ".json"));
            }
            assertNotNull(loadJson("/data/gt6modern/loot_table/blocks/" + block.registryPath() + ".json"));
            assertTagContains("item", tagPath(block.commonTag()), id);
            assertTagContains(
                "block", "blocks/" + block.family().toLowerCase(java.util.Locale.ROOT), id
            );
            assertTrue(enUs.has("block.gt6modern." + block.registryPath()));
            assertTrue(zhCn.has("block.gt6modern." + block.registryPath()));
            assertTrue(java.util.Set.of("DEFERRED_RECIPE", "T127C", "T127D")
                .contains(block.obtainability()));
        }
        for (var materialId : catalog.variants().keySet()) {
            String key = "material." + materialId.value().namespace() + "."
                + materialId.value().path().replace('/', '.');
            assertTrue(enUs.has(key));
            assertTrue(zhCn.has(key));
        }
    }

    private static String tagPath(String encodedTag) {
        return encodedTag.substring(encodedTag.indexOf(':') + 1);
    }

    private static void assertTagContains(String registry, String path, String expected)
            throws IOException {
        JsonObject tag = loadJson("/data/gt6modern/tags/" + registry + "/" + path + ".json");
        assertTrue(tag.getAsJsonArray("values").asList().stream()
            .anyMatch(value -> value.getAsString().equals(expected)), expected + " not in " + path);
    }

    @Test
    void kineticCrusherHasCompleteStaticWorldResources() throws IOException {
        JsonObject blockstate = loadJson(
            "/assets/gt6modern/blockstates/kinetic_crusher.json"
        );
        JsonObject itemModel = loadJson(
            "/assets/gt6modern/models/item/kinetic_crusher.json"
        );
        JsonObject loot = loadJson(
            "/data/gt6modern/loot_table/blocks/kinetic_crusher.json"
        );

        assertMachineFacingVariants(
            blockstate,
            "kinetic_crusher",
            new String[] {"idle", "processing", "output_blocked"}
        );
        for (String state : new String[] {"idle", "processing", "output_blocked"}) {
            JsonObject model = loadJson(
                "/assets/gt6modern/models/block/kinetic_crusher_" + state + ".json"
            );
            assertEquals("minecraft:block/block", model.get("parent").getAsString());
            assertEquals("minecraft:cutout_mipped", model.get("render_type").getAsString());
            assertEquals(2, model.getAsJsonArray("elements").size());
            assertEquals(
                "FFD2823C",
                faceColor(model, 0, "north")
            );
        }
        assertEquals(
            "gt6modern:block/kinetic_crusher_idle",
            itemModel.get("parent").getAsString()
        );
        assertCrusherTexturesArePackaged();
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
        JsonObject itemModel = loadJson(
            "/assets/gt6modern/models/item/bronze_steam_engine.json"
        );
        JsonObject loot = loadJson(
            "/data/gt6modern/loot_table/blocks/bronze_steam_engine.json"
        );

        assertMachineFacingVariants(
            blockstate,
            "bronze_steam_engine",
            new String[] {"stopped", "ready", "running"}
        );
        String[] states = {"stopped", "ready", "running"};
        String[] colors = {"FF555555", "FF0000FF", "FF00FF00"};
        for (int index = 0; index < states.length; index++) {
            JsonObject model = loadJson(
                "/assets/gt6modern/models/block/bronze_steam_engine_"
                    + states[index] + ".json"
            );
            assertEquals("minecraft:block/block", model.get("parent").getAsString());
            assertEquals("minecraft:cutout_mipped", model.get("render_type").getAsString());
            assertEquals(4, model.getAsJsonArray("elements").size());
            assertEquals("FFD2823C", faceColor(model, 0, "north"));
            assertEquals(colors[index], faceColor(model, 2, "north"));
            assertEquals(
                "gt6modern:block/machine/bronze_steam_engine/colored/engine_hull",
                model.getAsJsonObject("textures").get("status_base").getAsString()
            );
            assertEquals(
                "gt6modern:block/machine/bronze_steam_engine/overlay/engine_hull",
                model.getAsJsonObject("textures").get("status_overlay").getAsString()
            );
        }
        assertEquals(
            "gt6modern:block/bronze_steam_engine_ready",
            itemModel.get("parent").getAsString()
        );
        assertSteamEngineTexturesArePackaged();
        assertEquals(
            "gt6modern:bronze_steam_engine",
            loot.getAsJsonArray("pools").get(0).getAsJsonObject()
                .getAsJsonArray("entries").get(0).getAsJsonObject()
                .get("name").getAsString()
        );
    }

    @Test
    void starterPipeMaterialsHaveCompletePlaceholderWorldResources() throws IOException {
        for (String pipe : new String[] {"bronze_fluid_pipe", "brass_item_pipe"}) {
            JsonObject blockstate = loadJson(
                "/assets/gt6modern/blockstates/" + pipe + ".json"
            );
            JsonObject model = loadJson(
                "/assets/gt6modern/models/block/" + pipe + ".json"
            );
            JsonObject itemModel = loadJson(
                "/assets/gt6modern/models/item/" + pipe + ".json"
            );
            JsonObject loot = loadJson(
                "/data/gt6modern/loot_table/blocks/" + pipe + ".json"
            );

            assertConnectedTransportResources(blockstate, model);
            assertEquals(
                "gt6modern:block/" + pipe,
                itemModel.get("parent").getAsString()
            );
            assertEquals(
                "gt6modern:" + pipe,
                loot.getAsJsonArray("pools").get(0).getAsJsonObject()
                    .getAsJsonArray("entries").get(0).getAsJsonObject()
                    .get("name").getAsString()
            );
        }
    }

    private static void assertConnectedTransportResources(
        JsonObject blockstate,
        JsonObject inventoryModel
    ) {
        var multipart = blockstate.getAsJsonArray("multipart");
        assertNotNull(multipart);
        assertEquals(7, multipart.size());
        assertEquals("minecraft:block/block", inventoryModel.get("parent").getAsString());
        assertEquals(1, inventoryModel.getAsJsonArray("elements").size());
        for (String direction : new String[] {
            "down", "up", "north", "south", "west", "east"
        }) {
            assertTrue(multipart.asList().stream().anyMatch(element -> {
                JsonObject part = element.getAsJsonObject();
                return part.has("when")
                    && part.getAsJsonObject("when").has(direction)
                    && "true".equals(
                        part.getAsJsonObject("when").get(direction).getAsString()
                    );
            }));
        }
    }

    @Test
    void everyFluidBucketHasAClientInventoryModel() throws IOException {
        JsonObject enUs = loadJson("/assets/gt6modern/lang/en_us.json");
        JsonObject zhCn = loadJson("/assets/gt6modern/lang/zh_cn.json");
        for (var entry : org.gt6modern.core.fluid.CompleteFluidCatalog.loadDefault().entries()) {
            String path = entry.id().value().path();
            String bucket = path + "_bucket";
            JsonObject model = loadJson("/assets/gt6modern/models/item/" + bucket + ".json");
            assertEquals("minecraft:item/generated", model.get("parent").getAsString());
            // P12-H02 B2-B: shape template x content tint replaces the vanilla
            // bucket placeholder (see FluidContainerIconTest for the full lock).
            assertEquals(
                "gt6modern:item/form_shape/bucket",
                model.getAsJsonObject("textures").get("layer0").getAsString()
            );
            assertEquals(
                "gt6modern:item/form_shape/bucket_fill",
                model.getAsJsonObject("textures").get("layer1").getAsString()
            );
            assertTrue(enUs.has("fluid_type.gt6modern." + path));
            assertTrue(zhCn.has("fluid_type.gt6modern." + path));
            assertTrue(enUs.has("item.gt6modern." + bucket));
            assertTrue(zhCn.has("item.gt6modern." + bucket));
            assertTagContains("fluid", "catalog/all", "gt6modern:" + path);
        }
    }

    @Test
    void redstoneEmitterCoverHasAClientInventoryModel() throws IOException {
        JsonObject model = loadJson(
            "/assets/gt6modern/models/item/redstone_emitter_cover.json"
        );
        assertEquals("minecraft:item/generated", model.get("parent").getAsString());
        assertEquals(
            "gt6modern:item/legacy/cover/redstone_emitter",
            model.getAsJsonObject("textures").get("layer0").getAsString()
        );
    }

    @Test
    void resourceFilterCoversHaveClientInventoryModels() throws IOException {
        JsonObject itemFilter = loadJson(
            "/assets/gt6modern/models/item/item_filter_cover.json"
        );
        JsonObject fluidFilter = loadJson(
            "/assets/gt6modern/models/item/fluid_filter_cover.json"
        );
        assertEquals("minecraft:item/generated", itemFilter.get("parent").getAsString());
        assertEquals(
            "gt6modern:item/legacy/cover/item_filter",
            itemFilter.getAsJsonObject("textures").get("layer0").getAsString()
        );
        assertEquals("minecraft:item/generated", fluidFilter.get("parent").getAsString());
        assertEquals(
            "gt6modern:item/legacy/cover/fluid_filter",
            fluidFilter.getAsJsonObject("textures").get("layer0").getAsString()
        );
    }

    @Test
    void controlCoversHaveClientInventoryModels() throws IOException {
        JsonObject controller = loadJson(
            "/assets/gt6modern/models/item/cover_controller.json"
        );
        JsonObject shutter = loadJson(
            "/assets/gt6modern/models/item/shutter_cover.json"
        );
        assertEquals("minecraft:item/generated", controller.get("parent").getAsString());
        assertEquals(
            "gt6modern:item/legacy/cover/cover_controller",
            controller.getAsJsonObject("textures").get("layer0").getAsString()
        );
        assertEquals("minecraft:item/generated", shutter.get("parent").getAsString());
        assertEquals(
            "gt6modern:item/legacy/cover/shutter",
            shutter.getAsJsonObject("textures").get("layer0").getAsString()
        );
    }

    @Test
    void legacyCoverArtIsPackagedForItemsAndDynamicWorldSurfaces() throws IOException {
        for (String itemTexture : new String[] {
            "redstone_emitter", "item_filter", "fluid_filter", "cover_controller", "shutter"
        }) {
            assertPng("/assets/gt6modern/textures/item/legacy/cover/" + itemTexture + ".png");
        }

        for (String blockTexture : new String[] {
            "base",
            "filteritem/normal", "filteritem/inverted",
            "filterfluid/normal", "filterfluid/inverted",
            "coverswitch/base", "coverswitch/circuit",
            "shutter/normal", "shutter/inverted",
            "redstoneemitter/underlay"
        }) {
            assertPng("/assets/gt6modern/textures/block/legacy/cover/" + blockTexture + ".png");
        }
        for (int signal = 0; signal <= 15; signal++) {
            assertPng(
                "/assets/gt6modern/textures/block/legacy/cover/redstoneemitter/"
                    + signal + ".png"
            );
        }
    }

    @Test
    void legacyMaterialShapeTemplatesArePackaged() throws IOException {
        for (String textureSet : new String[] {"metallic", "copper", "shiny"}) {
            assertPng(
                "/assets/gt6modern/textures/block/material/" + textureSet + "/ore.png"
            );
            for (String form : new String[] {
                "crushed", "dust", "small_dust", "tiny_dust", "ingot", "nugget"
            }) {
                assertPng(
                    "/assets/gt6modern/textures/item/material/" + textureSet + "/"
                        + form + ".png"
                );
                assertPng(
                    "/assets/gt6modern/textures/item/material/" + textureSet + "/"
                        + form + "_overlay.png"
                );
            }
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

    private static void assertPng(String path) throws IOException {
        try (InputStream stream = GeneratedStarterResourcesTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, "Missing PNG resource: " + path);
            byte[] signature = stream.readNBytes(8);
            assertEquals(8, signature.length, "Truncated PNG resource: " + path);
            assertEquals(0x89, Byte.toUnsignedInt(signature[0]));
            assertEquals('P', Byte.toUnsignedInt(signature[1]));
            assertEquals('N', Byte.toUnsignedInt(signature[2]));
            assertEquals('G', Byte.toUnsignedInt(signature[3]));
        }
    }

    private static void assertStarterOreResources(
        StarterOreBlockFamilies.Family family,
        ResourceLocation blockId,
        String hostTexture
    ) throws IOException {
        String block = blockId.getPath();
        JsonObject blockstate = loadJson(
            "/assets/gt6modern/blockstates/" + block + ".json"
        );
        assertTrue(blockstate.has("variants"));

        JsonObject model = loadJson(
            "/assets/gt6modern/models/block/" + block + ".json"
        );
        assertEquals("minecraft:block/block", model.get("parent").getAsString());
        assertEquals("minecraft:cutout_mipped", model.get("render_type").getAsString());
        assertEquals(
            hostTexture,
            model.getAsJsonObject("textures").get("host").getAsString()
        );
        assertEquals(
            StarterMaterialTextureCatalog.oreTexture(family.material()).toString(),
            model.getAsJsonObject("textures").get("ore").getAsString()
        );
        assertEquals(2, model.getAsJsonArray("elements").size());
        assertEquals(
            StarterMaterialTextureCatalog.profile(family.material()).renderColorHex(),
            model.getAsJsonArray("elements")
                .get(1).getAsJsonObject()
                .getAsJsonObject("faces")
                .getAsJsonObject("north")
                .getAsJsonObject("neoforge_data")
                .get("color").getAsString()
        );

        JsonObject itemModel = loadJson(
            "/assets/gt6modern/models/item/" + block + ".json"
        );
        assertEquals("gt6modern:block/" + block, itemModel.get("parent").getAsString());

        JsonObject loot = loadJson(
            "/data/gt6modern/loot_table/blocks/" + block + ".json"
        );
        String drop = loot.getAsJsonArray("pools")
            .get(0).getAsJsonObject()
            .getAsJsonArray("entries")
            .get(0).getAsJsonObject()
            .get("name").getAsString();
        assertEquals(blockId.toString(), drop);
    }

    private static void assertMachineFacingVariants(
        JsonObject blockstate,
        String modelPrefix,
        String[] states
    ) {
        JsonObject variants = blockstate.getAsJsonObject("variants");
        assertNotNull(variants);
        assertEquals(12, variants.size());
        for (String direction : new String[] {"north", "east", "south", "west"}) {
            for (String state : states) {
                String key = "facing=" + direction + ",machine_state=" + state;
                assertTrue(variants.has(key), "Missing machine blockstate variant: " + key);
                assertEquals(
                    "gt6modern:block/" + modelPrefix + "_" + state,
                    variants.getAsJsonObject(key).get("model").getAsString()
                );
            }
        }
    }

    private static String faceColor(JsonObject model, int element, String face) {
        return model.getAsJsonArray("elements")
            .get(element).getAsJsonObject()
            .getAsJsonObject("faces")
            .getAsJsonObject(face)
            .getAsJsonObject("neoforge_data")
            .get("color").getAsString();
    }

    private static void assertCrusherTexturesArePackaged() throws IOException {
        for (String directory : new String[] {
            "colored", "overlay", "overlay_active", "overlay_running"
        }) {
            for (String face : new String[] {
                "bottom", "top", "front", "back", "left", "right"
            }) {
                assertPng(
                    "/assets/gt6modern/textures/block/machine/crusher/"
                        + directory + "/" + face + ".png"
                );
            }
        }
        for (String directory : new String[] {"overlay_active", "overlay_running"}) {
            JsonObject animation = loadJson(
                "/assets/gt6modern/textures/block/machine/crusher/"
                    + directory + "/front.png.mcmeta"
            );
            assertEquals(
                2,
                animation.getAsJsonObject("animation").get("frametime").getAsInt()
            );
        }
    }

    private static void assertSteamEngineTexturesArePackaged() throws IOException {
        for (String directory : new String[] {"colored", "overlay"}) {
            for (String texture : new String[] {
                "front", "back", "side", "cage", "pipe_side", "pipe", "engine", "engine_hull"
            }) {
                assertPng(
                    "/assets/gt6modern/textures/block/machine/bronze_steam_engine/"
                        + directory + "/" + texture + ".png"
                );
            }
        }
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

    @Test
    void everyReviewedUniversalRecipeHasEquivalentGeneratedData() throws IOException {
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var reviewed = GeneratedReviewedUniversalRecipes.all();
        var adapter = new ItemStackRecipeAdapter();
        assertEquals(1074, reviewed.size(), "The reviewed universal snapshot must be complete");
        for (var expected : reviewed) {
            String resourcePath = "/data/" + expected.id().value().namespace()
                + "/gt6modern/universal_recipes/" + expected.id().value().path() + ".json";
            var runtimeExpected = expected;
            if (expected.id().toString().equals("gt6modern:mortar/vanilla_gravel_to_flint")) {
                assertEquals(1, expected.itemOutputs().size());
                var rawOutput = expected.itemOutputs().getFirst();
                assertEquals("minecraft:flint", rawOutput.itemId().toString());
                assertEquals(1L, rawOutput.itemCount());
                assertTrue(rawOutput.tags().isEmpty());
                assertTrue(rawOutput.components().isEmpty());
                assertTrue(rawOutput.componentPatch().added().isEmpty());
                assertTrue(rawOutput.componentPatch().removed().isEmpty());
                assertTrue(rawOutput.materialForm().isEmpty());
                runtimeExpected = withOutputs(expected, java.util.List.of(adapter.toRecipeInput(
                    new ItemStack(Items.FLINT, 1), registries).orElseThrow()));
            } else if (expected.id().toString().equals("gt6modern:welder/b01_dense_titanium_wall")) {
                assertEquals(1, expected.itemOutputs().size());
                var rawOutput = expected.itemOutputs().getFirst();
                assertEquals("gt6modern:machine/multiblock_part/18026", rawOutput.itemId().toString());
                assertEquals(1L, rawOutput.itemCount());
                assertTrue(rawOutput.tags().isEmpty());
                assertTrue(rawOutput.components().isEmpty());
                assertTrue(rawOutput.componentPatch().added().isEmpty());
                assertTrue(rawOutput.componentPatch().removed().isEmpty());
                assertTrue(rawOutput.materialForm().isEmpty());
                var itemId = ResourceLocation.parse("gt6modern:machine/multiblock_part/18026");
                assertTrue(BuiltInRegistries.ITEM.containsKey(itemId));
                runtimeExpected = withOutputs(expected, java.util.List.of(adapter.toRecipeInput(
                    new ItemStack(BuiltInRegistries.ITEM.get(itemId), 1), registries).orElseThrow()));
            }
            assertEquals(
                runtimeExpected,
                UniversalProcessingRecipeJson.decode(
                    ResourceLocation.parse(expected.id().toString()),
                    loadJson(resourcePath),
                    registries
                )
            );
        }
    }

    private static UniversalProcessingRecipe withOutputs(
            UniversalProcessingRecipe recipe,
            java.util.List<org.gt6modern.core.recipe.RecipeItemStack> outputs) {
        return new UniversalProcessingRecipe(recipe.id(), recipe.recipeMapId(),
            recipe.itemInputs(), outputs, recipe.outputChances(), recipe.fluidInputs(),
            recipe.fluidOutputs(), recipe.durationTicks(), recipe.energy(),
            recipe.specialValue(), recipe.flags(), recipe.selector(), recipe.energyProfile());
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
