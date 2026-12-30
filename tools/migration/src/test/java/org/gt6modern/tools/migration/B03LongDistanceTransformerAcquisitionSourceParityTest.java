// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.*;
import java.util.List;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.junit.jupiter.api.*;

class B03LongDistanceTransformerAcquisitionSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}
    @Test void fivePinnedEndpointRowsExactMachineItemsAndInsulatedAnnealedCable()throws Exception {
        var rows=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        assertTrue(rows.get(907).contains("aClass = MultiTileEntityLongDistanceTransformer.class"));
        for(int i=0;i<5;i++){
            int line=909+i,id=10064+i,transformer=10044+i;var row=rows.get(line-1);
            assertTrue(row.matches(".*,[ ]*"+id+",[ ]*10060,.*"));
            assertTrue(row.contains("MT.DATA.Electric_T["+(i+4)+"]"));
            for(var token:List.of("\"WMW\", \"MxM\", \"WMW\"","'M', aRegistry.getItem("+transformer+")",
                "'W', OP.cableGt04.dat(MT.AnnealedCopper)"))assertTrue(row.contains(token),token);
            // The actual source row for the exact item consumed by the endpoint.
            var input=rows.get(880+i+4);
            assertTrue(input.matches(".*,[ ]*"+transformer+",[ ]*10041,.*"));
            assertTrue(input.contains("MT.DATA.Electric_T["+(i+4)+"]"));
            var result=JsonParser.parseString(Files.readString(root().resolve(
                "neoforge/src/generated/resources/data/gt6modern/recipe/b03/long_distance_transformer_"+id+".json"))).getAsJsonObject();
            assertEquals("gt6modern:source_crafting",result.get("type").getAsString());
            assertFalse(result.get("mirrored").getAsBoolean());
            assertEquals(Integer.toString(line),result.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("MultiTileEntityLongDistanceTransformer",result.getAsJsonObject("source").get("legacySymbol").getAsString());
            assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                result.getAsJsonObject("source").get("legacyPath").getAsString());
            assertEquals("gt6modern:machine/energy_converter/"+id,result.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,result.getAsJsonObject("result").get("count").getAsInt());
            assertTrue(result.getAsJsonObject("source").get("sourceEntryKey").getAsString().endsWith(
                "@3703e40308c8c030763fd6297dea8b210d2a77b1"));
            var key=result.getAsJsonObject("key");
            assertEquals("gt6modern:machine/energy_converter/"+transformer,
                key.getAsJsonObject("M").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("gt6modern:transport/electric_cable/28419",
                key.getAsJsonObject("W").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("craftingToolWireCutter",key.getAsJsonObject("x").get("tool").getAsString());
        }
        var transports=CompleteTransportCatalog.loadDefault();
        var wire=transports.byLegacyId(28419).orElseThrow();
        assertEquals(TransportKind.ELECTRIC_CABLE,wire.kind());
        assertEquals(MaterialId.gt6Modern("annealed_copper"),wire.materialId());
        assertEquals("cable_gt04",wire.variant());
        var cr=Files.readAllLines(legacy("gregapi/util/CR.java"));
        assertTrue(cr.get(160).contains("DEF = BUF|NO_REM"));
        assertTrue(cr.get(162).contains("DEF_REV = DEF|REV"));
        assertTrue(cr.get(166).contains("DEF_REV_NCC = DEF_REV|NO_COLLISION_CHECK;"));
        assertTrue(Files.readAllLines(legacy("gregapi/block/multitileentity/MultiTileEntityRegistry.java")).get(207)
            .contains("CR.shaped(getItem(aClassContainer.mID), CR.DEF_REV_NCC, aRecipe)"));
        assertTrue(cr.get(358).contains("case 'x': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.wirecutter"));
        assertTrue(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_WireCutter.java"))
            .matches("(?s).*getToolDamagePerContainerCraft\\(\\)\\s*\\{\\s*return 400;.*"));
    }
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String p){return root().resolve("legacy-reference/src/main/java/"+p);}
}
