// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.rule.PrefixRecipeRule.FormAmount;

/** Source Handlers633-652 cutter domain; registration belongs to the F04 owner. */
public final class CutterRuleDefinitions {
    private static final CompleteContentCatalog CONTENT = CompleteContentCatalog.loadDefault();
    private CutterRuleDefinitions() {}
    public static List<AnvilRuleDefinitions.SourceRule> all() {
        var fluids = CompleteFluidCatalog.loadDefault();
        var ids = List.of(org.gt6modern.core.fluid.StarterFluids.WATER,
            require(fluids, "spectral_dew"), require(fluids, "ic2distilledwater"), require(fluids, "lubricant"));
        int[] fluidMultipliers = {4, 4, 3, 1};
        String[] inputs = {"blockSolid", "stickLong", "stick", "plate", "plateGem", "gemChipped", "gemFlawed",
            "gem", "gemFlawless", "gemExquisite", "gemLegendary", "bouleGt", "ingotDouble", "ingotTriple",
            "ingotQuadruple", "ingotQuintuple", "plateDouble", "plateTriple", "plateQuadruple", "plateQuintuple"};
        String[] outputs = {"plate", "stick", "bolt", "plateTiny", "plateGemTiny", "plateGemTiny", "plateGemTiny",
            "plateGem", "plateGem", "plateGem", "plateGem", "plateGem", "ingot", "ingot", "ingot", "ingot",
            "plate", "plate", "plate", "plate"};
        long[] outputCounts = {8, 2, 4, 8, 8, 2, 4, 1, 2, 4, 8, 4, 2, 3, 4, 5, 2, 3, 4, 5};
        int[] factors = {7, 1, 3, 4, 4, 1, 2, 1, 1, 3, 7, 3, 1, 2, 3, 4, 1, 2, 3, 4};
        var result = new ArrayList<AnvilRuleDefinitions.SourceRule>();
        for (int fluid = 0; fluid < ids.size(); fluid++) {
            for (int index = 0; index < inputs.length; index++) {
                int line = 633 + index;
                long amount = (long) fluidMultipliers[fluid] * factors[index] * 16;
                var template = new PrefixRecipeRule(RecipeId.gt6Modern("forming/handlers_" + line + "/" + ids.get(fluid).value().path()),
                    RecipeMapId.gt6Modern("cutter"), List.of(form(inputs[index], 1)),
                    List.of(form(outputs[index], outputCounts[index])), List.of(), List.of(), List.of(),
                    List.of(new FluidVolume(ids.get(fluid), amount)), List.of(), amount, 0,
                    new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION, line >= 640 && line <= 643 ? 96 : 32),
                    false, true, PrefixRecipeRule.Transform.IDENTITY,
                    material -> !material.hasProperty("ANTIMATTER") && !material.hasProperty("COATED"));
                result.add(new AnvilRuleDefinitions.SourceRule(line, "RM.Cutter.add", "tConditionM", template));
            }
        }
        return List.copyOf(result);
    }

    private static FluidId require(CompleteFluidCatalog catalog, String sourceName) {
        return catalog.resolveLegacyName(sourceName).orElseThrow(
            () -> new IllegalArgumentException("Missing source Cutter fluid " + sourceName)).id();
    }

    private static FormAmount form(String legacyId, long count) {
        var entry = CONTENT.forms().stream().filter(value -> value.legacyId().equals(legacyId)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Unknown source form " + legacyId));
        return new FormAmount(entry.path(), RuleMaterialProfiles.formAmount(entry.path()), count);
    }
}

