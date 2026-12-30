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
import java.util.HashSet;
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

class B02UpperEmitterSensorSourceRecipeProviderTest {
    private static final List<String> TIERS=List.of("steel_galvanized","aluminium","stainless_steel","chromium","titanium");
    private static final List<String> NAMES=List.of("lv","mv","hv","ev","iv");
    private static final int[] QUAD={28053,28353,28703,29003,29253};
    private static final int[] SINGLE={28050,28350,28700,29000,29250};
    private static final int[] CABLE={28066,28366,28716,29016,29266};
    private static final List<String> SILICA=List.of("milky_quartz","void_quartz","sunny_quartz","lavender_quartz",
        "red_quartz","blaze_quartz","smokey_quartz","mana_quartz","elven_quartz","quartz_black",
        "certus_quartz","charged_certus_quartz","fluix","quartzite","glass");
    private static final List<String> EMERALDS=List.of("aquamarine","morganite","heliodor","goshenite","bixbite","maxixe","emeradic");
    private static final RegistryAccess REG=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private record Wrong(int slot,ItemStack stack) {}

    @Test void sourceRowsTypedIngredientsAndOfficialBytes(@TempDir Path root) throws Exception {
        var provider=new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        List<Path> files;
        try(var paths=Files.walk(root)){files=paths.filter(Files::isRegularFile).sorted().toList();}
        var generated=Path.of(System.getProperty("gt6modern.repoRoot")).resolve("neoforge/src/generated/resources");
        var snapshots=new ArrayList<byte[]>();
        for(var path:files){
            var bytes=Files.readAllBytes(path);snapshots.add(bytes);
            assertArrayEquals(Files.readAllBytes(generated.resolve(root.relativize(path))),bytes,path.toString());
        }
        var folder=root.resolve("data/gt6modern/recipe/b02");
        for(int tier=1;tier<=4;tier++)for(boolean emitter:new boolean[]{true,false}){
            int id=(emitter?12121:12141)+tier,line=(emitter?437:448)+tier;
            var json=read(folder,tier,emitter);
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals(emitter?List.of("SPC","WQP","CWS"):List.of("P Q","PS ","CPP"),
                json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
            assertEquals(techId(id),json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());
            var source=json.getAsJsonObject("source");
            var symbol="IL."+(emitter?"EMITTERS":"SENSORS")+"["+(tier+1)+"]";
            var path="src/main/java/gregtech/items/MultiItemTechnological.java";
            assertEquals(path,source.get("legacyPath").getAsString());
            assertEquals(Integer.toString(line),source.get("legacyLines").getAsString());
            assertEquals(symbol,source.get("legacySymbol").getAsString());
            assertEquals("source/"+path+"#L"+line+"#"+symbol+"@3703e40308c8c030763fd6297dea8b210d2a77b1",
                source.get("sourceEntryKey").getAsString());
            var key=json.getAsJsonObject("key");
            assertEquals(emitter?Set.of("S","P","C","W","Q"):Set.of("S","P","C","Q"),key.keySet());
            assertMaterial(key,"P",TIERS.get(tier),"plate_curved");
            assertEquals("gt6modern:circuit"+(tier+1),key.getAsJsonObject("C").getAsJsonObject("ingredient").get("tag").getAsString());
            var expected=new HashSet<String>();
            expected.add("gt6modern:transport/electric_wire/"+(emitter?QUAD[tier]:SINGLE[tier]));
            if(tier==1)expected.add("gt6modern:transport/electric_wire/"+(emitter?28403:28400));
            assertEquals(expected,descriptors(key,"S"));
            if(emitter)assertEquals(tier==1?Set.of("gt6modern:transport/electric_cable/28366","gt6modern:transport/electric_cable/28416")
                :Set.of("gt6modern:transport/electric_cable/"+CABLE[tier]),descriptors(key,"W"));
            var phase=new HashSet<String>();
            if(tier==1){phase.add("minecraft:quartz");SILICA.forEach(m->phase.add("gt6modern:form_gem@gt6modern:"+m));}
            else if(tier==2){phase.add("minecraft:emerald");EMERALDS.forEach(m->phase.add("gt6modern:form_gem@gt6modern:"+m));}
            else phase.add(tier==3?"minecraft:ender_pearl":"minecraft:ender_eye");
            assertEquals(phase,descriptors(key,"Q"));
        }
        provider.run(CachedOutput.NO_CACHE).join();
        try(var paths=Files.walk(root)){assertEquals(files,paths.filter(Files::isRegularFile).sorted().toList());}
        for(int i=0;i<files.size();i++)assertArrayEquals(snapshots.get(i),Files.readAllBytes(files.get(i)),files.get(i).toString());
    }

    @Test void actualCodecAcceptsEachPhysicalAlternativeIndependentlyAndRejectsWrongSource(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b02");
        var tagPath=Path.of(System.getProperty("gt6modern.repoRoot")).resolve("neoforge/src/generated/resources/data/gt6modern/tags/item");
        java.util.Map<net.minecraft.tags.TagKey<net.minecraft.world.item.Item>,List<net.minecraft.core.Holder<net.minecraft.world.item.Item>>> before=new java.util.HashMap<>();
        BuiltInRegistries.ITEM.getTags().forEach(pair->before.put(pair.getFirst(),pair.getSecond().stream().toList()));
        var bound=new java.util.HashMap<>(before);
        for(int tier=1;tier<=8;tier++){
            var members=circuitMembers(tagPath,tier);var expected=new ArrayList<String>();
            for(int c=30300+tier;c<=30306;c++)expected.add(techId(c));
            assertEquals(expected,members);
            var tag=net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,ResourceLocation.parse("gt6modern:circuit"+tier));
            bound.put(tag,members.stream().map(id->BuiltInRegistries.ITEM.wrapAsHolder(registered(id).getItem())).toList());
        }
        try{
            BuiltInRegistries.ITEM.bindTags(bound);
            int legal=0,negative=0;
            for(int tier=1;tier<=4;tier++)for(boolean emitter:new boolean[]{true,false}){
                int id=(emitter?12121:12141)+tier;
                var recipe=new SourceCraftingRecipe.Serializer().codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),read(folder,tier,emitter)).getOrThrow();
                var base=grid(tier,emitter);
                checkLegal(recipe,base,id,emitter);legal++;
                for(int slot:emitter?new int[]{2,6}:new int[]{6})for(int c=30302+tier;c<=30306;c++){
                    checkLegal(recipe,replaced(base,slot,registered(techId(c))),id,emitter);legal++;
                }
                var gems=tier==1?SILICA:tier==2?EMERALDS:List.<String>of();
                for(String gem:gems){checkLegal(recipe,replaced(base,emitter?4:2,form(gem,"gem")),id,emitter);legal++;}
                if(tier==1){
                    for(int slot:emitter?new int[]{0,8}:new int[]{4}){
                        checkLegal(recipe,replaced(base,slot,wire(emitter?28403:28400)),id,emitter);legal++;
                    }
                    if(emitter)for(int slot:new int[]{3,7}){
                        checkLegal(recipe,replaced(base,slot,cable(28416)),id,true);legal++;
                    }
                }
                var bad=emitter?List.of(new Wrong(0,wire(SINGLE[tier])),new Wrong(8,wire(SINGLE[tier])),
                    new Wrong(0,wire(QUAD[tier-1])),new Wrong(3,wire(SINGLE[tier])),new Wrong(7,wire(SINGLE[tier])),
                    new Wrong(3,cable(CABLE[tier-1])),new Wrong(1,form(TIERS.get(tier),"plate")),
                    new Wrong(5,form(TIERS.get(tier-1),"plate_curved")),new Wrong(2,registered(techId(30300+tier))),
                    new Wrong(6,registered(techId(30300+tier))),new Wrong(4,new ItemStack(Items.DIAMOND)))
                    :List.of(new Wrong(1,form(TIERS.get(tier),"plate_curved")),new Wrong(5,form(TIERS.get(tier),"plate_curved")),
                    new Wrong(4,wire(QUAD[tier])),new Wrong(4,cable(CABLE[tier])),new Wrong(4,wire(SINGLE[tier-1])),
                    new Wrong(0,form(TIERS.get(tier),"plate")),new Wrong(8,form(TIERS.get(tier-1),"plate_curved")),
                    new Wrong(6,registered(techId(30300+tier))),new Wrong(2,new ItemStack(Items.DIAMOND)));
                for(var wrong:bad){
                    assertFalse(wrong.stack().isEmpty());assertFalse(ItemStack.matches(base.get(wrong.slot()),wrong.stack()));
                    var changed=replaced(base,wrong.slot(),wrong.stack());var copy=changed.stream().map(ItemStack::copy).toList();
                    var input=CraftingInput.of(3,3,changed);
                    assertFalse(recipe.matches(input,null),id+" wrong slot "+wrong.slot());
                    assertTrue(recipe.assemble(input,REG).isEmpty());assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
                    for(int slot=0;slot<9;slot++)assertTrue(ItemStack.matches(copy.get(slot),changed.get(slot)));
                    negative++;
                }
            }
            assertEquals(87,legal);
            assertEquals(80,negative);
        }finally{BuiltInRegistries.ITEM.bindTags(before);}
    }

    private static void checkLegal(SourceCraftingRecipe recipe,List<ItemStack> grid,int id,boolean emitter){
        assertEquals(emitter?9:7,grid.stream().filter(s->!s.isEmpty()).count());
        assertTrue(grid.stream().allMatch(s->s.isEmpty()||s.getCount()==1));
        var copies=grid.stream().map(ItemStack::copy).toList();
        var input=CraftingInput.of(3,3,grid);assertEquals(3,input.width());assertEquals(3,input.height());
        assertTrue(recipe.matches(input,null),id+" legal physical input");
        assertTrue(ItemStack.matches(registered(techId(id)),recipe.assemble(input,REG)));
        var remainder=recipe.getRemainingItems(input);assertEquals(9,remainder.size());
        assertTrue(remainder.stream().allMatch(ItemStack::isEmpty));
        for(int slot=0;slot<9;slot++)assertTrue(ItemStack.matches(copies.get(slot),grid.get(slot)));
    }

    private static List<ItemStack> replaced(List<ItemStack> base,int slot,ItemStack stack){
        var result=new ArrayList<>(base);result.set(slot,stack);return result;
    }
    private static List<ItemStack> grid(int tier,boolean emitter){
        var plate=form(TIERS.get(tier),"plate_curved");var circuit=registered(techId(30301+tier));
        var gem=new ItemStack(switch(tier){case 1->Items.QUARTZ;case 2->Items.EMERALD;case 3->Items.ENDER_PEARL;case 4->Items.ENDER_EYE;default->throw new IllegalArgumentException();});
        return emitter?List.of(wire(QUAD[tier]),plate,circuit,cable(CABLE[tier]),gem,plate,circuit,cable(CABLE[tier]),wire(QUAD[tier]))
            :List.of(plate,ItemStack.EMPTY,gem,plate,wire(SINGLE[tier]),ItemStack.EMPTY,circuit,plate,plate);
    }
    private static ItemStack wire(int id){return registered("gt6modern:transport/electric_wire/"+id);}
    private static ItemStack cable(int id){return registered("gt6modern:transport/electric_cable/"+id);}
    private static JsonObject read(Path folder,int tier,boolean emitter)throws Exception{
        return JsonParser.parseString(Files.readString(folder.resolve("compact_"+NAMES.get(tier)+"_"+(emitter?"emitter_":"sensor_")+((emitter?12121:12141)+tier)+".json"))).getAsJsonObject();
    }
    private static Set<String> descriptors(JsonObject key,String symbol){
        var value=key.getAsJsonObject(symbol).get("ingredient");
        var entries=value.isJsonArray()?value.getAsJsonArray().asList():List.of(value);
        Set<String> descriptors=new HashSet<>();
        for(var entry:entries){
            var obj=entry.getAsJsonObject();
            if(obj.has("item"))descriptors.add(obj.get("item").getAsString());
            else{
                assertEquals("neoforge:components",obj.get("type").getAsString());
                descriptors.add(obj.get("items").getAsString()+"@"+obj.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
            }
        }
        assertEquals(entries.size(),descriptors.size());return descriptors;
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
