// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.neoforge.registration.RegistryNames;
import org.junit.jupiter.api.Test;

/** Runtime parity checks for the non-ambiguous AdvancedCraftingXToY slice. */
class HandlerMaterialConversionRecipeTest {
    private final HandlerMaterialConversionRecipe recipe =
        new HandlerMaterialConversionRecipe(CraftingBookCategory.MISC);

    @Test
    void twoCopperIngotsProduceThreeCopperBilletsFromLegacyLine580() {
        CraftingInput input = input(
            stack("copper", "ingot"),
            stack("copper", "ingot")
        );

        var match = HandlerMaterialConversionRecipe.findMatch(input).orElseThrow();
        assertEquals(580, match.sourceLine());
        assertEquals(MaterialId.gt6Modern("copper"), match.materialId());
        assertEquals("billet", match.outputForm());
        assertEquals(3, match.outputCount());
        assertTrue(recipe.matches(input, null));

        ItemStack output = recipe.assemble(input, null);
        assertEquals(3, output.getCount());
        assertEquals(MaterialId.gt6Modern("copper"), MaterialFormStacks.material(output));
    }

    @Test
    void twoRegisteredStarterCopperIngotsAlsoProduceThreeCopperBillets() {
        ItemStack copperIngot = new ItemStack(Gt6Items.materialFormItems().get(
            RegistryNames.materialFormItem(new MaterialFormVariant(
                StarterMaterials.COPPER, StarterMaterialForms.INGOT
            ))
        ).get());
        CraftingInput input = input(copperIngot.copy(), copperIngot.copy());

        var match = HandlerMaterialConversionRecipe.findMatch(input).orElseThrow();
        assertEquals(580, match.sourceLine());
        assertEquals(MaterialId.gt6Modern("copper"), match.materialId());
        ItemStack output = recipe.assemble(input, null);
        assertEquals(3, output.getCount());
        assertEquals(MaterialId.gt6Modern("copper"), MaterialFormStacks.material(output));
    }

    @Test
    void forgedComponentCannotTurnAnUnsupportedInputFormIntoABilletRecipe() {
        ItemStack forgedIronIngot = stack("copper", "ingot");
        forgedIronIngot.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:iron");
        assertTrue(org.gt6modern.core.content.CompleteContentCatalog.loadDefault()
            .supports(MaterialId.gt6Modern("iron"), "billet"));
        assertFalse(org.gt6modern.core.content.CompleteContentCatalog.loadDefault()
            .supports(MaterialId.gt6Modern("iron"), "ingot"));

        CraftingInput input = input(forgedIronIngot.copy(), forgedIronIngot.copy());
        assertFalse(recipe.matches(input, null));
        assertTrue(recipe.assemble(input, null).isEmpty());
    }

    @Test
    void nineTinIngotsProduceOneMaterialBearingBlockFromLegacyLine587() {
        ItemStack[] ingredients = new ItemStack[9];
        java.util.Arrays.setAll(ingredients, ignored -> stack("tin", "ingot"));
        CraftingInput input = input(ingredients);

        var match = HandlerMaterialConversionRecipe.findMatch(input).orElseThrow();
        assertEquals(587, match.sourceLine());
        assertEquals("block_ingot", match.outputForm());
        ItemStack output = recipe.assemble(input, null);
        assertEquals(1, output.getCount());
        assertEquals(MaterialId.gt6Modern("tin"), MaterialFormStacks.material(output));
    }

    @Test
    void divisibleWireFamilyUsesThePinnedLessThanTenPackingBound() {
        ItemStack[] ingredients = new ItemStack[8];
        java.util.Arrays.setAll(ingredients, ignored -> stack("annealed_copper", "wire_gt01"));
        CraftingInput input = input(ingredients);

        var match = HandlerMaterialConversionRecipe.findMatch(input).orElseThrow();
        assertEquals(624, match.sourceLine());
        assertEquals("wire_gt08", match.outputForm());
        assertEquals(1, match.outputCount());
        assertEquals(MaterialId.gt6Modern("annealed_copper"), MaterialFormStacks.material(recipe.assemble(input, null)));
    }

    @Test
    void mismatchedMaterialsAndAuditOnlyOneToYRulesFailClosed() {
        assertFalse(recipe.matches(input(
            stack("copper", "ingot"),
            stack("tin", "ingot")
        ), null));
        assertFalse(recipe.matches(input(stack("copper", "ingot")), null));
        assertFalse(recipe.matches(input(new ItemStack(net.minecraft.world.item.Items.STICK)), null));
        assertTrue(recipe.assemble(input(stack("copper", "ingot")), null).isEmpty());
    }

    @Test
    void runtimeSliceContainsOnlyTheThirtyEightXToYSourceRules() {
        assertEquals(38, HandlerMaterialConversionRecipe.runtimeRuleCount());
    }

    private static ItemStack stack(String material, String form) {
        return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, 1);
    }

    private static CraftingInput input(ItemStack... stacks) {
        int width = stacks.length <= 3 ? stacks.length : 3;
        int height = (stacks.length + width - 1) / width;
        var grid = new java.util.ArrayList<>(List.of(stacks));
        while (grid.size() < width * height) {
            grid.add(ItemStack.EMPTY);
        }
        return CraftingInput.of(width, height, grid);
    }
}
