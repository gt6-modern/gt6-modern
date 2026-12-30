// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B02AutocrafterAcquisitionSourceParityTest {
    private static final String PIN="3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static final String LOADER="src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
    private static final String TECH="src/main/java/gregtech/items/MultiItemTechnological.java";
    private static final List<String> MATERIALS=List.of("steel_galvanized","aluminium","stainless_steel","chromium","titanium");
    private static final List<Integer> CABLES=List.of(28066,28366,28716,29016,29266);

    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}

    @Test void exactFiveAutocrafterSourceRowsAndExistingRobotArmInputs() throws Exception {
        var loader=Files.readAllLines(root().resolve("legacy-reference/"+LOADER));
        var technology=Files.readAllLines(root().resolve("legacy-reference/"+TECH));
        assertTrue(compact(technology.get(53-1)).contains("IL.ROBOT_ARMS[i].set(addItem(12080+i,"));
        assertTrue(compact(technology.get(422-1)).contains("CR.shaped(IL.ROBOT_ARMS[i].get(1),CR.DEF_REV,"
            +"\"CCC\",\"MSM\",\"PES\",'M',IL.MOTORS[i],'C',MT.DATA.CABLES_01[i],'E',OD_CIRCUITS[i],"
            +"'S',OP.stick.dat(MT.DATA.Electric_T[i]),'P',IL.PISTONS[i])"));
        var il=compact(Files.readString(legacy("gregapi/data/IL.java")));
        assertTrue(il.contains("ROBOT_ARMS={Robot_Arm_ULV,Robot_Arm_LV,Robot_Arm_MV,Robot_Arm_HV,Robot_Arm_EV,Robot_Arm_IV,"));
        var mt=compact(Files.readString(legacy("gregapi/data/MT.java")));
        assertTrue(mt.contains("Electric_T={TinAlloy,SteelGalvanized,Al,StainlessSteel,Cr,Ti,"));
        assertTrue(mt.contains("CABLES_01={OP.cableGt01.dat(Pb),OP.cableGt01.dat(Sn),OP.cableGt01.dat(ANY.Cu),"
            +"OP.cableGt01.dat(Au),OP.cableGt01.dat(Al),OP.cableGt01.dat(Pt),"));
        var cs=compact(Files.readString(legacy("gregapi/data/CS.java")));
        assertTrue(cs.contains("OD_CIRCUITS={\"gt:circuit0\",\"gt:circuit1\",\"gt:circuit2\",\"gt:circuit3\",\"gt:circuit4\",\"gt:circuit5\",\"gt:circuit6\""));
        int[] nominal={32,128,512,2048,8192};
        var recipes=root().resolve("neoforge/src/generated/resources/data/gt6modern/recipe");
        for(int tier=1;tier<=5;tier++) {
            int id=20340+tier,line=1496+tier;String material=MATERIALS.get(tier-1);
            String src=compact(loader.get(line-1));
            assertTrue(src.contains("aMat=MT.DATA.Electric_T["+tier+"]"));
            assertTrue(src.contains(","+id+",20001,aClass,"));
            assertTrue(src.contains("NBT_INPUT,"+nominal[tier-1]+",NBT_TEXTURE,\"autocrafter\""));
            assertTrue(src.contains("NBT_ENERGY_ACCEPTED,TD.Energy.EU,NBT_RECIPEMAP,RM.Autocrafter"));
            assertTrue(src.contains("NBT_ENERGY_ACCEPTED_SIDES,SBIT_U|SBIT_D"));
            assertTrue(src.contains("\"WRW\",\"RwR\",\"CMC\",'M',OP.casingMachineDouble.dat(aMat),'C',OD_CIRCUITS["+tier
                +"],'W',MT.DATA.CABLES_01["+tier+"],'R',IL.ROBOT_ARMS["+tier+"]"));
            var target=read(recipes.resolve("b02/"+material+"_autocrafter_"+id+".json"));
            assertEquals(List.of("WRW","RwR","CMC"),rows(target));assertFalse(target.get("mirrored").getAsBoolean());
            assertResult(target,"gt6modern:machine/basic_processing/"+id);
            assertSource(target,LOADER,line,"MultiTileEntityBasicMachineElectric");
            var key=target.getAsJsonObject("key");
            assertEquals(Set.of("W","R","w","C","M"),key.keySet());
            assertItem(key,"R",techId(12080+tier));
            assertForm(key,"M",material,"casing_machine_double");
            assertTag(key,"C","gt6modern:circuit"+tier);
            assertEquals("craftingToolWrench",key.getAsJsonObject("w").get("tool").getAsString());
            var expectedCables=tier==2?List.of(cableId(28366),cableId(28416)):List.of(cableId(CABLES.get(tier-1)));
            assertEquals(expectedCables,cableChoices(key,"W"));
            // Exact existing B04 source dependency, not edited by this product.
            var arm=read(recipes.resolve("b04/robot_arm_cover/"+(12080+tier)+".json"));
            assertEquals(List.of("CCC","MSM","PES"),rows(arm));assertFalse(arm.get("mirrored").getAsBoolean());
            assertResult(arm,techId(12080+tier));assertSource(arm,TECH,422,"CR.shaped");
            var armKey=arm.getAsJsonObject("key");
            assertEquals(Set.of("C","M","S","P","E"),armKey.keySet());
            assertEquals(expectedCables,cableChoices(armKey,"C"));
            assertItem(armKey,"M",techId(12000+tier));assertItem(armKey,"P",techId(12060+tier));
            assertForm(armKey,"S",material,"stick");assertTag(armKey,"E","gt6modern:circuit"+tier);
        }
        var cr=compact(Files.readString(legacy("gregapi/util/CR.java")));
        assertTrue(cr.contains("case'w':tRecipeList.add(c);tRecipeList.add(OreDictToolNames.wrench);"));
        var wrench=compact(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Wrench.java")));
        assertTrue(wrench.contains("getToolDamagePerContainerCraft(){return800;}"));
    }

    @Test void actualPhysicalCablesAndExistingCircuitTagsBoundTheRepresentatives() throws Exception {
        var catalog=read(root().resolve("migration/generated/energy-transport-cover-catalog.json"));
        var materials=Map.of(28066,"tin",28366,"copper",28416,"annealed_copper",28716,"gold",29016,"aluminium",29266,"platinum");
        var lines=Map.of(28066,1914,28366,1918,28416,1919,28716,1924,29016,1932,29266,1938);
        var seen=new java.util.HashSet<Integer>();
        for(var entry:catalog.getAsJsonArray("transportDefinitions")) {
            var row=entry.getAsJsonObject();int id=row.get("legacyNumericId").getAsInt();
            if(!materials.containsKey(id))continue;
            assertTrue(seen.add(id));
            assertEquals(cableId(id),row.get("id").getAsString());
            assertEquals("gt6modern:"+materials.get(id),row.get("materialId").getAsString());
            assertEquals("cable_gt01",row.get("variant").getAsString());
            assertEquals(lines.get(id).intValue(),row.get("sourceLine").getAsInt());
        }
        assertEquals(materials.keySet(),seen);
        int representatives=0;
        var tags=root().resolve("neoforge/src/generated/resources/data/gt6modern/tags/item");
        for(int tier=1;tier<=8;tier++) {
            var expected=new ArrayList<String>();
            for(int id=30300+tier;id<=30306;id++)expected.add(techId(id));
            var actual=circuitMembers(tags,tier);
            assertEquals(expected,actual);
            if(tier<=5)representatives+=1+2*(actual.size()-1)+1+(tier==2?3:0);
        }
        assertEquals(43,representatives);
    }

    private static JsonObject read(Path path)throws Exception{return JsonParser.parseString(Files.readString(path)).getAsJsonObject();}
    private static List<String> rows(JsonObject json){return json.getAsJsonArray("pattern").asList().stream().map(x->x.getAsString()).toList();}
    private static void assertResult(JsonObject json,String id){
        var result=json.getAsJsonObject("result");assertEquals(id,result.get("id").getAsString());assertEquals(1,result.get("count").getAsInt());
    }
    private static void assertSource(JsonObject json,String path,int line,String symbol){
        var source=json.getAsJsonObject("source");
        assertEquals(path,source.get("legacyPath").getAsString());
        assertEquals(Integer.toString(line),source.get("legacyLines").getAsString());
        assertEquals(symbol,source.get("legacySymbol").getAsString());
        assertEquals("source/"+path+"#L"+line+"#"+symbol+"@"+PIN,source.get("sourceEntryKey").getAsString());
    }
    private static void assertItem(JsonObject key,String symbol,String item){
        assertEquals(item,key.getAsJsonObject(symbol).getAsJsonObject("ingredient").get("item").getAsString());
    }
    private static void assertTag(JsonObject key,String symbol,String tag){
        assertEquals(tag,key.getAsJsonObject(symbol).getAsJsonObject("ingredient").get("tag").getAsString());
    }
    private static void assertForm(JsonObject key,String symbol,String material,String form){
        var ingredient=key.getAsJsonObject(symbol).getAsJsonObject("ingredient");
        assertEquals("neoforge:components",ingredient.get("type").getAsString());
        assertEquals("gt6modern:form_"+form,ingredient.get("items").getAsString());
        assertEquals("gt6modern:"+material,ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
    }
    private static List<String> cableChoices(JsonObject key,String symbol){
        var ingredient=key.getAsJsonObject(symbol).get("ingredient");
        return ingredient.isJsonArray()?ingredient.getAsJsonArray().asList().stream().map(x->x.getAsJsonObject().get("item").getAsString()).toList()
            :List.of(ingredient.getAsJsonObject().get("item").getAsString());
    }
    private static List<String> circuitMembers(Path tags,int tier)throws Exception{
        var output=new ArrayList<String>();var json=read(tags.resolve("circuit"+tier+".json"));assertFalse(json.get("replace").getAsBoolean());
        for(var value:json.getAsJsonArray("values")){
            String id=value.getAsString();
            if(id.startsWith("#")){assertEquals("#gt6modern:circuit"+(tier+1),id);assertTrue(tier<8);output.addAll(circuitMembers(tags,tier+1));}
            else output.add(id);
        }
        return List.copyOf(output);
    }
    private static String techId(int id){return "gt6modern:standalone_multi_item_technological_"+id;}
    private static String cableId(int id){return "gt6modern:transport/electric_cable/"+id;}
    private static String compact(String s){return s.replaceAll("\\s+","");}
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String path){return root().resolve("legacy-reference/src/main/java/"+path);}
}
