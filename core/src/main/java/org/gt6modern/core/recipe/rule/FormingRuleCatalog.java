// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Material-expanded forming definitions; profiles are evaluated by the shared F08 owner. */
public final class FormingRuleCatalog {
    public static final String LEGACY_SOURCE =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_Handlers.java";
    public static final String LEGACY_COMMIT = "3703e40308c8c030763fd6297dea8b210d2a77b1";
    private static final NamespacedId MATERIAL_COMPONENT =
        NamespacedId.parse("gt6modern:material_id");
    /** Every rolling row is a guaranteed output; one shared instance replaces one list per recipe. */
    private static final List<Integer> CHANCES_FULL = List.of(10000);
    private static final RecipeFlags ROLLING_FLAGS = new RecipeFlags(false, true, true);

    // L262–284: every rolling pair has both the quality-scaled and easy-workable branch.
    // Explicit amounts are from pinned OP.java, not inferred from an item name.
    private static final List<RollingPair> ROLLING = List.of(
        new RollingPair(262, 274, "nugget", "plate_tiny", 1, 9, 1),
        new RollingPair(263, 275, "billet", "plate_steamcraft", 2, 3, 10),
        new RollingPair(264, 276, "ingot", "plate", 1, 1, 16),
        new RollingPair(265, 277, "ingot_double", "plate_double", 2, 1, 32),
        new RollingPair(266, 278, "ingot_triple", "plate_triple", 3, 1, 48),
        new RollingPair(267, 279, "ingot_quadruple", "plate_quadruple", 4, 1, 64),
        new RollingPair(268, 280, "ingot_quintuple", "plate_quintuple", 5, 1, 80),
        new RollingPair(269, 281, "block_solid", "plate_dense", 9, 1, 144),
        new RollingPair(270, 282, "compressed", "plate", 1, 1, 16),
        new RollingPair(271, 283, "plate_curved", "plate", 1, 1, 16),
        new RollingPair(272, 284, "plate", "sheet_gt", 1, 1, 16)
    );

    private FormingRuleCatalog() {
    }

    private static final class Snapshot {
        private static final List<UniversalProcessingRecipe> RECIPES = expand();
        private static List<UniversalProcessingRecipe> expand() {
            var catalog = CompleteContentCatalog.loadDefault();
            var profiles = RuleMaterialProfiles.all();
            List<UniversalProcessingRecipe> result = new ArrayList<>(rollingMill(catalog, profiles.values()));
            for (var source : AnvilRuleDefinitions.all()) {
                for (var profile : profiles.values()) {
                    source.template().expand(profile, CatalogRecipeFormResolver::resolveInputSelector,
                        formResolver(catalog), RuleMaterialProfiles::require)
                        .ifPresent(result::add);
                }
            }
            for (var source : MetalWorkingRuleDefinitions.all()) {
                for (var profile : profiles.values()) {
                    source.template().expand(profile, formResolver(catalog), RuleMaterialProfiles::require)
                        .ifPresent(result::add);
                }
            }
            for (var source : AnvilShreddingRuleDefinitions.all()) {
                for (var profile : profiles.values()) {
                    source.template().expand(profile, formResolver(catalog), RuleMaterialProfiles::require)
                        .ifPresent(result::add);
                }
            }
            for (var definition : WelderRuleDefinitions.all()) {
                for (var profile : profiles.values()) {
                    definition.source().template().expand(profile, formResolver(catalog), RuleMaterialProfiles::require)
                        .ifPresent(recipe -> result.add(new UniversalProcessingRecipe(recipe.id(), recipe.recipeMapId(),
                            recipe.itemInputs(), recipe.itemOutputs(), recipe.outputChances(), recipe.fluidInputs(),
                            recipe.fluidOutputs(), recipe.durationTicks(), recipe.energy(), recipe.specialValue(),
                            recipe.flags(), definition.selector())));
                }
            }
            for (var source : MaterialTransformationRuleDefinitions.all()) {
                for (var form : catalog.forms()) {
                    source.template().expand(form, formResolver(catalog)).ifPresent(result::add);
                }
            }
            result.addAll(ExtruderRuleDefinitions.all());
            result.addAll(CompoundMixingRuleDefinitions.all());
            for (var source : MaterialBathRuleDefinitions.all()) {
                for (var form : catalog.forms()) {
                    source.template().expand(form, formResolver(catalog)).ifPresent(result::add);
                }
            }
            result.addAll(WoodBeamFireproofingRuleDefinitions.all());
            for (var source : GenerifyingRuleDefinitions.all()) {
                for (var form : catalog.forms()) {
                    source.template().expand(form, formResolver(catalog)).ifPresent(result::add);
                }
            }
            for (var source : ExtrusionPrefixRuleDefinitions.all()) {
                for (var profile : profiles.values()) {
                    source.template().expand(profile, formResolver(catalog), RuleMaterialProfiles::require)
                        .ifPresent(result::add);
                }
            }
            for (var source : SiftingSupportRuleDefinitions.all()) {
                for (var profile : profiles.values()) {
                    source.template().expand(profile, formResolver(catalog), RuleMaterialProfiles::require)
                        .ifPresent(result::add);
                }
            }
            for (var source : CompressorRuleDefinitions.all()) {
                for (var profile : profiles.values()) {
                    source.template().expand(profile, formResolver(catalog), RuleMaterialProfiles::require)
                        .ifPresent(result::add);
                }
            }
            for (var source : CutterRuleDefinitions.all()) {
                for (var profile : profiles.values()) {
                    source.template().expand(profile, formResolver(catalog), RuleMaterialProfiles::require)
                        .ifPresent(result::add);
                }
            }
            return List.copyOf(result);
        }
    }

    /** Production expansion starts from executable profiles, never raw material identity rows. */
    public static List<UniversalProcessingRecipe> all() {
        return Snapshot.RECIPES;
    }

    private static RecipeMaterialOutputs.FormResolver formResolver(CompleteContentCatalog catalog) {
        return CatalogRecipeFormResolver::resolve;
    }

    public static List<UniversalProcessingRecipe> rollingMill(
        CompleteContentCatalog catalog, Collection<RuleMaterialProfile> profiles
    ) {
        List<UniversalProcessingRecipe> recipes = new ArrayList<>();
        // Preserve declared source branch order; recipe IDs independently determine match priority.
        for (boolean easy : List.of(false, true)) {
            for (RollingPair pair : ROLLING) {
                for (RuleMaterialProfile profile : profiles) {
                    if (profile.hasProperty("INVALID_MATERIAL") || profile.hasProperty("ANTIMATTER")
                        || profile.hasProperty("COATED") || !profile.hasProperty("SMITHABLE")
                        || easy != (profile.hasProperty("FURNACE") || profile.hasProperty("SOFT"))
                        || !catalog.supports(profile.materialId(), pair.input())
                        || !catalog.supports(profile.materialId(), pair.output())) {
                        continue;
                    }
                    long ticks = easy ? pair.easyTicks() : scaledTicks(pair, profile.toolQuality());
                    int sourceLine = easy ? pair.easyLine() : pair.hardLine();
                    Map<NamespacedId, String> component = materialComponent(profile.materialId());
                    recipes.add(new UniversalProcessingRecipe(
                        RecipeId.gt6Modern("forming/handlers_" + sourceLine + "/"
                            + profile.materialId().value().path()),
                        StarterRecipeMaps.ROLLING_MILL,
                        List.of(new RecipeIngredient(new RecipeItemSelector.Item(
                            formItem(pair.input()), component), 1)),
                        List.of(new RecipeItemStack(formItem(pair.output()), 1, Set.of(), component,
                            new RecipeComponentPatch(component, Set.of()), Optional.empty())),
                        CHANCES_FULL, List.of(), List.of(), ticks,
                        new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION, 16),
                        0, ROLLING_FLAGS
                    ));
                }
            }
        }
        return List.copyOf(recipes);
    }

    private static long scaledTicks(RollingPair pair, int toolQuality) {
        long units = MaterialAmount.ofWholeFraction(pair.numerator(), pair.denominator()).units();
        long factor = Math.multiplyExact(256, Math.addExact((long) toolQuality, 1));
        long product = Math.multiplyExact(units, factor);
        long whole = MaterialAmount.UNITS_PER_WHOLE;
        return Math.max(1, product / whole + (product % whole == 0 ? 0 : 1));
    }

    private static NamespacedId formItem(String form) {
        return new NamespacedId("gt6modern", "form_" + form);
    }

    private static Map<NamespacedId, String> materialComponent(MaterialId material) {
        return Map.of(MATERIAL_COMPONENT, "\"" + material + "\"");
    }

    private record RollingPair(
        int hardLine, int easyLine, String input, String output,
        long numerator, long denominator, long easyTicks
    ) {
    }
}
