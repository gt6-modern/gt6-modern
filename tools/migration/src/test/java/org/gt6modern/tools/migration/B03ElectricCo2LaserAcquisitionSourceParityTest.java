// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B03ElectricCo2LaserAcquisitionSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}

    @Test void fiveExactPinnedCo2RowsPhysicalCableWidthsAndExistingCircuitTiers()throws Exception{
        var rows=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        assertTrue(rows.get(928).contains("aClass = MultiTileEntityLaserElectric.class"));
        var shapes=List.of(List.of(" L "," W ","CMC"),List.of("L L","W W","CMC"),
            List.of("LLL","WWW","CMC"),List.of("L L","LWL","CMC"),List.of("LLL","LWL","CMC"));
        var casing=List.of("steel_galvanized","aluminium","stainless_steel","chromium","titanium");
        var cableMaterials=List.of("tin","copper","gold","aluminium","platinum");
        int[] cableIds={28066,28366,28716,29019,29269},widths={1,1,1,4,4},solids={5,7,9,8,9};
        var content=CompleteContentCatalog.loadDefault();var transport=CompleteTransportCatalog.loadDefault();
        for(int i=0;i<5;i++){
            int line=930+i,id=10101+i;String row=rows.get(line-1);
            var pattern=shapes.get(i);
            assertTrue(row.contains("\""+String.join("\", \"",pattern)+"\""),"exact source spaces "+line);
            var compact=row.replaceAll("\\s+","");
            for(var token:List.of("MT.DATA.Electric_T["+(i+1)+"]",","+id+",10071,",
                "'M',OP.casingMachine.dat(aMat)","'L',IL.Comp_Laser_Gas_CO2","'C',OD_CIRCUITS["+(i+1)+"]",
                "'W',MT.DATA.CABLES_0"+widths[i]+"["+(i+1)+"]"))assertTrue(compact.contains(token),line+" "+token);
            assertEquals(solids[i],String.join("",pattern).chars().filter(c->c!=' ').count());
            assertTrue(content.supports(MaterialId.gt6Modern(casing.get(i)),"casing_machine"));
            var cable=transport.byLegacyId(cableIds[i]).orElseThrow();
            assertEquals(TransportKind.ELECTRIC_CABLE,cable.kind());
            assertEquals("cable_gt%02d".formatted(widths[i]),cable.variant());
            assertEquals(MaterialId.gt6Modern(cableMaterials.get(i)),cable.materialId());
            if(i==1){
                var annealed=transport.byLegacyId(28416).orElseThrow();
                assertEquals(TransportKind.ELECTRIC_CABLE,annealed.kind());
                assertEquals("cable_gt01",annealed.variant());
                assertEquals(MaterialId.gt6Modern("annealed_copper"),annealed.materialId());
            }
            var j=JsonParser.parseString(Files.readString(root().resolve(
                "neoforge/src/generated/resources/data/gt6modern/recipe/b03/electric_co2_laser_"+id+".json"))).getAsJsonObject();
            assertFalse(j.get("mirrored").getAsBoolean());
            assertEquals(pattern,j.getAsJsonArray("pattern").asList().stream().map(v->v.getAsString()).toList());
            assertEquals(Integer.toString(line),j.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("MultiTileEntityLaserElectric",j.getAsJsonObject("source").get("legacySymbol").getAsString());
            assertTrue(j.getAsJsonObject("source").get("sourceEntryKey").getAsString()
                .endsWith("@3703e40308c8c030763fd6297dea8b210d2a77b1"));
            assertEquals("gt6modern:machine/laser_chain/"+id,j.getAsJsonObject("result").get("id").getAsString());
            assertEquals("gt6modern:circuit"+(i+1),j.getAsJsonObject("key").getAsJsonObject("C").getAsJsonObject("ingredient").get("tag").getAsString());
        }
        var mt=Files.readAllLines(legacy("gregapi/data/MT.java"));
        assertTrue(mt.get(3690).matches(".*Electric_T\\s*=\\s*\\{TinAlloy\\s*,\\s*SteelGalvanized\\s*,\\s*Al\\s*,\\s*StainlessSteel\\s*,\\s*Cr\\s*,\\s*Ti\\s*,.*"));
        assertTrue(mt.get(3630).contains("CABLES_01"));
        assertTrue(mt.get(3648).contains("CABLES_04"));
        var symbols=List.of("Pb","Sn","ANY.Cu","Au","Al","Pt");
        for(int i=0;i<symbols.size();i++){
            assertTrue(mt.get(3631+i).contains("OP.cableGt01.dat("+symbols.get(i)+")"));
            assertTrue(mt.get(3649+i).contains("OP.cableGt04.dat("+symbols.get(i)+")"));
        }
        assertTrue(Files.readAllLines(legacy("gregapi/data/ANY.java")).get(124).contains("addReRegistrationToThis(MT.Cu, MT.AnnealedCopper)"));
        assertTrue(Files.readAllLines(legacy("gregtech/items/MultiItemTechnological.java")).get(393)
            .matches(".*IL\\.Comp_Laser_Gas_CO2\\s*\\.set\\(addItem\\(11008,.*"));
    }
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String p){return root().resolve("legacy-reference/src/main/java/"+p);}
}
