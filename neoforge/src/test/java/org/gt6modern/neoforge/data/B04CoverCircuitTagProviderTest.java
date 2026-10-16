// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class B04CoverCircuitTagProviderTest {
    @Test void lowerTagsComposeWithExistingB01WithoutOverwritingIt(@TempDir Path temp) throws Exception {
        var output = new PackOutput(temp);
        new B01WorldResourceRecipeProvider(output).run(CachedOutput.NO_CACHE).join();
        Path root = temp.resolve("data/gt6modern/tags/item");
        var upper = new java.util.HashMap<String, String>();
        for (int tier = 6; tier <= 8; tier++) upper.put("circuit" + tier,
            Files.readString(root.resolve("circuit" + tier + ".json")));
        new B04CoverCircuitTagProvider(output).run(CachedOutput.NO_CACHE).join();
        assertEquals(Set.of("circuit0", "circuit1", "circuit2", "circuit3", "circuit4", "circuit5"),
            B04CoverCircuitTagProvider.tags().keySet());
        for (var entry : upper.entrySet()) assertEquals(entry.getValue(),
            Files.readString(root.resolve(entry.getKey() + ".json")));
        for (int tier = 0; tier <= 6; tier++) {
            Set<String> accepted = resolve(root, tier);
            assertEquals(IntStream.rangeClosed(Math.max(1, tier), 6)
                .mapToObj(i -> "gt6modern:standalone_multi_item_technological_" + (30300 + i))
                .collect(Collectors.toSet()), accepted);
            for (String id : accepted) assertFalse(new ItemStack(
                BuiltInRegistries.ITEM.get(ResourceLocation.parse(id))).isEmpty(), id);
        }
        assertTrue(resolve(root, 7).isEmpty());
        assertTrue(resolve(root, 8).isEmpty());
        assertFalse(Files.exists(root.resolve("circuit9.json")));
    }

    @Test void officialDatapackContainsLowerTagsAndAllSupportedConsumerRecipes() throws Exception {
        for (var tag : B04CoverCircuitTagProvider.tags().entrySet())
            assertEquals(tag.getValue(), resource("tags/item/" + tag.getKey()));
        for (var recipe : RobotArmCoverCraftingRecipeProvider.nativeCircuitRecipes().entrySet())
            assertEquals(recipe.getValue(), resource("recipe/b04/robot_arm_cover/" + recipe.getKey()));
        for (var recipe : RetrieverCoverCraftingRecipeProvider.recipes().entrySet())
            assertEquals(recipe.getValue(), resource("recipe/b04/retriever_cover/" + recipe.getKey()));
        for (int meta = 12087; meta <= 12089; meta++) assertNull(getClass().getResource(
            "/data/gt6modern/recipe/b04/robot_arm_cover/" + meta + ".json"));
    }

    private static Set<String> resolve(Path root, int tier) throws Exception {
        JsonObject tag = JsonParser.parseString(Files.readString(root.resolve("circuit" + tier + ".json"))).getAsJsonObject();
        Set<String> accepted = new HashSet<>();
        for (var value : tag.getAsJsonArray("values")) {
            String id = value.getAsString();
            if (id.startsWith("#gt6modern:circuit")) accepted.addAll(resolve(root,
                Integer.parseInt(id.substring("#gt6modern:circuit".length()))));
            else accepted.add(id);
        }
        return accepted;
    }

    private JsonObject resource(String path) throws Exception {
        try (var stream = getClass().getResourceAsStream("/data/gt6modern/" + path + ".json")) {
            assertNotNull(stream, "Run official datagen before testing packaged acquisition: " + path);
            return JsonParser.parseString(new String(stream.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
