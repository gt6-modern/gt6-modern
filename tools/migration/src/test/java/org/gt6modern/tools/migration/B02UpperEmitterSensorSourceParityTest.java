// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B02UpperEmitterSensorSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}

    @Test void exactEightSourceRowsAndNativeTransportIdentity() throws Exception {
        var tech=Files.readAllLines(legacy("gregtech/items/MultiItemTechnological.java"));
        assertTrue(compact(tech.get(54)).contains("IL.EMITTERS[i].set(addItem(12120+i,"));
        assertTrue(compact(tech.get(55)).contains("IL.SENSORS[i].set(addItem(12140+i,"));
        var mt=compact(Files.readString(legacy("gregapi/data/MT.java")));
        assertTrue(mt.contains("Electric_T={TinAlloy,SteelGalvanized,Al,StainlessSteel,Cr,Ti,"));
        for(String prefix:List.of("wireGt01","wireGt04","cableGt01")){
            String table=switch(prefix){case "wireGt01"->"WIRES_01";case "wireGt04"->"WIRES_04";default->"CABLES_01";};
            assertTrue(mt.contains(table+"={OP."+prefix+".dat(Pb),OP."+prefix+".dat(Sn),OP."+prefix+
                ".dat(ANY.Cu),OP."+prefix+".dat(Au),OP."+prefix+".dat(Al),OP."+prefix+".dat(Pt),"));
        }
        var phases=List.of("ANY.SiO2","ANY.Emerald","MT.EnderPearl","MT.EnderEye");
        var names=List.of("mv","hv","ev","iv");
        for(int i=2;i<=5;i++)for(boolean emitter:new boolean[]{true,false}){
            int line=(emitter?436:447)+i,id=(emitter?12120:12140)+i;
            String kind=emitter?"EMITTERS":"SENSORS";
            var raw=tech.get(line-1);
            assertTrue(raw.contains(emitter?"\"SPC\", \"WQP\", \"CWS\"":"\"P Q\", \"PS \", \"CPP\""));
            var src=compact(raw);
            assertTrue(src.contains("CR.shaped(IL."+kind+"["+i+"].get(1),CR.DEF_REV,"+
                (emitter?"\"SPC\",\"WQP\",\"CWS\"":"\"PQ\",\"PS\",\"CPP\"")+
                ",'Q',OP.gem.dat("+phases.get(i-2)+"),'S',MT.DATA."+(emitter?"WIRES_04":"WIRES_01")+"["+i+
                "],'P',OP.plateCurved.dat(MT.DATA.Electric_T["+i+"]),'C',OD_CIRCUITS["+i+"]"+
                (emitter?",'W',MT.DATA.CABLES_01["+i+"]":"")+");"),"pinned source "+line);
            var json=JsonParser.parseString(Files.readString(root().resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b02/compact_"+
                names.get(i-2)+"_"+(emitter?"emitter_":"sensor_")+id+".json"))).getAsJsonObject();
            assertEquals("gt6modern:standalone_multi_item_technological_"+id,json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(Integer.toString(line),json.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("IL."+kind+"["+i+"]",json.getAsJsonObject("source").get("legacySymbol").getAsString());
            assertFalse(json.get("mirrored").getAsBoolean());
        }
        var transport=JsonParser.parseString(Files.readString(root().resolve("migration/generated/energy-transport-cover-catalog.json"))).getAsJsonObject();
        int[][] ids={{28350,28353,28366},{28400,28403,28416},{28700,28703,28716},{29000,29003,29016},{29250,29253,29266}};
        var materials=List.of("copper","annealed_copper","gold","aluminium","platinum");
        var variants=List.of("wire_gt01","wire_gt04","cable_gt01");
        for(int i=0;i<ids.length;i++)for(int j=0;j<3;j++){
            int id=ids[i][j];
            var entry=transport.getAsJsonArray("transportDefinitions").asList().stream().map(e->e.getAsJsonObject())
                .filter(e->e.get("legacyNumericId").getAsInt()==id).findFirst().orElseThrow();
            assertEquals("gt6modern:"+materials.get(i),entry.get("materialId").getAsString());
            assertEquals(variants.get(j),entry.get("variant").getAsString());
            assertEquals("gt6modern:transport/"+(j==2?"electric_cable/":"electric_wire/")+id,entry.get("id").getAsString());
        }
    }

    @Test void fixedPhaseSourceMembershipAndExplicitVanillaTargets() throws Exception {
        var targets=Files.readAllLines(legacy("gregapi/load/LoaderUnificationTargets.java"));
        for(String[] row:new String[][]{{"EnderEye","ender_eye"},{"EnderPearl","ender_pearl"},{"Emerald","emerald"},{"NetherQuartz","quartz"}}){
            assertTrue(targets.subList(1288,1295).stream().map(B02UpperEmitterSensorSourceParityTest::compact)
                .anyMatch(s->s.contains("setTarget(OP.gem,MT."+row[0]+",ST.make(Items."+row[1]+",1,0))")));
        }
        assertEquals(Set.of("copper","annealed_copper"),RuleMaterialProfiles.members("Cu").stream()
            .map(p->p.materialId().value().path()).collect(java.util.stream.Collectors.toSet()));
        assertTrue(CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("ender_pearl"),"gem",1).isEmpty(),
            "native pearl comes from the explicit pinned vanilla target, not a synthetic generic form");
        assertEquals("minecraft:ender_eye",CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("ender_eye"),"gem",1)
            .orElseThrow().itemId().toString());
        var mt=Files.readAllLines(legacy("gregapi/data/MT.java"));
        for(String name:List.of("Emerald","Aquamarine","Morganite","Heliodor","Goshenite","Bixbite","Maxixe")){
            assertTrue(mt.subList(1370,1377).stream().map(B02UpperEmitterSensorSourceParityTest::compact)
                .anyMatch(s->s.startsWith(name+"=emerald(")));
        }
        assertTrue(compact(mt.get(1572)).contains("Emeradic=gem_aa(8379,\"Emeradic\",SET_EMERALD,0,255,0,127,Emerald,VALUABLE)"));
        assertTrue(compact(mt.get(1572)).contains(".setGenerifying(Emerald)"));
        assertTrue(compact(mt.get(331)).contains("staticOreDictMaterialgem_aa("));
        assertTrue(compact(mt.get(332)).contains(".steal(aCopy).setAllToTheOutputOf(aCopy)"));
        assertEquals("gt6modern:form_gem",CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("emeradic"),"gem",1)
            .orElseThrow().itemId().toString());
        var silica=new HashSet<>(Set.of("minecraft:quartz"));
        for(String name:List.of("milky_quartz","void_quartz","sunny_quartz","lavender_quartz","red_quartz","blaze_quartz",
            "smokey_quartz","mana_quartz","elven_quartz","quartz_black","certus_quartz","charged_certus_quartz",
            "fluix","quartzite","glass"))silica.add("gt6modern:form_gem/gt6modern:"+name);
        var emerald=new HashSet<>(Set.of("minecraft:emerald"));
        for(String name:List.of("aquamarine","morganite","heliodor","goshenite","bixbite","maxixe","emeradic"))
            emerald.add("gt6modern:form_gem/gt6modern:"+name);
        assertEquals(silica,phaseDescriptors("SiO2"));
        assertEquals(emerald,phaseDescriptors("Emerald"));
    }
    private static Set<String> phaseDescriptors(String group){
        var result=new HashSet<String>();
        for(var member:RuleMaterialProfiles.members(group))
            CatalogRecipeFormResolver.resolve(member.materialId(),"gem",1).ifPresent(stack->
                result.add(stack.itemId().toString()+(stack.components().isEmpty()?"":"/"+member.materialId().value())));
        return result;
    }
    private static String compact(String text){return text.replaceAll("\\s+","");}
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String path){return root().resolve("legacy-reference/src/main/java/"+path);}
}
