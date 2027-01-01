// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;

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

class B03SmallBatteryBoxAcquisitionRecipeProviderTest {
    private static final String[] CASINGS={"steel_galvanized","aluminium","stainless_steel","chromium","titanium"};
    private static final int[] WIRE={28050,28350,28700,29000,29250}, CABLE={28066,28366,28716,29016,29266};
    private static final int[] LAWFUL={11,15,7,5,3};
    private static final RegistryAccess REG=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final SourceCraftingRecipe.Serializer CODEC=new SourceCraftingRecipe.Serializer();

    @Test void fiveStableExactRecipesAndPhysicalMapAndStreamCodec41Lawful35Wrong(@TempDir Path root)throws Exception{
        var provider=new B02ToolManufacturingRecipeProvider(new PackOutput(root));provider.run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b03");
        try(var paths=Files.walk(root)){assertEquals(488,paths.filter(Files::isRegularFile).count());}
        try(var paths=Files.list(folder)){assertEquals(247,paths.count());}
        var committed=Path.of(System.getProperty("gt6modern.repoRoot")).resolve("neoforge/src/generated/resources");
        var snapshots=new HashMap<Path,byte[]>();
        var tags=committed.resolve("data/gt6modern/tags/item");
        Map<TagKey<Item>,List<Holder<Item>>> before=new HashMap<>();
        BuiltInRegistries.ITEM.getTags().forEach(pair->before.put(pair.getFirst(),pair.getSecond().stream().toList()));
        var bound=new HashMap<>(before);
        for(int tier=1;tier<=8;tier++){
            var ids=circuitMembers(tags,tier);var expected=new ArrayList<String>();for(int id=30300+tier;id<=30306;id++)expected.add("gt6modern:standalone_multi_item_technological_"+id);
            assertEquals(expected,ids);
            var members=ids.stream().map(id->BuiltInRegistries.ITEM.wrapAsHolder(registered(id.substring("gt6modern:".length())).getItem())).toList();
            bound.put(TagKey.create(Registries.ITEM,ResourceLocation.parse("gt6modern:circuit"+tier)),members);
        }
        int legal=0,wrong=0;
        try{
            BuiltInRegistries.ITEM.bindTags(bound);
            for(int i=0;i<5;i++){
                int id=10081+i;var p=folder.resolve("small_battery_box_"+id+".json");
                var bytes=Files.readAllBytes(p);snapshots.put(p,bytes);assertArrayEquals(Files.readAllBytes(committed.resolve(root.relativize(p))),bytes);
                var j=JsonParser.parseString(Files.readString(p)).getAsJsonObject();assertEquals("gt6modern:source_crafting",j.get("type").getAsString());
                assertEquals(List.of("WCW","WCW","XMX"),j.getAsJsonArray("pattern").asList().stream().map(v->v.getAsString()).toList());assertFalse(j.get("mirrored").getAsBoolean());
                assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",j.getAsJsonObject("source").get("legacyPath").getAsString());
                assertEquals("894",j.getAsJsonObject("source").get("legacyLines").getAsString());
                assertEquals("MultiTileEntityBatteryBox",j.getAsJsonObject("source").get("legacySymbol").getAsString());
                assertEquals("gt6modern:machine/battery_box/"+id,j.getAsJsonObject("result").get("id").getAsString());assertEquals(1,j.getAsJsonObject("result").get("count").getAsInt());
                var keys=j.getAsJsonObject("key");assertEquals(Set.of("W","C","X","M"),keys.keySet());assertEquals("gt6modern:circuit"+(i+1),keys.getAsJsonObject("X").getAsJsonObject("ingredient").get("tag").getAsString());
                var casing=keys.getAsJsonObject("M").getAsJsonObject("ingredient");
                assertEquals("gt6modern:form_casing_machine",casing.get("items").getAsString());
                assertEquals("gt6modern:"+CASINGS[i],casing.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
                var recipe=CODEC.codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),j).getOrThrow();
                var buf=new RegistryFriendlyByteBuf(Unpooled.buffer(),REG);
                try{
                    CODEC.streamCodec().encode(buf,recipe);var round=CODEC.streamCodec().decode(buf);
                    assertEquals(recipe.source(),round.source());assertEquals(recipe.pattern(),round.pattern());assertTrue(ItemStack.matches(recipe.result(),round.result()));
                    var base=List.of(wire(WIRE[i]),cable(CABLE[i]),wire(WIRE[i]),wire(WIRE[i]),cable(CABLE[i]),wire(WIRE[i]),tech(30301+i),casing(i,"casing_machine"),tech(30301+i));
                    var variants=new ArrayList<List<ItemStack>>();variants.add(base);
                    for(int slot:new int[]{6,8})for(int alt=30302+i;alt<=30306;alt++)variants.add(replace(base,slot,tech(alt)));
                    if(i==1){for(int slot:new int[]{0,2,3,5})variants.add(replace(base,slot,wire(28400)));for(int slot:new int[]{1,4})variants.add(replace(base,slot,cable(28416)));}
                    assertEquals(LAWFUL[i],variants.size());
                    for(var v:variants){verify(recipe,v,true,id);verify(round,v,true,id);legal++;}
                    var negatives=List.of(replace(base,0,cable(CABLE[i])),replace(base,1,wire(WIRE[i])),replace(base,0,wire(WIRE[i]+1)),replace(base,1,cable(CABLE[i]+1)),replace(base,7,casing(i,"casing_machine_double")),replace(base,6,tech(i==0?30201:30300+i)),replace(base,0,ItemStack.EMPTY));
                    for(var v:negatives){verify(recipe,v,false,id);verify(round,v,false,id);wrong++;}
                }finally{buf.release();}
            }
        }finally{BuiltInRegistries.ITEM.bindTags(before);}
        assertEquals(41,legal);assertEquals(35,wrong);
        provider.run(CachedOutput.NO_CACHE).join();
        for(var e:snapshots.entrySet())assertArrayEquals(e.getValue(),Files.readAllBytes(e.getKey()));
    }

    private static void verify(SourceCraftingRecipe recipe,List<ItemStack> grid,boolean valid,int id){
        var before=grid.stream().map(ItemStack::copy).toList();var input=CraftingInput.of(3,3,grid);
        assertEquals(valid,recipe.matches(input,null));
        if(valid)assertTrue(ItemStack.matches(registered("machine/battery_box/"+id),recipe.assemble(input,REG)));
        else assertTrue(recipe.assemble(input,REG).isEmpty());
        assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
        for(int i=0;i<9;i++)assertTrue(ItemStack.matches(before.get(i),grid.get(i)));
    }
    private static List<String> circuitMembers(Path folder,int tier)throws Exception{
        var values=JsonParser.parseString(Files.readString(folder.resolve("circuit"+tier+".json"))).getAsJsonObject();
        assertFalse(values.get("replace").getAsBoolean());var ids=new ArrayList<String>();
        for(var e:values.getAsJsonArray("values")){String id=e.getAsString();
            if(id.startsWith("#")){assertEquals("#gt6modern:circuit"+(tier+1),id);assertTrue(tier<8);ids.addAll(circuitMembers(folder,tier+1));}
            else ids.add(id);}
        return ids;
    }
    private static List<ItemStack> replace(List<ItemStack> old,int slot,ItemStack stack){var out=new ArrayList<>(old.stream().map(ItemStack::copy).toList());out.set(slot,stack);return out;}
    private static ItemStack casing(int tier,String variant){return MaterialFormStacks.create(MaterialId.gt6Modern(CASINGS[tier]),variant,1);}
    private static ItemStack wire(int id){return registered("transport/electric_wire/"+id);}
    private static ItemStack cable(int id){return registered("transport/electric_cable/"+id);}
    private static ItemStack tech(int id){return registered("standalone_multi_item_technological_"+id);}
    private static ItemStack registered(String path){var key=ResourceLocation.parse("gt6modern:"+path);var item=BuiltInRegistries.ITEM.get(key);assertNotSame(Items.AIR,item);assertEquals(key,BuiltInRegistries.ITEM.getKey(item));return new ItemStack(item);}
}
