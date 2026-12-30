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

class B02InnerCrucibleAcquisitionRecipeProviderTest {
    private static final List<String> QUARTZ=List.of("blaze_quartz","certus_quartz","charged_certus_quartz","elven_quartz","fluix",
        "lavender_quartz","mana_quartz","milky_quartz","quartz_black","quartzite","red_quartz","smokey_quartz","sunny_quartz","void_quartz","nether_quartz");
    private static final RegistryAccess REG=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final String[] FILES={"quartz_inner_crucible_1018","iridium_inner_crucible_1039"};
    private static final int[] IDS={1018,1039};
    private static final int[] LINES={262,284};

    @Test void exactProviderRowsAndPhysicalDescriptors(@TempDir Path root)throws Exception{
        var provider=new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        var committed=Path.of(System.getProperty("gt6modern.repoRoot")).resolve("neoforge/src/generated/resources");
        List<Path> files;try(var paths=Files.walk(root)){files=paths.filter(Files::isRegularFile).sorted().toList();}
        for(var f:files)assertArrayEquals(Files.readAllBytes(committed.resolve(root.relativize(f))),Files.readAllBytes(f));
        var folder=root.resolve("data/gt6modern/recipe/b02");
        for(int i=0;i<2;i++){
            var json=read(folder,i);var source=json.getAsJsonObject("source");var keys=json.getAsJsonObject("key");
            assertEquals(i==0?List.of("BhB","ByB","BBB"):List.of("PhP","PwP","PPP"),json.getAsJsonArray("pattern").asList().stream().map(e->e.getAsString()).toList());
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals("gt6modern:machine/tool_machine/"+IDS[i],json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());
            assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",source.get("legacyPath").getAsString());
            assertEquals(Integer.toString(LINES[i]),source.get("legacyLines").getAsString());
            assertEquals("MultiTileEntitySmeltery",source.get("legacySymbol").getAsString());
            assertEquals("source/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L"+LINES[i]
                +"#MultiTileEntitySmeltery@3703e40308c8c030763fd6297dea8b210d2a77b1",source.get("sourceEntryKey").getAsString());
            assertEquals(i==0?Set.of("B","h","y"):Set.of("P","h","w"),keys.keySet());
            assertEquals("craftingToolHardHammer",keys.getAsJsonObject("h").get("tool").getAsString());
            assertEquals(i==0?"craftingToolChisel":"craftingToolWrench",keys.getAsJsonObject(i==0?"y":"w").get("tool").getAsString());
            if(i==0){
                var typed=new java.util.HashSet<String>();int nativeQuartz=0;
                for(var choice:keys.getAsJsonObject("B").getAsJsonArray("ingredient")){
                    var item=choice.getAsJsonObject();
                    if(item.has("item")){assertEquals("minecraft:quartz",item.get("item").getAsString());nativeQuartz++;}
                    else {assertEquals("neoforge:components",item.get("type").getAsString());assertEquals("gt6modern:form_gem",item.get("items").getAsString());
                        assertTrue(typed.add(item.getAsJsonObject("components").get("gt6modern:material_id").getAsString()));}
                }
                assertEquals(1,nativeQuartz);assertEquals(QUARTZ.stream().filter(m->!m.equals("nether_quartz")).map(m->"gt6modern:"+m).collect(java.util.stream.Collectors.toSet()),typed);
            }else assertMaterials(keys,"P",Set.of("iridium"),"plate");
        }
        provider.run(CachedOutput.NO_CACHE).join();
        try(var paths=Files.walk(root)){assertEquals(files,paths.filter(Files::isRegularFile).sorted().toList());}
        for(var f:files)assertArrayEquals(Files.readAllBytes(committed.resolve(root.relativize(f))),Files.readAllBytes(f));
    }
    @Test void codecAllEighteenLawfulAndSixteenWrongPhysicalGrids(@TempDir Path root)throws Exception{
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b02");
        var quartz=new SourceCraftingRecipe.Serializer().codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),read(folder,0)).getOrThrow();
        var iridium=new SourceCraftingRecipe.Serializer().codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),read(folder,1)).getOrThrow();
        var legal=new ArrayList<List<ItemStack>>();
        for(String m:QUARTZ)legal.add(grid(java.util.Collections.nCopies(7,gem(m)),true));
        legal.add(grid(List.of(gem("nether_quartz"),gem("certus_quartz"),gem("fluix"),gem("milky_quartz"),gem("quartzite"),gem("red_quartz"),gem("void_quartz")),true));
        legal.add(grid(List.of(gem("smokey_quartz"),gem("nether_quartz"),gem("mana_quartz"),gem("quartz_black"),gem("blaze_quartz"),gem("charged_certus_quartz"),gem("elven_quartz")),true));
        for(var g:legal)assertLegal(quartz,g,1018,400);
        assertLegal(iridium,grid(java.util.Collections.nCopies(7,form("iridium","plate")),false),1039,800);
        assertEquals(17,legal.size());
        var q=grid(java.util.Collections.nCopies(7,gem("milky_quartz")),true);var ir=grid(java.util.Collections.nCopies(7,form("iridium","plate")),false);
        for(var g:List.of(replace(q,0,new ItemStack(Items.DIAMOND)),replace(q,2,form("quartzite","dust")),replace(q,3,new ItemStack(Items.QUARTZ_BLOCK)),replace(q,8,ItemStack.EMPTY),
            replace(q,1,tool("screwdriver")),replace(q,4,tool("wrench")),replace(q,4,ItemStack.EMPTY),swap(q)))assertWrong(quartz,g);
        for(var g:List.of(replace(ir,0,form("platinum","plate")),replace(ir,2,form("iridium","ingot")),replace(ir,3,form("iridium","dust")),replace(ir,8,ItemStack.EMPTY),
            replace(ir,1,tool("screwdriver")),replace(ir,4,tool("chisel")),replace(ir,4,ItemStack.EMPTY),swap(ir)))assertWrong(iridium,g);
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
    private static ItemStack gem(String m){return m.equals("nether_quartz")?new ItemStack(Items.QUARTZ):form(m,"gem");}
    private static JsonObject read(Path p,int i)throws Exception{return JsonParser.parseString(Files.readString(p.resolve(FILES[i]+".json"))).getAsJsonObject();}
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
