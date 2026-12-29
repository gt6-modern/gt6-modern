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

class B02ElectricSlicerAcquisitionRecipeProviderTest {
    private static final List<String> TIERS = List.of("steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium");
    private static final RegistryAccess REG = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final Map<Integer,Integer> COSTS = Map.of(2,800);
    private record Wrong(int slot, ItemStack replacement) {}

    @Test void fiveNonMirroredSourceRowsAndProviderBytesRemainDeterministic(@TempDir Path root) throws Exception {
        var provider = new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        List<Path> files;
        try (var stream = Files.walk(root)) { files = stream.filter(Files::isRegularFile).sorted().toList(); }
        var committed = Path.of(System.getProperty("gt6modern.repoRoot")).resolve("neoforge/src/generated/resources");
        var before = new ArrayList<byte[]>();
        for (var file : files) {
            var bytes = Files.readAllBytes(file);
            before.add(bytes);
            assertArrayEquals(Files.readAllBytes(committed.resolve(root.relativize(file))), bytes, file.toString());
        }
        var folder = root.resolve("data/gt6modern/recipe/b02");
        for (int i = 0; i < 5; i++) {
            var json = read(folder, i);
            assertEquals(List.of("PRw","YMC"),json.getAsJsonArray("pattern").asList().stream().map(e->e.getAsString()).toList());
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals("gt6modern:machine/basic_processing/"+(20381+i),json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());
            var source=json.getAsJsonObject("source");
            assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",source.get("legacyPath").getAsString());
            assertEquals(Integer.toString(1525+i),source.get("legacyLines").getAsString());
            assertEquals("MultiTileEntityBasicMachine",source.get("legacySymbol").getAsString());
            assertEquals("source/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L"+(1525+i)
                +"#MultiTileEntityBasicMachine@3703e40308c8c030763fd6297dea8b210d2a77b1",source.get("sourceEntryKey").getAsString());
            var key=json.getAsJsonObject("key");
            assertEquals(Set.of("P","R","w","Y","M","C"),key.keySet());
            assertMaterial(key,"R",TIERS.get(i),"stick");
            assertMaterial(key,"M",TIERS.get(i),"casing_machine");
            assertEquals(techId(12061+i),key.getAsJsonObject("P").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals(techId(12041+i),key.getAsJsonObject("Y").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("gt6modern:circuit"+(i+1),key.getAsJsonObject("C").getAsJsonObject("ingredient").get("tag").getAsString());
            assertEquals("craftingToolWrench",key.getAsJsonObject("w").get("tool").getAsString());
        }
        try (var paths=Files.list(folder)) { assertEquals(5,paths.filter(p->p.getFileName().toString().contains("_electric_slicer_")).count()); }
        provider.run(CachedOutput.NO_CACHE).join();
        try (var stream=Files.walk(root)) { assertEquals(files,stream.filter(Files::isRegularFile).sorted().toList()); }
        for(int i=0;i<files.size();i++) assertArrayEquals(before.get(i),Files.readAllBytes(files.get(i)),files.get(i).toString());
    }

    @Test void actualRegisteredCodecTwentyLegalAndFiftyFiveWrongPhysicalGrids(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b02");
        var tagPath=Path.of(System.getProperty("gt6modern.repoRoot"))
            .resolve("neoforge/src/generated/resources/data/gt6modern/tags/item");
        java.util.Map<net.minecraft.tags.TagKey<net.minecraft.world.item.Item>,List<net.minecraft.core.Holder<net.minecraft.world.item.Item>>> before=
            new java.util.HashMap<>();
        BuiltInRegistries.ITEM.getTags().forEach(pair -> before.put(pair.getFirst(),pair.getSecond().stream().toList()));
        var bound=new java.util.HashMap<>(before);
        for(int tier=1;tier<=8;tier++) {
            var members=circuitMembers(tagPath,tier);
            var expected=new ArrayList<String>();
            for(int circuit=30300+tier;circuit<=30306;circuit++)expected.add(techId(circuit));
            assertEquals(expected,members,"existing physical upward circuit membership "+tier);
            var tag=net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                ResourceLocation.parse("gt6modern:circuit"+tier));
            bound.put(tag,members.stream().map(id->BuiltInRegistries.ITEM.wrapAsHolder(registered(id).getItem())).toList());
        }
        try {
            BuiltInRegistries.ITEM.bindTags(bound);
            int legal=0,negative=0;
            for(int i=0;i<5;i++) {
                String material=TIERS.get(i);
                int id=20381+i;
                var recipe=new SourceCraftingRecipe.Serializer().codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),
                    read(folder,i)).getOrThrow();
                for(int circuit=30301+i;circuit<=30306;circuit++) {
                    var grid=grid(i,circuit);
                    assertEquals(6,grid.stream().filter(stack->!stack.isEmpty()).count());
                    assertTrue(grid.stream().allMatch(stack->stack.isEmpty()||stack.getCount()==1));
                    var snapshots=grid.stream().map(ItemStack::copy).toList();
                    var input=CraftingInput.of(3,3,grid);
                    assertTrue(recipe.matches(input,null),id+" circuit "+circuit);
                    assertTrue(ItemStack.matches(registered("gt6modern:machine/basic_processing/"+id),recipe.assemble(input,REG)));
                    var remainder=recipe.getRemainingItems(input);
                    // CraftingInput trims the empty third row; the live workbench still owns all nine slots.
                    assertEquals(3,input.width());
                    assertEquals(2,input.height());
                    assertEquals(6,remainder.size());
                    for(int slot=0;slot<9;slot++)assertTrue(ItemStack.matches(snapshots.get(slot),grid.get(slot)));
                    for(int slot=0;slot<remainder.size();slot++) {
                        if(COSTS.containsKey(slot)) {
                            var initial=ToolItemStateAdapter.read(grid.get(slot)).orElseThrow();
                            assertTrue(remainder.get(slot).is(grid.get(slot).getItem()));
                            assertEquals(1,remainder.get(slot).getCount());
                            assertEquals(initial.use(COSTS.get(slot),true).orElseThrow(),
                                ToolItemStateAdapter.read(remainder.get(slot)).orElseThrow());
                        }else assertTrue(remainder.get(slot).isEmpty());
                    }
                    legal++;
                }
                var canonical=grid(i,30301+i);
                var adjacentPiston=registered(techId(i==0?12062:12060+i));
                var adjacentConveyor=registered(techId(i==0?12042:12040+i));
                var lowerCircuit=registered(techId(i==0?30201:30300+i));
                var wrong=List.of(new Wrong(0,adjacentPiston),new Wrong(0,registered(techId(12001+i))),
                    new Wrong(1,form("bronze","stick")),new Wrong(1,form(material,"stick_long")),
                    new Wrong(2,tool("hardhammer")),new Wrong(3,adjacentConveyor),new Wrong(3,registered(techId(12021+i))),
                    new Wrong(4,form("bronze","casing_machine")),new Wrong(4,form(material,"casing_machine_double")),
                    new Wrong(5,lowerCircuit),new Wrong(6,form("bronze","stick")));
                for(var bad:wrong) {
                    assertFalse(bad.replacement().isEmpty());
                    assertFalse(ItemStack.matches(canonical.get(bad.slot()),bad.replacement()));
                    var altered=new ArrayList<>(canonical);altered.set(bad.slot(),bad.replacement());
                    var unchanged=altered.stream().map(ItemStack::copy).toList();
                    var invalid=CraftingInput.of(3,3,altered);
                    assertFalse(recipe.matches(invalid,null),id+" slot "+bad.slot());
                    assertTrue(recipe.assemble(invalid,REG).isEmpty());
                    assertTrue(recipe.getRemainingItems(invalid).stream().allMatch(ItemStack::isEmpty));
                    for(int slot=0;slot<9;slot++)assertTrue(ItemStack.matches(unchanged.get(slot),altered.get(slot)));
                    negative++;
                }
            }
            assertEquals(20,legal);
            assertEquals(55,negative);
        } finally {
            BuiltInRegistries.ITEM.bindTags(before);
        }
    }

    private static List<ItemStack> grid(int tier,int circuit) {
        var material=TIERS.get(tier);
        return List.of(registered(techId(12061+tier)),form(material,"stick"),tool("wrench"),
            registered(techId(12041+tier)),form(material,"casing_machine"),registered(techId(circuit)),
            ItemStack.EMPTY,ItemStack.EMPTY,ItemStack.EMPTY);
    }

    private static List<String> circuitMembers(Path folder,int tier) throws Exception {
        var members=new ArrayList<String>();
        var json=JsonParser.parseString(Files.readString(folder.resolve("circuit"+tier+".json"))).getAsJsonObject();
        assertFalse(json.get("replace").getAsBoolean());
        for(var value:json.getAsJsonArray("values")) {
            String id=value.getAsString();
            if(id.startsWith("#")) {
                assertEquals("#gt6modern:circuit"+(tier+1),id);
                assertTrue(tier<8);
                members.addAll(circuitMembers(folder,tier+1));
            }else members.add(id);
        }
        return List.copyOf(members);
    }

    private static JsonObject read(Path folder,int tier) throws Exception {
        return JsonParser.parseString(Files.readString(folder.resolve(TIERS.get(tier)+"_electric_slicer_"+(20381+tier)+".json"))).getAsJsonObject();
    }

    private static void assertMaterial(JsonObject key,String symbol,String material,String form) {
        var ingredient=key.getAsJsonObject(symbol).getAsJsonObject("ingredient");
        assertEquals("neoforge:components",ingredient.get("type").getAsString());
        assertEquals("gt6modern:form_"+form,ingredient.get("items").getAsString());
        assertEquals("gt6modern:"+material,ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
    }

    private static String techId(int id) { return "gt6modern:standalone_multi_item_technological_"+id; }
    private static ItemStack form(String material,String variant) { return MaterialFormStacks.create(MaterialId.gt6Modern(material),variant,1); }
    private static ItemStack registered(String id) {
        var location=ResourceLocation.parse(id);var item=BuiltInRegistries.ITEM.get(location);
        assertNotSame(Items.AIR,item);assertEquals(location,BuiltInRegistries.ITEM.getKey(item));
        return new ItemStack(item);
    }
    private static ItemStack tool(String kind) {
        var stack=registered("gt6modern:standalone_tool_"+kind);
        ToolItemStateAdapter.write(stack,new ToolItemState(1,MaterialId.gt6Modern("steel"),MaterialId.gt6Modern("steel"),
            100000,5000,0,0,0,kind));
        return stack;
    }
}
