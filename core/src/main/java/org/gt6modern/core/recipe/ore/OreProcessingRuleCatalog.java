// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.ore;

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
import org.gt6modern.core.recipe.StarterRecipeMaps;

/** Deterministically expands reviewed ore profiles into exact core processing recipes. */
public final class OreProcessingRuleCatalog {
    private static final long PROCESSING_POWER = 16;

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
