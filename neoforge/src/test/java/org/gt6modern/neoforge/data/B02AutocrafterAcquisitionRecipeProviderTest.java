// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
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

class B02AutocrafterAcquisitionRecipeProviderTest {
    private static final List<String> MATERIALS=List.of("steel_galvanized","aluminium","stainless_steel","chromium","titanium");
    private static final List<Integer> CABLES=List.of(28066,28366,28716,29016,29266);
    private static final RegistryAccess REG=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final String SOURCE="src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
    private record Variant(int leftCable,int rightCable,int leftCircuit,int rightCircuit){}
    private record Wrong(int slot,ItemStack replacement){}

    @Test void exactFiveRowsAndStableProviderBytes(@TempDir Path root) throws Exception {
        var provider=new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        List<Path> paths;
        try(var files=Files.walk(root)){paths=files.filter(Files::isRegularFile).sorted().toList();}
        var committed=Path.of(System.getProperty("gt6modern.repoRoot")).resolve("neoforge/src/generated/resources");
        var before=new HashMap<Path,byte[]>();
        for(var file:paths) {
            byte[] bytes=Files.readAllBytes(file);before.put(file,bytes);
            assertArrayEquals(Files.readAllBytes(committed.resolve(root.relativize(file))),bytes,file.toString());
        }
        var folder=root.resolve("data/gt6modern/recipe/b02");
        for(int tier=0;tier<5;tier++) {
            var json=read(folder,tier);
            assertEquals(List.of("WRW","RwR","CMC"),rows(json));
            assertFalse(json.get("mirrored").getAsBoolean());
            var result=json.getAsJsonObject("result");
            assertEquals("gt6modern:machine/basic_processing/"+(20341+tier),result.get("id").getAsString());
            assertEquals(1,result.get("count").getAsInt());
            var source=json.getAsJsonObject("source");
            assertEquals(SOURCE,source.get("legacyPath").getAsString());
            assertEquals(Integer.toString(1497+tier),source.get("legacyLines").getAsString());
            assertEquals("MultiTileEntityBasicMachineElectric",source.get("legacySymbol").getAsString());
            assertEquals("source/"+SOURCE+"#L"+(1497+tier)
                +"#MultiTileEntityBasicMachineElectric@3703e40308c8c030763fd6297dea8b210d2a77b1",source.get("sourceEntryKey").getAsString());
            var key=json.getAsJsonObject("key");
            assertEquals(Set.of("W","R","w","C","M"),key.keySet());
            assertEquals(techId(12081+tier),key.getAsJsonObject("R").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("craftingToolWrench",key.getAsJsonObject("w").get("tool").getAsString());
            assertEquals("gt6modern:circuit"+(tier+1),key.getAsJsonObject("C").getAsJsonObject("ingredient").get("tag").getAsString());
            var casing=key.getAsJsonObject("M").getAsJsonObject("ingredient");
            assertEquals("neoforge:components",casing.get("type").getAsString());
            assertEquals("gt6modern:form_casing_machine_double",casing.get("items").getAsString());
            assertEquals("gt6modern:"+MATERIALS.get(tier),casing.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
            var w=key.getAsJsonObject("W").get("ingredient");
            if(tier==1) assertEquals(List.of(cableId(28366),cableId(28416)),w.getAsJsonArray().asList().stream()
                .map(x->x.getAsJsonObject().get("item").getAsString()).toList());
            else assertEquals(cableId(CABLES.get(tier)),w.getAsJsonObject().get("item").getAsString());
        }
        try(var files=Files.list(folder)){assertEquals(5,files.filter(p->p.getFileName().toString().contains("_autocrafter_")).count());}
        provider.run(CachedOutput.NO_CACHE).join();
        try(var files=Files.walk(root)){assertEquals(paths,files.filter(Files::isRegularFile).sorted().toList());}
        for(var p:paths)assertArrayEquals(before.get(p),Files.readAllBytes(p),p.toString());
    }

    @Test void registeredCodecFortyThreeLawfulAndSixtyWrongGrids(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b02");
        var tagDir=Path.of(System.getProperty("gt6modern.repoRoot")).resolve("neoforge/src/generated/resources/data/gt6modern/tags/item");
        Map<TagKey<Item>,List<Holder<Item>>> before=new HashMap<>();
        BuiltInRegistries.ITEM.getTags().forEach(pair->before.put(pair.getFirst(),pair.getSecond().stream().toList()));
        var bound=new HashMap<>(before);
        for(int tier=1;tier<=8;tier++) {
            var members=circuitMembers(tagDir,tier);
            var expected=new ArrayList<String>();
            for(int id=30300+tier;id<=30306;id++)expected.add(techId(id));
            assertEquals(expected,members,"actual existing upward circuit tag "+tier);
            var tag=TagKey.create(Registries.ITEM,ResourceLocation.parse("gt6modern:circuit"+tier));
            bound.put(tag,members.stream().map(id->BuiltInRegistries.ITEM.wrapAsHolder(registered(id).getItem())).toList());
        }
        try {
            BuiltInRegistries.ITEM.bindTags(bound);
            int legal=0,wrong=0;
            for(int tier=0;tier<5;tier++) {
                int id=20341+tier;
                var recipe=new SourceCraftingRecipe.Serializer().codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),
                    read(folder,tier)).getOrThrow();
                var variants=variants(tier);
                assertEquals(List.of(12,13,8,6,4).get(tier).intValue(),variants.size());
                for(var variant:variants) {
                    var grid=grid(tier,variant);
                    assertEquals(9,grid.stream().filter(s->!s.isEmpty()&&s.getCount()==1).count());
                    var snapshots=grid.stream().map(ItemStack::copy).toList();
                    var input=CraftingInput.of(3,3,grid);
                    assertEquals(3,input.width());assertEquals(3,input.height());
                    assertTrue(recipe.matches(input,null),id+" "+variant);
                    assertTrue(ItemStack.matches(registered("gt6modern:machine/basic_processing/"+id),recipe.assemble(input,REG)));
                    var remainders=recipe.getRemainingItems(input);
                    assertEquals(9,remainders.size());
                    for(int i=0;i<9;i++) {
                        assertTrue(ItemStack.matches(snapshots.get(i),grid.get(i)));
                        if(i==4) {
                            var initial=ToolItemStateAdapter.read(grid.get(i)).orElseThrow();
                            assertTrue(remainders.get(i).is(grid.get(i).getItem()));assertEquals(1,remainders.get(i).getCount());
                            assertEquals(initial.use(800,true).orElseThrow(),ToolItemStateAdapter.read(remainders.get(i)).orElseThrow());
                        } else assertTrue(remainders.get(i).isEmpty(),"solid must be consumed slot "+i);
                    }
                    legal++;
                }
                var canonical=grid(tier,variants.getFirst());
                for(var bad:wrongs(tier)) {
                    assertFalse(ItemStack.matches(canonical.get(bad.slot()),bad.replacement()));
                    var altered=new ArrayList<>(canonical);altered.set(bad.slot(),bad.replacement());
                    var unchanged=altered.stream().map(ItemStack::copy).toList();
                    var invalid=CraftingInput.of(3,3,altered);
                    assertFalse(recipe.matches(invalid,null),id+" wrong slot "+bad.slot());
                    assertTrue(recipe.assemble(invalid,REG).isEmpty());
                    assertTrue(recipe.getRemainingItems(invalid).stream().allMatch(ItemStack::isEmpty));
                    for(int slot=0;slot<9;slot++)assertTrue(ItemStack.matches(unchanged.get(slot),altered.get(slot)));
                    wrong++;
                }
            }
            assertEquals(43,legal);assertEquals(60,wrong);
        } finally {BuiltInRegistries.ITEM.bindTags(before);}
    }

    private static List<Variant> variants(int tier) {
        int c=30301+tier,w=CABLES.get(tier);var out=new ArrayList<Variant>();
        out.add(new Variant(w,w,c,c));
        for(int alt=c+1;alt<=30306;alt++){out.add(new Variant(w,w,alt,c));out.add(new Variant(w,w,c,alt));}
        out.add(new Variant(w,w,30306,30306));
        if(tier==1){out.add(new Variant(28416,w,c,c));out.add(new Variant(w,28416,c,c));out.add(new Variant(28416,28416,c,c));}
        return out;
    }
    private static List<ItemStack> grid(int tier,Variant v) {
        return List.of(registered(cableId(v.leftCable())),tech(12081+tier),registered(cableId(v.rightCable())),
            tech(12081+tier),tool("wrench"),tech(12081+tier),tech(v.leftCircuit()),
            form(MATERIALS.get(tier),"casing_machine_double"),tech(v.rightCircuit()));
    }
    private static List<Wrong> wrongs(int tier) {
        int neighbor=tier==0?1:tier-1,wrongCircuit=tier==0?30201:30300+tier;
        var arm=tech(12081+neighbor);var cable=registered(cableId(CABLES.get(neighbor)));
        return List.of(new Wrong(1,arm),new Wrong(3,arm),new Wrong(5,arm),new Wrong(0,cable),new Wrong(2,cable),
            new Wrong(6,tech(wrongCircuit)),new Wrong(8,tech(wrongCircuit)),new Wrong(7,form(MATERIALS.get(tier),"casing_machine")),
            new Wrong(7,form(MATERIALS.get(neighbor),"casing_machine_double")),new Wrong(4,tool("screwdriver")),
            new Wrong(4,ItemStack.EMPTY),new Wrong(2,ItemStack.EMPTY));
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
    private static JsonObject read(Path folder,int tier) throws Exception {
        return JsonParser.parseString(Files.readString(folder.resolve(MATERIALS.get(tier)+"_autocrafter_"+(20341+tier)+".json"))).getAsJsonObject();
    }
    private static String techId(int id){return "gt6modern:standalone_multi_item_technological_"+id;}
    private static ItemStack tech(int id){return registered(techId(id));}
    private static String cableId(int id){return "gt6modern:transport/electric_cable/"+id;}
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
