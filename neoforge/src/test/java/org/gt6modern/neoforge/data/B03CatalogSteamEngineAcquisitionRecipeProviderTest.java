// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class B03CatalogSteamEngineAcquisitionRecipeProviderTest {
    private static final RegistryAccess REG=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final SourceCraftingRecipe.Serializer CODEC=new SourceCraftingRecipe.Serializer();
    private static final int[] IDS={1300,1301,1302,1312,1313,1309,1303,1310,1304,1311,1305,1306,1307,1308};
    private static final String[] MATS={"lead","tin_alloy","bronze","arsenic_copper","arsenic_bronze","brass","invar","ironwood","steel","fiery_steel","chromium","titanium","tungsten","tungstensteel"};
    private static final int[] MATERIAL_SLOTS={0,2,3,4,5,6,8};
    private record Row(int id,int line,String material,boolean strong){
        String plate(){return strong?"plate_dense":"plate_double";}
        String spring(){return strong?"spring":"spring_small";}
        String sourceForm(int slot){return slot==4?spring():slot==3||slot==5?"stick":plate();}
        List<String> members(){return material.equals("steel")?List.of("steel","knightmetal","meteoric_steel"):
            material.equals("tungsten")?List.of("tungsten","tungsten_sintered"):List.of(material);}
        String result(){return "gt6modern:machine/steam_engine/"+id;}
    }
    private static List<Row> rows(){
        var all=new ArrayList<Row>();
        for(int strong=0;strong<=1;strong++)for(int i=0;i<IDS.length;i++)
            all.add(new Row(IDS[i]+50*strong,(strong==0?584:599)+i,MATS[i],strong==1));
        return all;
    }
    @Test void exact28SourceRowsUniqueAndStableProvider(@TempDir Path root)throws Exception{
        var provider=new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        var generated=root.resolve("data/gt6modern/recipe");
        var b03=generated.resolve("b03");
        var names=new HashSet<String>();
        for(var row:rows())names.add("catalog_steam_engine_"+row.id()+".json");
        try(var paths=Files.list(b03)){
            assertEquals(names,paths.map(p->p.getFileName().toString()).filter(n->n.startsWith("catalog_steam_engine_"))
                .collect(java.util.stream.Collectors.toSet()));
        }
        var committed=Path.of(System.getProperty("gt6modern.repoRoot")).resolve("neoforge/src/generated/resources/data/gt6modern/recipe");
        var outputCounts=new HashMap<String,Integer>();
        try(var ps=Files.walk(committed)){
            for(var p:ps.filter(x->x.toString().endsWith(".json")).toList()){
                var j=read(p);
                for(var row:rows()){
                    for(String field:List.of("result","results","output","outputs")){
                        if(j.has(field)&&j.get(field).toString().contains("\""+row.result()+"\""))outputCounts.merge(row.result(),1,Integer::sum);
                    }
                }
            }
        }
        var before=new TreeMap<Path,byte[]>();
        try(var files=Files.walk(generated)){
            for(var p:files.filter(Files::isRegularFile).toList()){
                var bytes=Files.readAllBytes(p);before.put(p,bytes);
                assertArrayEquals(Files.readAllBytes(committed.resolve(generated.relativize(p))),bytes,p.toString());
            }
        }
        for(var row:rows()){
            var j=read(b03.resolve("catalog_steam_engine_"+row.id()+".json"));
            assertEquals("gt6modern:source_crafting",j.get("type").getAsString());
            assertFalse(j.get("mirrored").getAsBoolean());
            assertEquals(List.of("PhP","SIS","PwP"),j.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
            assertEquals(row.result(),j.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,j.getAsJsonObject("result").get("count").getAsInt());
            assertEquals(1,outputCounts.get(row.result()));
            var source=j.getAsJsonObject("source");
            assertEquals("source/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L"+row.line()
                +"#MultiTileEntityEngineSteam@3703e40308c8c030763fd6297dea8b210d2a77b1",source.get("sourceEntryKey").getAsString());
            assertEquals(Integer.toString(row.line()),source.get("legacyLines").getAsString());
            assertEquals("MultiTileEntityEngineSteam",source.get("legacySymbol").getAsString());
            var keys=j.getAsJsonObject("key");
            assertEquals(Set.of("P","S","I","h","w"),keys.keySet());
            assertMaterial(keys,"P",row.plate(),row.members());
            assertMaterial(keys,"S","stick",row.members());
            assertMaterial(keys,"I",row.spring(),row.members());
            assertEquals("craftingToolHardHammer",keys.getAsJsonObject("h").get("tool").getAsString());
            assertEquals("craftingToolWrench",keys.getAsJsonObject("w").get("tool").getAsString());
        }
        provider.run(CachedOutput.NO_CACHE).join();
        for(var p:before.entrySet())assertArrayEquals(p.getValue(),Files.readAllBytes(p.getKey()));
        try(var files=Files.walk(generated)){assertEquals(before.keySet(),files.filter(Files::isRegularFile).collect(java.util.stream.Collectors.toSet()));}
    }
    @Test void mapAndNetworkCodec70Lawful280IndependentWrong(@TempDir Path root)throws Exception{
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        int legal=0,wrong=0;
        for(var row:rows()){
            var json=read(root.resolve("data/gt6modern/recipe/b03/catalog_steam_engine_"+row.id()+".json"));
            var recipe=CODEC.codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),json).getOrThrow();
            var buffer=new RegistryFriendlyByteBuf(Unpooled.buffer(),REG);
            try{
                CODEC.streamCodec().encode(buffer,recipe);var decoded=CODEC.streamCodec().decode(buffer);
                assertEquals(recipe.source(),decoded.source());assertEquals(recipe.pattern(),decoded.pattern());
                assertTrue(ItemStack.matches(recipe.result(),decoded.result()));
                var legalSamples=new ArrayList<List<ItemStack>>();legalSamples.add(grid(row));
                for(var member:row.members())if(!member.equals(row.material()))for(int slot:MATERIAL_SLOTS){
                    var v=grid(row);v.set(slot,part(member,row.sourceForm(slot)));legalSamples.add(v);
                }
                for(var sample:legalSamples){accept(recipe,row,sample);accept(decoded,row,sample);legal++;}
                int[] slots={0,6,2,8,3,5,4,4,1,7};
                var replacements=List.of(part("copper",row.plate()),part("copper",row.plate()),
                    part(row.material(),row.strong()?"plate_double":"plate_dense"),part(row.material(),row.strong()?"plate_double":"plate_dense"),
                    part("copper","stick"),part(row.material(),"stick_long"),part(row.material(),row.strong()?"spring_small":"spring"),
                    part("copper",row.spring()),tool("screwdriver"),tool("screwdriver"));
                for(int i=0;i<slots.length;i++){
                    reject(recipe,grid(row),slots[i],replacements.get(i));
                    reject(decoded,grid(row),slots[i],replacements.get(i));wrong++;
                }
            }finally{buffer.release();}
        }
        assertEquals(70,legal);assertEquals(280,wrong);
    }
    private static void assertMaterial(JsonObject keys,String key,String form,List<String> members){
        var binding=keys.getAsJsonObject(key);assertEquals(Set.of("ingredient"),binding.keySet());
        var e=binding.get("ingredient");var values=e.isJsonArray()?e.getAsJsonArray().asList():List.of(e);assertEquals(members.size(),values.size());
        var found=new HashSet<String>();
        for(var entry:values){
            var j=entry.getAsJsonObject();
            assertEquals("neoforge:components",j.get("type").getAsString());
            assertEquals("gt6modern:form_"+form,j.get("items").getAsString());
            assertEquals(Set.of("gt6modern:material_id"),j.getAsJsonObject("components").keySet());
            assertTrue(found.add(j.getAsJsonObject("components").get("gt6modern:material_id").getAsString()));
        }
        assertEquals(members.stream().map(x->"gt6modern:"+x).collect(java.util.stream.Collectors.toSet()),found);
    }
    private static JsonObject read(Path p)throws Exception{return JsonParser.parseString(Files.readString(p)).getAsJsonObject();}
    private static ArrayList<ItemStack> grid(Row row){
        var g=new ArrayList<ItemStack>();
        for(int slot=0;slot<9;slot++)g.add(slot==1?tool("hardhammer"):slot==7?tool("wrench"):part(row.material(),row.sourceForm(slot)));
        return g;
    }
    private static ItemStack part(String material,String form){
        var s=MaterialFormStacks.create(MaterialId.gt6Modern(material),form,1);assertFalse(s.isEmpty(),material+"/"+form);return s;
    }
    private static ItemStack tool(String form){
        var item=BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_"+form));assertNotSame(Items.AIR,item);
        var stack=new ItemStack(item);
        ToolItemStateAdapter.write(stack,new ToolItemState(1,MaterialId.gt6Modern("steel"),MaterialId.gt6Modern("steel"),100_000,5000,0,0,0,form));
        return stack;
    }
    private static void accept(SourceCraftingRecipe recipe,Row row,List<ItemStack> grid){
        var before=grid.stream().map(ItemStack::copy).toList();var input=CraftingInput.of(3,3,grid);
        assertTrue(recipe.matches(input,null),row.result());var output=recipe.assemble(input,REG);
        assertEquals(row.result(),BuiltInRegistries.ITEM.getKey(output.getItem()).toString());assertEquals(1,output.getCount());
        var remain=recipe.getRemainingItems(input);assertEquals(9,remain.size());
        for(int i=0;i<9;i++){
            if(i==1||i==7){
                assertTrue(remain.get(i).is(before.get(i).getItem()));assertEquals(1,remain.get(i).getCount());
                assertEquals(ToolItemStateAdapter.read(before.get(i)).orElseThrow().use(i==1?400:800,true),ToolItemStateAdapter.read(remain.get(i)));
            }else assertTrue(remain.get(i).isEmpty());
            assertTrue(ItemStack.matches(before.get(i),grid.get(i)));
        }
    }
    private static void reject(SourceCraftingRecipe recipe,List<ItemStack> base,int slot,ItemStack wrong){
        assertFalse(wrong.isEmpty());assertFalse(ItemStack.matches(base.get(slot),wrong));
        var grid=new ArrayList<>(base);grid.set(slot,wrong);var before=grid.stream().map(ItemStack::copy).toList();
        var input=CraftingInput.of(3,3,grid);assertFalse(recipe.matches(input,null));assertTrue(recipe.assemble(input,REG).isEmpty());
        assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
        for(int i=0;i<9;i++)assertTrue(ItemStack.matches(before.get(i),grid.get(i)));
    }
}
