// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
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

class B02TaHfCInnerCrucibleAcquisitionRecipeProviderTest {
    private static final String MATERIAL="tantalum_hafnium_carbide";
    private static final RegistryAccess REG=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test void exactProviderRowsAndPhysicalDescriptors(@TempDir Path root)throws Exception{
        var provider=new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        var committed=Path.of(System.getProperty("gt6modern.repoRoot")).resolve("neoforge/src/generated/resources");
        List<Path> files;try(var paths=Files.walk(root)){files=paths.filter(Files::isRegularFile).sorted().toList();}
        for(var f:files)assertArrayEquals(Files.readAllBytes(committed.resolve(root.relativize(f))),Files.readAllBytes(f));
        var folder=root.resolve("data/gt6modern/recipe/b02");
        var json=read(folder);var source=json.getAsJsonObject("source");var keys=json.getAsJsonObject("key");
        assertEquals(List.of("PhP","PwP","PPP"),json.getAsJsonArray("pattern").asList().stream().map(e->e.getAsString()).toList());
        assertFalse(json.get("mirrored").getAsBoolean());
        assertEquals("gt6modern:machine/tool_machine/1043",json.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());
        assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",source.get("legacyPath").getAsString());
        assertEquals("288",source.get("legacyLines").getAsString());
        assertEquals("MultiTileEntitySmeltery",source.get("legacySymbol").getAsString());
        assertEquals("source/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L288#MultiTileEntitySmeltery@3703e40308c8c030763fd6297dea8b210d2a77b1",source.get("sourceEntryKey").getAsString());
        assertEquals(Set.of("P","h","w"),keys.keySet());
        assertEquals("craftingToolHardHammer",keys.getAsJsonObject("h").get("tool").getAsString());
        assertEquals("craftingToolWrench",keys.getAsJsonObject("w").get("tool").getAsString());
        assertMaterials(keys,"P",Set.of(MATERIAL),"plate");
        provider.run(CachedOutput.NO_CACHE).join();
        try(var paths=Files.walk(root)){assertEquals(files,paths.filter(Files::isRegularFile).sorted().toList());}
        for(var f:files)assertArrayEquals(Files.readAllBytes(committed.resolve(root.relativize(f))),Files.readAllBytes(f));
    }
    @Test void exactCodecCanonicalAndEightWrongRegisteredGrids(@TempDir Path root)throws Exception{
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b02");
        var recipe=new SourceCraftingRecipe.Serializer().codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),read(folder)).getOrThrow();
        var grid=grid(java.util.Collections.nCopies(7,form(MATERIAL,"plate")),false);
        assertLegal(recipe,grid,1043,800);
        var wrong=List.of(replace(grid,0,form("tungsten","plate")),replace(grid,2,form("iridium","plate")),
            replace(grid,3,form(MATERIAL,"plate_quintuple")),replace(grid,1,tool("screwdriver")),
            replace(grid,4,tool("screwdriver")),swap(grid),replace(grid,4,ItemStack.EMPTY),replace(grid,8,ItemStack.EMPTY));
        assertEquals(8,wrong.size());
        for(var g:wrong)assertWrong(recipe,g);
    }
    private static void assertLegal(SourceCraftingRecipe recipe,List<ItemStack> grid,int id,int second){
        var copy=grid.stream().map(ItemStack::copy).toList();var input=CraftingInput.of(3,3,grid);
        assertTrue(recipe.matches(input,null));assertTrue(ItemStack.matches(registered("gt6modern:machine/tool_machine/"+id),recipe.assemble(input,REG)));
        var remaining=recipe.getRemainingItems(input);assertEquals(9,remaining.size());
        for(int s=0;s<9;s++){
            assertTrue(ItemStack.matches(copy.get(s),grid.get(s)));
            if(s==1||s==4){assertTrue(remaining.get(s).is(grid.get(s).getItem()));assertEquals(1,remaining.get(s).getCount());
                assertEquals(ToolItemStateAdapter.read(grid.get(s)).orElseThrow().use(s==1?400:second,true).orElseThrow(),ToolItemStateAdapter.read(remaining.get(s)).orElseThrow());}
            else assertTrue(remaining.get(s).isEmpty());
        }
    }
    private static void assertWrong(SourceCraftingRecipe recipe,List<ItemStack> grid){
        var copy=grid.stream().map(ItemStack::copy).toList();var in=CraftingInput.of(3,3,grid);
        assertFalse(recipe.matches(in,null));assertTrue(recipe.assemble(in,REG).isEmpty());assertTrue(recipe.getRemainingItems(in).stream().allMatch(ItemStack::isEmpty));
        for(int s=0;s<9;s++)assertTrue(ItemStack.matches(copy.get(s),grid.get(s)));
    }
    private static List<ItemStack> replace(List<ItemStack> g,int s,ItemStack value){var r=new ArrayList<>(g);r.set(s,value);return r;}
    private static List<ItemStack> swap(List<ItemStack> g){var r=new ArrayList<>(g);java.util.Collections.swap(r,1,4);return r;}
    private static List<ItemStack> grid(List<ItemStack> p,boolean q){
        return List.of(p.get(0).copy(),tool("hardhammer"),p.get(1).copy(),p.get(2).copy(),tool(q?"chisel":"wrench"),p.get(3).copy(),p.get(4).copy(),p.get(5).copy(),p.get(6).copy());
    }
    private static JsonObject read(Path p)throws Exception{return JsonParser.parseString(Files.readString(p.resolve("tantalum_hafnium_carbide_inner_crucible_1043.json"))).getAsJsonObject();}
    private static void assertMaterials(JsonObject keys,String glyph,Set<String> materials,String variant){
        var ingredient=keys.getAsJsonObject(glyph).get("ingredient");
        var actual=new java.util.HashSet<String>();
        var objects=ingredient.isJsonArray()?ingredient.getAsJsonArray().asList():List.of(ingredient);
        for(var object:objects){
            var i=object.getAsJsonObject();assertEquals("neoforge:components",i.get("type").getAsString());
            assertEquals("gt6modern:form_"+variant,i.get("items").getAsString());
            actual.add(i.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        }
        assertEquals(materials.stream().map(m->"gt6modern:"+m).collect(java.util.stream.Collectors.toSet()),actual);
    }
    private static ItemStack form(String m,String variant){return MaterialFormStacks.create(MaterialId.gt6Modern(m),variant,1);}
    private static ItemStack registered(String id){
        var key=ResourceLocation.parse(id);var item=BuiltInRegistries.ITEM.get(key);
        assertNotSame(Items.AIR,item);assertEquals(key,BuiltInRegistries.ITEM.getKey(item));return new ItemStack(item);
    }
    private static ItemStack tool(String kind){
        var stack=registered("gt6modern:standalone_tool_"+kind);
        ToolItemStateAdapter.write(stack,new ToolItemState(1,MaterialId.gt6Modern("steel"),MaterialId.gt6Modern("steel"),100000,5000,0,0,0,"default"));
        return stack;
    }
}
