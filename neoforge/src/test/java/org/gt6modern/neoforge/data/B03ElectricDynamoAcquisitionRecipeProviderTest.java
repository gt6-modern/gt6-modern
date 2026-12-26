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

class B03ElectricDynamoAcquisitionRecipeProviderTest {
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
        try(var paths=Files.list(folder)){assertEquals(159,paths.count());}
        try(var paths=Files.list(folder)){assertEquals(5,paths.filter(p->p.getFileName().toString().startsWith("electric_dynamo_")).count());}
        var before=new TreeMap<Path,String>();
        for(int i=0;i<MATERIALS.length;i++){
            int id=10111+i;var p=folder.resolve("electric_dynamo_"+id+".json");before.put(p,Files.readString(p));
            var j=JsonParser.parseString(before.get(p)).getAsJsonObject();
            assertEquals(List.of("TGT","CMC","TId"),j.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
            assertFalse(j.get("mirrored").getAsBoolean());
            assertEquals(Integer.toString(946+i),j.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("MultiTileEntityDynamoElectric",j.getAsJsonObject("source").get("legacySymbol").getAsString());
            assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",j.getAsJsonObject("source").get("legacyPath").getAsString());
            assertEquals("source/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L"+(946+i)+"#MultiTileEntityDynamoElectric@3703e40308c8c030763fd6297dea8b210d2a77b1",
                j.getAsJsonObject("source").get("sourceEntryKey").getAsString());
            assertEquals("gt6modern:machine/energy_converter/"+id,j.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,j.getAsJsonObject("result").get("count").getAsInt());
            var key=j.getAsJsonObject("key");assertEquals(Set.of("T","I","C","M","G","d"),key.keySet());
            assertEquals("craftingToolScrewdriver",key.getAsJsonObject("d").get("tool").getAsString());
            var forms=Map.of("T","screw","I","stick_long","M","casing_machine_double","G","gear_gt");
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
    }

    @Test void actualRegisteredCodecAllElevenLegalAnd87WrongPhysicalGrids(@TempDir Path root)throws Exception{
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        int legalCount=0,negativeCount=0;
        for(int i=0;i<MATERIALS.length;i++){
            int id=10111+i;
            var j=JsonParser.parseString(Files.readString(root.resolve("data/gt6modern/recipe/b03/electric_dynamo_"+id+".json")));
            var recipe=new SourceCraftingRecipe.Serializer().codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),j).getOrThrow();
            for(int combination=0;combination<(i<2?4:1);combination++){
                var screw=form(MATERIALS[i],"screw");var casing=form(MATERIALS[i],"casing_machine_double");
                var tool=physicalTool("screwdriver");var state=ToolItemStateAdapter.read(tool).orElseThrow();
                var wire=transport("electric_wire",WIRES[i]);
                var grid=new ArrayList<>(List.of(screw,form(MATERIALS[i],"gear_gt"),screw,wire,casing,wire,screw,form(MAGNETIC[i],"stick_long"),tool));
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
                assertEquals(state.use(400,true).orElseThrow(),ToolItemStateAdapter.read(remainder.get(8)).orElseThrow());
                assertEquals(tool.getItem(),remainder.get(8).getItem());
                for(int k=0;k<9;k++){assertTrue(ItemStack.matches(snapshots.get(k),grid.get(k)));if(k!=8)assertTrue(remainder.get(k).isEmpty());}
                legalCount++;
                var wrong=Map.of(0,form("bronze","screw"),1,form("bronze","gear_gt"),
                    3,transport("electric_wire",WRONG_WIDTH[i]),4,form("bronze","casing_machine_double"),
                    7,form(ORDINARY[i],"stick_long"),8,physicalTool("wrench"));
                for(var e:wrong.entrySet()){reject(recipe,grid,e.getKey(),e.getValue());negativeCount++;}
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
