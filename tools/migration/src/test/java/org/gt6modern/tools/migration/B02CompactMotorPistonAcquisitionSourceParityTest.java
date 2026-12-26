// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B02CompactMotorPistonAcquisitionSourceParityTest {
    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }

    @Test void compactMotorAndPistonKeepPinnedRowsAndRegisteredSourceComponents() throws Exception {
        var lines=Files.readAllLines(legacy("gregtech/items/MultiItemTechnological.java"));
        assertTrue(compact(lines.get(49-1)).contains("IL.MOTORS[i].set(addItem(12000+i,"));
        assertTrue(compact(lines.get(52-1)).contains("IL.PISTONS[i].set(addItem(12060+i,"));
        String[] names={"tier1_motor_iron_magnetic","tier1_motor_steel_magnetic","tier2_motor","tier3_motor","tier4_motor","tier5_motor"};
        int[] tiers={1,1,2,3,4,5};
        String[] magnets={"IronMagnetic","SteelMagnetic","SteelMagnetic","SteelMagnetic","NeodymiumMagnetic","NeodymiumMagnetic"};
        for(int i=0;i<names.length;i++) {
            int line=407+i,tier=tiers[i];
            var source=compact(lines.get(line-1));
            assertTrue(source.contains("CR.shaped(IL.MOTORS["+tier+"].get(1),CR."+(i==1?"DEF,":"DEF_REV,")));
            assertTrue(source.contains("\"CWR\",\"WIW\",\"PWC\""));
            assertTrue(source.contains("'I',OP.stick.dat(MT."+magnets[i]+")"));
            assertTrue(source.contains("'P',OP.plateCurved.dat(MT.DATA.Electric_T["+tier+"])"));
            assertTrue(source.contains("'R',OP.stick.dat(MT.DATA.Electric_T["+tier+"])"));
            assertTrue(source.contains("'W',OP.wireGt0"+tier+".dat("+(tier<=3?"ANY.Cu":"MT.AnnealedCopper")+")"));
            assertTrue(source.contains("'C',MT.DATA.CABLES_01["+tier+"]"));
            verifyGenerated(names[i],line,12000+tier,List.of("CWR","WIW","PWC"));
        }
        var pistonSource=compact(lines.get(421-1));
        assertTrue(pistonSource.contains("CR.shaped(IL.PISTONS[i].get(1),CR.DEF_REV,\"TPP\",\"dSS\",\"TMG\""));
        for(String token:List.of("'M',IL.MOTORS[i]","'P',OP.plate.dat(MT.DATA.Electric_T[i])",
            "'S',OP.stick.dat(MT.DATA.Electric_T[i])","'G',OP.gearGtSmall.dat(MT.DATA.Electric_T[i])",
            "'T',OP.screw.dat(MT.DATA.Electric_T[i])")) assertTrue(pistonSource.contains(token),token);
        for(int i=1;i<=5;i++) {
            var json=verifyGenerated("tier"+i+"_piston",421,12060+i,List.of("TPP","dSS","TMG"));
            assertEquals("gt6modern:standalone_multi_item_technological_"+(12000+i),
                json.getAsJsonObject("key").getAsJsonObject("M").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("craftingToolScrewdriver",json.getAsJsonObject("key").getAsJsonObject("d").get("tool").getAsString());
        }
        var il=compact(Files.readString(legacy("gregapi/data/IL.java")));
        assertTrue(il.contains("MOTORS={Electric_Motor_ULV,Electric_Motor_LV,Electric_Motor_MV,Electric_Motor_HV,Electric_Motor_EV,Electric_Motor_IV,"));
        assertTrue(il.contains("PISTONS={Electric_Piston_ULV,Electric_Piston_LV,Electric_Piston_MV,Electric_Piston_HV,Electric_Piston_EV,Electric_Piston_IV,"));
        var mt=compact(Files.readString(legacy("gregapi/data/MT.java")));
        assertTrue(mt.contains("Electric_T={TinAlloy,SteelGalvanized,Al,StainlessSteel,Cr,Ti,"));
        assertTrue(mt.contains("CABLES_01={OP.cableGt01.dat(Pb),OP.cableGt01.dat(Sn),OP.cableGt01.dat(ANY.Cu),OP.cableGt01.dat(Au),OP.cableGt01.dat(Al),OP.cableGt01.dat(Pt),"));
        var cr=compact(Files.readString(legacy("gregapi/util/CR.java")));
        assertTrue(cr.contains("longDEF=BUF|NO_REM;"));
        assertTrue(cr.contains("longDEF_REV=DEF|REV;")&&cr.contains("longDEF_MIR=DEF|MIR;"));
        assertTrue(Files.readString(legacy("gregapi/util/CR.java")).contains(
            "case 'd': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.screwdriver"));
        assertTrue(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Screwdriver.java"))
            .matches("(?s).*getToolDamagePerContainerCraft\\(\\)\\s*\\{\\s*return 400;.*"));

        var transport=JsonParser.parseString(Files.readString(root().resolve("migration/generated/energy-transport-cover-catalog.json")))
            .getAsJsonObject().getAsJsonArray("transportDefinitions");
        checkTransport(transport,28066,"tin","cable_gt01","ELECTRIC_CABLE");
        checkTransport(transport,28366,"copper","cable_gt01","ELECTRIC_CABLE");
        checkTransport(transport,28416,"annealed_copper","cable_gt01","ELECTRIC_CABLE");
        checkTransport(transport,28716,"gold","cable_gt01","ELECTRIC_CABLE");
        checkTransport(transport,29016,"aluminium","cable_gt01","ELECTRIC_CABLE");
        checkTransport(transport,29266,"platinum","cable_gt01","ELECTRIC_CABLE");
        for(int i=0;i<3;i++) {
            checkTransport(transport,28350+i,"copper","wire_gt0"+(i+1),"ELECTRIC_WIRE");
            checkTransport(transport,28400+i,"annealed_copper","wire_gt0"+(i+1),"ELECTRIC_WIRE");
        }
        checkTransport(transport,28403,"annealed_copper","wire_gt04","ELECTRIC_WIRE");
        checkTransport(transport,28404,"annealed_copper","wire_gt05","ELECTRIC_WIRE");
    }

    private static JsonObject verifyGenerated(String name,int line,int id,List<String> pattern) throws Exception {
        var json=JsonParser.parseString(Files.readString(root().resolve(
            "neoforge/src/generated/resources/data/gt6modern/recipe/b02/advanced/"+name+".json"))).getAsJsonObject();
        assertFalse(json.get("mirrored").getAsBoolean());
        assertEquals(pattern,json.getAsJsonArray("pattern").asList().stream().map(x->x.getAsString()).toList());
        assertEquals(Integer.toString(line),json.getAsJsonObject("source").get("legacyLines").getAsString());
        assertEquals("gt6modern:standalone_multi_item_technological_"+id,json.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());
        return json;
    }

    private static void checkTransport(com.google.gson.JsonArray data,int id,String material,String variant,String kind) {
        var entry=data.asList().stream().map(x->x.getAsJsonObject())
            .filter(x->x.get("legacyNumericId").getAsInt()==id).findFirst().orElseThrow();
        assertEquals("gt6modern:"+material,entry.get("materialId").getAsString());
        assertEquals(variant,entry.get("variant").getAsString());
        assertEquals(kind,entry.get("kind").getAsString());
    }

    private static String compact(String source) { return source.replaceAll("\\s+",""); }
    private static Path root() { return Path.of(System.getProperty("gt6modern.repoRoot")); }
    private static Path legacy(String path) { return root().resolve("legacy-reference/src/main/java/"+path); }
}
