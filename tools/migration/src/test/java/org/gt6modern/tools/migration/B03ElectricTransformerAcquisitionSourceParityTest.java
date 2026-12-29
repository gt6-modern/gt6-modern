// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportKind;
import org.junit.jupiter.api.*;

class B03ElectricTransformerAcquisitionSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}

    @Test void ninePinnedRowsAndRegisteredPhysicalChoices()throws Exception {
        var rows=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        assertTrue(rows.get(879).contains("aClass = MultiTileEntityTransformerElectric.class"));
        var own=List.of("tin_alloy","steel_galvanized","aluminium","stainless_steel","chromium",
            "titanium","iridium","osmium_elemental","trinitanium");
        var symbols=List.of("TinAlloy","SteelGalvanized","Al","StainlessSteel","Cr","Ti","Ir","Os","Trinitanium");
        var mt=Files.readAllLines(legacy("gregapi/data/MT.java"));
        assertTrue(mt.get(3690).matches(".*Electric_T\\s*=\\s*\\{TinAlloy\\s*,\\s*SteelGalvanized\\s*,\\s*Al\\s*,\\s*StainlessSteel\\s*,\\s*Cr\\s*,\\s*Ti\\s*,\\s*Ir\\s*,\\s*Os\\s*,\\s*Trinitanium\\s*,.*"));
        var catalog=CompleteContentCatalog.loadDefault();var materials=MaterialCatalog.loadDefault();
        var transports=CompleteTransportCatalog.loadDefault();
        for(int i=0;i<9;i++){
            int line=881+i,id=10040+i;var row=rows.get(line-1);
            assertTrue(row.contains("MT.DATA.Electric_T["+i+"]"));
            assertTrue(row.matches(".*,[ ]*"+id+",[ ]*10041,.*"));
            for(var token:List.of("\"WIW\", \"XMx\", \"WIW\"","'M', OP.casingMachine.dat(aMat)",
                "'I', OP.plateDouble.dat(ANY.Iron)","'W', OP.wireGt01.dat("+(i<3?"ANY.Cu":"MT.AnnealedCopper")+")",
                "'X', OP.wireGt04.dat("+(i<3?"ANY.Cu":"MT.AnnealedCopper")+")"))assertTrue(row.contains(token),token);
            var identity=materials.resolveLegacySymbol("MT."+symbols.get(i)).orElseThrow().id();
            assertEquals(MaterialId.gt6Modern(own.get(i)),identity);assertTrue(catalog.supports(identity,"casing_machine"));
            var json=JsonParser.parseString(Files.readString(root().resolve(
                "neoforge/src/generated/resources/data/gt6modern/recipe/b03/electric_transformer_"+id+".json"))).getAsJsonObject();
            assertEquals("gt6modern:source_crafting",json.get("type").getAsString());
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals(Integer.toString(line),json.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("MultiTileEntityTransformerElectric",json.getAsJsonObject("source").get("legacySymbol").getAsString());
            assertEquals("gt6modern:machine/energy_converter/"+id,json.getAsJsonObject("result").get("id").getAsString());
            assertTrue(json.getAsJsonObject("source").get("sourceEntryKey").getAsString()
                .endsWith("@3703e40308c8c030763fd6297dea8b210d2a77b1"));
        }
        for(var id:List.of(28350,28353,28400,28403)){
            var wire=transports.byLegacyId(id).orElseThrow();
            assertEquals(TransportKind.ELECTRIC_WIRE,wire.kind());
            assertEquals(MaterialId.gt6Modern(id<28400?"copper":"annealed_copper"),wire.materialId());
            assertEquals(id%50==0?"wire_gt01":"wire_gt04",wire.variant());
        }
        var any=Files.readAllLines(legacy("gregapi/data/ANY.java"));
        assertTrue(any.get(118).contains("addReRegistrationToThis(MT.Fe, MT.WroughtIron, MT.IronCast, MT.IronCompressed, MT.PigIron, MT.MeteoricIron, MT.Meteorite, MT.Enori, MT.Steel, MT.Knightmetal, MT.MeteoricSteel)"));
        assertTrue(any.get(124).contains("addReRegistrationToThis(MT.Cu, MT.AnnealedCopper)"));
        var legacyIron=List.of("Fe","WroughtIron","IronCast","IronCompressed","PigIron","MeteoricIron",
            "Meteorite","Enori","Steel","Knightmetal","MeteoricSteel").stream()
            .map(symbol->materials.resolveLegacySymbol("MT."+symbol).orElseThrow().id()).collect(Collectors.toSet());
        var ruleIron=RuleMaterialProfiles.members("Iron").stream().map(p->p.materialId()).collect(Collectors.toSet());
        assertEquals(legacyIron,ruleIron);
        assertEquals(Set.of("iron","wrought_iron","cast_iron","iron_compressed","pig_iron","meteoric_iron",
            "meteorite","steel","knightmetal","meteoric_steel"),
            ruleIron.stream().filter(material->catalog.supports(material,"plate_double"))
                .map(material->material.value().path()).collect(Collectors.toSet()));
        assertFalse(catalog.supports(MaterialId.gt6Modern("enori"),"plate_double"));
        assertEquals(Set.of(MaterialId.gt6Modern("copper"),MaterialId.gt6Modern("annealed_copper")),
            RuleMaterialProfiles.members("Cu").stream().map(p->p.materialId()).collect(Collectors.toSet()));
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
