// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.junit.jupiter.api.Test;

class UniversalExtenderCraftingRecipeProviderTest {
    private static final RegistryAccess REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final Map<String, List<String>> PATTERNS = Map.of(
        "universal_extender", List.of("XRY", "CMG", "YSX"),
        "universal_bridge", List.of("SYR", "XMX", "CYG"));

    @Test void exactPinnedPatternsCircuitIdentityAndCrossMediaPipes() {
        var recipes = UniversalExtenderCraftingRecipeProvider.recipes();
        assertEquals(PATTERNS.keySet(), recipes.keySet());
        recipes.forEach((name, json) -> {
            var recipe = parse(json);
            assertEquals(PATTERNS.get(name), recipe.pattern());
            assertFalse(recipe.mirrored());
            assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", recipe.source().get("legacyPath"));
            assertEquals(name.equals("universal_extender") ? "1960" : "1975", recipe.source().get("legacyLines"));
            assertEquals(Set.of("X", "R", "Y", "C", "M", "G", "S"), json.getAsJsonObject("key").keySet());
            assertEquals("gt6modern:transport/fluid_pipe/26162", itemBinding(json, "X"));
            assertEquals("gt6modern:transport/item_pipe/25202", itemBinding(json, "Y"));
            assertEquals("gt6modern:standalone_multi_item_technological_30303", itemBinding(json, "C"));
            var input = input(name);
            assertTrue(recipe.matches(input, null));
            var output = recipe.assemble(input, REGISTRIES);
            assertEquals(1, output.getCount());
            assertEquals("gt6modern:machine/placeable/" + (name.equals("universal_extender") ? "30255" : "30755"),
                BuiltInRegistries.ITEM.getKey(output.getItem()).toString());
            assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty));
        });
    }

    @Test void everyMissingInputWrongTierWrongPipeAndMaterialAreRejected() {
        UniversalExtenderCraftingRecipeProvider.recipes().forEach((name, json) -> {
            var recipe = parse(json);
            String symbols = String.join("", PATTERNS.get(name));
            for (int slot = 0; slot < 9; slot++) {
                var missing = slots(name); missing.set(slot, ItemStack.EMPTY);
                assertFalse(recipe.matches(CraftingInput.of(3, 3, missing), null));
                var wrong = slots(name);
                wrong.set(slot, switch (symbols.charAt(slot)) {
                    case 'C' -> stack("gt6modern:standalone_multi_item_technological_30302");
                    case 'X' -> stack("gt6modern:transport/fluid_pipe/26142");
                    case 'Y' -> stack("gt6modern:transport/item_pipe/25102");
                    default -> MaterialFormStacks.create(MaterialId.gt6Modern("steel"), form(symbols.charAt(slot)), 1);
                });
                assertFalse(recipe.matches(CraftingInput.of(3, 3, wrong), null), name + " wrong slot=" + slot);
            }
            var mirror = slots(name);
            for (int row = 0; row < 3; row++) {
                var left = mirror.get(row * 3); mirror.set(row * 3, mirror.get(row * 3 + 2)); mirror.set(row * 3 + 2, left);
            }
            assertFalse(recipe.matches(CraftingInput.of(3, 3, mirror), null));
        });
    }

    private static String itemBinding(JsonObject json, String key) {
        return json.getAsJsonObject("key").getAsJsonObject(key).getAsJsonObject("ingredient").get("item").getAsString();
    }
    private static SourceCraftingRecipe parse(JsonObject json) {
        return new SourceCraftingRecipe.Serializer().codec().codec().parse(REGISTRIES.createSerializationContext(JsonOps.INSTANCE), json).getOrThrow();
    }
    private static CraftingInput input(String name) { return CraftingInput.of(3, 3, slots(name)); }
    private static List<ItemStack> slots(String name) {
        List<ItemStack> result = new ArrayList<>();
        for (char symbol : String.join("", PATTERNS.get(name)).toCharArray()) result.add(switch (symbol) {
            case 'X' -> stack("gt6modern:transport/fluid_pipe/26162");
            case 'Y' -> stack("gt6modern:transport/item_pipe/25202");
            case 'C' -> stack("gt6modern:standalone_multi_item_technological_30303");
            default -> MaterialFormStacks.create(MaterialId.gt6Modern("stainless_steel"), form(symbol), 1);
        });
        return result;
    }
    private static String form(char symbol) { return switch (symbol) {
        case 'M' -> "casing_machine_quadruple"; case 'S' -> "spring"; case 'G' -> "gear_gt"; case 'R' -> "rotor";
        default -> throw new IllegalArgumentException("Not a form: " + symbol);
    }; }
    private static ItemStack stack(String id) {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        assertNotEquals(Items.AIR, item, id); return new ItemStack(item);
    }
}
