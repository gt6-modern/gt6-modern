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

class B03SmallBatteryBoxAcquisitionSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}

    @Test void ordinarySourceLoopAndFivePhysicalTierBindings()throws Exception{
        var root=Path.of(System.getProperty("gt6modern.repoRoot"));
        var legacy=root.resolve("legacy-reference/src/main/java");
        var row=Files.readAllLines(legacy.resolve("gregtech/loaders/b/Loader_MultiTileEntities.java"))
            .get(893).replaceAll("\\s+","");
        for(var literal:List.of("10080+i,10081,MultiTileEntityBatteryBox.class","NBT_INV_SIZE,4",
            "\"WCW\",\"WCW\",\"XMX\"","'C',MT.DATA.CABLES_01[i]","'W',MT.DATA.WIRES_01[i]",
            "'X',OD_CIRCUITS[i]","'M',OP.casingMachine.dat(MT.DATA.Electric_T[i])"))assertTrue(row.contains(literal),literal);
        var mt=Files.readAllLines(legacy.resolve("gregapi/data/MT.java"));
        var symbols=List.of("Sn","ANY.Cu","Au","Al","Pt");
        var physical=List.of("tin","copper","gold","aluminium","platinum");
        var casings=List.of("steel_galvanized","aluminium","stainless_steel","chromium","titanium");
        int[] wires={28050,28350,28700,29000,29250},cables={28066,28366,28716,29016,29266};
        assertTrue(mt.get(3690).matches(".*Electric_T\\s*=\\s*\\{TinAlloy\\s*,\\s*SteelGalvanized\\s*,\\s*Al\\s*,\\s*StainlessSteel\\s*,\\s*Cr\\s*,\\s*Ti\\s*,.*"));
        assertTrue(Files.readAllLines(legacy.resolve("gregapi/data/ANY.java")).get(124).contains("addReRegistrationToThis(MT.Cu, MT.AnnealedCopper)"));
        var content=CompleteContentCatalog.loadDefault();var catalog=CompleteTransportCatalog.loadDefault();
        for(int i=0;i<5;i++){
            assertTrue(mt.get(3596+i).contains("OP.wireGt01.dat("+symbols.get(i)+")"));
            assertTrue(mt.get(3632+i).contains("OP.cableGt01.dat("+symbols.get(i)+")"));
            assertTrue(content.supports(MaterialId.gt6Modern(casings.get(i)),"casing_machine"));
            verifyTransport(catalog,wires[i],TransportKind.ELECTRIC_WIRE,"wire_gt01",physical.get(i));
            verifyTransport(catalog,cables[i],TransportKind.ELECTRIC_CABLE,"cable_gt01",physical.get(i));
            int id=10081+i;
            var j=JsonParser.parseString(Files.readString(root.resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b03/small_battery_box_"+id+".json"))).getAsJsonObject();
            assertFalse(j.get("mirrored").getAsBoolean());
            assertEquals(List.of("WCW","WCW","XMX"),j.getAsJsonArray("pattern").asList().stream().map(v->v.getAsString()).toList());
            assertEquals("894",j.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("MultiTileEntityBatteryBox",j.getAsJsonObject("source").get("legacySymbol").getAsString());
            assertEquals("gt6modern:machine/battery_box/"+id,j.getAsJsonObject("result").get("id").getAsString());
            assertEquals("gt6modern:circuit"+(i+1),j.getAsJsonObject("key").getAsJsonObject("X").getAsJsonObject("ingredient").get("tag").getAsString());
        }
        verifyTransport(catalog,28400,TransportKind.ELECTRIC_WIRE,"wire_gt01","annealed_copper");
        verifyTransport(catalog,28416,TransportKind.ELECTRIC_CABLE,"cable_gt01","annealed_copper");
    }
    @Test void largeSourceLoopAndFivePhysicalTierBindings()throws Exception{
        var root=Path.of(System.getProperty("gt6modern.repoRoot"));
        var legacy=root.resolve("legacy-reference/src/main/java");
        var row=Files.readAllLines(legacy.resolve("gregtech/loaders/b/Loader_MultiTileEntities.java"))
            .get(894).replaceAll("\\s+","");
        for(var literal:List.of("10090+i,10081,MultiTileEntityBatteryBoxLarge.class","NBT_INV_SIZE,16",
            "\"WCW\",\"WCW\",\"XMX\"","'C',MT.DATA.CABLES_04[i]","'W',MT.DATA.WIRES_04[i]",
            "'X',OD_CIRCUITS[i]","'M',aRegistry.getItem(10040+i)"))assertTrue(row.contains(literal),literal);
        var mt=Files.readAllLines(legacy.resolve("gregapi/data/MT.java"));
        var symbols=List.of("Sn","ANY.Cu","Au","Al","Pt");
        var physical=List.of("tin","copper","gold","aluminium","platinum");
        int[] wires={28053,28353,28703,29003,29253},cables={28069,28369,28719,29019,29269};
        var catalog=CompleteTransportCatalog.loadDefault();
        for(int i=0;i<5;i++){
            assertTrue(mt.get(3614+i).contains("OP.wireGt04.dat("+symbols.get(i)+")"));
            assertTrue(mt.get(3650+i).contains("OP.cableGt04.dat("+symbols.get(i)+")"));
            verifyTransport(catalog,wires[i],TransportKind.ELECTRIC_WIRE,"wire_gt04",physical.get(i));
            verifyTransport(catalog,cables[i],TransportKind.ELECTRIC_CABLE,"cable_gt04",physical.get(i));
            int id=10091+i;
            var j=JsonParser.parseString(Files.readString(root.resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b03/large_battery_box_"+id+".json"))).getAsJsonObject();
            assertFalse(j.get("mirrored").getAsBoolean());
            assertEquals(List.of("WCW","WCW","XMX"),j.getAsJsonArray("pattern").asList().stream().map(v->v.getAsString()).toList());
            assertEquals("895",j.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("MultiTileEntityBatteryBoxLarge",j.getAsJsonObject("source").get("legacySymbol").getAsString());
            assertEquals("gt6modern:machine/battery_box/"+id,j.getAsJsonObject("result").get("id").getAsString());
            assertEquals("gt6modern:circuit"+(i+1),j.getAsJsonObject("key").getAsJsonObject("X").getAsJsonObject("ingredient").get("tag").getAsString());
            assertEquals("gt6modern:machine/energy_converter/"+(10041+i),j.getAsJsonObject("key").getAsJsonObject("M").getAsJsonObject("ingredient").get("item").getAsString());
        }
        verifyTransport(catalog,28403,TransportKind.ELECTRIC_WIRE,"wire_gt04","annealed_copper");
        verifyTransport(catalog,28419,TransportKind.ELECTRIC_CABLE,"cable_gt04","annealed_copper");
    }
    private static void verifyTransport(CompleteTransportCatalog catalog,int id,TransportKind kind,String variant,String material){
        var entry=catalog.byLegacyId(id).orElseThrow();
        assertEquals(kind,entry.kind());assertEquals(variant,entry.variant());assertEquals(MaterialId.gt6Modern(material),entry.materialId());
    }
}
