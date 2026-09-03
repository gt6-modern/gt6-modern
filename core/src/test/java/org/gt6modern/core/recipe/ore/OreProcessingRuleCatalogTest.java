// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.ore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.recipe.KineticPowerRequirement;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.gt6modern.core.recipe.RecipeEnergyBinding;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.generated.GeneratedReviewedProcessingRecipes;
import org.gt6modern.core.recipe.ore.generated.GeneratedReviewedOreProcessingProfiles;
import org.junit.jupiter.api.Test;

class OreProcessingRuleCatalogTest {
    private static final List<OreProcessingProfile> PROFILES =
        GeneratedReviewedOreProcessingProfiles.all();

    @Test
    void expandsDeterministicallyAndPreservesExactReviewedCrusherRows() {
        List<ProcessingRecipe> forward = expand(PROFILES);
        List<OreProcessingProfile> reversed = new ArrayList<>(PROFILES);
        Collections.reverse(reversed);

        assertEquals(forward, expand(reversed));
        assertEquals(
            forward.stream().map(ProcessingRecipe::id).sorted().toList(),
            forward.stream().map(ProcessingRecipe::id).toList()
        );
        assertEquals(56, forward.size());

        assertCrusher(forward, "copper", "copper", 2, 128);
        assertCrusher(forward, "gold", "gold", 2, 384);
        assertCrusher(forward, "iron", "hematite", 6, 1_152);
        assertCrusher(forward, "tin", "tin", 2, 128);
    }

    @Test
    void shredderRulesKeepLegacySlotsExactAndConserveMaterial() {
        List<ProcessingRecipe> recipes = expand(PROFILES);

        assertShredder(
            recipes,
            "copper_crushed",
            16,
            List.of("dust", "tiny_dust", "dust_div72")
        );
        assertShredder(
            recipes,
            "copper_crushed_purified",
            16,
            List.of("dust", "small_dust")
        );
        assertShredder(
            recipes,
            "copper_crushed_centrifuged",
            16,
            List.of("dust", "small_dust", "tiny_dust", "dust_div72")
        );
        assertShredder(
            recipes,
            "copper_crushed_tiny",
            16,
            List.of("tiny_dust", "dust_div72")
        );
        assertShredder(
            recipes,
            "copper_crushed_purified_tiny",
            16,
            List.of("tiny_dust", "dust_div72", "dust_div72")
        );
        assertShredder(
            recipes,
            "copper_crushed_centrifuged_tiny",
            16,
            List.of("tiny_dust", "dust_div72", "dust_div72", "dust_div72")
        );
        assertEquals(256, require(recipes, "shredder/bauxite_crushed").durationTicks());

        for (ProcessingRecipe recipe : recipes.stream()
                .filter(candidate -> candidate.recipeMapId().equals(StarterRecipeMaps.SHREDDER))
                .toList()) {
            long inputUnits = recipe.input().requireMaterialContent().amount().units();
            long outputUnits = recipe.outputs().stream()
                .map(MaterialFormStack::requireMaterialContent)
                .mapToLong(stack -> stack.amount().units())
                .sum();
            assertEquals(inputUnits, outputUnits, recipe.id().toString());
            assertEquals(16, recipe.requiredPower().unitsPerTick(), recipe.id().toString());
            assertEquals(StarterEnergyTypes.KINETIC_ROTATION, recipe.energy().energyType());
            assertTrue(
                RecipeEnergyBinding.isEnergyTypeAccepted(MachineCatalog.loadDefault(), recipe),
                recipe.id().toString()
            );
        }
    }

    @Test
    void rejectsReviewedRecipeThatConflictsWithExpandedSemantics() {
        ProcessingRecipe copper = GeneratedReviewedProcessingRecipes.all().stream()
            .filter(recipe -> recipe.id().equals(RecipeId.gt6Modern("crusher/copper_ore")))
            .findFirst()
            .orElseThrow();
        ProcessingRecipe conflict = new ProcessingRecipe(
            copper.id(),
            copper.recipeMapId(),
            copper.input(),
            copper.outputs(),
            copper.durationTicks() + 1,
            copper.requiredPower()
        );
        List<ProcessingRecipe> reviewed = new ArrayList<>(GeneratedReviewedProcessingRecipes.all());
        reviewed.remove(copper);
        reviewed.add(conflict);

        IllegalArgumentException failure = assertThrows(
            IllegalArgumentException.class,
            () -> expand(PROFILES, reviewed, CompleteContentCatalog.loadDefault())
        );
        assertTrue(failure.getMessage().contains("Conflicting reviewed recipe"));
        assertTrue(failure.getMessage().contains("crusher/copper_ore"));
    }

    @Test
    void rejectsDuplicateProfileMaterial() {
        OreProcessingProfile copper = profile("copper");
        IllegalArgumentException failure = assertThrows(
            IllegalArgumentException.class,
            () -> expand(List.of(copper, copper))
        );
        assertTrue(failure.getMessage().contains("Duplicate ore profile material"));
        assertTrue(failure.getMessage().contains("copper"));
    }

    @Test
    void rejectsMissingTargetAndUnsupportedTargetForms() {
        OreProcessingProfile copper = profile("copper");
        OreProcessingProfile missingTarget = copyWithCrushing(
            copper,
            MaterialId.gt6Modern("missing_target"),
            MaterialAmount.ONE_WHOLE
        );
        IllegalArgumentException missingFailure = assertThrows(
            IllegalArgumentException.class,
            () -> expand(List.of(missingTarget), List.of(), CompleteContentCatalog.loadDefault())
        );
        assertTrue(missingFailure.getMessage().contains("missing_target"));

        CompleteContentCatalog complete = CompleteContentCatalog.loadDefault();
        Map<MaterialId, Set<String>> variants = new LinkedHashMap<>(complete.variants());
        variants.put(MaterialId.gt6Modern("copper"), Set.of("ore"));
        CompleteContentCatalog withoutCrusherOutput = new CompleteContentCatalog(
            complete.forms(),
            variants,
            complete.standaloneItems(),
            complete.standaloneBlocks()
        );
        IllegalArgumentException unsupportedFailure = assertThrows(
            IllegalArgumentException.class,
            () -> expand(List.of(copper), List.of(), withoutCrusherOutput)
        );
        assertTrue(unsupportedFailure.getMessage().contains("crushed or dust"));
    }

    @Test
    void rejectsNonIntegralCrusherOutputAmount() {
        OreProcessingProfile copper = copyWithCrushing(
            profile("copper"),
            MaterialId.gt6Modern("copper"),
            MaterialAmount.ofWholeFraction(1, 2)
        );

        IllegalArgumentException failure = assertThrows(
            IllegalArgumentException.class,
            () -> expand(List.of(copper), List.of(), CompleteContentCatalog.loadDefault())
        );
        assertTrue(failure.getMessage().contains("exact whole-item count"));
    }

    private static List<ProcessingRecipe> expand(List<OreProcessingProfile> profiles) {
        return expand(
            profiles,
            GeneratedReviewedProcessingRecipes.all(),
            CompleteContentCatalog.loadDefault()
        );
    }

    private static List<ProcessingRecipe> expand(
        List<OreProcessingProfile> profiles,
        List<ProcessingRecipe> reviewed,
        CompleteContentCatalog content
    ) {
        return OreProcessingRuleCatalog.expand(
            profiles,
            reviewed,
            StarterMaterials.createRegistry(),
            StarterMaterialForms.createRegistry(),
            content,
            CompleteFluidCatalog.loadDefault()
        );
    }

    private static void assertCrusher(
        List<ProcessingRecipe> recipes,
        String sourceMaterial,
        String outputMaterial,
        long outputCount,
        long durationTicks
    ) {
        ProcessingRecipe recipe = require(recipes, "crusher/" + sourceMaterial + "_ore");
        assertEquals(StarterRecipeMaps.CRUSHER, recipe.recipeMapId());
        assertEquals(MaterialId.gt6Modern(sourceMaterial), recipe.input().variant().materialId());
        assertEquals("ore", recipe.input().variant().formId().value().path());
        assertEquals(1, recipe.input().itemCount());
        assertEquals(1, recipe.outputs().size());
        assertEquals(MaterialId.gt6Modern(outputMaterial),
            recipe.outputs().getFirst().variant().materialId());
        assertEquals("crushed", recipe.outputs().getFirst().variant().formId().value().path());
        assertEquals(outputCount, recipe.outputs().getFirst().itemCount());
        assertEquals(durationTicks, recipe.durationTicks());
        assertEquals(new KineticPowerRequirement(16), recipe.requiredPower());
    }

    private static void assertShredder(
        List<ProcessingRecipe> recipes,
        String pathSuffix,
        long durationTicks,
        List<String> outputForms
    ) {
        ProcessingRecipe recipe = require(recipes, "shredder/" + pathSuffix);
        assertEquals(StarterRecipeMaps.SHREDDER, recipe.recipeMapId());
        assertEquals(durationTicks, recipe.durationTicks());
        assertEquals(
            outputForms,
            recipe.outputs().stream()
                .map(stack -> stack.variant().formId().value().path())
                .toList()
        );
        assertTrue(recipe.outputs().stream().allMatch(output -> output.itemCount() == 1));
    }

    private static ProcessingRecipe require(List<ProcessingRecipe> recipes, String path) {
        RecipeId id = RecipeId.gt6Modern(path);
        return recipes.stream().filter(recipe -> recipe.id().equals(id)).findFirst().orElseThrow();
    }

    private static OreProcessingProfile profile(String path) {
        MaterialId id = MaterialId.gt6Modern(path);
        return PROFILES.stream().filter(profile -> profile.materialId().equals(id))
            .findFirst().orElseThrow();
    }

    private static OreProcessingProfile copyWithCrushing(
        OreProcessingProfile source,
        MaterialId target,
        MaterialAmount amount
    ) {
        return new OreProcessingProfile(
            source.materialId(),
            target,
            amount,
            source.pulverTargetMaterial(),
            source.pulverTargetAmount(),
            source.oreMultiplier(),
            source.oreProcessingMultiplier(),
            source.toolQuality(),
            source.byproducts(),
            source.specialWashes(),
            source.sourceEntryKey(),
            source.legacyProvenance()
        );
    }
}
