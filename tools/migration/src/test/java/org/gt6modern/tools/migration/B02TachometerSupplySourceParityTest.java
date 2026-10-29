// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B02TachometerSupplySourceParityTest {
    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }

    @Test void handheldDeclarationFlagsToolWearAndDownstreamIdentityMatchPinnedSource() throws Exception {
        var source = lines("gregtech/items/MultiItemRandomTools.java");
        contains(source.get(531), "IL.Tacho_Meter", "addItem(10004");
        contains(source.get(536).replaceAll("\\s+", ""), "IL.Tacho_Meter.get(1)", "CR.DEF_REV",
            "\"TXT\",\"PCP\",\"TdT\"", "'X',OP.gearGtSmall.dat(MT.Brass)",
            "'P',OP.plate.dat(MT.Brass)", "'T',OP.screw.dat(MT.Brass)", "'C',OD.itemRedstone");
        contains(String.join("\n", lines("gregapi/util/CR.java")), "DEF_REV = DEF|REV;",
            "case 'd': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.screwdriver");
        contains(String.join("\n", lines("gregtech/items/tools/machine/GT_Tool_Screwdriver.java")),
            "getToolDamagePerContainerCraft() {\n\t\treturn 400;");
        contains(String.join("\n", lines("gregapi/item/multiitem/MultiItemTool.java")),
            "doDamage(aStack, tStats.getToolDamagePerContainerCraft(), null, T)");
        contains(lines("gregtech/loaders/b/Loader_MultiTileEntities.java").get(1997), "31019", "IL.Tacho_Meter", "OP.gearGt.dat(MT.Brass)");
        var recipe = JsonParser.parseString(Files.readString(root().resolve(
            "neoforge/src/generated/resources/data/gt6modern/recipe/b02/handheld_tachometer.json"))).getAsJsonObject();
        assertEquals(List.of("TXT", "PCP", "TdT"), recipe.getAsJsonArray("pattern").asList().stream().map(e -> e.getAsString()).toList());
        assertFalse(recipe.get("mirrored").getAsBoolean());
        assertEquals("craftingToolScrewdriver", recipe.getAsJsonObject("key").getAsJsonObject("d").get("tool").getAsString());
        assertEquals("gt6modern:standalone_multi_item_random_tools_10004", recipe.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
    }

    @Test void itemRedstoneIncludesOnlyRepresentableSourceMembers() throws Exception {
        var registrations = lines("gregapi/load/LoaderOreDictReRegistrations.java");
        var names = List.of("oreRawRedstone", "gemFlawlessRedstone", "gemRedstone", "gemRedstonia",
            "dustRedstone", "dustRedstonia", "plateRedstone", "plateRedstonia", "plateGemRedstone",
            "plateGemRedstonia", "crystalRedstone", "redstoneCrystal");
        for (int i = 0; i < names.size(); i++) contains(registrations.get(479 + i), "\"" + names.get(i) + "\"", "OD.itemRedstone");
        contains(lines("gregapi/load/LoaderUnificationTargets.java").get(1306), "OP.dust", "MT.Redstone", "Items.redstone");
        // Source raw/ordinary plate forms currently have no native descriptor; external alias has no binding.
        for (String pair : List.of("redstone/ore_raw", "redstone/plate", "redstonia/plate")) {
            var parts = pair.split("/");
            assertTrue(CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(parts[0]), parts[1], 1).isEmpty(), pair);
        }
        var recipe = JsonParser.parseString(Files.readString(root().resolve(
            "neoforge/src/generated/resources/data/gt6modern/recipe/b02/handheld_tachometer.json"))).getAsJsonObject();
        var alternatives = recipe.getAsJsonObject("key").getAsJsonObject("C").getAsJsonArray("ingredient");
        assertEquals(8, alternatives.size());
        var actual = new java.util.HashSet<String>();
        for (var element : alternatives) {
            var value = element.getAsJsonObject();
            actual.add(value.has("item") ? value.get("item").getAsString()
                : value.get("items").getAsString() + "/" + value.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        }
        assertEquals(java.util.Set.of("minecraft:redstone", "gt6modern:form_gem_flawless/gt6modern:redstone",
            "gt6modern:form_gem/gt6modern:redstone", "gt6modern:form_gem/gt6modern:redstonia",
            "gt6modern:form_dust/gt6modern:redstonia", "gt6modern:form_plate_gem/gt6modern:redstone",
            "gt6modern:form_plate_gem/gt6modern:redstonia", "gt6modern:form_crystal/gt6modern:redstone"), actual);
    }
    private static Path root() { return Path.of(System.getProperty("gt6modern.repoRoot")); }
    private static List<String> lines(String path) throws Exception { return Files.readAllLines(root().resolve("legacy-reference/src/main/java/" + path)); }
    private static void contains(String text, String... tokens) { for (String token : tokens) assertTrue(text.contains(token), token); }
}
