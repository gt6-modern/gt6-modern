// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.*;

class B03TransformerGearboxAcquisitionSourceParityTest {
    private static final int[] IDS={24808,24818,24778,24788,24798,24828,24838,24848,24858,24868,24878,24888,24898};
    private static final int[] LINES={1668,1677,1685,1693,1701,1709,1717,1725,1733,1741,1749,1757,1765};
    private static final String LOADER="gregtech/loaders/b/Loader_MultiTileEntities.java";
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}

    @Test void exactThirteenTransformerGearboxSourceRowsAndFunctionalAxles()throws Exception {
        var source=Files.readAllLines(legacy(LOADER));
        for(int i=0;i<IDS.length;i++) {
            int id=IDS[i],line=LINES[i];boolean wood=i==0,early=i<5;
            var row=source.get(line-1);
            assertTrue(row.matches(".*,[ ]*"+id+",[ ]*24819,[ ]*MultiTileEntityTransformerRotation.class.*"));
            assertTrue(row.contains(wood?"\"ASL\", \"SGS\", \"PSA\"":"\"ASL\", \"SGS\", \"MSA\""));
            String material=i==5?"ANY.Steel":"aMat";
            for(var token:List.of("'S', OP.gearGtSmall.dat("+material+")","'G', OP.gearGt.dat("+material+")",
                "'A', aRegistry.getItem("+(id-7)+")",early?"'L', OD.itemLubricantEarly,":"'L', OD.itemLubricant,"))
                assertTrue(row.contains(token),id+" "+token);
            if(wood)assertTrue(row.contains("'P', OP.plate.dat(aMat)"));
            else assertTrue(row.matches(".*'M', OP.casingMachineDouble[ ]*\\.dat\\("+material.replace(".","\\.")+"\\).*"));
            var axleRow=source.get(line-5);
            assertTrue(axleRow.matches(".*,[ ]*"+(id-7)+",[ ]*24819,[ ]*aClass.*"));
            assertTrue(axleRow.contains("OP.stickLong")&&axleRow.contains(wood?"\" r \"":"\" h \""));
            var path=root().resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b03/transformer_gearbox_"+id+".json");
            var json=JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            var provenance=json.getAsJsonObject("source");
            assertEquals("source/src/main/java/"+LOADER+"#L"+line+"#MultiTileEntityTransformerRotation@3703e40308c8c030763fd6297dea8b210d2a77b1",
                provenance.get("sourceEntryKey").getAsString());
            assertEquals(Integer.toString(line),provenance.get("legacyLines").getAsString());
            assertEquals("MultiTileEntityTransformerRotation",provenance.get("legacySymbol").getAsString());
            assertEquals("src/main/java/"+LOADER,provenance.get("legacyPath").getAsString());
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals("gt6modern:source_crafting",json.get("type").getAsString());
            assertEquals("gt6modern:machine/energy_converter/"+id,json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());
            assertEquals("gt6modern:transport/rotational_axle/"+(id-7),json.getAsJsonObject("key")
                .getAsJsonObject("A").getAsJsonObject("ingredient").get("item").getAsString());
            assertFalse(json.getAsJsonObject("key").has("w"));
            assertEquals(List.of("ASL","SGS",wood?"PSA":"MSA"),json.getAsJsonArray("pattern").asList().stream().map(x->x.getAsString()).toList());
        }
        var cr=Files.readAllLines(legacy("gregapi/util/CR.java"));
        assertTrue(cr.get(166).contains("DEF_REV_NCC = DEF_REV|NO_COLLISION_CHECK;"));
        assertTrue(Files.readAllLines(legacy("gregapi/block/multitileentity/MultiTileEntityRegistry.java")).get(207)
            .contains("CR.shaped(getItem(aClassContainer.mID), CR.DEF_REV_NCC, aRecipe)"));
    }
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String p){return root().resolve("legacy-reference/src/main/java/"+p);}
}
