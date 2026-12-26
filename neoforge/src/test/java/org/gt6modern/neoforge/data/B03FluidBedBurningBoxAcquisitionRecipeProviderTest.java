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

class B03FluidBedBurningBoxAcquisitionRecipeProviderTest {
    private static final int[] IDS={9000,9001,9002,9011,9012,9003,9004,9005,9006,9010,9007,9008,9009};
    private static final String[] MATERIALS={"lead","bismuth","bronze","arsenic_copper","arsenic_bronze","invar","steel","chromium",
        "titanium","netherite","tungsten","tungstensteel","tantalum_hafnium_carbide"};
    private static final RegistryAccess REG=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test void fluidBedRowsKeepExactPinnedGeometryAndStableGeneration(@TempDir Path root)throws Exception{
        var provider=new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b03");var bytes=new TreeMap<Path,String>();
        try(var paths=Files.list(folder)){assertEquals(159,paths.count());}
        try(var paths=Files.list(folder)){assertEquals(26,paths.filter(p->p.getFileName().toString().startsWith("fluid_bed_burning_box_")).count());}
        for(int d=0;d<2;d++)for(int i=0;i<IDS.length;i++){
            int id=IDS[i]+d*50;
            var p=folder.resolve("fluid_bed_burning_box_"+id+".json");bytes.put(p,Files.readString(p));
            var recipe=JsonParser.parseString(bytes.get(p)).getAsJsonObject();
            assertEquals("gt6modern:source_crafting",recipe.get("type").getAsString());
            assertEquals(List.of("PCP","UwU","BXB"),recipe.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
            assertFalse(recipe.get("mirrored").getAsBoolean());
            assertEquals(Integer.toString(678+i+d*14),recipe.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("gt6modern:machine/burning_box_generator/"+id,recipe.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,recipe.getAsJsonObject("result").get("count").getAsInt());
            var solid=JsonParser.parseString(Files.readString(folder.resolve("solid_metal_burning_box_"+(id-7900)+".json"))).getAsJsonObject();
            for(String symbol:List.of("P","C","B","w"))
                assertEquals(solid.getAsJsonObject("key").get(symbol),recipe.getAsJsonObject("key").get(symbol));
            assertEquals(Set.of("P","C","U","X","B","w"),recipe.getAsJsonObject("key").keySet());
        }
        provider.run(CachedOutput.NO_CACHE).join();for(var e:bytes.entrySet())assertEquals(e.getValue(),Files.readString(e.getKey()));
    }

    @Test void exactIndependentSourceFamilyFormsAndWrenchPayment(@TempDir Path root)throws Exception{
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        for(int d=0;d<2;d++)for(int i=0;i<IDS.length;i++){
            int id=IDS[i]+d*50;
            var j=JsonParser.parseString(Files.readString(root.resolve("data/gt6modern/recipe/b03/fluid_bed_burning_box_"+id+".json")));
            var recipe=new SourceCraftingRecipe.Serializer().codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),j).getOrThrow();
            var members=i==6?Set.of("steel","knightmetal","meteoric_steel"):i==10?Set.of("tungsten","tungsten_sintered"):Set.of(MATERIALS[i]);
            for(String mat:members)for(String curvedMat:members)for(String rotorMat:members)for(String cu:List.of("copper","annealed_copper")){
                String ownForm=d==0?"plate":"plate_quintuple",cuForm=d==0?"plate_double":"plate_dense";
                var plate=form(mat,ownForm);var copper=form(cu,cuForm);var curved=form(curvedMat,"plate_curved");
                var rotor=form(rotorMat,"rotor");var brick=new ItemStack(Items.BRICKS);
                var wrench=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_wrench")));
                var state=new ToolItemState(1,MaterialId.gt6Modern("steel"),MaterialId.gt6Modern("steel"),100000,5000,0,0,0,"wrench");
                ToolItemStateAdapter.write(wrench,state);
                var grid=List.of(plate,copper,plate,curved,wrench,curved,brick,rotor,brick);
                assertTrue(grid.stream().noneMatch(ItemStack::isEmpty),"physical registered grid "+id);
                var snapshots=grid.stream().map(ItemStack::copy).toList();var input=CraftingInput.of(3,3,grid);
                assertTrue(recipe.matches(input,null),id+" "+mat+" "+curvedMat+" "+rotorMat);
                assertEquals("gt6modern:machine/burning_box_generator/"+id,BuiltInRegistries.ITEM.getKey(recipe.assemble(input,REG).getItem()).toString());
                var remainder=recipe.getRemainingItems(input);assertEquals(state.use(800,true).orElseThrow(),ToolItemStateAdapter.read(remainder.get(4)).orElseThrow());
                for(int k=0;k<9;k++){assertTrue(ItemStack.matches(snapshots.get(k),grid.get(k)));if(k!=4)assertTrue(remainder.get(k).isEmpty());}
                for(var wrong:Map.of(0,form("copper",ownForm),1,form(cu,d==0?"plate_dense":"plate_double"),
                        3,form("copper","plate_curved"),6,new ItemStack(Items.BRICK),7,form("copper","rotor"),
                        4,new ItemStack(Items.STICK)).entrySet()){
                    var altered=new ArrayList<>(grid);altered.set(wrong.getKey(),wrong.getValue());
                    assertRejected(recipe,CraftingInput.of(3,3,altered));
                }
                assertRejected(recipe,CraftingInput.of(3,3,List.of(plate,copper,plate,brick,wrench,brick,brick,curved,brick)));
            }
        }
    }
    private static void assertRejected(SourceCraftingRecipe recipe,CraftingInput input){
        assertFalse(recipe.matches(input,null));assertTrue(recipe.assemble(input,REG).isEmpty());
        assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
    }
    private static ItemStack form(String mat,String type){return MaterialFormStacks.create(MaterialId.gt6Modern(mat),type,1);}
}
