// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

final class SourceShapelessRecipeTest {
    @Test
    void matchesEveryIngredientExactlyOnceRegardlessOfSlotOrder() {
        var recipe = new SourceShapelessRecipe(List.of(item(Items.STICK), item(Items.FLINT)),
            new ItemStack(Items.ARROW), provenance());
        assertTrue(recipe.matches(CraftingInput.of(2, 1,
            List.of(new ItemStack(Items.FLINT), new ItemStack(Items.STICK))), null));
        assertFalse(recipe.matches(CraftingInput.of(2, 1,
            List.of(new ItemStack(Items.FLINT), new ItemStack(Items.FLINT))), null));
        assertFalse(recipe.matches(CraftingInput.of(3, 1,
            List.of(new ItemStack(Items.FLINT), new ItemStack(Items.STICK), new ItemStack(Items.STRING))), null));
    }

    @Test
    void jsonAndNetworkRoundTripsPreserveComponentIngredientAndProvenance() {
        ItemStack marked = new ItemStack(Items.STICK);
        marked.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:steel");
        Ingredient componentIngredient = DataComponentIngredient.of(false,
            Gt6DataComponents.MATERIAL_ID, "gt6modern:steel", Items.STICK);
        var recipe = new SourceShapelessRecipe(List.of(
            new SourceCraftingIngredient(Optional.of(componentIngredient), Optional.empty()),
            item(Items.FLINT)
        ), new ItemStack(Items.ARROW, 2), provenance());
        var serializer = new SourceShapelessRecipe.Serializer();
        RegistryAccess registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var registryJson = registries.createSerializationContext(JsonOps.INSTANCE);

        var json = serializer.codec().codec().encodeStart(registryJson, recipe).getOrThrow();
        var jsonRoundTrip = serializer.codec().codec().parse(registryJson, json).getOrThrow();
        assertRoundTrip(jsonRoundTrip, marked);

        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
        serializer.streamCodec().encode(buffer, recipe);
        var networkRoundTrip = serializer.streamCodec().decode(buffer);
        assertRoundTrip(networkRoundTrip, marked);
    }

    @Test
    void returnsUsedActualToolAndOrdinaryCraftingContainerInTheirMatchedSlots() {
        ItemStack knife = knife(5_000);
        var recipe = new SourceShapelessRecipe(List.of(
            new SourceCraftingIngredient(Optional.empty(), Optional.of("craftingToolKnife")),
            item(Items.WATER_BUCKET)
        ), new ItemStack(Items.STICK), provenance());
        CraftingInput input = CraftingInput.of(2, 1,
            List.of(new ItemStack(Items.WATER_BUCKET), knife));

        assertTrue(recipe.matches(input, null));
        var remaining = recipe.getRemainingItems(input);
        assertEquals(Items.BUCKET, remaining.get(0).getItem());
        assertEquals(5_100, ToolItemStateAdapter.read(remaining.get(1)).orElseThrow().damage());
        assertEquals(5_000, ToolItemStateAdapter.read(knife).orElseThrow().damage(),
            "preparing the tool remainder must not mutate the crafting input");
    }

    private static void assertRoundTrip(SourceShapelessRecipe recipe, ItemStack marked) {
        assertEquals(provenance(), recipe.source());
        assertEquals(4, recipe.source().size());
        assertEquals(Items.ARROW, recipe.result().getItem());
        assertEquals(2, recipe.result().getCount());
        var component = recipe.ingredients().get(0).ingredient().orElseThrow();
        assertTrue(component.test(marked));
        assertFalse(component.test(new ItemStack(Items.STICK)));
    }

    private static SourceCraftingIngredient item(net.minecraft.world.item.Item item) {
        return new SourceCraftingIngredient(Optional.of(Ingredient.of(item)), Optional.empty());
    }

    private static ItemStack knife(long damage) {
        ItemStack result = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:standalone_tool_knife")));
        ToolItemStateAdapter.write(result, new ToolItemState(1,
            MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("spruce"),
            100_000, damage, 0, 0, 0, "default"));
        return result;
    }

    private static Map<String, String> provenance() {
        return Map.of("sourceEntryKey", "fixture", "legacyPath", "fixture",
            "legacyLines", "1", "legacySymbol", "CR.shapeless");
    }
}
