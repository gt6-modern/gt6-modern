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

class B03ThermoelectricCoolerAcquisitionRecipeProviderTest {
    private static final String[] MATERIALS={"steel_galvanized","aluminium","stainless_steel","chromium","titanium"};
    private static final String[] PLATES={"plate","plate_double","plate_triple","plate_quadruple","plate_quintuple"};
    private static final int[] CABLES={28066,28366,28716,29016,29266};
    private static final int[] WRONG_WIDTH={28067,28367,28717,29017,29267};
    private static final int[] WRONG_MATERIAL={28366,28066,28066,28066,28066};
    private static final int[] BARE={28050,28350,28700,29000,29250};
    private static final List<String> COPPER=List.of("copper","annealed_copper");
    private static final RegistryAccess REG=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test void exactFiveSourceMetadataAndAllExistingGeneratedBytesStable(@TempDir Path root)throws Exception {
        var provider=new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b03");
        try(var paths=Files.list(folder)){assertEquals(178,paths.count());}
        try(var paths=Files.list(folder)){assertEquals(5,paths.filter(p->p.getFileName().toString().startsWith("thermoelectric_cooler_")).count());}
        var before=new TreeMap<Path,String>();
        try(var files=Files.walk(root)){for(var file:files.filter(Files::isRegularFile).toList())before.put(file,Files.readString(file));}
        for(int i=0;i<MATERIALS.length;i++) {
            int id=10161+i;var file=folder.resolve("thermoelectric_cooler_"+id+".json");
            var j=JsonParser.parseString(before.get(file)).getAsJsonObject();
            assertEquals(List.of("WPw","CMC","xPW"),j.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
            assertFalse(j.get("mirrored").getAsBoolean());
            var source=j.getAsJsonObject("source");
            assertEquals(Integer.toString(985+i),source.get("legacyLines").getAsString());
            assertEquals("MultiTileEntityCoolerElectric",source.get("legacySymbol").getAsString());
            assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",source.get("legacyPath").getAsString());
            assertEquals("source/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L"+(985+i)
                +"#MultiTileEntityCoolerElectric@3703e40308c8c030763fd6297dea8b210d2a77b1",source.get("sourceEntryKey").getAsString());
            assertEquals("gt6modern:machine/energy_converter/"+id,j.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,j.getAsJsonObject("result").get("count").getAsInt());
            var key=j.getAsJsonObject("key");assertEquals(Set.of("W","P","w","C","M","x"),key.keySet());
            assertEquals("craftingToolWrench",key.getAsJsonObject("w").get("tool").getAsString());
            assertEquals("craftingToolWireCutter",key.getAsJsonObject("x").get("tool").getAsString());
            assertForm(key.getAsJsonObject("P").getAsJsonObject("ingredient"),"silicon",PLATES[i]);
            assertForm(key.getAsJsonObject("M").getAsJsonObject("ingredient"),MATERIALS[i],"casing_machine");
            var copper=key.getAsJsonObject("C").getAsJsonArray("ingredient");
            assertEquals(2,copper.size());
            for(int c=0;c<COPPER.size();c++)assertForm(copper.get(c).getAsJsonObject(),COPPER.get(c),PLATES[i]);
            var conductor=key.getAsJsonObject("W").get("ingredient");
            if(i==1)assertEquals(List.of("gt6modern:transport/electric_cable/28366","gt6modern:transport/electric_cable/28416"),
                conductor.getAsJsonArray().asList().stream().map(e->e.getAsJsonObject().get("item").getAsString()).toList());
            else assertEquals("gt6modern:transport/electric_cable/"+CABLES[i],conductor.getAsJsonObject().get("item").getAsString());
        }
        provider.run(CachedOutput.NO_CACHE).join();
        for(var e:before.entrySet())assertEquals(e.getValue(),Files.readString(e.getKey()));
        try(var files=Files.walk(root)){assertEquals(before.keySet(),new TreeSet<>(files.filter(Files::isRegularFile).toList()));}
    }

    @Test void exactRegisteredCodecThirtyTwoLegalAndFiftyEightWrongPhysicalGrids(@TempDir Path root)throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        int lawful=0,negative=0;
        for(int i=0;i<MATERIALS.length;i++) {
            int id=10161+i;
            var j=JsonParser.parseString(Files.readString(root.resolve("data/gt6modern/recipe/b03/thermoelectric_cooler_"+id+".json")));
            var recipe=new SourceCraftingRecipe.Serializer().codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),j).getOrThrow();
            int[] cables=i==1?new int[]{28366,28416}:new int[]{CABLES[i]};
            for(int left:cables)for(int right:cables)for(String copperLeft:COPPER)for(String copperRight:COPPER) {
                var grid=grid(i,left,right,copperLeft,copperRight);
                var snapshots=grid.stream().map(ItemStack::copy).toList();
                var input=CraftingInput.of(3,3,grid);
                assertTrue(recipe.matches(input,null),"legal exact Cooler "+id);
                var result=recipe.assemble(input,REG);
                assertEquals("gt6modern:machine/energy_converter/"+id,BuiltInRegistries.ITEM.getKey(result.getItem()).toString());
                assertEquals(1,result.getCount());
                var remainder=recipe.getRemainingItems(input);
                for(var tool:Map.of(2,800,6,400).entrySet()){
                    int slot=tool.getKey();var original=grid.get(slot);
                    assertEquals(ToolItemStateAdapter.read(original).orElseThrow().use(tool.getValue(),true).orElseThrow(),
                        ToolItemStateAdapter.read(remainder.get(slot)).orElseThrow());
                    assertEquals(original.getItem(),remainder.get(slot).getItem());assertEquals(1,remainder.get(slot).getCount());
                }
                for(int slot=0;slot<9;slot++){
                    assertTrue(ItemStack.matches(snapshots.get(slot),grid.get(slot)));
                    if(slot!=2&&slot!=6)assertTrue(remainder.get(slot).isEmpty());
                }
                lawful++;
            }
            var canonical=grid(i,CABLES[i],CABLES[i],"copper","copper");
            String wrongPlate=PLATES[i==0?1:i-1];
            // Exact 11 distinct canonical substitutions per tier, matching the real diagnostic.
            reject(recipe,canonical,0,transport("electric_cable",WRONG_WIDTH[i]));
            reject(recipe,canonical,0,transport("electric_cable",WRONG_MATERIAL[i]));
            reject(recipe,canonical,0,transport("electric_wire",BARE[i]));
            reject(recipe,canonical,1,form("silicon",wrongPlate));
            reject(recipe,canonical,1,form("copper",PLATES[i]));
            reject(recipe,canonical,3,form("copper",wrongPlate));
            reject(recipe,canonical,3,form("bronze",PLATES[i]));
            reject(recipe,canonical,4,form("bronze","casing_machine"));
            reject(recipe,canonical,4,form(MATERIALS[i],"casing_machine_double"));
            reject(recipe,canonical,2,tool("screwdriver"));
            reject(recipe,canonical,6,tool("screwdriver"));
            negative+=11;
            if(i==1){
                var annealed=grid(i,28416,28416,"copper","copper");
                reject(recipe,annealed,0,transport("electric_cable",28417));
                reject(recipe,annealed,0,transport("electric_cable",28066));
                reject(recipe,annealed,0,transport("electric_wire",28400));
                negative+=3;
            }
        }
        assertEquals(32,lawful);assertEquals(58,negative);
    }

    private static List<ItemStack> grid(int tier,int left,int right,String copperLeft,String copperRight) {
        var silicon=form("silicon",PLATES[tier]);
        var grid=List.of(transport("electric_cable",left),silicon,tool("wrench"),form(copperLeft,PLATES[tier]),
            form(MATERIALS[tier],"casing_machine"),form(copperRight,PLATES[tier]),tool("wirecutter"),silicon,transport("electric_cable",right));
        assertTrue(grid.stream().noneMatch(ItemStack::isEmpty),"actual registered full Cooler grid");
        return grid;
    }
    private static void reject(SourceCraftingRecipe recipe,List<ItemStack> lawful,int slot,ItemStack replacement) {
        assertFalse(replacement.isEmpty());
        var altered=new ArrayList<>(lawful);altered.set(slot,replacement);
        var snapshots=altered.stream().map(ItemStack::copy).toList();var input=CraftingInput.of(3,3,altered);
        assertFalse(recipe.matches(input,null));assertTrue(recipe.assemble(input,REG).isEmpty());
        assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
        for(int i=0;i<9;i++)assertTrue(ItemStack.matches(snapshots.get(i),altered.get(i)));
    }
    private static void assertForm(JsonObject ingredient,String material,String form) {
        assertEquals("gt6modern:form_"+form,ingredient.get("items").getAsString());
        assertEquals("gt6modern:"+material,ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
    }
    private static ItemStack tool(String kind) {
        var key=ResourceLocation.parse("gt6modern:standalone_tool_"+kind);var item=BuiltInRegistries.ITEM.get(key);
        assertNotEquals(Items.AIR,item);assertEquals(key,BuiltInRegistries.ITEM.getKey(item));
        var stack=new ItemStack(item);
        ToolItemStateAdapter.write(stack,new ToolItemState(1,MaterialId.gt6Modern("steel"),MaterialId.gt6Modern("steel"),100000,5000,0,0,0,kind));
        return stack;
    }
    private static ItemStack form(String mat,String type){return MaterialFormStacks.create(MaterialId.gt6Modern(mat),type,1);}
    private static ItemStack transport(String family,int id){
        var key=ResourceLocation.parse("gt6modern:transport/"+family+"/"+id);var item=BuiltInRegistries.ITEM.get(key);
        assertEquals(key,BuiltInRegistries.ITEM.getKey(item));assertNotEquals(Items.AIR,item);
        return new ItemStack(item);
    }
}
