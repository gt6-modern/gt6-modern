// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.data.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class B03BrickBurningBoxRecipeProviderTest {
    @Test void brick1199RecipeUsesActualInputsAndStableBytes(@TempDir Path root) throws Exception {
        var provider = new B02ToolManufacturingRecipeProvider(new PackOutput(root));
        provider.run(CachedOutput.NO_CACHE).join();
        var file = root.resolve("data/gt6modern/recipe/b03/brick_burning_box_1199.json");
        assertTrue(Files.isRegularFile(file));
        var bytes=Files.readString(file);var recipe=JsonParser.parseString(bytes).getAsJsonObject();
        assertEquals(List.of("BBB","BBB","BFB"),recipe.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
        assertFalse(recipe.get("mirrored").getAsBoolean());
        assertEquals("gt6modern:machine/burning_box_generator/1199",recipe.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1,recipe.getAsJsonObject("result").get("count").getAsInt());
        assertEquals("519",recipe.getAsJsonObject("source").get("legacyLines").getAsString());
        var keys=recipe.getAsJsonObject("key");assertEquals(Set.of("B","F"),keys.keySet());
        assertEquals("minecraft:brick",keys.getAsJsonObject("B").getAsJsonObject("ingredient").get("item").getAsString());
        assertEquals(Set.of("minecraft:flint_and_steel","minecraft:fire_charge"),keys.getAsJsonObject("F").getAsJsonArray("ingredient").asList().stream().map(x->x.getAsJsonObject().get("item").getAsString()).collect(java.util.stream.Collectors.toSet()));
        provider.run(CachedOutput.NO_CACHE).join();assertEquals(bytes,Files.readString(file));
    }
}
