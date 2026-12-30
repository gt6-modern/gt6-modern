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

class B02SmelterAcquisitionRecipeProviderTest {
    private static final List<String> TIERS=List.of("steel","invar","titanium","tungsten_carbide");
    private static final List<Integer> INNERS=List.of(1024,1019,1019,1043);
    private static final List<Integer> PIPES=List.of(26142,26402,26182,26242);
    private static final RegistryAccess REG=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final Map<Integer,Integer> COSTS=Map.of(0,800,2,400);
    private record Wrong(int slot,ItemStack replacement){}

    @Test void exactFourSourceRowsAndUnchangedProviderBytes(@TempDir Path root)throws Exception{
        var provider=new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        List<Path> files;try(var paths=Files.walk(root)){files=paths.filter(Files::isRegularFile).sorted().toList();}
        var committed=Path.of(System.getProperty("gt6modern.repoRoot")).resolve("neoforge/src/generated/resources");
        var before=new ArrayList<byte[]>();
        for(var file:files){
            var bytes=Files.readAllBytes(file);before.add(bytes);
            assertArrayEquals(Files.readAllBytes(committed.resolve(root.relativize(file))),bytes,file.toString());
        }
        var folder=root.resolve("data/gt6modern/recipe/b02");
        for(int i=0;i<4;i++){
            var json=read(folder,i);var source=json.getAsJsonObject("source");var keys=json.getAsJsonObject("key");
            assertEquals(List.of("wUh","PMP","BCB"),json.getAsJsonArray("pattern").asList().stream().map(e->e.getAsString()).toList());
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals("gt6modern:machine/basic_processing/"+(20241+i),json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());
            assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",source.get("legacyPath").getAsString());
            assertEquals(Integer.toString(1431+i),source.get("legacyLines").getAsString());
            assertEquals("MultiTileEntityBasicMachine",source.get("legacySymbol").getAsString());
            assertEquals("source/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L"+(1431+i)
                +"#MultiTileEntityBasicMachine@3703e40308c8c030763fd6297dea8b210d2a77b1",source.get("sourceEntryKey").getAsString());
            assertEquals(Set.of("w","U","h","P","M","B","C"),keys.keySet());
            assertEquals("craftingToolWrench",keys.getAsJsonObject("w").get("tool").getAsString());
            assertEquals("craftingToolHardHammer",keys.getAsJsonObject("h").get("tool").getAsString());
            assertItem(keys,"U","gt6modern:machine/tool_machine/"+INNERS.get(i));
            assertItem(keys,"P","gt6modern:transport/fluid_pipe/"+PIPES.get(i));
            assertItem(keys,"B","minecraft:bricks");
            assertMaterials(keys,"M",i==0?Set.of("steel","knightmetal","meteoric_steel"):Set.of(TIERS.get(i)),"casing_machine");
            assertMaterials(keys,"C",Set.of("copper","annealed_copper"),"plate_double");
        }
        try(var paths=Files.list(folder)){assertEquals(4,paths.filter(p->p.getFileName().toString().contains("_smelter_")).count());}
        provider.run(CachedOutput.NO_CACHE).join();
        try(var paths=Files.walk(root)){assertEquals(files,paths.filter(Files::isRegularFile).sorted().toList());}
        for(int i=0;i<files.size();i++)assertArrayEquals(before.get(i),Files.readAllBytes(files.get(i)),files.get(i).toString());
    }

    @Test void exactCodecTwelveLegalAndFiftyTwoWrongPhysicalGrids(@TempDir Path root)throws Exception{
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b02");
        int legal=0,negative=0;
        for(int i=0;i<4;i++){
            var recipe=new SourceCraftingRecipe.Serializer().codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),read(folder,i)).getOrThrow();
            var material=TIERS.get(i);var casings=i==0?List.of("steel","knightmetal","meteoric_steel"):List.of(material);
            for(var casing:casings)for(var copper:List.of("copper","annealed_copper")){
                var grid=grid(i,casing,copper);var snapshots=grid.stream().map(ItemStack::copy).toList();
                var input=CraftingInput.of(3,3,grid);assertEquals(3,input.width());assertEquals(3,input.height());
                assertTrue(recipe.matches(input,null));assertTrue(ItemStack.matches(registered("gt6modern:machine/basic_processing/"+(20241+i)),recipe.assemble(input,REG)));
                var remain=recipe.getRemainingItems(input);assertEquals(9,remain.size());
                for(int slot=0;slot<9;slot++){
                    assertTrue(ItemStack.matches(snapshots.get(slot),grid.get(slot)));
                    if(COSTS.containsKey(slot)){
                        assertTrue(remain.get(slot).is(grid.get(slot).getItem()));assertEquals(1,remain.get(slot).getCount());
                        assertEquals(ToolItemStateAdapter.read(grid.get(slot)).orElseThrow().use(COSTS.get(slot),true).orElseThrow(),
                            ToolItemStateAdapter.read(remain.get(slot)).orElseThrow());
                    }else assertTrue(remain.get(slot).isEmpty());
                }
                legal++;
            }
            var canonical=grid(i,material,"copper");
            var negatives=List.of(new Wrong(1,registered("gt6modern:machine/tool_machine/1039")),
                new Wrong(3,pipe(26122)),new Wrong(5,ItemStack.EMPTY),
                new Wrong(4,form("bronze","casing_machine")),new Wrong(4,form(material,"casing_machine_double")),
                new Wrong(7,form("copper","plate")),new Wrong(7,form("bronze","plate_double")),
                new Wrong(0,tool("screwdriver")),new Wrong(2,tool("screwdriver")),new Wrong(0,ItemStack.EMPTY),
                new Wrong(6,new ItemStack(Items.STONE)),new Wrong(8,ItemStack.EMPTY));
            for(var wrong:negatives){
                var altered=new ArrayList<>(canonical);altered.set(wrong.slot(),wrong.replacement());
                var snapshot=altered.stream().map(ItemStack::copy).toList();var invalid=CraftingInput.of(3,3,altered);
                assertFalse(recipe.matches(invalid,null));assertTrue(recipe.assemble(invalid,REG).isEmpty());
                assertTrue(recipe.getRemainingItems(invalid).stream().allMatch(ItemStack::isEmpty));
                for(int slot=0;slot<9;slot++)assertTrue(ItemStack.matches(snapshot.get(slot),altered.get(slot)));
                negative++;
            }
            var swapped=new ArrayList<>(canonical);
            java.util.Collections.swap(swapped,0,2);
            var snapshot=swapped.stream().map(ItemStack::copy).toList();
            var invalid=CraftingInput.of(3,3,swapped);
            assertFalse(recipe.matches(invalid,null));assertTrue(recipe.assemble(invalid,REG).isEmpty());
            assertTrue(recipe.getRemainingItems(invalid).stream().allMatch(ItemStack::isEmpty));
            for(int slot=0;slot<9;slot++)assertTrue(ItemStack.matches(snapshot.get(slot),swapped.get(slot)));
            negative++;
        }
        assertEquals(12,legal);assertEquals(52,negative);
    }
    private static List<ItemStack> grid(int i,String casing,String copper){
        return List.of(tool("wrench"),registered("gt6modern:machine/tool_machine/"+INNERS.get(i)),tool("hardhammer"),
            pipe(PIPES.get(i)),form(casing,"casing_machine"),pipe(PIPES.get(i)),new ItemStack(Items.BRICKS),
            form(copper,"plate_double"),new ItemStack(Items.BRICKS));
    }
    private static JsonObject read(Path p,int i)throws Exception{
        return JsonParser.parseString(Files.readString(p.resolve(TIERS.get(i)+"_smelter_"+(20241+i)+".json"))).getAsJsonObject();
    }
    private static void assertItem(JsonObject keys,String glyph,String id){
        assertEquals(id,keys.getAsJsonObject(glyph).getAsJsonObject("ingredient").get("item").getAsString());
    }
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
    private static ItemStack pipe(int id){return registered("gt6modern:transport/fluid_pipe/"+id);}
    private static ItemStack form(String m,String variant){return MaterialFormStacks.create(MaterialId.gt6Modern(m),variant,1);}
    private static ItemStack registered(String id){
        var key=ResourceLocation.parse(id);var item=BuiltInRegistries.ITEM.get(key);
        assertNotSame(Items.AIR,item);assertEquals(key,BuiltInRegistries.ITEM.getKey(item));return new ItemStack(item);
    }
    private static ItemStack tool(String kind){
        var stack=registered("gt6modern:standalone_tool_"+kind);
        ToolItemStateAdapter.write(stack,new ToolItemState(1,MaterialId.gt6Modern("steel"),MaterialId.gt6Modern("steel"),100000,5000,0,0,0,kind));
        return stack;
    }
}
