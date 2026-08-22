// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.StarterMaterials;
import org.junit.jupiter.api.Test;

class ProcessingRecipeTest {
    private static final MaterialFormStack IRON_ORE = new MaterialFormStack(
        new MaterialFormVariant(StarterMaterials.IRON, StarterMaterialForms.ORE),
        1
    );
    private static final MaterialFormStack IRON_DUST = new MaterialFormStack(
        new MaterialFormVariant(StarterMaterials.IRON, StarterMaterialForms.DUST),
        2
    );
    private static final MaterialFormVariant COPPER_ORE_VARIANT = new MaterialFormVariant(
        StarterMaterials.COPPER, StarterMaterialForms.ORE
    );

    @Test
    void representsTheInspectedCrusherRecipeWithoutMinecraftTypes() {
        ProcessingRecipe recipe = recipe(List.of(IRON_DUST), 384, 16);

        assertEquals(RecipeId.gt6Modern("crusher/iron_ore"), recipe.id());
        assertEquals(StarterRecipeMaps.CRUSHER, recipe.recipeMapId());
        assertEquals(IRON_ORE, recipe.input());
        assertEquals(List.of(IRON_DUST), recipe.outputs());
        assertEquals(384, recipe.durationTicks());
        assertEquals(16, recipe.requiredPower().unitsPerTick());
    }

    @Test
    void defensivelyCopiesOutputs() {
        List<MaterialFormStack> outputs = new ArrayList<>();
        outputs.add(IRON_DUST);

        ProcessingRecipe recipe = recipe(outputs, 384, 16);
        outputs.clear();

        assertEquals(List.of(IRON_DUST), recipe.outputs());
        assertThrows(UnsupportedOperationException.class, () -> recipe.outputs().clear());
    }

    @Test
    void rejectsMalformedRecipes() {
        assertThrows(NullPointerException.class, () -> new ProcessingRecipe(
            null, StarterRecipeMaps.CRUSHER, IRON_ORE, List.of(IRON_DUST), 384,
            new KineticPowerRequirement(16)
        ));
        assertThrows(IllegalArgumentException.class, () -> recipe(List.of(), 384, 16));
        assertThrows(NullPointerException.class, () -> recipe(null, 384, 16));
        assertThrows(IllegalArgumentException.class, () -> recipe(List.of(IRON_DUST), 0, 16));
        // Zero power is legal since T127F batch D2 (legacy mEUt = 0 rows); negative is not.
        recipe(List.of(IRON_DUST), 384, 0);
        assertThrows(IllegalArgumentException.class, () -> recipe(List.of(IRON_DUST), 384, -1));
    }

    @Test
    void legacyConstructorKeepsLegacyCompatibleDefaults() {
        ProcessingRecipe recipe = recipe(List.of(IRON_DUST), 384, 16);

        assertEquals(
            List.of(new RecipeItemInput(IRON_ORE.variant(), IRON_ORE.itemCount())),
            recipe.itemInputs()
        );
        assertEquals(List.of(ProcessingRecipe.FULL_CHANCE), recipe.outputChances());
        assertEquals(List.of(), recipe.fluidInputs());
        assertEquals(List.of(), recipe.fluidOutputs());
        assertEquals(StarterEnergyTypes.KINETIC_PUSH, recipe.energy().energyType());
        assertEquals(16, recipe.energy().unitsPerTick());
        assertEquals(ProcessingRecipe.NO_SPECIAL_VALUE, recipe.specialValue());
        assertEquals(RecipeFlags.LEGACY_DEFAULTS, recipe.flags());
        assertEquals(ProcessingRecipe.FULL_CHANCE, recipe.outputChanceBasisPoints(0));
        assertTrue(!recipe.hasChanceOutputs());
    }

    @Test
    void generalizedModelCarriesMultiInputChanceFluidAndSpecialValueSemantics() {
        RecipeItemInput copperTemplate = new RecipeItemInput(COPPER_ORE_VARIANT, 0);
        assertTrue(copperTemplate.isTemplate());
        assertTrue(!copperTemplate.isConsumed());

        ProcessingRecipe recipe = ProcessingRecipe.generalized(
            RecipeId.gt6Modern("crusher/iron_ore"),
            StarterRecipeMaps.CRUSHER,
            List.of(RecipeItemInput.of(IRON_ORE), copperTemplate),
            List.of(IRON_DUST),
            List.of(2500),
            List.of(new FluidVolume(StarterFluids.STEAM, 100)),
            List.of(new FluidVolume(StarterFluids.DISTILLED_WATER, 50)),
            384,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16),
            1500,
            RecipeFlags.LEGACY_DEFAULTS.withNeedsEmptyOutput()
        );

        assertEquals(IRON_ORE, recipe.input());
        assertEquals(2, recipe.itemInputs().size());
        assertEquals(2500, recipe.outputChanceBasisPoints(0));
        assertTrue(recipe.hasChanceOutputs());
        assertEquals(List.of(new FluidVolume(StarterFluids.STEAM, 100)), recipe.fluidInputs());
        assertEquals(
            List.of(new FluidVolume(StarterFluids.DISTILLED_WATER, 50)),
            recipe.fluidOutputs()
        );
        assertEquals(1500, recipe.specialValue());
        assertTrue(recipe.flags().needsEmptyOutput());
        assertTrue(recipe.flags().canBeBuffered());
    }

    @Test
    void unsetChanceBehavesAsGuaranteedLikeLegacy() {
        ProcessingRecipe recipe = ProcessingRecipe.generalized(
            RecipeId.gt6Modern("crusher/iron_ore"),
            StarterRecipeMaps.CRUSHER,
            List.of(RecipeItemInput.of(IRON_ORE)),
            List.of(IRON_DUST),
            List.of(ProcessingRecipe.UNSET_CHANCE),
            List.of(),
            List.of(),
            384,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16),
            ProcessingRecipe.NO_SPECIAL_VALUE,
            RecipeFlags.LEGACY_DEFAULTS
        );

        assertEquals(ProcessingRecipe.FULL_CHANCE, recipe.outputChanceBasisPoints(0));
        assertTrue(!recipe.hasChanceOutputs());
    }

    @Test
    void rejectsMalformedGeneralizedRecipes() {
        EnergyRequirement energy = new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16);
        RecipeItemInput primary = RecipeItemInput.of(IRON_ORE);

        // Template cannot be the primary input.
        assertThrows(IllegalArgumentException.class, () -> ProcessingRecipe.generalized(
            RecipeId.gt6Modern("r"), StarterRecipeMaps.CRUSHER,
            List.of(new RecipeItemInput(IRON_ORE.variant(), 0)), List.of(IRON_DUST),
            List.of(10000), List.of(), List.of(), 384, energy, 0, RecipeFlags.LEGACY_DEFAULTS
        ));
        // Chance out of range and mismatched chance count.
        assertThrows(IllegalArgumentException.class, () -> ProcessingRecipe.generalized(
            RecipeId.gt6Modern("r"), StarterRecipeMaps.CRUSHER,
            List.of(primary), List.of(IRON_DUST), List.of(10001),
            List.of(), List.of(), 384, energy, 0, RecipeFlags.LEGACY_DEFAULTS
        ));
        assertThrows(IllegalArgumentException.class, () -> ProcessingRecipe.generalized(
            RecipeId.gt6Modern("r"), StarterRecipeMaps.CRUSHER,
            List.of(primary), List.of(IRON_DUST), List.of(),
            List.of(), List.of(), 384, energy, 0, RecipeFlags.LEGACY_DEFAULTS
        ));
        // Duplicate item input variants.
        assertThrows(IllegalArgumentException.class, () -> ProcessingRecipe.generalized(
            RecipeId.gt6Modern("r"), StarterRecipeMaps.CRUSHER,
            List.of(primary, RecipeItemInput.of(IRON_ORE)), List.of(IRON_DUST),
            List.of(10000), List.of(), List.of(), 384, energy, 0, RecipeFlags.LEGACY_DEFAULTS
        ));
        // Duplicate fluid input identity.
        assertThrows(IllegalArgumentException.class, () -> ProcessingRecipe.generalized(
            RecipeId.gt6Modern("r"), StarterRecipeMaps.CRUSHER,
            List.of(primary), List.of(IRON_DUST), List.of(10000),
            List.of(new FluidVolume(StarterFluids.STEAM, 1), new FluidVolume(StarterFluids.STEAM, 2)),
            List.of(), 384, energy, 0, RecipeFlags.LEGACY_DEFAULTS
        ));
        // Negative special value.
        assertThrows(IllegalArgumentException.class, () -> ProcessingRecipe.generalized(
            RecipeId.gt6Modern("r"), StarterRecipeMaps.CRUSHER,
            List.of(primary), List.of(IRON_DUST), List.of(10000),
            List.of(), List.of(), 384, energy, -1, RecipeFlags.LEGACY_DEFAULTS
        ));
    }

    @Test
    void energyRateMustMatchLegacyKineticAlias() {
        RecipeItemInput primary = RecipeItemInput.of(IRON_ORE);
        assertThrows(IllegalArgumentException.class, () -> new ProcessingRecipe(
            RecipeId.gt6Modern("r"),
            StarterRecipeMaps.CRUSHER,
            IRON_ORE,
            List.of(IRON_DUST),
            384,
            new KineticPowerRequirement(16),
            List.of(primary),
            List.of(10000),
            List.of(),
            List.of(),
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 32),
            0,
            RecipeFlags.LEGACY_DEFAULTS
        ));
    }

    private static ProcessingRecipe recipe(
        List<MaterialFormStack> outputs,
        long duration,
        long kineticPower
    ) {
        return new ProcessingRecipe(
            RecipeId.gt6Modern("crusher/iron_ore"),
            StarterRecipeMaps.CRUSHER,
            IRON_ORE,
            outputs,
            duration,
            new KineticPowerRequirement(kineticPower)
        );
    }
}
