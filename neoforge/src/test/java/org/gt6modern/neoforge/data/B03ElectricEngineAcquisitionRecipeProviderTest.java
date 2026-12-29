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
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class B03ElectricEngineAcquisitionRecipeProviderTest {
    private static final String[] MATERIALS={"steel_galvanized","aluminium","stainless_steel","chromium","titanium"};
    private static final String[] MAGNETIC={"iron_magnetic","steel_magnetic","steel_magnetic","neodymium_magnetic","neodymium_magnetic"};
    private static final String[] ORDINARY={"iron","steel","steel","neodymium","neodymium"};
    private static final int[] WIRES={28350,28351,28403,28407,28415};
    private static final int[] WRONG_WIDTH={28351,28350,28402,28406,28414};
    private static final int[] WRONG_MATERIAL={28300,28301,28353,28357,28365};
    private static final int[] WIRE_SLOTS={3,5};
    private static final RegistryAccess REG=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test void sourceMetadataAndFiveOutputsStable(@TempDir Path root)throws Exception{
        var provider=new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b03");
        try(var paths=Files.list(folder)){assertEquals(178,paths.count());}
        try(var paths=Files.list(folder)){assertEquals(5,paths.filter(p->p.getFileName().toString().startsWith("electric_engine_")).count());}
        var before=new TreeMap<Path,String>();
        try(var files=Files.walk(root)){for(var file:files.filter(Files::isRegularFile).toList())before.put(file,Files.readString(file));}
        for(int i=0;i<MATERIALS.length;i++){
            int id=10011+i;var p=folder.resolve("electric_engine_"+id+".json");
            var j=JsonParser.parseString(before.get(p)).getAsJsonObject();
            assertEquals(List.of("PhP","CIC","PwP"),j.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
            assertFalse(j.get("mirrored").getAsBoolean());
            assertEquals(Integer.toString(833+i),j.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("MultiTileEntityEngineElectric",j.getAsJsonObject("source").get("legacySymbol").getAsString());
            assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",j.getAsJsonObject("source").get("legacyPath").getAsString());
            assertEquals("source/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L"+(833+i)+"#MultiTileEntityEngineElectric@3703e40308c8c030763fd6297dea8b210d2a77b1",
                j.getAsJsonObject("source").get("sourceEntryKey").getAsString());
            assertEquals("gt6modern:machine/energy_converter/"+id,j.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,j.getAsJsonObject("result").get("count").getAsInt());
            var key=j.getAsJsonObject("key");assertEquals(Set.of("P","I","C","h","w"),key.keySet());
            assertEquals("craftingToolHardHammer",key.getAsJsonObject("h").get("tool").getAsString());
            assertEquals("craftingToolWrench",key.getAsJsonObject("w").get("tool").getAsString());
            var forms=Map.of("P","plate_triple","I","stick_long");
            for(var e:forms.entrySet()){
                var ingredient=key.getAsJsonObject(e.getKey()).getAsJsonObject("ingredient");
                assertEquals("gt6modern:form_"+e.getValue(),ingredient.get("items").getAsString());
                assertEquals("gt6modern:"+(e.getKey().equals("I")?MAGNETIC[i]:MATERIALS[i]),
                    ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
            }
            var wire=key.getAsJsonObject("C").get("ingredient");
            if(i<2)assertEquals(List.of("gt6modern:transport/electric_wire/"+WIRES[i],"gt6modern:transport/electric_wire/"+(28400+i)),
                wire.getAsJsonArray().asList().stream().map(e->e.getAsJsonObject().get("item").getAsString()).toList());
            else assertEquals("gt6modern:transport/electric_wire/"+WIRES[i],wire.getAsJsonObject().get("item").getAsString());
        }
        provider.run(CachedOutput.NO_CACHE).join();
        for(var e:before.entrySet())assertEquals(e.getValue(),Files.readString(e.getKey()));
        try(var files=Files.walk(root)){assertEquals(before.keySet(),new TreeSet<>(files.filter(Files::isRegularFile).toList()));}
    }

    @Test void actualRegisteredCodecAllElevenLegalAnd87WrongPhysicalGrids(@TempDir Path root)throws Exception{
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        int legalCount=0,negativeCount=0;
        for(int i=0;i<MATERIALS.length;i++){
            int id=10011+i;
            var j=JsonParser.parseString(Files.readString(root.resolve("data/gt6modern/recipe/b03/electric_engine_"+id+".json")));
            var recipe=new SourceCraftingRecipe.Serializer().codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),j).getOrThrow();
            for(int combination=0;combination<(i<2?4:1);combination++){
                var plate=form(MATERIALS[i],"plate_triple");
                var hammer=physicalTool("hardhammer");var wrench=physicalTool("wrench");
                var hammerState=ToolItemStateAdapter.read(hammer).orElseThrow();
                var wrenchState=ToolItemStateAdapter.read(wrench).orElseThrow();
                var wire=transport("electric_wire",WIRES[i]);
                var grid=new ArrayList<>(List.of(plate,hammer,plate,wire,form(MAGNETIC[i],"stick_long"),wire,plate,wrench,plate));
                if(i<2)for(int n=0;n<WIRE_SLOTS.length;n++)if((combination&(1<<n))!=0)
                    grid.set(WIRE_SLOTS[n],transport("electric_wire",28400+i));
                assertTrue(grid.stream().noneMatch(ItemStack::isEmpty),"registered grid "+id);
                var snapshots=grid.stream().map(ItemStack::copy).toList();
                var input=CraftingInput.of(3,3,grid);
                assertTrue(recipe.matches(input,null),id+" combination "+combination);
                var result=recipe.assemble(input,REG);
                assertEquals("gt6modern:machine/energy_converter/"+id,BuiltInRegistries.ITEM.getKey(result.getItem()).toString());
                assertEquals(1,result.getCount());
                var remainder=recipe.getRemainingItems(input);
                assertEquals(hammerState.use(400,true).orElseThrow(),ToolItemStateAdapter.read(remainder.get(1)).orElseThrow());
                assertEquals(wrenchState.use(800,true).orElseThrow(),ToolItemStateAdapter.read(remainder.get(7)).orElseThrow());
                assertEquals(hammer.getItem(),remainder.get(1).getItem());
                assertEquals(wrench.getItem(),remainder.get(7).getItem());
                assertEquals(1,remainder.get(1).getCount());assertEquals(1,remainder.get(7).getCount());
                for(int k=0;k<9;k++){
                    assertTrue(ItemStack.matches(snapshots.get(k),grid.get(k)));
                    if(k!=1&&k!=7)assertTrue(remainder.get(k).isEmpty());
                }
                legalCount++;
                var wrong=Map.of(0,form("bronze","plate_triple"),1,physicalTool("screwdriver"),
                    3,transport("electric_wire",WRONG_WIDTH[i]),4,form(ORDINARY[i],"stick_long"),7,physicalTool("screwdriver"));
                for(var e:wrong.entrySet()){reject(recipe,grid,e.getKey(),e.getValue());negativeCount++;}
                reject(recipe,grid,0,form(MATERIALS[i],"plate_double"));negativeCount++;
                reject(recipe,grid,3,transport("electric_wire",WRONG_MATERIAL[i]));negativeCount++;
                int left=(i<2&&(combination&1)!=0)?28400+i:WIRES[i];
                int insulated=switch(left){
                    case 28350->28366;case 28400->28416;case 28351->28367;case 28401->28417;
                    case 28403->28419;case 28407->28423;case 28415->0;
                    default->throw new AssertionError(left);
                };
                if(insulated!=0){reject(recipe,grid,3,transport("electric_cable",insulated));negativeCount++;}
            }
        }
        assertEquals(11,legalCount);assertEquals(87,negativeCount);
    }
    private static void reject(SourceCraftingRecipe recipe,List<ItemStack> grid,int slot,ItemStack replacement){
        var altered=new ArrayList<>(grid);altered.set(slot,replacement);var input=CraftingInput.of(3,3,altered);
        assertFalse(recipe.matches(input,null));assertTrue(recipe.assemble(input,REG).isEmpty());
        assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
    }
    private static ItemStack physicalTool(String kind){
        var tool=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_"+kind)));
        ToolItemStateAdapter.write(tool,new ToolItemState(1,MaterialId.gt6Modern("steel"),MaterialId.gt6Modern("steel"),100000,5000,0,0,0,kind));
        return tool;
    }
    private static ItemStack form(String mat,String type){return MaterialFormStacks.create(MaterialId.gt6Modern(mat),type,1);}
    private static ItemStack transport(String family,int id){
        var key=ResourceLocation.parse("gt6modern:transport/"+family+"/"+id);
        var item=BuiltInRegistries.ITEM.get(key);assertEquals(key,BuiltInRegistries.ITEM.getKey(item));assertNotEquals(Items.AIR,item);
        return new ItemStack(item);
    }
}
