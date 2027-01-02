// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;

/** Source-backed low-tier hand manufacturing, using the existing paid-tool and anvil runtime. */
public final class B02ToolManufacturingRecipeProvider implements DataProvider {
    private static final String SOURCE = "src/main/java/gregtech/loaders/a/Loader_Tools.java";
    private static final String PIN = "3703e40308c8c030763fd6297dea8b210d2a77b1";
    // DYE_INDEX_Yellow on the pinned GT6 material declarations; only catalog-backed lens forms.
    private static final List<String> YELLOW_LENS_MATERIALS = List.of("yellow_diamond",
        "diamond_industrial", "heliodor", "yellow_sapphire", "andradite", "rainforest_jasper",
        "yellow_jasper", "tiger_eye", "tiger_iron", "yellow_aventurine", "golden_amber", "infused_air");
    private final PackOutput output;

    public B02ToolManufacturingRecipeProvider(PackOutput output) { this.output = output; }

    @Override public CompletableFuture<?> run(CachedOutput cache) {
        var stone = shaped(285, List.of("XX ", "XXS", "XX "), true);
        var stoneKeys = new JsonObject();
        stoneKeys.add("X", material("stone", "rock_gt"));
        stoneKeys.add("S", item("minecraft:stick"));
        stone.add("key", stoneKeys);
        stone.add("result", hammer("stone"));

        var head = shaped(327, List.of("II ", "IIh", "II "), false);
        var headKeys = new JsonObject();
        headKeys.add("I", item("minecraft:iron_ingot"));
        var tool = new JsonObject();
        tool.addProperty("tool", "craftingToolHardHammer");
        headKeys.add("h", tool);
        head.add("key", headKeys);
        var headResult = result("gt6modern:form_tool_head_hammer");
        var material = new JsonObject();
        material.addProperty("gt6modern:material_id", "gt6modern:iron");
        headResult.add("components", material);
        head.add("result", headResult);

        // D177: the GT crafting table now explicitly selects between this source output
        // and D148's unchanged Prospector for the same head and ordinary wooden stick.
        var iron = recipe(333, "gt6modern:source_shapeless");
        var ingredients = new JsonArray();
        ingredients.add(material("iron", "tool_head_hammer"));
        ingredients.add(item("minecraft:stick"));
        iron.add("ingredients", ingredients);
        iron.add("result", hammer("iron"));
        var anvil = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
            2185, "MultiTileEntityAnvil", List.of("RRR", "hR ", "RRR"), false);
        var anvilKeys = new JsonObject();
        anvilKeys.add("R", item("minecraft:stone"));
        anvilKeys.add("h", tool("craftingToolHardHammer"));
        anvil.add("key", anvilKeys);
        anvil.add("result", result("gt6modern:machine/tool_machine/32025"));

        var knife = shaped(SOURCE, 258, "KNIFE", List.of("SX"), true);
        var knifeKeys = new JsonObject();
        knifeKeys.add("S", item("minecraft:stick"));
        knifeKeys.add("X", item("minecraft:flint"));
        knife.add("key", knifeKeys);
        knife.add("result", toolResult("knife", "flint", "wood"));

        var fileHead = shaped(SOURCE, 304, "toolHeadFile", List.of(" P ", " Pk"), false);
        var fileHeadKeys = new JsonObject();
        fileHeadKeys.add("P", material("iron", "plate"));
        fileHeadKeys.add("k", tool("craftingToolKnife"));
        fileHead.add("key", fileHeadKeys);
        fileHead.add("result", materialResult("tool_head_file", "iron"));

        var file = recipe(SOURCE, 347, "FILE", "gt6modern:source_shapeless");
        var fileIngredients = new JsonArray();
        fileIngredients.add(material("iron", "tool_head_file"));
        fileIngredients.add(item("minecraft:stick"));
        file.add("ingredients", fileIngredients);
        file.add("result", toolResult("file", "iron", "wood"));

        var stick = shaped("src/main/java/gregtech/loaders/c/Loader_Recipes_Handlers.java",
            418, "stick.addListener", List.of("X ", " f"), false);
        var stickKeys = new JsonObject();
        stickKeys.add("X", item("minecraft:iron_ingot"));
        stickKeys.add("f", tool("craftingToolFile"));
        stick.add("key", stickKeys);
        stick.add("result", materialResult("stick", "iron"));

        var wrench = shaped(SOURCE, 310, "WRENCH", List.of("PhP", " P ", " P "), false);
        var wrenchKeys = new JsonObject();
        wrenchKeys.add("P", material("iron", "plate"));
        wrenchKeys.add("h", tool("craftingToolHardHammer"));
        wrench.add("key", wrenchKeys);
        // OreProcessing_Tool uses the primary material as its handle when mUseNormalHandle=false.
        wrench.add("result", toolResult("wrench", "iron", "iron"));
        var screwdriverHead = shaped(SOURCE, 306, "toolHeadScrewdriver", List.of("hS", "Sf"), false);
        var screwdriverKeys = new JsonObject();
        screwdriverKeys.add("S", material("iron", "stick"));
        screwdriverKeys.add("h", tool("craftingToolHardHammer"));
        screwdriverKeys.add("f", tool("craftingToolFile"));
        screwdriverHead.add("key", screwdriverKeys);
        screwdriverHead.add("result", materialResult("tool_head_screwdriver", "iron"));
        var screwdriver = assembledTool(349, "SCREWDRIVER", "screwdriver");

        var sawHead = shaped(SOURCE, 307, "toolHeadSaw", List.of("PP", "fh"), false);
        var sawKeys = new JsonObject();
        sawKeys.add("P", material("iron", "plate"));
        sawKeys.add("f", tool("craftingToolFile"));
        sawKeys.add("h", tool("craftingToolHardHammer"));
        sawHead.add("key", sawKeys);
        sawHead.add("result", materialResult("tool_head_saw", "iron"));
        var saw = assembledTool(350, "SAW", "saw");

        String processing = "src/main/java/gregtech/loaders/b/Loader_OreProcessing.java";
        var bolt = shaped(processing, 164, "stick2bolt", List.of("s ", " S"), false);
        var boltKeys = new JsonObject();
        boltKeys.add("s", tool("craftingToolSaw"));
        boltKeys.add("S", material("iron", "stick"));
        bolt.add("key", boltKeys);
        var bolts = materialResult("bolt", "iron");
        bolts.addProperty("count", 2);
        bolt.add("result", bolts);

        var screw = shaped(processing, 165, "bolt2screw", List.of("fX", "X "), false);
        var screwKeys = new JsonObject();
        screwKeys.add("f", tool("craftingToolFile"));
        screwKeys.add("X", material("iron", "bolt"));
        screw.add("key", screwKeys);
        screw.add("result", materialResult("screw", "iron"));

        var wirecutter = shaped(SOURCE, 324, "WIRECUTTER", List.of("PfP", "hPd", "STS"), false);
        var cutterKeys = new JsonObject();
        cutterKeys.add("P", material("iron", "plate"));
        cutterKeys.add("S", material("iron", "stick"));
        cutterKeys.add("T", material("iron", "screw"));
        cutterKeys.add("f", tool("craftingToolFile"));
        cutterKeys.add("h", tool("craftingToolHardHammer"));
        cutterKeys.add("d", tool("craftingToolScrewdriver"));
        wirecutter.add("key", cutterKeys);
        // The direct WIRECUTTER declaration has mUseNormalHandle=false, unlike head assembly.
        wirecutter.add("result", toolResult("wirecutter", "iron", "iron"));
        var tachometer = shaped("src/main/java/gregtech/items/MultiItemRandomTools.java",
            537, "IL.Tacho_Meter", List.of("TXT", "PCP", "TdT"), false);
        var tachometerKeys = new JsonObject();
        tachometerKeys.add("T", material("brass", "screw"));
        tachometerKeys.add("X", material("brass", "gear_gt_small"));
        tachometerKeys.add("P", material("brass", "plate"));
        tachometerKeys.add("d", tool("craftingToolScrewdriver"));
        // LoaderOreDictReRegistrations480-491: only source-listed itemRedstone forms.
        // oreRaw/ordinary plates have no native descriptor; external redstoneCrystal
        // has no native binding. In particular, Redstonia crystal is NOT source-listed.
        var redstone = new JsonArray();
        for (String pair : List.of("redstone/ore_raw", "redstone/gem_flawless", "redstone/gem",
                "redstonia/gem", "redstone/dust", "redstonia/dust", "redstone/plate",
                "redstonia/plate", "redstone/plate_gem", "redstonia/plate_gem", "redstone/crystal")) {
            var parts = pair.split("/");
            CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(parts[0]), parts[1], 1).ifPresent(stack ->
                redstone.add((stack.components().isEmpty() ? item(stack.itemId().toString())
                    : material(parts[0], parts[1])).get("ingredient")));
        }
        tachometerKeys.add("C", binding(redstone));
        tachometer.add("key", tachometerKeys);
        tachometer.add("result", result("gt6modern:standalone_multi_item_random_tools_10004"));
        return CompletableFuture.allOf(buzzsawAndLaserWelderRecipes(cache), stainlessMachineCasingRecipe(cache), stainlessBathRecipe(cache), wFamilyCrucibleRecipe(cache), carbonCrucibleRecipe(cache), innerCrucibleRecipes(cache), lvNanofabRecipe(cache), upperNanofabRecipes(cache), wFamilyMoldRecipe(cache), copperCircuitWiringRecipe(cache), bronzePressRecipe(cache), bronzeCrusherRecipe(cache), lvSteelOvenRecipe(cache), higherTierOvenRecipes(cache), higherTierPressRecipes(cache), higherTierExtruderRecipes(cache), bronzeLatheAndSifterRecipes(cache), sluiceAndCentrifugeRecipes(cache, false), sluiceAndCentrifugeRecipes(cache, true), bronzeShredderRecipe(cache), formingCompressorRecipe(cache, false), formingRollingVariants(cache, false), steelFormingRecipes(cache), steelOreWoodRecipes(cache), fixedCoreTierRecipes(cache,"titanium",0), fixedCoreTierRecipes(cache,"tungstensteel",1), squeezerRecipes(cache), dryerRecipes(cache), roastingOvenRecipes(cache), smelterRecipes(cache), crystallisationCrucibleRecipes(cache), mechanicalMixerRecipes(cache), burnerMixerRecipes(cache), electricMixerRecipes(cache), autocrafterRecipes(cache), mechanicalLoomRecipes(cache), electricLoomRecipes(cache), electricSifterRecipes(cache), electricSlicerRecipes(cache), boxUnboxinatorRecipes(cache), laminatorRecipes(cache), magneticMachineRecipes(cache), fixedFinishingWashRecipes(cache,"titanium",0,"pipe_large"), fixedFinishingWashRecipes(cache,"tungstensteel",1,"pipe_huge"), sandingAndPressureWashingRecipes(cache, false), sandingAndPressureWashingRecipes(cache, true), formingRollingMillRecipe(cache, false), lvLaserEngraverRecipe(cache), mvLaserEngraverRecipes(cache), higherTierLaserRecipes(cache), mvExtruderRecipes(cache), lvLowHeatExtruderRecipe(cache), formingWiremillRecipe(cache, false), lvCannerRecipe(cache), higherTierCannerRecipes(cache), boilerRecipes(cache), catalogSteamEngineRecipes(cache), brickBurningBoxRecipe(cache), metalBurningBoxRecipes(cache), fluidFuelBurningBoxRecipes(cache,false), fluidFuelBurningBoxRecipes(cache,true), fluidBedBurningBoxRecipes(cache), electricHeaterRecipes(cache), electricCo2LaserRecipes(cache), smallBatteryBoxRecipes(cache), largeBatteryBoxRecipes(cache), crystalChargerRecipes(cache), zpmDechargerRecipes(cache), portablePowerCellRecipes(cache), quantumEnergizerRecipes(cache), leadAcidBatteryRecipes(cache), alkalineBatteryRecipes(cache), nickelCadmiumBatteryRecipes(cache), lithiumCobaltBatteryRecipes(cache), lithiumManganeseBatteryRecipes(cache), electromagnetRecipes(cache), electricMotorRecipes(cache), electricDynamoRecipes(cache), electricEngineRecipes(cache), electricTransformerRecipes(cache), longDistanceTransformerRecipes(cache), rotationEngineRecipes(cache), transformerGearboxRecipes(cache), thermoelectricCoolerRecipes(cache), hotFluidGeneratorRecipes(cache), liquidMotorRecipes(cache), leadTableRecipes(cache), electricalRecipes(cache), upperCompactEmitterSensorRecipes(cache), thermometerRecipe(cache), mortarRecipes(cache), save(cache, "handheld_tachometer", tachometer), save(cache, "stone_hardhammer", stone),
            save(cache, "iron_hammer_head", head), save(cache, "iron_hardhammer", iron),
            save(cache, "stone_anvil", anvil), save(cache, "flint_knife", knife),
            save(cache, "iron_file_head", fileHead), save(cache, "iron_file", file),
            save(cache, "iron_stick", stick), save(cache, "iron_wrench", wrench),
            save(cache, "iron_screwdriver_head", screwdriverHead), save(cache, "iron_screwdriver", screwdriver),
            save(cache, "iron_saw_head", sawHead), save(cache, "iron_saw", saw),
            save(cache, "iron_bolt", bolt), save(cache, "iron_screw", screw), save(cache, "iron_wirecutter", wirecutter));
    }

    private CompletableFuture<?> boilerRecipes(CachedOutput cache) {
        int[] ids = {1200, 1201, 1202, 1210, 1211, 1203, 1204, 1205, 1206, 1209, 1207, 1208, 1212};
        String[] materials = {"lead", "bismuth", "bronze", "arsenic_copper", "arsenic_bronze",
            "invar", "steel", "chromium", "titanium", "netherite", "tungsten", "tungstensteel", "ultimet"};
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int strong = 0; strong < 2; strong++) {
            String form = strong == 0 ? "plate_double" : "plate_dense";
            for (int i = 0; i < ids.length; i++) {
                int id = ids[i] + strong * 50;
                var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                    553 + i + strong * 14, "MultiTileEntityBoilerTank", List.of(" P ", "PwP", "PhP"), false);
                var keys = new JsonObject();
                if (ids[i] == 1204 || ids[i] == 1207) {
                    keys.add("P", sourceMaterialFamily(ids[i] == 1204 ? "Steel" : "W", form));
                } else keys.add("P", material(materials[i], form));
                keys.add("w", tool("craftingToolWrench"));
                keys.add("h", tool("craftingToolHardHammer"));
                recipe.add("key", keys);
                recipe.add("result", result("gt6modern:machine/boiler_tank/" + id));
                saves.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                    .resolve("gt6modern/recipe/b03/boiler_" + id + ".json")));
            }
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> catalogSteamEngineRecipes(CachedOutput cache) {
        int[] ids = {1300, 1301, 1302, 1312, 1313, 1309, 1303, 1310, 1304, 1311, 1305, 1306, 1307, 1308};
        String[] materials = {"lead", "tin_alloy", "bronze", "arsenic_copper", "arsenic_bronze", "brass",
            "invar", "ironwood", "steel", "fiery_steel", "chromium", "titanium", "tungsten", "tungstensteel"};
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int strong = 0; strong < 2; strong++) {
            String plate = strong == 0 ? "plate_double" : "plate_dense";
            String spring = strong == 0 ? "spring_small" : "spring";
            for (int i = 0; i < ids.length; i++) {
                int id = ids[i] + strong * 50;
                var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                    584 + i + strong * 15, "MultiTileEntityEngineSteam", List.of("PhP", "SIS", "PwP"), false);
                var keys = new JsonObject();
                String family = ids[i] == 1304 ? "Steel" : ids[i] == 1307 ? "W" : null;
                keys.add("P", family == null ? material(materials[i], plate) : sourceMaterialFamily(family, plate));
                keys.add("S", family == null ? material(materials[i], "stick") : sourceMaterialFamily(family, "stick"));
                keys.add("I", family == null ? material(materials[i], spring) : sourceMaterialFamily(family, spring));
                keys.add("h", tool("craftingToolHardHammer"));
                keys.add("w", tool("craftingToolWrench"));
                recipe.add("key", keys);
                recipe.add("result", result("gt6modern:machine/steam_engine/" + id));
                saves.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                    .resolve("gt6modern/recipe/b03/catalog_steam_engine_" + id + ".json")));
            }
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> brickBurningBoxRecipe(CachedOutput cache) {
        var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 519,
            "MultiTileEntityGeneratorBrick", List.of("BBB", "BBB", "BFB"), false);
        var keys = new JsonObject();
        keys.add("B", item("minecraft:brick"));
        var firestarters = new JsonArray();
        firestarters.add(item("minecraft:flint_and_steel").get("ingredient"));
        firestarters.add(item("minecraft:fire_charge").get("ingredient"));
        keys.add("F", binding(firestarters));
        recipe.add("key", keys);
        recipe.add("result", result("gt6modern:machine/burning_box_generator/1199"));
        return DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
            .resolve("gt6modern/recipe/b03/brick_burning_box_1199.json"));
    }

    private CompletableFuture<?> metalBurningBoxRecipes(CachedOutput cache) {
        int[] ids = {1100, 1101, 1102, 1111, 1112, 1103, 1104, 1105, 1106, 1110, 1107, 1108, 1109};
        String[] materials = {"lead", "bismuth", "bronze", "arsenic_copper", "arsenic_bronze",
            "invar", "steel", "chromium", "titanium", "netherite", "tungsten", "tungstensteel", "tantalum_hafnium_carbide"};
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int dense = 0; dense < 2; dense++) {
            String ownForm = dense == 0 ? "plate" : "plate_quintuple";
            String copperForm = dense == 0 ? "plate_double" : "plate_dense";
            for (int i = 0; i < ids.length; i++) {
                int id = ids[i] + dense * 50;
                var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                    522 + i + dense * 14, "MultiTileEntityGeneratorMetal", List.of("PCP", "PwP", "BBB"), false);
                var keys = new JsonObject();
                if (ids[i] == 1104 || ids[i] == 1107)
                    keys.add("P", sourceMaterialFamily(ids[i] == 1104 ? "Steel" : "W", ownForm));
                else keys.add("P", material(materials[i], ownForm));
                keys.add("C", sourceMaterialFamily("Cu", copperForm));
                keys.add("B", item("minecraft:bricks"));
                keys.add("w", tool("craftingToolWrench"));
                recipe.add("key", keys);
                recipe.add("result", result("gt6modern:machine/burning_box_generator/" + id));
                saves.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                    .resolve("gt6modern/recipe/b03/solid_metal_burning_box_" + id + ".json")));
            }
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> fluidFuelBurningBoxRecipes(CachedOutput cache,boolean gas) {
        int[] ids = {1402, 1411, 1412, 1403, 1404, 1405, 1406, 1410, 1407, 1408, 1409};
        String[] materials = {"bronze", "arsenic_copper", "arsenic_bronze", "invar", "steel", "chromium",
            "titanium", "netherite", "tungsten", "tungstensteel", "tantalum_hafnium_carbide"};
        int[] pipes = {26123, 25353, 25378, 26403, 26143, 26283, 26183, 26663, 26203, 26223, 26643};
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int dense = 0; dense < 2; dense++) {
            String ownForm = dense == 0 ? "plate" : "plate_quintuple";
            String copperForm = dense == 0 ? "plate_double" : "plate_dense";
            for (int i = 0; i < ids.length; i++) {
                int id = ids[i] + dense * 50 + (gas ? 200 : 0);
                String group = ids[i] == 1404 ? "Steel" : ids[i] == 1407 ? "W" : null;
                var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                    (gas ? 649 : 619) + i + dense * 14, gas ? "MultiTileEntityGeneratorGas" : "MultiTileEntityGeneratorLiquid",
                    gas ? List.of("PCP", "BwB", "BIB") : List.of("PCP", "IwI", "BBB"), false);
                var keys = new JsonObject();
                keys.add("P", group == null ? material(materials[i], ownForm) : sourceMaterialFamily(group, ownForm));
                keys.add("C", sourceMaterialFamily("Cu", copperForm));
                if (dense == 0) {
                    keys.add("I", group == null ? material(materials[i], "plate_curved")
                        : sourceMaterialFamily(group, "plate_curved"));
                } else {
                    // Both legacy item and fluid pipe registrations target OP.pipeLarge.
                    // The registered Steel and W group members have only these exact large pipe identities.
                    keys.add("I", item("gt6modern:transport/" + (i == 1 || i == 2 ? "item_pipe/" : "fluid_pipe/") + pipes[i]));
                }
                keys.add("B", item("minecraft:bricks"));
                keys.add("w", tool("craftingToolWrench"));
                recipe.add("key", keys);
                recipe.add("result", result("gt6modern:machine/burning_box_generator/" + id));
                saves.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                    .resolve("gt6modern/recipe/b03/" + (gas ? "gas" : "liquid") + "_burning_box_" + id + ".json")));
            }
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> fluidBedBurningBoxRecipes(CachedOutput cache) {
        int[] ids = {9000, 9001, 9002, 9011, 9012, 9003, 9004, 9005, 9006, 9010, 9007, 9008, 9009};
        String[] materials = {"lead", "bismuth", "bronze", "arsenic_copper", "arsenic_bronze",
            "invar", "steel", "chromium", "titanium", "netherite", "tungsten", "tungstensteel", "tantalum_hafnium_carbide"};
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int dense = 0; dense < 2; dense++) {
            for (int i = 0; i < ids.length; i++) {
                int id = ids[i] + dense * 50;
                String group = ids[i] == 9004 ? "Steel" : ids[i] == 9007 ? "W" : null;
                var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                    678 + i + dense * 14, "MultiTileEntityGeneratorFluidBed", List.of("PCP", "UwU", "BXB"), false);
                var keys = new JsonObject();
                var forms = List.of(dense == 0 ? "plate" : "plate_quintuple", "plate_curved", "rotor");
                var symbols = List.of("P", "U", "X");
                for (int j = 0; j < forms.size(); j++) {
                    keys.add(symbols.get(j), group == null ? material(materials[i], forms.get(j)) : sourceMaterialFamily(group, forms.get(j)));
                }
                keys.add("C", sourceMaterialFamily("Cu", dense == 0 ? "plate_double" : "plate_dense"));
                keys.add("B", item("minecraft:bricks"));
                keys.add("w", tool("craftingToolWrench"));
                recipe.add("key", keys);
                recipe.add("result", result("gt6modern:machine/burning_box_generator/" + id));
                saves.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                    .resolve("gt6modern/recipe/b03/fluid_bed_burning_box_" + id + ".json")));
            }
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> electricHeaterRecipes(CachedOutput cache) {
        String[] materials = {"steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium"};
        int[] wires = {28350, 28301, 28603, 28907, 29365};
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < materials.length; i++) {
            int id = 10001 + i;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                817 + i, "MultiTileEntityHeaterElectric", List.of("TCT", "CMC", "TCd"), false);
            var keys = new JsonObject();
            keys.add("T", material(materials[i], "screw"));
            keys.add("M", material(materials[i], "casing_machine_double"));
            if (i == 0) {
                // Legacy ANY.Cu permits either bare wire identity independently at each slot.
                var choices = new JsonArray();
                choices.add(item("gt6modern:transport/electric_wire/28350").get("ingredient"));
                choices.add(item("gt6modern:transport/electric_wire/28400").get("ingredient"));
                keys.add("C", binding(choices));
            } else {
                keys.add("C", item("gt6modern:transport/electric_wire/" + wires[i]));
            }
            keys.add("d", tool("craftingToolScrewdriver"));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/energy_converter/" + id));
            saves.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b03/electric_heater_" + id + ".json")));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> smallBatteryBoxRecipes(CachedOutput cache) {
        String[] materials = {"steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium"};
        int[] wires = {28050, 28350, 28700, 29000, 29250};
        int[] cables = {28066, 28366, 28716, 29016, 29266};
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < materials.length; i++) {
            int id = 10081 + i;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                894, "MultiTileEntityBatteryBox", List.of("WCW", "WCW", "XMX"), false);
            var keys = new JsonObject();
            if (i == 1) {
                var wireChoices = new JsonArray();
                wireChoices.add(item("gt6modern:transport/electric_wire/28350").get("ingredient"));
                wireChoices.add(item("gt6modern:transport/electric_wire/28400").get("ingredient"));
                keys.add("W", binding(wireChoices));
                var cableChoices = new JsonArray();
                cableChoices.add(item("gt6modern:transport/electric_cable/28366").get("ingredient"));
                cableChoices.add(item("gt6modern:transport/electric_cable/28416").get("ingredient"));
                keys.add("C", binding(cableChoices));
            } else {
                keys.add("W", item("gt6modern:transport/electric_wire/" + wires[i]));
                keys.add("C", item("gt6modern:transport/electric_cable/" + cables[i]));
            }
            keys.add("X", tag("gt6modern:circuit" + (i + 1)));
            keys.add("M", material(materials[i], "casing_machine"));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/battery_box/" + id));
            saves.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b03/small_battery_box_" + id + ".json")));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> largeBatteryBoxRecipes(CachedOutput cache) {
        int[] wires = {28053, 28353, 28703, 29003, 29253};
        int[] cables = {28069, 28369, 28719, 29019, 29269};
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < wires.length; i++) {
            int id = 10091 + i;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                895, "MultiTileEntityBatteryBoxLarge", List.of("WCW", "WCW", "XMX"), false);
            var keys = new JsonObject();
            if (i == 1) {
                var wireChoices = new JsonArray();
                wireChoices.add(item("gt6modern:transport/electric_wire/28353").get("ingredient"));
                wireChoices.add(item("gt6modern:transport/electric_wire/28403").get("ingredient"));
                keys.add("W", binding(wireChoices));
                var cableChoices = new JsonArray();
                cableChoices.add(item("gt6modern:transport/electric_cable/28369").get("ingredient"));
                cableChoices.add(item("gt6modern:transport/electric_cable/28419").get("ingredient"));
                keys.add("C", binding(cableChoices));
            } else {
                keys.add("W", item("gt6modern:transport/electric_wire/" + wires[i]));
                keys.add("C", item("gt6modern:transport/electric_cable/" + cables[i]));
            }
            keys.add("X", tag("gt6modern:circuit" + (i + 1)));
            keys.add("M", item("gt6modern:machine/energy_converter/" + (10041 + i)));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/battery_box/" + id));
            saves.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b03/large_battery_box_" + id + ".json")));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> quantumEnergizerRecipes(CachedOutput cache) {
        final int machineBase = 10120;
        final int fieldBase = 12100;
        final int emitterBase = 12120;
        final int sensorBase = 12140;
        final int sourceBase = 961;
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int tier = 1; tier <= 5; tier++) {
            int id = machineBase + tier;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                sourceBase + tier, "MultiTileEntityQuantumEnergizerLaser", List.of("CFC", "SME", "CFC"), false);
            var keys = new JsonObject();
            keys.add("C", item("gt6modern:standalone_multi_item_technological_30504"));
            keys.add("F", item("gt6modern:standalone_multi_item_technological_" + (fieldBase + tier)));
            keys.add("S", item("gt6modern:standalone_multi_item_technological_" + (sensorBase + tier)));
            keys.add("E", item("gt6modern:standalone_multi_item_technological_" + (emitterBase + tier)));
            keys.add("M", material("osmiridium", "casing_machine"));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/laser_chain/" + id));
            saves.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b03/quantum_energizer_" + id + ".json")));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> crystalChargerRecipes(CachedOutput cache) {
        String[] materials = {
            "tin_alloy", "steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium", "iridium"
        };
        int normalBase = 10130;
        int largeBase = 10140;
        int fieldBase = 12100;
        String processor = "gt6modern:standalone_multi_item_technological_30503";
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int tier = 0; tier < materials.length; tier++) {
            String normalPath = "gt6modern:machine/crystal_charger/"
                + (tier == 0 ? "101301015" : Integer.toString(normalBase + tier));
            String largePath = "gt6modern:machine/crystal_charger/"
                + (tier == 0 ? "101401016" : Integer.toString(largeBase + tier));
            for (boolean large : new boolean[] {false, true}) {
                int id = (large ? largeBase : normalBase) + tier;
                var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                    large ? 972 : 971, large ? "MultiTileEntityCrystalChargerLarge" : "MultiTileEntityCrystalCharger",
                    List.of("FCF", "FCF", "PMP"), false);
                var keys = new JsonObject();
                keys.add("F", item("gt6modern:standalone_multi_item_technological_" + (fieldBase + tier)));
                keys.add("C", tag("gt6modern:circuit" + tier));
                keys.add("P", item(processor));
                keys.add("M", large ? item(normalPath) : material(materials[tier], "casing_machine"));
                recipe.add("key", keys);
                recipe.add("result", result(large ? largePath : normalPath));
                saves.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                    .resolve("gt6modern/recipe/b03/crystal_charger_" + id + ".json")));
            }
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> zpmDechargerRecipes(CachedOutput cache) {
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int id : new int[] {11170, 11171}) {
            boolean quantum = id == 11170;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                quantum ? 1000 : 1001, quantum ? "MultiTileEntityZPMDechargerQU" : "MultiTileEntityZPMDechargerEU",
                List.of("PCP", "CMC", "FCF"), false);
            var keys = new JsonObject();
            keys.add("P", item("gt6modern:standalone_multi_item_technological_" + (quantum ? 30502 : 30504)));
            keys.add("C", tag("gt6modern:circuit6"));
            keys.add("M", material("osmiridium", "casing_machine_dense"));
            keys.add("F", item("gt6modern:standalone_multi_item_technological_12106"));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/crystal_charger/" + id));
            saves.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b03/zpm_decharger_" + id + ".json")));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> portablePowerCellRecipes(CachedOutput cache) {
        String source = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
        var hydrogen = shaped(source, 1095, "MultiTileEntityPowerCell",
            List.of("ACA", "FPF", "ACA"), false);
        var hydrogenKeys = new JsonObject();
        hydrogenKeys.add("A", material("aluminium", "casing_small"));
        hydrogenKeys.add("C", tag("gt6modern:circuit4"));
        hydrogenKeys.add("P", material("platinum", "foil"));
        hydrogenKeys.add("F", sourceMaterialFamily("Plastic", "foil"));
        hydrogen.add("key", hydrogenKeys);
        hydrogen.add("result", result("gt6modern:machine/battery_box/14700"));

        var helium = shaped(source, 1099, "MultiTileEntityAneutronicFusion",
            List.of("VPV", "GFG", "VGV"), false);
        var heliumKeys = new JsonObject();
        heliumKeys.add("V", material("vibranium", "plate_gem_tiny"));
        heliumKeys.add("P", item("gt6modern:standalone_multi_item_technological_30502"));
        heliumKeys.add("G", material("graphene", "foil"));
        heliumKeys.add("F", item("gt6modern:standalone_multi_item_technological_12105"));
        helium.add("key", heliumKeys);
        helium.add("result", result("gt6modern:machine/multiblock_processor/14600"));
        var folder = output.getOutputFolder(PackOutput.Target.DATA_PACK).resolve("gt6modern/recipe/b03");
        return CompletableFuture.allOf(
            DataProvider.saveStable(cache, hydrogen, folder.resolve("portable_power_cell_empty_14700.json")),
            DataProvider.saveStable(cache, helium, folder.resolve("portable_power_cell_empty_14600.json")));
    }

    private CompletableFuture<?> leadAcidBatteryRecipes(CachedOutput cache) {
        return batteryRecipes(cache, 14000, 1009, 20001, "lead_acid_battery", false);
    }

    private CompletableFuture<?> alkalineBatteryRecipes(CachedOutput cache) {
        return batteryRecipes(cache, 14010, 1033, 20003, "alkaline_battery", false);
    }

    private CompletableFuture<?> nickelCadmiumBatteryRecipes(CachedOutput cache) {
        return batteryRecipes(cache, 14020, 1044, 20005, "nickel_cadmium_battery", false);
    }

    private CompletableFuture<?> lithiumCobaltBatteryRecipes(CachedOutput cache) {
        return batteryRecipes(cache, 14030, 1054, 20007, "lithium_cobalt_battery", true);
    }

    private CompletableFuture<?> lithiumManganeseBatteryRecipes(CachedOutput cache) {
        return batteryRecipes(cache, 14040, 1064, 20009, "lithium_manganese_battery", true);
    }

    private CompletableFuture<?> batteryRecipes(CachedOutput cache, int firstId, int firstSourceLine,
                                                int filledCellId, String recipePrefix, boolean advanced) {
        int[] cables = {28116, 28066, 28366, 28716, 29016};
        int[] voltages = {8, 32, 128, 512, 2048};
        var patterns = List.of(advanced ? List.of("Wx", "BC", "P ") : List.of("Wx", "B ", "P "),
            advanced ? List.of("CWx", "PBP", " B ") : List.of(" Wx", "PBP", " B "),
            List.of("WxW", "BCB", "PBP"), List.of("WxW", "BCB", "BPB"), List.of("WPW", "BCB", "BBB"));
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < cables.length; i++) {
            int id = firstId + i;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                firstSourceLine + i, (advanced ? "MultiTileEntityBatteryAdvEU" : "MultiTileEntityBatteryEU")
                    + voltages[i], patterns.get(i), false);
            var keys = new JsonObject();
            if (i == 2) {
                var cableChoices = new JsonArray();
                cableChoices.add(item("gt6modern:transport/electric_cable/28366").get("ingredient"));
                cableChoices.add(item("gt6modern:transport/electric_cable/28416").get("ingredient"));
                keys.add("W", binding(cableChoices));
            } else {
                keys.add("W", item("gt6modern:transport/electric_cable/" + cables[i]));
            }
            keys.add("B", item("gt6modern:standalone_multi_item_technological_" + filledCellId));
            keys.add("P", material("battery_alloy", "plate"));
            if (i < 4) {
                keys.add("x", tool("craftingToolWireCutter"));
            }
            if (advanced || i >= 2) {
                keys.add("C", tag("gt6modern:circuit" + (advanced ? i + 2 : i)));
            }
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/battery_box/" + id));
            saves.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b03/" + recipePrefix + "_" + id + ".json")));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> electricCo2LaserRecipes(CachedOutput cache) {
        String[] materials = {"steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium"};
        int[] cables = {28066, 28366, 28716, 29019, 29269};
        var shapes = List.of(List.of(" L ", " W ", "CMC"), List.of("L L", "W W", "CMC"),
            List.of("LLL", "WWW", "CMC"), List.of("L L", "LWL", "CMC"), List.of("LLL", "LWL", "CMC"));
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < materials.length; i++) {
            int id = 10101 + i;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                930 + i, "MultiTileEntityLaserElectric", shapes.get(i), false);
            var keys = new JsonObject();
            keys.add("L", item("gt6modern:standalone_multi_item_technological_11008"));
            keys.add("C", tag("gt6modern:circuit" + (i + 1)));
            keys.add("M", material(materials[i], "casing_machine"));
            if (i == 1) {
                // Source ANY.Cu allows each MV insulated width-one cable slot independently.
                var choices = new JsonArray();
                choices.add(item("gt6modern:transport/electric_cable/28366").get("ingredient"));
                choices.add(item("gt6modern:transport/electric_cable/28416").get("ingredient"));
                keys.add("W", binding(choices));
            } else {
                keys.add("W", item("gt6modern:transport/electric_cable/" + cables[i]));
            }
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/laser_chain/" + id));
            saves.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b03/electric_co2_laser_" + id + ".json")));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> electromagnetRecipes(CachedOutput cache) {
        String[] materials = {"steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium"};
        int[] wires = {28350, 28351, 28403, 28407, 28415};
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < materials.length; i++) {
            int id = 10031 + i;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                865 + i, "MultiTileEntityMagnetElectric", List.of("CxC", "CMC", "CwC"), false);
            var keys = new JsonObject();
            keys.add("M", material(materials[i], "casing_machine"));
            if (i < 2) {
                // ANY.Cu accepts either bare copper variant independently in each wire slot.
                var choices = new JsonArray();
                choices.add(item("gt6modern:transport/electric_wire/" + wires[i]).get("ingredient"));
                choices.add(item("gt6modern:transport/electric_wire/" + (28400 + i)).get("ingredient"));
                keys.add("C", binding(choices));
            } else {
                keys.add("C", item("gt6modern:transport/electric_wire/" + wires[i]));
            }
            keys.add("x", tool("craftingToolWireCutter"));
            keys.add("w", tool("craftingToolWrench"));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/energy_converter/" + id));
            saves.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b03/electromagnet_" + id + ".json")));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> electricMotorRecipes(CachedOutput cache) {
        String[] materials = {"steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium"};
        String[] magnetic = {"iron_magnetic", "steel_magnetic", "steel_magnetic", "neodymium_magnetic", "neodymium_magnetic"};
        int[] wires = {28350, 28351, 28403, 28407, 28415};
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < materials.length; i++) {
            int id = 10021 + i;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                849 + i, "MultiTileEntityMotorElectric", List.of("TIT", "CMC", "TGd"), false);
            var keys = new JsonObject();
            keys.add("T", material(materials[i], "screw"));
            keys.add("I", material(magnetic[i], "stick_long"));
            keys.add("M", material(materials[i], "casing_machine_double"));
            keys.add("G", material(materials[i], "gear_gt"));
            if (i < 2) {
                // Source ANY.Cu binds each bare wire slot independently at the specified width.
                var choices = new JsonArray();
                choices.add(item("gt6modern:transport/electric_wire/" + wires[i]).get("ingredient"));
                choices.add(item("gt6modern:transport/electric_wire/" + (28400 + i)).get("ingredient"));
                keys.add("C", binding(choices));
            } else {
                keys.add("C", item("gt6modern:transport/electric_wire/" + wires[i]));
            }
            keys.add("d", tool("craftingToolScrewdriver"));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/energy_converter/" + id));
            saves.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b03/electric_motor_" + id + ".json")));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> electricDynamoRecipes(CachedOutput cache) {
        String[] materials = {"steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium"};
        String[] magnetic = {"iron_magnetic", "steel_magnetic", "steel_magnetic", "neodymium_magnetic", "neodymium_magnetic"};
        int[] wires = {28350, 28351, 28403, 28407, 28415};
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < materials.length; i++) {
            int id = 10111 + i;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                946 + i, "MultiTileEntityDynamoElectric", List.of("TGT", "CMC", "TId"), false);
            var keys = new JsonObject();
            keys.add("T", material(materials[i], "screw"));
            keys.add("I", material(magnetic[i], "stick_long"));
            keys.add("M", material(materials[i], "casing_machine_double"));
            keys.add("G", material(materials[i], "gear_gt"));
            if (i < 2) {
                // Source ANY.Cu binds each bare wire slot independently at the specified width.
                var choices = new JsonArray();
                choices.add(item("gt6modern:transport/electric_wire/" + wires[i]).get("ingredient"));
                choices.add(item("gt6modern:transport/electric_wire/" + (28400 + i)).get("ingredient"));
                keys.add("C", binding(choices));
            } else {
                keys.add("C", item("gt6modern:transport/electric_wire/" + wires[i]));
            }
            keys.add("d", tool("craftingToolScrewdriver"));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/energy_converter/" + id));
            saves.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b03/electric_dynamo_" + id + ".json")));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> electricEngineRecipes(CachedOutput cache) {
        String[] materials = {"steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium"};
        String[] magnetic = {"iron_magnetic", "steel_magnetic", "steel_magnetic", "neodymium_magnetic", "neodymium_magnetic"};
        int[] wires = {28350, 28351, 28403, 28407, 28415};
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < materials.length; i++) {
            int id = 10011 + i;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                833 + i, "MultiTileEntityEngineElectric", List.of("PhP", "CIC", "PwP"), false);
            var keys = new JsonObject();
            keys.add("P", material(materials[i], "plate_triple"));
            keys.add("I", material(magnetic[i], "stick_long"));
            if (i < 2) {
                var choices = new JsonArray();
                choices.add(item("gt6modern:transport/electric_wire/" + wires[i]).get("ingredient"));
                choices.add(item("gt6modern:transport/electric_wire/" + (28400 + i)).get("ingredient"));
                keys.add("C", binding(choices));
            } else {
                keys.add("C", item("gt6modern:transport/electric_wire/" + wires[i]));
            }
            keys.add("h", tool("craftingToolHardHammer"));
            keys.add("w", tool("craftingToolWrench"));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/energy_converter/" + id));
            saves.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b03/electric_engine_" + id + ".json")));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> electricTransformerRecipes(CachedOutput cache) {
        String[] casings = {"tin_alloy", "steel_galvanized", "aluminium", "stainless_steel",
            "chromium", "titanium", "iridium", "osmium_elemental", "trinitanium"};
        // Pinned ANY.Iron intersected with registered physical double-plate forms (Enori is a gem).
        var ironPlates = new JsonArray();
        for (String material : List.of("iron", "wrought_iron", "cast_iron", "iron_compressed", "pig_iron",
                "meteoric_iron", "meteorite", "steel", "knightmetal", "meteoric_steel")) {
            ironPlates.add(material(material, "plate_double").get("ingredient"));
        }
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < casings.length; i++) {
            int id = 10040 + i;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                881 + i, "MultiTileEntityTransformerElectric", List.of("WIW", "XMx", "WIW"), false);
            var keys = new JsonObject();
            if (i < 3) {
                var single = new JsonArray();
                single.add(item("gt6modern:transport/electric_wire/28350").get("ingredient"));
                single.add(item("gt6modern:transport/electric_wire/28400").get("ingredient"));
                var quadruple = new JsonArray();
                quadruple.add(item("gt6modern:transport/electric_wire/28353").get("ingredient"));
                quadruple.add(item("gt6modern:transport/electric_wire/28403").get("ingredient"));
                keys.add("W", binding(single));
                keys.add("X", binding(quadruple));
            } else {
                keys.add("W", item("gt6modern:transport/electric_wire/28400"));
                keys.add("X", item("gt6modern:transport/electric_wire/28403"));
            }
            keys.add("I", binding(ironPlates.deepCopy()));
            keys.add("M", material(casings[i], "casing_machine"));
            keys.add("x", tool("craftingToolWireCutter"));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/energy_converter/" + id));
            saves.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b03/electric_transformer_" + id + ".json")));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> longDistanceTransformerRecipes(CachedOutput cache) {
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < 5; i++) {
            int id = 10064 + i;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                909 + i, "MultiTileEntityLongDistanceTransformer", List.of("WMW", "MxM", "WMW"), false);
            var keys = new JsonObject();
            keys.add("W", item("gt6modern:transport/electric_cable/28419"));
            keys.add("M", item("gt6modern:machine/energy_converter/" + (10044 + i)));
            keys.add("x", tool("craftingToolWireCutter"));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/energy_converter/" + id));
            saves.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b03/long_distance_transformer_" + id + ".json")));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> transformerGearboxRecipes(CachedOutput cache) {
        int[] ids = {24808, 24818, 24778, 24788, 24798, 24828, 24838, 24848, 24858, 24868, 24878, 24888, 24898};
        int[] lines = {1668, 1677, 1685, 1693, 1701, 1709, 1717, 1725, 1733, 1741, 1749, 1757, 1765};
        String[] materials = {"wood_treated", "bronze", "brass", "arsenic_copper", "arsenic_bronze",
            "steel", "titanium", "tungstensteel", "iridium", "titanium_iridium", "trinitanium", "trinaquadalloy", "adamantium"};
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < ids.length; i++) {
            int id = ids[i];
            boolean wood = i == 0, steel = id == 24828;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                lines[i], "MultiTileEntityTransformerRotation", wood ? List.of("ASL", "SGS", "PSA") : List.of("ASL", "SGS", "MSA"), false);
            var keys = new JsonObject();
            keys.add("S", rotationEngineMaterial(materials[i], "gear_gt_small", steel));
            keys.add("G", rotationEngineMaterial(materials[i], "gear_gt", steel));
            keys.add(wood ? "P" : "M", rotationEngineMaterial(materials[i], wood ? "plate" : "casing_machine_double", steel));
            keys.add("A", item("gt6modern:transport/rotational_axle/" + (id - 7)));
            // Same verified canonical physical buckets as the existing source Gearbox rows:
            // early recipes additionally accept seed oil; no unverified fluid-container family widening.
            var oils = new JsonArray();
            oils.add(item("gt6modern:lubricant_bucket").get("ingredient"));
            if (i < 5) oils.add(item("gt6modern:seed_oil_bucket").get("ingredient"));
            keys.add("L", binding(oils));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/energy_converter/" + id));
            saves.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b03/transformer_gearbox_" + id + ".json")));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> rotationEngineRecipes(CachedOutput cache) {
        int[] ids = {24807, 24817, 24777, 24787, 24797, 24827, 24837, 24847, 24857, 24867, 24877, 24887, 24897};
        int[] lines = {1667, 1676, 1684, 1692, 1700, 1708, 1716, 1724, 1732, 1740, 1748, 1756, 1764};
        String[] materials = {"wood_treated", "bronze", "brass", "arsenic_copper", "arsenic_bronze",
            "steel", "titanium", "tungstensteel", "iridium", "titanium_iridium", "trinitanium", "trinaquadalloy", "adamantium"};
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < ids.length; i++) {
            int id = ids[i];
            boolean wood = i == 0, steel = id == 24827;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                lines[i], "MultiTileEntityEngineRotation", wood ? List.of("PSP", "wAL", "GAG") : List.of("SAS", "wML", "GAG"), false);
            var keys = new JsonObject();
            keys.add("S", rotationEngineMaterial(materials[i], "gear_gt_small", steel));
            keys.add("G", rotationEngineMaterial(materials[i], "gear_gt", steel));
            keys.add(wood ? "P" : "M", rotationEngineMaterial(materials[i], wood ? "plate" : "casing_machine", steel));
            keys.add("A", item("gt6modern:transport/rotational_axle/" + (id - 6)));
            keys.add("w", tool("craftingToolWrench"));
            // Same verified canonical physical buckets as the existing source Gearbox rows:
            // early recipes additionally accept seed oil; no unverified fluid-container family widening.
            var oils = new JsonArray();
            oils.add(item("gt6modern:lubricant_bucket").get("ingredient"));
            if (i < 5) oils.add(item("gt6modern:seed_oil_bucket").get("ingredient"));
            keys.add("L", binding(oils));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/energy_converter/" + id));
            saves.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b03/rotation_engine_" + id + ".json")));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private static JsonObject rotationEngineMaterial(String material, String form, boolean steel) {
        if (!steel) return material(material, form);
        // Pinned ANY.Steel intersected with the registered physical gear/casing forms independently per key.
        var choices = new JsonArray();
        for (String member : List.of("steel", "knightmetal", "meteoric_steel")) {
            if (!addCatalogMaterial(choices, MaterialId.gt6Modern(member), form)) {
                throw new IllegalStateException("Missing verified Rotation Engine ANY.Steel member " + member + "/" + form);
            }
        }
        return binding(choices);
    }

    private CompletableFuture<?> thermoelectricCoolerRecipes(CachedOutput cache) {
        String[] materials = {"steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium"};
        String[] plates = {"plate", "plate_double", "plate_triple", "plate_quadruple", "plate_quintuple"};
        int[] cables = {28066, 28366, 28716, 29016, 29266};
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < materials.length; i++) {
            int id = 10161 + i;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                985 + i, "MultiTileEntityCoolerElectric", List.of("WPw", "CMC", "xPW"), false);
            var keys = new JsonObject();
            keys.add("P", material("silicon", plates[i]));
            keys.add("M", material(materials[i], "casing_machine"));
            var copper = new JsonArray();
            copper.add(material("copper", plates[i]).get("ingredient"));
            copper.add(material("annealed_copper", plates[i]).get("ingredient"));
            keys.add("C", binding(copper));
            if (i == 1) {
                var choices = new JsonArray();
                choices.add(item("gt6modern:transport/electric_cable/28366").get("ingredient"));
                choices.add(item("gt6modern:transport/electric_cable/28416").get("ingredient"));
                keys.add("W", binding(choices));
            } else {
                keys.add("W", item("gt6modern:transport/electric_cable/" + cables[i]));
            }
            keys.add("w", tool("craftingToolWrench"));
            keys.add("x", tool("craftingToolWireCutter"));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/energy_converter/" + id));
            saves.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b03/thermoelectric_cooler_" + id + ".json")));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> hotFluidGeneratorRecipes(CachedOutput cache) {
        int[] ids = {9103, 9107, 9108, 9109, 9153, 9157, 9158, 9159};
        int[] lines = {709, 710, 711, 712, 714, 715, 716, 717};
        String[] casings = {"invar", "tungsten", "tungstensteel", "tantalum_hafnium_carbide"};
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < ids.length; i++) {
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                lines[i], "MultiTileEntityGeneratorHotFluid", List.of("PCP", "OwO", "PMP"), false);
            var keys = new JsonObject();
            keys.add("P", material("lead", i < 4 ? "plate" : "plate_quadruple"));
            String casingForm = i < 4 ? "casing_machine" : "casing_machine_quadruple";
            if (i % 4 == 1) {
                var members = new JsonArray();
                for (var member : RuleMaterialProfiles.members("W")) {
                    members.add(material(member.materialId().value().path(), casingForm).get("ingredient"));
                }
                keys.add("M", binding(members));
            } else keys.add("M", material(casings[i % 4], casingForm));
            String plateForm = i < 4 ? "plate_double" : "plate_dense";
            if (i % 4 == 0) {
                var members = new JsonArray();
                for (var member : RuleMaterialProfiles.members("Cu")) {
                    members.add(material(member.materialId().value().path(), plateForm).get("ingredient"));
                }
                keys.add("C", binding(members));
            } else keys.add("C", material("annealed_copper", plateForm));
            keys.add("O", item("gt6modern:transport/fluid_pipe/" + (i < 4 ? 26101 : 26103)));
            keys.add("w", tool("craftingToolWrench"));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/burning_box_generator/" + ids[i]));
            saves.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b03/hot_fluid_generator_" + ids[i] + ".json")));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> liquidMotorRecipes(CachedOutput cache) {
        int[] ids = {9147, 9146, 9145, 9148, 9149, 9197, 9198, 9199};
        String[] materials = {"bronze", "arsenic_copper", "arsenic_bronze", "steel",
            "invar", "titanium", "tungstensteel", "iridium"};
        var lubricant = new JsonArray();
        lubricant.add(item("gt6modern:standalone_multi_item_bottles_32764").get("ingredient"));
        lubricant.add(item("gt6modern:lubricant_bucket").get("ingredient"));
        for (int id : new int[]{2010, 2110, 2210, 2310, 2410, 2510, 2610, 2710, 2810}) {
            lubricant.add(item("gt6modern:standalone_multi_item_random_tools_" + id).get("ingredient"));
        }
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < ids.length; i++) {
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                722 + i, "MultiTileEntityMotorLiquid", List.of("PLP", "SMS", "GPC"), false);
            var keys = new JsonObject();
            String[] symbols = {"P", "S", "M", "G", "C"};
            String[] forms = {"plate_curved", "stick", "casing_machine_double", "gear_gt", "gear_gt_small"};
            for (int j = 0; j < forms.length; j++) {
                if (ids[i] == 9148) {
                    var alternatives = new JsonArray();
                    for (var member : RuleMaterialProfiles.members("Steel")) {
                        alternatives.add(material(member.materialId().value().path(), forms[j]).get("ingredient"));
                    }
                    keys.add(symbols[j], binding(alternatives));
                } else keys.add(symbols[j], material(materials[i], forms[j]));
            }
            keys.add("L", binding(lubricant.deepCopy()));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/energy_converter/" + ids[i]));
            saves.add(DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b03/liquid_motor_" + ids[i] + ".json")));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> leadTableRecipes(CachedOutput cache) {
        var rod = shaped("src/main/java/gregtech/loaders/c/Loader_Recipes_Handlers.java",
            418, "stick.addListener", List.of("X ", " f"), false);
        var keys = new JsonObject(); keys.add("X", material("lead", "ingot")); keys.add("f", tool("craftingToolFile"));
        rod.add("key", keys); rod.add("result", materialResult("stick", "lead"));
        String processing = "src/main/java/gregtech/loaders/b/Loader_OreProcessing.java";
        var bolt = shaped(processing, 164, "stick2bolt", List.of("s ", " S"), false);
        keys = new JsonObject(); keys.add("s", tool("craftingToolSaw")); keys.add("S", material("lead", "stick"));
        bolt.add("key", keys); var bolts = materialResult("bolt", "lead"); bolts.addProperty("count", 2); bolt.add("result", bolts);
        var screw = shaped(processing, 165, "bolt2screw", List.of("fX", "X "), false);
        keys = new JsonObject(); keys.add("f", tool("craftingToolFile")); keys.add("X", material("lead", "bolt"));
        screw.add("key", keys); screw.add("result", materialResult("screw", "lead"));
        // metalset(Pb,0): retain the existing migrated key and its modern stack64 compatibility.
        var table = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
            136, "MultiTileEntityAdvancedCraftingTable", List.of("PdP", "TWT", "PCP"), false);
        keys = new JsonObject(); keys.add("P", material("lead", "plate")); keys.add("T", material("lead", "screw"));
        keys.add("d", tool("craftingToolScrewdriver")); keys.add("W", item("minecraft:crafting_table"));
        var chests = new JsonArray(); chests.add(item("minecraft:chest").get("ingredient"));
        chests.add(item("minecraft:trapped_chest").get("ingredient")); keys.add("C", binding(chests));
        table.add("key", keys); table.add("result", result("gt6modern:machine/tool_machine/5000181"));
        return CompletableFuture.allOf(save(cache, "lead_stick", rod), save(cache, "lead_bolt", bolt),
            save(cache, "lead_screw", screw), save(cache, "lead_advanced_crafting_table", table));
    }


    private CompletableFuture<?> buzzsawAndLaserWelderRecipes(CachedOutput cache) {
        String machines = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
        var saw = shaped(machines, 1318, "MultiTileEntityBasicMachine", List.of("DGS", "wMS"), false);
        var sawKeys = new JsonObject();
        var diamondDust = new JsonArray();
        for (var member : RuleMaterialProfiles.members("Diamond")) {
            addCatalogMaterial(diamondDust, member.materialId(), "dust");
        }
        var blades = new JsonArray();
        var outputs = new java.util.ArrayList<CompletableFuture<?>>();
        for (var member : RuleMaterialProfiles.members("Steel")) {
            var id = member.materialId();
            if (!addCatalogMaterial(blades, id, "tool_head_buzz_saw") || member.hasProperty("ANTIMATTER")
                || member.hasProperty("COATED") || CatalogRecipeFormResolver.resolve(id, "plate", 1).isEmpty()) continue;
            var name = id.value().path();
            var blade = shaped("src/main/java/gregtech/loaders/b/Loader_OreProcessing.java", 146,
                "toolHeadBuzzSaw", List.of("wPh", "P P", "fPx"), false);
            var bladeKeys = new JsonObject();
            bladeKeys.add("P", material(name, "plate"));
            bladeKeys.add("w", tool("craftingToolWrench"));
            bladeKeys.add("h", tool("craftingToolHardHammer"));
            bladeKeys.add("f", tool("craftingToolFile"));
            bladeKeys.add("x", tool("craftingToolWireCutter"));
            blade.add("key", bladeKeys);
            blade.add("result", materialResult("tool_head_buzz_saw", name));
            outputs.add(save(cache, name + "_buzzsaw_blade", blade));
        }
        sawKeys.add("D", binding(diamondDust));
        sawKeys.add("G", binding(blades));
        sawKeys.add("S", material("bronze", "gear_gt_small"));
        sawKeys.add("w", tool("craftingToolWrench"));
        sawKeys.add("M", material("bronze", "casing_machine_double"));
        saw.add("key", sawKeys);
        saw.add("result", result("gt6modern:machine/basic_processing/20061"));
        outputs.add(save(cache, "bronze_buzzsaw_20061", saw));
        outputs.add(save(cache, "bronze_double_machine_casing",
            handMachineCasing("bronze", "plate_double", "casing_machine_double", 153, "casingMachineDouble")));

        var welder = shaped(machines, 1490, "MultiTileEntityBasicMachine", List.of("TLT", "GPG", "CMC"), false);
        var weldKeys = new JsonObject();
        var lenses = new JsonArray();
        for (String name : YELLOW_LENS_MATERIALS) {
            var id = MaterialId.gt6Modern(name);
            if (!addCatalogMaterial(lenses, id, "lens")
                || CatalogRecipeFormResolver.resolve(id, "plate_gem", 1).isEmpty()) continue;
            var profile = RuleMaterialProfiles.require(id);
            if (profile.hasProperty("ANTIMATTER") || profile.hasProperty("COATED")) continue;
            var lens = shaped("src/main/java/gregtech/loaders/c/Loader_Recipes_Handlers.java", 417,
                "lens", List.of("X ", " f"), false);
            var lensKeys = new JsonObject();
            lensKeys.add("X", material(name, "plate_gem"));
            lensKeys.add("f", tool("craftingToolFile"));
            lens.add("key", lensKeys);
            lens.add("result", materialResult("lens", name));
            outputs.add(save(cache, name + "_yellow_lens", lens));
        }
        weldKeys.add("T", material("steel_galvanized", "screw"));
        weldKeys.add("L", binding(lenses));
        weldKeys.add("G", material("steel_galvanized", "gear_gt_small"));
        // Pinned LoaderItemData:733–734 and LoaderOreDictReRegistrations:634.
        var clay = new JsonArray();
        clay.add(tag("minecraft:terracotta").get("ingredient"));
        clay.add(material("ceramic", "plate").get("ingredient"));
        weldKeys.add("P", binding(clay));
        weldKeys.add("C", tag("gt6modern:circuit1"));
        weldKeys.add("M", material("steel_galvanized", "casing_machine"));
        welder.add("key", weldKeys);
        welder.add("result", result("gt6modern:machine/basic_processing/20331"));
        outputs.add(save(cache, "lv_laser_welder_20331", welder));
        var mvWelder = shaped(machines, 1491, "MultiTileEntityBasicMachine", List.of("TLT", "GPG", "CMC"), false);
        var mvWeldKeys = weldKeys.deepCopy();
        mvWeldKeys.add("T", material("aluminium", "screw"));
        mvWeldKeys.add("G", material("aluminium", "gear_gt_small"));
        mvWeldKeys.add("C", tag("gt6modern:circuit2"));
        mvWeldKeys.add("M", material("aluminium", "casing_machine"));
        mvWelder.add("key", mvWeldKeys);
        mvWelder.add("result", result("gt6modern:machine/basic_processing/20332"));
        outputs.add(save(cache, "mv_laser_welder_20332", mvWelder));
        outputs.add(save(cache, "galvanized_steel_machine_casing",
            handMachineCasing("steel_galvanized", "plate", "casing_machine", 152, "casingMachine")));
        return CompletableFuture.allOf(outputs.toArray(CompletableFuture[]::new));
    }

    private static boolean addCatalogMaterial(JsonArray choices, MaterialId id, String form) {
        if (CatalogRecipeFormResolver.resolve(id, form, 1).isEmpty()) return false;
        choices.add(material(id.value().path(), form).get("ingredient"));
        return true;
    }

    private CompletableFuture<?> stainlessMachineCasingRecipe(CachedOutput cache) {
        return save(cache, "stainless_machine_casing",
            handMachineCasing("stainless_steel", "plate", "casing_machine", 152, "casingMachine"));
    }

    private static JsonObject handMachineCasing(String metal, String plate, String casing, int line, String symbol) {
        var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_OreProcessing.java", line,
            symbol, List.of("YXX", "XwX", "XXY"), false);
        var keys = new JsonObject();
        keys.add("X", material(metal, plate));
        keys.add("Y", material(metal, "stick_long"));
        keys.add("w", tool("craftingToolWrench"));
        recipe.add("key", keys);
        recipe.add("result", materialResult(casing, metal));
        return recipe;
    }

    private CompletableFuture<?> wFamilyCrucibleRecipe(CachedOutput cache) {
        var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 287,
            "MultiTileEntitySmeltery", List.of("PhP", "PwP", "PPP"), false);
        var keys = new JsonObject();
        var plates = new JsonArray();
        for (var member : RuleMaterialProfiles.members("W")) {
            addCatalogMaterial(plates, member.materialId(), "plate");
        }
        if (plates.isEmpty()) throw new IllegalStateException("ANY.W has no registered plate binding");
        keys.add("P", binding(plates));
        keys.add("h", tool("craftingToolHardHammer"));
        keys.add("w", tool("craftingToolWrench"));
        recipe.add("key", keys);
        recipe.add("result", result("gt6modern:machine/tool_machine/1024"));
        return save(cache, "w_family_crucible_1024", recipe);
    }

    private CompletableFuture<?> carbonCrucibleRecipe(CachedOutput cache) {
        var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 263,
            "MultiTileEntitySmeltery", List.of("ChC", "CyC", "CCC"), false);
        var keys = new JsonObject();
        keys.add("C", material("graphene", "plate"));
        keys.add("h", tool("craftingToolHardHammer"));
        keys.add("y", tool("craftingToolChisel"));
        recipe.add("key", keys);
        recipe.add("result", result("gt6modern:machine/tool_machine/1019"));
        return save(cache, "carbon_crucible_1019", recipe);
    }

    private CompletableFuture<?> innerCrucibleRecipes(CachedOutput cache) {
        var quartz = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 262,
            "MultiTileEntitySmeltery", List.of("BhB", "ByB", "BBB"), false);
        var quartzKeys = new JsonObject();
        var gems = new JsonArray();
        for (var member : RuleMaterialProfiles.members("Quartz")) {
            var id = member.materialId();
            if (CatalogRecipeFormResolver.resolve(id, "gem", 1).filter(stack -> !stack.components().isEmpty()).isPresent()) {
                addCatalogMaterial(gems, id, "gem");
            }
        }
        // NetherQuartz is a native item binding, not a synthetic typed gem descriptor.
        if (gems.size() != 14) throw new IllegalStateException("Unexpected physical ANY.Quartz gem representatives");
        gems.add(item("minecraft:quartz").get("ingredient"));
        quartzKeys.add("B", binding(gems));
        quartzKeys.add("h", tool("craftingToolHardHammer"));
        quartzKeys.add("y", tool("craftingToolChisel"));
        quartz.add("key", quartzKeys);
        quartz.add("result", result("gt6modern:machine/tool_machine/1018"));
        var iridium = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 284,
            "MultiTileEntitySmeltery", List.of("PhP", "PwP", "PPP"), false);
        var iridiumKeys = new JsonObject();
        iridiumKeys.add("P", material("iridium", "plate"));
        iridiumKeys.add("h", tool("craftingToolHardHammer"));
        iridiumKeys.add("w", tool("craftingToolWrench"));
        iridium.add("key", iridiumKeys);
        iridium.add("result", result("gt6modern:machine/tool_machine/1039"));
        var tahfc = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 288,
            "MultiTileEntitySmeltery", List.of("PhP", "PwP", "PPP"), false);
        var tahfcKeys = new JsonObject();
        tahfcKeys.add("P", material("tantalum_hafnium_carbide", "plate"));
        tahfcKeys.add("h", tool("craftingToolHardHammer"));
        tahfcKeys.add("w", tool("craftingToolWrench"));
        tahfc.add("key", tahfcKeys);
        tahfc.add("result", result("gt6modern:machine/tool_machine/1043"));
        return CompletableFuture.allOf(save(cache, "quartz_inner_crucible_1018", quartz),
            save(cache, "iridium_inner_crucible_1039", iridium),
            save(cache, "tantalum_hafnium_carbide_inner_crucible_1043", tahfc));
    }

    private CompletableFuture<?> lvNanofabRecipe(CachedOutput cache) {
        var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1563,
            "MultiTileEntityBasicMachine", List.of("KAX", "ZMY", "CSC"), false);
        var keys = new JsonObject();
        keys.add("K", item("gt6modern:standalone_multi_item_technological_11004"));
        keys.add("A", item("gt6modern:standalone_multi_item_technological_11003"));
        keys.add("X", item("gt6modern:standalone_multi_item_technological_11005"));
        keys.add("Z", item("gt6modern:standalone_multi_item_technological_12141"));
        keys.add("M", material("steel_galvanized", "casing_machine"));
        keys.add("Y", item("gt6modern:standalone_multi_item_technological_12121"));
        keys.add("C", tag("gt6modern:circuit6"));
        keys.add("S", item("gt6modern:standalone_multi_item_technological_30504"));
        recipe.add("key", keys);
        recipe.add("result", result("gt6modern:machine/basic_processing/20441"));
        return save(cache, "lv_nanofab_20441", recipe);
    }

    private CompletableFuture<?> upperNanofabRecipes(CachedOutput cache) {
        String[] tiers = {"mv", "hv", "ev", "iv"};
        String[] materials = {"aluminium", "stainless_steel", "chromium", "titanium"};
        var outputs = new CompletableFuture<?>[tiers.length];
        for (int i = 0; i < tiers.length; i++) {
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1564 + i,
                "MultiTileEntityBasicMachine", List.of("KAX", "ZMY", "CSC"), false);
            var keys = new JsonObject();
            keys.add("K", item("gt6modern:standalone_multi_item_technological_11004"));
            keys.add("A", item("gt6modern:standalone_multi_item_technological_11003"));
            keys.add("X", item("gt6modern:standalone_multi_item_technological_11005"));
            keys.add("Z", item("gt6modern:standalone_multi_item_technological_" + (12142 + i)));
            keys.add("M", material(materials[i], "casing_machine"));
            keys.add("Y", item("gt6modern:standalone_multi_item_technological_" + (12122 + i)));
            keys.add("C", tag("gt6modern:circuit6"));
            keys.add("S", item("gt6modern:standalone_multi_item_technological_30504"));
            recipe.add("key", keys);
            int id = 20442 + i;
            recipe.add("result", result("gt6modern:machine/basic_processing/" + id));
            outputs[i] = save(cache, tiers[i] + "_nanofab_" + id, recipe);
        }
        return CompletableFuture.allOf(outputs);
    }

    private CompletableFuture<?> wFamilyMoldRecipe(CachedOutput cache) {
        var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 383,
            "MultiTileEntityMold", List.of("h y", "P P", "PPP"), false);
        var keys = new JsonObject();
        var plates = new JsonArray();
        for (var member : RuleMaterialProfiles.members("W")) {
            addCatalogMaterial(plates, member.materialId(), "plate");
        }
        if (plates.isEmpty()) throw new IllegalStateException("ANY.W has no registered plate binding");
        keys.add("P", binding(plates));
        keys.add("h", tool("craftingToolHardHammer"));
        keys.add("y", tool("craftingToolChisel"));
        recipe.add("key", keys);
        recipe.add("result", result("gt6modern:machine/tool_machine/1074"));
        return save(cache, "w_family_mold_1074", recipe);
    }

    private CompletableFuture<?> stainlessBathRecipe(CachedOutput cache) {
        var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1653,
            "MultiTileEntityBasicMachine", List.of("CwC", "PMP", "PPP"), false);
        var keys = new JsonObject();
        keys.add("C", material("stainless_steel", "casing_small"));
        keys.add("M", material("stainless_steel", "casing_machine"));
        keys.add("P", material("stainless_steel", "plate"));
        keys.add("w", tool("craftingToolWrench"));
        recipe.add("key", keys);
        recipe.add("result", result("gt6modern:machine/basic_processing/22002"));
        return save(cache, "stainless_bath_22002", recipe);
    }

    private CompletableFuture<?> copperCircuitWiringRecipe(CachedOutput cache) {
        var recipe = shaped("src/main/java/gregtech/items/MultiItemTechnological.java", 571,
            "CR.shaped", List.of("WWW", "WxW", "WWW"), false);
        var keys = new JsonObject();
        var copperWires = new JsonArray();
        for (var member : RuleMaterialProfiles.members("Cu")) {
            var material = member.materialId();
            CatalogRecipeFormResolver.resolve(material, "wire_fine", 1).ifPresent(wire ->
                copperWires.add(material(material.value().path(), "wire_fine").get("ingredient")));
        }
        keys.add("W", binding(copperWires));
        keys.add("x", tool("craftingToolWireCutter"));
        recipe.add("key", keys);
        recipe.add("result", result("gt6modern:standalone_multi_item_technological_30001"));
        return save(cache, "copper_circuit_wiring_30001", recipe);
    }

    private CompletableFuture<?> bronzePressRecipe(CachedOutput cache) {
        var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1425,
            "MultiTileEntityBasicMachine", List.of("RS", "PM", "Pw"), false);
        var keys = new JsonObject();
        keys.add("R", material("bronze", "stick"));
        keys.add("S", material("bronze", "spring"));
        keys.add("P", material("bronze", "plate_double"));
        keys.add("M", material("bronze", "casing_machine"));
        keys.add("w", tool("craftingToolWrench"));
        recipe.add("key", keys);
        recipe.add("result", result("gt6modern:machine/basic_processing/20231"));
        var steelPress = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1426,
            "MultiTileEntityBasicMachine", List.of("RS", "PM", "Pw"), false);
        var steelKeys = keys.deepCopy();
        steelKeys.add("R", sourceMaterialFamily("Steel", "stick"));
        steelKeys.add("S", sourceMaterialFamily("Steel", "spring"));
        steelKeys.add("P", sourceMaterialFamily("Steel", "plate_double"));
        steelKeys.add("M", sourceMaterialFamily("Steel", "casing_machine"));
        steelPress.add("key", steelKeys);
        steelPress.add("result", result("gt6modern:machine/basic_processing/20232"));
        return CompletableFuture.allOf(save(cache, "bronze_press_20231", recipe),
            save(cache, "steel_press_20232", steelPress));
    }

    private CompletableFuture<?> lvLaserEngraverRecipe(CachedOutput cache) {
        var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1483,
            "MultiTileEntityBasicMachine", List.of("TdT", "GPG", "CMC"), false);
        var keys = new JsonObject();
        keys.add("T", material("steel_galvanized", "screw"));
        keys.add("d", tool("craftingToolScrewdriver"));
        keys.add("G", material("steel_galvanized", "gear_gt_small"));
        // Same legacy craftingHardenedClay and circuit1 bindings as the LV laser welder.
        var clay = new JsonArray();
        clay.add(tag("minecraft:terracotta").get("ingredient"));
        clay.add(material("ceramic", "plate").get("ingredient"));
        keys.add("P", binding(clay));
        keys.add("C", tag("gt6modern:circuit1"));
        keys.add("M", material("steel_galvanized", "casing_machine"));
        recipe.add("key", keys);
        recipe.add("result", result("gt6modern:machine/basic_processing/20321"));
        return save(cache, "lv_laser_engraver_20321", recipe);
    }

    private CompletableFuture<?> higherTierLaserRecipes(CachedOutput cache) {
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        var tiers = List.of("stainless_steel", "chromium", "titanium");
        var clay = new JsonArray();
        clay.add(tag("minecraft:terracotta").get("ingredient"));
        clay.add(material("ceramic", "plate").get("ingredient"));
        var lenses = new JsonArray();
        for (String name : YELLOW_LENS_MATERIALS) {
            addCatalogMaterial(lenses, MaterialId.gt6Modern(name), "lens");
        }
        for (int i = 0; i < tiers.size(); i++) {
            String tier = tiers.get(i);
            for (boolean engraver : new boolean[]{true, false}) {
                int id = (engraver ? 20323 : 20333) + i;
                int line = (engraver ? 1485 : 1492) + i;
                var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", line,
                    "MultiTileEntityBasicMachine", engraver ? List.of("TdT", "GPG", "CMC") : List.of("TLT", "GPG", "CMC"), false);
                var keys = new JsonObject();
                keys.add("T", material(tier, "screw"));
                keys.add("G", material(tier, "gear_gt_small"));
                keys.add("M", material(tier, "casing_machine"));
                keys.add("P", binding(clay));
                keys.add("C", tag("gt6modern:circuit" + (3 + i)));
                if (engraver) keys.add("d", tool("craftingToolScrewdriver"));
                else keys.add("L", binding(lenses));
                recipe.add("key", keys);
                recipe.add("result", result("gt6modern:machine/basic_processing/" + id));
                saves.add(save(cache, tier + (engraver ? "_laser_engraver_" : "_laser_welder_") + id, recipe));
            }
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> mvLaserEngraverRecipes(CachedOutput cache) {
        var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1484,
            "MultiTileEntityBasicMachine", List.of("TdT", "GPG", "CMC"), false);
        var keys = new JsonObject();
        keys.add("T", material("aluminium", "screw"));
        keys.add("d", tool("craftingToolScrewdriver"));
        keys.add("G", material("aluminium", "gear_gt_small"));
        var clay = new JsonArray();
        clay.add(tag("minecraft:terracotta").get("ingredient"));
        clay.add(material("ceramic", "plate").get("ingredient"));
        keys.add("P", binding(clay));
        keys.add("C", tag("gt6modern:circuit2"));
        keys.add("M", material("aluminium", "casing_machine"));
        recipe.add("key", keys);
        recipe.add("result", result("gt6modern:machine/basic_processing/20322"));
        return CompletableFuture.allOf(save(cache, "mv_laser_engraver_20322", recipe),
            save(cache, "aluminium_machine_casing",
                handMachineCasing("aluminium", "plate", "casing_machine", 152, "casingMachine")));
    }

    private CompletableFuture<?> lvLowHeatExtruderRecipe(CachedOutput cache) {
        var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1406,
            "MultiTileEntityBasicMachine", List.of("GPw", "PMS", "GPD"), false);
        var keys = new JsonObject();
        keys.add("G", sourceMaterialFamily("Steel", "gear_gt"));
        keys.add("P", sourceMaterialFamily("Steel", "plate"));
        keys.add("w", tool("craftingToolWrench"));
        keys.add("M", sourceMaterialFamily("Steel", "casing_machine_double"));
        keys.add("S", sourceMaterialFamily("Steel", "tool_head_buzz_saw"));
        keys.add("D", sourceMaterialFamily("Diamond", "dust"));
        recipe.add("key", keys);
        recipe.add("result", result("gt6modern:machine/basic_processing/20201"));
        return save(cache, "lv_low_heat_extruder_20201", recipe);
    }

    private static JsonObject sourceMaterialFamily(String materialFamily, String form) {
        var choices = new JsonArray();
        for (var member : RuleMaterialProfiles.members(materialFamily)) {
            addCatalogMaterial(choices, member.materialId(), form);
        }
        if (choices.isEmpty()) throw new IllegalStateException(materialFamily + " has no registered " + form);
        return binding(choices);
    }

    private CompletableFuture<?> mvExtruderRecipes(CachedOutput cache) {
        var blade = shaped("src/main/java/gregtech/loaders/b/Loader_OreProcessing.java", 146,
            "toolHeadBuzzSaw", List.of("wPh", "P P", "fPx"), false);
        var bladeKeys = new JsonObject();
        bladeKeys.add("P", material("tungsten_carbide", "plate"));
        bladeKeys.add("w", tool("craftingToolWrench"));
        bladeKeys.add("h", tool("craftingToolHardHammer"));
        bladeKeys.add("f", tool("craftingToolFile"));
        bladeKeys.add("x", tool("craftingToolWireCutter"));
        blade.add("key", bladeKeys);
        blade.add("result", materialResult("tool_head_buzz_saw", "tungsten_carbide"));

        var extruder = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1407,
            "MultiTileEntityBasicMachine", List.of("GPw", "PMS", "GPD"), false);
        var keys = new JsonObject();
        keys.add("G", material("invar", "gear_gt"));
        keys.add("P", material("tungsten_carbide", "plate_double"));
        keys.add("w", tool("craftingToolWrench"));
        keys.add("M", material("invar", "casing_machine_double"));
        keys.add("S", material("tungsten_carbide", "tool_head_buzz_saw"));
        var dusts = new JsonArray();
        for (var member : RuleMaterialProfiles.members("Diamond")) {
            addCatalogMaterial(dusts, member.materialId(), "dust");
        }
        if (dusts.isEmpty()) throw new IllegalStateException("ANY.Diamond has no registered dust binding");
        keys.add("D", binding(dusts));
        extruder.add("key", keys);
        extruder.add("result", result("gt6modern:machine/basic_processing/20202"));
        return CompletableFuture.allOf(save(cache, "tungsten_carbide_buzzsaw_blade", blade),
            save(cache, "mv_extruder_20202", extruder));
    }

    private CompletableFuture<?> bronzeLatheAndSifterRecipes(CachedOutput cache) {
        var path = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
        var symbol = "MultiTileEntityBasicMachine";
        var lathe = shaped(path, 1306, symbol, List.of("TDS", "dMG"), false);
        var keys = new JsonObject();
        keys.add("T", material("bronze", "screw"));
        keys.add("D", sourceMaterialFamily("Diamond", "plate_gem_tiny"));
        keys.add("S", material("bronze", "gear_gt_small"));
        keys.add("d", tool("craftingToolScrewdriver"));
        keys.add("M", material("bronze", "casing_machine_double"));
        keys.add("G", material("bronze", "gear_gt"));
        lathe.add("key", keys);
        lathe.add("result", result("gt6modern:machine/basic_processing/20041"));

        var sifter = shaped(path, 1312, symbol, List.of("WxW", "RMR", "SwS"), false);
        keys = new JsonObject();
        keys.add("W", material("bronze", "wire_fine"));
        keys.add("x", tool("craftingToolWireCutter"));
        keys.add("R", material("bronze", "stick"));
        keys.add("M", material("bronze", "casing_machine_double"));
        keys.add("S", material("bronze", "spring"));
        keys.add("w", tool("craftingToolWrench"));
        sifter.add("key", keys);
        sifter.add("result", result("gt6modern:machine/basic_processing/20051"));
        return CompletableFuture.allOf(save(cache, "bronze_lathe_20041", lathe), save(cache, "bronze_sifter_20051", sifter));
    }

    private CompletableFuture<?> sluiceAndCentrifugeRecipes(CachedOutput cache, boolean steel) {
        var path = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
        var symbol = "MultiTileEntityBasicMachine";
        var sluice = shaped(path, steel ? 1465 : 1464, symbol, List.of("PPP", "RGR", "GMG"), false);
        var keys = new JsonObject();
        keys.add("P", formingMaterial(steel, "plate_double"));
        keys.add("R", formingMaterial(steel, "rotor"));
        keys.add("G", formingMaterial(steel, "gear_gt"));
        keys.add("M", formingMaterial(steel, "casing_machine_double"));
        sluice.add("key", keys);
        sluice.add("result", result("gt6modern:machine/basic_processing/" + (steel ? 20292 : 20291)));

        var centrifuge = shaped(path, steel ? 1331 : 1330, symbol, List.of("Gw", "SM", "Gh"), false);
        keys = new JsonObject();
        keys.add("G", formingMaterial(steel, "gear_gt"));
        keys.add("w", tool("craftingToolWrench"));
        keys.add("S", formingMaterial(steel, "stick_long"));
        keys.add("M", formingMaterial(steel, "casing_machine_double"));
        keys.add("h", tool("craftingToolHardHammer"));
        centrifuge.add("key", keys);
        centrifuge.add("result", result("gt6modern:machine/basic_processing/" + (steel ? 20082 : 20081)));

        return CompletableFuture.allOf(save(cache, steel ? "steel_sluice_20292" : "bronze_sluice_20291", sluice),
            save(cache, steel ? "steel_centrifuge_20082" : "bronze_centrifuge_20081", centrifuge));
    }

    private CompletableFuture<?> bronzeShredderRecipe(CachedOutput cache) {
        var shredder = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1294,
            "MultiTileEntityBasicMachine", List.of("GDG", "hMw"), false);
        var keys = new JsonObject();
        keys.add("G", material("bronze", "gear_gt"));
        keys.add("D", sourceMaterialFamily("Diamond", "plate_gem"));
        keys.add("h", tool("craftingToolHardHammer"));
        keys.add("M", material("bronze", "casing_machine_double"));
        keys.add("w", tool("craftingToolWrench"));
        shredder.add("key", keys);
        shredder.add("result", result("gt6modern:machine/basic_processing/20011"));
        return save(cache, "bronze_shredder_20011", shredder);
    }

    private CompletableFuture<?> steelOreWoodRecipes(CachedOutput cache) {
        var diamondGems = sourceMaterialFamily("Diamond", "gem").getAsJsonArray("ingredient");
        diamondGems.add(item("minecraft:diamond").get("ingredient"));
        return CompletableFuture.allOf(
            steelOreWoodRecipe(cache, "shredder", 20012, 1295, List.of("GDG", "hMw"),
                List.of("G:gear_gt", "M:casing_machine_double"), "D", sourceMaterialFamily("Diamond", "plate_gem")),
            steelOreWoodRecipe(cache, "crusher", 20022, 1301, List.of("DMD", "hSw"),
                List.of("M:casing_machine_double", "S:spring"), "D", binding(diamondGems)),
            steelOreWoodRecipe(cache, "lathe", 20042, 1307, List.of("TDS", "dMG"),
                List.of("T:screw", "S:gear_gt_small", "M:casing_machine_double", "G:gear_gt"),
                "D", sourceMaterialFamily("Diamond", "plate_gem_tiny")),
            steelOreWoodRecipe(cache, "sifter", 20052, 1313, List.of("WxW", "RMR", "SwS"),
                List.of("W:wire_fine", "R:stick", "M:casing_machine_double", "S:spring"), null, null),
            steelOreWoodRecipe(cache, "buzzsaw", 20062, 1319, List.of("DGS", "wMS"),
                List.of("S:gear_gt_small", "M:casing_machine_double", "G:tool_head_buzz_saw"),
                "D", sourceMaterialFamily("Diamond", "dust")));
    }

    private CompletableFuture<?> steelOreWoodRecipe(CachedOutput cache, String name, int id, int line,
            List<String> pattern, List<String> parts, String diamondKey, JsonObject diamond) {
        return coreTierRecipe(cache,"steel",name,id,line,pattern,parts,diamondKey,diamond);
    }

    private CompletableFuture<?> fixedCoreTierRecipes(CachedOutput cache,String tier,int offset) {
        var diamondGems=sourceMaterialFamily("Diamond","gem").getAsJsonArray("ingredient");
        diamondGems.add(item("minecraft:diamond").get("ingredient"));
        return CompletableFuture.allOf(
            coreTierRecipe(cache,tier,"shredder",20013+offset,1296+offset,List.of("GDG","hMw"),
                List.of("G:gear_gt","M:casing_machine_double"),"D",sourceMaterialFamily("Diamond","plate_gem")),
            coreTierRecipe(cache,tier,"crusher",20023+offset,1302+offset,List.of("DMD","hSw"),
                List.of("M:casing_machine_double","S:spring"),"D",binding(diamondGems)),
            coreTierRecipe(cache,tier,"lathe",20043+offset,1308+offset,List.of("TDS","dMG"),
                List.of("T:screw","S:gear_gt_small","M:casing_machine_double","G:gear_gt"),"D",sourceMaterialFamily("Diamond","plate_gem_tiny")),
            coreTierRecipe(cache,tier,"sifter",20053+offset,1314+offset,List.of("WxW","RMR","SwS"),
                List.of("W:wire_fine","R:stick","M:casing_machine_double","S:spring"),null,null),
            coreTierRecipe(cache,tier,"buzzsaw",20063+offset,1320+offset,List.of("DGS","wMS"),
                List.of("S:gear_gt_small","M:casing_machine_double","G:tool_head_buzz_saw"),"D",sourceMaterialFamily("Diamond","dust")),
            coreTierRecipe(cache,tier,"compressor",20103+offset,1345+offset,List.of("PPR","wMS"),
                List.of("P:plate_quintuple","R:stick","M:casing_machine_double","S:spring"),null,null),
            coreTierRecipe(cache,tier,"rolling_mill",20113+offset,1351+offset,List.of("Gh","M ","Gw"),
                List.of("G:gear_gt","M:casing_machine_double"),null,null),
            coreTierRecipe(cache,tier,"roll_bender",20123+offset,1357+offset,List.of("wS ","GMG"," Sh"),
                List.of("G:gear_gt","S:gear_gt_small","M:casing_machine_double"),null,null),
            coreTierRecipe(cache,tier,"roll_former",20133+offset,1363+offset,List.of("wG ","GMG"," Gh"),
                List.of("G:gear_gt","M:casing_machine_double"),null,null),
            coreTierRecipe(cache,tier,"cluster_mill",20143+offset,1369+offset,List.of("SSS","wGh","SMS"),
                List.of("G:gear_gt","S:gear_gt_small","M:casing_machine_quadruple"),null,null),
            coreTierRecipe(cache,tier,"wiremill",20153+offset,1375+offset,List.of("SGS","wMh"),
                List.of("G:gear_gt","S:gear_gt_small","M:casing_machine"),null,null));
    }

    private CompletableFuture<?> squeezerRecipes(CachedOutput cache) {
        var tiers = List.of("bronze", "steel", "titanium", "tungstensteel");
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < tiers.size(); i++) {
            saves.add(coreTierRecipe(cache, tiers.get(i), "squeezer", 20071+i, 1324+i,
                List.of("RS","PM","Pw"), List.of("R:stick","S:spring","P:plate_triple","M:casing_machine_double"), null, null));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> smelterRecipes(CachedOutput cache) {
        var tiers = List.of("steel", "invar", "titanium", "tungsten_carbide");
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < tiers.size(); i++) {
            String tier = tiers.get(i);
            int id = 20241 + i;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1431 + i,
                "MultiTileEntityBasicMachine", List.of("wUh", "PMP", "BCB"), false);
            var keys = new JsonObject();
            keys.add("w", tool("craftingToolWrench"));
            keys.add("U", item("gt6modern:machine/tool_machine/" + List.of(1024, 1019, 1019, 1043).get(i)));
            keys.add("h", tool("craftingToolHardHammer"));
            keys.add("P", item(CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(tier),
                "pipe_medium", 1).orElseThrow().itemId().toString()));
            keys.add("M", i == 0 ? sourceMaterialFamily("Steel", "casing_machine")
                : material(tier, "casing_machine"));
            keys.add("B", item("minecraft:bricks"));
            keys.add("C", sourceMaterialFamily("Cu", "plate_double"));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/basic_processing/" + id));
            saves.add(save(cache, tier + "_smelter_" + id, recipe));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> crystallisationCrucibleRecipes(CachedOutput cache) {
        var tiers = List.of("steel", "invar", "titanium", "tungsten_carbide");
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < tiers.size(); i++) {
            String tier = tiers.get(i);
            int id = 20251 + i;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1437 + i,
                "MultiTileEntityBasicMachine", List.of("wUh", "PMP", "BCB"), false);
            var keys = new JsonObject();
            keys.add("w", tool("craftingToolWrench"));
            keys.add("U", item("gt6modern:machine/tool_machine/" + (i == 0 ? 1018 : 1039)));
            keys.add("h", tool("craftingToolHardHammer"));
            keys.add("P", item(CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(tier),
                "pipe_medium", 1).orElseThrow().itemId().toString()));
            keys.add("M", i == 0 ? sourceMaterialFamily("Steel", "casing_machine_double")
                : material(tier, "casing_machine_double"));
            keys.add("B", item("minecraft:bricks"));
            keys.add("C", sourceMaterialFamily("Cu", "plate_double"));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/basic_processing/" + id));
            saves.add(save(cache, tier + "_crystallisation_crucible_" + id, recipe));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> roastingOvenRecipes(CachedOutput cache) {
        var tiers = List.of("steel", "invar", "titanium", "tungsten_carbide");
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < tiers.size(); i++) {
            String tier = tiers.get(i);
            int id = 20171 + i;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1386 + i,
                "MultiTileEntityBasicMachine", List.of("wPh", "PMP", "BCB"), false);
            var keys = new JsonObject();
            keys.add("w", tool("craftingToolWrench"));
            keys.add("P", item(CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(tier),
                "pipe_medium", 1).orElseThrow().itemId().toString()));
            keys.add("h", tool("craftingToolHardHammer"));
            keys.add("M", i == 0 ? sourceMaterialFamily("Steel", "casing_machine") : material(tier, "casing_machine"));
            keys.add("B", item("minecraft:bricks"));
            keys.add("C", sourceMaterialFamily("Cu", "plate_double"));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/basic_processing/" + id));
            saves.add(save(cache, tier + "_roasting_oven_" + id, recipe));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> dryerRecipes(CachedOutput cache) {
        var tiers = List.of("steel", "invar", "titanium", "tungsten_carbide");
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < tiers.size(); i++) {
            String tier = tiers.get(i);
            int id = 20311+i;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1477+i,
                "MultiTileEntityBasicMachine", List.of("wPh", "BMB", "BCB"), false);
            var keys = new JsonObject();
            keys.add("w", tool("craftingToolWrench"));
            keys.add("P", item(CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(tier),
                "pipe_medium", 1).orElseThrow().itemId().toString()));
            keys.add("h", tool("craftingToolHardHammer"));
            keys.add("B", item("minecraft:bricks"));
            keys.add("M", i == 0 ? sourceMaterialFamily("Steel", "casing_machine") : material(tier, "casing_machine"));
            keys.add("C", sourceMaterialFamily("Cu", "plate_double"));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/basic_processing/" + id));
            saves.add(save(cache, tier + "_dryer_" + id, recipe));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> mechanicalMixerRecipes(CachedOutput cache) {
        var tiers = List.of("bronze", "steel", "titanium", "tungstensteel");
        var plates = List.of("plate", "plate_double", "plate_triple", "plate_quadruple");
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < tiers.size(); i++) {
            String tier = tiers.get(i);
            int id = 20181+i;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1392+i,
                "MultiTileEntityBasicMachine", List.of("PMP", "PRP", "hSw"), false);
            var keys = new JsonObject();
            keys.add("P", material("stainless_steel", plates.get(i)));
            keys.add("M", i == 1 ? sourceMaterialFamily("Steel", "casing_machine") : material(tier, "casing_machine"));
            keys.add("R", material("stainless_steel", "rotor"));
            keys.add("h", tool("craftingToolHardHammer"));
            keys.add("S", i == 1 ? sourceMaterialFamily("Steel", "stick") : material(tier, "stick"));
            keys.add("w", tool("craftingToolWrench"));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/basic_processing/" + id));
            saves.add(save(cache, tier + "_mixer_" + id, recipe));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> burnerMixerRecipes(CachedOutput cache) {
        var tiers = List.of("bronze", "steel", "titanium", "tungstensteel");
        var plates = List.of("plate", "plate_double", "plate_triple", "plate_quadruple");
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < tiers.size(); i++) {
            String tier = tiers.get(i);
            int id = 20521+i;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1595+i,
                "MultiTileEntityBasicMachine", List.of("PMP", "PRP", "hSw"), false);
            var keys = new JsonObject();
            keys.add("P", material("invar", plates.get(i)));
            keys.add("M", i == 1 ? sourceMaterialFamily("Steel", "casing_machine") : material(tier, "casing_machine"));
            keys.add("R", material("invar", "rotor"));
            keys.add("h", tool("craftingToolHardHammer"));
            keys.add("S", i == 1 ? sourceMaterialFamily("Steel", "stick") : material(tier, "stick"));
            keys.add("w", tool("craftingToolWrench"));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/basic_processing/" + id));
            saves.add(save(cache, tier + "_burner_mixer_" + id, recipe));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> electricMixerRecipes(CachedOutput cache) {
        var tiers = List.of("steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium");
        var plates = List.of("plate", "plate_double", "plate_triple", "plate_quadruple", "plate_quadruple");
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < tiers.size(); i++) {
            String tier = tiers.get(i);
            int id = 20351 + i;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1504 + i,
                "MultiTileEntityBasicMachine", List.of("PMP", "PRP", "hSw"), false);
            var keys = new JsonObject();
            keys.add("P", material("stainless_steel", plates.get(i)));
            keys.add("M", material(tier, "casing_machine"));
            keys.add("R", material("stainless_steel", "rotor"));
            keys.add("h", tool("craftingToolHardHammer"));
            keys.add("S", item("gt6modern:standalone_multi_item_technological_" + (12001 + i)));
            keys.add("w", tool("craftingToolWrench"));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/basic_processing/" + id));
            saves.add(save(cache, tier + "_electric_mixer_" + id, recipe));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> fixedFinishingWashRecipes(CachedOutput cache,String tier,int offset,String pipeForm) {
        var washer = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1617+offset,
            "MultiTileEntityBasicMachine", List.of("RPG", "wMG"), false);
        var keys = new JsonObject();
        keys.add("R", material("stainless_steel", "rotor"));
        keys.add("P", item(CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("stainless_steel"),
            pipeForm, 1).orElseThrow().itemId().toString()));
        keys.add("G", material(tier, "gear_gt_small"));
        keys.add("w", tool("craftingToolWrench"));
        keys.add("M", material(tier, "casing_machine"));
        washer.add("key", keys);
        washer.add("result", result("gt6modern:machine/basic_processing/" + (20553+offset)));
        return CompletableFuture.allOf(
            coreTierRecipe(cache,tier,"centrifuge",20083+offset,1332+offset,List.of("Gw","SM","Gh"),
                List.of("M:casing_machine_double","G:gear_gt","S:stick_long"),null,null),
            coreTierRecipe(cache,tier,"sluice",20293+offset,1466+offset,List.of("PPP","RGR","GMG"),
                List.of("M:casing_machine_double","R:rotor","G:gear_gt","P:plate_double"),null,null),
            coreTierRecipe(cache,tier,"sanding_machine",20513+offset,1591+offset,List.of("SGS","XXX","wMh"),
                List.of("M:casing_machine_double","S:gear_gt_small","G:gear_gt"),"X",tag("c:sandstone/blocks")),
            save(cache, tier + "_pressure_washer_" + (20553+offset), washer));
    }

    private CompletableFuture<?> mechanicalLoomRecipes(CachedOutput cache) {
        var tiers=List.of("bronze","steel","titanium","tungstensteel");
        var saves=new java.util.ArrayList<CompletableFuture<?>>();
        for(int i=0;i<tiers.size();i++){
            saves.add(coreTierRecipe(cache,tiers.get(i),"loom",20211+i,1412+i,List.of("ShS","GMG","SwS"),
                List.of("S:stick_long","G:gear_gt","M:casing_machine"),null,null));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> autocrafterRecipes(CachedOutput cache) {
        var tiers = List.of("steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium");
        int[] cables = {28066, 28366, 28716, 29016, 29266};
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < tiers.size(); i++) {
            String tier = tiers.get(i);
            int id = 20341 + i;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                1497 + i, "MultiTileEntityBasicMachineElectric", List.of("WRW", "RwR", "CMC"), false);
            var keys = new JsonObject();
            if (i == 1) {
                var choices = new JsonArray();
                choices.add(item("gt6modern:transport/electric_cable/28366").get("ingredient"));
                choices.add(item("gt6modern:transport/electric_cable/28416").get("ingredient"));
                keys.add("W", binding(choices));
            } else {
                keys.add("W", item("gt6modern:transport/electric_cable/" + cables[i]));
            }
            keys.add("R", item("gt6modern:standalone_multi_item_technological_" + (12081 + i)));
            keys.add("w", tool("craftingToolWrench"));
            keys.add("C", tag("gt6modern:circuit" + (i + 1)));
            keys.add("M", material(tier, "casing_machine_double"));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/basic_processing/" + id));
            saves.add(save(cache, tier + "_autocrafter_" + id, recipe));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> electricLoomRecipes(CachedOutput cache) {
        var tiers=List.of("steel_galvanized","aluminium","stainless_steel","chromium","titanium");
        var saves=new java.util.ArrayList<CompletableFuture<?>>();
        for(int i=0;i<tiers.size();i++){
            var tier=tiers.get(i);
            int id=20361+i;
            var recipe=shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                1511+i,"MultiTileEntityBasicMachine",List.of("ShS","GMG","SwS"),false);
            var keys=new JsonObject();
            keys.add("S",material(tier,"stick_long"));
            keys.add("M",material(tier,"casing_machine"));
            keys.add("G",item("gt6modern:standalone_multi_item_technological_"+(12001+i)));
            keys.add("h",tool("craftingToolHardHammer"));
            keys.add("w",tool("craftingToolWrench"));
            recipe.add("key",keys);
            recipe.add("result",result("gt6modern:machine/basic_processing/"+id));
            saves.add(save(cache,tier+"_electric_loom_"+id,recipe));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> electricSifterRecipes(CachedOutput cache) {
        var tiers=List.of("steel_galvanized","aluminium","stainless_steel","chromium","titanium");
        var saves=new java.util.ArrayList<CompletableFuture<?>>();
        for(int i=0;i<tiers.size();i++){
            var tier=tiers.get(i);
            int id=20371+i;
            var recipe=shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                1518+i,"MultiTileEntityBasicMachine",List.of("WxW","RMR","SwS"),false);
            var keys=new JsonObject();
            keys.add("W",material(tier,"wire_fine"));
            keys.add("x",tool("craftingToolWireCutter"));
            keys.add("R",material(tier,"stick"));
            keys.add("M",material(tier,"casing_machine_double"));
            keys.add("S",item("gt6modern:standalone_multi_item_technological_"+(12061+i)));
            keys.add("w",tool("craftingToolWrench"));
            recipe.add("key",keys);
            recipe.add("result",result("gt6modern:machine/basic_processing/"+id));
            saves.add(save(cache,tier+"_electric_sifter_"+id,recipe));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> boxUnboxinatorRecipes(CachedOutput cache) {
        var tiers = List.of("steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium");
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (boolean box : new boolean[] {true, false}) {
            for (int i = 0; i < tiers.size(); i++) {
                String tier = tiers.get(i);
                int id = (box ? 20581 : 20591) + i;
                var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                    (box ? 1635 : 1642) + i, "MultiTileEntityBasicMachineElectric",
                    box ? List.of("wP", "CY", "CM") : List.of("Pw", "YC", "MC"), false);
                var keys = new JsonObject();
                keys.add("w", tool("craftingToolWrench"));
                keys.add("P", item("gt6modern:standalone_multi_item_technological_" + (12061 + i)));
                keys.add("Y", item("gt6modern:standalone_multi_item_technological_" + (12041 + i)));
                keys.add("C", tag("gt6modern:circuit" + (i + 1)));
                keys.add("M", material(tier, "casing_machine"));
                recipe.add("key", keys);
                recipe.add("result", result("gt6modern:machine/basic_processing/" + id));
                saves.add(save(cache, tier + (box ? "_boxinator_" : "_unboxinator_") + id, recipe));
            }
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> electricSlicerRecipes(CachedOutput cache) {
        var tiers = List.of("steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium");
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < tiers.size(); i++) {
            String tier = tiers.get(i);
            int id = 20381 + i;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1525 + i,
                "MultiTileEntityBasicMachine", List.of("PRw", "YMC"), false);
            var keys = new JsonObject();
            keys.add("P", item("gt6modern:standalone_multi_item_technological_" + (12061 + i)));
            keys.add("R", material(tier, "stick"));
            keys.add("w", tool("craftingToolWrench"));
            keys.add("Y", item("gt6modern:standalone_multi_item_technological_" + (12041 + i)));
            keys.add("M", material(tier, "casing_machine"));
            keys.add("C", tag("gt6modern:circuit" + (i + 1)));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/basic_processing/" + id));
            saves.add(save(cache, tier + "_electric_slicer_" + id, recipe));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> laminatorRecipes(CachedOutput cache) {
        var tiers=List.of("steel","invar","titanium","tungsten_carbide");
        var saves=new java.util.ArrayList<CompletableFuture<?>>();
        for(int i=0;i<tiers.size();i++){
            saves.add(coreTierRecipe(cache,tiers.get(i),"laminator",20391+i,1532+i,List.of("SwS","GMG","SCS"),
                List.of("S:stick","G:gear_gt_small","M:casing_machine"),"C",sourceMaterialFamily("Cu","plate_double")));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> magneticMachineRecipes(CachedOutput cache) {
        var tiers=List.of("steel_galvanized","aluminium","stainless_steel","chromium","titanium");
        var saves=new java.util.ArrayList<CompletableFuture<?>>();
        for(int i=0;i<tiers.size();i++){
            var parts=List.of("T:screw","P:plate","M:casing_machine");
            saves.add(coreTierRecipe(cache,tiers.get(i),"polarizer",20221+i,1418+i,List.of("TwT","PMP","TdT"),parts,null,null));
            saves.add(coreTierRecipe(cache,tiers.get(i),"magnetic_separator",20301+i,1470+i,List.of("TwT","TdT","PMP"),parts,null,null));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> coreTierRecipe(CachedOutput cache,String tier,String name,int id,int line,
            List<String> pattern,List<String> parts,String diamondKey,JsonObject diamond) {
        var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
            line, "MultiTileEntityBasicMachine", pattern, false);
        var keys = new JsonObject();
        for (String part : parts) {
            var pair = part.split(":");
            keys.add(pair[0], pair[1].equals("tool_head_buzz_saw")
                ? material("cobalt_brass", pair[1])
                : tier.equals("steel") ? sourceMaterialFamily("Steel", pair[1]) : material(tier,pair[1]));
        }
        if (diamondKey != null) keys.add(diamondKey, diamond);
        var symbols = String.join("", pattern);
        if (symbols.contains("w")) keys.add("w", tool("craftingToolWrench"));
        if (symbols.contains("h")) keys.add("h", tool("craftingToolHardHammer"));
        if (symbols.contains("d")) keys.add("d", tool("craftingToolScrewdriver"));
        if (symbols.contains("x")) keys.add("x", tool("craftingToolWireCutter"));
        recipe.add("key", keys);
        recipe.add("result", result("gt6modern:machine/basic_processing/" + id));
        return save(cache, tier + "_" + name + "_" + id, recipe);
    }

    private static JsonObject formingMaterial(boolean steel, String form) {
        return steel ? sourceMaterialFamily("Steel", form) : material("bronze", form);
    }

    private CompletableFuture<?> steelFormingRecipes(CachedOutput cache) {
        return CompletableFuture.allOf(formingCompressorRecipe(cache, true), formingRollingMillRecipe(cache, true),
            formingRollingVariants(cache, true), formingWiremillRecipe(cache, true));
    }

    private CompletableFuture<?> formingCompressorRecipe(CachedOutput cache, boolean steel) {
        int id = steel ? 20102 : 20101;
        var compressor = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", steel ? 1344 : 1343,
            "MultiTileEntityBasicMachine", List.of("PPR", "wMS"), false);
        var keys = new JsonObject();
        keys.add("P", formingMaterial(steel, "plate_quintuple"));
        keys.add("R", formingMaterial(steel, "stick"));
        keys.add("w", tool("craftingToolWrench"));
        keys.add("M", formingMaterial(steel, "casing_machine_double"));
        keys.add("S", formingMaterial(steel, "spring"));
        compressor.add("key", keys);
        compressor.add("result", result("gt6modern:machine/basic_processing/" + id));
        return save(cache, (steel ? "steel" : "bronze") + "_compressor_" + id, compressor);
    }

    private CompletableFuture<?> sandingAndPressureWashingRecipes(CachedOutput cache, boolean steel) {
        var source = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
        var sander = shaped(source, steel ? 1590 : 1589, "MultiTileEntityBasicMachine", List.of("SGS", "XXX", "wMh"), false);
        var sanderKeys = new JsonObject();
        sanderKeys.add("S", formingMaterial(steel, "gear_gt_small"));
        sanderKeys.add("G", formingMaterial(steel, "gear_gt"));
        sanderKeys.add("X", tag("c:sandstone/blocks"));
        sanderKeys.add("w", tool("craftingToolWrench"));
        sanderKeys.add("M", formingMaterial(steel, "casing_machine_double"));
        sanderKeys.add("h", tool("craftingToolHardHammer"));
        sander.add("key", sanderKeys);
        sander.add("result", result("gt6modern:machine/basic_processing/" + (steel ? 20512 : 20511)));

        var washer = shaped(source, steel ? 1616 : 1615, "MultiTileEntityBasicMachine", List.of("RPG", "wMG"), false);
        var washerKeys = new JsonObject();
        washerKeys.add("R", material("stainless_steel", "rotor"));
        washerKeys.add("P", item(CatalogRecipeFormResolver.resolve(
            MaterialId.gt6Modern("stainless_steel"), steel ? "pipe_medium" : "pipe_small", 1).orElseThrow().itemId().toString()));
        washerKeys.add("G", formingMaterial(steel, "gear_gt_small"));
        washerKeys.add("w", tool("craftingToolWrench"));
        washerKeys.add("M", formingMaterial(steel, "casing_machine"));
        washer.add("key", washerKeys);
        washer.add("result", result("gt6modern:machine/basic_processing/" + (steel ? 20552 : 20551)));

        return CompletableFuture.allOf(save(cache, steel ? "steel_sanding_machine_20512" : "bronze_sanding_machine_20511", sander),
            save(cache, steel ? "steel_pressure_washer_20552" : "bronze_pressure_washer_20551", washer));
    }

    private CompletableFuture<?> formingRollingVariants(CachedOutput cache, boolean steel) {
        int offset = steel ? 1 : 0;
        String prefix = steel ? "steel" : "bronze";
        return CompletableFuture.allOf(
            formingRollingVariant(cache, prefix + "_roll_bender_" + (20121 + offset), 20121 + offset, 1355 + offset,
                List.of("wS ", "GMG", " Sh"), true, "casing_machine_double", steel),
            formingRollingVariant(cache, prefix + "_roll_former_" + (20131 + offset), 20131 + offset, 1361 + offset,
                List.of("wG ", "GMG", " Gh"), false, "casing_machine_double", steel),
            formingRollingVariant(cache, prefix + "_cluster_mill_" + (20141 + offset), 20141 + offset, 1367 + offset,
                List.of("SSS", "wGh", "SMS"), true, "casing_machine_quadruple", steel));
    }

    private CompletableFuture<?> formingRollingVariant(CachedOutput cache, String path, int id, int legacyLine,
            List<String> pattern, boolean smallGears, String casing, boolean steel) {
        var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", legacyLine,
            "MultiTileEntityBasicMachine", pattern, false);
        var keys = new JsonObject();
        keys.add("G", formingMaterial(steel, "gear_gt"));
        if (smallGears) keys.add("S", formingMaterial(steel, "gear_gt_small"));
        keys.add("M", formingMaterial(steel, casing));
        keys.add("w", tool("craftingToolWrench"));
        keys.add("h", tool("craftingToolHardHammer"));
        recipe.add("key", keys);
        recipe.add("result", result("gt6modern:machine/basic_processing/" + id));
        return save(cache, path, recipe);
    }

    private CompletableFuture<?> lvSteelOvenRecipe(CachedOutput cache) {
        var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1288,
            "MultiTileEntityBasicMachine", List.of("wMh", "BCB"), false);
        var keys = new JsonObject();
        keys.add("w", tool("craftingToolWrench"));
        keys.add("M", sourceMaterialFamily("Steel", "casing_machine"));
        keys.add("h", tool("craftingToolHardHammer"));
        keys.add("B", item("minecraft:bricks"));
        keys.add("C", sourceMaterialFamily("Cu", "plate_double"));
        recipe.add("key", keys);
        recipe.add("result", result("gt6modern:machine/basic_processing/20001"));
        return save(cache, "lv_steel_oven_20001", recipe);
    }

    private CompletableFuture<?> higherTierOvenRecipes(CachedOutput cache) {
        var tiers = List.of("invar", "titanium", "tungsten_carbide");
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < tiers.size(); i++) {
            String tier = tiers.get(i);
            int id = 20002+i;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1289+i,
                "MultiTileEntityBasicMachine", List.of("wMh", "BCB"), false);
            var keys = new JsonObject();
            keys.add("w", tool("craftingToolWrench"));
            keys.add("M", material(tier, "casing_machine"));
            keys.add("h", tool("craftingToolHardHammer"));
            keys.add("B", item("minecraft:bricks"));
            keys.add("C", sourceMaterialFamily("Cu", "plate_double"));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/basic_processing/" + id));
            saves.add(save(cache, tier + "_oven_" + id, recipe));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> higherTierPressRecipes(CachedOutput cache) {
        return CompletableFuture.allOf(
            coreTierRecipe(cache,"titanium","press",20233,1427,List.of("RS","PM","Pw"),
                List.of("R:stick","S:spring","P:plate_double","M:casing_machine"),null,null),
            coreTierRecipe(cache,"tungstensteel","press",20234,1428,List.of("RS","PM","Pw"),
                List.of("R:stick","S:spring","P:plate_double","M:casing_machine"),null,null));
    }

    private CompletableFuture<?> higherTierExtruderRecipes(CachedOutput cache) {
        var tiers = List.of("titanium", "tungsten_carbide");
        var plates = List.of("plate_triple", "plate_quadruple");
        var saves = new java.util.ArrayList<CompletableFuture<?>>();
        for (int i = 0; i < tiers.size(); i++) {
            String tier = tiers.get(i);
            int id = 20203+i;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1408+i,
                "MultiTileEntityBasicMachine", List.of("GPw", "PMS", "GPD"), false);
            var keys = new JsonObject();
            keys.add("G", material(tier, "gear_gt"));
            keys.add("P", material("tungsten_carbide", plates.get(i)));
            keys.add("w", tool("craftingToolWrench"));
            keys.add("M", material(tier, "casing_machine_double"));
            keys.add("S", material("tungsten_carbide", "tool_head_buzz_saw"));
            keys.add("D", sourceMaterialFamily("Diamond", "dust"));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/basic_processing/" + id));
            saves.add(save(cache, tier + "_extruder_" + id, recipe));
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> bronzeCrusherRecipe(CachedOutput cache) {
        var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1300,
            "MultiTileEntityBasicMachine", List.of("DMD", "hSw"), false);
        var keys = new JsonObject();
        var gems = sourceMaterialFamily("Diamond", "gem").getAsJsonArray("ingredient");
        // The legacy gemDiamond entry includes the vanilla diamond item.
        gems.add(item("minecraft:diamond").get("ingredient"));
        keys.add("D", binding(gems));
        keys.add("M", material("bronze", "casing_machine_double"));
        keys.add("h", tool("craftingToolHardHammer"));
        keys.add("S", material("bronze", "spring"));
        keys.add("w", tool("craftingToolWrench"));
        recipe.add("key", keys);
        recipe.add("result", result("gt6modern:machine/basic_processing/20021"));
        return save(cache, "bronze_crusher_20021", recipe);
    }

    private CompletableFuture<?> formingRollingMillRecipe(CachedOutput cache, boolean steel) {
        int id = steel ? 20112 : 20111;
        var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", steel ? 1350 : 1349,
            "MultiTileEntityBasicMachine", List.of("Gh", "M ", "Gw"), false);
        var keys = new JsonObject();
        keys.add("G", formingMaterial(steel, "gear_gt"));
        keys.add("M", formingMaterial(steel, "casing_machine_double"));
        keys.add("w", tool("craftingToolWrench"));
        keys.add("h", tool("craftingToolHardHammer"));
        recipe.add("key", keys);
        recipe.add("result", result("gt6modern:machine/basic_processing/" + id));
        return save(cache, (steel ? "steel" : "bronze") + "_rolling_mill_" + id, recipe);
    }

    private CompletableFuture<?> formingWiremillRecipe(CachedOutput cache, boolean steel) {
        int id = steel ? 20152 : 20151;
        var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", steel ? 1374 : 1373,
            "MultiTileEntityBasicMachine", List.of("SGS", "wMh"), false);
        var keys = new JsonObject();
        keys.add("S", formingMaterial(steel, "gear_gt_small"));
        keys.add("G", formingMaterial(steel, "gear_gt"));
        keys.add("M", formingMaterial(steel, "casing_machine"));
        keys.add("w", tool("craftingToolWrench"));
        keys.add("h", tool("craftingToolHardHammer"));
        recipe.add("key", keys);
        recipe.add("result", result("gt6modern:machine/basic_processing/" + id));
        return save(cache, (steel ? "steel" : "bronze") + "_wiremill_" + id, recipe);
    }

    private CompletableFuture<?> lvCannerRecipe(CachedOutput cache) {
        var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1379,
            "MultiTileEntityBasicMachineElectric", List.of("wPh", "XMX", "CPW"), false);
        var keys = new JsonObject();
        keys.add("w", tool("craftingToolWrench"));
        keys.add("h", tool("craftingToolHardHammer"));
        keys.add("X", item("gt6modern:standalone_multi_item_technological_12021"));
        keys.add("P", item("gt6modern:transport/fluid_pipe/26160"));
        keys.add("M", material("steel_galvanized", "casing_machine"));
        var circuits = new JsonObject();
        circuits.addProperty("tag", "gt6modern:circuit1");
        keys.add("C", binding(circuits));
        keys.add("W", item("gt6modern:transport/electric_cable/28066"));
        recipe.add("key", keys);
        recipe.add("result", result("gt6modern:machine/basic_processing/20161"));
        var mvCanner = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1380,
            "MultiTileEntityBasicMachineElectric", List.of("wPh", "XMX", "CPW"), false);
        var mvKeys = keys.deepCopy();
        mvKeys.add("X", item("gt6modern:standalone_multi_item_technological_12022"));
        mvKeys.add("P", item("gt6modern:transport/fluid_pipe/26161"));
        mvKeys.add("M", material("aluminium", "casing_machine"));
        mvKeys.add("C", tag("gt6modern:circuit2"));
        var copperCables = new JsonArray();
        copperCables.add(item("gt6modern:transport/electric_cable/28366").get("ingredient"));
        copperCables.add(item("gt6modern:transport/electric_cable/28416").get("ingredient"));
        mvKeys.add("W", binding(copperCables));
        mvCanner.add("key", mvKeys);
        mvCanner.add("result", result("gt6modern:machine/basic_processing/20162"));
        return CompletableFuture.allOf(save(cache, "lv_canner_20161", recipe),
            save(cache, "mv_canner_20162", mvCanner));
    }
    private CompletableFuture<?> higherTierCannerRecipes(CachedOutput cache) {
        String[] tiers = {"hv", "ev", "iv"};
        String[] materials = {"stainless_steel", "chromium", "titanium"};
        int[] cables = {28716, 29016, 29266};
        var recipes = new CompletableFuture<?>[tiers.length];
        for (int i = 0; i < tiers.length; i++) {
            int id = 20163 + i;
            var recipe = shaped("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", 1381 + i,
                "MultiTileEntityBasicMachineElectric", List.of("wPh", "XMX", "CPW"), false);
            var keys = new JsonObject();
            keys.add("w", tool("craftingToolWrench"));
            keys.add("h", tool("craftingToolHardHammer"));
            keys.add("X", item("gt6modern:standalone_multi_item_technological_" + (12023 + i)));
            keys.add("P", item("gt6modern:transport/fluid_pipe/" + (26162 + i)));
            keys.add("M", material(materials[i], "casing_machine"));
            keys.add("C", tag("gt6modern:circuit" + (3 + i)));
            keys.add("W", item("gt6modern:transport/electric_cable/" + cables[i]));
            recipe.add("key", keys);
            recipe.add("result", result("gt6modern:machine/basic_processing/" + id));
            recipes[i] = save(cache, tiers[i] + "_canner_" + id, recipe);
        }
        return CompletableFuture.allOf(recipes);
    }

    private CompletableFuture<?> electricalRecipes(CachedOutput cache) {
        var meter = shaped("src/main/java/gregtech/items/MultiItemRandomTools.java", 536,
            "IL.Electro_Meter", List.of("TXT", "PCP", "TdT"), false);
        var keys = new JsonObject();
        keys.add("T", material("steel_galvanized", "screw"));
        keys.add("P", material("steel_galvanized", "plate"));
        keys.add("d", tool("craftingToolScrewdriver"));
        var circuits = new JsonObject(); circuits.addProperty("tag", "gt6modern:circuit1");
        keys.add("C", binding(circuits));
        var copper = new JsonArray();
        for (var member : RuleMaterialProfiles.members("Cu")) {
            CatalogRecipeFormResolver.resolve(member.materialId(), "wire_fine", 1).ifPresent(stack ->
                copper.add(material(member.materialId().value().path(), "wire_fine").get("ingredient")));
        }
        keys.add("X", binding(copper)); meter.add("key", keys);
        meter.add("result", result("gt6modern:standalone_multi_item_random_tools_10003"));
        var sensor = shaped("src/main/java/gregtech/items/MultiItemTechnological.java", 448,
            "IL.SENSORS[1]", List.of("P Q", "PS ", "CPP"), false);
        keys = new JsonObject(); keys.add("P", material("steel_galvanized", "plate_curved"));
        // MT.DATA.WIRES_01[1] is bare tin, distinct from copper and from fine wire.
        keys.add("S", item(CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("tin"), "wire_gt01", 1).orElseThrow().itemId().toString()));
        keys.add("C", binding(circuits.deepCopy()));
        var silica = new JsonArray();
        for (var member : RuleMaterialProfiles.members("SiO2")) {
            CatalogRecipeFormResolver.resolve(member.materialId(), "gem", 1).ifPresent(stack ->
                silica.add((stack.components().isEmpty() ? item(stack.itemId().toString())
                    : material(member.materialId().value().path(), "gem")).get("ingredient")));
        }
        keys.add("Q", binding(silica)); sensor.add("key", keys);
        sensor.add("result", result("gt6modern:standalone_multi_item_technological_12141"));

        var emitter = shaped("src/main/java/gregtech/items/MultiItemTechnological.java", 437,
            "IL.EMITTERS[1]", List.of("SPC", "WQP", "CWS"), false);
        var emitterKeys = new JsonObject();
        emitterKeys.add("P", material("steel_galvanized", "plate_curved"));
        emitterKeys.add("S", item("gt6modern:transport/electric_wire/28053"));
        emitterKeys.add("W", item("gt6modern:transport/electric_cable/28066"));
        emitterKeys.add("C", binding(circuits.deepCopy()));
        emitterKeys.add("Q", binding(silica.deepCopy()));
        emitter.add("key", emitterKeys);
        emitter.add("result", result("gt6modern:standalone_multi_item_technological_12121"));
        return CompletableFuture.allOf(save(cache, "handheld_electrometer", meter), save(cache, "compact_lv_sensor", sensor),
            save(cache, "compact_lv_emitter", emitter));
    }

    private CompletableFuture<?> upperCompactEmitterSensorRecipes(CachedOutput cache) {
        String[] names = {"mv", "hv", "ev", "iv"};
        String[] plates = {"aluminium", "stainless_steel", "chromium", "titanium"};
        int[] quad = {28353, 28703, 29003, 29253};
        int[] single = {28350, 28700, 29000, 29250};
        int[] cable = {28366, 28716, 29016, 29266};
        var phases = new JsonArray[2];
        for (int i = 0; i < phases.length; i++) {
            var choices = new JsonArray();
            for (var member : RuleMaterialProfiles.members(i == 0 ? "SiO2" : "Emerald")) {
                CatalogRecipeFormResolver.resolve(member.materialId(), "gem", 1).ifPresent(stack ->
                    choices.add((stack.components().isEmpty() ? item(stack.itemId().toString())
                        : material(member.materialId().value().path(), "gem")).get("ingredient")));
            }
            phases[i] = choices;
        }
        var outputs = new CompletableFuture<?>[8];
        for (int i = 0; i < names.length; i++) {
            for (boolean emitter : new boolean[] {true, false}) {
                int tier = i + 2;
                int id = (emitter ? 12120 : 12140) + tier;
                var recipe = shaped("src/main/java/gregtech/items/MultiItemTechnological.java",
                    (emitter ? 436 : 447) + tier,
                    "IL." + (emitter ? "EMITTERS" : "SENSORS") + "[" + tier + "]",
                    emitter ? List.of("SPC", "WQP", "CWS") : List.of("P Q", "PS ", "CPP"), false);
                var keys = new JsonObject();
                keys.add("P", material(plates[i], "plate_curved"));
                keys.add("C", tag("gt6modern:circuit" + tier));
                var wire = item("gt6modern:transport/electric_wire/" + (emitter ? quad[i] : single[i]));
                if (i == 0) {
                    var choices = new JsonArray();
                    choices.add(wire.get("ingredient"));
                    choices.add(item("gt6modern:transport/electric_wire/" + (emitter ? 28403 : 28400)).get("ingredient"));
                    wire = binding(choices);
                }
                keys.add("S", wire);
                if (emitter) {
                    var insulation = item("gt6modern:transport/electric_cable/" + cable[i]);
                    if (i == 0) {
                        var choices = new JsonArray();
                        choices.add(insulation.get("ingredient"));
                        choices.add(item("gt6modern:transport/electric_cable/28416").get("ingredient"));
                        insulation = binding(choices);
                    }
                    keys.add("W", insulation);
                }
                // Explicit pinned LoaderUnificationTargets1289-1290 uses vanilla eye/pearl.
                // In particular the pearl has no current synthetic generic gem bridge.
                keys.add("Q", i < 2 ? binding(phases[i].deepCopy())
                    : item(i == 2 ? "minecraft:ender_pearl" : "minecraft:ender_eye"));
                recipe.add("key", keys);
                recipe.add("result", result("gt6modern:standalone_multi_item_technological_" + id));
                outputs[i * 2 + (emitter ? 0 : 1)] = save(cache,
                    "compact_" + names[i] + "_" + (emitter ? "emitter_" : "sensor_") + id, recipe);
            }
        }
        return CompletableFuture.allOf(outputs);
    }

    private CompletableFuture<?> thermometerRecipe(CachedOutput cache) {
        var recipe = shaped("src/main/java/gregtech/items/MultiItemRandomTools.java", 534,
            "IL.Thermometer_Quicksilver", List.of(" GD", "GQG", "PG "), false);
        var keys = new JsonObject();
        var copper = new JsonArray();
        for (var profile : RuleMaterialProfiles.members("Cu")) {
            CatalogRecipeFormResolver.resolve(profile.materialId(), "plate", 1).ifPresent(stack ->
                copper.add(material(profile.materialId().value().path(), "plate").get("ingredient")));
        }
        keys.add("P", binding(copper));
        keys.add("G", item("minecraft:glass_pane"));
        var dye = new JsonObject(); dye.addProperty("tag", "c:dyes/red"); keys.add("D", binding(dye));
        var mercury = new JsonArray();
        // LoaderOreDictReRegistrations492-499: only source-listed, resolvable forms.
        // raw_ore_chunk is not ore_raw; absent gem forms must not be invented.
        for (String form : List.of("ore_raw", "gem_flawless", "gem", "dust", "ingot", "plate", "plate_gem", "crystal")) {
            CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("mercury"), form, 1).ifPresent(stack ->
                mercury.add(material("mercury", form).get("ingredient")));
        }
        mercury.add(item("gt6modern:standalone_multi_item_bottles_32765").get("ingredient"));
        keys.add("Q", binding(mercury)); recipe.add("key", keys);
        recipe.add("result", result("gt6modern:standalone_multi_item_random_tools_10000"));
        return save(cache, "handheld_thermometer", recipe);
    }

    private CompletableFuture<?> mortarRecipes(CachedOutput cache) {
        var rod = shaped("src/main/java/gregtech/loaders/c/Loader_Recipes_Handlers.java",
            418, "stick.addListener", List.of("X ", " f"), false);
        var keys = new JsonObject(); keys.add("X", item("minecraft:gold_ingot")); keys.add("f", tool("craftingToolFile"));
        rod.add("key", keys); rod.add("result", materialResult("stick", "gold"));
        var pin = shaped(SOURCE, 251, "ROLLING_PIN", List.of("  S", " I ", "S f"), true);
        keys = new JsonObject(); keys.add("S", material("gold", "stick"));
        keys.add("I", item("minecraft:gold_ingot")); keys.add("f", tool("craftingToolFile"));
        pin.add("key", keys); pin.add("result", toolResult("rolling_pin", "gold", "gold"));
        String items = "src/main/java/gregtech/items/MultiItemRandomTools.java";
        String machines = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
        String raw = "gt6modern:standalone_multi_item_random_tools_995";
        String fired = "gt6modern:machine/tool_machine/32706";
        var bowl = shaped(items, 132, "IL.Ceramic_Bowl_Raw", List.of("k R", "C C", "CCC"), false);
        keys = new JsonObject(); keys.add("C", item("minecraft:clay_ball"));
        keys.add("k", tool("craftingToolKnife")); keys.add("R", tool("craftingToolRollingPin"));
        bowl.add("key", keys); bowl.add("result", result(raw));
        var reclaim = recipe(items, 119, "IL.Ceramic_Bowl_Raw", "gt6modern:source_shapeless");
        var inputs = new JsonArray(); inputs.add(item(raw)); reclaim.add("ingredients", inputs);
        var clay = result("minecraft:clay_ball"); clay.addProperty("count", 5); reclaim.add("result", clay);
        var smelting = recipe(machines, 2177, "RM.add_smelting", "minecraft:smelting");
        smelting.add("ingredient", item(raw).get("ingredient")); smelting.add("result", result(fired));
        smelting.addProperty("category", "misc"); smelting.addProperty("experience", 0); smelting.addProperty("cookingtime", 200);
        // Source F,F,T permits normal furnace and blast, not smoker. Map to native 1.21 recipes.
        var blasting = smelting.deepCopy(); blasting.addProperty("type", "minecraft:blasting"); blasting.addProperty("cookingtime", 100);
        var mortar = shaped(machines, 2179, "MultiTileEntityMortar", List.of("P", "B"), false);
        var iron = new JsonArray();
        for (var profile : RuleMaterialProfiles.members("Iron")) {
            CatalogRecipeFormResolver.resolve(profile.materialId(), "ingot", 1).ifPresent(stack ->
                iron.add((stack.components().isEmpty() ? item(stack.itemId().toString())
                    : material(profile.materialId().value().path(), "ingot")).get("ingredient")));
        }
        keys = new JsonObject(); keys.add("P", binding(iron)); keys.add("B", item(fired));
        mortar.add("key", keys); mortar.add("result", result("gt6modern:machine/tool_machine/32735"));
        return CompletableFuture.allOf(save(cache, "gold_stick", rod), save(cache, "gold_rolling_pin", pin),
            save(cache, "clay_bowl", bowl), save(cache, "clay_bowl_reclaim", reclaim),
            save(cache, "ceramic_bowl_smelting", smelting), save(cache, "ceramic_bowl_blasting", blasting), save(cache, "mortar", mortar));
    }

    private static JsonObject assembledTool(int line, String symbol, String form) {
        var recipe = recipe(SOURCE, line, symbol, "gt6modern:source_shapeless");
        var ingredients = new JsonArray();
        ingredients.add(material("iron", "tool_head_" + form));
        ingredients.add(item("minecraft:stick"));
        recipe.add("ingredients", ingredients);
        recipe.add("result", toolResult(form, "iron", "wood"));
        return recipe;
    }

    private CompletableFuture<?> save(CachedOutput cache, String name, JsonObject recipe) {
        return DataProvider.saveStable(cache, recipe, output.getOutputFolder(PackOutput.Target.DATA_PACK)
            .resolve("gt6modern/recipe/b02/" + name + ".json"));
    }

    private static JsonObject shaped(int line, List<String> rows, boolean mirrored) {
        return shaped(SOURCE, line, "HARDHAMMER", rows, mirrored);
    }

    private static JsonObject shaped(String path, int line, String symbol, List<String> rows, boolean mirrored) {
        var recipe = recipe(path, line, symbol, "gt6modern:source_crafting");
        var pattern = new JsonArray();
        rows.forEach(pattern::add);
        recipe.add("pattern", pattern);
        recipe.addProperty("mirrored", mirrored);
        return recipe;
    }

    private static JsonObject recipe(int line, String type) {
        return recipe(SOURCE, line, "HARDHAMMER", type);
    }

    private static JsonObject recipe(String path, int line, String symbol, String type) {
        var recipe = new JsonObject();
        recipe.addProperty("type", type);
        var source = new JsonObject();
        source.addProperty("sourceEntryKey", "source/" + path + "#L" + line + "#" + symbol + "@" + PIN);
        source.addProperty("legacyPath", path);
        source.addProperty("legacyLines", Integer.toString(line));
        source.addProperty("legacySymbol", symbol);
        recipe.add("source", source);
        return recipe;
    }

    private static JsonObject hammer(String primary) {
        return toolResult("hardhammer", primary, "wood");
    }

    private static JsonObject toolResult(String form, String primary, String secondary) {
        var result = result("gt6modern:standalone_tool_" + form);
        var state = new JsonObject();
        state.addProperty("version", 1);
        state.addProperty("primary_material", "gt6modern:" + primary);
        state.addProperty("secondary_material", "gt6modern:" + secondary);
        state.addProperty("maximum_durability", RuleMaterialProfiles.toolDurability(MaterialId.gt6Modern(primary)) * 100);
        state.addProperty("damage", 0);
        state.addProperty("stored_energy", 0);
        state.addProperty("energy_capacity", 0);
        state.addProperty("voltage", 0);
        state.addProperty("mode", form);
        var components = new JsonObject();
        components.add("gt6modern:tool_state", state);
        result.add("components", components);
        return result;
    }

    private static JsonObject materialResult(String form, String material) {
        var result = result("gt6modern:form_" + form);
        var components = new JsonObject();
        components.addProperty("gt6modern:material_id", "gt6modern:" + material);
        result.add("components", components);
        return result;
    }

    private static JsonObject tool(String name) {
        var binding = new JsonObject();
        binding.addProperty("tool", name);
        return binding;
    }

    private static JsonObject result(String id) {
        var result = new JsonObject();
        result.addProperty("id", id);
        result.addProperty("count", 1);
        return result;
    }

    private static JsonObject item(String id) {
        var ingredient = new JsonObject();
        ingredient.addProperty("item", id);
        return binding(ingredient);
    }

    private static JsonObject tag(String id) {
        var ingredient = new JsonObject();
        ingredient.addProperty("tag", id);
        return binding(ingredient);
    }

    private static JsonObject material(String material, String form) {
        var ingredient = new JsonObject();
        ingredient.addProperty("type", "neoforge:components");
        ingredient.addProperty("items", "gt6modern:form_" + form);
        var components = new JsonObject();
        components.addProperty("gt6modern:material_id", "gt6modern:" + material);
        ingredient.add("components", components);
        return binding(ingredient);
    }

    private static JsonObject binding(JsonElement ingredient) {
        var binding = new JsonObject();
        binding.add("ingredient", ingredient);
        return binding;
    }

    @Override public String getName() { return "B02 tool manufacturing recipes"; }
}
