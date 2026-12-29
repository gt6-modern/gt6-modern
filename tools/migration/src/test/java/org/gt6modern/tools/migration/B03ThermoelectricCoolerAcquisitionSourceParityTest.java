// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.nio.file.*;
import java.util.List;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.junit.jupiter.api.*;

class B03ThermoelectricCoolerAcquisitionSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}

    @Test void fivePinnedSourceRowsUseInsulatedCablesSiliconCopperLayersAndTwoPhysicalTools()throws Exception {
        var rows=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        assertTrue(rows.get(983).contains("aClass = MultiTileEntityCoolerElectric.class"));
        var materialNames=List.of("steel_galvanized","aluminium","stainless_steel","chromium","titanium");
        var legacyPlates=List.of("plate","plateDouble","plateTriple","plateQuadruple","plateQuintuple");
        var modernPlates=List.of("plate","plate_double","plate_triple","plate_quadruple","plate_quintuple");
        var conductorMaterials=List.of("tin","copper","gold","aluminium","platinum");
        int[] cableIds={28066,28366,28716,29016,29266};
        var content=CompleteContentCatalog.loadDefault();var transport=CompleteTransportCatalog.loadDefault();
        for(int i=0;i<5;i++){
            int line=985+i,id=10161+i;
            var row=rows.get(line-1).replaceAll("\\s+","");
            for(String token:List.of("MT.DATA.Electric_T["+(i+1)+"]",","+id+",10161,",
                "\"WPw\",\"CMC\",\"xPW\"","'M',OP.casingMachine.dat(aMat)","'W',MT.DATA.CABLES_01["+(i+1)+"]",
                "'P',OP."+legacyPlates.get(i)+".dat(MT.Si)","'C',OP."+legacyPlates.get(i)+".dat(ANY.Cu)"))
                assertTrue(row.contains(token),line+" missing "+token);
            var wire=transport.byLegacyId(cableIds[i]).orElseThrow();
            assertEquals(TransportKind.ELECTRIC_CABLE,wire.kind());
            assertEquals("cable_gt01",wire.variant());
            assertEquals(MaterialId.gt6Modern(conductorMaterials.get(i)),wire.materialId());
            if(i==1){
                var annealed=transport.byLegacyId(28416).orElseThrow();
                assertEquals(TransportKind.ELECTRIC_CABLE,annealed.kind());
                assertEquals("cable_gt01",annealed.variant());assertEquals(MaterialId.gt6Modern("annealed_copper"),annealed.materialId());
            }
            for(String material:List.of("silicon","copper","annealed_copper"))
                assertTrue(content.supports(MaterialId.gt6Modern(material),modernPlates.get(i)),material+" "+modernPlates.get(i));
            assertTrue(content.supports(MaterialId.gt6Modern(materialNames.get(i)),"casing_machine"));
            var json=JsonParser.parseString(Files.readString(root().resolve(
                "neoforge/src/generated/resources/data/gt6modern/recipe/b03/thermoelectric_cooler_"+id+".json"))).getAsJsonObject();
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals(List.of("WPw","CMC","xPW"),json.getAsJsonArray("pattern").asList().stream().map(e->e.getAsString()).toList());
            var source=json.getAsJsonObject("source");
            assertEquals(Integer.toString(line),source.get("legacyLines").getAsString());
            assertEquals("MultiTileEntityCoolerElectric",source.get("legacySymbol").getAsString());
            assertTrue(source.get("sourceEntryKey").getAsString().endsWith("@3703e40308c8c030763fd6297dea8b210d2a77b1"));
            assertEquals("gt6modern:machine/energy_converter/"+id,json.getAsJsonObject("result").get("id").getAsString());
        }
        var mt=Files.readAllLines(legacy("gregapi/data/MT.java"));
        assertTrue(mt.get(3630).contains("CABLES_01 = {"));
        var cableMaterials=List.of("Pb","Sn","ANY.Cu","Au","Al","Pt");
        for(int i=0;i<cableMaterials.size();i++)
            assertTrue(mt.get(3631+i).contains("OP.cableGt01.dat("+cableMaterials.get(i)+")"));
        assertTrue(mt.get(569).replaceAll("\\s+","").contains("Si=silicon().setPriorityPrefix(5)"));
        assertTrue(mt.get(3690).matches(".*Electric_T\\s*=\\s*\\{TinAlloy\\s*,\\s*SteelGalvanized\\s*,\\s*Al\\s*,\\s*StainlessSteel\\s*,\\s*Cr\\s*,\\s*Ti\\s*,.*"));
        assertTrue(Files.readAllLines(legacy("gregapi/data/ANY.java")).get(124).contains("addReRegistrationToThis(MT.Cu, MT.AnnealedCopper)"));
        var cr=Files.readAllLines(legacy("gregapi/util/CR.java"));
        assertTrue(cr.get(357).contains("case 'w': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.wrench"));
        assertTrue(cr.get(358).contains("case 'x': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.wirecutter"));
        assertTrue(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Wrench.java"))
            .matches("(?s).*getToolDamagePerContainerCraft\\(\\)\\s*\\{\\s*return 800;.*"));
        assertTrue(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_WireCutter.java"))
            .matches("(?s).*getToolDamagePerContainerCraft\\(\\)\\s*\\{\\s*return 400;.*"));
    }

    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String p){return root().resolve("legacy-reference/src/main/java/"+p);}
}
