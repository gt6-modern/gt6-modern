// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import org.gt6modern.core.machine.NativeWoodStorageVariant;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.junit.jupiter.api.Test;

class NativeWoodStorageCraftingRecipeTest {
    @Test void allThirtyFourRecipesKeepSourceLinesShapesAndExactRegisteredComponentIngredients() {
        var names = Arrays.stream(NativeWoodStorageVariant.values()).map(NativeWoodStorageVariant::woodName).collect(Collectors.toSet());
        for (boolean shelf : new boolean[]{true, false}) {
            var recipes = shelf ? BookshelfCraftingRecipeProvider.nativeRecipes() : BottleCrateCraftingRecipeProvider.nativeRecipes();
            assertEquals(names, recipes.keySet());
            for (var wood : NativeWoodStorageVariant.values()) {
                var json = recipes.get(wood.woodName()); var recipe = parse(json);
                assertFalse(recipe.mirrored()); assertEquals(shelf ? List.of("PPP", "sfr", "PPP") : List.of("sfr", "PGP", "BPB"), recipe.pattern());
                assertEquals(Integer.toString(shelf ? wood.bookshelfSourceLine() : 184), recipe.source().get("legacyLines"));
                assertEquals("source/" + NativeWoodStorageVariant.SOURCE_PATH + "#L" + (shelf ? wood.bookshelfSourceLine() : 184)
                    + "#aRegistry.add@3703e40308c8c030763fd6297dea8b210d2a77b1", recipe.source().get("sourceEntryKey"));
                assertEquals(item(wood.id(shelf).toString()).getItem(), recipe.result().getItem()); assertEquals(1, recipe.result().getCount());
                assertEquals("craftingToolSaw", recipe.key().get("s").tool().orElseThrow());
                assertEquals("craftingToolFile", recipe.key().get("f").tool().orElseThrow());
                assertEquals("craftingToolSoftHammer", recipe.key().get("r").tool().orElseThrow());
                var binding = recipe.key().get("P"); ItemStack valid = plank(wood);
                assertTrue(binding.test(valid), wood.woodName());
                valid.set(DataComponents.CUSTOM_NAME, Component.literal("Unrelated component retained")); assertTrue(binding.test(valid));
                for (var other : NativeWoodStorageVariant.values()) if (other != wood) assertFalse(binding.test(plank(other)), wood + " vs " + other);
                assertFalse(binding.test(new ItemStack(Items.OAK_PLANKS)));
                ItemStack forged = new ItemStack(Items.STICK);
                forged.set(DataComponents.BLOCK_STATE, new BlockItemStateProperties(Map.of("variant", Integer.toString(wood.plankVariant()))));
                assertFalse(binding.test(forged));
                ItemStack fireproof = item("gt6modern:" + (wood == NativeWoodStorageVariant.BLUE_SPRUCE ? "planks2_fireproof" : "planks_fireproof"));
                fireproof.set(DataComponents.BLOCK_STATE, new BlockItemStateProperties(Map.of("variant", Integer.toString(wood.plankVariant()))));
                assertFalse(binding.test(fireproof));
                if (wood != NativeWoodStorageVariant.BLUE_SPRUCE) {
                    assertFalse(binding.test(item("gt6modern:planks")), "variant0 must also require the component");
                    assertFalse(json.getAsJsonObject("key").getAsJsonObject("P").getAsJsonObject("ingredient").get("strict").getAsBoolean());
                }
            }
        }
    }

    @Test void crateReusesAllExistingWoodBoltsAndFourGlueContainersWithoutChangingVanillaRecipes() {
        var original = BottleCrateCraftingRecipeProvider.recipes().get("oak").getAsJsonObject("key");
        assertEquals(6, BookshelfCraftingRecipeProvider.recipes().size()); assertEquals(6, BottleCrateCraftingRecipeProvider.recipes().size());
        assertEquals(124, original.getAsJsonObject("B").getAsJsonArray("ingredient").size());
        Set<String> glueIds = Set.of("gt6modern:standalone_multi_item_bottles_2200", "gt6modern:standalone_multi_item_bottles_32766", "gt6modern:glue_bucket", "gt6modern:slime_bucket");
        for (var json : BottleCrateCraftingRecipeProvider.nativeRecipes().values()) {
            var keys = json.getAsJsonObject("key"); var recipe = parse(json);
            assertEquals(original.get("B"), keys.get("B")); assertEquals(original.get("G"), keys.get("G"));
            assertEquals(glueIds, keys.getAsJsonObject("G").getAsJsonArray("ingredient").asList().stream()
                .map(value -> value.getAsJsonObject().get("item").getAsString()).collect(Collectors.toSet()));
            for (String glue : glueIds) {
                var stack = item(glue); assertTrue(recipe.key().get("G").test(stack));
                assertEquals(glue.endsWith("_bucket") ? Items.BUCKET : Items.GLASS_BOTTLE, stack.getCraftingRemainingItem().getItem());
            }
            assertFalse(recipe.key().get("G").test(new ItemStack(Items.SLIME_BALL)));
            assertFalse(recipe.key().get("B").test(new ItemStack(Items.STICK)));
            for (String material : List.of("plastic", "iron")) {
                var bolt = org.gt6modern.neoforge.item.MaterialFormStacks.create(org.gt6modern.core.material.MaterialId.gt6Modern(material), "bolt", 1);
                assertFalse(recipe.key().get("B").test(bolt));
            }
        }
    }

    private static SourceCraftingRecipe parse(JsonObject json) {
        return new SourceCraftingRecipe.Serializer().codec().codec().parse(
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY).createSerializationContext(JsonOps.INSTANCE), json).getOrThrow();
    }
    private static ItemStack item(String id) {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id))); assertFalse(stack.isEmpty(), id); return stack;
    }
    private static ItemStack plank(NativeWoodStorageVariant wood) {
        ItemStack stack = item(wood.planksId().toString());
        if (wood != NativeWoodStorageVariant.BLUE_SPRUCE) stack.set(DataComponents.BLOCK_STATE,
            new BlockItemStateProperties(Map.of("variant", Integer.toString(wood.plankVariant()))));
        return stack;
    }
}
