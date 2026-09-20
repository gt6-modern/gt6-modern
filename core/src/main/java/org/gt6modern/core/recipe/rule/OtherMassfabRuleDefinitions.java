// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidCatalogEntry;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialCatalogEntry;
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

/** Catalog-backed expansion of the 41 Massfab source registrations at Other L898-986. */
public final class OtherMassfabRuleDefinitions {
    public static final String LEGACY_SOURCE = "src/main/java/gregtech/loaders/c/Loader_Recipes_Other.java";
    public static final String LEGACY_COMMIT = FormingRuleCatalog.LEGACY_COMMIT;
    private static final CompleteContentCatalog CONTENT = CompleteContentCatalog.loadDefault();
    private static final MaterialCatalog MATERIALS = MaterialCatalog.loadDefault();
    private static final CompleteFluidCatalog FLUIDS = CompleteFluidCatalog.loadDefault();
    private static final RecipeFlags OPTIMIZED = new RecipeFlags(false, true, true);
    private static final Set<Integer> OPTIONAL_TE_LINES = Set.of(
        898, 899, 900, 901, 902, 903, 904, 905, 906, 907, 908, 909, 910, 911);
    private static final List<UniversalProcessingRecipe> ALL = definitions();

    private OtherMassfabRuleDefinitions() {}

    public static List<UniversalProcessingRecipe> all() {
        return ALL;
    }

    /** Conditional Thermal Expansion calls retained as source-owned but inactive without a carrier. */
    public static Set<Integer> unavailableOptionalSourceLines() {
        return OPTIONAL_TE_LINES;
    }

    private static List<UniversalProcessingRecipe> definitions() {
        var result = new ArrayList<UniversalProcessingRecipe>();
        addNativeEnder(result);
        addElementExpansion(result);
        return List.copyOf(result);
    }

    private static void addNativeEnder(List<UniversalProcessingRecipe> result) {
        String[] dilithiumForms = {"dustDiv72", "dustTiny", "dustSmall", "dust", "gem", "blockDust", "blockGem"};
        long[] dilithiumDurations = {144, 1_152, 2_592, 10_368, 20_736, 93_312, 186_624};
        long[] dilithiumAmounts = {1_000, 80_000, 180_000, 720_000, 1_440_000, 6_480_000, 12_960_000};
        String[] debrisForms = {"dustDiv72", "dustTiny", "dustSmall", "dust", "ingot", "blockDust", "blockIngot"};
        long[] debrisDurations = {144, 1_152, 2_592, 10_368, 10_368, 93_312, 93_312};
        long[] debrisAmounts = {1_000, 8_000, 18_000, 72_000, 72_000, 648_000, 648_000};
        var ender = legacyFluid("molten.enderpearl");
        addFixedRows(result, 915, material("MT.Dilithium"), dilithiumForms,
            dilithiumDurations, dilithiumAmounts, ender);
        addFixedRows(result, 922, material("MT.AncientDebris"), debrisForms,
            debrisDurations, debrisAmounts, ender);
    }

    private static void addFixedRows(List<UniversalProcessingRecipe> result, int firstLine,
            MaterialId material, String[] legacyForms, long[] durations, long[] amounts,
            FluidCatalogEntry outputFluid) {
        for (int index = 0; index < legacyForms.length; index++) {
            String legacyForm = legacyForms[index];
            RecipeItemStack input = form(material, legacyForm, 1).orElseThrow(() ->
                new IllegalStateException("Unavailable Massfab input " + material + "/" + legacyForm));
            result.add(recipe(firstLine + index, material.value().path(), List.of(ingredient(input)),
                List.of(), List.of(new FluidVolume(outputFluid.id(), amounts[index])),
                durations[index], 16, 0));
        }
    }

    private static void addElementExpansion(List<UniversalProcessingRecipe> result) {
        List<ItemShape> shapes = List.of(
            new ItemShape(971, "dust", 1), new ItemShape(972, "ingot", 1),
            new ItemShape(973, "plate", 1), new ItemShape(974, "plateGem", 1),
            new ItemShape(975, "gem", 1), new ItemShape(977, "blockDust", 9),
            new ItemShape(978, "blockIngot", 9), new ItemShape(979, "blockPlate", 9),
            new ItemShape(980, "blockPlateGem", 9), new ItemShape(981, "blockGem", 9));
        for (MaterialCatalogEntry material : MATERIALS.entries()) {
            Set<String> properties = RuleMaterialProfiles.require(material.id()).properties();
            if (!properties.contains("ELEMENT") || properties.contains("ANTIMATTER")) continue;
            NuclearStats stats = nuclearStats(material);
            if (stats.protons() + stats.neutrons() <= 0) continue;
            for (ItemShape shape : shapes) {
                form(material.id(), shape.legacyForm(), 1).ifPresent(input -> result.add(recipe(
                    shape.line(), material.id().value().path(), List.of(ingredient(input)), List.of(),
                    matterOutputs(stats, shape.materialMultiplier()),
                    duration(stats, shape.materialMultiplier()), 1, 0)));
            }
            for (FluidCatalogEntry fluid : FLUIDS.entries()) {
                if (!fluid.materialId().equals(material.id().toString())) continue;
                int line = switch (fluid.phase()) {
                    case LIQUID -> 984;
                    case GAS -> 985;
                    case PLASMA -> 986;
                    case SOLID -> -1;
                };
                if (line < 0) continue;
                result.add(recipe(line, material.id().value().path(), List.of(),
                    List.of(new FluidVolume(fluid.id(), fluid.amountPerMaterialUnitMb())),
                    matterOutputs(stats, 1), duration(stats, 1), 1, 0));
            }
        }
    }

    private static UniversalProcessingRecipe recipe(int line, String materialPath,
            List<RecipeIngredient> itemInputs, List<FluidVolume> fluidInputs,
            List<FluidVolume> fluidOutputs, long duration, long euPerTick, int selector) {
        String id = "f04/other/massfab/source_%04d".formatted(line)
            + (line >= 969 ? "/" + materialPath : "");
        return new UniversalProcessingRecipe(RecipeId.gt6Modern(id),
            StarterRecipeMaps.MASSFAB, itemInputs, List.of(), List.of(), fluidInputs, fluidOutputs,
            duration, new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, euPerTick),
            0, OPTIMIZED, selector);
    }

    private static long duration(NuclearStats stats, long multiplier) {
        return Math.multiplyExact(Math.multiplyExact(stats.protons() + stats.neutrons(), 131_072), multiplier);
    }

    private static List<FluidVolume> matterOutputs(NuclearStats stats, long multiplier) {
        var result = new ArrayList<FluidVolume>(2);
        if (stats.protons() > 0) result.add(new FluidVolume(
            legacyFluid("chargedmatter").id(), Math.multiplyExact(stats.protons(), multiplier)));
        if (stats.neutrons() > 0) result.add(new FluidVolume(
            legacyFluid("neutralmatter").id(), Math.multiplyExact(stats.neutrons(), multiplier)));
        return List.copyOf(result);
    }

    private static NuclearStats nuclearStats(MaterialCatalogEntry material) {
        List<String> arguments = material.factoryArgumentExpressions();
        if (material.factory().equals("unknown")) {
            return new NuclearStats(Long.parseLong(arguments.get(0)) / 10, Long.parseLong(arguments.get(1)));
        }
        for (String expression : material.propertyCallExpressions()) {
            var calls = RuleMaterialExpressions.calls(expression);
            if (!calls.isEmpty() && calls.getFirst().name().equals("setStatsElement")) {
                var stats = calls.getFirst().arguments();
                return new NuclearStats(Long.parseLong(stats.get(0)), Long.parseLong(stats.get(2)));
            }
        }
        return new NuclearStats(Long.parseLong(arguments.get(3)), Long.parseLong(arguments.get(4)));
    }

    private static Optional<RecipeItemStack> form(MaterialId material, String legacyForm, long count) {
        String modernForm = CONTENT.forms().stream().filter(value -> value.legacyId().equals(legacyForm))
            .findFirst().orElseThrow(() -> new IllegalStateException("Unknown source form " + legacyForm)).path();
        var nativeId = nativeTarget(material, modernForm);
        return nativeId.map(id -> item(id, count)).or(() -> CatalogRecipeFormResolver.resolve(material, modernForm, count));
    }

    private static Optional<NamespacedId> nativeTarget(MaterialId material, String form) {
        String key = material + "/" + form;
        return switch (key) {
            case "gt6modern:iron/ingot" -> Optional.of(NamespacedId.parse("minecraft:iron_ingot"));
            case "gt6modern:gold/ingot" -> Optional.of(NamespacedId.parse("minecraft:gold_ingot"));
            case "gt6modern:iron/block_ingot" -> Optional.of(NamespacedId.parse("minecraft:iron_block"));
            case "gt6modern:gold/block_ingot" -> Optional.of(NamespacedId.parse("minecraft:gold_block"));
            default -> Optional.empty();
        };
    }

    private static RecipeIngredient ingredient(RecipeItemStack stack) {
        return new RecipeIngredient(new RecipeItemSelector.Item(stack.itemId(), stack.components()), stack.itemCount());
    }

    private static RecipeItemStack item(NamespacedId id, long count) {
        return new RecipeItemStack(id, count, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static MaterialId material(String symbol) {
        return MATERIALS.resolveLegacySymbol(symbol).orElseThrow().id();
    }

    private static FluidCatalogEntry legacyFluid(String legacyName) {
        return FLUIDS.resolveLegacyName(legacyName).orElseThrow(() ->
            new IllegalStateException("Missing source fluid " + legacyName));
    }

    private record ItemShape(int line, String legacyForm, long materialMultiplier) {}
    private record NuclearStats(long protons, long neutrons) {}
}

