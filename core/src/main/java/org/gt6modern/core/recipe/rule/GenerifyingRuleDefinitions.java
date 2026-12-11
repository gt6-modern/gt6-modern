// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeMapId;

/** Handlers731-735 of the pinned legacy loader; the emission is at the `RM.Generifier.add` call
 * on Loader_Recipes_Handlers.java:735 (734 is the enclosing `if`). Direct final generifying target,
 * not a recursive terminal-target search. */
public final class GenerifyingRuleDefinitions {
    public record SourceRule(MaterialRecipeRule template) {
        public int sourceLine() { return 735; }
        public String legacySymbol() { return "RM.Generifier.add"; }
        public String conditionSource() { return "new And(SIMPLIFIABLE, ingotHot.NOT)"; }
        public String sourceEntryKey() {
            return "source/" + FormingRuleCatalog.LEGACY_SOURCE + "#L735#RM.Generifier.add@" + FormingRuleCatalog.LEGACY_COMMIT;
        }
    }
    private static final List<SourceRule> RULES = definitions();
    private GenerifyingRuleDefinitions() {}
    public static List<SourceRule> all() { return RULES; }

    private static List<SourceRule> definitions() {
        var result = new ArrayList<SourceRule>();
        for (var material : MaterialCatalog.loadDefault().entries()) {
            // MT52-55: these factory labels all create(-1), hence never enter the array.
            if (Set.of("tier", "unused", "deprecated", "invalid").contains(material.factory())) continue;
            // OreDictMaterial143/326: only valid numeric IDs are placed in MATERIAL_ARRAY.
            int sourceId = Integer.parseInt(material.legacyId());
            if (sourceId < 0 || sourceId >= 32767) continue;
            var target = RuleMaterialProfiles.generifying(material.id());
            if (target.equals(material.id())) continue;
            result.add(new SourceRule(new MaterialRecipeRule(
                RecipeId.gt6Modern("forming/handlers_735/" + material.id().value().path()),
                RecipeMapId.gt6Modern("generifier"), material.id(), target, List.of(), List.of(), List.of(), 1,
                new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0),
                form -> form.legacyTags().contains("SIMPLIFIABLE") && !form.path().equals("ingot_hot"))));
        }
        return List.copyOf(result);
    }
}
