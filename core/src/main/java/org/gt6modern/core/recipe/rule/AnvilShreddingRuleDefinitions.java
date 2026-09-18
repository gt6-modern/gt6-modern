// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.rule.PrefixRecipeRule.FormAmount;

/** All sixteen pinned Anvil shredding branches, Handlers:157-172. */
public final class AnvilShreddingRuleDefinitions {
    private static final List<AnvilRuleDefinitions.SourceRule> RULES = definitions();
    private AnvilShreddingRuleDefinitions() {}
    public static List<AnvilRuleDefinitions.SourceRule> all() { return RULES; }

    private static List<AnvilRuleDefinitions.SourceRule> definitions() {
        List<AnvilRuleDefinitions.SourceRule> result = new ArrayList<>();
        add(result, 157, "rock_gt", "dust_small", 9, null, 0);
        add(result, 158, "chunk", "dust", 2, "dust_tiny", 1);
        add(result, 159, "rubble", "dust", 2, "dust_tiny", 1);
        add(result, 160, "pebbles", "dust", 2, "dust_tiny", 1);
        add(result, 161, "clump", "dust", 1, null, 0);
        add(result, 162, "reduced", "dust", 1, null, 0);
        add(result, 163, "crystalline", "dust", 1, null, 0);
        add(result, 164, "clean_gravel", "dust", 1, null, 0);
        add(result, 165, "cluster", "dust", 3, null, 0);
        add(result, 166, "ore_raw", "crushed", 1, "crushed_tiny", 6);
        add(result, 167, "crushed", "dust", 1, "dust_div72", 9);
        add(result, 168, "crushed_purified", "dust", 1, "dust_div72", 18);
        add(result, 169, "crushed_centrifuged", "dust", 1, "dust_div72", 27);
        add(result, 170, "crushed_tiny", "dust_div72", 9, null, 0);
        add(result, 171, "crushed_purified_tiny", "dust_div72", 10, null, 0);
        add(result, 172, "crushed_centrifuged_tiny", "dust_div72", 11, null, 0);
        return List.copyOf(result);
    }
    private static FormAmount form(String path, long count) {
        // OP:133 setOreStats keeps mAmount=-1; MaterialAmount cannot represent this source sentinel.
        if (path.equals("ore_raw")) return new FormAmount(path, -1, count);
        return new FormAmount(path, RuleMaterialProfiles.formAmount(path), count);
    }
    private static void add(List<AnvilRuleDefinitions.SourceRule> rules, int line, String input,
                            String first, long firstCount, String second, long secondCount) {
        String condition = line == 157 ? "ANTIMATTER.NOT" : line == 166
            ? "new And(ANTIMATTER.NOT, MORTAR, selfcrush())" : "new And(ANTIMATTER.NOT, MORTAR)";
        var outputs = new ArrayList<FormAmount>();
        outputs.add(form(first, firstCount));
        if (second != null) outputs.add(form(second, secondCount));
        var template = new PrefixRecipeRule(RecipeId.gt6Modern("forming/handlers_" + line),
            RecipeMapId.parse("gt6modern:anvil"), List.of(form(input, 1)), outputs,
            List.of(new RecipeIngredient(new RecipeItemSelector.EmptySlot(), 0)), List.of(), List.of(),
            List.of(), List.of(), 0, 16, new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16),
            false, false, PrefixRecipeRule.Transform.PULVERIZING,
            material -> !material.hasProperty("ANTIMATTER")
                && (line == 157 || material.hasProperty("MORTAR"))
                && (line != 166 || material.crushing().materialId().equals(material.materialId())));
        rules.add(new AnvilRuleDefinitions.SourceRule(line, "RM.Anvil.add", condition, template));
    }
}

