// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import java.util.Map;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidTag;
import org.gt6modern.core.fluid.FluidTags;
import org.gt6modern.core.fluid.FluidTag;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Crops' twenty-four biomass calls and the complete RM682-704 fluid helper. */
final class FoodBiomassRuleCatalog {
    private record Call(int line, List<String> names, int size, int speed, boolean excludeDust) {}
    private record FluidCase(int helperLine, FluidId input, long outputNumerator, int speedFactor) {}
    private static final CompleteFluidCatalog FLUIDS = CompleteFluidCatalog.loadDefault();
    private static final List<Call> CALLS = List.of(
        call(75, "bamboo", 4, 64, false),
        call(88, "baleGrassRotten", 1, 16, false), call(99, "baleGrassMoldy", 1, 16, false),
        call(110, "baleGrassDry", 1, 64, false), call(122, "baleGrass", 1, 64, false),
        call(126, "itemGrassRotten", 9, 16, false), call(130, "itemGrassMoldy", 9, 16, false),
        call(134, "itemGrassDry|cropStraw", 9, 64, false), call(139, "itemGrass", 9, 64, false),
        call(150, "itemPlantRemains", 8, 64, false),
        call(162, "cropRice|cropWildRice", 9, 64, true), call(168, "baleRice", 1, 64, false),
        call(178, "cropOats", 9, 64, true), call(184, "baleOats", 1, 64, false),
        call(195, "cropAbyssalOats", 9, 64, true), call(202, "baleAbyssalOats", 1, 64, false),
        call(212, "cropBarley", 9, 64, true), call(218, "baleBarley", 1, 64, false),
        call(228, "cropRye", 9, 64, true), call(234, "baleRye", 1, 64, false),
        call(244, "cropWheat", 9, 64, true), call(250, "baleWheat", 1, 64, false));
    private static final List<FluidCase> FLUID_CASES = fluids();

    private FoodBiomassRuleCatalog() {}

    static void append(List<RecipeItemStack> registrations, Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources) {
        for (var member : RuleMaterialProfiles.members("FlourGrains")) {
            FoodMaterialItems.resolve(member.materialId(), "dust", 9).ifPresent(input ->
                add(42, input, 9, 64, "material_dust", recipes, sources));
            FoodMaterialItems.resolve(member.materialId(), "block_dust", 1).ifPresent(input ->
                add(43, input, 1, 64, "material_block_dust", recipes, sources));
        }
        var names = new java.util.LinkedHashSet<String>();
        CALLS.forEach(call -> names.addAll(call.names()));
        var registry = new OreDictionaryRuleRegistry();
        int ordinal = 0;
        for (var stack : registrations) {
            for (String name : names) {
                if (stack.tags().contains(FoodCropRuleCatalog.tag(name))) {
                    registry.register(String.format(java.util.Locale.ROOT, "%08d", ordinal++) + "/" + name, name, stack);
                }
            }
        }
        for (var call : CALLS) {
            registry.listen("f05_biomass_l" + call.line(), call.names(), event -> {
                var input = event.stack();
                if (call.excludeDust() && (input.tags().contains(NamespacedId.parse("gt6modern:forms/dust"))
                        || input.itemId().equals(NamespacedId.parse("gt6modern:form_dust"))
                        || input.materialForm().map(variant -> variant.form().id().toString()
                            .equals("gt6modern:dust")).orElse(false))) return;
                add(call.line(), input, call.size(), call.speed(), FoodCropRuleCatalog.tag(event.name()).path().replace('/', '_'), recipes, sources);
            });
        }
    }

    private static void add(int line, RecipeItemStack input, int size, int speed, String callback,
            Map<RecipeId, UniversalProcessingRecipe> recipes, Map<RecipeId, FoodRecipeSource> sources) {
        String identity = input.itemId().toString().replace(':', '_')
            + (input.components().isEmpty() ? "" : "_" + java.util.HexFormat.of().formatHex(
                new java.util.TreeMap<>(input.components()).toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        var outputFluid = fluid("ic2biomass"); // Loader_Fluids84 creates it even without IC2.
        for (var fluidCase : FLUID_CASES) {
            var id = RecipeId.gt6Modern("fermenter/f05_crop_l" + line + "_" + callback + "_" + identity
                + "_rm" + fluidCase.helperLine() + "_" + fluidCase.input().toString().replace(':', '_'));
            var recipe = new UniversalProcessingRecipe(id, StarterRecipeMaps.FERMENTER,
                List.of(new RecipeIngredient(FoodMaterialItems.selector(input), 1)), List.of(), List.of(),
                List.of(new FluidVolume(fluidCase.input(), 1080 / size)),
                List.of(new FluidVolume(outputFluid, fluidCase.outputNumerator() / size)),
                (long) speed * fluidCase.speedFactor() / size,
                new EnergyRequirement(StarterEnergyTypes.HEAT, 16), 0, new RecipeFlags(false, true, true));
            var previous = recipes.putIfAbsent(id, recipe);
            if (previous != null && !previous.equals(recipe)) throw new IllegalArgumentException("Conflicting biomass recipe " + id);
            sources.put(id, new FoodRecipeSource("source/src/main/java/gregtech/loaders/c/Loader_Recipes_Crops.java#L"
                + line + "#RM.biomass@" + FoodRecipeSource.PINNED_COMMIT,
                "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Crops.java", Integer.toString(line),
                "RM.biomass", FoodRecipeSource.PINNED_COMMIT));
        }
    }

    private static List<FluidCase> fluids() {
        var result = new java.util.ArrayList<FluidCase>();
        result.add(new FluidCase(688, fluid("rottendrink"), 3240, 2));
        result.add(new FluidCase(689, fluid("mushroomsoup"), 3240, 2));
        // Vanilla water is outside CompleteFluidCatalog; all other actual source family members are cataloged.
        result.add(new FluidCase(691, FluidId.parse("minecraft:water"), 1080, 4));
        // The catalog maps legacy WATER to FluidTags.WATER, but every other legacy family to
        // "legacy/<lowercased name>" (CompleteFluidCatalog.fluidTag). Water therefore needs the
        // constant while milk/juice/honey keep the generated legacy tag.
        family(result, FluidTags.WATER, 691, 1080, 4, false);
        result.add(new FluidCase(692, fluid("potion.mineralwater"), 1080, 4));
        family(result, FluidTag.gt6Modern("legacy/milk"), 694, 2160, 3, false);
        family(result, FluidTag.gt6Modern("legacy/juice"), 696, 3240, 3, true);
        result.add(new FluidCase(697, fluid("potion.idunsapplejuice"), 210600, 1));
        result.add(new FluidCase(698, fluid("potion.goldenapplejuice"), 29160, 1));
        result.add(new FluidCase(699, fluid("goldencarrotjuice"), 6480, 1));
        family(result, FluidTag.gt6Modern("legacy/honey"), 701, 3240, 3, false);
        result.add(new FluidCase(702, fluid("honeydew"), 3240, 2));
        result.add(new FluidCase(703, fluid("royaljelly"), 12560, 2));
        // One case per input fluid: a fluid may belong to several legacy families and the fixed
        // cases overlap them, so keep the first occurrence deterministically.
        var byInput = new java.util.LinkedHashMap<FluidId, FluidCase>();
        for (FluidCase fluidCase : result) byInput.putIfAbsent(fluidCase.input(), fluidCase);
        return List.copyOf(byInput.values());
    }

    private static void family(List<FluidCase> target, FluidTag tag, int line, int numerator, int speedFactor,
            boolean excludeGolden) {
        var excluded = new java.util.HashSet<FluidId>(excludeGolden ? java.util.Set.of(
            fluid("potion.idunsapplejuice"), fluid("potion.goldenapplejuice"),
            fluid("goldencarrotjuice")) : java.util.Set.<FluidId>of());
        // Vanilla water is already emitted as its own fixed case above; the catalog water family
        // also contains it, so it must not be produced twice.
        excluded.add(FluidId.parse("minecraft:water"));
        for (var entry : FLUIDS.entries()) {
            boolean alreadyAdded = target.stream().anyMatch(c -> c.input().equals(entry.id()));
            if (entry.definition().tags().contains(tag) && !excluded.contains(entry.id()) && !alreadyAdded) {
                target.add(new FluidCase(line, entry.id(), numerator, speedFactor));
            }
        }
    }

    private static FluidId fluid(String legacyName) {
        return FLUIDS.resolveLegacyName(legacyName).orElseThrow().id();
    }

    private static Call call(int line, String names, int size, int speed, boolean excludeDust) {
        return new Call(line, List.of(names.split("\\|")), size, speed, excludeDust);
    }
}
