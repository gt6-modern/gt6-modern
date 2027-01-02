// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class B03QuantumEnergizerAcquisitionRecipeProviderTest {
    private static final RegistryAccess REG = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final SourceCraftingRecipe.Serializer CODEC = new SourceCraftingRecipe.Serializer();

    @Test
    void fiveExactTierPatternsRoundTripPhysicalInputsAndRejectWrongSources(@TempDir Path root) throws Exception {
        var provider = new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        var folder = root.resolve("data/gt6modern/recipe/b03");
        try (var paths = Files.walk(root)) { assertEquals(541, paths.filter(Files::isRegularFile).count()); }
        try (var paths = Files.list(folder)) { assertEquals(300, paths.count()); }
        var committed = Path.of(System.getProperty("gt6modern.repoRoot")).resolve("neoforge/src/generated/resources");
        var snapshots = new HashMap<Path, byte[]>();
        for (int tier = 1; tier <= 5; tier++) {
            int id = 10120 + tier;
            var path = folder.resolve("quantum_energizer_" + id + ".json");
            var bytes = Files.readAllBytes(path);
            snapshots.put(path, bytes);
            assertArrayEquals(Files.readAllBytes(committed.resolve(root.relativize(path))), bytes);
            var j = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            assertEquals("gt6modern:source_crafting", j.get("type").getAsString());
            assertEquals(List.of("CFC","SME","CFC"), j.getAsJsonArray("pattern").asList().stream()
                .map(value -> value.getAsString()).toList());
            assertFalse(j.get("mirrored").getAsBoolean());
            assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",
                j.getAsJsonObject("source").get("legacyPath").getAsString());
            assertEquals(Integer.toString(961+tier), j.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("MultiTileEntityQuantumEnergizerLaser", j.getAsJsonObject("source").get("legacySymbol").getAsString());
            assertEquals("gt6modern:machine/laser_chain/"+id, j.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1, j.getAsJsonObject("result").get("count").getAsInt());
            var keys = j.getAsJsonObject("key");
            assertEquals(Set.of("C","F","S","M","E"),keys.keySet());
            assertEquals("gt6modern:standalone_multi_item_technological_30504",
                keys.getAsJsonObject("C").getAsJsonObject("ingredient").get("item").getAsString());
            for (var pair : List.of("F:"+(12100+tier),"S:"+(12140+tier),"E:"+(12120+tier))) {
                var parts = pair.split(":");
                assertEquals("gt6modern:standalone_multi_item_technological_"+parts[1],
                    keys.getAsJsonObject(parts[0]).getAsJsonObject("ingredient").get("item").getAsString());
            }
            var material = keys.getAsJsonObject("M").getAsJsonObject("ingredient");
            assertEquals("gt6modern:form_casing_machine",material.get("items").getAsString());
            assertEquals("gt6modern:osmiridium",material.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
            var recipe = CODEC.codec().codec().parse(REG.createSerializationContext(JsonOps.INSTANCE),j).getOrThrow();
            var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(),REG);
            try {
                CODEC.streamCodec().encode(buffer,recipe);
                var round = CODEC.streamCodec().decode(buffer);
                assertEquals(recipe.source(),round.source());
                assertEquals(recipe.pattern(),round.pattern());
                var canonical = List.of(tech(30504),tech(12100+tier),tech(30504),
                    tech(12140+tier),casing("osmiridium","casing_machine"),tech(12120+tier),
                    tech(30504),tech(12100+tier),tech(30504));
                int wrongTier = tier == 1 ? 2 : tier-1;
                var wrongs = List.of(replace(canonical,0,tech(30502)),replace(canonical,8,ItemStack.EMPTY),
                    replace(canonical,1,tech(12100+wrongTier)),replace(canonical,3,tech(12140+wrongTier)),
                    replace(canonical,5,tech(12120+wrongTier)),replace(canonical,4,casing("iridium","casing_machine")),
                    replace(canonical,4,casing("osmiridium","casing_machine_double")));
                for (var candidate : List.of(recipe,round)) {
                    verify(candidate,canonical,true,id);
                    for (var wrong : wrongs) verify(candidate,wrong,false,id);
                }
            } finally { buffer.release(); }
        }
        provider.run(CachedOutput.NO_CACHE).join();
        for (var snapshot : snapshots.entrySet()) assertArrayEquals(snapshot.getValue(),Files.readAllBytes(snapshot.getKey()));
    }

    private static void verify(SourceCraftingRecipe recipe,List<ItemStack> grid,boolean valid,int id) {
        var snapshot = grid.stream().map(ItemStack::copy).toList();
        var input = CraftingInput.of(3,3,grid);
        assertEquals(valid,recipe.matches(input,null));
        var result = recipe.assemble(input,REG);
        if (valid) assertTrue(ItemStack.matches(item("machine/laser_chain/"+id),result));
        else assertTrue(result.isEmpty());
        assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
        for (int slot=0;slot<grid.size();slot++) assertTrue(ItemStack.matches(snapshot.get(slot),grid.get(slot)));
    }
    private static List<ItemStack> replace(List<ItemStack> base,int slot,ItemStack replacement) {
        var result = new ArrayList<>(base.stream().map(ItemStack::copy).toList());
        result.set(slot,replacement);
        return result;
    }
    private static ItemStack casing(String material,String form) {
        var stack=MaterialFormStacks.create(MaterialId.gt6Modern(material),form,1);
        assertFalse(stack.isEmpty());
        return stack;
    }
    private static ItemStack tech(int id) { return item("standalone_multi_item_technological_"+id); }
    private static ItemStack item(String key) {
        var id=ResourceLocation.parse("gt6modern:"+key);
        var item=BuiltInRegistries.ITEM.get(id);
        assertNotSame(Items.AIR,item);
        assertEquals(id,BuiltInRegistries.ITEM.getKey(item));
        return new ItemStack(item);
    }
}
