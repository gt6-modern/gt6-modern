// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B02HighTierLaserAcquisitionSourceParityTest {
    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }

    @Test void sixHighTierLaserRowsKeepPinnedShapesMaterialSelectorsAndLightContracts() throws Exception {
        var rows = Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        var tiers = List.of("stainless_steel", "chromium", "titanium");
        long[] nominal = {512, 2048, 8192};
        for (int i = 0; i < tiers.size(); i++) {
            for (boolean engraver : new boolean[]{true, false}) {
                int line = (engraver ? 1485 : 1492) + i, id = (engraver ? 20323 : 20333) + i;
                String row = rows.get(line - 1);
                assertTrue(row.matches(".*,[ ]*" + id + ",[ ]*20001,.*"));
                assertTrue(row.contains("MT.DATA.Electric_T[" + (3 + i) + "]"));
                assertTrue(row.matches(".*NBT_INPUT,\\s*" + nominal[i] + ",.*"));
                assertTrue(row.contains("NBT_ENERGY_ACCEPTED, TD.Energy.LU"));
                assertTrue(row.contains("NBT_ENERGY_ACCEPTED_SIDES, SBIT_U"));
                assertTrue(row.contains("NBT_RECIPEMAP, RM." + (engraver ? "LaserEngraver" : "Welder")));
                assertTrue(row.contains(engraver ? "\"TdT\", \"GPG\", \"CMC\"" : "\"TLT\", \"GPG\", \"CMC\""));
                for (String token : List.of("'T', OP.screw.dat(aMat)", "'G', OP.gearGtSmall.dat(aMat)",
                    "'M', OP.casingMachine.dat(aMat)", "'P', OD.craftingHardenedClay", "'C', OD_CIRCUITS[" + (3 + i) + "]")) {
                    assertTrue(row.contains(token), token);
                }
                if (!engraver) assertTrue(row.contains("'L', DYE_OREDICTS_LENS[DYE_INDEX_Yellow]"));
                var json = JsonParser.parseString(Files.readString(root().resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b02/"
                    + tiers.get(i) + (engraver ? "_laser_engraver_" : "_laser_welder_") + id + ".json"))).getAsJsonObject();
                assertEquals(Integer.toString(line), json.getAsJsonObject("source").get("legacyLines").getAsString());
                assertEquals("gt6modern:machine/basic_processing/" + id, json.getAsJsonObject("result").get("id").getAsString());
                assertEquals(1, json.getAsJsonObject("result").get("count").getAsInt());
                assertFalse(json.get("mirrored").getAsBoolean());
                assertEquals("gt6modern:circuit" + (3 + i), json.getAsJsonObject("key").getAsJsonObject("C")
                    .getAsJsonObject("ingredient").get("tag").getAsString());
            }
        }
        var mt = Files.readString(legacy("gregapi/data/MT.java")).replaceAll("\\s+", "");
        assertTrue(mt.contains("Electric_T={TinAlloy,SteelGalvanized,Al,StainlessSteel,Cr,Ti,"));
        var clay = Files.readAllLines(legacy("gregapi/load/LoaderItemData.java"));
        assertTrue(clay.get(733 - 1).contains("OD.craftingHardenedClay") && clay.get(733 - 1).contains("Blocks.hardened_clay"));
        assertTrue(clay.get(734 - 1).contains("OD.craftingHardenedClay") && clay.get(734 - 1).contains("Blocks.stained_hardened_clay"));
        var rereg = Files.readAllLines(legacy("gregapi/load/LoaderOreDictReRegistrations.java"));
        assertTrue(rereg.get(634 - 1).contains("\"plateCeramic\"") && rereg.get(634 - 1).contains("OD.craftingHardenedClay"));
        for (int tier = 3; tier <= 8; tier++) {
            var token = "addReRegistration(OD_CIRCUITS[" + (tier + 1) + "],OD_CIRCUITS[" + tier + "])";
            assertTrue(rereg.get(374 + tier).replaceAll("\\s+", "").contains(token), token);
        }
        var cs = Files.readString(legacy("gregapi/data/CS.java"));
        assertTrue(cs.contains("DYE_INDEX_Yellow        = 11") && cs.contains("\"craftingLensYellow\""));
        var catalog = JsonParser.parseString(Files.readString(root().resolve("migration/generated/material-catalog.json"))).getAsJsonObject();
        String[][] yellow = {{"DiamondYellow","yellow_diamond"}, {"DiamondIndustrial","diamond_industrial"},
            {"Heliodor","heliodor"}, {"YellowSapphire","yellow_sapphire"}, {"Andradite","andradite"},
            {"JasperRainforest","rainforest_jasper"}, {"JasperYellow","yellow_jasper"}, {"TigerEyeYellow","tiger_eye"},
            {"TigerIron","tiger_iron"}, {"AventurineYellow","yellow_aventurine"}, {"AmberGolden","golden_amber"}, {"InfusedAir","infused_air"}};
        var actualMt = Files.readAllLines(legacy("gregapi/data/MT.java"));
        for (var pair : yellow) {
            assertTrue(actualMt.stream().anyMatch(row -> row.stripLeading().startsWith(pair[0] + " ")
                && row.contains("DYE_INDEX_Yellow")), pair[0]);
            assertTrue(catalog.getAsJsonArray("identities").asList().stream().anyMatch(value -> {
                var material = value.getAsJsonObject();
                return material.get("legacySymbol").getAsString().equals("MT." + pair[0])
                    && material.get("modernId").getAsString().equals("gt6modern:" + pair[1]);
            }), pair[1]);
        }
        assertTrue(Files.readString(legacy("gregapi/util/CR.java")).contains(
            "case 'd': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.screwdriver"));
        assertTrue(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Screwdriver.java"))
            .matches("(?s).*getToolDamagePerContainerCraft\\(\\)\\s*\\{\\s*return 400;.*"));
    }

    private static Path root() { return Path.of(System.getProperty("gt6modern.repoRoot")); }
    private static Path legacy(String path) { return root().resolve("legacy-reference/src/main/java/" + path); }
}
