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

class B03ElectromagnetAcquisitionRecipeProviderTest {
    private static final String[] MATERIALS={"steel_galvanized","aluminium","stainless_steel","chromium","titanium"};
    private static final int[] WIRES={28350,28351,28403,28407,28415};
    private static final int[] WRONG_WIDTH={28351,28350,28401,28403,28407};
    private static final int[] WRONG_MATERIAL={28300,28301,28353,28357,28365};
    private static final int[] CABLES={28366,28367,28419,28423,0};
    private static final int[] WIRE_SLOTS={0,2,3,5,6,8};
    private static final RegistryAccess REG=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test void sourceMetadataAndFiveOutputsStable(@TempDir Path root)throws Exception {
        var provider=new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b03");
        try(var paths=Files.list(folder)){assertEquals(154,paths.count());}
        try(var paths=Files.list(folder)){assertEquals(5,paths.filter(p->p.getFileName().toString().startsWith("electromagnet_")).count());}
        var before=new TreeMap<Path,String>();
        for(int i=0;i<MATERIALS.length;i++){
            int id=10031+i;var p=folder.resolve("electromagnet_"+id+".json");before.put(p,Files.readString(p));
            var j=JsonParser.parseString(before.get(p)).getAsJsonObject();
            assertEquals(List.of("CxC","CMC","CwC"),j.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
            assertFalse(j.get("mirrored").getAsBoolean());
            assertEquals(Integer.toString(865+i),j.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("MultiTileEntityMagnetElectric",j.getAsJsonObject("source").get("legacySymbol").getAsString());
            assertEquals("gt6modern:machine/energy_converter/"+id,j.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,j.getAsJsonObject("result").get("count").getAsInt());
            var key=j.getAsJsonObject("key");assertEquals(Set.of("C","M","w","x"),key.keySet());
            assertEquals("craftingToolWrench",key.getAsJsonObject("w").get("tool").getAsString());
            assertEquals("craftingToolWireCutter",key.getAsJsonObject("x").get("tool").getAsString());
            var casing=key.getAsJsonObject("M").getAsJsonObject("ingredient");
            assertEquals("gt6modern:form_casing_machine",casing.get("items").getAsString());
            assertEquals("gt6modern:"+MATERIALS[i],casing.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
            var wire=key.getAsJsonObject("C").get("ingredient");
            if(i<2)assertEquals(List.of("gt6modern:transport/electric_wire/"+WIRES[i],"gt6modern:transport/electric_wire/"+(28400+i)),
                wire.getAsJsonArray().asList().stream().map(e->e.getAsJsonObject().get("item").getAsString()).toList());
            else assertEquals("gt6modern:transport/electric_wire/"+WIRES[i],wire.getAsJsonObject().get("item").getAsString());
        }
        provider.run(CachedOutput.NO_CACHE).join();
        for(var e:before.entrySet())assertEquals(e.getValue(),Files.readString(e.getKey()));
    }

    @Test void actualRegisteredCodecAllIndependentCopperCombinationsAndThreeFixedTiers(@TempDir Path root)throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        int combinations=0;
        for(int i=0;i<MATERIALS.length;i++){
            int id=10031+i;
            var j=JsonParser.parseString(Files.readString(root.resolve("data/gt6modern/recipe/b03/electromagnet_"+id+".json")));
            var recipe=new SourceCraftingRecipe.Serializer().codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),j).getOrThrow();
            for(int combination=0;combination<(i<2?64:1);combination++){
                var casing=form(MATERIALS[i],"casing_machine");var cutter=physicalTool("wirecutter");var wrench=physicalTool("wrench");
                var cutterState=ToolItemStateAdapter.read(cutter).orElseThrow();var wrenchState=ToolItemStateAdapter.read(wrench).orElseThrow();
                var wire=transport("electric_wire",WIRES[i]);
                var grid=new ArrayList<>(List.of(wire,cutter,wire,wire,casing,wire,wire,wrench,wire));
                if(i<2)for(int n=0;n<WIRE_SLOTS.length;n++)if((combination&(1<<n))!=0)
                    grid.set(WIRE_SLOTS[n],transport("electric_wire",28400+i));
                assertTrue(grid.stream().noneMatch(ItemStack::isEmpty),"registered grid "+id);
                var snapshots=grid.stream().map(ItemStack::copy).toList();var input=CraftingInput.of(3,3,grid);
                assertTrue(recipe.matches(input,null),id+" combination "+combination);
                var result=recipe.assemble(input,REG);
                assertEquals("gt6modern:machine/energy_converter/"+id,BuiltInRegistries.ITEM.getKey(result.getItem()).toString());
                assertEquals(1,result.getCount());
                var remainder=recipe.getRemainingItems(input);
                assertEquals(cutterState.use(400,true).orElseThrow(),ToolItemStateAdapter.read(remainder.get(1)).orElseThrow());
                assertEquals(wrenchState.use(800,true).orElseThrow(),ToolItemStateAdapter.read(remainder.get(7)).orElseThrow());
                assertEquals(cutter.getItem(),remainder.get(1).getItem());assertEquals(wrench.getItem(),remainder.get(7).getItem());
                for(int k=0;k<9;k++){
                    assertTrue(ItemStack.matches(snapshots.get(k),grid.get(k)));
                    if(k!=1&&k!=7)assertTrue(remainder.get(k).isEmpty());
                }
                reject(recipe,grid,4,form("bronze","casing_machine"));
                reject(recipe,grid,4,form(MATERIALS[i],"casing_machine_double"));
                reject(recipe,grid,0,transport("electric_wire",WRONG_WIDTH[i]));
                reject(recipe,grid,0,transport("electric_wire",WRONG_MATERIAL[i]));
                if(CABLES[i]!=0)reject(recipe,grid,0,transport("electric_cable",CABLES[i]));
                reject(recipe,grid,1,physicalTool("screwdriver"));reject(recipe,grid,7,physicalTool("screwdriver"));
                var reversed=new ArrayList<>(grid);Collections.swap(reversed,1,7);
                reject(recipe,reversed,0,reversed.getFirst());
                combinations++;
            }
        }
        assertEquals(131,combinations);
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
