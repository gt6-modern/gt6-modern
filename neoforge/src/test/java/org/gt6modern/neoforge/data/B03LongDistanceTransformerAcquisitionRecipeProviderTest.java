// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class B03LongDistanceTransformerAcquisitionRecipeProviderTest {
    private static final RegistryAccess REG=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final int[] M_SLOTS={1,3,5,7};
    private static String sourceTransformer(int tier){return "gt6modern:machine/energy_converter/"+(10044+tier);}
    private static String endpoint(int tier){return "gt6modern:machine/energy_converter/"+(10064+tier);}
    private static String transport(String family,int id){return "gt6modern:transport/"+family+"/"+id;}

    @Test void fiveUniqueTypedSourceOutputsAndStableGeneration(@TempDir Path root)throws Exception {
        var provider=new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b03");
        try(var paths=Files.list(folder)){
            assertEquals(209,paths.count());
        }
        try(var paths=Files.list(folder)){
            assertEquals(5,paths.filter(p->p.getFileName().toString().startsWith("long_distance_transformer_")).count());
        }
        var counts=new HashMap<String,Integer>();
        try(var paths=Files.walk(root.resolve("data/gt6modern/recipe"))) {
            for(var p:paths.filter(Files::isRegularFile).toList()) {
                var json=JsonParser.parseString(Files.readString(p)).getAsJsonObject();
                if(json.has("result")&&json.get("result").isJsonObject()&&json.getAsJsonObject("result").has("id"))
                    counts.merge(json.getAsJsonObject("result").get("id").getAsString(),1,Integer::sum);
            }
        }
        var before=new TreeMap<Path,String>();
        for(int i=0;i<5;i++) {
            var path=folder.resolve("long_distance_transformer_"+(10064+i)+".json");
            before.put(path,Files.readString(path));
            var j=JsonParser.parseString(before.get(path)).getAsJsonObject();
            assertEquals("gt6modern:source_crafting",j.get("type").getAsString());
            assertEquals(List.of("WMW","MxM","WMW"),j.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
            assertFalse(j.get("mirrored").getAsBoolean());
            var source=j.getAsJsonObject("source");
            assertEquals(Integer.toString(909+i),source.get("legacyLines").getAsString());
            assertEquals("MultiTileEntityLongDistanceTransformer",source.get("legacySymbol").getAsString());
            assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",source.get("legacyPath").getAsString());
            assertEquals("source/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L"+(909+i)
                +"#MultiTileEntityLongDistanceTransformer@3703e40308c8c030763fd6297dea8b210d2a77b1",
                source.get("sourceEntryKey").getAsString());
            assertEquals(endpoint(i),j.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,j.getAsJsonObject("result").get("count").getAsInt());assertEquals(1,counts.get(endpoint(i)));
            var keys=j.getAsJsonObject("key");assertEquals(Set.of("W","M","x"),keys.keySet());
            assertExactItem(keys.getAsJsonObject("W"),transport("electric_cable",28419));
            assertExactItem(keys.getAsJsonObject("M"),sourceTransformer(i));
            var tool=keys.getAsJsonObject("x");assertEquals(Set.of("tool"),tool.keySet());
            assertEquals("craftingToolWireCutter",tool.get("tool").getAsString());
        }
        provider.run(CachedOutput.NO_CACHE).join();
        for(var e:before.entrySet())assertEquals(e.getValue(),Files.readString(e.getKey()));
    }
    private static void assertExactItem(JsonObject key,String expected) {
        assertEquals(Set.of("ingredient"),key.keySet());
        var ingredient=key.getAsJsonObject("ingredient");
        assertEquals(Set.of("item"),ingredient.keySet());
        assertEquals(expected,ingredient.get("item").getAsString());
    }

    @Test void realRegisteredCodecFiveExactGridsAnd45IndependentWrongSlots(@TempDir Path root)throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        int lawful=0,wrong=0;
        for(int i=0;i<5;i++) {
            var j=JsonParser.parseString(Files.readString(root.resolve("data/gt6modern/recipe/b03/long_distance_transformer_"+(10064+i)+".json")));
            var recipe=new SourceCraftingRecipe.Serializer().codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),j).getOrThrow();
            var grid=grid(i);
            var snapshots=grid.stream().map(ItemStack::copy).toList();
            var input=CraftingInput.of(3,3,grid);
            assertTrue(recipe.matches(input,null),endpoint(i));
            var result=recipe.assemble(input,REG);
            assertEquals(endpoint(i),BuiltInRegistries.ITEM.getKey(result.getItem()).toString());
            assertEquals(1,result.getCount());
            var remainder=recipe.getRemainingItems(input);
            var initial=ToolItemStateAdapter.read(grid.get(4)).orElseThrow();
            assertEquals(initial.use(400,true).orElseThrow(),ToolItemStateAdapter.read(remainder.get(4)).orElseThrow());
            assertEquals(grid.get(4).getItem(),remainder.get(4).getItem());assertEquals(1,remainder.get(4).getCount());
            for(int slot=0;slot<9;slot++){
                assertTrue(ItemStack.matches(snapshots.get(slot),grid.get(slot)));
                if(slot!=4)assertTrue(remainder.get(slot).isEmpty());
            }
            lawful++;
            int neighbor=i==0?1:i-1;
            for(int slot:M_SLOTS){reject(recipe,grid,slot,physical(sourceTransformer(neighbor)));wrong++;}
            reject(recipe,grid,0,physical(transport("electric_wire",28403)));wrong++;
            reject(recipe,grid,2,physical(transport("electric_cable",28369)));wrong++;
            reject(recipe,grid,6,physical(transport("electric_cable",28416)));wrong++;
            reject(recipe,grid,8,physical(transport("electric_cable",28417)));wrong++;
            reject(recipe,grid,4,tool("screwdriver"));wrong++;
        }
        assertEquals(5,lawful);assertEquals(45,wrong);
    }
    private static List<ItemStack> grid(int tier) {
        String wire=transport("electric_cable",28419),machine=sourceTransformer(tier);
        return List.of(physical(wire),physical(machine),physical(wire),physical(machine),tool("wirecutter"),
            physical(machine),physical(wire),physical(machine),physical(wire));
    }
    private static void reject(SourceCraftingRecipe recipe,List<ItemStack> lawful,int slot,ItemStack wrong) {
        var grid=new ArrayList<>(lawful);grid.set(slot,wrong);
        var snapshots=grid.stream().map(ItemStack::copy).toList();
        var input=CraftingInput.of(3,3,grid);
        assertFalse(recipe.matches(input,null));assertTrue(recipe.assemble(input,REG).isEmpty());
        assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
        for(int i=0;i<9;i++)assertTrue(ItemStack.matches(snapshots.get(i),grid.get(i)));
    }
    private static ItemStack tool(String kind) {
        var stack=physical("gt6modern:standalone_tool_"+kind);
        ToolItemStateAdapter.write(stack,new ToolItemState(1,MaterialId.gt6Modern("steel"),MaterialId.gt6Modern("steel"),
            100000,5000,0,0,0,kind));return stack;
    }
    private static ItemStack physical(String id) {
        var key=ResourceLocation.parse(id);var item=BuiltInRegistries.ITEM.get(key);
        assertNotEquals(Items.AIR,item);assertEquals(key,BuiltInRegistries.ITEM.getKey(item));
        return new ItemStack(item);
    }
}
