// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import com.google.gson.*;
import org.junit.jupiter.api.*;

class B03LiquidMotorManufacturingSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}
    @Test void eightPinnedMotorDeclarationsRetainPatternMaterialAndNonMirroredFlag() throws Exception {
        var source=lines("gregtech/loaders/b/Loader_MultiTileEntities.java");
        int[] ids={9147,9146,9145,9148,9149,9197,9198,9199};
        String[] materials={"MT.Bronze","MT.ArsenicCopper","MT.ArsenicBronze","ANY.Steel","MT.Invar","MT.Ti","MT.TungstenSteel","MT.Ir"};
        for(int i=0;i<8;i++) {
            var s=source.get(721+i);
            for(var token:List.of("aMat = "+materials[i],""+ids[i],"\"PLP\", \"SMS\", \"GPC\"","OP.casingMachineDouble.dat(aMat)","OP.plateCurved.dat(aMat)","OP.stick.dat(aMat)","OP.gearGt.dat(aMat)","OP.gearGtSmall.dat(aMat)","OD.itemLubricant"))assertTrue(s.contains(token),token);
            var r=JsonParser.parseString(Files.readString(root().resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b03/liquid_motor_"+ids[i]+".json"))).getAsJsonObject();
            assertFalse(r.get("mirrored").getAsBoolean());assertEquals(""+(722+i),r.getAsJsonObject("source").get("legacyLines").getAsString());
            assertTrue(r.getAsJsonObject("source").get("sourceEntryKey").getAsString().endsWith("@3703e40308c8c030763fd6297dea8b210d2a77b1"));
        }
        assertTrue(String.join("\n",lines("gregapi/block/multitileentity/MultiTileEntityRegistry.java")).contains("CR.DEF_REV_NCC"));
    }
    @Test void concreteLubricantContainersHaveSourceVolumesRemaindersAndStackRules() throws Exception {
        var bottles=String.join("\n",lines("gregtech/items/MultiItemBottles.java"));
        assertTrue(bottles.contains("addItem(32764"));assertTrue(bottles.contains("OP.bottle.dat(MT.Lubricant)"));
        assertTrue(bottles.contains("return IL.Bottle_Empty.get(1)"));assertTrue(bottles.contains("ST.meta_(aStack) >= 32000 ? 64"));
        var tools=String.join("\n",lines("gregtech/items/MultiItemRandomTools.java"));
        for(var material:List.of("ANY.Cu","MT.Sn","MT.Zn","MT.Pb","MT.Bi","MT.Brass","MT.Bronze","MT.BismuthBronze","MT.Au"))assertTrue(tools.contains(material));
        assertTrue(tools.contains("OD.container1000lubricant"));
        var ore=String.join("\n",lines("gregapi/load/LoaderOreDictReRegistrations.java"));
        for(var token:List.of("bottleLubricant","bucketLubricant","container250lubricant","container1000lubricant","OD.itemLubricant"))assertTrue(ore.contains(token));
    }
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static List<String> lines(String path)throws Exception{return Files.readAllLines(root().resolve("legacy-reference/src/main/java/"+path));}
}
