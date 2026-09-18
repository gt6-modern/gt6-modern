// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.content.FormCatalogEntry;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeMapId;

/** Source material transformations. Fluid-bearing and generifying branches are separate pending additions. */
public final class MaterialTransformationRuleDefinitions {
    public static final String CONDITION_SOURCE =
        "new Nor(PREFIX_UNUSED, PLANT_DROP, IS_CONTAINER, DUST_BASED, ORE, ORE_PROCESSING_BASED, scrapGt, ingotHot)";
    private static final Set<String> EXCLUDED_PREFIX_TAGS = Set.of("PREFIX_UNUSED", "PLANT_DROP", "IS_CONTAINER",
        "DUST_BASED", "ORE", "ORE_PROCESSING_BASED");
    public record SourceRule(int sourceLine, String legacySymbol, MaterialRecipeRule template) {
        public String sourceEntryKey() {
            return "source/" + FormingRuleCatalog.LEGACY_SOURCE + "#L" + sourceLine + "#"
                + legacySymbol + "@" + FormingRuleCatalog.LEGACY_COMMIT;
        }
        public String conditionSource() { return CONDITION_SOURCE; }
    }
    private static final List<SourceRule> RULES = definitions();
    private MaterialTransformationRuleDefinitions() {}
    public static List<SourceRule> all() { return RULES; }

    private static List<SourceRule> definitions() {
        var result = new ArrayList<SourceRule>();
        add(result, 658, "polarizer", MaterialId.gt6Modern("neodymium"), "neodymium_magnetic", 128);
        for (var material : RuleMaterialProfiles.members("Fe")) {
            add(result, 713, "freezer", material.materialId(), "frozen_iron", 128);
            add(result, 714, "polarizer", material.materialId(), "iron_magnetic", 16);
        }
        for (var material : RuleMaterialProfiles.members("Steel")) {
            add(result, 721, "polarizer", material.materialId(), "steel_magnetic", 16);
        }
        return List.copyOf(result);
    }
    static boolean allowedPrefix(FormCatalogEntry form) {
        return !form.path().equals("scrap_gt") && !form.path().equals("ingot_hot")
            && form.legacyTags().stream().noneMatch(EXCLUDED_PREFIX_TAGS::contains);
    }
    private static void add(List<SourceRule> result, int line, String map, MaterialId input, String output, long rate) {
        var template = new MaterialRecipeRule(RecipeId.gt6Modern("forming/handlers_" + line + "/" + input.value().path()),
            RecipeMapId.gt6Modern(map), input, MaterialId.gt6Modern(output), List.of(), List.of(), List.of(), 144,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, rate), MaterialTransformationRuleDefinitions::allowedPrefix);
        result.add(new SourceRule(line, "RM." + (map.equals("freezer") ? "Freezer" : "Polarizer") + ".add", template));
    }
}

