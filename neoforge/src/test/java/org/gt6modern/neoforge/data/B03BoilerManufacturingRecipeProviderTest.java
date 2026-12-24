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

class B03BoilerManufacturingRecipeProviderTest {
    // Pinned loader order, independently checked against 553–565 and 567–579.
    private static final int[] IDS = {1200,1201,1202,1210,1211,1203,1204,1205,1206,1209,1207,1208,1212};
    private static final String[] MATERIALS = {"lead","bismuth","bronze","arsenic_copper","arsenic_bronze",
        "invar","steel","chromium","titanium","netherite","tungsten","tungstensteel","ultimet"};
    private static final Set<Integer> PLATES = Set.of(1,3,5,6,8);
    private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test void exactlyTwentySixNewOutputsPreserveExistingRecipeBytesAndSecondRun(@TempDir Path root) throws Exception {
        var provider = new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        var expected = new HashSet<String>();
        for (int strong=0;strong<2;strong++) for (int id:IDS) expected.add("boiler_"+(id+strong*50)+".json");
        var generated = root.resolve("data/gt6modern/recipe");
        try(var files=Files.list(generated.resolve("b03"))) {
            assertEquals(expected,files.map(p->p.getFileName().toString()).filter(n->n.startsWith("boiler_")).collect(Collectors.toSet()));
        }
        var committed = Path.of(System.getProperty("gt6modern.repoRoot"))
            .resolve("neoforge/src/generated/resources/data/gt6modern/recipe");
        // All other checked-in crafting/machine recipes must have no competing boiler result.
        try(var files=Files.walk(committed)) {
            for(var path:files.filter(p->p.toString().endsWith(".json")).toList()) {
                if(expected.contains(path.getFileName().toString()) && path.getParent().endsWith("b03")) continue;
                var json=JsonParser.parseString(Files.readString(path)).getAsJsonObject();
                for(String field:List.of("result","results","output","outputs")) {
                    if(!json.has(field)) continue;
                    String result=json.get(field).toString();
                    for(int strong=0;strong<2;strong++) for(int id:IDS)
                        assertFalse(result.contains("gt6modern:machine/boiler_tank/"+(id+strong*50)+"\""),path.toString());
                }
            }
        }
        var before=new LinkedHashMap<Path,byte[]>();
        try(var files=Files.walk(generated)) {
            for(var path:files.filter(Files::isRegularFile).toList()) {
                before.put(path,Files.readAllBytes(path));
                assertArrayEquals(Files.readAllBytes(committed.resolve(generated.relativize(path))),
                    Files.readAllBytes(path),path.toString());
            }
        }
        assertEquals(130,before.size());
        provider.run(CachedOutput.NO_CACHE).join();
        for(var entry:before.entrySet()) assertArrayEquals(entry.getValue(),Files.readAllBytes(entry.getKey()));
        try(var files=Files.walk(generated)) { assertEquals(before.keySet(),files.filter(Files::isRegularFile).collect(Collectors.toSet())); }
    }

    @Test void everyIdentityHasExactFivePlatesToolsSourceAndRegisteredGroupMembers(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        for(int strong=0;strong<2;strong++) for(int i=0;i<IDS.length;i++) {
            int id=IDS[i]+strong*50;
            String form=strong==0?"plate_double":"plate_dense";
            var json=read(root,id);
            assertEquals("gt6modern:source_crafting",json.get("type").getAsString());
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals(List.of(" P ","PwP","PhP"),json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
            assertEquals("gt6modern:machine/boiler_tank/"+id,json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());
            var source=json.getAsJsonObject("source");
            assertEquals(Integer.toString(553+i+strong*14),source.get("legacyLines").getAsString());
            assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",source.get("legacyPath").getAsString());
            assertTrue(source.get("sourceEntryKey").getAsString().endsWith("@3703e40308c8c030763fd6297dea8b210d2a77b1"));
            var key=json.getAsJsonObject("key");
            assertEquals(Set.of("P","w","h"),key.keySet());
            assertEquals("craftingToolWrench",key.getAsJsonObject("w").get("tool").getAsString());
            assertEquals("craftingToolHardHammer",key.getAsJsonObject("h").get("tool").getAsString());
            var ingredient=key.getAsJsonObject("P").get("ingredient");
            var alternatives=ingredient.isJsonArray()?ingredient.getAsJsonArray().asList():List.of(ingredient);
            var actual=new HashSet<String>();
            for(var alternative:alternatives) {
                var value=alternative.getAsJsonObject();
                assertEquals("neoforge:components",value.get("type").getAsString());
                assertEquals("gt6modern:form_"+form,value.get("items").getAsString());
                String material=value.getAsJsonObject("components").get("gt6modern:material_id").getAsString();
                assertTrue(CatalogRecipeFormResolver.resolve(MaterialId.parse(material),form,1).isPresent());
                assertTrue(actual.add(material));
            }
            assertEquals(members(i).stream().map(m->"gt6modern:"+m).collect(Collectors.toSet()),actual);
        }
    }

    @Test void nativeParserMatchesAllMembersAndPaysBothToolsWithoutMutatingSimulation(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        for(int strong=0;strong<2;strong++) for(int i=0;i<IDS.length;i++) {
            var recipe=new SourceCraftingRecipe.Serializer().codec().codec()
                .parse(REGISTRIES.createSerializationContext(JsonOps.INSTANCE),read(root,IDS[i]+strong*50)).getOrThrow();
            String form=strong==0?"plate_double":"plate_dense";
            for(String member:members(i)) {
                var slots=new ArrayList<>(Collections.nCopies(9,ItemStack.EMPTY));
                for(int slot:PLATES) slots.set(slot,MaterialFormStacks.create(MaterialId.gt6Modern(member),form,2));
                slots.set(4,tool("wrench")); slots.set(7,tool("hardhammer"));
                var before=slots.stream().map(ItemStack::copy).toList();
                var input=CraftingInput.of(3,3,slots);
                assertTrue(recipe.matches(input,null));
                assertEquals("gt6modern:machine/boiler_tank/"+(IDS[i]+strong*50),BuiltInRegistries.ITEM.getKey(recipe.assemble(input,REGISTRIES).getItem()).toString());
                assertEquals(1,recipe.assemble(input,REGISTRIES).getCount());
                var remaining=recipe.getRemainingItems(input);
                assertEquals(state("wrench",5800),ToolItemStateAdapter.read(remaining.get(4)).orElseThrow());
                assertEquals(state("hardhammer",5400),ToolItemStateAdapter.read(remaining.get(7)).orElseThrow());
                for(int slot=0;slot<9;slot++) {
                    assertTrue(ItemStack.matches(before.get(slot),slots.get(slot)));
                    if(slot!=4&&slot!=7) assertTrue(remaining.get(slot).isEmpty());
                }
                for(int slot:PLATES) {
                    rejected(recipe,slots,slot,ItemStack.EMPTY);
                    rejected(recipe,slots,slot,new ItemStack(slots.get(slot).getItem()));
                    rejected(recipe,slots,slot,MaterialFormStacks.create(MaterialId.gt6Modern(member),strong==0?"plate_dense":"plate_double",1));
                    rejected(recipe,slots,slot,MaterialFormStacks.create(MaterialId.gt6Modern("copper"),form,1));
                    // Every accepted member can occupy each position independently, including mixed groups.
                    for(String other:members(i)) {
                        var mixed=new ArrayList<>(slots);
                        mixed.set(slot,MaterialFormStacks.create(MaterialId.gt6Modern(other),form,1));
                        assertTrue(recipe.matches(CraftingInput.of(3,3,mixed),null));
                    }
                }
                rejected(recipe,slots,4,ItemStack.EMPTY); rejected(recipe,slots,7,ItemStack.EMPTY);
                rejected(recipe,slots,4,tool("hardhammer")); rejected(recipe,slots,7,tool("wrench"));
                rejected(recipe,slots,0,new ItemStack(Items.STICK));
            }
        }
    }

    private static void rejected(SourceCraftingRecipe recipe,List<ItemStack> slots,int slot,ItemStack replacement) {
        var changed=new ArrayList<>(slots); changed.set(slot,replacement);
        var input=CraftingInput.of(3,3,changed);
        assertFalse(recipe.matches(input,null)); assertTrue(recipe.assemble(input,REGISTRIES).isEmpty());
        assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
    }
    private static Set<String> members(int i) {
        return IDS[i]==1204?Set.of("steel","knightmetal","meteoric_steel"):
            IDS[i]==1207?Set.of("tungsten","tungsten_sintered"):Set.of(MATERIALS[i]);
    }
    private static JsonObject read(Path root,int id)throws Exception {
        return JsonParser.parseString(Files.readString(root.resolve("data/gt6modern/recipe/b03/boiler_"+id+".json"))).getAsJsonObject();
    }
    private static ToolItemState state(String form,long damage) {
        return new ToolItemState(1,MaterialId.gt6Modern("steel"),MaterialId.gt6Modern("steel"),100_000,damage,0,0,0,form);
    }
    private static ItemStack tool(String form) {
        var item=BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_"+form));
        assertNotSame(Items.AIR,item);
        var stack=new ItemStack(item); ToolItemStateAdapter.write(stack,state(form,5000)); return stack;
    }
}
