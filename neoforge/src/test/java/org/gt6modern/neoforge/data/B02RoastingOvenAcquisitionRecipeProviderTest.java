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

class B02RoastingOvenAcquisitionRecipeProviderTest {
    private static final RegistryAccess REG=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final SourceCraftingRecipe.Serializer CODEC=new SourceCraftingRecipe.Serializer();
    private static final String[] MATS={"steel","invar","titanium","tungsten_carbide"};
    private static final int[] PIPES={26142,26402,26182,26242};
    private record Row(int id,int line,String material,int pipe){
        List<String> casings(){return id==20171?List.of("steel","knightmetal","meteoric_steel"):List.of(material);}
        String result(){return "gt6modern:machine/basic_processing/"+id;}
        String file(){return material+"_roasting_oven_"+id+".json";}
    }
    private static List<Row> rows(){
        var all=new ArrayList<Row>();
        for(int i=0;i<4;i++)all.add(new Row(20171+i,1386+i,MATS[i],PIPES[i]));
        return all;
    }
    @Test void exactFourSourceRowsUniqueStableProvider(@TempDir Path root)throws Exception{
        var provider=new B02ToolManufacturingRecipeProvider(new PackOutput(root));provider.run(CachedOutput.NO_CACHE).join();
        var generated=root.resolve("data/gt6modern/recipe");var folder=generated.resolve("b02");
        var names=new HashSet<String>();for(var row:rows())names.add(row.file());
        try(var paths=Files.list(folder)){
            assertEquals(names,paths.map(p->p.getFileName().toString()).filter(n->n.contains("_roasting_oven_"))
                .collect(java.util.stream.Collectors.toSet()));
        }
        var committed=Path.of(System.getProperty("gt6modern.repoRoot")).resolve("neoforge/src/generated/resources/data/gt6modern/recipe");
        var outputCounts=new HashMap<String,Integer>();
        try(var ps=Files.walk(committed)){
            for(var p:ps.filter(x->x.toString().endsWith(".json")).toList()){
                var j=read(p);
                for(var row:rows())for(String field:List.of("result","results","output","outputs"))
                    if(j.has(field)&&j.get(field).toString().contains("\""+row.result()+"\""))outputCounts.merge(row.result(),1,Integer::sum);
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
            var j=read(folder.resolve(row.file()));
            assertEquals("gt6modern:source_crafting",j.get("type").getAsString());assertFalse(j.get("mirrored").getAsBoolean());
            assertEquals(List.of("wPh","PMP","BCB"),j.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
            assertEquals(row.result(),j.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,j.getAsJsonObject("result").get("count").getAsInt());assertEquals(1,outputCounts.get(row.result()));
            var src=j.getAsJsonObject("source");
            assertEquals("source/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L"+row.line()
                +"#MultiTileEntityBasicMachine@3703e40308c8c030763fd6297dea8b210d2a77b1",src.get("sourceEntryKey").getAsString());
            assertEquals(Integer.toString(row.line()),src.get("legacyLines").getAsString());
            assertEquals("MultiTileEntityBasicMachine",src.get("legacySymbol").getAsString());
            var keys=j.getAsJsonObject("key");assertEquals(Set.of("P","M","C","B","w","h"),keys.keySet());
            assertMaterial(keys,"M","casing_machine",row.casings());assertMaterial(keys,"C","plate_double",List.of("copper","annealed_copper"));
            assertEquals("gt6modern:transport/fluid_pipe/"+row.pipe(),keys.getAsJsonObject("P").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("minecraft:bricks",keys.getAsJsonObject("B").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("craftingToolWrench",keys.getAsJsonObject("w").get("tool").getAsString());
            assertEquals("craftingToolHardHammer",keys.getAsJsonObject("h").get("tool").getAsString());
        }
        provider.run(CachedOutput.NO_CACHE).join();
        for(var p:before.entrySet())assertArrayEquals(p.getValue(),Files.readAllBytes(p.getKey()));
        try(var files=Files.walk(generated)){assertEquals(before.keySet(),files.filter(Files::isRegularFile).collect(java.util.stream.Collectors.toSet()));}
    }
    @Test void mapAndNetworkCodec12Lawful48IndependentWrong(@TempDir Path root)throws Exception{
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        int legal=0,wrong=0;
        for(var row:rows()){
            var json=read(root.resolve("data/gt6modern/recipe/b02/"+row.file()));
            var recipe=CODEC.codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),json).getOrThrow();
            var buffer=new RegistryFriendlyByteBuf(Unpooled.buffer(),REG);
            try{
                CODEC.streamCodec().encode(buffer,recipe);var decoded=CODEC.streamCodec().decode(buffer);
                assertEquals(recipe.source(),decoded.source());assertEquals(recipe.pattern(),decoded.pattern());
                assertTrue(ItemStack.matches(recipe.result(),decoded.result()));
                for(var casing:row.casings())for(var copper:List.of("copper","annealed_copper")){
                    var sample=grid(row,casing,copper);accept(recipe,row,sample);accept(decoded,row,sample);legal++;
                }
                int[] slots={1,3,5,4,4,7,7,0,2,6,8};
                var replacements=List.of(pipe(26122),pipe(26122),pipe(26122),part("bronze","casing_machine"),
                    part(row.material(),"casing_machine_double"),part("copper","plate"),part("bronze","plate_double"),
                    tool("screwdriver"),tool("screwdriver"),new ItemStack(Items.STONE),new ItemStack(Items.STONE));
                for(int i=0;i<slots.length;i++){
                    reject(recipe,grid(row,row.material(),"copper"),slots[i],replacements.get(i));
                    reject(decoded,grid(row,row.material(),"copper"),slots[i],replacements.get(i));wrong++;
                }
                var reversed=grid(row,row.material(),"copper");assertFalse(ItemStack.matches(reversed.get(0),reversed.get(2)));
                Collections.swap(reversed,0,2);rejectGrid(recipe,reversed);rejectGrid(decoded,reversed);wrong++;
            }finally{buffer.release();}
        }
        assertEquals(12,legal);assertEquals(48,wrong);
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
    private static ArrayList<ItemStack> grid(Row row,String casing,String copper){
        return new ArrayList<>(List.of(tool("wrench"),pipe(row.pipe()),tool("hardhammer"),pipe(row.pipe()),part(casing,"casing_machine"),
            pipe(row.pipe()),new ItemStack(Items.BRICKS),part(copper,"plate_double"),new ItemStack(Items.BRICKS)));
    }
    private static ItemStack pipe(int id){
        var key=ResourceLocation.parse("gt6modern:transport/fluid_pipe/"+id);var item=BuiltInRegistries.ITEM.get(key);
        assertNotSame(Items.AIR,item);assertEquals(key,BuiltInRegistries.ITEM.getKey(item));return new ItemStack(item);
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
            if(i==0||i==2){
                assertTrue(remain.get(i).is(before.get(i).getItem()));assertEquals(1,remain.get(i).getCount());
                assertEquals(ToolItemStateAdapter.read(before.get(i)).orElseThrow().use(i==0?800:400,true),ToolItemStateAdapter.read(remain.get(i)));
            }else assertTrue(remain.get(i).isEmpty());
            assertTrue(ItemStack.matches(before.get(i),grid.get(i)));
        }
    }
    private static void reject(SourceCraftingRecipe recipe,List<ItemStack> base,int slot,ItemStack wrong){
        assertFalse(wrong.isEmpty());assertFalse(ItemStack.matches(base.get(slot),wrong));
        var grid=new ArrayList<>(base);grid.set(slot,wrong);rejectGrid(recipe,grid);
    }
    private static void rejectGrid(SourceCraftingRecipe recipe,List<ItemStack> grid){
        var before=grid.stream().map(ItemStack::copy).toList();var input=CraftingInput.of(3,3,grid);
        assertFalse(recipe.matches(input,null));assertTrue(recipe.assemble(input,REG).isEmpty());
        assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
        for(int i=0;i<9;i++)assertTrue(ItemStack.matches(before.get(i),grid.get(i)));
    }
}
