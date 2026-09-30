// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeMapId;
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
            var result = new Canonicalizer.Sink();
            rollingMill(catalog, profiles.values()).forEach(result::add);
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
            return result.snapshot();
        }
    }

    /**
     * Structural slimming of the material-expanded snapshot. Expansion produces millions of
     * equal immutable value objects (identifiers, component maps, item stacks, chance lists);
     * replacing each with one shared canonical instance retains identical {@code equals}
     * semantics while cutting retained memory by roughly an order of magnitude. No observable
     * behavior changes: every type involved is an immutable record or unmodifiable collection
     * with value-based {@code equals}/{@code hashCode}.
     */
    private static final class Canonicalizer {
        private Canonicalizer() {
        }

        /**
         * Collecting sink that canonicalizes each expanded recipe immediately, so the
         * redundant per-recipe value objects become garbage right away instead of the
         * whole unreduced graph staying live until a post-expansion pass.
         */
        private static final class Sink {
            private final Pools pools = new Pools();
            private final List<UniversalProcessingRecipe> recipes = new ArrayList<>();

            void add(UniversalProcessingRecipe recipe) {
                recipes.add(pools.recipe(recipe));
            }

            void addAll(Collection<? extends UniversalProcessingRecipe> additional) {
                for (var recipe : additional) {
                    add(recipe);
                }
            }

            List<UniversalProcessingRecipe> snapshot() {
                return List.copyOf(recipes);
            }
        }

        private static final class Pools {
            private final java.util.Map<NamespacedId, NamespacedId> ids = new java.util.HashMap<>();
            private final java.util.Map<Map<NamespacedId, String>, Map<NamespacedId, String>> componentMaps
                = new java.util.HashMap<>();
            private final java.util.Map<RecipeId, RecipeId> recipeIds = new java.util.HashMap<>();
            private final java.util.Map<RecipeMapId, RecipeMapId> recipeMapIds = new java.util.HashMap<>();
            private final java.util.Map<RecipeItemSelector, RecipeItemSelector> selectors = new java.util.HashMap<>();
            private final java.util.Map<RecipeIngredient, RecipeIngredient> ingredients = new java.util.HashMap<>();
            private final java.util.Map<RecipeItemStack, RecipeItemStack> stacks = new java.util.HashMap<>();
            private final java.util.Map<RecipeComponentPatch, RecipeComponentPatch> patches = new java.util.HashMap<>();
            private final java.util.Map<List<Integer>, List<Integer>> chanceLists = new java.util.HashMap<>();
            private final java.util.Map<List<?>, List<?>> lists = new java.util.HashMap<>();
            private final java.util.Map<FluidVolume, FluidVolume> fluidVolumes = new java.util.HashMap<>();
            private final java.util.Map<EnergyRequirement, EnergyRequirement> energies = new java.util.HashMap<>();
            private final java.util.Map<RecipeFlags, RecipeFlags> flags = new java.util.HashMap<>();

            private NamespacedId id(NamespacedId value) {
                return canonical(ids, value);
            }

            private Map<NamespacedId, String> components(Map<NamespacedId, String> value) {
                return canonical(componentMaps, value);
            }

            private RecipeItemSelector selector(RecipeItemSelector value) {
                if (value instanceof RecipeItemSelector.Item item) {
                    value = new RecipeItemSelector.Item(id(item.itemId()), components(item.components()),
                        item.legacyNbt());
                } else if (value instanceof RecipeItemSelector.Tag tag) {
                    value = new RecipeItemSelector.Tag(id(tag.tagId()), components(tag.components()),
                        tag.legacyNbt());
                }
                return canonical(selectors, value);
            }

            private RecipeItemStack stack(RecipeItemStack value) {
                value = new RecipeItemStack(id(value.itemId()), value.itemCount(), value.tags(),
                    components(value.components()), patch(value.componentPatch()), value.materialForm());
                return canonical(stacks, value);
            }

            private RecipeComponentPatch patch(RecipeComponentPatch value) {
                if (value.added().isEmpty() && value.removed().isEmpty()) {
                    return canonical(patches, value);
                }
                if (value.removed().isEmpty()) {
                    value = new RecipeComponentPatch(components(value.added()), value.removed());
                } else {
                    value = new RecipeComponentPatch(components(value.added()),
                        canonical(removed, value.removed()));
                }
                return canonical(patches, value);
            }

            private final java.util.Map<java.util.Set<NamespacedId>, java.util.Set<NamespacedId>> removed
                = new java.util.HashMap<>();

            private static <T> T canonical(java.util.Map<T, T> pool, T value) {
                T existing = pool.putIfAbsent(value, value);
                return existing == null ? value : existing;
            }

            @SuppressWarnings("unchecked")
            private <E> List<E> list(List<E> value) {
                return (List<E>) canonical(lists, List.copyOf(value));
            }

            UniversalProcessingRecipe recipe(UniversalProcessingRecipe value) {
                List<RecipeIngredient> itemInputs = value.itemInputs().isEmpty()
                    ? value.itemInputs() : list(value.itemInputs().stream().map(this::ingredient).toList());
                List<RecipeItemStack> itemOutputs = value.itemOutputs().isEmpty()
                    ? value.itemOutputs() : list(value.itemOutputs().stream().map(this::stack).toList());
                List<Integer> outputChances = value.outputChances().isEmpty()
                    ? value.outputChances() : canonical(chanceLists, List.copyOf(value.outputChances()));
                List<FluidVolume> fluidInputs = value.fluidInputs().isEmpty()
                    ? value.fluidInputs() : list(value.fluidInputs().stream().map(this::fluid).toList());
                List<FluidVolume> fluidOutputs = value.fluidOutputs().isEmpty()
                    ? value.fluidOutputs() : list(value.fluidOutputs().stream().map(this::fluid).toList());
                return new UniversalProcessingRecipe(
                    canonical(recipeIds, new RecipeId(id(value.id().value()))),
                    canonical(recipeMapIds, value.recipeMapId()), itemInputs, itemOutputs, outputChances,
                    fluidInputs, fluidOutputs, value.durationTicks(), canonical(energies, value.energy()),
                    value.specialValue(), canonical(flags, value.flags()), value.selector(),
                    value.energyProfile());
            }

            private FluidVolume fluid(FluidVolume value) {
                return canonical(fluidVolumes, value);
            }

            private RecipeIngredient ingredient(RecipeIngredient value) {
                return canonical(ingredients, new RecipeIngredient(selector(value.selector()),
                    value.itemCount(), value.returnContainer()));
            }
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
        return MaterialFormKeys.formItemId(form);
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
