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
import org.gt6modern.core.transport.*;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class B03LiquidBurningBoxAcquisitionRecipeProviderTest {
    private static final int[] IDS={1402,1411,1412,1403,1404,1405,1406,1410,1407,1408,1409};
    private static final String[] MATERIALS={"bronze","arsenic_copper","arsenic_bronze","invar","steel","chromium",
        "titanium","netherite","tungsten","tungstensteel","tantalum_hafnium_carbide"};
    private static final int[] PIPES={26123,25353,25378,26403,26143,26283,26183,26663,26203,26223,26643};
    private static final RegistryAccess REG=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test void exactSourceRecipesAndRealPipeBindingsKeepGeneratedBytes(@TempDir Path root)throws Exception {
        var provider=new B02ToolManufacturingRecipeProvider(new PackOutput(root));provider.run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b03");var snapshots=new TreeMap<Path,String>();
        try(var paths=Files.list(folder)){assertEquals(144,paths.count());}
        try(var paths=Files.list(folder)){assertEquals(22,paths.filter(p->p.getFileName().toString().startsWith("liquid_burning_box_")).count());}
        for(int d=0;d<2;d++)for(int i=0;i<IDS.length;i++){
            int id=IDS[i]+d*50;var p=folder.resolve("liquid_burning_box_"+id+".json");snapshots.put(p,Files.readString(p));
            var j=JsonParser.parseString(snapshots.get(p)).getAsJsonObject();var keys=j.getAsJsonObject("key");
            assertEquals(List.of("PCP","IwI","BBB"),j.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
            assertFalse(j.get("mirrored").getAsBoolean());assertEquals(Integer.toString(619+i+d*14),j.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("gt6modern:machine/burning_box_generator/"+id,j.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,j.getAsJsonObject("result").get("count").getAsInt());assertEquals(Set.of("P","C","I","w","B"),keys.keySet());
            assertEquals("craftingToolWrench",keys.getAsJsonObject("w").get("tool").getAsString());
            assertEquals("minecraft:bricks",keys.getAsJsonObject("B").getAsJsonObject("ingredient").get("item").getAsString());
            assertForms(keys,"P",d==0?"plate":"plate_quintuple",own(i));
            assertForms(keys,"C",d==0?"plate_double":"plate_dense",Set.of("copper","annealed_copper"));
            if(d==0)assertForms(keys,"I","plate_curved",own(i));
            else{
                var catalog=CompleteTransportCatalog.loadDefault();var allowed=own(i);
                var legal=catalog.entries().stream().filter(e->e.variant().equals("large")
                    &&(e.kind()==TransportKind.ITEM_PIPE||e.kind()==TransportKind.FLUID_PIPE)
                    &&allowed.contains(e.materialId().value().path())).map(TransportCatalogEntry::legacyId).toList();
                assertEquals(List.of(PIPES[i]),legal);
                assertEquals(catalog.byLegacyId(PIPES[i]).orElseThrow().id().toString(),
                    keys.getAsJsonObject("I").getAsJsonObject("ingredient").get("item").getAsString());
            }
        }
        provider.run(CachedOutput.NO_CACHE).join();for(var e:snapshots.entrySet())assertEquals(e.getValue(),Files.readString(e.getKey()));
    }

    @Test void sourceSerializerAcceptsEveryLegalGroupMemberAndRejectsWrongIdentity(@TempDir Path root)throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        for(int d=0;d<2;d++)for(int i=0;i<IDS.length;i++){
            int id=IDS[i]+d*50;var j=JsonParser.parseString(Files.readString(root.resolve("data/gt6modern/recipe/b03/liquid_burning_box_"+id+".json")));
            var recipe=new SourceCraftingRecipe.Serializer().codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),j).getOrThrow();
            String ownForm=d==0?"plate":"plate_quintuple",copperForm=d==0?"plate_double":"plate_dense";
            for(String mat:own(i))for(String copper:List.of("copper","annealed_copper")){
                var plate=form(mat,ownForm);var inlet=d==0?form(mat,"plate_curved"):pipe(PIPES[i]);
                var wrench=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_wrench")));
                var state=new ToolItemState(1,MaterialId.gt6Modern("steel"),MaterialId.gt6Modern("steel"),100000,5000,0,0,0,"wrench");
                ToolItemStateAdapter.write(wrench,state);
                var bricks=new ItemStack(Items.BRICKS);var grid=List.of(plate,form(copper,copperForm),plate,inlet,wrench,inlet,bricks,bricks,bricks);
                var before=grid.stream().map(ItemStack::copy).toList();
                var input=CraftingInput.of(3,3,grid);assertTrue(recipe.matches(input,null),"legal "+id+" "+mat);
                assertEquals("gt6modern:machine/burning_box_generator/"+id,BuiltInRegistries.ITEM.getKey(recipe.assemble(input,REG).getItem()).toString());
                var remaining=recipe.getRemainingItems(input);assertEquals(state.use(800,true).orElseThrow(),ToolItemStateAdapter.read(remaining.get(4)).orElseThrow());
                for(int k=0;k<9;k++){assertTrue(ItemStack.matches(before.get(k),grid.get(k)));if(k!=4)assertTrue(remaining.get(k).isEmpty());}
                reject(recipe,grid,0,form("copper",ownForm));reject(recipe,grid,1,form(copper,d==0?"plate_dense":"plate_double"));
                reject(recipe,grid,3,d==0?form("copper","plate_curved"):pipe(PIPES[(i+1)%PIPES.length]));
                reject(recipe,grid,5,d==0?pipe(PIPES[i]):form(mat,"plate_curved"));reject(recipe,grid,6,new ItemStack(Items.BRICK));
                if(d!=0&&i==1)reject(recipe,grid,3,pipe(25356));
                if(d!=0&&i==2)reject(recipe,grid,3,pipe(25381));
            }
        }
    }
    private static Set<String> own(int i){return i==4?Set.of("steel","knightmetal","meteoric_steel"):i==8?Set.of("tungsten","tungsten_sintered"):Set.of(MATERIALS[i]);}
    private static void assertForms(JsonObject keys,String symbol,String form,Set<String> materials){
        var v=keys.getAsJsonObject(symbol).get("ingredient");var alternatives=v.isJsonArray()?v.getAsJsonArray().asList():List.of(v);
        var actual=new HashSet<String>();for(var e:alternatives){var j=e.getAsJsonObject();assertEquals("gt6modern:form_"+form,j.get("items").getAsString());
            assertTrue(actual.add(j.getAsJsonObject("components").get("gt6modern:material_id").getAsString().substring("gt6modern:".length())));}
        assertEquals(materials,actual);
    }
    private static ItemStack form(String mat,String type){return MaterialFormStacks.create(MaterialId.gt6Modern(mat),type,1);}
    private static ItemStack pipe(int id){return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(CompleteTransportCatalog.loadDefault().byLegacyId(id).orElseThrow().id().toString())));}
    private static void reject(SourceCraftingRecipe recipe,List<ItemStack> grid,int slot,ItemStack wrong){
        var modified=new ArrayList<>(grid);modified.set(slot,wrong);var input=CraftingInput.of(3,3,modified);
        assertFalse(recipe.matches(input,null));assertTrue(recipe.assemble(input,REG).isEmpty());assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
    }
}
