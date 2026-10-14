// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Set;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.junit.jupiter.api.Test;

class BookshelfCraftingRecipeProviderTest {
    @Test
    void sixRecipesPreserveSourceShapeToolsAndExactPlankIdentity() {
        var recipes = BookshelfCraftingRecipeProvider.recipes();
        var woods = List.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak");
        assertEquals(Set.copyOf(woods), recipes.keySet());
        for (int i = 0; i < woods.size(); i++) {
            String wood = woods.get(i);
            var json = recipes.get(wood);
            assertEquals("gt6modern:source_crafting", json.get("type").getAsString());
            assertFalse(json.get("mirrored").getAsBoolean());
            var recipe = new SourceCraftingRecipe.Serializer().codec().codec()
                .parse(net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(
                    net.minecraft.core.registries.BuiltInRegistries.REGISTRY).createSerializationContext(JsonOps.INSTANCE),json).getOrThrow();
            assertEquals(List.of("PPP", "sfr", "PPP"), recipe.pattern());
            var key = json.getAsJsonObject("key");
            assertEquals(Set.of("P","s","f","r"),key.keySet());
            assertEquals("minecraft:" + wood + "_planks", key.getAsJsonObject("P")
                .getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("craftingToolSaw", key.getAsJsonObject("s").get("tool").getAsString());
            assertEquals("craftingToolFile", key.getAsJsonObject("f").get("tool").getAsString());
            assertEquals("craftingToolSoftHammer", key.getAsJsonObject("r").get("tool").getAsString());
            assertEquals("gt6modern:machine/storage_item/" + (i == 0 ? "7000226" : Integer.toString(7000+i)),
                json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());
            assertEquals("181",recipe.source().get("legacyLines"));
            assertEquals("aRegistry.add",recipe.source().get("legacySymbol"));
        }
    }
}
