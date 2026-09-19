// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.ore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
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
import org.gt6modern.core.fluid.FluidCatalogEntry;
import org.gt6modern.core.fluid.FluidDefinition;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluidDefinitions;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.material.Material;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialRegistry;
import org.gt6modern.core.material.MaterialTags;
import org.gt6modern.core.material.OreProcessingReagentMaterials;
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
        assertEquals(364, forward.size());

        assertCrusher(forward, "copper", "copper", 2, 128);
        assertCrusher(forward, "gold", "gold", 2, 384);
        assertCrusher(forward, "iron", "hematite", 6, 1_152);
        assertCrusher(forward, "tin", "tin", 2, 128);
    }

    @Test
    void goldCrusherKeepsTheLegacyFivePercentCinnabarGemByproduct() {
        ProcessingRecipe gold = require(expand(PROFILES), "crusher/gold_ore");

        assertEquals(List.of("gold", "cinnabar"), outputMaterials(gold));
        assertEquals(List.of("crushed", "gem"), outputForms(gold));
        assertEquals(List.of(2L, 1L), outputCounts(gold));
        assertEquals(List.of(10_000, 500), gold.outputChances());
        assertTrue(gold.hasChanceOutputs());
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
    void shredderUsesTheReviewedPulverTargetMaterial() {
        OreProcessingProfile targeted = copyWithPulver(
            profile("copper"),
            MaterialId.gt6Modern("iron"),
            MaterialAmount.ONE_WHOLE
        );

        ProcessingRecipe recipe = require(
            expand(List.of(targeted), List.of(), CompleteContentCatalog.loadDefault()),
            "shredder/copper_crushed"
        );
        assertEquals(List.of("iron", "iron", "iron"), outputMaterials(recipe));
    }

    @Test
    void rejectsMissingPulverTargetMaterial() {
        OreProcessingProfile targeted = copyWithPulver(
            profile("copper"),
            MaterialId.gt6Modern("missing_pulver_target"),
            MaterialAmount.ONE_WHOLE
        );

        IllegalArgumentException failure = assertThrows(
            IllegalArgumentException.class,
            () -> expand(List.of(targeted), List.of(), CompleteContentCatalog.loadDefault())
        );
        assertTrue(failure.getMessage().contains("missing_pulver_target"));
    }

    @Test
    void rejectsUnsupportedNonWholePulverTargetAmount() {
        OreProcessingProfile targeted = copyWithPulver(
            profile("copper"),
            MaterialId.gt6Modern("copper"),
            MaterialAmount.ofWholeFraction(3, 2)
        );

        IllegalArgumentException failure = assertThrows(
            IllegalArgumentException.class,
            () -> expand(List.of(targeted), List.of(), CompleteContentCatalog.loadDefault())
        );
        assertTrue(failure.getMessage().contains("one whole material unit"));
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
    void rejectsDifferentRecipeIdsWithTheSameMapAndCompleteInputs() {
        ProcessingRecipe copper = GeneratedReviewedProcessingRecipes.all().stream()
            .filter(recipe -> recipe.id().equals(RecipeId.gt6Modern("crusher/copper_ore")))
            .findFirst()
            .orElseThrow();
        ProcessingRecipe ambiguous = new ProcessingRecipe(
            RecipeId.gt6Modern("crusher/alternate_copper_ore"),
            copper.recipeMapId(),
            copper.input(),
            copper.outputs(),
            copper.durationTicks(),
            copper.requiredPower()
        );
        List<ProcessingRecipe> reviewed = new ArrayList<>(GeneratedReviewedProcessingRecipes.all());
        reviewed.add(ambiguous);

        IllegalArgumentException failure = assertThrows(
            IllegalArgumentException.class,
            () -> expand(PROFILES, reviewed, CompleteContentCatalog.loadDefault())
        );
        assertTrue(failure.getMessage().contains("Duplicate full input signature"));
        assertTrue(failure.getMessage().contains("crusher/copper_ore"));
        assertTrue(failure.getMessage().contains("crusher/alternate_copper_ore"));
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

    @Test
    void sluiceKeepsEightOrderedByproductSlotsAndMainMaterialFallbacks() {
        List<ProcessingRecipe> recipes = expand(PROFILES);
        ProcessingRecipe normal = require(recipes, "sluice/copper_crushed_minecraft_water");
        assertEquals(StarterRecipeMaps.SLUICE, normal.recipeMapId());
        assertEquals(144, normal.durationTicks());
        assertEquals(
            List.of(
                "copper", "cobaltite", "gold", "nickel", "malachite", "arsenic",
                "copper", "copper", "copper"
            ),
            outputMaterials(normal)
        );
        assertEquals(
            List.of(
                "crushed_purified", "crushed_purified_tiny", "crushed_purified_tiny",
                "crushed_purified_tiny", "crushed_purified_tiny", "crushed_purified_tiny",
                "crushed_purified_tiny", "crushed_purified_tiny", "crushed_purified_tiny"
            ),
            outputForms(normal)
        );
        assertEquals(List.of(1L, 9L, 9L, 9L, 9L, 9L, 9L, 9L, 9L), outputCounts(normal));
        assertEquals(
            List.of(10_000, 300, 300, 300, 300, 300, 300, 300, 300),
            normal.outputChances()
        );
        assertEquals(List.of(new FluidVolume(StarterFluids.WATER, 900)), normal.fluidInputs());
        assertEquals(
            List.of(new FluidVolume(FluidId.gt6Modern("sluicejuice"), 900)),
            normal.fluidOutputs()
        );

        ProcessingRecipe tiny = require(recipes, "sluice/copper_crushed_tiny_minecraft_water");
        assertEquals(16, tiny.durationTicks());
        assertTrue(outputCounts(tiny).stream().allMatch(count -> count == 1));
        assertEquals(List.of(new FluidVolume(StarterFluids.WATER, 100)), tiny.fluidInputs());
        assertEquals(
            List.of(new FluidVolume(FluidId.gt6Modern("sluicejuice"), 100)),
            tiny.fluidOutputs()
        );

        // The Sluice accepts every member of the legacy water family with
        // identical products (legacy Loader_Recipes_Ores FL.waters() loop).
        for (FluidId water : List.of(
            StarterFluids.WATER,
            FluidId.gt6Modern("potion_mineralwater"),
            StarterFluids.DISTILLED_WATER,
            FluidId.gt6Modern("spectral_dew")
        )) {
            String suffix = "_" + water.value().namespace() + '_' + water.value().path();
            ProcessingRecipe family = require(recipes, "sluice/copper_crushed" + suffix);
            assertEquals(List.of(new FluidVolume(water, 900)), family.fluidInputs());
            assertEquals(outputMaterials(normal), outputMaterials(family));
            assertEquals(outputForms(normal), outputForms(family));
            assertEquals(outputCounts(normal), outputCounts(family));
        }

        OreProcessingProfile copper = profile("copper");
        List<MaterialId> swapped = new ArrayList<>(copper.byproducts());
        Collections.swap(swapped, 0, 1);
        ProcessingRecipe swappedRecipe = require(
            expand(List.of(copyWithByproducts(copper, swapped)), List.of(),
                CompleteContentCatalog.loadDefault()),
            "sluice/copper_crushed_minecraft_water"
        );
        assertNotEquals(outputMaterials(normal), outputMaterials(swappedRecipe));
        assertEquals("gold", outputMaterials(swappedRecipe).get(1));
        assertEquals("cobaltite", outputMaterials(swappedRecipe).get(2));
    }

    @Test
    void centrifugeUsesOnlyFirstThreeByproductsWithLockedChancesAndDurations() {
        List<ProcessingRecipe> recipes = expand(PROFILES);
        ProcessingRecipe normal = require(recipes, "centrifuge/gold_crushed_purified");
        assertEquals(StarterRecipeMaps.CENTRIFUGE, normal.recipeMapId());
        assertEquals(432, normal.durationTicks());
        assertEquals(List.of("gold", "copper", "nickel", "cinnabar"),
            outputMaterials(normal));
        assertEquals(List.of(9L, 9L, 9L, 9L), outputCounts(normal));
        assertEquals(List.of(10_000, 1_000, 1_000, 1_000), normal.outputChances());
        assertTrue(normal.fluidInputs().isEmpty());
        assertTrue(normal.fluidOutputs().isEmpty());

        ProcessingRecipe tiny = require(
            recipes,
            "centrifuge/gold_crushed_purified_tiny"
        );
        assertEquals(48, tiny.durationTicks());
        assertEquals(List.of("gold", "copper", "nickel", "cinnabar"),
            outputMaterials(tiny));
        assertEquals(List.of(1L, 1L, 1L, 1L), outputCounts(tiny));

        ProcessingRecipe fallback = require(
            recipes,
            "centrifuge/iron_crushed_purified"
        );
        assertEquals(List.of("iron", "iron", "iron", "iron"),
            outputMaterials(fallback));
    }

    @Test
    void centrifugeRoutesOneAmbientMaterialFluidWithoutFabricatingASolidSlot() {
        OreProcessingProfile copper = copyWithByproducts(
            profile("copper"),
            List.of(
                MaterialId.gt6Modern("mercury"),
                MaterialId.gt6Modern("cobaltite"),
                MaterialId.gt6Modern("gold")
            )
        );
        CompleteFluidCatalog fluids = fluidsWithMercuryMaterialBinding(false);
        List<ProcessingRecipe> recipes = expand(
            List.of(copper),
            List.of(),
            CompleteContentCatalog.loadDefault(),
            fluids,
            materialsWithMercury()
        );

        ProcessingRecipe normal = require(
            recipes,
            "centrifuge/copper_crushed_purified"
        );
        assertEquals(List.of("copper", "cobaltite", "gold"), outputMaterials(normal));
        assertEquals(List.of(10_000, 1_000, 1_000), normal.outputChances());
        assertEquals(
            List.of(new FluidVolume(FluidId.gt6Modern("mercury"), 18)),
            normal.fluidOutputs()
        );

        ProcessingRecipe tiny = require(
            recipes,
            "centrifuge/copper_crushed_purified_tiny"
        );
        assertEquals(
            List.of(new FluidVolume(FluidId.gt6Modern("mercury"), 2)),
            tiny.fluidOutputs()
        );
    }

    @Test
    void rejectsMissingByproductMaterialAndAmbiguousAmbientFluidMapping() {
        OreProcessingProfile missing = copyWithByproducts(
            profile("copper"),
            List.of(MaterialId.gt6Modern("missing_byproduct"))
        );
        IllegalArgumentException missingFailure = assertThrows(
            IllegalArgumentException.class,
            () -> expand(List.of(missing), List.of(), CompleteContentCatalog.loadDefault())
        );
        assertTrue(missingFailure.getMessage().contains("missing_byproduct"));

        OreProcessingProfile mercury = copyWithByproducts(
            profile("copper"),
            List.of(MaterialId.gt6Modern("mercury"))
        );
        IllegalArgumentException ambiguousFailure = assertThrows(
            IllegalArgumentException.class,
            () -> expand(
                List.of(mercury),
                List.of(),
                CompleteContentCatalog.loadDefault(),
                fluidsWithMercuryMaterialBinding(true),
                materialsWithMercury()
            )
        );
        assertTrue(ambiguousFailure.getMessage().contains("Ambiguous ambient fluid"));
        assertTrue(ambiguousFailure.getMessage().contains("mercury"));
    }

    @Test
    void specialWashesAreProfileGatedAndKeepLegacyInputsOutputs() {
        List<ProcessingRecipe> recipes = expand(PROFILES);

        ProcessingRecipe mercury = require(
            recipes,
            "bath/ore_gold_mercury_mercury_no_water_crushed"
        );
        assertEquals(StarterRecipeMaps.BATH, mercury.recipeMapId());
        assertEquals(List.of("gold"), inputMaterials(mercury));
        assertEquals(List.of("crushed"), inputForms(mercury));
        assertEquals(List.of(1L), inputCounts(mercury));
        assertEquals(
            List.of("gold", "gold", "gold", "gold", "gold", "gold"),
            outputMaterials(mercury)
        );
        assertEquals(List.of(1L, 2L, 2L, 2L, 2L, 1L), outputCounts(mercury));
        assertEquals(
            List.of(new FluidVolume(FluidId.gt6Modern("mercury"), 144)),
            mercury.fluidInputs()
        );
        assertTrue(mercury.fluidOutputs().isEmpty());
        assertEquals(144, mercury.durationTicks());
        assertEquals(StarterEnergyTypes.ELECTRICITY, mercury.energy().energyType());
        assertEquals(0, mercury.energy().unitsPerTick());

        ProcessingRecipe mercuryTiny = require(
            recipes,
            "bath/ore_gold_mercury_mercury_no_water_crushed_tiny"
        );
        assertEquals(List.of(1L), inputCounts(mercuryTiny));
        assertEquals(List.of(1L, 1L), outputCounts(mercuryTiny));
        assertEquals(
            List.of(new FluidVolume(FluidId.gt6Modern("mercury"), 16)),
            mercuryTiny.fluidInputs()
        );
        assertEquals(16, mercuryTiny.durationTicks());

        ProcessingRecipe persulfate = require(
            recipes,
            "bath/ore_copper_persulfate_sodium_persulfate_minecraft_water_crushed_dust"
        );
        assertEquals(List.of("copper", "sodium_persulfate"), inputMaterials(persulfate));
        assertEquals(List.of("crushed", "dust"), inputForms(persulfate));
        assertEquals(List.of(1L, 1L), inputCounts(persulfate));
        assertEquals(
            List.of("copper", "cobaltite", "cobaltite", "cobaltite", "cobaltite",
                "cobaltite"),
            outputMaterials(persulfate)
        );
        assertEquals(List.of(1L, 2L, 2L, 2L, 2L, 1L), outputCounts(persulfate));
        assertEquals(List.of(new FluidVolume(StarterFluids.WATER, 900)),
            persulfate.fluidInputs());
        assertTrue(persulfate.fluidOutputs().isEmpty());

        ProcessingRecipe firestone = require(
            recipes,
            "bath/ore_ilmenite_firestone_firestone_minecraft_water_crushed_dust"
        );
        assertEquals(List.of("ilmenite", "firestone"), inputMaterials(firestone));
        assertEquals(List.of("ilmenite", "ilmenite", "ilmenite", "ilmenite", "ilmenite",
            "ilmenite"), outputMaterials(firestone));
        assertEquals(List.of(new FluidVolume(StarterFluids.WATER, 900)),
            firestone.fluidInputs());
        assertEquals(List.of(new FluidVolume(StarterFluids.STEAM, 144_000)),
            firestone.fluidOutputs());

        for (OreProcessingProfile profile : PROFILES) {
            for (OreProcessingWash wash : OreProcessingWash.values()) {
                if (!profile.specialWashes().contains(wash)) {
                    String prefix = "bath/ore_" + profile.materialId().value().path() + '_'
                        + wash.name().toLowerCase(java.util.Locale.ROOT) + '_';
                    assertTrue(
                        recipes.stream().noneMatch(recipe ->
                            recipe.id().value().path().startsWith(prefix)),
                        () -> "unexpected special wash for " + profile.materialId() + ": " + wash
                    );
                }
            }
        }
    }

    @Test
    void specialWashReagentsAndFixedWaterFamilyResolveFromCatalogs() {
        MaterialRegistry materials = StarterMaterials.createRegistry();
        CompleteContentCatalog content = CompleteContentCatalog.loadDefault();
        for (String reagent : List.of(
            "mercury", "sodium_persulfate", "potassium_persulfate",
            "firestone", "pyrotheum", "octine"
        )) {
            assertEquals(MaterialId.gt6Modern(reagent),
                materials.require(MaterialId.gt6Modern(reagent)).id());
        }
        for (String dustReagent : List.of(
            "sodium_persulfate", "potassium_persulfate", "firestone", "pyrotheum", "octine"
        )) {
            assertTrue(content.supports(MaterialId.gt6Modern(dustReagent), "dust"));
            assertTrue(content.supports(MaterialId.gt6Modern(dustReagent), "dust_tiny"));
        }

        CompleteFluidCatalog fluids = CompleteFluidCatalog.loadDefault();
        assertEquals(StarterFluidDefinitions.WATER,
            StarterFluidDefinitions.createRegistry().require(StarterFluids.WATER));
        for (FluidId id : List.of(
            FluidId.gt6Modern("potion_mineralwater"),
            StarterFluids.DISTILLED_WATER,
            FluidId.gt6Modern("spectral_dew"),
            FluidId.gt6Modern("mercury"),
            StarterFluids.STEAM
        )) {
            assertFalse(fluids.get(id).isEmpty(), id.toString());
        }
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
        return expand(profiles, reviewed, content, CompleteFluidCatalog.loadDefault());
    }

    private static List<ProcessingRecipe> expand(
        List<OreProcessingProfile> profiles,
        List<ProcessingRecipe> reviewed,
        CompleteContentCatalog content,
        CompleteFluidCatalog fluids
    ) {
        return expand(
            profiles,
            reviewed,
            content,
            fluids,
            StarterMaterials.createRegistry()
        );
    }

    private static List<ProcessingRecipe> expand(
        List<OreProcessingProfile> profiles,
        List<ProcessingRecipe> reviewed,
        CompleteContentCatalog content,
        CompleteFluidCatalog fluids,
        MaterialRegistry materials
    ) {
        return OreProcessingRuleCatalog.expand(
            profiles,
            reviewed,
            materials,
            StarterMaterialForms.createRegistry(),
            content,
            fluids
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
        assertFalse(recipe.outputs().isEmpty());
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

    private static List<String> outputMaterials(ProcessingRecipe recipe) {
        return recipe.outputs().stream()
            .map(stack -> stack.variant().materialId().value().path())
            .toList();
    }

    private static List<String> outputForms(ProcessingRecipe recipe) {
        return recipe.outputs().stream()
            .map(stack -> stack.variant().formId().value().path())
            .toList();
    }

    private static List<Long> outputCounts(ProcessingRecipe recipe) {
        return recipe.outputs().stream().map(MaterialFormStack::itemCount).toList();
    }

    private static List<String> inputMaterials(ProcessingRecipe recipe) {
        return recipe.itemInputs().stream()
            .map(input -> input.variant().materialId().value().path())
            .toList();
    }

    private static List<String> inputForms(ProcessingRecipe recipe) {
        return recipe.itemInputs().stream()
            .map(input -> input.variant().formId().value().path())
            .toList();
    }

    private static List<Long> inputCounts(ProcessingRecipe recipe) {
        return recipe.itemInputs().stream().map(input -> input.itemCount()).toList();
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

    private static OreProcessingProfile copyWithPulver(
        OreProcessingProfile source,
        MaterialId target,
        MaterialAmount amount
    ) {
        return new OreProcessingProfile(
            source.materialId(),
            source.crushingTargetMaterial(),
            source.crushingTargetAmount(),
            target,
            amount,
            source.oreMultiplier(),
            source.oreProcessingMultiplier(),
            source.toolQuality(),
            source.byproducts(),
            source.specialWashes(),
            source.sourceEntryKey(),
            source.legacyProvenance()
        );
    }

    private static OreProcessingProfile copyWithByproducts(
        OreProcessingProfile source,
        List<MaterialId> byproducts
    ) {
        return new OreProcessingProfile(
            source.materialId(),
            source.crushingTargetMaterial(),
            source.crushingTargetAmount(),
            source.pulverTargetMaterial(),
            source.pulverTargetAmount(),
            source.oreMultiplier(),
            source.oreProcessingMultiplier(),
            source.toolQuality(),
            byproducts,
            source.specialWashes(),
            source.sourceEntryKey(),
            source.legacyProvenance()
        );
    }

    private static CompleteFluidCatalog fluidsWithMercuryMaterialBinding(boolean duplicate) {
        CompleteFluidCatalog base = CompleteFluidCatalog.loadDefault();
        FluidCatalogEntry mercury = base.get(FluidId.gt6Modern("mercury")).orElseThrow();
        List<FluidCatalogEntry> entries = new ArrayList<>(base.entries());
        entries.remove(mercury);
        entries.add(copyFluidEntry(
            mercury,
            mercury.definition(),
            "gt6modern:mercury"
        ));
        if (duplicate) {
            FluidDefinition duplicateDefinition = new FluidDefinition(
                FluidId.gt6Modern("mercury_duplicate"),
                mercury.phase(),
                mercury.temperatureKelvin(),
                mercury.definition().color(),
                mercury.definition().tags(),
                Set.of("mercury_duplicate")
            );
            entries.add(copyFluidEntry(
                mercury,
                duplicateDefinition,
                "gt6modern:mercury"
            ));
        }
        return new CompleteFluidCatalog(entries, base.fixedContainers());
    }

    private static MaterialRegistry materialsWithMercury() {
        MaterialRegistry materials = new MaterialRegistry();
        StarterMaterials.createRegistry().values().stream()
            .filter(material -> !material.id().equals(MaterialId.gt6Modern("mercury")))
            .forEach(materials::register);
        Material production = OreProcessingReagentMaterials.MERCURY;
        materials.register(new Material(
            production.id(),
            production.kind(),
            production.elementStats(),
            production.thermalProperties(),
            production.solidColor(),
            Set.of(
                MaterialTags.METAL,
                MaterialTags.MOLTEN,
                MaterialTags.DUST_FORMS,
                MaterialTags.ORE_FORMS,
                MaterialTags.ORE_PROCESSING
            ),
            production.components()
        ));
        return materials;
    }

    private static FluidCatalogEntry copyFluidEntry(
        FluidCatalogEntry source,
        FluidDefinition definition,
        String materialId
    ) {
        return new FluidCatalogEntry(
            definition,
            source.enUs(),
            source.zhCn(),
            source.legacyState(),
            source.amountPerMaterialUnitMb(),
            source.density(),
            source.viscosity(),
            source.luminosity(),
            source.legacyAliasLabels(),
            materialId,
            source.provenance(),
            source.sourcePath(),
            source.sourceLine(),
            source.materialSourceLine(),
            source.legacyFullContainerExpression(),
            source.legacyEmptyContainerExpression(),
            source.legacyContainerAmountMb()
        );
    }
}
