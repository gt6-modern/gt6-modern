// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.*;
import java.util.List;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.junit.jupiter.api.*;

class B03ElectricEngineAcquisitionSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}

    @Test void fiveSourceRowsPinTriplePlatesMagnetizedLongRodBareWiresAndTwoTools()throws Exception{
        var rows=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        assertTrue(rows.get(831).contains("aClass = MultiTileEntityEngineElectric.class"));
        var wires=List.of("wireGt01.dat(ANY.Cu","wireGt02.dat(ANY.Cu","wireGt04.dat(MT.AnnealedCopper",
            "wireGt08.dat(MT.AnnealedCopper","wireGt16.dat(MT.AnnealedCopper");
        var magnetic=List.of("IronMagnetic","SteelMagnetic","SteelMagnetic","NeodymiumMagnetic","NeodymiumMagnetic");
        var materialIds=List.of("iron_magnetic","steel_magnetic","steel_magnetic","neodymium_magnetic","neodymium_magnetic");
        var own=List.of("steel_galvanized","aluminium","stainless_steel","chromium","titanium");
        int[] wireIds={28350,28351,28403,28407,28415},widths={1,2,4,8,16},magneticIds={8645,8646,8646,8647,8647};
        var materials=MaterialCatalog.loadDefault();var content=CompleteContentCatalog.loadDefault();
        var transports=CompleteTransportCatalog.loadDefault();
        for(int i=0;i<5;i++){
            int line=833+i,id=10011+i;var row=rows.get(line-1);
            assertTrue(row.contains("MT.DATA.Electric_T["+(i+1)+"]"));
            assertTrue(row.matches(".*,[ ]*"+id+",[ ]*1304,.*"));
            for(var token:List.of("\"PhP\", \"CIC\", \"PwP\"","'P', OP.plateTriple.dat(aMat)",
                "'I', OP.stickLong.dat(MT."+magnetic.get(i),wires.get(i)))
                assertTrue(row.contains(token),token);
            var magneticMaterial=materials.resolveLegacySymbol("MT."+magnetic.get(i)).orElseThrow();
            assertEquals(MaterialId.gt6Modern(materialIds.get(i)),magneticMaterial.id());
            assertEquals(Integer.toString(magneticIds[i]),magneticMaterial.legacyId());
            assertTrue(content.supports(magneticMaterial.id(),"stick_long"));
            assertTrue(content.supports(MaterialId.gt6Modern(own.get(i)),"plate_triple"));
            var wire=transports.byLegacyId(wireIds[i]).orElseThrow();
            assertEquals(TransportKind.ELECTRIC_WIRE,wire.kind());
            assertEquals(MaterialId.gt6Modern(i<2?"copper":"annealed_copper"),wire.materialId());
            assertEquals("wire_gt%02d".formatted(widths[i]),wire.variant());
            if(i<2){
                var annealed=transports.byLegacyId(28400+i).orElseThrow();
                assertEquals(TransportKind.ELECTRIC_WIRE,annealed.kind());
                assertEquals(MaterialId.gt6Modern("annealed_copper"),annealed.materialId());
                assertEquals(wire.variant(),annealed.variant());
            }
            var json=JsonParser.parseString(Files.readString(root().resolve(
                "neoforge/src/generated/resources/data/gt6modern/recipe/b03/electric_engine_"+id+".json"))).getAsJsonObject();
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals(Integer.toString(line),json.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("MultiTileEntityEngineElectric",json.getAsJsonObject("source").get("legacySymbol").getAsString());
            assertEquals("gt6modern:machine/energy_converter/"+id,json.getAsJsonObject("result").get("id").getAsString());
            assertTrue(json.getAsJsonObject("source").get("sourceEntryKey").getAsString()
                .endsWith("@3703e40308c8c030763fd6297dea8b210d2a77b1"));
        }
        var mt=Files.readAllLines(legacy("gregapi/data/MT.java"));
        assertTrue(mt.get(3690).matches(".*Electric_T\\s*=\\s*\\{TinAlloy\\s*,\\s*SteelGalvanized\\s*,\\s*Al\\s*,\\s*StainlessSteel\\s*,\\s*Cr\\s*,\\s*Ti\\s*,.*"));
        for(int i=0;i<3;i++){
            var symbol=List.of("IronMagnetic","SteelMagnetic","NeodymiumMagnetic").get(i);
            assertTrue(mt.get(1726+i).matches(".*"+symbol+"\\s*=\\s*metalmachnd\\s*\\(\\s*"+(8645+i)+",.*"));
        }
        assertTrue(Files.readAllLines(legacy("gregapi/data/ANY.java")).get(124).contains("addReRegistrationToThis(MT.Cu, MT.AnnealedCopper)"));
        var tools=Files.readAllLines(legacy("gregapi/util/CR.java"));
        assertTrue(tools.get(345).contains("case 'h': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.hammer"));
        assertTrue(tools.get(357).contains("case 'w': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.wrench"));
        assertTrue(Files.readString(legacy("gregtech/items/tools/early/GT_Tool_HardHammer.java"))
            .matches("(?s).*getToolDamagePerContainerCraft\\(\\)\\s*\\{\\s*return 400;.*"));
        assertTrue(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Wrench.java"))
            .matches("(?s).*getToolDamagePerContainerCraft\\(\\)\\s*\\{\\s*return 800;.*"));
    }
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String p){return root().resolve("legacy-reference/src/main/java/"+p);}
}
