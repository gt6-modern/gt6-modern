// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

/** Saved raw-alias dust_small packing through the shared alias read boundary. */
class HandlerAliasDustPackingTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final HandlerMaterialConversionRecipe RECIPE =
        new HandlerMaterialConversionRecipe(CraftingBookCategory.MISC);

    @Test
    void fourSavedAliasSmallDustPacksForAllThree() {
        assertPack("calcium_carbonate", "calcite");
        assertPack("manganese_dioxide", "pyrolusite");
        assertPack("osmium", "osmium_elemental");
    }

    @Test
    void mixedSavedAliasAndCanonicalSmallDustPacksForAllThree() {
        assertMixed("calcium_carbonate", "calcite");
        assertMixed("manganese_dioxide", "pyrolusite");
        assertMixed("osmium", "osmium_elemental");
    }

    @Test
    void malformedMissingUnknownUnsupportedSmallDustDoNotPack() {
        assertNoMatch("not namespaced");
        assertMissingNoMatch();
        assertNoMatch("othermod:osmium");
        assertNoMatch("gt6modern:not_a_material");
        assertNoMatch(MaterialId.gt6Modern("water").toString());
    }

    private static void assertPack(String runtimeAlias, String canonical) {
        String storedAlias = MaterialId.gt6Modern(runtimeAlias).toString();
        String storedCanonical = MaterialId.gt6Modern(canonical).toString();
        ItemStack[] grid = new ItemStack[4];
        for (int i = 0; i < grid.length; i++) grid[i] = savedAliasSmallDust(runtimeAlias);
        ItemStack[] before = copyGrid(grid);
        CraftingInput input = CraftingInput.of(2, 2, List.of(grid));
        var match = HandlerMaterialConversionRecipe.findMatch(input).orElseThrow();
        assertEquals(602, match.sourceLine());
        assertEquals(MaterialId.gt6Modern(canonical), match.materialId());
        assertEquals("dust", match.outputForm());
        assertEquals(1, match.outputCount());
        assertTrue(RECIPE.matches(input, null));
        ItemStack output = RECIPE.assemble(input, null);
        assertEquals(1, output.getCount());
        assertEquals(MaterialId.gt6Modern(canonical), MaterialFormStacks.material(output));
        for (int i = 0; i < before.length; i++) {
            assertEquals(1, input.getItem(i).getCount());
            assertEquals(storedAlias, input.getItem(i).get(Gt6DataComponents.MATERIAL_ID.get()));
            assertStackDataUnchanged(before[i], input.getItem(i));
        }
    }

    private static void assertMixed(String runtimeAlias, String canonical) {
        String storedAlias = MaterialId.gt6Modern(runtimeAlias).toString();
        String storedCanonical = MaterialId.gt6Modern(canonical).toString();
        ItemStack[] grid = new ItemStack[] {
            savedAliasSmallDust(runtimeAlias),
            canonicalSmallDust(canonical),
            canonicalSmallDust(canonical),
            savedAliasSmallDust(runtimeAlias)
        };
        ItemStack[] before = copyGrid(grid);
        CraftingInput input = CraftingInput.of(2, 2, List.of(grid));
        var match = HandlerMaterialConversionRecipe.findMatch(input).orElseThrow();
        assertEquals(602, match.sourceLine());
        assertEquals(MaterialId.gt6Modern(canonical), match.materialId());
        assertEquals("dust", match.outputForm());
        assertEquals(1, match.outputCount());
        assertTrue(RECIPE.matches(input, null));
        ItemStack output = RECIPE.assemble(input, null);
        assertEquals(1, output.getCount());
        assertEquals(MaterialId.gt6Modern(canonical), MaterialFormStacks.material(output));
        for (int i = 0; i < before.length; i++) {
            assertEquals(1, input.getItem(i).getCount());
            assertStackDataUnchanged(before[i], input.getItem(i));
        }
        assertEquals(storedAlias, input.getItem(0).get(Gt6DataComponents.MATERIAL_ID.get()));
        assertEquals(storedCanonical, input.getItem(1).get(Gt6DataComponents.MATERIAL_ID.get()));
        assertEquals(storedCanonical, input.getItem(2).get(Gt6DataComponents.MATERIAL_ID.get()));
        assertEquals(storedAlias, input.getItem(3).get(Gt6DataComponents.MATERIAL_ID.get()));
    }

    private static void assertNoMatch(String storedMaterial) {
        ItemStack[] grid = new ItemStack[4];
        for (int i = 0; i < grid.length; i++) {
            ItemStack stack = validSmallDust();
            stack.set(Gt6DataComponents.MATERIAL_ID.get(), storedMaterial);
            grid[i] = stack;
        }
        CraftingInput input = CraftingInput.of(2, 2, List.of(grid));
        assertTrue(HandlerMaterialConversionRecipe.findMatch(input).isEmpty());
    }

    private static void assertMissingNoMatch() {
        ItemStack[] grid = new ItemStack[4];
        for (int i = 0; i < grid.length; i++) {
            ItemStack stack = validSmallDust();
            stack.remove(Gt6DataComponents.MATERIAL_ID.get());
            grid[i] = stack;
        }
        CraftingInput input = CraftingInput.of(2, 2, List.of(grid));
        assertTrue(HandlerMaterialConversionRecipe.findMatch(input).isEmpty());
    }

    private static ItemStack validSmallDust() {
        return MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "dust_small", 1);
    }

    private static ItemStack savedAliasSmallDust(String runtimeAlias) {
        ItemStack stack = MaterialFormStacks.create(MaterialId.gt6Modern(runtimeAlias), "dust_small", 1);
        stack.set(Gt6DataComponents.MATERIAL_ID.get(), MaterialId.gt6Modern(runtimeAlias).toString());
        return saveAndReload(stack);
    }

    private static ItemStack canonicalSmallDust(String canonical) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(canonical), "dust_small", 1);
    }

    private static ItemStack[] copyGrid(ItemStack[] grid) {
        ItemStack[] copies = new ItemStack[grid.length];
        for (int i = 0; i < grid.length; i++) copies[i] = grid[i].copy();
        return copies;
    }

    private static void assertStackDataUnchanged(ItemStack expected, ItemStack actual) {
        assertEquals(expected.getCount(), actual.getCount());
        assertEquals(expected.get(Gt6DataComponents.MATERIAL_ID.get()),
            actual.get(Gt6DataComponents.MATERIAL_ID.get()));
    }

    private static ItemStack saveAndReload(ItemStack source) {
        net.minecraft.nbt.Tag saved = source.save((HolderLookup.Provider) REGISTRIES);
        ItemStack reloaded = ItemStack.parse((HolderLookup.Provider) REGISTRIES, saved).orElseThrow();
        return reloaded;
    }
}
