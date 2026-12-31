// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryFriendlyByteBuf;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class B02BoxinatorUnboxinatorAcquisitionRecipeProviderTest {
    private static final List<String> MATERIALS=List.of("steel_galvanized","aluminium","stainless_steel","chromium","titanium");
    private static final RegistryAccess REG=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final SourceCraftingRecipe.Serializer CODEC=new SourceCraftingRecipe.Serializer();
    private static final String SOURCE="src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
    private record Row(int tier,boolean box){
        int id(){return (box?20581:20591)+tier;}
        int line(){return (box?1635:1642)+tier;}
        int wrench(){return box?0:1;}
        int piston(){return box?1:0;}
        int conveyor(){return box?4:3;}
        int circuit1(){return box?3:4;}
        int circuit2(){return box?6:7;}
        int casing(){return box?7:6;}
        int baseCircuit(){return 30301+tier;}
        String path(){return "gt6modern:machine/basic_processing/"+id();}
        String file(){return MATERIALS.get(tier)+"_"+(box?"boxinator":"unboxinator")+"_"+id()+".json";}
        List<String> shape(){return box?List.of("wP","CY","CM"):List.of("Pw","YC","MC");}
        Row opposite(){return new Row(tier,!box);}
    }
    private record Wrong(int slot,ItemStack replacement){}
    private static List<Row> sourceRows(){
        var list=new ArrayList<Row>();for(boolean b:new boolean[]{true,false})for(int t=0;t<5;t++)list.add(new Row(t,b));return list;
    }

    @Test void tenUniqueExactRowsStableProviderBytes(@TempDir Path root)throws Exception{
        var provider=new B02ToolManufacturingRecipeProvider(new PackOutput(root));provider.run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b02");
        var names=sourceRows().stream().map(Row::file).collect(java.util.stream.Collectors.toSet());
        try(var files=Files.list(folder)){
            assertEquals(names,files.map(p->p.getFileName().toString()).filter(n->n.contains("_boxinator_")||n.contains("_unboxinator_"))
                .collect(java.util.stream.Collectors.toSet()));
        }
        var committed=Path.of(System.getProperty("gt6modern.repoRoot")).resolve("neoforge/src/generated/resources");
        var before=new HashMap<Path,byte[]>();
        try(var files=Files.walk(root)){
            for(var p:files.filter(Files::isRegularFile).toList()){
                var bytes=Files.readAllBytes(p);before.put(p,bytes);assertArrayEquals(Files.readAllBytes(committed.resolve(root.relativize(p))),bytes,p.toString());
            }
        }
        var counts=new HashMap<String,Integer>();
        try(var paths=Files.walk(committed.resolve("data/gt6modern/recipe"))){
            for(var p:paths.filter(x->x.toString().endsWith(".json")).toList()){
                var j=JsonParser.parseString(Files.readString(p)).getAsJsonObject();
                for(var row:sourceRows())for(String field:List.of("result","results","output","outputs"))
                    if(j.has(field)&&j.get(field).toString().contains("\""+row.path()+"\""))counts.merge(row.path(),1,Integer::sum);
            }
        }
        for(var row:sourceRows()){
            var j=read(folder,row);
            assertEquals("gt6modern:source_crafting",j.get("type").getAsString());
            assertEquals(row.shape(),rows(j));assertFalse(j.get("mirrored").getAsBoolean());
            assertEquals(row.path(),j.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,j.getAsJsonObject("result").get("count").getAsInt());assertEquals(1,counts.get(row.path()));
            var source=j.getAsJsonObject("source");assertEquals(SOURCE,source.get("legacyPath").getAsString());
            assertEquals(Integer.toString(row.line()),source.get("legacyLines").getAsString());
            assertEquals("MultiTileEntityBasicMachineElectric",source.get("legacySymbol").getAsString());
            assertEquals("source/"+SOURCE+"#L"+row.line()+"#MultiTileEntityBasicMachineElectric@3703e40308c8c030763fd6297dea8b210d2a77b1",
                source.get("sourceEntryKey").getAsString());
            var keys=j.getAsJsonObject("key");assertEquals(Set.of("w","P","Y","C","M"),keys.keySet());
            assertEquals(techId(12061+row.tier()),keys.getAsJsonObject("P").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals(techId(12041+row.tier()),keys.getAsJsonObject("Y").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("gt6modern:circuit"+(row.tier()+1),keys.getAsJsonObject("C").getAsJsonObject("ingredient").get("tag").getAsString());
            assertEquals("craftingToolWrench",keys.getAsJsonObject("w").get("tool").getAsString());
            var casing=keys.getAsJsonObject("M").getAsJsonObject("ingredient");
            assertEquals("neoforge:components",casing.get("type").getAsString());
            assertEquals("gt6modern:form_casing_machine",casing.get("items").getAsString());
            assertEquals("gt6modern:"+MATERIALS.get(row.tier()),casing.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        }
        provider.run(CachedOutput.NO_CACHE).join();
        for(var p:before.entrySet())assertArrayEquals(p.getValue(),Files.readAllBytes(p.getKey()),p.getKey().toString());
        try(var files=Files.walk(root)){assertEquals(before.keySet(),files.filter(Files::isRegularFile).collect(java.util.stream.Collectors.toSet()));}
    }

    @Test void physicalMapAndNetworkCodec70Legal100WrongAndDistinctOpposite(@TempDir Path root)throws Exception{
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b02");
        var tags=Path.of(System.getProperty("gt6modern.repoRoot")).resolve("neoforge/src/generated/resources/data/gt6modern/tags/item");
        Map<TagKey<Item>,List<Holder<Item>>> before=new HashMap<>();
        BuiltInRegistries.ITEM.getTags().forEach(pair->before.put(pair.getFirst(),pair.getSecond().stream().toList()));
        var bound=new HashMap<>(before);
        for(int tier=1;tier<=8;tier++){
            var members=circuitMembers(tags,tier);var expected=new ArrayList<String>();
            for(int id=30300+tier;id<=30306;id++)expected.add(techId(id));
            assertEquals(expected,members,"exact existing upward circuit"+tier);
            var tag=TagKey.create(Registries.ITEM,ResourceLocation.parse("gt6modern:circuit"+tier));
            bound.put(tag,members.stream().map(id->BuiltInRegistries.ITEM.wrapAsHolder(registered(id).getItem())).toList());
        }
        try{
            BuiltInRegistries.ITEM.bindTags(bound);
            int legal=0,wrong=0;
            for(var row:sourceRows()){
                var recipe=decode(folder,row);var opposite=decode(folder,row.opposite());
                var buffer=new RegistryFriendlyByteBuf(Unpooled.buffer(),REG);
                try{
                    CODEC.streamCodec().encode(buffer,recipe);var roundTrip=CODEC.streamCodec().decode(buffer);
                    assertEquals(recipe.source(),roundTrip.source());assertEquals(recipe.pattern(),roundTrip.pattern());
                    assertTrue(ItemStack.matches(recipe.result(),roundTrip.result()));
                    int c=row.baseCircuit();var variants=new ArrayList<int[]>();variants.add(new int[]{c,c});
                    for(int alt=c+1;alt<=30306;alt++){variants.add(new int[]{alt,c});variants.add(new int[]{c,alt});}
                    assertEquals(1+2*(30306-c),variants.size());
                    for(var v:variants){
                        var g=grid(row,v[0],v[1]);accept(recipe,row,g);accept(roundTrip,row,g);
                        // This exact geometry cannot be silently mirrored into the opposite family.
                        assertFalse(opposite.matches(CraftingInput.of(3,3,g),null));
                        legal++;
                    }
                    var oppositeGrid=grid(row.opposite(),c,c);
                    accept(opposite,row.opposite(),oppositeGrid);
                    assertFalse(recipe.matches(CraftingInput.of(3,3,oppositeGrid),null));
                    assertFalse(roundTrip.matches(CraftingInput.of(3,3,oppositeGrid),null));
                    for(var bad:wrongs(row)){
                        reject(recipe,grid(row,c,c),bad);reject(roundTrip,grid(row,c,c),bad);wrong++;
                    }
                }finally{buffer.release();}
            }
            assertEquals(70,legal);assertEquals(100,wrong);
        }finally{BuiltInRegistries.ITEM.bindTags(before);}
    }
    private static SourceCraftingRecipe decode(Path folder,Row row)throws Exception{
        return CODEC.codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),read(folder,row)).getOrThrow();
    }
    private static void accept(SourceCraftingRecipe recipe,Row row,List<ItemStack> grid){
        var before=grid.stream().map(ItemStack::copy).toList();
        assertEquals(6,grid.stream().filter(s->!s.isEmpty()&&s.getCount()==1).count());
        var input=CraftingInput.of(3,3,grid);
        assertEquals(2,input.width());assertEquals(3,input.height());
        assertTrue(recipe.matches(input,null),row.path());
        assertTrue(ItemStack.matches(registered(row.path()),recipe.assemble(input,REG)));
        var remainder=recipe.getRemainingItems(input);assertEquals(6,remainder.size());
        // Recipe input trims the third empty column; the wrench remains first-row index 0 or 1.
        for(int i=0;i<6;i++){
            if(i==row.wrench()){
                assertTrue(remainder.get(i).is(before.get(i).getItem()));assertEquals(1,remainder.get(i).getCount());
                assertEquals(ToolItemStateAdapter.read(before.get(i)).orElseThrow().use(800,true),ToolItemStateAdapter.read(remainder.get(i)));
            }else assertTrue(remainder.get(i).isEmpty(),"actual solid remainder "+i);
        }
        for(int i=0;i<9;i++)assertTrue(ItemStack.matches(before.get(i),grid.get(i)),"preview did not mutate physical original "+i);
    }
    private static void reject(SourceCraftingRecipe recipe,List<ItemStack> base,Wrong bad){
        assertFalse(bad.replacement().isEmpty());assertFalse(ItemStack.matches(base.get(bad.slot()),bad.replacement()));
        var grid=new ArrayList<>(base);grid.set(bad.slot(),bad.replacement());
        var before=grid.stream().map(ItemStack::copy).toList();var input=CraftingInput.of(3,3,grid);
        assertFalse(recipe.matches(input,null));assertTrue(recipe.assemble(input,REG).isEmpty());
        assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
        for(int i=0;i<9;i++)assertTrue(ItemStack.matches(before.get(i),grid.get(i)));
    }
    private static ArrayList<ItemStack> grid(Row row,int c1,int c2){
        var g=new ArrayList<ItemStack>(java.util.Collections.nCopies(9,ItemStack.EMPTY));
        g.set(row.wrench(),tool("wrench"));g.set(row.piston(),tech(12061+row.tier()));g.set(row.conveyor(),tech(12041+row.tier()));
        g.set(row.casing(),form(MATERIALS.get(row.tier()),"casing_machine"));g.set(row.circuit1(),tech(c1));g.set(row.circuit2(),tech(c2));
        return g;
    }
    private static List<Wrong> wrongs(Row row){
        int t=row.tier(),neighbor=t==0?1:t-1,lower=t==0?30201:30300+t;
        return List.of(new Wrong(row.piston(),tech(12061+neighbor)),new Wrong(row.piston(),tech(12001+t)),
            new Wrong(row.conveyor(),tech(12041+neighbor)),new Wrong(row.conveyor(),tech(12021+t)),
            new Wrong(row.casing(),form("bronze","casing_machine")),new Wrong(row.casing(),form(MATERIALS.get(t),"casing_machine_double")),
            new Wrong(row.circuit1(),tech(lower)),new Wrong(row.circuit2(),tech(lower)),new Wrong(row.wrench(),tool("hardhammer")),
            new Wrong(2,form("bronze","stick")));
    }
    private static List<String> circuitMembers(Path folder,int tier) throws Exception {
        var result=new ArrayList<String>();
        var json=JsonParser.parseString(Files.readString(folder.resolve("circuit"+tier+".json"))).getAsJsonObject();
        assertFalse(json.get("replace").getAsBoolean());
        for(var element:json.getAsJsonArray("values")) {
            String id=element.getAsString();
            if(id.startsWith("#")) {assertEquals("#gt6modern:circuit"+(tier+1),id);assertTrue(tier<8);result.addAll(circuitMembers(folder,tier+1));}
            else result.add(id);
        }
        return List.copyOf(result);
    }
    private static List<String> rows(JsonObject json){return json.getAsJsonArray("pattern").asList().stream().map(x->x.getAsString()).toList();}
    private static JsonObject read(Path folder,Row row)throws Exception{return JsonParser.parseString(Files.readString(folder.resolve(row.file()))).getAsJsonObject();}
    private static String techId(int id){return "gt6modern:standalone_multi_item_technological_"+id;}
    private static ItemStack tech(int id){return registered(techId(id));}
    private static ItemStack form(String material,String variant){return MaterialFormStacks.create(MaterialId.gt6Modern(material),variant,1);}
    private static ItemStack registered(String id){
        var key=ResourceLocation.parse(id);var item=BuiltInRegistries.ITEM.get(key);
        assertNotSame(Items.AIR,item);assertEquals(key,BuiltInRegistries.ITEM.getKey(item));return new ItemStack(item);
    }
    private static ItemStack tool(String kind){
        var stack=registered("gt6modern:standalone_tool_"+kind);
        ToolItemStateAdapter.write(stack,new ToolItemState(1,MaterialId.gt6Modern("steel"),MaterialId.gt6Modern("steel"),
            100000,5000,0,0,0,kind));return stack;
    }
}
