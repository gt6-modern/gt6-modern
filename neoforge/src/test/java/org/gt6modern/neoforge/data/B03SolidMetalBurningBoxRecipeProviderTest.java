// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class B03SolidMetalBurningBoxRecipeProviderTest {
    private static final int[] IDS={1100,1101,1102,1111,1112,1103,1104,1105,1106,1110,1107,1108,1109};
    private static final String[] MATERIALS={"lead","bismuth","bronze","arsenic_copper","arsenic_bronze",
        "invar","steel","chromium","titanium","netherite","tungsten","tungstensteel","tantalum_hafnium_carbide"};
    private static final Set<String> COPPER=Set.of("copper","annealed_copper");
    private static final Set<Integer> OWN=Set.of(0,2,3,5);
    private static final RegistryAccess REGISTRIES=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test void exactlyTwentySixMetalRecipesAndStableExistingOutputs(@TempDir Path root) throws Exception {
        var provider=new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        var generated=root.resolve("data/gt6modern/recipe");
        var committed=Path.of(System.getProperty("gt6modern.repoRoot"))
            .resolve("neoforge/src/generated/resources/data/gt6modern/recipe");
        var expected=new HashSet<String>();
        for(int d=0;d<2;d++) for(int id:IDS) expected.add("solid_metal_burning_box_"+(id+d*50)+".json");
        try(var files=Files.list(generated.resolve("b03"))) {
            assertEquals(expected,files.map(p->p.getFileName().toString())
                .filter(n->n.startsWith("solid_metal_burning_box_")).collect(Collectors.toSet()));
        }
        try(var files=Files.walk(committed)) {
            for(var path:files.filter(p->p.toString().endsWith(".json")).toList()) {
                if(expected.contains(path.getFileName().toString()) && path.getParent().endsWith("b03")) continue;
                var json=JsonParser.parseString(Files.readString(path)).getAsJsonObject();
                for(String field:List.of("result","results","output","outputs")) {
                    if(!json.has(field)) continue;
                    String output=json.get(field).toString();
                    for(int d=0;d<2;d++) for(int id:IDS) assertFalse(output.contains("gt6modern:machine/burning_box_generator/"
                        +(id+d*50)+"\""),path.toString());
                }
            }
        }
        var before=new LinkedHashMap<Path,byte[]>();
        try(var paths=Files.walk(generated)) {
            for(var path:paths.filter(Files::isRegularFile).toList()) {
                before.put(path,Files.readAllBytes(path));
                assertArrayEquals(Files.readAllBytes(committed.resolve(generated.relativize(path))),
                    Files.readAllBytes(path),path.toString());
            }
        }
        assertEquals(326,before.size());
        assertEquals(172,before.keySet().stream().filter(p->p.startsWith(generated.resolve("b02"))).count());
        provider.run(CachedOutput.NO_CACHE).join();
        for(var entry:before.entrySet()) assertArrayEquals(entry.getValue(),Files.readAllBytes(entry.getKey()));
        try(var paths=Files.walk(generated)) {
            assertEquals(before.keySet(),paths.filter(Files::isRegularFile).collect(Collectors.toSet()));
        }
    }

    @Test void everyIdentityMatchesPinnedShapesCopperFamiliesAndTools(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        for(int d=0;d<2;d++) for(int i=0;i<IDS.length;i++) {
            int id=IDS[i]+d*50;
            var json=read(root,id);
            assertEquals("gt6modern:source_crafting",json.get("type").getAsString());
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals(List.of("PCP","PwP","BBB"),json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
            assertEquals("gt6modern:machine/burning_box_generator/"+id,json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());
            var source=json.getAsJsonObject("source");
            assertEquals(Integer.toString(522+i+d*14),source.get("legacyLines").getAsString());
            assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",source.get("legacyPath").getAsString());
            assertTrue(source.get("sourceEntryKey").getAsString().endsWith("@3703e40308c8c030763fd6297dea8b210d2a77b1"));
            var keys=json.getAsJsonObject("key");
            assertEquals(Set.of("P","C","B","w"),keys.keySet());
            assertEquals("craftingToolWrench",keys.getAsJsonObject("w").get("tool").getAsString());
            assertEquals("minecraft:bricks",keys.getAsJsonObject("B").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals(ownMembers(i),members(keys.getAsJsonObject("P"),d==0?"plate":"plate_quintuple"));
            assertEquals(COPPER,members(keys.getAsJsonObject("C"),d==0?"plate_double":"plate_dense"));
        }
    }

    @Test void parserUsesExactOwnAndCopperFormsAndWrenchRemainderWithoutPreviewDebit(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        for(int d=0;d<2;d++) for(int i=0;i<IDS.length;i++) {
            var recipe=new SourceCraftingRecipe.Serializer().codec().codec()
                .parse(REGISTRIES.createSerializationContext(JsonOps.INSTANCE),read(root,IDS[i]+d*50)).getOrThrow();
            String ownForm=d==0?"plate":"plate_quintuple", copperForm=d==0?"plate_double":"plate_dense";
            for(String own:ownMembers(i)) for(String copper:COPPER) {
                var slots=new ArrayList<>(Collections.nCopies(9,ItemStack.EMPTY));
                for(int slot:OWN) slots.set(slot,form(own,ownForm,2));
                slots.set(1,form(copper,copperForm,2));slots.set(4,tool("wrench"));
                for(int slot=6;slot<9;slot++) slots.set(slot,new ItemStack(Items.BRICKS,2));
                var before=slots.stream().map(ItemStack::copy).toList();
                var input=CraftingInput.of(3,3,slots);
                assertTrue(recipe.matches(input,null));
                var result=recipe.assemble(input,REGISTRIES);
                assertEquals("gt6modern:machine/burning_box_generator/"+(IDS[i]+d*50),BuiltInRegistries.ITEM.getKey(result.getItem()).toString());
                assertEquals(1,result.getCount());
                var remaining=recipe.getRemainingItems(input);
                assertEquals(state("wrench",5800),ToolItemStateAdapter.read(remaining.get(4)).orElseThrow());
                for(int slot=0;slot<9;slot++) {
                    assertTrue(ItemStack.matches(before.get(slot),slots.get(slot)));
                    if(slot!=4) assertTrue(remaining.get(slot).isEmpty());
                }
                for(int slot:OWN) {
                    reject(recipe,slots,slot,ItemStack.EMPTY);
                    reject(recipe,slots,slot,form(own,d==0?"plate_quintuple":"plate",1));
                    reject(recipe,slots,slot,form("copper",ownForm,1));
                    for(String other:ownMembers(i)) {
                        var mixed=new ArrayList<>(slots);mixed.set(slot,form(other,ownForm,1));
                        assertTrue(recipe.matches(CraftingInput.of(3,3,mixed),null));
                    }
                }
                reject(recipe,slots,1,form(copper,d==0?"plate_dense":"plate_double",1));
                reject(recipe,slots,1,form("bronze",copperForm,1));
                reject(recipe,slots,4,ItemStack.EMPTY);reject(recipe,slots,4,tool("hardhammer"));
                for(int slot=6;slot<9;slot++) reject(recipe,slots,slot,new ItemStack(Items.BRICK));
            }
        }
    }

    private static Set<String> members(JsonObject key,String form) {
        var ingredient=key.get("ingredient");
        var alternatives=ingredient.isJsonArray()?ingredient.getAsJsonArray().asList():List.of(ingredient);
        var actual=new HashSet<String>();
        for(var alternative:alternatives) {
            var value=alternative.getAsJsonObject();
            assertEquals("neoforge:components",value.get("type").getAsString());
            assertEquals("gt6modern:form_"+form,value.get("items").getAsString());
            var material=value.getAsJsonObject("components").get("gt6modern:material_id").getAsString();
            assertTrue(CatalogRecipeFormResolver.resolve(MaterialId.parse(material),form,1).isPresent());
            assertTrue(actual.add(material.substring("gt6modern:".length())));
        }
        return actual;
    }
    private static Set<String> ownMembers(int i) {
        return IDS[i]==1104?Set.of("steel","knightmetal","meteoric_steel"):
            IDS[i]==1107?Set.of("tungsten","tungsten_sintered"):Set.of(MATERIALS[i]);
    }
    private static ItemStack form(String material,String form,int count) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material),form,count);
    }
    private static void reject(SourceCraftingRecipe recipe,List<ItemStack> slots,int slot,ItemStack replacement) {
        var changed=new ArrayList<>(slots);changed.set(slot,replacement);
        var input=CraftingInput.of(3,3,changed);
        assertFalse(recipe.matches(input,null));assertTrue(recipe.assemble(input,REGISTRIES).isEmpty());
        assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
    }
    private static JsonObject read(Path root,int id)throws Exception {
        return JsonParser.parseString(Files.readString(root.resolve("data/gt6modern/recipe/b03/solid_metal_burning_box_"+id+".json"))).getAsJsonObject();
    }
    private static ToolItemState state(String form,long damage) {
        return new ToolItemState(1,MaterialId.gt6Modern("steel"),MaterialId.gt6Modern("steel"),100_000,damage,0,0,0,form);
    }
    private static ItemStack tool(String form) {
        var item=BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_"+form));
        assertNotSame(Items.AIR,item);
        var stack=new ItemStack(item);ToolItemStateAdapter.write(stack,state(form,5000));return stack;
    }
}
