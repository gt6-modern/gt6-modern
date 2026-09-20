// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashSet;
import java.util.Set;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.CraftAlternatives;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.CraftGroupForm;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.CraftingSelector;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.GroupFormSlot;
import org.junit.jupiter.api.Test;

class VanillaNativeMaterialGroupResolutionTest {
    @Test
    void everyNativeMaterialGroupResolvesBeforeTheRuntimeDomainStarts() {
        Set<String> groups = new LinkedHashSet<>();
        var rules = new java.util.ArrayList<VanillaNativeRecipeDefinitions.CraftingRule>();
        rules.addAll(VanillaNativeRecipeDefinitions.vanillaCraftingRules());
        rules.addAll(VanillaNativeRecipeDefinitions.vanillaMossCraftingRules());
        rules.addAll(VanillaNativeRecipeDefinitions.otherCraftingRules());
        for (var rule : rules) {
            if (rule.result() instanceof GroupFormSlot group) groups.add(group.materialGroup());
            rule.keys().values().forEach(selector -> collect(selector, groups));
            rule.ingredients().forEach(selector -> collect(selector, groups));
        }
        Set<String> sourceEmptyGroups = Set.of("_Steel", "_Bronze");
        for (String group : groups) {
            var profiles = assertDoesNotThrow(
                () -> VanillaNativeSelectorAdapter.materialProfiles(group),
                () -> "Native source material group is unknown: " + group);
            if (sourceEmptyGroups.contains(group)) {
                assertTrue(profiles.isEmpty(),
                    () -> "Legacy placeholder group unexpectedly gained concrete members: " + group);
            } else {
                assertFalse(profiles.isEmpty(),
                    () -> "Native source material group resolved no profiles: " + group);
            }
        }
    }

    private static void collect(CraftingSelector selector, Set<String> groups) {
        if (selector instanceof CraftGroupForm group) groups.add(group.materialGroup());
        if (selector instanceof CraftAlternatives alternatives) {
            alternatives.choices().forEach(choice -> collect(choice, groups));
        }
    }
}
