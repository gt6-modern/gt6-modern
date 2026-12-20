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

/** Runtime parity checks for the non-ambiguous Handler crafting slice. */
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
    void starterAndCatalogCopperDustFormsUseTheSamePinnedPackingRules() {
        assertCopperDustPacking(StarterMaterialForms.TINY_DUST, "dust_tiny", 9, 601);
        assertCopperDustPacking(StarterMaterialForms.SMALL_DUST, "dust_small", 4, 602);
    }

    private void assertCopperDustPacking(org.gt6modern.core.form.MaterialForm starterForm,
            String catalogForm, int count, int sourceLine) {
        ItemStack starter = new ItemStack(Gt6Items.materialFormItems().get(
            RegistryNames.materialFormItem(new MaterialFormVariant(StarterMaterials.COPPER, starterForm))).get());
        ItemStack[] ingredients = new ItemStack[count];
        for (int i = 0; i < count; i++) ingredients[i] = starter.copy();
        assertPackedCopperDust(input(ingredients), sourceLine);
        ingredients[count - 1] = stack("copper", catalogForm);
        assertPackedCopperDust(input(ingredients), sourceLine);
        ingredients[count - 1] = stack("tin", catalogForm);
        assertFalse(recipe.matches(input(ingredients), null));
    }

    private void assertPackedCopperDust(CraftingInput input, int sourceLine) {
        var match = HandlerMaterialConversionRecipe.findMatch(input).orElseThrow();
        assertEquals(sourceLine, match.sourceLine());
        assertEquals("dust", match.outputForm());
        assertEquals(1, match.outputCount());
        assertTrue(ItemStack.matches(stack("copper", "dust"), recipe.assemble(input, null)));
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
    void componentBackedBilletUnpacksInOneOccupiedSlotAndPreservesMaterial() {
        CraftingInput input = input(
            ItemStack.EMPTY,
            stack("abyssalnite", "billet"),
            ItemStack.EMPTY
        );

        var match = HandlerMaterialConversionRecipe.findMatch(input).orElseThrow();
        assertEquals(562, match.sourceLine());
        assertEquals(MaterialId.gt6Modern("abyssalnite"), match.materialId());
        assertEquals("nugget", match.outputForm());
        assertEquals(6, match.outputCount());
        ItemStack output = recipe.assemble(input, null);
        assertEquals(6, output.getCount());
        assertEquals(MaterialId.gt6Modern("abyssalnite"), MaterialFormStacks.material(output));
    }

    @Test
    void componentBackedGemAndPlateBlocksRoundTripWithoutChangingMaterial() {
        assertRuntimeRoundTrip("alexandrite", "gem", "block_gem", 606, 572);
        assertRuntimeRoundTrip("abyssalnite", "plate", "block_plate", 607, 573);
    }

    @Test
    void componentBackedSingleInputFamiliesKeepExactLegacyRatios() {
        assertUnpacks("abyssal_oat", "dust_tiny", 565, "dust_div72", 8);
        assertUnpacks("abyssal_oat", "dust_small", 566, "dust_div72", 18);
        assertUnpacks("alexandrite", "block_plate_gem", 574, "plate_gem", 9);
    }

    @Test
    void twoOccupiedSlotsAndMixedMaterialsCannotTriggerSingleInputUnpacking() {
        assertFalse(recipe.matches(input(
            stack("alexandrite", "block_gem"),
            stack("alexandrite", "block_gem")
        ), null));
        assertFalse(recipe.matches(input(
            stack("alexandrite", "block_gem"),
            stack("almandine", "block_gem")
        ), null));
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
    void runtimeSliceContainsThirtyEightXToYAndSevenUnambiguousOneToYRules() {
        assertEquals(45, HandlerMaterialConversionRecipe.runtimeRuleCount());
    }

    private void assertUnpacks(
        String material,
        String inputForm,
        int sourceLine,
        String outputForm,
        int outputCount
    ) {
        CraftingInput input = input(stack(material, inputForm));
        var match = HandlerMaterialConversionRecipe.findMatch(input).orElseThrow();
        assertEquals(sourceLine, match.sourceLine());
        assertEquals(MaterialId.gt6Modern(material), match.materialId());
        assertEquals(outputForm, match.outputForm());
        assertEquals(outputCount, match.outputCount());
        ItemStack output = recipe.assemble(input, null);
        assertEquals(outputCount, output.getCount());
        assertEquals(MaterialId.gt6Modern(material), MaterialFormStacks.material(output));
    }

    private void assertRuntimeRoundTrip(
        String material,
        String smallForm,
        String blockForm,
        int packLine,
        int unpackLine
    ) {
        ItemStack[] ingredients = new ItemStack[9];
        java.util.Arrays.setAll(ingredients, ignored -> stack(material, smallForm));
        CraftingInput packedInput = input(ingredients);
        var packedMatch = HandlerMaterialConversionRecipe.findMatch(packedInput).orElseThrow();
        assertEquals(packLine, packedMatch.sourceLine());
        ItemStack block = recipe.assemble(packedInput, null);
        assertEquals(1, block.getCount());
        assertEquals(MaterialId.gt6Modern(material), MaterialFormStacks.material(block));

        CraftingInput unpackedInput = input(block);
        var unpackedMatch = HandlerMaterialConversionRecipe.findMatch(unpackedInput).orElseThrow();
        assertEquals(unpackLine, unpackedMatch.sourceLine());
        ItemStack unpacked = recipe.assemble(unpackedInput, null);
        assertEquals(9, unpacked.getCount());
        assertEquals(MaterialId.gt6Modern(material), MaterialFormStacks.material(unpacked));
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
