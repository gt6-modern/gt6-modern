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

class B02UpperElectricCannerAcquisitionRecipeProviderTest {
    private static final List<String> TIERS = List.of("stainless_steel", "chromium", "titanium");
    private static final List<String> NAMES = List.of("hv","ev","iv");
    private static final List<Integer> CABLES = List.of(28716,29016,29266);
    private static final List<Integer> ADJACENT_CABLES = List.of(28366,28716,29016);
    private static final RegistryAccess REG = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final Map<Integer,Integer> COSTS = Map.of(0,800,2,400);
    private record Wrong(int slot, ItemStack replacement) {}

    @Test void threeNonMirroredSourceRowsAndProviderBytesRemainDeterministic(@TempDir Path root) throws Exception {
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
        for (int i = 0; i < 3; i++) {
            var json = read(folder, i);
            assertEquals(List.of("wPh","XMX","CPW"),json.getAsJsonArray("pattern").asList().stream().map(e->e.getAsString()).toList());
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals("gt6modern:machine/basic_processing/"+(20163+i),json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());
            var source=json.getAsJsonObject("source");
            assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",source.get("legacyPath").getAsString());
            assertEquals(Integer.toString(1381+i),source.get("legacyLines").getAsString());
            assertEquals("MultiTileEntityBasicMachineElectric",source.get("legacySymbol").getAsString());
            assertEquals("source/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L"+(1381+i)
                +"#MultiTileEntityBasicMachineElectric@3703e40308c8c030763fd6297dea8b210d2a77b1",source.get("sourceEntryKey").getAsString());
            var key=json.getAsJsonObject("key");
            assertEquals(Set.of("w","P","h","X","M","C","W"),key.keySet());
            assertMaterial(key,"M",TIERS.get(i),"casing_machine");
            assertEquals(techId(12023+i),key.getAsJsonObject("X").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("gt6modern:transport/fluid_pipe/"+(26162+i),key.getAsJsonObject("P").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("gt6modern:transport/electric_cable/"+CABLES.get(i),key.getAsJsonObject("W").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("gt6modern:circuit"+(i+3),key.getAsJsonObject("C").getAsJsonObject("ingredient").get("tag").getAsString());
            assertEquals("craftingToolWrench",key.getAsJsonObject("w").get("tool").getAsString());
            assertEquals("craftingToolHardHammer",key.getAsJsonObject("h").get("tool").getAsString());
        }
        try (var paths=Files.list(folder)) { assertEquals(3,paths.filter(p->p.getFileName().toString().matches("(hv|ev|iv)_canner_2016[345]\\.json")).count()); }
        provider.run(CachedOutput.NO_CACHE).join();
        try (var stream=Files.walk(root)) { assertEquals(files,stream.filter(Files::isRegularFile).sorted().toList()); }
        for(int i=0;i<files.size();i++) assertArrayEquals(before.get(i),Files.readAllBytes(files.get(i)),files.get(i).toString());
    }

    @Test void actualRegisteredCodecNineLegalAndThirtyWrongPhysicalGrids(@TempDir Path root) throws Exception {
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
            for(int i=0;i<3;i++) {
                String material=TIERS.get(i);
                int id=20163+i;
                var recipe=new SourceCraftingRecipe.Serializer().codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),
                    read(folder,i)).getOrThrow();
                for(int circuit=30303+i;circuit<=30306;circuit++) {
                    var grid=grid(i,circuit);
                    assertEquals(9,grid.stream().filter(stack->!stack.isEmpty()).count());
                    assertTrue(grid.stream().allMatch(stack->stack.isEmpty()||stack.getCount()==1));
                    var snapshots=grid.stream().map(ItemStack::copy).toList();
                    var input=CraftingInput.of(3,3,grid);
                    assertTrue(recipe.matches(input,null),id+" circuit "+circuit);
                    assertTrue(ItemStack.matches(registered("gt6modern:machine/basic_processing/"+id),recipe.assemble(input,REG)));
                    var remainder=recipe.getRemainingItems(input);
                    assertEquals(3,input.width());
                    assertEquals(3,input.height());
                    assertEquals(9,remainder.size());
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
                var canonical=grid(i,30303+i);
                var adjacentPump=registered(techId(12022+i));
                var adjacentPipe=registered("gt6modern:transport/fluid_pipe/"+(26161+i));
                var lowerCircuit=registered(techId(30302+i));
                var wrong=List.of(new Wrong(1,adjacentPipe),new Wrong(7,adjacentPipe),
                    new Wrong(3,adjacentPump),new Wrong(5,adjacentPump),
                    new Wrong(4,form("bronze","casing_machine")),new Wrong(4,form(material,"casing_machine_double")),
                    new Wrong(6,lowerCircuit),new Wrong(8,registered("gt6modern:transport/electric_cable/"+ADJACENT_CABLES.get(i))),
                    new Wrong(0,tool("hardhammer")),new Wrong(2,tool("wrench")));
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
            assertEquals(9,legal);
            assertEquals(30,negative);
        } finally {
            BuiltInRegistries.ITEM.bindTags(before);
        }
    }

    private static List<ItemStack> grid(int tier,int circuit) {
        var material=TIERS.get(tier);
        var pump=registered(techId(12023+tier));
        var pipe=registered("gt6modern:transport/fluid_pipe/"+(26162+tier));
        return List.of(tool("wrench"),pipe,tool("hardhammer"),pump,form(material,"casing_machine"),pump,
            registered(techId(circuit)),pipe,registered("gt6modern:transport/electric_cable/"+CABLES.get(tier)));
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
        return JsonParser.parseString(Files.readString(folder.resolve(NAMES.get(tier)+"_canner_"+(20163+tier)+".json"))).getAsJsonObject();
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
