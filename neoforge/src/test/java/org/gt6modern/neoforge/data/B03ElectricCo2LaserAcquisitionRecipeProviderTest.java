// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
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
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class B03ElectricCo2LaserAcquisitionRecipeProviderTest {
    private static final List<String> MATERIALS=List.of("steel_galvanized","aluminium","stainless_steel","chromium","titanium");
    private static final List<List<String>> SHAPES=List.of(List.of(" L "," W ","CMC"),List.of("L L","W W","CMC"),
        List.of("LLL","WWW","CMC"),List.of("L L","LWL","CMC"),List.of("LLL","LWL","CMC"));
    private static final int[] CABLES={28066,28366,28716,29019,29269},WRONG_CABLES={28067,28367,28717,29016,29266};
    private static final int[] SOLIDS={5,7,9,8,9},LAWFUL={11,11,7,5,3};
    private static final String SOURCE="src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
    private static final RegistryAccess REG=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final SourceCraftingRecipe.Serializer CODEC=new SourceCraftingRecipe.Serializer();
    private record Wrong(int slot,ItemStack item){}

    @Test void fiveUniqueExactStableSourceRows(@TempDir Path root)throws Exception{
        var provider=new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b03");
        try(var files=Files.walk(root)){assertEquals(488,files.filter(Files::isRegularFile).count());}
        try(var files=Files.list(folder)){assertEquals(247,files.count());}
        try(var files=Files.list(folder)){assertEquals(5,files.filter(p->p.getFileName().toString().startsWith("electric_co2_laser_")).count());}
        var committed=Path.of(System.getProperty("gt6modern.repoRoot")).resolve("neoforge/src/generated/resources");
        var before=new HashMap<Path,byte[]>();
        for(int i=0;i<5;i++){
            var p=folder.resolve(file(i));var bytes=Files.readAllBytes(p);before.put(p,bytes);
            assertArrayEquals(Files.readAllBytes(committed.resolve(root.relativize(p))),bytes);
            var j=read(folder,i);assertEquals("gt6modern:source_crafting",j.get("type").getAsString());
            assertEquals(SHAPES.get(i),j.getAsJsonArray("pattern").asList().stream().map(x->x.getAsString()).toList());
            assertFalse(j.get("mirrored").getAsBoolean());
            var source=j.getAsJsonObject("source");
            assertEquals(SOURCE,source.get("legacyPath").getAsString());
            assertEquals(Integer.toString(930+i),source.get("legacyLines").getAsString());
            assertEquals("MultiTileEntityLaserElectric",source.get("legacySymbol").getAsString());
            assertEquals("source/"+SOURCE+"#L"+(930+i)+"#MultiTileEntityLaserElectric@3703e40308c8c030763fd6297dea8b210d2a77b1",
                source.get("sourceEntryKey").getAsString());
            assertEquals(target(i),j.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,j.getAsJsonObject("result").get("count").getAsInt());
            var key=j.getAsJsonObject("key");assertEquals(Set.of("L","W","C","M"),key.keySet());
            assertEquals(techId(11008),key.getAsJsonObject("L").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("gt6modern:circuit"+(i+1),key.getAsJsonObject("C").getAsJsonObject("ingredient").get("tag").getAsString());
            var casing=key.getAsJsonObject("M").getAsJsonObject("ingredient");
            assertEquals("neoforge:components",casing.get("type").getAsString());
            assertEquals("gt6modern:form_casing_machine",casing.get("items").getAsString());
            assertEquals("gt6modern:"+MATERIALS.get(i),casing.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
            var w=key.getAsJsonObject("W").get("ingredient");
            if(i==1)assertEquals(List.of(cableId(28366),cableId(28416)),w.getAsJsonArray().asList().stream()
                .map(v->v.getAsJsonObject().get("item").getAsString()).toList());
            else assertEquals(cableId(CABLES[i]),w.getAsJsonObject().get("item").getAsString());
        }
        provider.run(CachedOutput.NO_CACHE).join();
        for(var e:before.entrySet())assertArrayEquals(e.getValue(),Files.readAllBytes(e.getKey()));
    }

    @Test void physicalMapAndNetworkCodec37Lawful30Wrong(@TempDir Path root)throws Exception{
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b03");
        var tags=Path.of(System.getProperty("gt6modern.repoRoot")).resolve("neoforge/src/generated/resources/data/gt6modern/tags/item");
        Map<TagKey<Item>,List<Holder<Item>>> before=new HashMap<>();
        BuiltInRegistries.ITEM.getTags().forEach(pair->before.put(pair.getFirst(),pair.getSecond().stream().toList()));
        var bound=new HashMap<>(before);
        for(int tier=1;tier<=8;tier++){
            var members=circuitMembers(tags,tier);var expected=new ArrayList<String>();
            for(int id=30300+tier;id<=30306;id++)expected.add(techId(id));
            assertEquals(expected,members,"exact upward circuit"+tier);
            var tag=TagKey.create(Registries.ITEM,ResourceLocation.parse("gt6modern:circuit"+tier));
            bound.put(tag,members.stream().map(id->BuiltInRegistries.ITEM.wrapAsHolder(registered(id).getItem())).toList());
        }
        try{
            BuiltInRegistries.ITEM.bindTags(bound);
            int legal=0,wrong=0;
            for(int i=0;i<5;i++){
                var recipe=CODEC.codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),read(folder,i)).getOrThrow();
                var buffer=new RegistryFriendlyByteBuf(Unpooled.buffer(),REG);
                try{
                    CODEC.streamCodec().encode(buffer,recipe);var rt=CODEC.streamCodec().decode(buffer);
                    assertEquals(recipe.source(),rt.source());assertEquals(recipe.pattern(),rt.pattern());
                    assertTrue(ItemStack.matches(recipe.result(),rt.result()));
                    var canonical=grid(i);var variants=new ArrayList<List<ItemStack>>();variants.add(canonical);
                    for(int slot:new int[]{6,8})for(int alt=30302+i;alt<=30306;alt++)variants.add(replace(canonical,slot,registered(techId(alt))));
                    if(i==1)for(int slot=0;slot<9;slot++)if(shape(i).charAt(slot)=='W')
                        variants.add(replace(canonical,slot,registered(cableId(28416))));
                    assertEquals(LAWFUL[i],variants.size());
                    for(var v:variants){accept(recipe,i,v);accept(rt,i,v);legal++;}
                    for(var bad:wrongs(i)){reject(recipe,canonical,bad);reject(rt,canonical,bad);wrong++;}
                }finally{buffer.release();}
            }
            assertEquals(37,legal);assertEquals(30,wrong);
        }finally{BuiltInRegistries.ITEM.bindTags(before);}
    }
    private static void accept(SourceCraftingRecipe recipe,int tier,List<ItemStack> grid){
        var before=grid.stream().map(ItemStack::copy).toList();
        assertEquals(SOLIDS[tier],grid.stream().filter(s->!s.isEmpty()&&s.getCount()==1).count());
        var input=CraftingInput.of(3,3,grid);assertEquals(3,input.width());assertEquals(3,input.height());
        assertTrue(recipe.matches(input,null),target(tier));
        assertTrue(ItemStack.matches(registered(target(tier)),recipe.assemble(input,REG)));
        var remainder=recipe.getRemainingItems(input);assertEquals(9,remainder.size());assertTrue(remainder.stream().allMatch(ItemStack::isEmpty));
        for(int i=0;i<9;i++)assertTrue(ItemStack.matches(before.get(i),grid.get(i)));
    }
    private static void reject(SourceCraftingRecipe recipe,List<ItemStack> base,Wrong bad){
        assertFalse(ItemStack.matches(base.get(bad.slot()),bad.item()));
        var grid=replace(base,bad.slot(),bad.item());var before=grid.stream().map(ItemStack::copy).toList();
        var input=CraftingInput.of(3,3,grid);
        assertFalse(recipe.matches(input,null));assertTrue(recipe.assemble(input,REG).isEmpty());
        assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
        for(int i=0;i<9;i++)assertTrue(ItemStack.matches(before.get(i),grid.get(i)));
    }
    private static List<ItemStack> grid(int tier){
        var g=new ArrayList<ItemStack>(9);
        for(char key:shape(tier).toCharArray())g.add(switch(key){
            case 'L' -> registered(techId(11008));case 'W' -> registered(cableId(CABLES[tier]));
            case 'C' -> registered(techId(30301+tier));case 'M' -> form(MATERIALS.get(tier),"casing_machine");
            case ' ' -> ItemStack.EMPTY;default -> throw new IllegalStateException("source pattern");
        });
        return g;
    }
    private static String shape(int tier){return String.join("",SHAPES.get(tier));}
    private static List<Wrong> wrongs(int tier){
        int l=shape(tier).indexOf('L'),w=shape(tier).indexOf('W');
        return List.of(new Wrong(l,registered(techId(11007))),new Wrong(l,registered(techId(11006))),new Wrong(l,ItemStack.EMPTY),
            new Wrong(7,form(MATERIALS.get(tier),"casing_machine_double")),new Wrong(w,registered(cableId(WRONG_CABLES[tier]))),
            new Wrong(6,registered(techId(tier==0?30201:30300+tier))));
    }
    private static List<ItemStack> replace(List<ItemStack> base,int slot,ItemStack replacement){
        var copy=new ArrayList<ItemStack>(base.stream().map(ItemStack::copy).toList());copy.set(slot,replacement);return copy;
    }
    private static List<String> circuitMembers(Path folder,int tier)throws Exception{
        var result=new ArrayList<String>();var json=JsonParser.parseString(Files.readString(folder.resolve("circuit"+tier+".json"))).getAsJsonObject();
        assertFalse(json.get("replace").getAsBoolean());
        for(var e:json.getAsJsonArray("values")){
            String id=e.getAsString();
            if(id.startsWith("#")){assertEquals("#gt6modern:circuit"+(tier+1),id);assertTrue(tier<8);result.addAll(circuitMembers(folder,tier+1));}
            else result.add(id);
        }
        return List.copyOf(result);
    }
    private static String file(int i){return "electric_co2_laser_"+(10101+i)+".json";}
    private static String target(int i){return "gt6modern:machine/laser_chain/"+(10101+i);}
    private static String techId(int id){return "gt6modern:standalone_multi_item_technological_"+id;}
    private static String cableId(int id){return "gt6modern:transport/electric_cable/"+id;}
    private static JsonObject read(Path folder,int i)throws Exception{return JsonParser.parseString(Files.readString(folder.resolve(file(i)))).getAsJsonObject();}
    private static ItemStack form(String material,String variant){return MaterialFormStacks.create(MaterialId.gt6Modern(material),variant,1);}
    private static ItemStack registered(String id){var key=ResourceLocation.parse(id);var item=BuiltInRegistries.ITEM.get(key);
        assertNotSame(Items.AIR,item);assertEquals(key,BuiltInRegistries.ITEM.getKey(item));return new ItemStack(item);}
}
