// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class B02ToolManufacturingRecipeProviderTest {

    @Test void buzzsawAndLaserWelderUseExactSourceAndReachableComponents(@TempDir Path root) throws Exception {
        var provider = new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        var path = root.resolve("data/gt6modern/recipe/b02");
        var saw = read(path, "bronze_buzzsaw_20061");
        var welder = read(path, "lv_laser_welder_20331");
        assertEquals(List.of("DGS", "wMS"), rows(saw));
        assertEquals(List.of("TLT", "GPG", "CMC"), rows(welder));
        assertFalse(saw.get("mirrored").getAsBoolean());
        assertFalse(welder.get("mirrored").getAsBoolean());
        assertEquals("1318", saw.getAsJsonObject("source").get("legacyLines").getAsString());
        assertEquals("1490", welder.getAsJsonObject("source").get("legacyLines").getAsString());
        assertEquals("gt6modern:machine/basic_processing/20061", saw.getAsJsonObject("result").get("id").getAsString());
        assertEquals("gt6modern:machine/basic_processing/20331", welder.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1, saw.getAsJsonObject("result").get("count").getAsInt());
        assertEquals(1, welder.getAsJsonObject("result").get("count").getAsInt());
        var sawKeys = saw.getAsJsonObject("key");
        assertEquals("craftingToolWrench", sawKeys.getAsJsonObject("w").get("tool").getAsString());
        assertEquals(12, sawKeys.getAsJsonObject("D").getAsJsonArray("ingredient").size());
        var blades = sawKeys.getAsJsonObject("G").getAsJsonArray("ingredient");
        assertEquals(java.util.Set.of("steel", "knightmetal", "meteoric_steel"),
            blades.asList().stream().map(entry -> entry.getAsJsonObject().getAsJsonObject("components")
                .get("gt6modern:material_id").getAsString().substring("gt6modern:".length()))
                .collect(java.util.stream.Collectors.toSet()));
        var weldKeys = welder.getAsJsonObject("key");
        var lenses = weldKeys.getAsJsonObject("L").getAsJsonArray("ingredient");
        assertEquals(12, lenses.size());
        assertTrue(lenses.asList().stream().anyMatch(entry -> entry.toString().contains("gt6modern:yellow_sapphire")));
        assertFalse(lenses.asList().stream().anyMatch(entry -> entry.toString().contains("\"gt6modern:sapphire\"")));
        assertEquals("gt6modern:circuit1",
            weldKeys.getAsJsonObject("C").getAsJsonObject("ingredient").get("tag").getAsString());
        assertTrue(weldKeys.getAsJsonObject("P").getAsJsonArray("ingredient").asList().stream()
            .anyMatch(entry -> entry.toString().contains("minecraft:terracotta")));
        var blade = read(path, "steel_buzzsaw_blade");
        assertEquals(List.of("wPh", "P P", "fPx"), rows(blade));
        assertEquals("craftingToolWireCutter", blade.getAsJsonObject("key").getAsJsonObject("x").get("tool").getAsString());
        assertEquals(List.of("X ", " f"), rows(read(path, "yellow_sapphire_yellow_lens")));
        for (String casing : List.of("bronze_double_machine_casing", "galvanized_steel_machine_casing")) {
            assertEquals(List.of("YXX", "XwX", "XXY"), rows(read(path, casing)));
        }
    }

    @Test void stainlessMachineCasingUsesPaidSourceWorkbenchPattern(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var recipe = read(root.resolve("data/gt6modern/recipe/b02"), "stainless_machine_casing");
        assertEquals(List.of("YXX", "XwX", "XXY"), rows(recipe));
        assertFalse(recipe.get("mirrored").getAsBoolean());
        var keys = recipe.getAsJsonObject("key");
        assertEquals(3, keys.size());
        for (var form : List.of(List.of("X", "plate"), List.of("Y", "stick_long"))) {
            var ingredient = keys.getAsJsonObject(form.get(0)).getAsJsonObject("ingredient");
            assertEquals("gt6modern:form_" + form.get(1), ingredient.get("items").getAsString());
            assertEquals("gt6modern:stainless_steel", ingredient.getAsJsonObject("components")
                .get("gt6modern:material_id").getAsString());
        }
        assertEquals("craftingToolWrench", keys.getAsJsonObject("w").get("tool").getAsString());
        var result = recipe.getAsJsonObject("result");
        assertEquals("gt6modern:form_casing_machine", result.get("id").getAsString());
        assertEquals("gt6modern:stainless_steel", result.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        assertEquals(1, result.get("count").getAsInt());
        assertEquals("152", recipe.getAsJsonObject("source").get("legacyLines").getAsString());
    }

    @Test void bronzeLatheAndSifterUseExactSourceBindings(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder = root.resolve("data/gt6modern/recipe/b02");
        var lathe = read(folder, "bronze_lathe_20041");
        var sifter = read(folder, "bronze_sifter_20051");
        assertEquals(List.of("TDS", "dMG"), rows(lathe));
        assertEquals(List.of("WxW", "RMR", "SwS"), rows(sifter));
        assertToolBinding(lathe, "d", "craftingToolScrewdriver");
        assertToolBinding(sifter, "x", "craftingToolWireCutter");
        assertToolBinding(sifter, "w", "craftingToolWrench");
        for (var pair : List.of(List.of("T:screw", "S:gear_gt_small", "M:casing_machine_double", "G:gear_gt"),
                List.of("W:wire_fine", "R:stick", "M:casing_machine_double", "S:spring"))) {
            var recipe = pair.getFirst().startsWith("T") ? lathe : sifter;
            var keys = recipe.getAsJsonObject("key");
            assertEquals(6, keys.size());
            assertFalse(recipe.get("mirrored").getAsBoolean());
            for (String row : pair) {
                var split = row.split(":");
                var ingredient = keys.getAsJsonObject(split[0]).getAsJsonObject("ingredient");
                assertEquals("gt6modern:form_" + split[1], ingredient.get("items").getAsString());
                assertEquals("gt6modern:bronze", ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
            }
            assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
        }
        var diamondPlates = lathe.getAsJsonObject("key").getAsJsonObject("D").getAsJsonArray("ingredient");
        var actual = new java.util.HashSet<String>();
        for (var variant : diamondPlates) {
            var ingredient = variant.getAsJsonObject();
            assertEquals("gt6modern:form_plate_gem_tiny", ingredient.get("items").getAsString());
            actual.add(ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        }
        var expected = org.gt6modern.core.recipe.rule.RuleMaterialProfiles.members("Diamond").stream()
            .filter(m -> org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver.resolve(m.materialId(), "plate_gem_tiny", 1).isPresent())
            .map(m -> m.materialId().toString()).collect(java.util.stream.Collectors.toSet());
        assertFalse(expected.isEmpty());
        assertEquals(expected, actual);
        assertEquals("gt6modern:machine/basic_processing/20041", lathe.getAsJsonObject("result").get("id").getAsString());
        assertEquals("gt6modern:machine/basic_processing/20051", sifter.getAsJsonObject("result").get("id").getAsString());
        assertEquals("1306", lathe.getAsJsonObject("source").get("legacyLines").getAsString());
        assertEquals("1312", sifter.getAsJsonObject("source").get("legacyLines").getAsString());
    }

    @Test void bronzeSluiceAndCentrifugeUseSourceGeometryAndMaterials(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder = root.resolve("data/gt6modern/recipe/b02");
        var sluice = read(folder, "bronze_sluice_20291");
        var centrifuge = read(folder, "bronze_centrifuge_20081");
        assertEquals(List.of("PPP", "RGR", "GMG"), rows(sluice));
        assertEquals(List.of("Gw", "SM", "Gh"), rows(centrifuge));
        assertToolBinding(centrifuge, "w", "craftingToolWrench");
        assertToolBinding(centrifuge, "h", "craftingToolHardHammer");
        assertBronzeAcquisition(sluice, "20291", "1464", 4,
            List.of("P:plate_double", "R:rotor", "G:gear_gt", "M:casing_machine_double"));
        assertBronzeAcquisition(centrifuge, "20081", "1330", 5,
            List.of("G:gear_gt", "S:stick_long", "M:casing_machine_double"));
    }

    @Test void bronzeShredderUsesWholeDiamondFamilyPlateAndSourceTools(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var shredder = read(root.resolve("data/gt6modern/recipe/b02"), "bronze_shredder_20011");
        assertEquals(List.of("GDG", "hMw"), rows(shredder));
        assertBronzeAcquisition(shredder, "20011", "1294", 5, List.of("G:gear_gt", "M:casing_machine_double"));
        assertToolBinding(shredder, "h", "craftingToolHardHammer");
        assertToolBinding(shredder, "w", "craftingToolWrench");
        var variants = shredder.getAsJsonObject("key").getAsJsonObject("D").getAsJsonArray("ingredient");
        var actual = new java.util.HashSet<String>();
        for (var variant : variants) {
            var ingredient = variant.getAsJsonObject();
            assertEquals("gt6modern:form_plate_gem", ingredient.get("items").getAsString());
            actual.add(ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        }
        var expected = org.gt6modern.core.recipe.rule.RuleMaterialProfiles.members("Diamond").stream()
            .filter(m -> org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver
                .resolve(m.materialId(), "plate_gem", 1).isPresent())
            .map(m -> m.materialId().toString()).collect(java.util.stream.Collectors.toSet());
        assertFalse(expected.isEmpty());
        assertEquals(expected, actual);
    }

    @Test void bronzeCompressorUsesQuintuplePlatesAndSourceTool(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var compressor = read(root.resolve("data/gt6modern/recipe/b02"), "bronze_compressor_20101");
        assertEquals(List.of("PPR", "wMS"), rows(compressor));
        assertBronzeAcquisition(compressor, "20101", "1343", 5,
            List.of("P:plate_quintuple", "R:stick", "M:casing_machine_double", "S:spring"));
        assertToolBinding(compressor, "w", "craftingToolWrench");
    }

    @Test void bronzeRollingVariantsKeepEmptyCornersAndQuadrupleClusterCasing(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder = root.resolve("data/gt6modern/recipe/b02");
        var bender = read(folder, "bronze_roll_bender_20121");
        var former = read(folder, "bronze_roll_former_20131");
        var cluster = read(folder, "bronze_cluster_mill_20141");
        assertEquals(List.of("wS ", "GMG", " Sh"), rows(bender));
        assertEquals(List.of("wG ", "GMG", " Gh"), rows(former));
        assertEquals(List.of("SSS", "wGh", "SMS"), rows(cluster));
        assertBronzeAcquisition(bender, "20121", "1355", 5,
            List.of("G:gear_gt", "S:gear_gt_small", "M:casing_machine_double"));
        assertBronzeAcquisition(former, "20131", "1361", 4,
            List.of("G:gear_gt", "M:casing_machine_double"));
        assertBronzeAcquisition(cluster, "20141", "1367", 5,
            List.of("G:gear_gt", "S:gear_gt_small", "M:casing_machine_quadruple"));
        for (var recipe : List.of(bender, former, cluster)) {
            assertToolBinding(recipe, "w", "craftingToolWrench");
            assertToolBinding(recipe, "h", "craftingToolHardHammer");
        }
    }

    @Test void bronzeSanderAndWasherKeepSourceInputs(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder = root.resolve("data/gt6modern/recipe/b02");
        var sander = read(folder, "bronze_sanding_machine_20511");
        var washer = read(folder, "bronze_pressure_washer_20551");
        assertEquals(List.of("SGS", "XXX", "wMh"), rows(sander));
        assertEquals(List.of("RPG", "wMG"), rows(washer));
        assertBronzeAcquisition(sander, "20511", "1589", 6,
            List.of("S:gear_gt_small", "G:gear_gt", "M:casing_machine_double"));
        assertBronzeAcquisition(washer, "20551", "1615", 5,
            List.of("G:gear_gt_small", "M:casing_machine"));
        var sanderKeys = sander.getAsJsonObject("key");
        assertEquals("c:sandstone/blocks", sanderKeys.getAsJsonObject("X")
            .getAsJsonObject("ingredient").get("tag").getAsString());
        assertToolBinding(sander, "w", "craftingToolWrench");
        assertToolBinding(sander, "h", "craftingToolHardHammer");
        assertToolBinding(washer, "w", "craftingToolWrench");
        var washerKeys = washer.getAsJsonObject("key");
        var rotor = washerKeys.getAsJsonObject("R").getAsJsonObject("ingredient");
        assertEquals("gt6modern:form_rotor", rotor.get("items").getAsString());
        assertEquals("gt6modern:stainless_steel",
            rotor.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        var pipe = org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver.resolve(
            org.gt6modern.core.material.MaterialId.gt6Modern("stainless_steel"), "pipe_small", 1).orElseThrow();
        assertEquals(pipe.itemId().toString(),
            washerKeys.getAsJsonObject("P").getAsJsonObject("ingredient").get("item").getAsString());
    }

    private static void assertBronzeAcquisition(JsonObject recipe, String machine, String line,
            int keyCount, List<String> parts) {
        var keys = recipe.getAsJsonObject("key");
        assertFalse(recipe.get("mirrored").getAsBoolean());
        assertEquals(keyCount, keys.size());
        for (var part : parts) {
            var pair = part.split(":");
            var binding = keys.getAsJsonObject(pair[0]).getAsJsonObject("ingredient");
            assertEquals("gt6modern:form_" + pair[1], binding.get("items").getAsString());
            assertEquals("gt6modern:bronze", binding.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        }
        var result = recipe.getAsJsonObject("result");
        assertEquals("gt6modern:machine/basic_processing/" + machine, result.get("id").getAsString());
        assertEquals(1, result.get("count").getAsInt());
        assertEquals(line, recipe.getAsJsonObject("source").get("legacyLines").getAsString());
    }

    @Test void steelFormingTierUsesExactSourcePatternsAndSteelFamily(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder = root.resolve("data/gt6modern/recipe/b02");
        assertSteelForming(folder, "compressor", 20102, 1344, List.of("PPR", "wMS"),
            List.of("P:plate_quintuple", "R:stick", "M:casing_machine_double", "S:spring"), false);
        assertSteelForming(folder, "rolling_mill", 20112, 1350, List.of("Gh", "M ", "Gw"),
            List.of("G:gear_gt", "M:casing_machine_double"), true);
        assertSteelForming(folder, "roll_bender", 20122, 1356, List.of("wS ", "GMG", " Sh"),
            List.of("G:gear_gt", "S:gear_gt_small", "M:casing_machine_double"), true);
        assertSteelForming(folder, "roll_former", 20132, 1362, List.of("wG ", "GMG", " Gh"),
            List.of("G:gear_gt", "M:casing_machine_double"), true);
        assertSteelForming(folder, "cluster_mill", 20142, 1368, List.of("SSS", "wGh", "SMS"),
            List.of("G:gear_gt", "S:gear_gt_small", "M:casing_machine_quadruple"), true);
        assertSteelForming(folder, "wiremill", 20152, 1374, List.of("SGS", "wMh"),
            List.of("S:gear_gt_small", "G:gear_gt", "M:casing_machine"), true);
    }

    @Test void steelOreWoodTierUsesExactSourceBindings(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder = root.resolve("data/gt6modern/recipe/b02");
        assertSteelOreWood(folder, "shredder", 20012, 1295, List.of("GDG", "hMw"),
            List.of("G:gear_gt", "M:casing_machine_double"), "h:craftingToolHardHammer", "w:craftingToolWrench");
        assertSteelOreWood(folder, "crusher", 20022, 1301, List.of("DMD", "hSw"),
            List.of("M:casing_machine_double", "S:spring"), "h:craftingToolHardHammer", "w:craftingToolWrench");
        assertSteelOreWood(folder, "lathe", 20042, 1307, List.of("TDS", "dMG"),
            List.of("T:screw", "S:gear_gt_small", "M:casing_machine_double", "G:gear_gt"), "d:craftingToolScrewdriver");
        assertSteelOreWood(folder, "sifter", 20052, 1313, List.of("WxW", "RMR", "SwS"),
            List.of("W:wire_fine", "R:stick", "M:casing_machine_double", "S:spring"), "x:craftingToolWireCutter", "w:craftingToolWrench");
        assertSteelOreWood(folder, "buzzsaw", 20062, 1319, List.of("DGS", "wMS"),
            List.of("S:gear_gt_small", "M:casing_machine_double"), "w:craftingToolWrench");
    }

    @Test void steelFinishingWashTierKeepsExactMaterialFamilyAndPipeSize(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder = root.resolve("data/gt6modern/recipe/b02");
        assertSteelFinishingWash(folder, "centrifuge", 20082, 1331, List.of("Gw", "SM", "Gh"),
            List.of("G:gear_gt", "S:stick_long", "M:casing_machine_double"),
            "w:craftingToolWrench", "h:craftingToolHardHammer");
        assertSteelFinishingWash(folder, "sluice", 20292, 1465, List.of("PPP", "RGR", "GMG"),
            List.of("P:plate_double", "R:rotor", "G:gear_gt", "M:casing_machine_double"));
        assertSteelFinishingWash(folder, "sanding_machine", 20512, 1590, List.of("SGS", "XXX", "wMh"),
            List.of("S:gear_gt_small", "G:gear_gt", "M:casing_machine_double"),
            "w:craftingToolWrench", "h:craftingToolHardHammer");
        assertSteelFinishingWash(folder, "pressure_washer", 20552, 1616, List.of("RPG", "wMG"),
            List.of("G:gear_gt_small", "M:casing_machine"), "w:craftingToolWrench");
    }

    private static void assertSteelFinishingWash(Path folder, String name, int id, int line,
            List<String> pattern, List<String> parts, String... tools) throws Exception {
        var recipe = read(folder, "steel_" + name + "_" + id);
        var bronze = read(folder, "bronze_" + name + "_" + (id - 1));
        assertEquals(pattern, rows(recipe));
        assertFalse(recipe.get("mirrored").getAsBoolean());
        var keys = recipe.getAsJsonObject("key");
        assertEquals(String.join("", pattern).chars().filter(c -> c != ' ').distinct().count(), keys.size());
        for (String tool : tools) {
            var pair = tool.split(":");
            assertToolBinding(recipe, pair[0], pair[1]);
        }
        for (String part : parts) {
            var pair = part.split(":");
            var variants = keys.getAsJsonObject(pair[0]).getAsJsonArray("ingredient");
            var actual = new java.util.HashSet<String>();
            for (var variant : variants) {
                var ingredient = variant.getAsJsonObject();
                assertEquals("gt6modern:form_" + pair[1], ingredient.get("items").getAsString());
                assertTrue(actual.add(ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString()));
            }
            assertEquals(java.util.Set.of("gt6modern:steel", "gt6modern:knightmetal", "gt6modern:meteoric_steel"), actual);
        }
        if (name.equals("sanding_machine")) {
            assertEquals(bronze.getAsJsonObject("key").get("X"), keys.get("X"));
            assertEquals("c:sandstone/blocks", keys.getAsJsonObject("X").getAsJsonObject("ingredient").get("tag").getAsString());
        }
        if (name.equals("pressure_washer")) {
            assertEquals(bronze.getAsJsonObject("key").get("R"), keys.get("R"));
            var rotor = keys.getAsJsonObject("R").getAsJsonObject("ingredient");
            assertEquals("gt6modern:form_rotor", rotor.get("items").getAsString());
            assertEquals("gt6modern:stainless_steel", rotor.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
            var medium = org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver.resolve(
                org.gt6modern.core.material.MaterialId.gt6Modern("stainless_steel"), "pipe_medium", 1).orElseThrow().itemId().toString();
            var small = org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver.resolve(
                org.gt6modern.core.material.MaterialId.gt6Modern("stainless_steel"), "pipe_small", 1).orElseThrow().itemId().toString();
            assertNotEquals(small, medium);
            assertEquals(medium, keys.getAsJsonObject("P").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals(small, bronze.getAsJsonObject("key").getAsJsonObject("P").getAsJsonObject("ingredient").get("item").getAsString());
        }
        assertEquals("gt6modern:machine/basic_processing/" + id, recipe.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
        assertEquals(Integer.toString(line), recipe.getAsJsonObject("source").get("legacyLines").getAsString());
    }

    private static void assertSteelOreWood(Path folder, String name, int id, int line, List<String> pattern,
            List<String> parts, String... tools) throws Exception {
        var recipe = read(folder, "steel_" + name + "_" + id);
        var bronze = read(folder, "bronze_" + name + "_" + (id - 1));
        assertEquals(pattern, rows(recipe));
        assertFalse(recipe.get("mirrored").getAsBoolean());
        var keys = recipe.getAsJsonObject("key");
        assertEquals(String.join("", pattern).chars().filter(c -> c != ' ').distinct().count(), keys.size());
        for (String tool : tools) {
            var pair = tool.split(":");
            assertToolBinding(recipe, pair[0], pair[1]);
        }
        for (String part : parts) {
            var pair = part.split(":");
            var variants = keys.getAsJsonObject(pair[0]).getAsJsonArray("ingredient");
            var actual = new java.util.HashSet<String>();
            for (var variant : variants) {
                var ingredient = variant.getAsJsonObject();
                assertEquals("gt6modern:form_" + pair[1], ingredient.get("items").getAsString());
                assertTrue(actual.add(ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString()));
            }
            assertEquals(java.util.Set.of("gt6modern:steel", "gt6modern:knightmetal", "gt6modern:meteoric_steel"), actual);
        }
        if (!name.equals("sifter")) assertEquals(bronze.getAsJsonObject("key").get("D"), keys.get("D"));
        if (name.equals("buzzsaw")) {
            var blade = keys.getAsJsonObject("G").getAsJsonObject("ingredient");
            assertEquals("gt6modern:form_tool_head_buzz_saw", blade.get("items").getAsString());
            assertEquals("gt6modern:cobalt_brass", blade.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        }
        assertEquals("gt6modern:machine/basic_processing/" + id, recipe.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
        assertEquals(Integer.toString(line), recipe.getAsJsonObject("source").get("legacyLines").getAsString());
    }

    private static void assertSteelForming(Path folder, String machine, int id, int line, List<String> pattern,
            List<String> parts, boolean hammer) throws Exception {
        var recipe = read(folder, "steel_" + machine + "_" + id);
        assertEquals(pattern, rows(recipe));
        assertFalse(recipe.get("mirrored").getAsBoolean());
        var keys = recipe.getAsJsonObject("key");
        assertEquals(parts.size() + (hammer ? 2 : 1), keys.size());
        assertToolBinding(recipe, "w", "craftingToolWrench");
        if (hammer) assertToolBinding(recipe, "h", "craftingToolHardHammer");
        for (String part : parts) {
            var pair = part.split(":");
            var variants = keys.getAsJsonObject(pair[0]).getAsJsonArray("ingredient");
            var actual = new java.util.HashSet<String>();
            for (var variant : variants) {
                var ingredient = variant.getAsJsonObject();
                assertEquals("gt6modern:form_" + pair[1], ingredient.get("items").getAsString());
                assertTrue(actual.add(ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString()));
            }
            var expected = org.gt6modern.core.recipe.rule.RuleMaterialProfiles.members("Steel").stream()
                .filter(member -> org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver
                    .resolve(member.materialId(), pair[1], 1).isPresent())
                .map(member -> member.materialId().toString()).collect(java.util.stream.Collectors.toSet());
            assertEquals(java.util.Set.of("gt6modern:steel", "gt6modern:knightmetal", "gt6modern:meteoric_steel"), expected);
            assertEquals(expected, actual);
        }
        assertEquals("gt6modern:machine/basic_processing/" + id, recipe.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
        assertEquals(Integer.toString(line), recipe.getAsJsonObject("source").get("legacyLines").getAsString());
    }

    @Test void lowSteelOvenUsesSourcePlateAndCasingFamilies(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var recipe = read(root.resolve("data/gt6modern/recipe/b02"), "lv_steel_oven_20001");
        assertEquals(List.of("wMh", "BCB"), rows(recipe));
        assertFalse(recipe.get("mirrored").getAsBoolean());
        var keys = recipe.getAsJsonObject("key");
        assertEquals(5, keys.size());
        assertToolBinding(recipe, "w", "craftingToolWrench");
        assertToolBinding(recipe, "h", "craftingToolHardHammer");
        assertEquals("minecraft:bricks", keys.getAsJsonObject("B").getAsJsonObject("ingredient").get("item").getAsString());
        for (var row : List.of(List.of("M", "casing_machine", "Steel"), List.of("C", "plate_double", "Cu"))) {
            var actual = new java.util.HashSet<String>();
            for (var e : keys.getAsJsonObject(row.get(0)).getAsJsonArray("ingredient")) {
                var stack = e.getAsJsonObject();
                assertEquals("gt6modern:form_" + row.get(1), stack.get("items").getAsString());
                actual.add(stack.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
            }
            var expected = org.gt6modern.core.recipe.rule.RuleMaterialProfiles.members(row.get(2)).stream()
                .filter(m -> org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver.resolve(m.materialId(), row.get(1), 1).isPresent())
                .map(m -> m.materialId().toString()).collect(java.util.stream.Collectors.toSet());
            assertFalse(expected.isEmpty());
            assertEquals(expected, actual);
        }
        assertEquals("gt6modern:machine/basic_processing/20001",
            recipe.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
        assertEquals("1288", recipe.getAsJsonObject("source").get("legacyLines").getAsString());
    }

    @Test void bronzeCrusherKeepsSourceGemFamilyAndDoubleCasing(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var recipe = read(root.resolve("data/gt6modern/recipe/b02"), "bronze_crusher_20021");
        assertEquals(List.of("DMD", "hSw"), rows(recipe));
        assertFalse(recipe.get("mirrored").getAsBoolean());
        var keys = recipe.getAsJsonObject("key");
        assertEquals(5, keys.size());
        var gems = keys.getAsJsonObject("D").getAsJsonArray("ingredient");
        assertTrue(gems.asList().stream().map(e -> e.getAsJsonObject())
            .anyMatch(e -> e.has("item") && e.get("item").getAsString().equals("minecraft:diamond")));
        assertTrue(gems.asList().stream().map(e -> e.getAsJsonObject())
            .allMatch(e -> !e.has("items") || e.get("items").getAsString().equals("gt6modern:form_gem")));
        for (var pair : List.of("M:casing_machine_double", "S:spring")) {
            var split = pair.split(":");
            var ingredient = keys.getAsJsonObject(split[0]).getAsJsonObject("ingredient");
            assertEquals("gt6modern:form_" + split[1], ingredient.get("items").getAsString());
            assertEquals("gt6modern:bronze",
                ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        }
        assertToolBinding(recipe, "h", "craftingToolHardHammer");
        assertToolBinding(recipe, "w", "craftingToolWrench");
        assertEquals("gt6modern:machine/basic_processing/20021", recipe.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
        assertEquals("1300", recipe.getAsJsonObject("source").get("legacyLines").getAsString());
    }

    @Test void compactEmitterKeepsSourceBareTinAndInsulatedCableDistinct(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var path = root.resolve("data/gt6modern/recipe/b02");
        var recipe = read(path, "compact_lv_emitter");
        assertEquals(List.of("SPC", "WQP", "CWS"), rows(recipe));
        assertFalse(recipe.get("mirrored").getAsBoolean());
        var keys = recipe.getAsJsonObject("key");
        assertEquals(5, keys.size());
        assertEquals("gt6modern:transport/electric_wire/28053",
            keys.getAsJsonObject("S").getAsJsonObject("ingredient").get("item").getAsString());
        assertEquals("gt6modern:transport/electric_cable/28066",
            keys.getAsJsonObject("W").getAsJsonObject("ingredient").get("item").getAsString());
        var sensorKeys = read(path, "compact_lv_sensor").getAsJsonObject("key");
        for (String key : List.of("P", "Q", "C")) assertEquals(sensorKeys.get(key), keys.get(key));
        assertEquals("gt6modern:standalone_multi_item_technological_12121",
            recipe.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
        assertEquals("437", recipe.getAsJsonObject("source").get("legacyLines").getAsString());
    }

    @Test void lvNanofabUsesExactSourceInputsAndCircuitTier(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var recipe = read(root.resolve("data/gt6modern/recipe/b02"), "lv_nanofab_20441");
        assertEquals(List.of("KAX", "ZMY", "CSC"), rows(recipe));
        assertFalse(recipe.get("mirrored").getAsBoolean());
        var keys = recipe.getAsJsonObject("key");
        assertEquals(8, keys.size());
        for (var pair : List.of("K:11004", "A:11003", "X:11005", "Z:12141", "Y:12121", "S:30504")) {
            var parts = pair.split(":");
            assertEquals("gt6modern:standalone_multi_item_technological_" + parts[1],
                keys.getAsJsonObject(parts[0]).getAsJsonObject("ingredient").get("item").getAsString());
        }
        assertEquals("gt6modern:circuit6",
            keys.getAsJsonObject("C").getAsJsonObject("ingredient").get("tag").getAsString());
        var casing = keys.getAsJsonObject("M").getAsJsonObject("ingredient");
        assertEquals("gt6modern:form_casing_machine", casing.get("items").getAsString());
        assertEquals("gt6modern:steel_galvanized", casing.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        assertEquals("gt6modern:machine/basic_processing/20441", recipe.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
        assertEquals("1563", recipe.getAsJsonObject("source").get("legacyLines").getAsString());
    }

    @Test void carbonCrucibleUsesExactGraphenePlateAndSourceTools(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var recipe = read(root.resolve("data/gt6modern/recipe/b02"), "carbon_crucible_1019");
        assertEquals(List.of("ChC", "CyC", "CCC"), rows(recipe));
        assertFalse(recipe.get("mirrored").getAsBoolean());
        var keys = recipe.getAsJsonObject("key");
        assertEquals(3, keys.size());
        var plate = keys.getAsJsonObject("C").getAsJsonObject("ingredient");
        assertEquals("neoforge:components", plate.get("type").getAsString());
        assertEquals("gt6modern:form_plate", plate.get("items").getAsString());
        assertEquals("gt6modern:graphene",
            plate.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        assertToolBinding(recipe, "h", "craftingToolHardHammer");
        assertToolBinding(recipe, "y", "craftingToolChisel");
        var result = recipe.getAsJsonObject("result");
        assertEquals("gt6modern:machine/tool_machine/1019", result.get("id").getAsString());
        assertEquals(1, result.get("count").getAsInt());
        assertEquals("263", recipe.getAsJsonObject("source").get("legacyLines").getAsString());
    }

    @Test void wFamilyCrucibleUsesExactSourceAndRegisteredPlates(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var recipe = read(root.resolve("data/gt6modern/recipe/b02"), "w_family_crucible_1024");
        assertEquals(List.of("PhP", "PwP", "PPP"), rows(recipe));
        assertFalse(recipe.get("mirrored").getAsBoolean());
        var keys = recipe.getAsJsonObject("key");
        assertEquals(3, keys.size());
        assertEquals("craftingToolHardHammer", keys.getAsJsonObject("h").get("tool").getAsString());
        assertEquals("craftingToolWrench", keys.getAsJsonObject("w").get("tool").getAsString());
        var exact = new java.util.HashSet<String>();
        for (var ingredient : keys.getAsJsonObject("P").getAsJsonArray("ingredient")) {
            var plate = ingredient.getAsJsonObject();
            assertEquals("gt6modern:form_plate", plate.get("items").getAsString());
            assertTrue(exact.add(plate.getAsJsonObject("components").get("gt6modern:material_id").getAsString()));
        }
        var expected = new java.util.HashSet<String>();
        for (var id : List.of("tungsten", "tungsten_sintered")) {
            var material = org.gt6modern.core.material.MaterialId.gt6Modern(id);
            if (org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver.resolve(material, "plate", 1).isPresent()) {
                expected.add("gt6modern:" + id);
            }
        }
        assertTrue(expected.contains("gt6modern:tungsten"));
        assertEquals(expected, exact);
        assertEquals("gt6modern:machine/tool_machine/1024", recipe.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
        assertEquals("287", recipe.getAsJsonObject("source").get("legacyLines").getAsString());
    }

    @Test void wFamilyMoldUsesExactSourceAndPaidTools(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder = root.resolve("data/gt6modern/recipe/b02");
        var recipe = read(folder, "w_family_mold_1074");
        assertEquals(List.of("h y", "P P", "PPP"), rows(recipe));
        assertFalse(recipe.get("mirrored").getAsBoolean());
        var keys = recipe.getAsJsonObject("key");
        assertEquals(3, keys.size());
        assertToolBinding(recipe, "h", "craftingToolHardHammer");
        assertToolBinding(recipe, "y", "craftingToolChisel");
        var crucible = read(folder, "w_family_crucible_1024").getAsJsonObject("key");
        assertEquals(crucible.getAsJsonObject("P"), keys.getAsJsonObject("P"));
        assertEquals("gt6modern:machine/tool_machine/1074", recipe.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
        assertEquals("383", recipe.getAsJsonObject("source").get("legacyLines").getAsString());
    }

    @Test void stainlessBathUsesBothSourceCasingForms(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var recipe = read(root.resolve("data/gt6modern/recipe/b02"), "stainless_bath_22002");
        assertEquals(List.of("CwC", "PMP", "PPP"), rows(recipe));
        assertFalse(recipe.get("mirrored").getAsBoolean());
        var keys = recipe.getAsJsonObject("key");
        assertEquals(4, keys.size());
        String[][] forms = {{"C", "casing_small"}, {"M", "casing_machine"}, {"P", "plate"}};
        for (var form : forms) {
            var ingredient = keys.getAsJsonObject(form[0]).getAsJsonObject("ingredient");
            assertEquals("gt6modern:form_" + form[1], ingredient.get("items").getAsString());
            assertEquals("gt6modern:stainless_steel", ingredient.getAsJsonObject("components")
                .get("gt6modern:material_id").getAsString());
        }
        assertEquals("craftingToolWrench", keys.getAsJsonObject("w").get("tool").getAsString());
        assertEquals("gt6modern:machine/basic_processing/22002", recipe.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
        assertEquals("1653", recipe.getAsJsonObject("source").get("legacyLines").getAsString());
    }

    @Test void copperCircuitWiringUsesFineCopperAndPaidCutter(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var recipe = read(root.resolve("data/gt6modern/recipe/b02"), "copper_circuit_wiring_30001");
        assertEquals(List.of("WWW", "WxW", "WWW"), rows(recipe));
        assertFalse(recipe.get("mirrored").getAsBoolean());
        var keys = recipe.getAsJsonObject("key");
        assertEquals(2, keys.size());
        assertEquals("craftingToolWireCutter", keys.getAsJsonObject("x").get("tool").getAsString());
        var wires = keys.getAsJsonObject("W").getAsJsonArray("ingredient").asList();
        assertTrue(wires.stream().allMatch(wire -> "gt6modern:form_wire_fine"
            .equals(wire.getAsJsonObject().get("items").getAsString())));
        assertTrue(wires.stream().anyMatch(wire -> "gt6modern:copper".equals(wire.getAsJsonObject()
            .getAsJsonObject("components").get("gt6modern:material_id").getAsString())));
        assertEquals("gt6modern:standalone_multi_item_technological_30001",
            recipe.getAsJsonObject("result").get("id").getAsString());
        assertEquals("571", recipe.getAsJsonObject("source").get("legacyLines").getAsString());
    }

    @Test void bronzePressRetainsSourcePatternAndMaterials(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var recipe = read(root.resolve("data/gt6modern/recipe/b02"), "bronze_press_20231");
        assertEquals(List.of("RS", "PM", "Pw"), rows(recipe));
        assertFalse(recipe.get("mirrored").getAsBoolean());
        var keys = recipe.getAsJsonObject("key");
        assertEquals(5, keys.size());
        String[][] forms = {{"R", "stick"}, {"S", "spring"}, {"P", "plate_double"}, {"M", "casing_machine"}};
        for (var form : forms) {
            var ingredient = keys.getAsJsonObject(form[0]).getAsJsonObject("ingredient");
            assertEquals("gt6modern:form_" + form[1], ingredient.get("items").getAsString());
            assertEquals("gt6modern:bronze", ingredient.getAsJsonObject("components")
                .get("gt6modern:material_id").getAsString());
        }
        assertEquals("craftingToolWrench", keys.getAsJsonObject("w").get("tool").getAsString());
        assertEquals("gt6modern:machine/basic_processing/20231", recipe.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
        assertEquals("1425", recipe.getAsJsonObject("source").get("legacyLines").getAsString());
    }

    @Test void lvLaserEngraverPreservesSourcePatternAndTier(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var recipe = read(root.resolve("data/gt6modern/recipe/b02"), "lv_laser_engraver_20321");
        assertEquals(List.of("TdT", "GPG", "CMC"), rows(recipe));
        assertFalse(recipe.get("mirrored").getAsBoolean());
        var keys = recipe.getAsJsonObject("key");
        assertEquals(6, keys.size());
        String[][] forms = {{"T", "screw"}, {"G", "gear_gt_small"}, {"M", "casing_machine"}};
        for (var form : forms) {
            var ingredient = keys.getAsJsonObject(form[0]).getAsJsonObject("ingredient");
            assertEquals("gt6modern:form_" + form[1], ingredient.get("items").getAsString());
            assertEquals("gt6modern:steel_galvanized", ingredient.getAsJsonObject("components")
                .get("gt6modern:material_id").getAsString());
        }
        assertEquals("craftingToolScrewdriver", keys.getAsJsonObject("d").get("tool").getAsString());
        assertTrue(keys.getAsJsonObject("P").toString().contains("minecraft:terracotta"));
        assertTrue(keys.getAsJsonObject("P").toString().contains("gt6modern:ceramic"));
        assertTrue(keys.getAsJsonObject("C").toString().contains("gt6modern:circuit1"));
        assertEquals("gt6modern:machine/basic_processing/20321", recipe.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
        assertEquals("1483", recipe.getAsJsonObject("source").get("legacyLines").getAsString());
    }

    @Test void mvLaserEngraverPreservesSourcePatternAndTier(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var recipe = read(root.resolve("data/gt6modern/recipe/b02"), "mv_laser_engraver_20322");
        assertEquals(List.of("TdT", "GPG", "CMC"), rows(recipe));
        assertFalse(recipe.get("mirrored").getAsBoolean());
        var keys = recipe.getAsJsonObject("key");
        assertEquals(6, keys.size());
        String[][] forms = {{"T", "screw"}, {"G", "gear_gt_small"}, {"M", "casing_machine"}};
        for (var form : forms) {
            var ingredient = keys.getAsJsonObject(form[0]).getAsJsonObject("ingredient");
            assertEquals("gt6modern:form_" + form[1], ingredient.get("items").getAsString());
            assertEquals("gt6modern:aluminium", ingredient.getAsJsonObject("components")
                .get("gt6modern:material_id").getAsString());
        }
        assertEquals("craftingToolScrewdriver", keys.getAsJsonObject("d").get("tool").getAsString());
        assertTrue(keys.getAsJsonObject("P").toString().contains("minecraft:terracotta"));
        assertTrue(keys.getAsJsonObject("P").toString().contains("gt6modern:ceramic"));
        assertTrue(keys.getAsJsonObject("C").toString().contains("gt6modern:circuit2"));
        assertEquals("gt6modern:machine/basic_processing/20322", recipe.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
        assertEquals("1484", recipe.getAsJsonObject("source").get("legacyLines").getAsString());

        var casing = read(root.resolve("data/gt6modern/recipe/b02"), "aluminium_machine_casing");
        assertEquals(List.of("YXX", "XwX", "XXY"), rows(casing));
        assertFalse(casing.get("mirrored").getAsBoolean());
        var casingKeys = casing.getAsJsonObject("key");
        assertEquals(3, casingKeys.size());
        assertTrue(casingKeys.getAsJsonObject("X").toString().contains("gt6modern:form_plate"));
        assertTrue(casingKeys.getAsJsonObject("Y").toString().contains("gt6modern:form_stick_long"));
        for (String key : List.of("X", "Y")) assertTrue(casingKeys.getAsJsonObject(key).toString().contains("gt6modern:aluminium"));
        assertEquals("craftingToolWrench", casingKeys.getAsJsonObject("w").get("tool").getAsString());
        assertEquals("gt6modern:form_casing_machine", casing.getAsJsonObject("result").get("id").getAsString());
        assertTrue(casing.getAsJsonObject("result").toString().contains("gt6modern:aluminium"));
        assertEquals("152", casing.getAsJsonObject("source").get("legacyLines").getAsString());
    }

    @Test void lowHeatExtruderPreservesExactSourceFamiliesAndShapes(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder = root.resolve("data/gt6modern/recipe/b02");
        var recipe = read(folder, "lv_low_heat_extruder_20201");
        assertEquals(List.of("GPw", "PMS", "GPD"), rows(recipe));
        assertFalse(recipe.get("mirrored").getAsBoolean());
        var keys = recipe.getAsJsonObject("key");
        assertEquals(6, keys.size());
        assertToolBinding(recipe, "w", "craftingToolWrench");
        for (var entry : java.util.Map.of("G", "gear_gt", "P", "plate", "M", "casing_machine_double",
                "S", "tool_head_buzz_saw", "D", "dust").entrySet()) {
            String family = entry.getKey().equals("D") ? "Diamond" : "Steel";
            String form = entry.getValue();
            var expected = new java.util.HashSet<String>();
            for (var p : org.gt6modern.core.recipe.rule.RuleMaterialProfiles.members(family)) {
                if (org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver.resolve(p.materialId(), form, 1).isPresent()) {
                    expected.add(p.materialId().toString());
                }
            }
            var actual = new java.util.HashSet<String>();
            for (var choice : keys.getAsJsonObject(entry.getKey()).getAsJsonArray("ingredient")) {
                assertEquals("gt6modern:form_" + form, choice.getAsJsonObject().get("items").getAsString());
                assertTrue(actual.add(choice.getAsJsonObject().getAsJsonObject("components").get("gt6modern:material_id").getAsString()));
            }
            assertFalse(expected.isEmpty());
            assertEquals(expected, actual);
        }
        assertEquals("gt6modern:machine/basic_processing/20201", recipe.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
        assertEquals("1406", recipe.getAsJsonObject("source").get("legacyLines").getAsString());
    }

    @Test void carbideBladeAndInvarExtruderUseExactSourceParts(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder = root.resolve("data/gt6modern/recipe/b02");
        var blade = read(folder, "tungsten_carbide_buzzsaw_blade");
        assertEquals(List.of("wPh", "P P", "fPx"), rows(blade));
        assertFalse(blade.get("mirrored").getAsBoolean());
        assertEquals(5, blade.getAsJsonObject("key").size());
        assertToolBinding(blade, "w", "craftingToolWrench");
        assertToolBinding(blade, "h", "craftingToolHardHammer");
        assertToolBinding(blade, "f", "craftingToolFile");
        assertToolBinding(blade, "x", "craftingToolWireCutter");
        assertFormMaterial(blade, "P", "plate", "tungsten_carbide");
        assertEquals("gt6modern:form_tool_head_buzz_saw", blade.getAsJsonObject("result").get("id").getAsString());
        assertEquals("gt6modern:tungsten_carbide", blade.getAsJsonObject("result").getAsJsonObject("components")
            .get("gt6modern:material_id").getAsString());
        assertEquals("146", blade.getAsJsonObject("source").get("legacyLines").getAsString());

        var extruder = read(folder, "mv_extruder_20202");
        assertEquals(List.of("GPw", "PMS", "GPD"), rows(extruder));
        assertFalse(extruder.get("mirrored").getAsBoolean());
        assertEquals(6, extruder.getAsJsonObject("key").size());
        assertToolBinding(extruder, "w", "craftingToolWrench");
        assertFormMaterial(extruder, "G", "gear_gt", "invar");
        assertFormMaterial(extruder, "P", "plate_double", "tungsten_carbide");
        assertFormMaterial(extruder, "M", "casing_machine_double", "invar");
        assertFormMaterial(extruder, "S", "tool_head_buzz_saw", "tungsten_carbide");
        var sawKeys = read(folder, "bronze_buzzsaw_20061").getAsJsonObject("key");
        assertEquals(sawKeys.getAsJsonObject("D"), extruder.getAsJsonObject("key").getAsJsonObject("D"));
        assertFalse(sawKeys.getAsJsonObject("G").toString().contains("tungsten_carbide"));
        assertEquals("gt6modern:machine/basic_processing/20202", extruder.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1, extruder.getAsJsonObject("result").get("count").getAsInt());
        assertEquals("1407", extruder.getAsJsonObject("source").get("legacyLines").getAsString());
    }

    private static void assertFormMaterial(com.google.gson.JsonObject recipe, String key, String form, String material) {
        var ingredient = ingredient(recipe, key);
        assertEquals("gt6modern:form_" + form, ingredient.get("items").getAsString());
        assertEquals("gt6modern:" + material, ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
    }

    @Test void bronzeRollingMillRetainsSourcePatternAndMaterials(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var recipe = read(root.resolve("data/gt6modern/recipe/b02"), "bronze_rolling_mill_20111");
        assertEquals(List.of("Gh", "M ", "Gw"), rows(recipe));
        assertFalse(recipe.get("mirrored").getAsBoolean());
        var keys = recipe.getAsJsonObject("key");
        assertEquals(4, keys.size());
        String[][] forms = {{"G", "gear_gt"}, {"M", "casing_machine_double"}};
        for (var form : forms) {
            var ingredient = keys.getAsJsonObject(form[0]).getAsJsonObject("ingredient");
            assertEquals("gt6modern:form_" + form[1], ingredient.get("items").getAsString());
            assertEquals("gt6modern:bronze", ingredient.getAsJsonObject("components")
                .get("gt6modern:material_id").getAsString());
        }
        assertEquals("craftingToolWrench", keys.getAsJsonObject("w").get("tool").getAsString());
        assertEquals("craftingToolHardHammer", keys.getAsJsonObject("h").get("tool").getAsString());
        assertEquals("gt6modern:machine/basic_processing/20111", recipe.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
        assertEquals("1349", recipe.getAsJsonObject("source").get("legacyLines").getAsString());
    }

    @Test void bronzeWiremillRetainsSourcePatternAndMaterials(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var recipe = read(root.resolve("data/gt6modern/recipe/b02"), "bronze_wiremill_20151");
        assertEquals(List.of("SGS", "wMh"), rows(recipe));
        assertFalse(recipe.get("mirrored").getAsBoolean());
        var keys = recipe.getAsJsonObject("key");
        assertEquals(5, keys.size());
        String[][] forms = {{"S", "gear_gt_small"}, {"G", "gear_gt"}, {"M", "casing_machine"}};
        for (var form : forms) {
            var ingredient = keys.getAsJsonObject(form[0]).getAsJsonObject("ingredient");
            assertEquals("gt6modern:form_" + form[1], ingredient.get("items").getAsString());
            assertEquals("gt6modern:bronze", ingredient.getAsJsonObject("components")
                .get("gt6modern:material_id").getAsString());
        }
        assertEquals("craftingToolWrench", keys.getAsJsonObject("w").get("tool").getAsString());
        assertEquals("craftingToolHardHammer", keys.getAsJsonObject("h").get("tool").getAsString());
        assertEquals("gt6modern:machine/basic_processing/20151", recipe.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
        assertEquals("1373", recipe.getAsJsonObject("source").get("legacyLines").getAsString());
    }

    @Test void lvCannerPreservesSourceBindings(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var recipe = read(root.resolve("data/gt6modern/recipe/b02"), "lv_canner_20161");
        assertEquals(List.of("wPh", "XMX", "CPW"), rows(recipe));
        assertFalse(recipe.get("mirrored").getAsBoolean());
        var keys = recipe.getAsJsonObject("key");
        assertEquals(7, keys.size());
        assertEquals("gt6modern:transport/electric_cable/28066", keys.getAsJsonObject("W").getAsJsonObject("ingredient").get("item").getAsString());
        assertEquals("gt6modern:transport/fluid_pipe/26160", keys.getAsJsonObject("P").getAsJsonObject("ingredient").get("item").getAsString());
        assertEquals("gt6modern:standalone_multi_item_technological_12021", keys.getAsJsonObject("X").getAsJsonObject("ingredient").get("item").getAsString());
        assertEquals("gt6modern:circuit1", keys.getAsJsonObject("C").getAsJsonObject("ingredient").get("tag").getAsString());
        assertEquals("craftingToolWrench", keys.getAsJsonObject("w").get("tool").getAsString());
        assertEquals("craftingToolHardHammer", keys.getAsJsonObject("h").get("tool").getAsString());
        var casing = keys.getAsJsonObject("M").getAsJsonObject("ingredient");
        assertEquals("gt6modern:form_casing_machine", casing.get("items").getAsString());
        assertEquals("gt6modern:steel_galvanized", casing.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        assertEquals("gt6modern:machine/basic_processing/20161", recipe.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
        assertEquals("1379", recipe.getAsJsonObject("source").get("legacyLines").getAsString());
    }
    @Test void tierTwoPressCannerAndWelderMatchPinnedShapesAndReachableParts(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder = root.resolve("data/gt6modern/recipe/b02");
        var press = read(folder, "steel_press_20232");
        var canner = read(folder, "mv_canner_20162");
        var welder = read(folder, "mv_laser_welder_20332");
        assertTierTwo(press, 20232, 1426, List.of("RS", "PM", "Pw"));
        assertTierTwo(canner, 20162, 1380, List.of("wPh", "XMX", "CPW"));
        assertTierTwo(welder, 20332, 1491, List.of("TLT", "GPG", "CMC"));
        var pressKeys = press.getAsJsonObject("key");
        for (var entry : java.util.Map.of("R","stick","S","spring","P","plate_double","M","casing_machine").entrySet()) {
            var actual = new java.util.HashSet<String>();
            for (var variant : pressKeys.getAsJsonObject(entry.getKey()).getAsJsonArray("ingredient")) {
                var ingredient = variant.getAsJsonObject();
                assertEquals("gt6modern:form_" + entry.getValue(), ingredient.get("items").getAsString());
                assertTrue(actual.add(ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString()));
            }
            assertEquals(java.util.Set.of("gt6modern:steel","gt6modern:knightmetal","gt6modern:meteoric_steel"), actual);
        }
        assertToolBinding(press,"w","craftingToolWrench");
        assertToolBinding(canner,"w","craftingToolWrench");
        assertToolBinding(canner,"h","craftingToolHardHammer");
        var ck = canner.getAsJsonObject("key");
        assertEquals("gt6modern:transport/fluid_pipe/26161", ck.getAsJsonObject("P").getAsJsonObject("ingredient").get("item").getAsString());
        assertEquals("gt6modern:standalone_multi_item_technological_12022", ck.getAsJsonObject("X").getAsJsonObject("ingredient").get("item").getAsString());
        assertEquals("gt6modern:circuit2", ck.getAsJsonObject("C").getAsJsonObject("ingredient").get("tag").getAsString());
        assertEquals(java.util.Set.of("gt6modern:transport/electric_cable/28366","gt6modern:transport/electric_cable/28416"),
            ck.getAsJsonObject("W").getAsJsonArray("ingredient").asList().stream()
                .map(e->e.getAsJsonObject().get("item").getAsString()).collect(java.util.stream.Collectors.toSet()));
        assertEquals(2,ck.getAsJsonObject("W").getAsJsonArray("ingredient").size());
        assertAluminiumPart(ck,"M","casing_machine");
        var wk=welder.getAsJsonObject("key");
        assertAluminiumPart(wk,"M","casing_machine");
        assertAluminiumPart(wk,"T","screw");
        assertAluminiumPart(wk,"G","gear_gt_small");
        assertEquals("gt6modern:circuit2",wk.getAsJsonObject("C").getAsJsonObject("ingredient").get("tag").getAsString());
        var lv=read(folder,"lv_laser_welder_20331").getAsJsonObject("key");
        assertEquals(lv.get("L"),wk.get("L"));
        assertEquals(lv.get("P"),wk.get("P"));
    }
    private static void assertTierTwo(JsonObject recipe,int id,int line,List<String> shape) {
        assertEquals(shape,rows(recipe));
        assertFalse(recipe.get("mirrored").getAsBoolean());
        assertEquals("gt6modern:machine/basic_processing/"+id,recipe.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1,recipe.getAsJsonObject("result").get("count").getAsInt());
        assertEquals(Integer.toString(line),recipe.getAsJsonObject("source").get("legacyLines").getAsString());
        assertEquals(String.join("",shape).chars().distinct().count(),recipe.getAsJsonObject("key").size());
    }
    private static void assertAluminiumPart(JsonObject keys,String symbol,String form) {
        var part=keys.getAsJsonObject(symbol).getAsJsonObject("ingredient");
        assertEquals("gt6modern:form_"+form,part.get("items").getAsString());
        assertEquals("gt6modern:aluminium",part.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
    }

    @Test void elevenTitaniumCoreMachinesKeepExactSourceShapesAndPaidBindings(@TempDir Path root) throws Exception {
        assertCoreTierBindings(root,"titanium","steel",0);
    }

    @Test void elevenTungstensteelCoreMachinesKeepExactSourceShapesAndPaidBindings(@TempDir Path root) throws Exception {
        assertCoreTierBindings(root,"tungstensteel","titanium",1);
    }

    private static void assertCoreTierBindings(Path root,String tier,String lower,int offset) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b02");
        int[] ids={20013,20023,20043,20053,20063,20103,20113,20123,20133,20143,20153};
        int[] lines={1296,1302,1308,1314,1320,1345,1351,1357,1363,1369,1375};
        String[] names={"shredder","crusher","lathe","sifter","buzzsaw","compressor","rolling_mill",
            "roll_bender","roll_former","cluster_mill","wiremill"};
        var shapes=List.of(List.of("GDG","hMw"),List.of("DMD","hSw"),List.of("TDS","dMG"),
            List.of("WxW","RMR","SwS"),List.of("DGS","wMS"),List.of("PPR","wMS"),List.of("Gh","M ","Gw"),
            List.of("wS ","GMG"," Sh"),List.of("wG ","GMG"," Gh"),List.of("SSS","wGh","SMS"),List.of("SGS","wMh"));
        var expected=List.of(
            java.util.Map.of("G","gear_gt","M","casing_machine_double"),
            java.util.Map.of("M","casing_machine_double","S","spring"),
            java.util.Map.of("T","screw","S","gear_gt_small","M","casing_machine_double","G","gear_gt"),
            java.util.Map.of("W","wire_fine","R","stick","M","casing_machine_double","S","spring"),
            java.util.Map.of("S","gear_gt_small","M","casing_machine_double"),
            java.util.Map.of("P","plate_quintuple","R","stick","M","casing_machine_double","S","spring"),
            java.util.Map.of("G","gear_gt","M","casing_machine_double"),
            java.util.Map.of("G","gear_gt","S","gear_gt_small","M","casing_machine_double"),
            java.util.Map.of("G","gear_gt","M","casing_machine_double"),
            java.util.Map.of("G","gear_gt","S","gear_gt_small","M","casing_machine_quadruple"),
            java.util.Map.of("G","gear_gt","S","gear_gt_small","M","casing_machine"));
        for(int i=0;i<ids.length;i++){
            int id=ids[i]+offset;
            var j=read(folder,tier+"_"+names[i]+"_"+id);
            var previous=read(folder,lower+"_"+names[i]+"_"+(id-1));
            assertEquals(shapes.get(i),rows(j));
            assertFalse(j.get("mirrored").getAsBoolean());
            assertEquals(Integer.toString(lines[i]+offset),j.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("gt6modern:machine/basic_processing/"+id,j.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,j.getAsJsonObject("result").get("count").getAsInt());
            var keys=j.getAsJsonObject("key");var prior=previous.getAsJsonObject("key");
            assertEquals(prior.keySet(),keys.keySet());
            for(var key:keys.keySet()){
                if(expected.get(i).containsKey(key)){
                    var part=keys.getAsJsonObject(key).getAsJsonObject("ingredient");
                    assertEquals("gt6modern:form_"+expected.get(i).get(key),part.get("items").getAsString());
                    assertEquals("gt6modern:"+tier,part.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
                }else assertEquals(prior.get(key),keys.get(key),"source tool/Diamond/Cobalt Brass changed "+id+" "+key);
            }
        }
    }

    @Test void fourTitaniumFinishingWashMachinesKeepExactSourceShapesAndPaidBindings(@TempDir Path root) throws Exception {
        verifyFinishingWashMachines(root,"titanium","steel",0,26163);
    }

    @Test void fourTungstensteelFinishingWashMachinesKeepExactSourceShapesAndPaidBindings(@TempDir Path root) throws Exception {
        verifyFinishingWashMachines(root,"tungstensteel","titanium",1,26164);
    }

    private static void verifyFinishingWashMachines(Path root,String tier,String previous,int offset,int pipeId) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b02");
        int[] ids={20083+offset,20293+offset,20513+offset,20553+offset};
        int[] lines={1332+offset,1466+offset,1591+offset,1617+offset};
        String[] names={"centrifuge","sluice","sanding_machine","pressure_washer"};
        var shapes=List.of(List.of("Gw","SM","Gh"),List.of("PPP","RGR","GMG"),
            List.of("SGS","XXX","wMh"),List.of("RPG","wMG"));
        var expected=List.of(
            java.util.Map.of("G","gear_gt","M","casing_machine_double","S","stick_long"),
            java.util.Map.of("M","casing_machine_double","R","rotor","G","gear_gt","P","plate_double"),
            java.util.Map.of("S","gear_gt_small","G","gear_gt","M","casing_machine_double"),
            java.util.Map.of("G","gear_gt_small","M","casing_machine"));
        for(int i=0;i<ids.length;i++){
            var j=read(folder,tier+"_"+names[i]+"_"+ids[i]);
            var lower=read(folder,previous+"_"+names[i]+"_"+(ids[i]-1));
            assertEquals(shapes.get(i),rows(j));
            assertFalse(j.get("mirrored").getAsBoolean());
            assertEquals(Integer.toString(lines[i]),j.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("gt6modern:machine/basic_processing/"+ids[i],j.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,j.getAsJsonObject("result").get("count").getAsInt());
            var keys=j.getAsJsonObject("key");var prior=lower.getAsJsonObject("key");
            assertEquals(prior.keySet(),keys.keySet());
            for(var key:keys.keySet()){
                if(expected.get(i).containsKey(key)){
                    var part=keys.getAsJsonObject(key).getAsJsonObject("ingredient");
                    assertEquals("gt6modern:form_"+expected.get(i).get(key),part.get("items").getAsString());
                    assertEquals("gt6modern:"+tier,part.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
                    if(offset==1)assertNotEquals(prior.get(key),keys.get(key),"wrong Ti component "+ids[i]+" "+key);
                }else if(i==3 && key.equals("P")) {
                    assertEquals("gt6modern:transport/fluid_pipe/"+pipeId,
                        keys.getAsJsonObject("P").getAsJsonObject("ingredient").get("item").getAsString());
                    if(offset==1){
                        assertNotEquals(prior.get(key),keys.get(key),"wrong Ti large pipe");
                        assertNotEquals("gt6modern:transport/fluid_pipe/26144",
                            keys.getAsJsonObject("P").getAsJsonObject("ingredient").get("item").getAsString());
                    }
                }else {
                    assertEquals(prior.get(key),keys.get(key),"source tool/sandstone/StainlessSteel rotor changed "+ids[i]+" "+key);
                    if(offset==1&&i==3&&key.equals("R")){
                        var rotor=keys.getAsJsonObject("R").getAsJsonObject("ingredient");
                        assertEquals("gt6modern:stainless_steel",rotor.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
                    }
                }
            }
        }
    }

    @Test void fourSqueezerTiersKeepExactSourceBindingsAndWrenchPayment(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b02");
        var tiers=List.of("bronze","steel","titanium","tungstensteel");
        var forms=java.util.Map.of("R","stick","S","spring","P","plate_triple","M","casing_machine_double");
        var registry=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        for(int i=0;i<tiers.size();i++){
            String tier=tiers.get(i);int id=20071+i;
            var j=read(folder,tier+"_squeezer_"+id);
            assertEquals(List.of("RS","PM","Pw"),rows(j));
            assertFalse(j.get("mirrored").getAsBoolean());
            assertEquals(Integer.toString(1324+i),j.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("gt6modern:machine/basic_processing/"+id,j.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,j.getAsJsonObject("result").get("count").getAsInt());
            var keys=j.getAsJsonObject("key");
            assertEquals(java.util.Set.of("R","S","P","M","w"),keys.keySet());
            assertEquals("craftingToolWrench",keys.getAsJsonObject("w").get("tool").getAsString());
            var members=i==1?java.util.Set.of("steel","knightmetal","meteoric_steel"):java.util.Set.of(tier);
            for(var f:forms.entrySet()){
                var binding=keys.getAsJsonObject(f.getKey()).get("ingredient");
                var entries=binding.isJsonArray()?binding.getAsJsonArray().asList():List.of(binding);
                assertEquals(members,entries.stream().map(e->e.getAsJsonObject().getAsJsonObject("components")
                    .get("gt6modern:material_id").getAsString().substring("gt6modern:".length()))
                    .collect(java.util.stream.Collectors.toSet()));
                for(var e:entries)assertEquals("gt6modern:form_"+f.getValue(),e.getAsJsonObject().get("items").getAsString());
            }
            var recipe=new SourceCraftingRecipe.Serializer().codec().codec().parse(registry.createSerializationContext(JsonOps.INSTANCE),j).getOrThrow();
            var examples=new java.util.ArrayList<List<String>>();
            for(String member:members)examples.add(java.util.Collections.nCopies(5,member));
            if(i==1)examples.add(List.of("steel","knightmetal","meteoric_steel","knightmetal","steel"));
            for(var material:examples){
                var wrench=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_wrench")));
                var state=new ToolItemState(1,MaterialId.gt6Modern("steel"),MaterialId.gt6Modern("steel"),100000,5000,0,0,0,"wrench");
                ToolItemStateAdapter.write(wrench,state);
                var grid=List.of(squeezerForm(material.get(0),"stick"),squeezerForm(material.get(1),"spring"),
                    squeezerForm(material.get(2),"plate_triple"),squeezerForm(material.get(3),"casing_machine_double"),
                    squeezerForm(material.get(4),"plate_triple"),wrench);
                assertTrue(grid.stream().noneMatch(ItemStack::isEmpty),"physical registered source grid "+id);
                var snapshots=grid.stream().map(ItemStack::copy).toList();
                var input=CraftingInput.of(2,3,grid);
                assertTrue(recipe.matches(input,null),"source legal tier/group "+id+" "+material);
                assertEquals("gt6modern:machine/basic_processing/"+id,BuiltInRegistries.ITEM.getKey(recipe.assemble(input,registry).getItem()).toString());
                var remainders=recipe.getRemainingItems(input);
                assertEquals(state.use(800,true).orElseThrow(),ToolItemStateAdapter.read(remainders.get(5)).orElseThrow());
                for(int k=0;k<6;k++){assertTrue(ItemStack.matches(snapshots.get(k),grid.get(k)));if(k!=5)assertTrue(remainders.get(k).isEmpty());}
                String wrongTier=i==0?"steel":"bronze";
                var wrongs=java.util.Map.of(0,squeezerForm(wrongTier,"stick"),1,squeezerForm(wrongTier,"spring"),
                    2,squeezerForm(tier,"plate_double"),3,squeezerForm(wrongTier,"casing_machine_double"),
                    5,new ItemStack(Items.STICK));
                for(var wrong:wrongs.entrySet()){
                    var altered=new java.util.ArrayList<>(grid);altered.set(wrong.getKey(),wrong.getValue());
                    var invalid=CraftingInput.of(2,3,altered);
                    assertFalse(recipe.matches(invalid,null),"wrong source component "+id+" "+wrong.getKey());
                    assertTrue(recipe.assemble(invalid,registry).isEmpty());
                    assertTrue(recipe.getRemainingItems(invalid).stream().allMatch(ItemStack::isEmpty));
                }
            }
        }
    }

    @Test void fourDryerSourceRecipesKeepExactTwelveLegalAndFortyWrongGrids(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b02");
        var tiers=List.of("steel","invar","titanium","tungsten_carbide");
        int[] pipes={26142,26402,26182,26242};
        var registry=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        int legal=0,negative=0;
        for(int i=0;i<tiers.size();i++){
            String tier=tiers.get(i);int id=20311+i,pipe=pipes[i];
            var j=read(folder,tier+"_dryer_"+id);
            var members=i==0?List.of("steel","knightmetal","meteoric_steel"):List.of(tier);
            var copper=List.of("copper","annealed_copper");
            assertEightRowHeader(j,id,1477+i,List.of("wPh","BMB","BCB"));
            var keys=j.getAsJsonObject("key");
            assertEquals(java.util.Set.of("w","P","h","B","M","C"),keys.keySet());
            assertEquals("gt6modern:transport/fluid_pipe/"+pipe,keys.getAsJsonObject("P").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("minecraft:bricks",keys.getAsJsonObject("B").getAsJsonObject("ingredient").get("item").getAsString());
            assertEightRowMembers(keys,"M","casing_machine",members);
            assertEightRowMembers(keys,"C","plate_double",copper);
            assertEquals("craftingToolWrench",keys.getAsJsonObject("w").get("tool").getAsString());
            assertEquals("craftingToolHardHammer",keys.getAsJsonObject("h").get("tool").getAsString());
            var recipe=new SourceCraftingRecipe.Serializer().codec().codec().parse(registry.createSerializationContext(JsonOps.INSTANCE),j).getOrThrow();
            for(String casing:members)for(String cu:copper){
                assertEightRowPaid(recipe,registry,id,dryerGrid(casing,cu,pipe),java.util.Map.of(0,800,2,400));legal++;
            }
            var canonical=dryerGrid(tier,"copper",pipe);
            var wrongs=List.of(new EightRowWrong(1,physicalPipe(pipe-1)),new EightRowWrong(1,physicalPipe(pipe+1)),
                new EightRowWrong(1,physicalPipe(26122)),new EightRowWrong(4,squeezerForm("bronze","casing_machine")),
                new EightRowWrong(4,squeezerForm(tier,"casing_machine_double")),new EightRowWrong(7,squeezerForm("copper","plate")),
                new EightRowWrong(7,squeezerForm("bronze","plate_double")),new EightRowWrong(0,eightRowTool("screwdriver")),
                new EightRowWrong(2,eightRowTool("screwdriver")),new EightRowWrong(3,new ItemStack(Items.STONE)));
            for(var wrong:wrongs){assertEightRowRejected(recipe,registry,canonical,wrong);negative++;}
        }
        assertEquals(12,legal);assertEquals(40,negative);
    }

    @Test void fourMechanicalMixerSourceRecipesKeepExactTwelveLegalAndTwentyFourWrongGrids(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b02");
        var tiers=List.of("bronze","steel","titanium","tungstensteel");
        var plates=List.of("plate","plate_double","plate_triple","plate_quadruple");
        var registry=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        int legal=0,negative=0;
        for(int i=0;i<tiers.size();i++){
            String tier=tiers.get(i),plate=plates.get(i);int id=20181+i;
            var members=i==1?List.of("steel","knightmetal","meteoric_steel"):List.of(tier);
            var j=read(folder,tier+"_mixer_"+id);
            assertEightRowHeader(j,id,1392+i,List.of("PMP","PRP","hSw"));
            var keys=j.getAsJsonObject("key");
            assertEquals(java.util.Set.of("P","M","R","h","S","w"),keys.keySet());
            assertEightRowMembers(keys,"M","casing_machine",members);assertEightRowMembers(keys,"S","stick",members);
            assertEightRowMembers(keys,"R","rotor",List.of("stainless_steel"));
            assertEightRowMembers(keys,"P",plate,List.of("stainless_steel"));
            assertEquals("craftingToolWrench",keys.getAsJsonObject("w").get("tool").getAsString());
            assertEquals("craftingToolHardHammer",keys.getAsJsonObject("h").get("tool").getAsString());
            var recipe=new SourceCraftingRecipe.Serializer().codec().codec().parse(registry.createSerializationContext(JsonOps.INSTANCE),j).getOrThrow();
            for(String casing:members)for(String rod:members){
                assertEightRowPaid(recipe,registry,id,mixerGrid(casing,rod,plate),java.util.Map.of(6,400,8,800));legal++;
            }
            String wrongMetal=i==0?"steel":"bronze",wrongPlate=i==0?"plate_double":"plate";
            var canonical=mixerGrid(tier,tier,plate);
            var wrongs=List.of(new EightRowWrong(0,squeezerForm("stainless_steel",wrongPlate)),new EightRowWrong(4,squeezerForm("bronze","rotor")),
                new EightRowWrong(1,squeezerForm(wrongMetal,"casing_machine")),new EightRowWrong(7,squeezerForm(wrongMetal,"stick")),
                new EightRowWrong(6,eightRowTool("screwdriver")),new EightRowWrong(8,eightRowTool("screwdriver")));
            for(var wrong:wrongs){assertEightRowRejected(recipe,registry,canonical,wrong);negative++;}
        }
        assertEquals(12,legal);assertEquals(24,negative);
    }

    @Test void threeHigherOvensKeepExactSixLegalTwentyOneWrongAndSteelControl(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b02");
        var registry=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var tiers=List.of("invar","titanium","tungsten_carbide");
        var copper=List.of("copper","annealed_copper");
        var control=decodeAcquisition(read(folder,"lv_steel_oven_20001"),registry);
        assertSourceGridPaid(control,registry,20001,3,2,ovenGrid("steel","copper"),java.util.Map.of(0,800,2,400));
        int legal=0,wrongCount=0;
        for(int i=0;i<tiers.size();i++){
            String tier=tiers.get(i);int id=20002+i;
            var j=read(folder,tier+"_oven_"+id);
            assertEightRowHeader(j,id,1289+i,List.of("wMh","BCB"));
            var keys=j.getAsJsonObject("key");
            assertEquals(java.util.Set.of("w","M","h","B","C"),keys.keySet());
            assertEightRowMembers(keys,"M","casing_machine",List.of(tier));
            assertEightRowMembers(keys,"C","plate_double",copper);
            assertEquals("minecraft:bricks",keys.getAsJsonObject("B").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("craftingToolWrench",keys.getAsJsonObject("w").get("tool").getAsString());
            assertEquals("craftingToolHardHammer",keys.getAsJsonObject("h").get("tool").getAsString());
            var recipe=decodeAcquisition(j,registry);
            for(String cu:copper){assertSourceGridPaid(recipe,registry,id,3,2,ovenGrid(tier,cu),java.util.Map.of(0,800,2,400));legal++;}
            var grid=ovenGrid(tier,"copper");
            var wrongs=List.of(new EightRowWrong(1,squeezerForm("bronze","casing_machine")),
                new EightRowWrong(1,squeezerForm(tier,"casing_machine_double")),new EightRowWrong(4,squeezerForm("copper","plate")),
                new EightRowWrong(4,squeezerForm("bronze","plate_double")),new EightRowWrong(3,new ItemStack(Items.STONE)),
                new EightRowWrong(0,eightRowTool("screwdriver")),new EightRowWrong(2,eightRowTool("screwdriver")));
            for(var wrong:wrongs){assertSourceGridRejected(recipe,registry,3,2,grid,wrong);wrongCount++;}
        }
        assertEquals(6,legal);assertEquals(21,wrongCount);
    }

    @Test void twoHigherPressesKeepExactTwoLegalFourteenWrongAndBronzeControl(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b02");
        var registry=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var tiers=List.of("titanium","tungstensteel");
        var control=decodeAcquisition(read(folder,"bronze_press_20231"),registry);
        assertSourceGridPaid(control,registry,20231,2,3,pressGrid("bronze"),java.util.Map.of(5,800));
        int legal=0,wrongCount=0;
        for(int i=0;i<tiers.size();i++){
            String tier=tiers.get(i);int id=20233+i;
            var j=read(folder,tier+"_press_"+id);
            assertEightRowHeader(j,id,1427+i,List.of("RS","PM","Pw"));
            var keys=j.getAsJsonObject("key");
            assertEquals(java.util.Set.of("R","S","P","M","w"),keys.keySet());
            for(var entry:java.util.Map.of("R","stick","S","spring","P","plate_double","M","casing_machine").entrySet())
                assertEightRowMembers(keys,entry.getKey(),entry.getValue(),List.of(tier));
            assertEquals("craftingToolWrench",keys.getAsJsonObject("w").get("tool").getAsString());
            var recipe=decodeAcquisition(j,registry);var grid=pressGrid(tier);
            assertSourceGridPaid(recipe,registry,id,2,3,grid,java.util.Map.of(5,800));legal++;
            var wrongs=List.of(new EightRowWrong(0,squeezerForm("bronze","stick")),new EightRowWrong(1,squeezerForm("bronze","spring")),
                new EightRowWrong(3,squeezerForm("bronze","casing_machine")),new EightRowWrong(2,squeezerForm("bronze","plate_double")),
                new EightRowWrong(2,squeezerForm(tier,"plate")),new EightRowWrong(3,squeezerForm(tier,"casing_machine_double")),
                new EightRowWrong(5,eightRowTool("screwdriver")));
            for(var wrong:wrongs){assertSourceGridRejected(recipe,registry,2,3,grid,wrong);wrongCount++;}
        }
        assertEquals(2,legal);assertEquals(14,wrongCount);
    }

    @Test void twoHigherExtrudersKeepExactTwentyFourLegalSixteenWrongAndMvControl(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b02");
        var registry=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var tiers=List.of("titanium","tungsten_carbide");
        var plates=List.of("plate_triple","plate_quadruple");
        var diamonds=List.of("diamond","blue_diamond","green_diamond","purple_diamond","red_diamond","yellow_diamond","pink_diamond",
            "diamond_industrial","mana_diamond","elven_dragonstone","gravitite","diamantine");
        var control=decodeAcquisition(read(folder,"mv_extruder_20202"),registry);
        assertEightRowPaid(control,registry,20202,extruderGrid("invar","plate_double","diamond"),java.util.Map.of(2,800));
        int legal=0,wrongCount=0;
        for(int i=0;i<tiers.size();i++){
            String tier=tiers.get(i),plate=plates.get(i);int id=20203+i;
            var j=read(folder,tier+"_extruder_"+id);
            assertEightRowHeader(j,id,1408+i,List.of("GPw","PMS","GPD"));
            var keys=j.getAsJsonObject("key");
            assertEquals(java.util.Set.of("G","P","w","M","S","D"),keys.keySet());
            assertEightRowMembers(keys,"G","gear_gt",List.of(tier));
            assertEightRowMembers(keys,"M","casing_machine_double",List.of(tier));
            assertEightRowMembers(keys,"P",plate,List.of("tungsten_carbide"));
            assertEightRowMembers(keys,"S","tool_head_buzz_saw",List.of("tungsten_carbide"));
            assertEightRowMembers(keys,"D","dust",diamonds);
            assertEquals("craftingToolWrench",keys.getAsJsonObject("w").get("tool").getAsString());
            var recipe=decodeAcquisition(j,registry);
            for(String diamond:diamonds){assertEightRowPaid(recipe,registry,id,extruderGrid(tier,plate,diamond),java.util.Map.of(2,800));legal++;}
            var grid=extruderGrid(tier,plate,"diamond");
            var wrongs=List.of(new EightRowWrong(0,squeezerForm("bronze","gear_gt")),
                new EightRowWrong(4,squeezerForm("bronze","casing_machine_double")),new EightRowWrong(4,squeezerForm(tier,"casing_machine")),
                new EightRowWrong(1,squeezerForm("tungsten_carbide","plate_double")),new EightRowWrong(1,squeezerForm("steel",plate)),
                new EightRowWrong(5,squeezerForm("steel","tool_head_buzz_saw")),new EightRowWrong(8,squeezerForm("quartzite","dust")),
                new EightRowWrong(2,eightRowTool("screwdriver")));
            for(var wrong:wrongs){assertEightRowRejected(recipe,registry,grid,wrong);wrongCount++;}
        }
        assertEquals(24,legal);assertEquals(16,wrongCount);
    }

    @Test void fourLoomsMatchAll2190IndependentSourceGridsAndReject32Wrong(@TempDir Path root) throws Exception {
        assertLoomLaminatorGrids(root,true);
    }

    @Test void fourLaminatorsMatchAll4380IndependentSourceGridsAndReject36Wrong(@TempDir Path root) throws Exception {
        assertLoomLaminatorGrids(root,false);
    }

    private static void assertLoomLaminatorGrids(Path root,boolean loom) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b02");
        var registry=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var tiers=loom?List.of("bronze","steel","titanium","tungstensteel"):List.of("steel","invar","titanium","tungsten_carbide");
        var steel=List.of("steel","knightmetal","meteoric_steel");
        var copper=loom?List.of("not_applicable"):List.of("copper","annealed_copper");
        String rod=loom?"stick_long":"stick",gear=loom?"gear_gt":"gear_gt_small";
        int legal=0,negative=0;
        for(int i=0;i<tiers.size();i++){
            String tier=tiers.get(i);int id=(loom?20211:20391)+i;
            var members=tier.equals("steel")?steel:List.of(tier);
            var j=read(folder,tier+(loom?"_loom_":"_laminator_")+id);
            assertEightRowHeader(j,id,(loom?1412:1532)+i,loom?List.of("ShS","GMG","SwS"):List.of("SwS","GMG","SCS"));
            var keys=j.getAsJsonObject("key");
            assertEquals(loom?java.util.Set.of("S","G","M","h","w"):java.util.Set.of("S","G","M","w","C"),keys.keySet());
            assertEightRowMembers(keys,"S",rod,members);
            assertEightRowMembers(keys,"G",gear,members);
            assertEightRowMembers(keys,"M","casing_machine",members);
            assertEquals("craftingToolWrench",keys.getAsJsonObject("w").get("tool").getAsString());
            if(loom)assertEquals("craftingToolHardHammer",keys.getAsJsonObject("h").get("tool").getAsString());
            else assertEightRowMembers(keys,"C","plate_double",copper);
            var recipe=decodeAcquisition(j,registry);
            int combinations=tier.equals("steel")?2187:1;
            for(String cu:copper)for(int n=0;n<combinations;n++){
                int value=n;var own=new java.util.ArrayList<String>();
                for(int slot=0;slot<7;slot++){own.add(members.get(value%members.size()));value/=members.size();}
                assertEightRowPaid(recipe,registry,id,loomLaminatorGrid(loom,own,cu),loom?java.util.Map.of(1,400,7,800):java.util.Map.of(1,800));
                legal++;
            }
            var grid=loomLaminatorGrid(loom,java.util.Collections.nCopies(7,tier),copper.getFirst());
            String wrong=tier.equals("bronze")?"steel":"bronze";
            var wrongs=new java.util.ArrayList<>(List.of(
                new EightRowWrong(0,squeezerForm(wrong,rod)),
                new EightRowWrong(0,squeezerForm(tier,loom?"stick":"stick_long")),
                new EightRowWrong(3,squeezerForm(wrong,gear)),
                new EightRowWrong(3,squeezerForm(tier,loom?"gear_gt_small":"gear_gt")),
                new EightRowWrong(4,squeezerForm(wrong,"casing_machine")),
                new EightRowWrong(4,squeezerForm(tier,"casing_machine_double")),
                new EightRowWrong(1,eightRowTool("screwdriver"))));
            if(loom)wrongs.add(new EightRowWrong(7,eightRowTool("screwdriver")));
            else {
                wrongs.add(new EightRowWrong(7,squeezerForm("copper","plate")));
                wrongs.add(new EightRowWrong(7,squeezerForm("bronze","plate_double")));
            }
            for(var bad:wrongs){assertEightRowRejected(recipe,registry,grid,bad);negative++;}
        }
        assertEquals(loom?2190:4380,legal);
        assertEquals(loom?32:36,negative);
    }

    private static List<ItemStack> loomLaminatorGrid(boolean loom,List<String> own,String copper) {
        String rod=loom?"stick_long":"stick",gear=loom?"gear_gt":"gear_gt_small";
        return List.of(squeezerForm(own.get(0),rod),eightRowTool(loom?"hardhammer":"wrench"),squeezerForm(own.get(1),rod),
            squeezerForm(own.get(2),gear),squeezerForm(own.get(3),"casing_machine"),squeezerForm(own.get(4),gear),
            squeezerForm(own.get(5),rod),loom?eightRowTool("wrench"):squeezerForm(copper,"plate_double"),squeezerForm(own.get(6),rod));
    }

    @Test void fivePolarizersKeepExactFixedLegalGridsAndFortyWrong(@TempDir Path root) throws Exception {
        assertMagneticMachineGrids(root,true);
    }

    @Test void fiveMagneticSeparatorsKeepExactFixedLegalGridsAndFortyWrong(@TempDir Path root) throws Exception {
        assertMagneticMachineGrids(root,false);
    }

    private static void assertMagneticMachineGrids(Path root,boolean polarizer) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b02");
        var registry=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var tiers=List.of("steel_galvanized","aluminium","stainless_steel","chromium","titanium");
        int legal=0,negative=0;
        for(int i=0;i<tiers.size();i++){
            String tier=tiers.get(i);int id=(polarizer?20221:20301)+i;
            var j=read(folder,tier+(polarizer?"_polarizer_":"_magnetic_separator_")+id);
            assertEightRowHeader(j,id,(polarizer?1418:1470)+i,polarizer?List.of("TwT","PMP","TdT"):List.of("TwT","TdT","PMP"));
            var keys=j.getAsJsonObject("key");
            assertEquals(java.util.Set.of("T","P","M","w","d"),keys.keySet());
            assertEightRowMembers(keys,"T","screw",List.of(tier));
            assertEightRowMembers(keys,"P","plate",List.of(tier));
            assertEightRowMembers(keys,"M","casing_machine",List.of(tier));
            assertEquals("craftingToolWrench",keys.getAsJsonObject("w").get("tool").getAsString());
            assertEquals("craftingToolScrewdriver",keys.getAsJsonObject("d").get("tool").getAsString());
            var recipe=decodeAcquisition(j,registry);
            var screw=squeezerForm(tier,"screw");var plate=squeezerForm(tier,"plate");var casing=squeezerForm(tier,"casing_machine");
            var wrench=eightRowTool("wrench");var driver=eightRowTool("screwdriver");
            var grid=polarizer?List.of(screw,wrench,screw,plate,casing,plate,screw,driver,screw)
                :List.of(screw,wrench,screw,screw,driver,screw,plate,casing,plate);
            int d=polarizer?7:4,p=polarizer?3:6,m=polarizer?4:7;
            assertEightRowPaid(recipe,registry,id,grid,java.util.Map.of(1,800,d,400));legal++;
            var wrongs=List.of(new EightRowWrong(0,squeezerForm("bronze","screw")),
                new EightRowWrong(0,squeezerForm(tier,"bolt")),
                new EightRowWrong(p,squeezerForm("bronze","plate")),
                new EightRowWrong(p,squeezerForm(tier,"plate_double")),
                new EightRowWrong(m,squeezerForm("bronze","casing_machine")),
                new EightRowWrong(m,squeezerForm(tier,"casing_machine_double")),
                new EightRowWrong(1,eightRowTool("hardhammer")),new EightRowWrong(d,eightRowTool("hardhammer")));
            for(var bad:wrongs){assertEightRowRejected(recipe,registry,grid,bad);negative++;}
        }
        assertEquals(5,legal);assertEquals(40,negative);
    }

    @Test void higherTierLaserEngraverKeepsFiftyEightLegalAndThirtySixWrong(@TempDir Path root) throws Exception {
        assertHigherTierLaserGrids(root, true);
    }

    @Test void higherTierLaserWelderKeepsSixHundredNinetySixLegalAndThirtySixWrong(@TempDir Path root) throws Exception {
        assertHigherTierLaserGrids(root, false);
    }

    private static void assertHigherTierLaserGrids(Path root, boolean engraver) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder = root.resolve("data/gt6modern/recipe/b02");
        var registry = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var tiers = List.of("stainless_steel", "chromium", "titanium");
        var lenses = List.of("yellow_diamond", "diamond_industrial", "heliodor", "yellow_sapphire", "andradite",
            "rainforest_jasper", "yellow_jasper", "tiger_eye", "tiger_iron", "yellow_aventurine", "golden_amber", "infused_air");
        // Unit fixture binds only the two named P representatives and source circuit membership.
        // The actual loaded datapack tags are independently exercised by native149.
        java.util.Map<net.minecraft.tags.TagKey<net.minecraft.world.item.Item>, List<net.minecraft.core.Holder<net.minecraft.world.item.Item>>> before =
            new java.util.HashMap<>();
        BuiltInRegistries.ITEM.getTags().forEach(pair -> before.put(pair.getFirst(), pair.getSecond().stream().toList()));
        var bound = new java.util.HashMap<>(before);
        var clayTag = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, ResourceLocation.parse("minecraft:terracotta"));
        bound.put(clayTag, List.of(BuiltInRegistries.ITEM.wrapAsHolder(Items.TERRACOTTA)));
        var tagPath = Path.of(System.getProperty("gt6modern.repoRoot"))
            .resolve("neoforge/src/generated/resources/data/gt6modern/tags/item");
        for (int tier = 3; tier <= 8; tier++) {
            var members = laserCircuitMembers(tagPath, tier);
            var expected = new java.util.ArrayList<String>();
            for (int circuit = 30300 + tier; circuit <= 30306; circuit++) {
                expected.add("gt6modern:standalone_multi_item_technological_" + circuit);
            }
            assertEquals(expected, members);
            var tag = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                ResourceLocation.parse("gt6modern:circuit" + tier));
            bound.put(tag, members.stream().map(id -> BuiltInRegistries.ITEM.wrapAsHolder(laserRegistered(id).getItem())).toList());
        }
        try {
            BuiltInRegistries.ITEM.bindTags(bound);
            int legal = 0, negative = 0;
            for (int i = 0; i < tiers.size(); i++) {
                String tier = tiers.get(i);
                int id = (engraver ? 20323 : 20333) + i, min = 30303 + i;
                var j = read(folder, tier + (engraver ? "_laser_engraver_" : "_laser_welder_") + id);
                assertEightRowHeader(j, id, (engraver ? 1485 : 1492) + i,
                    engraver ? List.of("TdT", "GPG", "CMC") : List.of("TLT", "GPG", "CMC"));
                var keys = j.getAsJsonObject("key");
                assertEquals(engraver ? java.util.Set.of("T", "G", "M", "P", "C", "d")
                    : java.util.Set.of("T", "G", "M", "P", "C", "L"), keys.keySet());
                assertEightRowMembers(keys, "T", "screw", List.of(tier));
                assertEightRowMembers(keys, "G", "gear_gt_small", List.of(tier));
                assertEightRowMembers(keys, "M", "casing_machine", List.of(tier));
                assertEquals("gt6modern:circuit" + (i + 3), keys.getAsJsonObject("C").getAsJsonObject("ingredient").get("tag").getAsString());
                var clay = keys.getAsJsonObject("P").getAsJsonArray("ingredient");
                assertEquals(2, clay.size());
                assertEquals("minecraft:terracotta", clay.get(0).getAsJsonObject().get("tag").getAsString());
                assertEquals("gt6modern:form_plate", clay.get(1).getAsJsonObject().get("items").getAsString());
                assertEquals("gt6modern:ceramic", clay.get(1).getAsJsonObject().getAsJsonObject("components").get("gt6modern:material_id").getAsString());
                if (engraver) assertEquals("craftingToolScrewdriver", keys.getAsJsonObject("d").get("tool").getAsString());
                else assertEightRowMembers(keys, "L", "lens", lenses);
                var recipe = decodeAcquisition(j, registry);
                for (int left = min; left <= 30306; left++) {
                    for (int right = min; right <= 30306; right++) {
                        for (boolean ceramic : new boolean[]{false, true}) {
                            for (String lens : engraver ? List.of(lenses.getFirst()) : lenses) {
                                assertEightRowPaid(recipe, registry, id, laserGrid(tier, engraver, left, right, ceramic, lens),
                                    engraver ? java.util.Map.of(1, 400) : java.util.Map.of());
                                legal++;
                            }
                        }
                    }
                }
                var canonical = laserGrid(tier, engraver, min, min, false, lenses.getFirst());
                var lower = laserCircuit(min - 1);
                var wrong = List.of(new EightRowWrong(0, squeezerForm("aluminium", "screw")),
                    new EightRowWrong(2, squeezerForm("aluminium", "screw")), new EightRowWrong(0, squeezerForm(tier, "bolt")),
                    new EightRowWrong(3, squeezerForm("aluminium", "gear_gt_small")), new EightRowWrong(5, squeezerForm("aluminium", "gear_gt_small")),
                    new EightRowWrong(3, squeezerForm(tier, "gear_gt")), new EightRowWrong(7, squeezerForm("aluminium", "casing_machine")),
                    new EightRowWrong(7, squeezerForm(tier, "casing_machine_double")), new EightRowWrong(6, lower),
                    new EightRowWrong(8, lower), new EightRowWrong(4, new ItemStack(Items.CLAY)),
                    new EightRowWrong(1, engraver ? eightRowTool("hardhammer") : squeezerForm("ruby", "lens")));
                for (var bad : wrong) {
                    assertEightRowRejected(recipe, registry, canonical, bad);
                    negative++;
                }
            }
            assertEquals(engraver ? 58 : 696, legal);
            assertEquals(36, negative);
        } finally {
            BuiltInRegistries.ITEM.bindTags(before);
        }
    }

    private static List<String> laserCircuitMembers(Path folder, int tier) throws Exception {
        var members = new java.util.ArrayList<String>();
        var json = JsonParser.parseString(Files.readString(folder.resolve("circuit" + tier + ".json"))).getAsJsonObject();
        assertFalse(json.get("replace").getAsBoolean());
        for (var value : json.getAsJsonArray("values")) {
            String id = value.getAsString();
            if (id.startsWith("#")) {
                assertEquals("#gt6modern:circuit" + (tier + 1), id);
                assertTrue(tier < 8);
                members.addAll(laserCircuitMembers(folder, tier + 1));
            } else members.add(id);
        }
        return List.copyOf(members);
    }

    private static ItemStack laserRegistered(String path) {
        var id = ResourceLocation.parse(path);
        var item = BuiltInRegistries.ITEM.get(id);
        assertNotSame(Items.AIR, item);
        assertEquals(id, BuiltInRegistries.ITEM.getKey(item));
        return new ItemStack(item);
    }

    private static ItemStack laserCircuit(int id) {
        return laserRegistered("gt6modern:standalone_multi_item_technological_" + id);
    }

    private static List<ItemStack> laserGrid(String tier, boolean engraver, int left, int right, boolean ceramic, String lens) {
        var screw = squeezerForm(tier, "screw");
        var gear = squeezerForm(tier, "gear_gt_small");
        return List.of(screw, engraver ? eightRowTool("screwdriver") : squeezerForm(lens, "lens"), screw,
            gear, ceramic ? squeezerForm("ceramic", "plate") : new ItemStack(Items.TERRACOTTA), gear,
            laserCircuit(left), squeezerForm(tier, "casing_machine"), laserCircuit(right));
    }

    private static SourceCraftingRecipe decodeAcquisition(JsonObject j,RegistryAccess registry) {
        return new SourceCraftingRecipe.Serializer().codec().codec().parse(registry.createSerializationContext(JsonOps.INSTANCE),j).getOrThrow();
    }

    private static List<ItemStack> ovenGrid(String tier,String copper) {
        return List.of(eightRowTool("wrench"),squeezerForm(tier,"casing_machine"),eightRowTool("hardhammer"),
            new ItemStack(Items.BRICKS),squeezerForm(copper,"plate_double"),new ItemStack(Items.BRICKS));
    }

    private static List<ItemStack> pressGrid(String tier) {
        return List.of(squeezerForm(tier,"stick"),squeezerForm(tier,"spring"),squeezerForm(tier,"plate_double"),
            squeezerForm(tier,"casing_machine"),squeezerForm(tier,"plate_double"),eightRowTool("wrench"));
    }

    private static List<ItemStack> extruderGrid(String tier,String plate,String diamond) {
        return List.of(squeezerForm(tier,"gear_gt"),squeezerForm("tungsten_carbide",plate),eightRowTool("wrench"),
            squeezerForm("tungsten_carbide",plate),squeezerForm(tier,"casing_machine_double"),
            squeezerForm("tungsten_carbide","tool_head_buzz_saw"),squeezerForm(tier,"gear_gt"),
            squeezerForm("tungsten_carbide",plate),squeezerForm(diamond,"dust"));
    }

    private record EightRowWrong(int slot,ItemStack replacement) {}

    private static void assertEightRowHeader(JsonObject j,int id,int line,List<String> pattern) {
        assertEquals(pattern,rows(j));assertFalse(j.get("mirrored").getAsBoolean());
        assertEquals(Integer.toString(line),j.getAsJsonObject("source").get("legacyLines").getAsString());
        assertEquals("gt6modern:machine/basic_processing/"+id,j.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1,j.getAsJsonObject("result").get("count").getAsInt());
    }

    private static void assertEightRowMembers(JsonObject keys,String key,String form,List<String> members) {
        var value=keys.getAsJsonObject(key).get("ingredient");
        var alternatives=value.isJsonArray()?value.getAsJsonArray().asList():List.of(value);
        assertEquals(members.size(),alternatives.size());
        var actual=new java.util.HashSet<String>();
        for(var e:alternatives){
            var ingredient=e.getAsJsonObject();
            assertEquals("gt6modern:form_"+form,ingredient.get("items").getAsString());
            assertTrue(actual.add(ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString()));
        }
        assertEquals(members.stream().map(m->"gt6modern:"+m).collect(java.util.stream.Collectors.toSet()),actual);
    }

    private static ItemStack eightRowTool(String kind) {
        var item=BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_"+kind));
        assertNotSame(Items.AIR,item);
        var stack=new ItemStack(item);
        ToolItemStateAdapter.write(stack,new ToolItemState(1,MaterialId.gt6Modern("steel"),
            MaterialId.gt6Modern("steel"),100000,5000,0,0,0,kind));
        return stack;
    }

    private static ItemStack physicalPipe(int pipe) {
        var key=ResourceLocation.parse("gt6modern:transport/fluid_pipe/"+pipe);
        var item=BuiltInRegistries.ITEM.get(key);
        assertNotSame(Items.AIR,item);assertEquals(key,BuiltInRegistries.ITEM.getKey(item));
        return new ItemStack(item);
    }

    private static List<ItemStack> dryerGrid(String casing,String copper,int pipe) {
        return List.of(eightRowTool("wrench"),physicalPipe(pipe),eightRowTool("hardhammer"),
            new ItemStack(Items.BRICKS),squeezerForm(casing,"casing_machine"),new ItemStack(Items.BRICKS),
            new ItemStack(Items.BRICKS),squeezerForm(copper,"plate_double"),new ItemStack(Items.BRICKS));
    }

    private static List<ItemStack> mixerGrid(String casing,String rod,String plate) {
        var stainless=squeezerForm("stainless_steel",plate);
        return List.of(stainless,squeezerForm(casing,"casing_machine"),stainless,stainless,
            squeezerForm("stainless_steel","rotor"),stainless,eightRowTool("hardhammer"),
            squeezerForm(rod,"stick"),eightRowTool("wrench"));
    }

    private static void assertEightRowPaid(SourceCraftingRecipe recipe,RegistryAccess registry,int id,
            List<ItemStack> grid,java.util.Map<Integer,Integer> costs) {
        assertSourceGridPaid(recipe,registry,id,3,3,grid,costs);
    }

    private static void assertSourceGridPaid(SourceCraftingRecipe recipe,RegistryAccess registry,int id,int width,int height,
            List<ItemStack> grid,java.util.Map<Integer,Integer> costs) {
        assertEquals(width*height,grid.size());
        assertTrue(grid.stream().allMatch(s->!s.isEmpty()&&s.getCount()==1));
        var snapshots=grid.stream().map(ItemStack::copy).toList();
        var input=CraftingInput.of(width,height,grid);
        assertTrue(recipe.matches(input,null),"lawful source grid "+id);
        var output=recipe.assemble(input,registry);
        assertEquals("gt6modern:machine/basic_processing/"+id,BuiltInRegistries.ITEM.getKey(output.getItem()).toString());
        assertEquals(1,output.getCount());
        var remainders=recipe.getRemainingItems(input);
        for(int slot=0;slot<grid.size();slot++){
            assertTrue(ItemStack.matches(snapshots.get(slot),grid.get(slot)));
            if(costs.containsKey(slot)) {
                var before=ToolItemStateAdapter.read(grid.get(slot)).orElseThrow();
                assertTrue(remainders.get(slot).is(grid.get(slot).getItem()));
                assertEquals(1,remainders.get(slot).getCount());
                assertEquals(before.use(costs.get(slot),true).orElseThrow(),
                    ToolItemStateAdapter.read(remainders.get(slot)).orElseThrow());
            } else assertTrue(remainders.get(slot).isEmpty());
        }
    }

    private static void assertEightRowRejected(SourceCraftingRecipe recipe,RegistryAccess registry,
            List<ItemStack> canonical,EightRowWrong wrong) {
        assertSourceGridRejected(recipe,registry,3,3,canonical,wrong);
    }

    private static void assertSourceGridRejected(SourceCraftingRecipe recipe,RegistryAccess registry,int width,int height,
            List<ItemStack> canonical,EightRowWrong wrong) {
        assertEquals(width*height,canonical.size());
        assertFalse(wrong.replacement().isEmpty());
        var changed=new java.util.ArrayList<>(canonical);changed.set(wrong.slot(),wrong.replacement());
        var snapshots=changed.stream().map(ItemStack::copy).toList();
        var input=CraftingInput.of(width,height,changed);
        assertFalse(recipe.matches(input,null),"invalid source slot "+wrong.slot());
        assertTrue(recipe.assemble(input,registry).isEmpty());
        assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
        for(int slot=0;slot<changed.size();slot++)assertTrue(ItemStack.matches(snapshots.get(slot),changed.get(slot)));
    }

    private static ItemStack squeezerForm(String material,String form){
        return MaterialFormStacks.create(MaterialId.gt6Modern(material),form,1);
    }

    @Test void generatesExactSourceBackedChainAndStableSecondRun(@TempDir Path root) throws Exception {
        var provider = new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        var folder = root.resolve("data/gt6modern/recipe/b02");
        List<Path> paths;
        try (var files = Files.walk(root)) { paths = files.filter(Files::isRegularFile).sorted().toList(); }
        // Includes the B02 machines, paid casings, source blades, and lenses.
        assertEquals(326, paths.size());
        assertEquals(172, paths.stream().filter(p -> p.startsWith(folder)).count());
        var before = new java.util.ArrayList<String>();
        for (var path : paths) before.add(Files.readString(path));
        var stone = read(folder, "stone_hardhammer");
        assertEquals(List.of("XX ", "XXS", "XX "), rows(stone));
        assertTrue(stone.get("mirrored").getAsBoolean());
        assertEquals("gt6modern:stone", stone.getAsJsonObject("key").getAsJsonObject("X")
            .getAsJsonObject("ingredient").getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        assertHammer(stone, "stone", 1600);
        var head = read(folder, "iron_hammer_head");
        assertEquals(List.of("II ", "IIh", "II "), rows(head));
        assertFalse(head.get("mirrored").getAsBoolean());
        assertEquals("minecraft:iron_ingot", head.getAsJsonObject("key").getAsJsonObject("I")
            .getAsJsonObject("ingredient").get("item").getAsString());
        assertEquals("craftingToolHardHammer", head.getAsJsonObject("key").getAsJsonObject("h").get("tool").getAsString());
        assertEquals("gt6modern:form_tool_head_hammer", head.getAsJsonObject("result").get("id").getAsString());
        assertEquals("gt6modern:iron", head.getAsJsonObject("result").getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        var iron = read(folder, "iron_hardhammer");
        assertEquals("gt6modern:source_shapeless", iron.get("type").getAsString());
        var ingredients = iron.getAsJsonArray("ingredients");
        assertEquals(2, ingredients.size());
        var headInput = ingredients.get(0).getAsJsonObject().getAsJsonObject("ingredient");
        assertEquals("gt6modern:form_tool_head_hammer", headInput.get("items").getAsString());
        assertEquals("gt6modern:iron", headInput.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        assertEquals("minecraft:stick", ingredients.get(1).getAsJsonObject().getAsJsonObject("ingredient").get("item").getAsString());
        assertHammer(iron, "iron", 25600);
        for (var name : List.of("stone_hardhammer", "iron_hammer_head", "iron_hardhammer")) {
            var source = read(folder, name).getAsJsonObject("source");
            assertEquals(4, source.size());
            assertTrue(source.get("sourceEntryKey").getAsString().endsWith("@3703e40308c8c030763fd6297dea8b210d2a77b1"));
        }
        assertRows(read(folder, "stone_anvil"), List.of("RRR", "hR ", "RRR"), false);
        assertRows(read(folder, "flint_knife"), List.of("SX"), true);
        assertRows(read(folder, "iron_file_head"), List.of(" P ", " Pk"), false);
        assertRows(read(folder, "iron_stick"), List.of("X ", " f"), false);
        assertRows(read(folder, "iron_wrench"), List.of("PhP", " P ", " P "), false);
        var anvil = read(folder, "stone_anvil");
        assertEquals("minecraft:stone", ingredient(anvil, "R").get("item").getAsString());
        assertToolBinding(anvil, "h", "craftingToolHardHammer");
        assertEquals("gt6modern:machine/tool_machine/32025", anvil.getAsJsonObject("result").get("id").getAsString());
        assertFalse(anvil.getAsJsonObject("result").has("components"));
        var knife = read(folder, "flint_knife");
        assertEquals("minecraft:stick", ingredient(knife, "S").get("item").getAsString());
        assertEquals("minecraft:flint", ingredient(knife, "X").get("item").getAsString());
        assertTool(knife, "knife", "flint", "wood", 4800);
        var fileHead = read(folder, "iron_file_head");
        assertMaterialIngredient(ingredient(fileHead, "P"), "plate");
        assertToolBinding(fileHead, "k", "craftingToolKnife");
        assertMaterialResult(fileHead, "tool_head_file");
        var file = read(folder, "iron_file");
        assertEquals("gt6modern:source_shapeless", file.get("type").getAsString());
        assertEquals(2, file.getAsJsonArray("ingredients").size());
        assertMaterialIngredient(file.getAsJsonArray("ingredients").get(0).getAsJsonObject().getAsJsonObject("ingredient"), "tool_head_file");
        assertEquals("minecraft:stick", file.getAsJsonArray("ingredients").get(1).getAsJsonObject()
            .getAsJsonObject("ingredient").get("item").getAsString());
        assertTool(file, "file", "iron", "wood", 25600);
        var stick = read(folder, "iron_stick");
        assertEquals("minecraft:iron_ingot", ingredient(stick, "X").get("item").getAsString());
        assertToolBinding(stick, "f", "craftingToolFile");
        assertMaterialResult(stick, "stick");
        var wrench = read(folder, "iron_wrench");
        assertMaterialIngredient(ingredient(wrench, "P"), "plate");
        assertToolBinding(wrench, "h", "craftingToolHardHammer");
        assertTool(wrench, "wrench", "iron", "iron", 25600);
        var sourceLines = java.util.Map.of("stone_anvil", "2185", "flint_knife", "258", "iron_file_head", "304",
            "iron_file", "347", "iron_stick", "418", "iron_wrench", "310");
        for (var entry : sourceLines.entrySet()) {
            var recipe = read(folder, entry.getKey());
            assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
            var source = recipe.getAsJsonObject("source");
            assertEquals(4, source.size());
            assertEquals(entry.getValue(), source.get("legacyLines").getAsString());
            assertEquals("source/" + source.get("legacyPath").getAsString() + "#L" + entry.getValue()
                + "#" + source.get("legacySymbol").getAsString() + "@3703e40308c8c030763fd6297dea8b210d2a77b1",
                source.get("sourceEntryKey").getAsString());
        }
        // All seventeen previously delivered contracts must remain byte-for-byte unchanged.
        var committed = Path.of(System.getProperty("gt6modern.repoRoot"))
            .resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b02");
        for (var name : List.of("stone_hardhammer", "iron_hammer_head", "iron_hardhammer",
                "stone_anvil", "flint_knife", "iron_file_head", "iron_file", "iron_stick", "iron_wrench",
                "iron_screwdriver_head", "iron_screwdriver", "iron_saw_head", "iron_saw",
                "iron_bolt", "iron_screw", "iron_wirecutter", "handheld_tachometer"))
            assertArrayEquals(Files.readAllBytes(committed.resolve(name + ".json")), Files.readAllBytes(folder.resolve(name + ".json")));
        provider.run(CachedOutput.NO_CACHE).join();
        try (var files = Files.walk(root)) { assertEquals(paths, files.filter(Files::isRegularFile).sorted().toList()); }
        for (int i = 0; i < paths.size(); i++) assertEquals(before.get(i), Files.readString(paths.get(i)));
    }
    @Test void sevenHandToolRecipesKeepSourcePatternsComponentsAndPaidBindings(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder = root.resolve("data/gt6modern/recipe/b02");
        var head = read(folder, "iron_screwdriver_head");
        assertRows(head, List.of("hS", "Sf"), false);
        assertMaterialIngredient(ingredient(head, "S"), "stick");
        assertToolBinding(head, "h", "craftingToolHardHammer");
        assertToolBinding(head, "f", "craftingToolFile");
        assertMaterialResult(head, "tool_head_screwdriver");
        var sawHead = read(folder, "iron_saw_head");
        assertRows(sawHead, List.of("PP", "fh"), false);
        assertMaterialIngredient(ingredient(sawHead, "P"), "plate");
        assertToolBinding(sawHead, "f", "craftingToolFile");
        assertToolBinding(sawHead, "h", "craftingToolHardHammer");
        assertMaterialResult(sawHead, "tool_head_saw");
        for (var form : List.of("screwdriver", "saw")) {
            var recipe = read(folder, "iron_" + form);
            assertEquals("gt6modern:source_shapeless", recipe.get("type").getAsString());
            var inputs = recipe.getAsJsonArray("ingredients");
            assertEquals(2, inputs.size());
            assertMaterialIngredient(inputs.get(0).getAsJsonObject().getAsJsonObject("ingredient"), "tool_head_" + form);
            assertEquals("minecraft:stick", inputs.get(1).getAsJsonObject().getAsJsonObject("ingredient").get("item").getAsString());
            assertTool(recipe, form, "iron", "wood", 25600);
        }
        var bolt = read(folder, "iron_bolt");
        assertRows(bolt, List.of("s ", " S"), false);
        assertMaterialIngredient(ingredient(bolt, "S"), "stick");
        assertToolBinding(bolt, "s", "craftingToolSaw");
        assertEquals("gt6modern:form_bolt", bolt.getAsJsonObject("result").get("id").getAsString());
        assertEquals(2, bolt.getAsJsonObject("result").get("count").getAsInt());
        assertEquals("gt6modern:iron", bolt.getAsJsonObject("result").getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        var screw = read(folder, "iron_screw");
        assertRows(screw, List.of("fX", "X "), false);
        assertMaterialIngredient(ingredient(screw, "X"), "bolt");
        assertToolBinding(screw, "f", "craftingToolFile");
        assertMaterialResult(screw, "screw");
        var cutter = read(folder, "iron_wirecutter");
        assertRows(cutter, List.of("PfP", "hPd", "STS"), false);
        assertMaterialIngredient(ingredient(cutter, "P"), "plate");
        assertMaterialIngredient(ingredient(cutter, "S"), "stick");
        assertMaterialIngredient(ingredient(cutter, "T"), "screw");
        assertToolBinding(cutter, "f", "craftingToolFile");
        assertToolBinding(cutter, "h", "craftingToolHardHammer");
        assertToolBinding(cutter, "d", "craftingToolScrewdriver");
        assertTool(cutter, "wirecutter", "iron", "iron", 25600);
        var lines = java.util.Map.of("iron_screwdriver_head", 306, "iron_screwdriver", 349,
            "iron_saw_head", 307, "iron_saw", 350, "iron_bolt", 164, "iron_screw", 165, "iron_wirecutter", 324);
        for (var entry : lines.entrySet()) {
            var source = read(folder, entry.getKey()).getAsJsonObject("source");
            assertEquals(entry.getValue().toString(), source.get("legacyLines").getAsString());
            String path = "src/main/java/gregtech/loaders/" + (entry.getValue() < 200
                ? "b/Loader_OreProcessing.java" : "a/Loader_Tools.java");
            assertEquals(path, source.get("legacyPath").getAsString());
            assertEquals("source/" + path + "#L" + entry.getValue() + "#" + source.get("legacySymbol").getAsString()
                + "@3703e40308c8c030763fd6297dea8b210d2a77b1", source.get("sourceEntryKey").getAsString());
        }
    }

    @Test void handheldTachometerKeepsSourcePatternBrassAndAllNativeRedstoneMembers(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var recipe = read(root.resolve("data/gt6modern/recipe/b02"), "handheld_tachometer");
        assertRows(recipe, List.of("TXT", "PCP", "TdT"), false);
        for (var entry : java.util.Map.of("T", "screw", "X", "gear_gt_small", "P", "plate").entrySet()) {
            var input = ingredient(recipe, entry.getKey());
            assertEquals("gt6modern:form_" + entry.getValue(), input.get("items").getAsString());
            assertEquals("gt6modern:brass", input.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        }
        assertToolBinding(recipe, "d", "craftingToolScrewdriver");
        var choices = recipe.getAsJsonObject("key").getAsJsonObject("C").getAsJsonArray("ingredient");
        var members = new java.util.HashSet<String>();
        for (var choice : choices) {
            var input = choice.getAsJsonObject();
            String identity = input.has("item") ? input.get("item").getAsString()
                : input.get("items").getAsString() + "@" + input.getAsJsonObject("components").get("gt6modern:material_id").getAsString();
            assertTrue(members.add(identity), "duplicate alternative");
        }
        assertEquals(java.util.Set.of("minecraft:redstone", "gt6modern:form_gem_flawless@gt6modern:redstone",
            "gt6modern:form_gem@gt6modern:redstone", "gt6modern:form_gem@gt6modern:redstonia",
            "gt6modern:form_dust@gt6modern:redstonia", "gt6modern:form_plate_gem@gt6modern:redstone",
            "gt6modern:form_plate_gem@gt6modern:redstonia", "gt6modern:form_crystal@gt6modern:redstone"), members);
        assertEquals("gt6modern:standalone_multi_item_random_tools_10004", recipe.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
        var source = recipe.getAsJsonObject("source");
        assertEquals("source/src/main/java/gregtech/items/MultiItemRandomTools.java#L537#IL.Tacho_Meter@3703e40308c8c030763fd6297dea8b210d2a77b1",
            source.get("sourceEntryKey").getAsString());
        assertEquals("537", source.get("legacyLines").getAsString());
    }

    @Test void mortarChainKeepsGoldClayFurnaceFlagsAndIronFamily(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b02");
        var rod=read(folder,"gold_stick"); assertRows(rod,List.of("X "," f"),false);
        assertEquals("minecraft:gold_ingot",ingredient(rod,"X").get("item").getAsString());
        assertToolBinding(rod,"f","craftingToolFile");
        assertEquals("gt6modern:gold",rod.getAsJsonObject("result").getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        var pin=read(folder,"gold_rolling_pin"); assertRows(pin,List.of("  S"," I ","S f"),true);
        assertTool(pin,"rolling_pin","gold","gold",6400); assertToolBinding(pin,"f","craftingToolFile");
        assertEquals("gt6modern:gold",ingredient(pin,"S").getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        var bowl=read(folder,"clay_bowl"); assertRows(bowl,List.of("k R","C C","CCC"),false);
        assertToolBinding(bowl,"k","craftingToolKnife"); assertToolBinding(bowl,"R","craftingToolRollingPin");
        assertEquals("minecraft:clay_ball",ingredient(bowl,"C").get("item").getAsString());
        assertEquals("gt6modern:standalone_multi_item_random_tools_995",bowl.getAsJsonObject("result").get("id").getAsString());
        var reclaim=read(folder,"clay_bowl_reclaim");
        assertEquals("gt6modern:source_shapeless",reclaim.get("type").getAsString());
        assertEquals(1,reclaim.getAsJsonArray("ingredients").size());
        assertEquals("minecraft:clay_ball",reclaim.getAsJsonObject("result").get("id").getAsString());
        assertEquals(5,reclaim.getAsJsonObject("result").get("count").getAsInt());
        for(var kind:List.of("smelting","blasting")) {
            var fired=read(folder,"ceramic_bowl_"+kind);
            assertEquals("minecraft:"+kind,fired.get("type").getAsString());
            assertEquals("gt6modern:standalone_multi_item_random_tools_995",fired.getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("gt6modern:machine/tool_machine/32706",fired.getAsJsonObject("result").get("id").getAsString());
            assertEquals(0,fired.get("experience").getAsFloat());
            assertEquals(kind.equals("smelting")?200:100,fired.get("cookingtime").getAsInt());
        }
        assertFalse(Files.exists(folder.resolve("ceramic_bowl_smoking.json")));
        var mortar=read(folder,"mortar"); assertRows(mortar,List.of("P","B"),false);
        assertEquals("gt6modern:machine/tool_machine/32706",ingredient(mortar,"B").get("item").getAsString());
        var alternatives=mortar.getAsJsonObject("key").getAsJsonObject("P").getAsJsonArray("ingredient");
        var members=new java.util.HashSet<String>();
        for(var e:alternatives) { var v=e.getAsJsonObject(); members.add(v.has("item")?v.get("item").getAsString():v.getAsJsonObject("components").get("gt6modern:material_id").getAsString()); }
        assertEquals(java.util.Set.of("minecraft:iron_ingot","gt6modern:wrought_iron","gt6modern:cast_iron","gt6modern:iron_compressed","gt6modern:pig_iron","gt6modern:meteoric_iron","gt6modern:meteorite","gt6modern:steel","gt6modern:knightmetal","gt6modern:meteoric_steel"),members);
        assertEquals(10,alternatives.size());
        assertEquals("gt6modern:machine/tool_machine/32735",mortar.getAsJsonObject("result").get("id").getAsString());
    }

    @Test void thermometerKeepsLiteralPatternAndExactAvailableIngredients(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var recipe=read(root.resolve("data/gt6modern/recipe/b02"),"handheld_thermometer");
        assertRows(recipe,List.of(" GD","GQG","PG "),false);
        assertEquals("minecraft:glass_pane",ingredient(recipe,"G").get("item").getAsString());
        assertEquals("c:dyes/red",ingredient(recipe,"D").get("tag").getAsString());
        var copper=recipe.getAsJsonObject("key").getAsJsonObject("P").getAsJsonArray("ingredient");
        assertEquals(java.util.Set.of("gt6modern:copper","gt6modern:annealed_copper"),copper.asList().stream()
            .map(e->e.getAsJsonObject().getAsJsonObject("components").get("gt6modern:material_id").getAsString()).collect(java.util.stream.Collectors.toSet()));
        assertEquals(2,copper.size());
        var mercury=recipe.getAsJsonObject("key").getAsJsonObject("Q").getAsJsonArray("ingredient");
        assertEquals(java.util.Set.of("gt6modern:form_dust","gt6modern:form_ingot","gt6modern:form_plate","gt6modern:standalone_multi_item_bottles_32765"),mercury.asList().stream()
            .map(e->e.getAsJsonObject().get(e.getAsJsonObject().has("item")?"item":"items").getAsString()).collect(java.util.stream.Collectors.toSet()));
        assertEquals(4,mercury.size());
        for(var e:mercury)if(e.getAsJsonObject().has("components"))
            assertEquals("gt6modern:mercury",e.getAsJsonObject().getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        assertEquals("gt6modern:standalone_multi_item_random_tools_10000",recipe.getAsJsonObject("result").get("id").getAsString());
        assertFalse(recipe.getAsJsonObject("result").has("components"));
        assertEquals("534",recipe.getAsJsonObject("source").get("legacyLines").getAsString());
    }

    @Test void electricalInstrumentsKeepDistinctWiresAlloysAndCircuitTier(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b02");
        var meter=read(folder,"handheld_electrometer");assertRows(meter,List.of("TXT","PCP","TdT"),false);
        assertEquals("gt6modern:standalone_multi_item_random_tools_10003",meter.getAsJsonObject("result").get("id").getAsString());
        for(var symbol:List.of("T","P"))assertEquals("gt6modern:steel_galvanized",ingredient(meter,symbol).getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        assertEquals("gt6modern:form_screw",ingredient(meter,"T").get("items").getAsString());
        assertEquals("gt6modern:form_plate",ingredient(meter,"P").get("items").getAsString());
        assertToolBinding(meter,"d","craftingToolScrewdriver");
        var copper=meter.getAsJsonObject("key").getAsJsonObject("X").getAsJsonArray("ingredient");
        assertEquals(2,copper.size());assertEquals(java.util.Set.of("gt6modern:copper","gt6modern:annealed_copper"),copper.asList().stream().map(e->e.getAsJsonObject().getAsJsonObject("components").get("gt6modern:material_id").getAsString()).collect(java.util.stream.Collectors.toSet()));
        for(var e:copper)assertEquals("gt6modern:form_wire_fine",e.getAsJsonObject().get("items").getAsString());
        var sensor=read(folder,"compact_lv_sensor");assertRows(sensor,List.of("P Q","PS ","CPP"),false);
        assertEquals("gt6modern:standalone_multi_item_technological_12141",sensor.getAsJsonObject("result").get("id").getAsString());
        assertEquals("gt6modern:transport/electric_wire/28050",ingredient(sensor,"S").get("item").getAsString());
        assertEquals("gt6modern:form_plate_curved",ingredient(sensor,"P").get("items").getAsString());
        assertEquals("gt6modern:steel_galvanized",ingredient(sensor,"P").getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        var gems=sensor.getAsJsonObject("key").getAsJsonObject("Q").getAsJsonArray("ingredient");
        assertEquals(16,gems.size());
        assertEquals(java.util.Set.of("minecraft:quartz","gt6modern:milky_quartz","gt6modern:void_quartz","gt6modern:sunny_quartz","gt6modern:lavender_quartz","gt6modern:red_quartz","gt6modern:blaze_quartz","gt6modern:smokey_quartz","gt6modern:mana_quartz","gt6modern:elven_quartz","gt6modern:quartz_black","gt6modern:certus_quartz","gt6modern:charged_certus_quartz","gt6modern:fluix","gt6modern:quartzite","gt6modern:glass"),gems.asList().stream().map(e->{var v=e.getAsJsonObject();return v.has("item")?v.get("item").getAsString():v.getAsJsonObject("components").get("gt6modern:material_id").getAsString();}).collect(java.util.stream.Collectors.toSet()));
        for(var recipe:List.of(meter,sensor)) {assertEquals("gt6modern:circuit1",ingredient(recipe,"C").get("tag").getAsString());assertFalse(recipe.getAsJsonObject("result").has("components"));}
        assertEquals("536",meter.getAsJsonObject("source").get("legacyLines").getAsString());
        assertEquals("448",sensor.getAsJsonObject("source").get("legacyLines").getAsString());
    }

    @Test void leadTableChainKeepsExactIdentityPatternsAndMaterial(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b02");
        var rod=read(folder,"lead_stick");assertRows(rod,List.of("X "," f"),false);
        var bolt=read(folder,"lead_bolt");assertRows(bolt,List.of("s "," S"),false);
        var screw=read(folder,"lead_screw");assertRows(screw,List.of("fX","X "),false);
        for(var entry:java.util.Map.of(rod,"ingot",bolt,"stick",screw,"bolt").entrySet()) {
            var input=ingredient(entry.getKey(),entry.getKey()==bolt?"S":"X");
            assertEquals("gt6modern:form_"+entry.getValue(),input.get("items").getAsString());
            assertEquals("gt6modern:lead",input.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        }
        for(var entry:java.util.Map.of(rod,"stick",bolt,"bolt",screw,"screw").entrySet()) {
            var result=entry.getKey().getAsJsonObject("result");
            assertEquals("gt6modern:form_"+entry.getValue(),result.get("id").getAsString());
            assertEquals("gt6modern:lead",result.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
            assertEquals(entry.getKey()==bolt?2:1,result.get("count").getAsInt());
        }
        assertToolBinding(rod,"f","craftingToolFile");assertToolBinding(bolt,"s","craftingToolSaw");assertToolBinding(screw,"f","craftingToolFile");
        var table=read(folder,"lead_advanced_crafting_table");assertRows(table,List.of("PdP","TWT","PCP"),false);
        for(var e:java.util.Map.of("P","plate","T","screw").entrySet()) {
            assertEquals("gt6modern:form_"+e.getValue(),ingredient(table,e.getKey()).get("items").getAsString());
            assertEquals("gt6modern:lead",ingredient(table,e.getKey()).getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        }
        assertToolBinding(table,"d","craftingToolScrewdriver");
        assertEquals("minecraft:crafting_table",ingredient(table,"W").get("item").getAsString());
        assertEquals(List.of("minecraft:chest","minecraft:trapped_chest"),table.getAsJsonObject("key").getAsJsonObject("C").getAsJsonArray("ingredient").asList().stream().map(e->e.getAsJsonObject().get("item").getAsString()).toList());
        assertEquals("gt6modern:machine/tool_machine/5000181",table.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1,table.getAsJsonObject("result").get("count").getAsInt());
        assertFalse(table.getAsJsonObject("result").has("components"));
        for(var entry:java.util.Map.of(rod,"418",bolt,"164",screw,"165",table,"136").entrySet())
            assertEquals(entry.getValue(),entry.getKey().getAsJsonObject("source").get("legacyLines").getAsString());
    }

    private static void assertHammer(JsonObject recipe, String material, long maximum) {
        assertTool(recipe, "hardhammer", material, "wood", maximum);
    }
    private static void assertTool(JsonObject recipe, String form, String material, String handle, long maximum) {
        var result = recipe.getAsJsonObject("result");
        assertEquals("gt6modern:standalone_tool_" + form, result.get("id").getAsString());
        assertEquals(1, result.get("count").getAsInt());
        var state = result.getAsJsonObject("components").getAsJsonObject("gt6modern:tool_state");
        assertEquals(1, state.get("version").getAsInt());
        assertEquals("gt6modern:" + material, state.get("primary_material").getAsString());
        assertEquals("gt6modern:" + handle, state.get("secondary_material").getAsString());
        assertEquals(maximum, state.get("maximum_durability").getAsLong());
        for (var field : List.of("damage", "stored_energy", "energy_capacity", "voltage")) assertEquals(0, state.get(field).getAsLong());
        assertEquals(form, state.get("mode").getAsString());
    }
    private static void assertRows(JsonObject recipe, List<String> rows, boolean mirrored) {
        assertEquals("gt6modern:source_crafting", recipe.get("type").getAsString());
        assertEquals(rows, rows(recipe));
        assertEquals(mirrored, recipe.get("mirrored").getAsBoolean());
    }
    private static JsonObject ingredient(JsonObject recipe, String key) {
        return recipe.getAsJsonObject("key").getAsJsonObject(key).getAsJsonObject("ingredient");
    }
    private static void assertToolBinding(JsonObject recipe, String key, String name) {
        var binding = recipe.getAsJsonObject("key").getAsJsonObject(key);
        assertEquals(1, binding.size());
        assertEquals(name, binding.get("tool").getAsString());
    }
    private static void assertMaterialIngredient(JsonObject ingredient, String form) {
        assertEquals("neoforge:components", ingredient.get("type").getAsString());
        assertEquals("gt6modern:form_" + form, ingredient.get("items").getAsString());
        assertEquals("gt6modern:iron", ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
    }
    private static void assertMaterialResult(JsonObject recipe, String form) {
        var result = recipe.getAsJsonObject("result");
        assertEquals("gt6modern:form_" + form, result.get("id").getAsString());
        assertEquals(1, result.get("count").getAsInt());
        assertEquals("gt6modern:iron", result.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
    }
    private static List<String> rows(JsonObject recipe) {
        return recipe.getAsJsonArray("pattern").asList().stream().map(value -> value.getAsString()).toList();
    }
    private static JsonObject read(Path folder, String name) throws Exception {
        return JsonParser.parseString(Files.readString(folder.resolve(name + ".json"))).getAsJsonObject();
    }
}
