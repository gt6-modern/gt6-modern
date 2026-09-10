// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.core.form.MaterialForm;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.Material;
import org.gt6modern.core.material.StarterMaterials;
import org.junit.jupiter.api.Test;

class RecipeIndexTest {
    private static final RecipeMapId OTHER_MAP = RecipeMapId.gt6Modern("other");

    @Test
    void findsCorrectRecipeWithoutScanningUnrelatedBuckets() {
        ProcessingRecipe iron = recipe("crusher/iron", StarterMaterials.IRON,
            StarterMaterialForms.ORE, 1, 16);
        ProcessingRecipe copper = recipe("crusher/copper", StarterMaterials.COPPER,
            StarterMaterialForms.ORE, 1, 16);
        ProcessingRecipe otherMap = new ProcessingRecipe(
            RecipeId.gt6Modern("other/iron"), OTHER_MAP, iron.input(), iron.outputs(), 32,
            new KineticPowerRequirement(16)
        );
        RecipeIndex index = new RecipeIndex(List.of(copper, otherMap, iron));

        assertEquals(iron, index.find(StarterRecipeMaps.CRUSHER, iron.input(), 16).orElseThrow());
        assertEquals(iron, index.findById(iron.id()).orElseThrow());
        assertTrue(index.findById(RecipeId.gt6Modern("missing")).isEmpty());
        assertEquals(1, index.candidateCount(StarterRecipeMaps.CRUSHER, iron.input()));
        assertEquals(3, index.size());
    }

    @Test
    void rejectsInsufficientItemsOrPower() {
        ProcessingRecipe recipe = recipe("crusher/two_iron", StarterMaterials.IRON,
            StarterMaterialForms.ORE, 2, 16);
        RecipeIndex index = new RecipeIndex(List.of(recipe));

        assertTrue(index.find(StarterRecipeMaps.CRUSHER,
            stack(StarterMaterials.IRON, StarterMaterialForms.ORE, 1), 16).isEmpty());
        assertTrue(index.find(StarterRecipeMaps.CRUSHER,
            stack(StarterMaterials.IRON, StarterMaterialForms.ORE, 2), 15).isEmpty());
        assertEquals(recipe, index.find(StarterRecipeMaps.CRUSHER,
            stack(StarterMaterials.IRON, StarterMaterialForms.ORE, 2), 16).orElseThrow());
        assertThrows(IllegalArgumentException.class, () -> index.find(
            StarterRecipeMaps.CRUSHER, recipe.input(), -1
        ));
    }

    @Test
    void wrongMaterialOrFormDoesNotMatch() {
        ProcessingRecipe ironOre = recipe("crusher/iron", StarterMaterials.IRON,
            StarterMaterialForms.ORE, 1, 16);
        RecipeIndex index = new RecipeIndex(List.of(ironOre));

        assertTrue(index.find(StarterRecipeMaps.CRUSHER,
            stack(StarterMaterials.COPPER, StarterMaterialForms.ORE, 1), 16).isEmpty());
        assertTrue(index.find(StarterRecipeMaps.CRUSHER,
            stack(StarterMaterials.IRON, StarterMaterialForms.CRUSHED, 1), 16).isEmpty());
    }

    @Test
    void equivalentSemanticIdentityMatchesAsACommonTagAdapterWouldProduce() {
        ProcessingRecipe ironOre = recipe("crusher/iron", StarterMaterials.IRON,
            StarterMaterialForms.ORE, 1, 16);
        Material equivalentIron = new Material(
            StarterMaterials.IRON.id(),
            StarterMaterials.IRON.kind(),
            StarterMaterials.IRON.elementStats(),
            StarterMaterials.IRON.thermalProperties(),
            StarterMaterials.IRON.solidColor(),
            StarterMaterials.IRON.tags(),
            StarterMaterials.IRON.components()
        );
        RecipeIndex index = new RecipeIndex(List.of(ironOre));

        MaterialFormStack taggedEquivalent = stack(equivalentIron, StarterMaterialForms.ORE, 1);
        assertEquals(ironOre, index.find(
            StarterRecipeMaps.CRUSHER, taggedEquivalent, 16
        ).orElseThrow());
    }

    @Test
    void ambiguousCandidatesUseLowestStableRecipeId() {
        ProcessingRecipe zRecipe = recipe("crusher/z_variant", StarterMaterials.IRON,
            StarterMaterialForms.ORE, 1, 16);
        ProcessingRecipe aRecipe = recipe("crusher/a_variant", StarterMaterials.IRON,
            StarterMaterialForms.ORE, 1, 16);

        RecipeIndex forward = new RecipeIndex(List.of(zRecipe, aRecipe));
        RecipeIndex reverse = new RecipeIndex(List.of(aRecipe, zRecipe));

        assertEquals(aRecipe, forward.find(
            StarterRecipeMaps.CRUSHER, aRecipe.input(), 16
        ).orElseThrow());
        assertEquals(aRecipe, reverse.find(
            StarterRecipeMaps.CRUSHER, aRecipe.input(), 16
        ).orElseThrow());
    }

    @Test
    void duplicateRecipeIdsAreRejected() {
        ProcessingRecipe recipe = recipe("crusher/iron", StarterMaterials.IRON,
            StarterMaterialForms.ORE, 1, 16);
        IllegalArgumentException failure = assertThrows(
            IllegalArgumentException.class,
            () -> new RecipeIndex(List.of(recipe, recipe))
        );
        assertEquals("Duplicate recipe ID: gt6modern:crusher/iron", failure.getMessage());
    }

    @Test
    void templateInputMatchesWhenPresentButIsNotConsumed() {
        MaterialFormVariant copperOre = new MaterialFormVariant(
            StarterMaterials.COPPER, StarterMaterialForms.ORE
        );
        ProcessingRecipe withTemplate = ProcessingRecipe.generalized(
            RecipeId.gt6Modern("crusher/template"),
            StarterRecipeMaps.CRUSHER,
            List.of(
                new RecipeItemInput(ironOreVariant(), 1),
                new RecipeItemInput(copperOre, 0)
            ),
            List.of(stack(StarterMaterials.IRON, StarterMaterialForms.CRUSHED, 2)),
            List.of(ProcessingRecipe.FULL_CHANCE),
            List.of(),
            List.of(),
            128,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16),
            0,
            RecipeFlags.LEGACY_DEFAULTS
        );
        RecipeIndex index = new RecipeIndex(List.of(withTemplate));

        MaterialFormStack ironOre = stack(StarterMaterials.IRON, StarterMaterialForms.ORE, 1);
        MaterialFormStack oneCopper = stack(StarterMaterials.COPPER, StarterMaterialForms.ORE, 1);
        MaterialFormStack twoCopper = stack(StarterMaterials.COPPER, StarterMaterialForms.ORE, 2);

        // Template absent -> no match even though the consumed input suffices.
        assertTrue(index.find(StarterRecipeMaps.CRUSHER, List.of(ironOre), List.of(), 16).isEmpty());
        // Template present -> match; only one copper is needed for presence, none consumed.
        assertEquals(withTemplate, index.find(
            StarterRecipeMaps.CRUSHER, List.of(ironOre, oneCopper), List.of(), 16
        ).orElseThrow());
        assertEquals(withTemplate, index.find(
            StarterRecipeMaps.CRUSHER, List.of(ironOre, twoCopper), List.of(), 16
        ).orElseThrow());
        // Consumed primary count is locked by the assertEquals above.
    }

    @Test
    void multiConsumedInputsRequireEveryVariant() {
        ProcessingRecipe dual = ProcessingRecipe.generalized(
            RecipeId.gt6Modern("crusher/dual"),
            StarterRecipeMaps.CRUSHER,
            List.of(
                new RecipeItemInput(ironOreVariant(), 1),
                new RecipeItemInput(new MaterialFormVariant(
                    StarterMaterials.COPPER, StarterMaterialForms.ORE), 2)
            ),
            List.of(stack(StarterMaterials.IRON, StarterMaterialForms.CRUSHED, 2)),
            List.of(ProcessingRecipe.FULL_CHANCE),
            List.of(),
            List.of(),
            128,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16),
            0,
            RecipeFlags.LEGACY_DEFAULTS
        );
        RecipeIndex index = new RecipeIndex(List.of(dual));

        MaterialFormStack ironOre = stack(StarterMaterials.IRON, StarterMaterialForms.ORE, 1);
        // Missing copper, or too little copper -> no match.
        assertTrue(index.find(StarterRecipeMaps.CRUSHER, List.of(ironOre), List.of(), 16).isEmpty());
        assertTrue(index.find(
            StarterRecipeMaps.CRUSHER,
            List.of(ironOre, stack(StarterMaterials.COPPER, StarterMaterialForms.ORE, 1)),
            List.of(),
            16
        ).isEmpty());
        // Both inputs sufficient -> match.
        assertEquals(dual, index.find(
            StarterRecipeMaps.CRUSHER,
            List.of(ironOre, stack(StarterMaterials.COPPER, StarterMaterialForms.ORE, 2)),
            List.of(),
            16
        ).orElseThrow());
    }

    @Test
    void fluidInputsGateGeneralizedMatching() {
        ProcessingRecipe steamed = ProcessingRecipe.generalized(
            RecipeId.gt6Modern("crusher/steamed"),
            StarterRecipeMaps.CRUSHER,
            List.of(new RecipeItemInput(ironOreVariant(), 1)),
            List.of(stack(StarterMaterials.IRON, StarterMaterialForms.CRUSHED, 2)),
            List.of(ProcessingRecipe.FULL_CHANCE),
            List.of(new FluidVolume(StarterFluids.STEAM, 100)),
            List.of(new FluidVolume(StarterFluids.DISTILLED_WATER, 50)),
            128,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16),
            0,
            RecipeFlags.LEGACY_DEFAULTS
        );
        RecipeIndex index = new RecipeIndex(List.of(steamed));

        MaterialFormStack ironOre = stack(StarterMaterials.IRON, StarterMaterialForms.ORE, 1);
        // The legacy single-input lookup can never satisfy a fluid-requiring recipe.
        assertTrue(index.find(StarterRecipeMaps.CRUSHER, ironOre, 16).isEmpty());
        // Insufficient fluid -> no match.
        assertTrue(index.find(
            StarterRecipeMaps.CRUSHER, List.of(ironOre),
            List.of(new FluidVolume(StarterFluids.STEAM, 99)), 16
        ).isEmpty());
        // Sufficient fluid -> match.
        assertEquals(steamed, index.find(
            StarterRecipeMaps.CRUSHER, List.of(ironOre),
            List.of(new FluidVolume(StarterFluids.STEAM, 100)), 16
        ).orElseThrow());
        // Split fluid sources of the same identity add up.
        assertEquals(steamed, index.find(
            StarterRecipeMaps.CRUSHER, List.of(ironOre),
            List.of(new FluidVolume(StarterFluids.STEAM, 40), new FluidVolume(StarterFluids.STEAM, 60)),
            16
        ).orElseThrow());
    }

    @Test
    void generalizedCandidatesStayDeterministicAcrossRegistrationOrder() {
        ProcessingRecipe zRecipe = generalized("crusher/z_gen", 16);
        ProcessingRecipe aRecipe = generalized("crusher/a_gen", 8);

        RecipeIndex forward = new RecipeIndex(List.of(zRecipe, aRecipe));
        RecipeIndex reverse = new RecipeIndex(List.of(aRecipe, zRecipe));

        MaterialFormStack ironOre = stack(StarterMaterials.IRON, StarterMaterialForms.ORE, 1);
        for (RecipeIndex index : List.of(forward, reverse)) {
            assertEquals(aRecipe, index.find(
                StarterRecipeMaps.CRUSHER, List.of(ironOre), List.of(), 16
            ).orElseThrow());
        }
    }

    @Test
    void familyAwareLookupSkipsAnEarlierRecipeFromTheWrongEnergyFamily() {
        ProcessingRecipe kinetic = generalized("crusher/z_kinetic", 8);
        ProcessingRecipe electric = ProcessingRecipe.generalized(
            RecipeId.gt6Modern("crusher/a_electric"),
            kinetic.recipeMapId(),
            kinetic.itemInputs(),
            kinetic.outputs(),
            kinetic.outputChances(),
            kinetic.fluidInputs(),
            kinetic.fluidOutputs(),
            kinetic.durationTicks(),
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 8),
            kinetic.specialValue(),
            kinetic.flags()
        );
        RecipeIndex index = new RecipeIndex(List.of(electric, kinetic));

        assertEquals(kinetic, index.find(
            StarterRecipeMaps.CRUSHER,
            List.of(kinetic.input()),
            List.of(),
            StarterEnergyTypes.KINETIC_PUSH,
            8
        ).orElseThrow());
    }

    @Test
    void duplicateCandidateAcrossInputBucketsIsMatchedOnlyOnceAndInStableOrder() {
        ProcessingRecipe zRecipe = generalized("crusher/z_dup", 8);
        ProcessingRecipe aRecipe = generalized("crusher/a_dup", 8);
        RecipeIndex index = new RecipeIndex(List.of(zRecipe, aRecipe));

        MaterialFormStack one = stack(StarterMaterials.IRON, StarterMaterialForms.ORE, 1);
        MaterialFormStack many = stack(StarterMaterials.IRON, StarterMaterialForms.ORE, 9);
        // Both stacks key the same bucket: the merged candidate stream must stay deduplicated
        // and ordered by stable recipe ID regardless of input order.
        assertEquals(aRecipe, index.find(
            StarterRecipeMaps.CRUSHER, List.of(many, one), List.of(), 8
        ).orElseThrow());
        assertEquals(aRecipe, index.find(
            StarterRecipeMaps.CRUSHER, List.of(one, many), List.of(), 8
        ).orElseThrow());
        // Order invariance across registration order for the same merged lookup.
        RecipeIndex reverse = new RecipeIndex(List.of(aRecipe, zRecipe));
        assertEquals(aRecipe, reverse.find(
            StarterRecipeMaps.CRUSHER, List.of(many, one), List.of(), 8
        ).orElseThrow());
    }

    private static MaterialFormVariant ironOreVariant() {
        return new MaterialFormVariant(StarterMaterials.IRON, StarterMaterialForms.ORE);
    }

    private static ProcessingRecipe generalized(String path, long power) {
        return ProcessingRecipe.generalized(
            RecipeId.gt6Modern(path),
            StarterRecipeMaps.CRUSHER,
            List.of(new RecipeItemInput(ironOreVariant(), 1)),
            List.of(stack(StarterMaterials.IRON, StarterMaterialForms.CRUSHED, 2)),
            List.of(ProcessingRecipe.FULL_CHANCE),
            List.of(),
            List.of(),
            128,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, power),
            0,
            RecipeFlags.LEGACY_DEFAULTS
        );
    }

    private static ProcessingRecipe recipe(
        String path,
        Material material,
        MaterialForm form,
        long inputCount,
        long power
    ) {
        return new ProcessingRecipe(
            RecipeId.gt6Modern(path),
            StarterRecipeMaps.CRUSHER,
            stack(material, form, inputCount),
            List.of(stack(material, StarterMaterialForms.CRUSHED, 2)),
            128,
            new KineticPowerRequirement(power)
        );
    }

    private static MaterialFormStack stack(Material material, MaterialForm form, long count) {
        return new MaterialFormStack(new MaterialFormVariant(material, form), count);
    }
}
