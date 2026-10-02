// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Machine rules for the modern-owned WoodEntry identities in Woods165-180. */
public final class WoodLogProcessingRuleDefinitions {
    private static final NamespacedId MATERIAL = NamespacedId.parse("gt6modern:material_id");
    private static final NamespacedId BLOCK_STATE = NamespacedId.parse("minecraft:block_state");
    private static final CompleteFluidCatalog FLUIDS = CompleteFluidCatalog.loadDefault();
    private static final List<UniversalProcessingRecipe> RULES = definitions();

    private WoodLogProcessingRuleDefinitions() {}

    public static List<UniversalProcessingRecipe> all() {
        return RULES;
    }

    private static List<UniversalProcessingRecipe> definitions() {
        var result = new ArrayList<UniversalProcessingRecipe>();
        for (var log : logs()) {
            var input = item(log.log(), log.logVariant(), 1);
            if (log.beam() != null) addPressureWashing(result, log, input);
            addSawing(result, log, input);
            if (log.hasStick()) {
                result.add(recipe(170, log, StarterRecipeMaps.LATHE, input,
                    List.of(form("stick_long", log.material(), 4), form("dust", log.material(), 1)),
                    List.of(), List.of(), 80, 16, "lathe"));
            }
            if (log.charcoal() > 0 || log.creosote() > 0) {
                var outputs = new ArrayList<RecipeItemStack>();
                for (int count = 0; count < log.charcoal(); count++) {
                    outputs.add(exact("minecraft:charcoal", 1));
                }
                var fluids = log.creosote() == 0 ? List.<FluidVolume>of()
                    : List.of(new FluidVolume(requireFluid("creosote"), log.creosote()));
                result.add(recipe(179, log, StarterRecipeMaps.COKE_OVEN, input, outputs, List.of(), fluids,
                    3600, 0, "coke_oven"));
            }
        }
        return List.copyOf(result);
    }

    private static void addPressureWashing(List<UniversalProcessingRecipe> result, LogSpec log,
                                           RecipeItemStack input) {
        var fluids = List.of(
            org.gt6modern.core.fluid.StarterFluids.WATER,
            requireFluid("potion.mineralwater"),
            requireFluid("ic2distilledwater"),
            requireFluid("spectral_dew"));
        for (var fluid : fluids) {
            result.add(recipe(167, log, StarterRecipeMaps.PRESSURE_WASHER, input,
                List.of(item(log.beam(), log.beamVariant(), 1), log.bark()),
                List.of(new FluidVolume(fluid, 200)), List.of(), 64, 16,
                "pressure_wash_" + fluid.value().path()));
        }
    }

    private static void addSawing(List<UniversalProcessingRecipe> result, LogSpec log, RecipeItemStack input) {
        var fluids = List.of(
            new SawFluid(org.gt6modern.core.fluid.StarterFluids.WATER, 16, 512),
            new SawFluid(requireFluid("spectral_dew"), 16, 512),
            new SawFluid(requireFluid("potion.mineralwater"), 16, 512),
            new SawFluid(requireFluid("ic2distilledwater"), 12, 384),
            new SawFluid(requireFluid("lubricant"), 4, 128));
        for (var fluid : fluids) {
            result.add(recipe(169, log, StarterRecipeMaps.CUTTER, input,
                List.of(item(log.plank(), log.plankVariant(), log.plankBuzz()), log.bark()),
                List.of(new FluidVolume(fluid.id(), fluid.amount())), List.of(), fluid.duration(), 16,
                "sawing_" + fluid.id().value().path()));
        }
    }

    private static UniversalProcessingRecipe recipe(int line, LogSpec log, RecipeMapId map,
                                                     RecipeItemStack input, List<RecipeItemStack> outputs,
                                                     List<FluidVolume> fluidInputs,
                                                     List<FluidVolume> fluidOutputs,
                                                     long duration, long energy,
                                                     String branch) {
        return new UniversalProcessingRecipe(RecipeId.gt6Modern(
            "forming/woods/source_%04d/%s/variant_%d/%s".formatted(line,
                NamespacedId.parse(log.log()).path(), log.logVariant(), branch)), map,
            List.of(ingredient(input)), outputs, null, fluidInputs, fluidOutputs, duration,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, energy), 0, RecipeFlags.LEGACY_DEFAULTS);
    }

    private static RecipeIngredient ingredient(RecipeItemStack stack) {
        return new RecipeIngredient(new RecipeItemSelector.Item(stack.itemId(), stack.components()), stack.itemCount());
    }

    private static RecipeItemStack form(String form, String material, long count) {
        var components = Map.of(MATERIAL, "\"gt6modern:" + material + "\"");
        return new RecipeItemStack(MaterialFormKeys.formItemId(form), count, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }

    private static RecipeItemStack exact(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static RecipeItemStack item(String id, int variant, long count) {
        var item = NamespacedId.parse(id);
        if (item.namespace().equals("minecraft") || item.path().startsWith("planks2")
                || item.path().startsWith("beam_c")) return exact(id, count);
        var components = Map.of(BLOCK_STATE, "{\"variant\":\"" + variant + "\"}");
        return new RecipeItemStack(item, count, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }

    private static FluidId requireFluid(String sourceName) {
        return FLUIDS.resolveLegacyName(sourceName).orElseThrow(
            () -> new IllegalArgumentException("Missing source Woods fluid " + sourceName)).id();
    }

    private static String material(String symbol) {
        return MaterialCatalog.loadDefault().resolveLegacySymbol(symbol).orElseThrow().id().value().path();
    }

    private static List<LogSpec> logs() {
        var result = new ArrayList<LogSpec>();
        result.add(vanilla("oak", "beam_1", 0, "MT.WOODS.Oak"));
        result.add(vanilla("spruce", "beam_1", 1, "MT.WOODS.Spruce"));
        result.add(vanilla("birch", "beam_1", 2, "MT.WOODS.Birch"));
        result.add(vanilla("jungle", "beam_1", 3, "MT.WOODS.Jungle"));
        result.add(vanilla("acacia", "beam_2", 0, "MT.WOODS.Acacia"));
        result.add(vanilla("dark_oak", "beam_2", 1, "MT.WOODS.DarkOak"));

        addPair(result, "log_a", 0, "beam_a", 0, "planks", 0, "MT.WoodRubber", bark(), 6, 1, 350);
        addPair(result, "log_a", 1, "beam_a", 1, "planks", 1, "MT.WOODS.Maple", bark(), 6, 1, 400);
        addPair(result, "log_a", 2, "beam_a", 2, "planks", 2, "MT.WOODS.Willow", bark(), 6, 2, 500);
        addPair(result, "log_a", 3, "beam_a", 3, "planks", 3, "MT.WOODS.BlueMahoe", bark(), 6, 1, 250);
        addPair(result, "log_a", 12, "beam_a", 0, "planks", 0, "MT.WoodRubber", bark(), 6, 1, 350);
        addPair(result, "log_a", 13, "beam_a", 1, "planks", 1, "MT.WOODS.Maple", bark(), 6, 1, 400);
        addPair(result, "log_a", 14, "beam_a", 2, "planks", 2, "MT.WOODS.Willow", bark(), 6, 2, 500);
        addPair(result, "log_a", 15, "beam_a", 3, "planks", 3, "MT.WOODS.BlueMahoe", bark(), 6, 1, 250);
        addPair(result, "log_b", 0, "beam_b", 0, "planks", 4, "MT.WOODS.Hazel", bark(), 6, 1, 250);
        addPair(result, "log_b", 1, "beam_b", 1, "planks", 5, "MT.WOODS.Cinnamon",
            exact("gt6modern:standalone_multi_item_food_280", 1), 6, 1, 250);
        addPair(result, "log_b", 2, "beam_b", 2, "planks", 6, "MT.WOODS.Coconut", bark(), 6, 1, 250);
        addPair(result, "log_b", 3, "beam_b", 3, "planks", 7, "MT.WOODS.Rainbowood", bark(), 6, 1, 500);
        addPair(result, "log_b", 12, "beam_b", 0, "planks", 4, "MT.WOODS.Hazel", bark(), 6, 1, 250);
        addPair(result, "log_b", 13, "beam_b", 1, "planks", 5, "MT.WOODS.Cinnamon",
            exact("gt6modern:standalone_multi_item_food_280", 1), 6, 1, 250);
        addPair(result, "log_b", 14, "beam_b", 2, "planks", 6, "MT.WOODS.Coconut", bark(), 6, 1, 250);
        addPair(result, "log_b", 15, "beam_b", 3, "planks", 7, "MT.WOODS.Rainbowood", bark(), 6, 1, 500);
        addPair(result, "log_c", 0, "beam_c", 0, "planks2", 0, "MT.WOODS.BlueSpruce", bark(), 6, 1, 250);
        addPair(result, "log_c", 12, "beam_c", 0, "planks2", 0, "MT.WOODS.BlueSpruce", bark(), 6, 1, 250);

        addBeamlessPair(result, 0, 12, "MT.WOODS.Dead", exact("gt6modern:standalone_multi_item_food_12201", 1));
        addBeamlessPair(result, 1, 13, "MT.WOODS.Rotten", form("dust", material("MT.WOODS.Rotten"), 1));
        addBeamlessPair(result, 2, 14, "MT.WOODS.Mossy", form("dust", material("MT.WOODS.Mossy"), 1));
        addBeamlessPair(result, 3, 15, "MT.WOODS.Frozen", form("dust", material("MT.Ice"), 1));
        return List.copyOf(result);
    }

    private static LogSpec vanilla(String wood, String beam, int variant, String materialSymbol) {
        return new LogSpec("minecraft:" + wood + "_log", 0, "gt6modern:" + beam, variant,
            "minecraft:" + wood + "_planks", 0, material(materialSymbol), bark(), 6, true, 1, 250);
    }

    private static void addPair(List<LogSpec> result, String log, int logVariant, String beam, int beamVariant,
                                String plank, int plankVariant, String materialSymbol, RecipeItemStack bark,
                                int plankBuzz, int charcoal, int creosote) {
        String material = material(materialSymbol);
        result.add(new LogSpec("gt6modern:" + log, logVariant, "gt6modern:" + beam, beamVariant,
            "gt6modern:" + plank, plankVariant, material, bark, plankBuzz, true, charcoal, creosote));
        result.add(new LogSpec("gt6modern:" + log + "_fireproof", logVariant,
            "gt6modern:" + beam + "_fireproof", beamVariant, "gt6modern:" + plank + "_fireproof",
            plankVariant, material, bark, plankBuzz, true, charcoal, creosote));
    }

    private static void addBeamlessPair(List<LogSpec> result, int logVariant, int plankVariant,
                                        String materialSymbol, RecipeItemStack bark) {
        String material = material(materialSymbol);
        result.add(new LogSpec("gt6modern:log_1", logVariant, null, 0, "gt6modern:planks", plankVariant,
            material, bark, 3, false, 1, 50));
        result.add(new LogSpec("gt6modern:log_1_fireproof", logVariant, null, 0,
            "gt6modern:planks_fireproof", plankVariant, material, bark, 3, false, 1, 50));
    }

    private static RecipeItemStack bark() {
        return form("dust", material("MT.Bark"), 1);
    }

    private record LogSpec(String log, int logVariant, String beam, int beamVariant,
                           String plank, int plankVariant, String material, RecipeItemStack bark,
                           int plankBuzz, boolean hasStick, int charcoal, int creosote) {}
    private record SawFluid(FluidId id, long amount, long duration) {}
}

