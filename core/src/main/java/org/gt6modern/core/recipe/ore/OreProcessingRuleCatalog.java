// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.ore;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidCatalogEntry;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.core.form.MaterialForm;
import org.gt6modern.core.form.MaterialFormId;
import org.gt6modern.core.form.MaterialFormRegistry;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.material.Material;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialRegistry;
import org.gt6modern.core.material.MaterialTags;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeItemInput;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.StarterRecipeMaps;

/** Deterministically expands reviewed ore profiles into exact core processing recipes. */
public final class OreProcessingRuleCatalog {
    private static final long PROCESSING_POWER = 16;
    private static final long LEGACY_ENVIRONMENT_TEMPERATURE_KELVIN = 293;
    private static final FluidId SLUICE_JUICE = FluidId.gt6Modern("sluicejuice");
    private static final List<Integer> SLUICE_CHANCES = List.of(
        10_000, 300, 300, 300, 300, 300, 300, 300, 300
    );

    private static final List<ShredderRule> SHREDDER_RULES = List.of(
        new ShredderRule("crushed", List.of("dust", "tiny_dust", "dust_div72")),
        new ShredderRule("crushed_purified", List.of("dust", "small_dust")),
        new ShredderRule(
            "crushed_centrifuged",
            List.of("dust", "small_dust", "tiny_dust", "dust_div72")
        ),
        new ShredderRule("crushed_tiny", List.of("tiny_dust", "dust_div72")),
        new ShredderRule(
            "crushed_purified_tiny",
            List.of("tiny_dust", "dust_div72", "dust_div72")
        ),
        new ShredderRule(
            "crushed_centrifuged_tiny",
            List.of("tiny_dust", "dust_div72", "dust_div72", "dust_div72")
        )
    );

    private OreProcessingRuleCatalog() {
    }

    public static List<ProcessingRecipe> expand(
        Collection<OreProcessingProfile> profiles,
        Collection<ProcessingRecipe> reviewedRecipes,
        MaterialRegistry materials,
        MaterialFormRegistry forms,
        CompleteContentCatalog content,
        CompleteFluidCatalog fluids
    ) {
        Objects.requireNonNull(profiles, "profiles");
        Objects.requireNonNull(reviewedRecipes, "reviewedRecipes");
        Objects.requireNonNull(materials, "materials");
        Objects.requireNonNull(forms, "forms");
        Objects.requireNonNull(content, "content");
        Objects.requireNonNull(fluids, "fluids");

        TreeMap<RecipeId, ProcessingRecipe> recipes = new TreeMap<>();
        for (ProcessingRecipe reviewed : reviewedRecipes) {
            Objects.requireNonNull(reviewed, "reviewed recipe");
            ProcessingRecipe previous = recipes.putIfAbsent(reviewed.id(), reviewed);
            if (previous != null) {
                throw new IllegalArgumentException("Duplicate reviewed recipe ID: " + reviewed.id());
            }
        }

        Set<MaterialId> profileMaterials = new HashSet<>();
        List<OreProcessingProfile> sortedProfiles = profiles.stream()
            .map(profile -> Objects.requireNonNull(profile, "ore profile"))
            .sorted(Comparator.comparing(OreProcessingProfile::materialId))
            .toList();
        for (OreProcessingProfile profile : sortedProfiles) {
            if (!profileMaterials.add(profile.materialId())) {
                throw new IllegalArgumentException(
                    "Duplicate ore profile material: " + profile.materialId()
                );
            }
            Material source = requireMaterial(materials, profile.materialId(), "profile material");
            requireContentForm(content, source.id(), "ore");
            putCandidate(recipes, crusher(profile, source, materials, forms, content));
            expandShredder(recipes, source, forms, content);
            List<Material> byproducts = requireByproducts(profile, source, materials);
            expandSluice(recipes, source, byproducts, forms, content, fluids);
            expandCentrifuge(recipes, profile, source, byproducts, forms, content, fluids);
        }
        return List.copyOf(recipes.values());
    }

    private static ProcessingRecipe crusher(
        OreProcessingProfile profile,
        Material source,
        MaterialRegistry materials,
        MaterialFormRegistry forms,
        CompleteContentCatalog content
    ) {
        Material target = requireMaterial(
            materials,
            profile.crushingTargetMaterial(),
            "crushing target"
        );
        String outputForm;
        if (content.supports(target.id(), "crushed")) {
            outputForm = "crushed";
        } else if (content.supports(target.id(), "dust")) {
            outputForm = "dust";
        } else {
            throw new IllegalArgumentException(
                "Crushing target must support crushed or dust: " + target.id()
            );
        }

        long targetUnits = Math.multiplyExact(
            profile.crushingTargetAmount().units(),
            Math.multiplyExact(profile.oreMultiplier(), profile.oreProcessingMultiplier())
        );
        if (targetUnits % MaterialAmount.UNITS_PER_WHOLE != 0) {
            throw new IllegalArgumentException(
                "Crusher target must resolve to an exact whole-item count: " + source.id()
            );
        }
        long primaryOutputCount = targetUnits / MaterialAmount.UNITS_PER_WHOLE;
        if (primaryOutputCount <= 0) {
            throw new IllegalArgumentException(
                "Crusher target item count must be positive: " + source.id()
            );
        }
        long outputCount = Math.multiplyExact(primaryOutputCount, 2);
        long duration = Math.multiplyExact(
            Math.multiplyExact(128L, primaryOutputCount),
            Math.max(1L, Math.addExact((long) profile.toolQuality(), 1L))
        );
        return new ProcessingRecipe(
            RecipeId.gt6Modern("crusher/" + path(source.id()) + "_ore"),
            StarterRecipeMaps.CRUSHER,
            stack(source, "ore", 1, forms, content),
            List.of(stack(target, outputForm, outputCount, forms, content)),
            duration,
            new org.gt6modern.core.recipe.KineticPowerRequirement(PROCESSING_POWER)
        );
    }

    private static void expandShredder(
        TreeMap<RecipeId, ProcessingRecipe> recipes,
        Material material,
        MaterialFormRegistry forms,
        CompleteContentCatalog content
    ) {
        long duration = material.hasTag(MaterialTags.MORTAR_GRINDABLE) ? 16 : 256;
        for (ShredderRule rule : SHREDDER_RULES) {
            MaterialFormStack input = stack(material, rule.inputForm(), 1, forms, content);
            List<MaterialFormStack> outputs = rule.outputForms().stream()
                .map(form -> stack(material, form, 1, forms, content))
                .toList();
            ProcessingRecipe recipe = ProcessingRecipe.generalized(
                RecipeId.gt6Modern(
                    "shredder/" + path(material.id()) + "_" + rule.inputForm()
                ),
                StarterRecipeMaps.SHREDDER,
                List.of(RecipeItemInput.of(input)),
                outputs,
                null,
                List.of(),
                List.of(),
                duration,
                new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION, PROCESSING_POWER),
                ProcessingRecipe.NO_SPECIAL_VALUE,
                RecipeFlags.LEGACY_DEFAULTS
            );
            putCandidate(recipes, recipe);
        }
    }

    private static void expandSluice(
        TreeMap<RecipeId, ProcessingRecipe> recipes,
        Material material,
        List<Material> byproducts,
        MaterialFormRegistry forms,
        CompleteContentCatalog content,
        CompleteFluidCatalog fluids
    ) {
        if (fluids.get(SLUICE_JUICE).isEmpty()) {
            throw new IllegalArgumentException("Missing required fluid: " + SLUICE_JUICE);
        }
        List<Material> selected = selectWithFallback(byproducts, material, 8);
        putCandidate(recipes, sluiceRecipe(
            material,
            selected,
            false,
            forms,
            content
        ));
        putCandidate(recipes, sluiceRecipe(
            material,
            selected,
            true,
            forms,
            content
        ));
    }

    private static ProcessingRecipe sluiceRecipe(
        Material material,
        List<Material> byproducts,
        boolean tiny,
        MaterialFormRegistry forms,
        CompleteContentCatalog content
    ) {
        String inputForm = tiny ? "crushed_tiny" : "crushed";
        String mainOutputForm = tiny ? "crushed_purified_tiny" : "crushed_purified";
        long byproductCount = tiny ? 1 : 9;
        long fluidAmount = tiny ? 100 : 900;
        long duration = tiny ? 16 : 144;
        MaterialFormStack input = stack(material, inputForm, 1, forms, content);
        List<MaterialFormStack> outputs = new ArrayList<>();
        outputs.add(stack(material, mainOutputForm, 1, forms, content));
        byproducts.forEach(byproduct -> outputs.add(stack(
            byproduct,
            "crushed_purified_tiny",
            byproductCount,
            forms,
            content
        )));
        return processingRecipe(
            RecipeId.gt6Modern("sluice/" + path(material.id()) + '_' + inputForm),
            StarterRecipeMaps.SLUICE,
            input,
            outputs,
            SLUICE_CHANCES,
            List.of(new FluidVolume(StarterFluids.WATER, fluidAmount)),
            List.of(new FluidVolume(SLUICE_JUICE, fluidAmount)),
            duration
        );
    }

    private static void expandCentrifuge(
        TreeMap<RecipeId, ProcessingRecipe> recipes,
        OreProcessingProfile profile,
        Material material,
        List<Material> byproducts,
        MaterialFormRegistry forms,
        CompleteContentCatalog content,
        CompleteFluidCatalog fluids
    ) {
        List<Material> selected = selectWithFallback(byproducts, material, 3);
        putCandidate(recipes, centrifugeRecipe(
            profile,
            material,
            selected,
            false,
            forms,
            content,
            fluids
        ));
        putCandidate(recipes, centrifugeRecipe(
            profile,
            material,
            selected,
            true,
            forms,
            content,
            fluids
        ));
    }

    private static ProcessingRecipe centrifugeRecipe(
        OreProcessingProfile profile,
        Material material,
        List<Material> byproducts,
        boolean tiny,
        MaterialFormRegistry forms,
        CompleteContentCatalog content,
        CompleteFluidCatalog fluids
    ) {
        String inputForm = tiny ? "crushed_purified_tiny" : "crushed_purified";
        long outputCount = tiny ? 1 : 9;
        long durationBase = tiny ? 16 : 144;
        MaterialFormStack input = stack(material, inputForm, 1, forms, content);
        List<MaterialFormStack> outputs = new ArrayList<>();
        List<Integer> chances = new ArrayList<>();
        outputs.add(stack(
            material,
            "crushed_centrifuged_tiny",
            outputCount,
            forms,
            content
        ));
        chances.add(ProcessingRecipe.FULL_CHANCE);

        TreeMap<FluidId, Long> fluidAmounts = new TreeMap<>();
        for (Material byproduct : byproducts) {
            FluidCatalogEntry ambientFluid = ambientFluid(byproduct, fluids);
            if (ambientFluid == null) {
                outputs.add(stack(
                    byproduct,
                    "crushed_centrifuged_tiny",
                    outputCount,
                    forms,
                    content
                ));
                chances.add(1_000);
            } else {
                long oneTinyAmount = divideRoundingUp(
                    ambientFluid.amountPerMaterialUnitMb(),
                    72
                );
                long amount = Math.multiplyExact(oneTinyAmount, outputCount);
                fluidAmounts.merge(ambientFluid.id(), amount, Math::addExact);
            }
        }
        List<FluidVolume> fluidOutputs = fluidAmounts.entrySet().stream()
            .map(entry -> new FluidVolume(entry.getKey(), entry.getValue()))
            .toList();
        long duration = Math.multiplyExact(
            durationBase,
            Math.addExact((long) profile.toolQuality(), 1L)
        );
        return processingRecipe(
            RecipeId.gt6Modern("centrifuge/" + path(material.id()) + '_' + inputForm),
            StarterRecipeMaps.CENTRIFUGE,
            input,
            outputs,
            chances,
            List.of(),
            fluidOutputs,
            duration
        );
    }

    private static ProcessingRecipe processingRecipe(
        RecipeId id,
        RecipeMapId recipeMap,
        MaterialFormStack input,
        List<MaterialFormStack> outputs,
        List<Integer> outputChances,
        List<FluidVolume> fluidInputs,
        List<FluidVolume> fluidOutputs,
        long duration
    ) {
        return ProcessingRecipe.generalized(
            id,
            recipeMap,
            List.of(RecipeItemInput.of(input)),
            outputs,
            outputChances,
            fluidInputs,
            fluidOutputs,
            duration,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION, PROCESSING_POWER),
            ProcessingRecipe.NO_SPECIAL_VALUE,
            RecipeFlags.LEGACY_DEFAULTS
        );
    }

    private static List<Material> requireByproducts(
        OreProcessingProfile profile,
        Material source,
        MaterialRegistry materials
    ) {
        return profile.byproducts().stream()
            .map(id -> requireMaterial(materials, id, "byproduct of " + source.id()))
            .toList();
    }

    private static List<Material> selectWithFallback(
        List<Material> byproducts,
        Material fallback,
        int count
    ) {
        List<Material> selected = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            selected.add(index < byproducts.size() ? byproducts.get(index) : fallback);
        }
        return List.copyOf(selected);
    }

    private static FluidCatalogEntry ambientFluid(
        Material material,
        CompleteFluidCatalog fluids
    ) {
        if (material.thermalProperties().meltingPointKelvin()
                > LEGACY_ENVIRONMENT_TEMPERATURE_KELVIN) {
            return null;
        }
        List<FluidCatalogEntry> candidates = fluids.entries().stream()
            .filter(entry -> entry.materialId().equals(material.id().toString()))
            .toList();
        if (candidates.size() > 1) {
            throw new IllegalArgumentException(
                "Ambiguous ambient fluid for material " + material.id() + ": "
                    + candidates.stream().map(FluidCatalogEntry::id).sorted().toList()
            );
        }
        return candidates.isEmpty() ? null : candidates.getFirst();
    }

    private static long divideRoundingUp(long numerator, long denominator) {
        return Math.floorDiv(Math.addExact(numerator, denominator - 1), denominator);
    }

    private static MaterialFormStack stack(
        Material material,
        String formPath,
        long count,
        MaterialFormRegistry forms,
        CompleteContentCatalog content
    ) {
        requireContentForm(content, material.id(), formPath);
        MaterialForm form;
        try {
            form = forms.require(MaterialFormId.gt6Modern(formPath));
        } catch (RuntimeException failure) {
            throw new IllegalArgumentException(
                "Missing material form " + formPath + " for " + material.id(),
                failure
            );
        }
        return new MaterialFormStack(new MaterialFormVariant(material, form), count);
    }

    private static Material requireMaterial(
        MaterialRegistry materials,
        MaterialId materialId,
        String role
    ) {
        return materials.get(materialId).orElseThrow(() -> new IllegalArgumentException(
            "Missing " + role + " material: " + materialId
        ));
    }

    private static void requireContentForm(
        CompleteContentCatalog content,
        MaterialId materialId,
        String formPath
    ) {
        String catalogPath = switch (formPath) {
            case "small_dust" -> "dust_small";
            case "tiny_dust" -> "dust_tiny";
            default -> formPath;
        };
        if (!content.supports(materialId, catalogPath)) {
            throw new IllegalArgumentException(
                "Content catalog does not support " + materialId + '/' + formPath
            );
        }
    }

    private static void putCandidate(
        TreeMap<RecipeId, ProcessingRecipe> recipes,
        ProcessingRecipe candidate
    ) {
        ProcessingRecipe existing = recipes.get(candidate.id());
        if (existing == null) {
            recipes.put(candidate.id(), candidate);
        } else if (!existing.equals(candidate)) {
            throw new IllegalArgumentException(
                "Conflicting reviewed recipe: " + candidate.id()
            );
        }
    }

    private static String path(MaterialId id) {
        return id.value().path();
    }

    private record ShredderRule(String inputForm, List<String> outputForms) {
        private ShredderRule {
            outputForms = List.copyOf(outputForms);
        }
    }
}
