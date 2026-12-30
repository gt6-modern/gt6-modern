// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.*;

class B03RotationEngineAcquisitionSourceParityTest {
    private static final int[] IDS={24807,24817,24777,24787,24797,24827,24837,24847,24857,24867,24877,24887,24897};
    private static final int[] LINES={1667,1676,1684,1692,1700,1708,1716,1724,1732,1740,1748,1756,1764};
    private static final String LOADER="gregtech/loaders/b/Loader_MultiTileEntities.java";
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}

    @Test void exactThirteenEngineSourceRowsAndFunctionalAxles()throws Exception {
        var source=Files.readAllLines(legacy(LOADER));
        for(int i=0;i<IDS.length;i++) {
            int id=IDS[i],line=LINES[i];boolean wood=i==0,early=i<5;
            var row=source.get(line-1);
            assertTrue(row.matches(".*,[ ]*"+id+",[ ]*24819,[ ]*MultiTileEntityEngineRotation.class.*"));
            assertTrue(row.contains(wood?"\"PSP\", \"wAL\", \"GAG\"":"\"SAS\", \"wML\", \"GAG\""));
            String material=i==5?"ANY.Steel":"aMat";
            for(var token:List.of("'S', OP.gearGtSmall.dat("+material+")","'G', OP.gearGt.dat("+material+")",
                "'A', aRegistry.getItem("+(id-6)+")",early?"'L', OD.itemLubricantEarly,":"'L', OD.itemLubricant,"))
                assertTrue(row.contains(token),id+" "+token);
            if(wood)assertTrue(row.contains("'P', OP.plate.dat(aMat)"));
            else assertTrue(row.matches(".*'M', OP.casingMachine[ ]*\\.dat\\("+material.replace(".","\\.")+"\\).*"));
            var axleRow=source.get(line-4);
            assertTrue(axleRow.matches(".*,[ ]*"+(id-6)+",[ ]*24819,[ ]*aClass.*"));
            assertTrue(axleRow.contains("OP.stickLong")&&axleRow.contains(wood?"\" r \"":"\" h \""));
            var path=root().resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b03/rotation_engine_"+id+".json");
            var json=JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            var provenance=json.getAsJsonObject("source");
            assertEquals("source/src/main/java/"+LOADER+"#L"+line+"#MultiTileEntityEngineRotation@3703e40308c8c030763fd6297dea8b210d2a77b1",
                provenance.get("sourceEntryKey").getAsString());
            assertEquals(Integer.toString(line),provenance.get("legacyLines").getAsString());
            assertEquals("MultiTileEntityEngineRotation",provenance.get("legacySymbol").getAsString());
            assertEquals("src/main/java/"+LOADER,provenance.get("legacyPath").getAsString());
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals("gt6modern:source_crafting",json.get("type").getAsString());
            assertEquals("gt6modern:machine/energy_converter/"+id,json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());
            assertEquals("gt6modern:transport/rotational_axle/"+(id-6),json.getAsJsonObject("key")
                .getAsJsonObject("A").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("craftingToolWrench",json.getAsJsonObject("key").getAsJsonObject("w").get("tool").getAsString());
        }
        var cr=Files.readAllLines(legacy("gregapi/util/CR.java"));
        assertTrue(cr.get(166).contains("DEF_REV_NCC = DEF_REV|NO_COLLISION_CHECK;"));
        assertTrue(Files.readAllLines(legacy("gregapi/block/multitileentity/MultiTileEntityRegistry.java")).get(207)
            .contains("CR.shaped(getItem(aClassContainer.mID), CR.DEF_REV_NCC, aRecipe)"));
        assertTrue(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Wrench.java"))
            .matches("(?s).*getToolDamagePerContainerCraft\\(\\)\\s*\\{\\s*return 800;.*"));
    }
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String p){return root().resolve("legacy-reference/src/main/java/"+p);}
}
