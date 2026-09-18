// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeMapId;

/** Explicitly approved F02 support: only Handlers62, not the neighboring Crusher domain. */
public final class SiftingSupportRuleDefinitions {
    private static final List<AnvilRuleDefinitions.SourceRule> RULES = List.of(
        new AnvilRuleDefinitions.SourceRule(62, "RM.Sifting.add", "ANTIMATTER.NOT",
            new PrefixRecipeRule(RecipeId.gt6Modern("forming/handlers_62"), RecipeMapId.gt6Modern("sifting"),
                List.of(new PrefixRecipeRule.FormAmount("pebbles", RuleMaterialProfiles.formAmount("pebbles"), 1)),
                List.of(new PrefixRecipeRule.FormAmount("dust", RuleMaterialProfiles.formAmount("dust"), 3)),
                List.of(), List.of(), List.of(), List.of(), List.of(), 0, 512,
                new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16), false, false,
                PrefixRecipeRule.Transform.IDENTITY, material -> !material.hasProperty("ANTIMATTER"))));

    private SiftingSupportRuleDefinitions() {}
    public static List<AnvilRuleDefinitions.SourceRule> all() { return RULES; }
}

