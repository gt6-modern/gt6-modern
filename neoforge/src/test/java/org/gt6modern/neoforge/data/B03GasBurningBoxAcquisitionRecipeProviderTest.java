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
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class B03GasBurningBoxAcquisitionRecipeProviderTest {
    private static final int[] IDS={1602,1611,1612,1603,1604,1605,1606,1610,1607,1608,1609};
    private static final String[] MATERIALS={"bronze","arsenic_copper","arsenic_bronze","invar","steel","chromium",
        "titanium","netherite","tungsten","tungstensteel","tantalum_hafnium_carbide"};
    private static final int[] PIPES={26123,25353,25378,26403,26143,26283,26183,26663,26203,26223,26643};
    private static final RegistryAccess REG=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test void gasRowsKeepPinnedDistinctGeometryAndExactExistingSourceBindings(@TempDir Path root)throws Exception{
        var provider=new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b03");var bytes=new TreeMap<Path,String>();
        try(var paths=Files.list(folder)){assertEquals(144,paths.count());}
        try(var paths=Files.list(folder)){assertEquals(22,paths.filter(p->p.getFileName().toString().startsWith("gas_burning_box_")).count());}
        for(int d=0;d<2;d++)for(int i=0;i<IDS.length;i++){
            int id=IDS[i]+d*50;
            var p=folder.resolve("gas_burning_box_"+id+".json");bytes.put(p,Files.readString(p));
            var gas=JsonParser.parseString(bytes.get(p)).getAsJsonObject();
            var liquid=JsonParser.parseString(Files.readString(folder.resolve("liquid_burning_box_"+(id-200)+".json"))).getAsJsonObject();
            assertEquals("gt6modern:source_crafting",gas.get("type").getAsString());
            assertEquals(List.of("PCP","BwB","BIB"),gas.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
            assertNotEquals(liquid.get("pattern"),gas.get("pattern"));
            assertFalse(gas.get("mirrored").getAsBoolean());
            assertEquals(Integer.toString(649+i+d*14),gas.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("gt6modern:machine/burning_box_generator/"+id,gas.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,gas.getAsJsonObject("result").get("count").getAsInt());
            // The other accepted source row uses identical material, pipe and tool bindings, tested exhaustively by its provider test.
            assertEquals(liquid.getAsJsonObject("key"),gas.getAsJsonObject("key"),"source material/pipe/tool binding "+id);
            if(d==1)assertEquals(CompleteTransportCatalog.loadDefault().byLegacyId(PIPES[i]).orElseThrow().id().toString(),
                gas.getAsJsonObject("key").getAsJsonObject("I").getAsJsonObject("ingredient").get("item").getAsString());
        }
        provider.run(CachedOutput.NO_CACHE).join();for(var e:bytes.entrySet())assertEquals(e.getValue(),Files.readString(e.getKey()));
    }

    @Test void parsedGasPaysWrenchAndRejectsLiquidShapeAndWrongComponentsForAllSourceGroups(@TempDir Path root)throws Exception{
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        for(int d=0;d<2;d++)for(int i=0;i<IDS.length;i++){
            int id=IDS[i]+d*50;var j=JsonParser.parseString(Files.readString(root.resolve("data/gt6modern/recipe/b03/gas_burning_box_"+id+".json")));
            var recipe=new SourceCraftingRecipe.Serializer().codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),j).getOrThrow();
            var members=i==4?Set.of("steel","knightmetal","meteoric_steel"):i==8?Set.of("tungsten","tungsten_sintered"):Set.of(MATERIALS[i]);
            for(String mat:members)for(String cu:List.of("copper","annealed_copper")){
                String ownForm=d==0?"plate":"plate_quintuple",cuForm=d==0?"plate_double":"plate_dense";
                var plate=form(mat,ownForm);var copper=form(cu,cuForm);var inside=d==0?form(mat,"plate_curved"):pipe(PIPES[i]);var brick=new ItemStack(Items.BRICKS);
                var wrench=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_wrench")));
                var state=new ToolItemState(1,MaterialId.gt6Modern("steel"),MaterialId.gt6Modern("steel"),100000,5000,0,0,0,"wrench");
                ToolItemStateAdapter.write(wrench,state);
                var grid=List.of(plate,copper,plate,brick,wrench,brick,brick,inside,brick);
                var snapshots=grid.stream().map(ItemStack::copy).toList();var input=CraftingInput.of(3,3,grid);
                assertTrue(recipe.matches(input,null),id+" "+mat);
                assertEquals("gt6modern:machine/burning_box_generator/"+id,BuiltInRegistries.ITEM.getKey(recipe.assemble(input,REG).getItem()).toString());
                var remainder=recipe.getRemainingItems(input);assertEquals(state.use(800,true).orElseThrow(),ToolItemStateAdapter.read(remainder.get(4)).orElseThrow());
                for(int k=0;k<9;k++){assertTrue(ItemStack.matches(snapshots.get(k),grid.get(k)));if(k!=4)assertTrue(remainder.get(k).isEmpty());}
                for(var wrong:Map.of(0,form("copper",ownForm),1,form(cu,d==0?"plate_dense":"plate_double"),
                        6,new ItemStack(Items.BRICK),7,d==0?form("copper","plate_curved"):pipe(PIPES[(i+1)%PIPES.length])).entrySet()){
                    var altered=new ArrayList<>(grid);altered.set(wrong.getKey(),wrong.getValue());
                    assertRejected(recipe,CraftingInput.of(3,3,altered));
                }
                assertRejected(recipe,CraftingInput.of(3,3,List.of(plate,copper,plate,inside,wrench,inside,brick,brick,brick)));
            }
        }
    }
    private static void assertRejected(SourceCraftingRecipe recipe,CraftingInput input){
        assertFalse(recipe.matches(input,null));assertTrue(recipe.assemble(input,REG).isEmpty());
        assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
    }
    private static ItemStack form(String mat,String type){return MaterialFormStacks.create(MaterialId.gt6Modern(mat),type,1);}
    private static ItemStack pipe(int id){return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(CompleteTransportCatalog.loadDefault().byLegacyId(id).orElseThrow().id().toString())));}
}
