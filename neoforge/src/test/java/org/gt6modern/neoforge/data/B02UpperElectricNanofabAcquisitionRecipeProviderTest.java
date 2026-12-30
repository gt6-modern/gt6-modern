// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class B02UpperElectricNanofabAcquisitionRecipeProviderTest {
    private static final List<String> TIERS=List.of("aluminium","stainless_steel","chromium","titanium");
    private static final List<String> NAMES=List.of("mv","hv","ev","iv");
    private static final RegistryAccess REG=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private record Wrong(int slot,ItemStack replacement){}

    @Test void exactFourNonMirroredRowsAndAllGeneratedProviderBytes(@TempDir Path root)throws Exception{
        var provider=new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        List<Path> files;
        try(var paths=Files.walk(root)){files=paths.filter(Files::isRegularFile).sorted().toList();}
        var committed=Path.of(System.getProperty("gt6modern.repoRoot")).resolve("neoforge/src/generated/resources");
        var bytes=new ArrayList<byte[]>();
        for(var path:files){
            var raw=Files.readAllBytes(path);bytes.add(raw);
            assertArrayEquals(Files.readAllBytes(committed.resolve(root.relativize(path))),raw,path.toString());
        }
        var folder=root.resolve("data/gt6modern/recipe/b02");
        for(int tier=0;tier<4;tier++){
            int id=20442+tier,line=1564+tier;
            var json=read(folder,tier);
            assertEquals("gt6modern:source_crafting",json.get("type").getAsString());
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals(List.of("KAX","ZMY","CSC"),json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
            assertEquals("gt6modern:machine/basic_processing/"+id,json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());
            var source=json.getAsJsonObject("source");
            var path="src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
            assertEquals(path,source.get("legacyPath").getAsString());
            assertEquals(Integer.toString(line),source.get("legacyLines").getAsString());
            assertEquals("MultiTileEntityBasicMachine",source.get("legacySymbol").getAsString());
            assertEquals("source/"+path+"#L"+line+"#MultiTileEntityBasicMachine@3703e40308c8c030763fd6297dea8b210d2a77b1",
                source.get("sourceEntryKey").getAsString());
            var key=json.getAsJsonObject("key");
            assertEquals(Set.of("K","A","X","Z","M","Y","C","S"),key.keySet());
            assertMaterial(key,"M",TIERS.get(tier),"casing_machine");
            for(var entry:java.util.Map.of("K",11004,"A",11003,"X",11005,"Z",12142+tier,"Y",12122+tier,"S",30504).entrySet())
                assertEquals(techId(entry.getValue()),key.getAsJsonObject(entry.getKey()).getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("gt6modern:circuit6",key.getAsJsonObject("C").getAsJsonObject("ingredient").get("tag").getAsString());
        }
        provider.run(CachedOutput.NO_CACHE).join();
        try(var paths=Files.walk(root)){assertEquals(files,paths.filter(Files::isRegularFile).sorted().toList());}
        for(int i=0;i<files.size();i++)assertArrayEquals(bytes.get(i),Files.readAllBytes(files.get(i)),files.get(i).toString());
    }

    @Test void actualCodecFourPhysicalLegalAndFortyWrongGridWitnesses(@TempDir Path root)throws Exception{
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b02");
        var tags=Path.of(System.getProperty("gt6modern.repoRoot")).resolve("neoforge/src/generated/resources/data/gt6modern/tags/item");
        java.util.Map<net.minecraft.tags.TagKey<net.minecraft.world.item.Item>,List<net.minecraft.core.Holder<net.minecraft.world.item.Item>>> before=new java.util.HashMap<>();
        BuiltInRegistries.ITEM.getTags().forEach(pair->before.put(pair.getFirst(),pair.getSecond().stream().toList()));
        var bound=new java.util.HashMap<>(before);
        for(int tier=1;tier<=8;tier++){
            var members=circuitMembers(tags,tier);var expected=new ArrayList<String>();
            for(int id=30300+tier;id<=30306;id++)expected.add(techId(id));
            assertEquals(expected,members,"actual upward circuit "+tier);
            var tag=net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,ResourceLocation.parse("gt6modern:circuit"+tier));
            bound.put(tag,members.stream().map(id->BuiltInRegistries.ITEM.wrapAsHolder(registered(id).getItem())).toList());
        }
        try{
            BuiltInRegistries.ITEM.bindTags(bound);
            int legal=0,negative=0;
            for(int tier=0;tier<4;tier++){
                int id=20442+tier;
                var recipe=new SourceCraftingRecipe.Serializer().codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),read(folder,tier)).getOrThrow();
                var base=grid(tier);
                assertEquals(9,base.stream().filter(x->!x.isEmpty()).count());
                assertTrue(base.stream().allMatch(x->x.getCount()==1));
                var copy=base.stream().map(ItemStack::copy).toList();
                var input=CraftingInput.of(3,3,base);
                assertEquals(3,input.width());assertEquals(3,input.height());
                assertTrue(recipe.matches(input,null));assertTrue(ItemStack.matches(registered("gt6modern:machine/basic_processing/"+id),recipe.assemble(input,REG)));
                var remains=recipe.getRemainingItems(input);assertEquals(9,remains.size());assertTrue(remains.stream().allMatch(ItemStack::isEmpty));
                for(int slot=0;slot<9;slot++)assertTrue(ItemStack.matches(copy.get(slot),base.get(slot)));
                legal++;
                var wrongs=List.of(new Wrong(0,registered(techId(11003))),new Wrong(1,registered(techId(11005))),
                    new Wrong(2,registered(techId(11004))),new Wrong(3,registered(techId(12141+tier))),
                    new Wrong(5,registered(techId(12121+tier))),new Wrong(4,form("bronze","casing_machine")),
                    new Wrong(4,form(TIERS.get(tier),"casing_machine_double")),new Wrong(6,registered(techId(30305))),
                    new Wrong(8,registered(techId(30305))),new Wrong(7,registered(techId(30503))));
                for(var wrong:wrongs){
                    assertFalse(wrong.replacement().isEmpty());assertFalse(ItemStack.matches(base.get(wrong.slot()),wrong.replacement()));
                    var altered=new ArrayList<>(base);altered.set(wrong.slot(),wrong.replacement());
                    var snapshots=altered.stream().map(ItemStack::copy).toList();var invalid=CraftingInput.of(3,3,altered);
                    assertFalse(recipe.matches(invalid,null),id+" wrong slot "+wrong.slot());
                    assertTrue(recipe.assemble(invalid,REG).isEmpty());
                    assertTrue(recipe.getRemainingItems(invalid).stream().allMatch(ItemStack::isEmpty));
                    for(int slot=0;slot<9;slot++)assertTrue(ItemStack.matches(snapshots.get(slot),altered.get(slot)));
                    negative++;
                }
            }
            assertEquals(4,legal);assertEquals(40,negative);
        }finally{BuiltInRegistries.ITEM.bindTags(before);}
    }

    private static List<ItemStack> grid(int tier){
        return List.of(registered(techId(11004)),registered(techId(11003)),registered(techId(11005)),
            registered(techId(12142+tier)),form(TIERS.get(tier),"casing_machine"),registered(techId(12122+tier)),
            registered(techId(30306)),registered(techId(30504)),registered(techId(30306)));
    }
    private static JsonObject read(Path folder,int tier)throws Exception{
        return JsonParser.parseString(Files.readString(folder.resolve(NAMES.get(tier)+"_nanofab_"+(20442+tier)+".json"))).getAsJsonObject();
    }
    private static List<String> circuitMembers(Path folder,int tier) throws Exception {
        var members=new ArrayList<String>();
        var json=JsonParser.parseString(Files.readString(folder.resolve("circuit"+tier+".json"))).getAsJsonObject();
        assertFalse(json.get("replace").getAsBoolean());
        for(var value:json.getAsJsonArray("values")) {
            String id=value.getAsString();
            if(id.startsWith("#")) {
                assertEquals("#gt6modern:circuit"+(tier+1),id);
                assertTrue(tier<8);
                members.addAll(circuitMembers(folder,tier+1));
            }else members.add(id);
        }
        return List.copyOf(members);
    }

    private static void assertMaterial(JsonObject key,String symbol,String material,String form) {
        var ingredient=key.getAsJsonObject(symbol).getAsJsonObject("ingredient");
        assertEquals("neoforge:components",ingredient.get("type").getAsString());
        assertEquals("gt6modern:form_"+form,ingredient.get("items").getAsString());
        assertEquals("gt6modern:"+material,ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
    }

    private static String techId(int id) { return "gt6modern:standalone_multi_item_technological_"+id; }
    private static ItemStack form(String material,String variant) { return MaterialFormStacks.create(MaterialId.gt6Modern(material),variant,1); }
    private static ItemStack registered(String id) {
        var location=ResourceLocation.parse(id);var item=BuiltInRegistries.ITEM.get(location);
        assertNotSame(Items.AIR,item);assertEquals(location,BuiltInRegistries.ITEM.getKey(item));
        return new ItemStack(item);
    }
}
