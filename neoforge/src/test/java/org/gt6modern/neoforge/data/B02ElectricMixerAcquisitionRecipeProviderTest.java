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

class B02ElectricMixerAcquisitionRecipeProviderTest {
    private static final List<String> TIERS = List.of("steel_galvanized", "aluminium", "stainless_steel", "chromium", "titanium");
    private static final List<String> PLATES = List.of("plate", "plate_double", "plate_triple", "plate_quadruple", "plate_quadruple");
    private static final RegistryAccess REG = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final Map<Integer,Integer> COSTS = Map.of(6,400,8,800);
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
            assertEquals(List.of("PMP","PRP","hSw"),json.getAsJsonArray("pattern").asList().stream().map(e->e.getAsString()).toList());
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals("gt6modern:machine/basic_processing/"+(20351+i),json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());
            var source=json.getAsJsonObject("source");
            assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",source.get("legacyPath").getAsString());
            assertEquals(Integer.toString(1504+i),source.get("legacyLines").getAsString());
            assertEquals("MultiTileEntityBasicMachine",source.get("legacySymbol").getAsString());
            assertEquals("source/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L"+(1504+i)
                +"#MultiTileEntityBasicMachine@3703e40308c8c030763fd6297dea8b210d2a77b1",source.get("sourceEntryKey").getAsString());
            var key=json.getAsJsonObject("key");
            assertEquals(Set.of("P","M","R","h","S","w"),key.keySet());
            assertMaterial(key,"P","stainless_steel",PLATES.get(i));
            assertMaterial(key,"R","stainless_steel","rotor");
            assertMaterial(key,"M",TIERS.get(i),"casing_machine");
            assertEquals(techId(12001+i),key.getAsJsonObject("S").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("craftingToolHardHammer",key.getAsJsonObject("h").get("tool").getAsString());
            assertEquals("craftingToolWrench",key.getAsJsonObject("w").get("tool").getAsString());
        }
        try (var paths=Files.list(folder)) { assertEquals(5,paths.filter(p->p.getFileName().toString().contains("_electric_mixer_")).count()); }
        provider.run(CachedOutput.NO_CACHE).join();
        try (var stream=Files.walk(root)) { assertEquals(files,stream.filter(Files::isRegularFile).sorted().toList()); }
        for(int i=0;i<files.size();i++) assertArrayEquals(before.get(i),Files.readAllBytes(files.get(i)),files.get(i).toString());
    }

    @Test void actualRegisteredCodecFiveLegalAndSixtyWrongPhysicalGrids(@TempDir Path root) throws Exception {
        new B02ToolManufacturingRecipeProvider(new PackOutput(root)).run(CachedOutput.NO_CACHE).join();
        var folder=root.resolve("data/gt6modern/recipe/b02");
        int legal=0,negative=0;
        for(int i=0;i<5;i++) {
            String material=TIERS.get(i);
            int id=20351+i;
            var recipe=new SourceCraftingRecipe.Serializer().codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),
                read(folder,i)).getOrThrow();
            var plate=form("stainless_steel",PLATES.get(i));
            var motor=registered(techId(12001+i));
            var grid=List.of(plate,form(material,"casing_machine"),plate,
                plate,form("stainless_steel","rotor"),plate,
                tool("hardhammer"),motor,tool("wrench"));
            assertTrue(grid.stream().allMatch(s->!s.isEmpty()&&s.getCount()==1));
            var snapshots=grid.stream().map(ItemStack::copy).toList();
            var input=CraftingInput.of(3,3,grid);
            assertTrue(recipe.matches(input,null),Integer.toString(id));
            assertTrue(ItemStack.matches(registered("gt6modern:machine/basic_processing/"+id),recipe.assemble(input,REG)));
            var remainder=recipe.getRemainingItems(input);
            for(int slot=0;slot<9;slot++) {
                assertTrue(ItemStack.matches(snapshots.get(slot),grid.get(slot)));
                if(COSTS.containsKey(slot)) {
                    var before=ToolItemStateAdapter.read(grid.get(slot)).orElseThrow();
                    assertTrue(remainder.get(slot).is(grid.get(slot).getItem()));
                    assertEquals(1,remainder.get(slot).getCount());
                    assertEquals(before.use(COSTS.get(slot),true).orElseThrow(),ToolItemStateAdapter.read(remainder.get(slot)).orElseThrow());
                } else assertTrue(remainder.get(slot).isEmpty());
            }
            legal++;
            var adjacent=registered(techId(i==0?12002:12000+i));
            var wrongMaterial=form("bronze",PLATES.get(i));
            var wrongPlate=form("stainless_steel",i==0?"plate_double":"plate");
            var wrong=List.of(new Wrong(0,wrongMaterial),new Wrong(2,wrongPlate),
                new Wrong(3,wrongMaterial),new Wrong(5,wrongPlate),
                new Wrong(1,form("bronze","casing_machine")),new Wrong(1,form(material,"casing_machine_double")),
                new Wrong(4,form("bronze","rotor")),new Wrong(7,adjacent),
                new Wrong(7,registered(techId(12061+i))),new Wrong(7,registered("gt6modern:machine/energy_converter/"+(10021+i))),
                new Wrong(6,tool("wrench")),new Wrong(8,tool("hardhammer")));
            for(var bad:wrong) {
                assertFalse(bad.replacement().isEmpty());
                assertFalse(ItemStack.matches(grid.get(bad.slot()),bad.replacement()));
                var altered=new ArrayList<>(grid);altered.set(bad.slot(),bad.replacement());
                var unchanged=altered.stream().map(ItemStack::copy).toList();
                var invalid=CraftingInput.of(3,3,altered);
                assertFalse(recipe.matches(invalid,null),id+" slot "+bad.slot());
                assertTrue(recipe.assemble(invalid,REG).isEmpty());
                assertTrue(recipe.getRemainingItems(invalid).stream().allMatch(ItemStack::isEmpty));
                for(int slot=0;slot<9;slot++) assertTrue(ItemStack.matches(unchanged.get(slot),altered.get(slot)));
                negative++;
            }
        }
        assertEquals(5,legal);
        assertEquals(60,negative);
    }

    private static JsonObject read(Path folder,int tier) throws Exception {
        return JsonParser.parseString(Files.readString(folder.resolve(TIERS.get(tier)+"_electric_mixer_"+(20351+tier)+".json"))).getAsJsonObject();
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
