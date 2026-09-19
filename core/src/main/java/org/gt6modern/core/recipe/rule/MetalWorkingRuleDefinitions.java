// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.rule.PrefixRecipeRule.FormAmount;

/** All 62 pinned wire/bending/cluster/former/lathe/sharpening template declarations. */
public final class MetalWorkingRuleDefinitions {
    public record SourceRule(int sourceLine, String legacySymbol, String conditionSource, PrefixRecipeRule template) {
        public String sourceEntryKey() {
            return "source/" + FormingRuleCatalog.LEGACY_SOURCE + "#L" + sourceLine + "#"
                + legacySymbol + "@" + FormingRuleCatalog.LEGACY_COMMIT;
        }
    }
    private record Condition(String source, Predicate<RuleMaterialProfile> predicate) {}
    private static final List<SourceRule> RULES = definitions();
    private MetalWorkingRuleDefinitions() {}
    public static List<SourceRule> all() { return RULES; }

    private static List<SourceRule> definitions() {
        List<SourceRule> result = new ArrayList<>();
        String[] wireInputs = {"stick", "stick_long", "ingot", "compressed"};
        String[] wireOutputs = {"wire_fine", "wire_fine", "wire_gt01", "wire_gt01"};
        long[] wireCounts = {4, 8, 2, 2};
        long[] wireTicks = {8, 16, 16, 16};
        for (int index = 0; index < wireInputs.length; index++) {
            pair(result, "Wiremill", "wiremill", 287 + index, 292 + index, wireInputs[index], 1,
                wireOutputs[index], wireCounts[index], 128, wireTicks[index], false, true, true, false, false);
        }
        String[] bendInputs = {"plate", "stick", "stick_long", "wire_fine"};
        String[] bendOutputs = {"plate_curved", "ring", "spring", "spring_small"};
        long[] bendInCounts = {1, 1, 1, 2};
        long[] bendOutCounts = {1, 2, 1, 1};
        long[] bendTicks = {16, 4, 16, 4};
        for (int index = 0; index < bendInputs.length; index++) {
            pair(result, "RollBender", "roll_bender", 298 + index, 303 + index, bendInputs[index], bendInCounts[index],
                bendOutputs[index], bendOutCounts[index], 256, bendTicks[index], false, false, true, false, false);
        }
        pair(result, "ClusterMill", "cluster_mill", 309, 311, "plate", 1, "foil", 4, 256, 16,
            false, false, true, false, false);
        pair(result, "RollFormer", "roll_former", 314, 316, "plate", 1, "rail_gt", 4, 64, 16,
            false, true, true, false, false);

        String[] latheInputs = {"bolt", "nugget", "plate_gem", "plate_gem", "lens", "gem", "ingot", "billet",
            "boule_gt", "gem_chipped", "gem_flawed"};
        String[] latheOutputs = {"screw", "round", "lens", "ring", "ring", "stick", "stick", "stick",
            "stick_long", "bolt", "bolt"};
        long[] latheCounts = {1, 1, 1, 1, 1, 1, 1, 1, 3, 1, 3};
        long[] latheTicks = {2, 1, 16, 16, 16, 16, 16, 16, 64, 4, 8};
        for (int index = 0; index < latheInputs.length; index++) {
            pair(result, "Lathe", "lathe", 371 + index, 383 + index, latheInputs[index], 1,
                latheOutputs[index], latheCounts[index], 64, latheTicks[index], true, true, false,
                index == 1 || index >= 5, index == 3);
        }

        String[] sharpeningInputs = {"nugget", "plate_gem", "gem", "ingot", "billet", "gem_chipped", "rock_gt"};
        String[] sharpeningOutputs = {"round", "lens", "stick", "stick", "stick", "tool_head_arrow", "tool_head_arrow"};
        long[] sharpeningCounts = {1, 1, 1, 1, 1, 2, 8};
        for (int index = 0; index < sharpeningInputs.length; index++) {
            boolean stone = index == 6;
            var condition = new Condition("new And(ANTIMATTER.NOT, COATED.NOT" + (stone ? ", STONE" : "") + ")",
                material -> !material.hasProperty("ANTIMATTER") && !material.hasProperty("COATED")
                    && (!stone || material.hasProperty("STONE")));
            add(result, "Sharpening", "sharpening", 396 + index, sharpeningInputs[index], 1,
                sharpeningOutputs[index], sharpeningCounts[index], 0, 256, true, condition, List.of(10000, 7500));
        }
        String[] heads = {"arrow", "saw", "chisel", "sword", "pickaxe", "shovel", "spade", "universal_spade",
            "axe", "axe_double", "hoe", "sense", "plow"};
        var rawCondition = new Condition("ANTIMATTER.NOT", material -> !material.hasProperty("ANTIMATTER"));
        for (int index = 0; index < heads.length; index++) {
            add(result, "Sharpening", "sharpening", 403 + index, "tool_head_raw_" + heads[index], 1,
                "tool_head_" + heads[index], 1, 0, 16, true, rawCondition, List.of(10000));
        }
        result.sort(Comparator.comparingInt(SourceRule::sourceLine));
        return List.copyOf(result);
    }

    private static void pair(List<SourceRule> rules, String legacyMap, String map, int hardLine, int easyLine,
            String input, long inputCount, String output, long outputCount, long multiplier, long easyTicks,
            boolean pulverizedRemains, boolean excludeCoated, boolean smithable, boolean excludeLayered, boolean excludeLens) {
        add(rules, legacyMap, map, hardLine, input, inputCount, output, outputCount, 0, multiplier, pulverizedRemains,
            working(false, excludeCoated, smithable, excludeLayered, excludeLens), List.of(10000));
        add(rules, legacyMap, map, easyLine, input, inputCount, output, outputCount, easyTicks, 0, pulverizedRemains,
            working(true, excludeCoated, smithable, excludeLayered, excludeLens), List.of(10000));
    }

    private static Condition working(boolean easy, boolean excludeCoated, boolean smithable,
                                     boolean excludeLayered, boolean excludeLens) {
        String source = "new And(ANTIMATTER.NOT" + (excludeCoated ? ", COATED.NOT" : "")
            + (smithable ? ", SMITHABLE" : "") + ", tEasyWorkable" + (easy ? "" : ".NOT")
            + (excludeLayered ? ", LAYERED.NOT" : "") + (excludeLens ? ", lens.NOT" : "") + ")";
        return new Condition(source, material -> !material.hasProperty("ANTIMATTER")
            && (!excludeCoated || !material.hasProperty("COATED"))
            && (!smithable || material.hasProperty("SMITHABLE"))
            && easy == (material.hasProperty("FURNACE") || material.hasProperty("SOFT"))
            && (!excludeLayered || !material.hasProperty("LAYERED"))
            // OP.lens186 uses the LENSES condition, not whether an item happens to be registered.
            && (!excludeLens || !material.hasProperty("LENSES")));
    }

    private static void add(List<SourceRule> rules, String legacyMap, String map, int line,
            String input, long inputCount, String output, long outputCount, long duration, long multiplier,
            boolean pulverizedRemains, Condition condition, List<Integer> chances) {
        var template = new PrefixRecipeRule(RecipeId.parse("gt6modern:forming/handlers_" + line),
            RecipeMapId.parse("gt6modern:" + map), List.of(form(input, inputCount)), List.of(form(output, outputCount)),
            List.of(), List.of(), chances, List.of(), List.of(), duration, multiplier,
            new EnergyRequirement(map.equals("sharpening") ? StarterEnergyTypes.KINETIC_PUSH : StarterEnergyTypes.KINETIC_ROTATION, 16),
            false, pulverizedRemains, PrefixRecipeRule.Transform.IDENTITY, condition.predicate());
        rules.add(new SourceRule(line, "RM." + legacyMap + ".add", condition.source(), template));
    }

    private static FormAmount form(String path, long count) {
        return new FormAmount(path, RuleMaterialProfiles.formAmount(path), count);
    }
}

