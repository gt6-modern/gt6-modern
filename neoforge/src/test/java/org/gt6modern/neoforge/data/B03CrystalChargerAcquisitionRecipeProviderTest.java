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

class B03CrystalChargerAcquisitionRecipeProviderTest {
    private static final String[] CASINGS = {"tin_alloy", "steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium", "iridium"};
    private static final int[] LAWFUL = {11, 11, 9, 7, 5, 3, 1};
    private static final RegistryAccess REG=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final SourceCraftingRecipe.Serializer CODEC=new SourceCraftingRecipe.Serializer();

    @Test void sevenSmallStableExactRecipesAndPhysicalMapAndStreamCodec47Lawful35Wrong(@TempDir Path root)throws Exception{
        verifyFamily(root,false);
    }

    @Test void sevenLargeStableExactRecipesAndPhysicalMapAndStreamCodec47Lawful42Wrong(@TempDir Path root)throws Exception{
        verifyFamily(root,true);
    }

    @Test void twoZpmDechargersPreservePinnedSourceAndExactPhysicalGrid(@TempDir Path root) throws Exception {
        var provider = new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        var folder = root.resolve("data/gt6modern/recipe/b03");
        var committed = Path.of(System.getProperty("gt6modern.repoRoot")).resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b03");
        Map<TagKey<Item>,List<Holder<Item>>> before = new HashMap<>();
        BuiltInRegistries.ITEM.getTags().forEach(pair -> before.put(pair.getFirst(), pair.getSecond().stream().toList()));
        var bound = new HashMap<>(before);
        bound.put(TagKey.create(Registries.ITEM, ResourceLocation.parse("gt6modern:circuit6")),
            List.of(BuiltInRegistries.ITEM.wrapAsHolder(tech(30306).getItem())));
        try {
            BuiltInRegistries.ITEM.bindTags(bound);
            for (int id : new int[] {11170, 11171}) {
                boolean quantum = id == 11170;
                var path = folder.resolve("zpm_decharger_" + id + ".json");
                assertArrayEquals(Files.readAllBytes(committed.resolve(path.getFileName())), Files.readAllBytes(path));
                var json = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
                assertEquals(quantum ? "1000" : "1001", json.getAsJsonObject("source").get("legacyLines").getAsString());
                assertEquals(quantum ? "MultiTileEntityZPMDechargerQU" : "MultiTileEntityZPMDechargerEU",
                    json.getAsJsonObject("source").get("legacySymbol").getAsString());
                var recipe = CODEC.codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE), json).getOrThrow();
                assertEquals(List.of("PCP", "CMC", "FCF"), recipe.pattern());
                var target = registered("machine/crystal_charger/" + id);
                var proc = tech(quantum ? 30502 : 30504);
                var casing = MaterialFormStacks.create(MaterialId.gt6Modern("osmiridium"), "casing_machine_dense", 1);
                var grid = List.of(proc, tech(30306), proc.copy(), tech(30306), casing, tech(30306), tech(12106), tech(30306), tech(12106));
                var input = CraftingInput.of(3, 3, grid);
                assertTrue(recipe.matches(input, null));
                assertTrue(ItemStack.matches(target, recipe.assemble(input, REG)));
                for (var wrong : List.of(replace(grid, 0, tech(quantum ? 30504 : 30502)),
                        replace(grid, 1, tech(30305)), replace(grid, 6, tech(12105)),
                        replace(grid, 4, MaterialFormStacks.create(MaterialId.gt6Modern("osmiridium"), "casing_machine", 1)))) {
                    assertFalse(recipe.matches(CraftingInput.of(3, 3, wrong), null));
                }
            }
        } finally {
            BuiltInRegistries.ITEM.bindTags(before);
        }
    }

    private static void verifyFamily(Path root,boolean large)throws Exception{
        var provider=new B02ToolManufacturingRecipeProvider(new PackOutput(root));provider.run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b03");
        try(var paths=Files.walk(root)){assertEquals(539,paths.filter(Files::isRegularFile).count());}
        try(var paths=Files.list(folder)){assertEquals(298,paths.count());}
        var committed=Path.of(System.getProperty("gt6modern.repoRoot")).resolve("neoforge/src/generated/resources");
        var snapshots=new HashMap<Path,byte[]>();
        var tags=committed.resolve("data/gt6modern/tags/item");
        Map<TagKey<Item>,List<Holder<Item>>> before=new HashMap<>();
        BuiltInRegistries.ITEM.getTags().forEach(pair->before.put(pair.getFirst(),pair.getSecond().stream().toList()));
        var bound=new HashMap<>(before);
        for(int tier=0;tier<=8;tier++){
            var ids=circuitMembers(tags,tier);var expected=new ArrayList<String>();for(int id=30300+Math.max(1,tier);id<=30306;id++)expected.add("gt6modern:standalone_multi_item_technological_"+id);
            assertEquals(expected,ids);
            var members=ids.stream().map(id->BuiltInRegistries.ITEM.wrapAsHolder(registered(id.substring("gt6modern:".length())).getItem())).toList();
            bound.put(TagKey.create(Registries.ITEM,ResourceLocation.parse("gt6modern:circuit"+tier)),members);
        }
        int legal=0,wrong=0;
        try{
            BuiltInRegistries.ITEM.bindTags(bound);
            for(int i=0;i<CASINGS.length;i++){
                int id=(large?10140:10130)+i;var p=folder.resolve("crystal_charger_"+id+".json");
                var bytes=Files.readAllBytes(p);snapshots.put(p,bytes);assertArrayEquals(Files.readAllBytes(committed.resolve(root.relativize(p))),bytes);
                var j=JsonParser.parseString(Files.readString(p)).getAsJsonObject();assertEquals("gt6modern:source_crafting",j.get("type").getAsString());
                assertEquals(List.of("FCF","FCF","PMP"),j.getAsJsonArray("pattern").asList().stream().map(v->v.getAsString()).toList());assertFalse(j.get("mirrored").getAsBoolean());
                assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",j.getAsJsonObject("source").get("legacyPath").getAsString());
                assertEquals(large?"972":"971",j.getAsJsonObject("source").get("legacyLines").getAsString());
                assertEquals(large?"MultiTileEntityCrystalChargerLarge":"MultiTileEntityCrystalCharger",j.getAsJsonObject("source").get("legacySymbol").getAsString());
                assertEquals("gt6modern:machine/crystal_charger/"+registrySuffix(i,large),j.getAsJsonObject("result").get("id").getAsString());assertEquals(1,j.getAsJsonObject("result").get("count").getAsInt());
                var keys=j.getAsJsonObject("key");assertEquals(Set.of("F","C","P","M"),keys.keySet());assertEquals("gt6modern:circuit"+i,keys.getAsJsonObject("C").getAsJsonObject("ingredient").get("tag").getAsString());
                assertEquals("gt6modern:standalone_multi_item_technological_"+(12100+i),
                    keys.getAsJsonObject("F").getAsJsonObject("ingredient").get("item").getAsString());
                assertEquals("gt6modern:standalone_multi_item_technological_30503",
                    keys.getAsJsonObject("P").getAsJsonObject("ingredient").get("item").getAsString());
                var casing=keys.getAsJsonObject("M").getAsJsonObject("ingredient");
                if(large){
                    assertEquals("gt6modern:machine/crystal_charger/"+registrySuffix(i,false),casing.get("item").getAsString());
                }else{
                    assertEquals("gt6modern:form_casing_machine",casing.get("items").getAsString());
                    assertEquals("gt6modern:"+CASINGS[i],casing.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
                }
                var recipe=CODEC.codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),j).getOrThrow();
                var buf=new RegistryFriendlyByteBuf(Unpooled.buffer(),REG);
                try{
                    CODEC.streamCodec().encode(buf,recipe);var round=CODEC.streamCodec().decode(buf);
                    assertEquals(recipe.source(),round.source());assertEquals(recipe.pattern(),round.pattern());assertTrue(ItemStack.matches(recipe.result(),round.result()));
                    int minimum = Math.max(1,i);
                    var field = tech(12100+i);
                    var circuit = tech(30300+minimum);
                    var processor = tech(30503);
                    var base = List.of(field,circuit,field.copy(),field.copy(),circuit.copy(),field.copy(),
                        processor,large?charger(i,false):casing(i,"casing_machine"),processor.copy());
                    var variants = new ArrayList<List<ItemStack>>();
                    variants.add(base);
                    for(int slot:new int[]{1,4})for(int alt=30301+minimum;alt<=30306;alt++)
                        variants.add(replace(base,slot,tech(alt)));
                    assertEquals(LAWFUL[i],variants.size());
                    for(var v:variants){verify(recipe,v,true,i,large);verify(round,v,true,i,large);legal++;}
                    int adjacent = i==0?1:i-1;
                    var negatives = new ArrayList<>(List.of(
                        replace(base,0,tech(12100+adjacent)),replace(base,6,tech(30502)),
                        replace(base,7,casing(i,large?"casing_machine":"casing_machine_double")),
                        replace(base,1,tech(minimum==1?30201:30300+minimum-1)),
                        replace(base,3,ItemStack.EMPTY)));
                    if(large)negatives.add(replace(base,7,charger(adjacent,false)));
                    for(var v:negatives){verify(recipe,v,false,i,large);verify(round,v,false,i,large);wrong++;}
                }finally{buf.release();}
            }
        }finally{BuiltInRegistries.ITEM.bindTags(before);}
        assertEquals(47,legal);assertEquals(large?42:35,wrong);
        provider.run(CachedOutput.NO_CACHE).join();
        for(var e:snapshots.entrySet())assertArrayEquals(e.getValue(),Files.readAllBytes(e.getKey()));
    }

    private static void verify(SourceCraftingRecipe recipe,List<ItemStack> grid,boolean valid,int tier,boolean large){
        var before=grid.stream().map(ItemStack::copy).toList();var input=CraftingInput.of(3,3,grid);
        assertEquals(valid,recipe.matches(input,null));
        if(valid)assertTrue(ItemStack.matches(charger(tier,large),recipe.assemble(input,REG)));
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
    private static String registrySuffix(int tier,boolean large){
        return tier==0?(large?"101401016":"101301015"):Integer.toString((large?10140:10130)+tier);
    }
    private static ItemStack charger(int tier,boolean large){return registered("machine/crystal_charger/"+registrySuffix(tier,large));}
    private static ItemStack tech(int id){return registered("standalone_multi_item_technological_"+id);}
    private static ItemStack registered(String path){var key=ResourceLocation.parse("gt6modern:"+path);var item=BuiltInRegistries.ITEM.get(key);assertNotSame(Items.AIR,item);assertEquals(key,BuiltInRegistries.ITEM.getKey(item));return new ItemStack(item);}
}
