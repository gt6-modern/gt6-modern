// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.rule.PrefixRecipeRule.FormAmount;

/** The 34 non-shredding anvil source branches; shared F08 code executes the templates. */
public final class AnvilRuleDefinitions {
    private static final long U = MaterialAmount.UNITS_PER_WHOLE;
    public record SourceRule(int sourceLine, String legacySymbol, String conditionSource, PrefixRecipeRule template) {
        public String sourceEntryKey() {
            return "source/" + FormingRuleCatalog.LEGACY_SOURCE + "#L" + sourceLine + "#"
                + legacySymbol + "@" + FormingRuleCatalog.LEGACY_COMMIT;
        }
    }

    private enum Condition implements Predicate<RuleMaterialProfile> {
        ANTI("new And(ANTIMATTER.NOT)"),
        METAL("new And(ANTIMATTER.NOT, FLAMMABLE.NOT, SMITHABLE, selfforge(), fullforge(), COATED.NOT)"),
        BEND("new And(ANTIMATTER.NOT, SMITHABLE)"),
        BEND_FORGE("new And(ANTIMATTER.NOT, SMITHABLE, selfforge(), fullforge(), COATED.NOT)");
        private final String source;
        Condition(String source) { this.source = source; }
        @Override public boolean test(RuleMaterialProfile material) {
            if (material.hasProperty("ANTIMATTER")) return false;
            if (this == ANTI) return true;
            if (!material.hasProperty("SMITHABLE")) return false;
            if (this == BEND) return true;
            return !material.hasProperty("COATED")
                && material.forging().materialId().equals(material.materialId())
                && material.forging().amount().units() >= U
                && (this != METAL || !material.hasProperty("FLAMMABLE"));
        }
    }

    private static final List<SourceRule> RULES = definitions();
    private AnvilRuleDefinitions() {}
    public static List<SourceRule> all() { return RULES; }

    private static List<SourceRule> definitions() {
        List<SourceRule> result = new ArrayList<>();
        combine(result, 175, "ingot", U, "ingot", U, "ingot_double", 2 * U);
        combine(result, 176, "ingot", U, "ingot_double", 2 * U, "ingot_triple", 3 * U);
        combine(result, 177, "ingot", U, "ingot_triple", 3 * U, "ingot_quadruple", 4 * U);
        combine(result, 178, "ingot", U, "ingot_quadruple", 4 * U, "ingot_quintuple", 5 * U);
        combine(result, 179, "ingot_double", 2 * U, "ingot_double", 2 * U, "ingot_quadruple", 4 * U);
        combine(result, 180, "ingot_double", 2 * U, "ingot_triple", 3 * U, "ingot_quintuple", 5 * U);
        combine(result, 181, "plate", U, "plate", U, "plate_double", 2 * U);
        combine(result, 182, "plate", U, "plate_double", 2 * U, "plate_triple", 3 * U);
        combine(result, 183, "plate", U, "plate_triple", 3 * U, "plate_quadruple", 4 * U);
        combine(result, 184, "plate", U, "plate_quadruple", 4 * U, "plate_quintuple", 5 * U);
        combine(result, 185, "plate_double", 2 * U, "plate_double", 2 * U, "plate_quadruple", 4 * U);
        combine(result, 186, "plate_double", 2 * U, "plate_triple", 3 * U, "plate_quintuple", 5 * U);
        combine(result, 187, "stick", U / 2, "stick", U / 2, "stick_long", U);
        add(result, 188, "anvil", Condition.ANTI, List.of(f("ring", U / 4, 2), f("ring", U / 4, 2)),
            List.of(f("chain", U, 1)), false, false);
        single(result, 191, "anvil", Condition.METAL, f("chunk_gt", U / 4, 1), f("plate_tiny", U / 9, 1), 1);
        single(result, 192, "anvil", Condition.METAL, f("ingot", U, 1), f("plate_steamcraft", U * 2 / 3, 1), 3);
        single(result, 193, "anvil", Condition.METAL, f("ingot_double", U * 2, 1), f("plate", U, 1), 9);
        single(result, 194, "anvil", Condition.METAL, f("ingot_triple", U * 3, 1), f("plate_double", U * 2, 1), 9);
        single(result, 195, "anvil", Condition.METAL, f("ingot_quadruple", U * 4, 1), f("plate_triple", U * 3, 1), 9);
        single(result, 196, "anvil", Condition.METAL, f("ingot_quintuple", U * 5, 1), f("plate_quadruple", U * 4, 1), 9);
        single(result, 197, "anvil", Condition.METAL, f("plate", U, 1), f("casing_small", U / 2, 1), 4);
        single(result, 198, "anvil", Condition.METAL, f("plate_curved", U, 1), f("plate", U, 1), 0);
        single(result, 199, "anvil", Condition.METAL, f("casing_small", U / 2, 1), f("rail_gt", U / 4, 2), 0);
        single(result, 200, "anvil", Condition.ANTI, f("gem_legendary", U * 8, 1), f("gem_exquisite", U * 4, 2), 0);
        single(result, 201, "anvil", Condition.ANTI, f("gem_exquisite", U * 4, 1), f("gem_flawless", U * 2, 2), 0);
        single(result, 202, "anvil", Condition.ANTI, f("gem_flawless", U * 2, 1), f("gem", U, 2), 0);
        single(result, 203, "anvil", Condition.ANTI, f("gem", U, 1), f("gem_flawed", U / 2, 2), 0);
        single(result, 204, "anvil", Condition.ANTI, f("gem_flawed", U / 2, 1), f("gem_chipped", U / 4, 2), 0);
        single(result, 205, "anvil", Condition.ANTI, f("gem_chipped", U / 4, 1), f("dust_small", U / 4, 1), 0);
        single(result, 208, "anvil_bend_big", Condition.BEND, f("plate", U, 1), f("plate_curved", U, 1), 0);
        single(result, 209, "anvil_bend_big", Condition.BEND, f("stick", U / 2, 1), f("spring_small", U / 4, 1), 2);
        single(result, 210, "anvil_bend_big", Condition.BEND, f("stick_long", U, 1), f("spring", U, 1), 0);
        single(result, 213, "anvil_bend_small", Condition.BEND_FORGE, f("plate", U, 1), f("foil", U / 4, 2), 4);
        single(result, 214, "anvil_bend_small", Condition.BEND, f("stick", U / 2, 1), f("ring", U / 4, 1), 2);
        return List.copyOf(result);
    }

    private static FormAmount f(String path, long units, long count) {
        return new FormAmount(path, new MaterialAmount(units), count);
    }

    private static void combine(List<SourceRule> result, int line, String first, long firstUnits,
                                String second, long secondUnits, String output, long outputUnits) {
        add(result, line, "anvil", Condition.METAL, List.of(f(first, firstUnits, 1), f(second, secondUnits, 1)),
            List.of(f(output, outputUnits, 1)), false, false);
    }

    private static void single(List<SourceRule> result, int line, String map, Condition condition,
                               FormAmount input, FormAmount output, long scraps) {
        add(result, line, map, condition, List.of(input), scraps == 0 ? List.of(output)
            : List.of(output, f("scrap_gt", U / 9, scraps)), true, scraps > 0);
    }

    private static void add(List<SourceRule> result, int line, String map, Condition condition,
                            List<FormAmount> inputs, List<FormAmount> outputs, boolean empty, boolean chanced) {
        String symbol = "RM." + switch (map) {
            case "anvil" -> "Anvil";
            case "anvil_bend_big" -> "AnvilBendBig";
            case "anvil_bend_small" -> "AnvilBendSmall";
            default -> throw new IllegalArgumentException(map);
        } + ".add";
        var template = new PrefixRecipeRule(RecipeId.gt6Modern("forming/handlers_" + line),
            RecipeMapId.parse("gt6modern:" + map), inputs, outputs,
            empty ? List.of(new RecipeIngredient(new RecipeItemSelector.EmptySlot(), 0)) : List.of(),
            List.of(), chanced ? List.of(10000, 9000) : List.of(10000), List.of(), List.of(),
            0, 64, new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 64), false, false,
            PrefixRecipeRule.Transform.IDENTITY, condition);
        result.add(new SourceRule(line, symbol, condition.source, template));
    }
}

