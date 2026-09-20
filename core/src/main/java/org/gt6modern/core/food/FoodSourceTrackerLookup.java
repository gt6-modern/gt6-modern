// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.food;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.gt6modern.core.machine.FoodTrackerState;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.rule.FoodCropRuleCatalog;

/** Source-ordered FoodStat tracker lookup for non-catalog items carrying food source tags. */
public final class FoodSourceTrackerLookup {
    private record Rule(int sourceLine, List<String> names, FoodTrackerState.Values values,
            boolean excludesMeatSubstitute, boolean excludesGtOwned) {}

    private static final List<Rule> CROP_EXTRAS = List.of(
        rule(458, "cropCorn", 0, 0, 0, 4, 0, 0, false, true),
        rule(465, "cropDevilishMaize", 0, 0, 0, 4, 0, 0, false, true));
    private static final List<Rule> CROP_RULES = cropRules();

    private static final List<Rule> FOOD_RULES = List.of(
        rule(135, "foodCheese", 0, 0, 8, 0, 8, 0, false, true),
        rule(184, "foodSilkentofu|dustTofu|foodFirmtofu|ingotTofu", 0, 0, 4, 4, 0, 0, false, true),
        rule(191, "foodCaramel", 0, 0, 0, 24, 0, 0, false, true),
        rule(197, "foodTaffy", 0, 0, 0, 16, 8, 0, false, true),
        rule(391, "foodScrapmeat", 0, 0, 4, 0, 12, 0, false, true),
        rule(418, "listAllfishcooked", 0, 0, 0, 0, 12, 0, true, true),
        rule(424, "listAllribraw", 0, 0, 0, 0, 24, 0, true, true),
        rule(429, "listAllribcooked", 0, 0, 0, 0, 24, 0, true, true),
        rule(435, "listAllbeefraw|listAllbeefcooked", 0, 0, 0, 0, 16, 0, true, true),
        rule(440, "listAllchickenraw|listAllchickencooked", 0, 0, 0, 0, 12, 0, true, true),
        rule(445, "listAllmuttonraw|listAllmuttoncooked", 0, 0, 0, 0, 16, 0, true, true),
        rule(450, "listAllporkraw|listAllporkcooked", 0, 0, 0, 0, 16, 0, true, true),
        rule(455, "listAllrabbitraw|listAllrabbitcooked", 0, 0, 0, 0, 12, 0, true, true),
        rule(460, "listAllturkeyraw|listAllturkeycooked", 0, 0, 0, 0, 20, 0, true, true),
        rule(465, "listAllcrabyraw|listAllcrabcooked", 0, 0, 0, 0, 12, 0, true, true),
        rule(470, "listAllratraw|listAllratcooked", 0, 0, 0, 0, 12, 0, true, true),
        rule(475, "listAllturtleraw|listAllturtlecooked", 0, 0, 0, 0, 16, 0, true, true),
        rule(480, "listAllostrichraw|listAllostrichcooked", 0, 0, 0, 0, 16, 0, true, true),
        rule(485, "listAllvenisonraw|listAllvenisoncooked", 0, 0, 0, 0, 16, 0, true, true),
        rule(490, "listAlltitanraw|listAlltitancooked", 8, 0, 0, 0, 16, 0, true, true),
        rule(495, "listAllhamraw|listAllhamcooked", 0, 0, 0, 0, 24, 0, true, true),
        rule(500, "listAllhorseraw|listAllhorsecooked", 0, 0, 0, 0, 12, 0, true, true),
        rule(505, "listAlldograw|listAlldogcooked", 0, 0, 0, 0, 12, 0, true, true),
        rule(510, "foodBaconraw|foodBaconcooked", 0, 0, 0, 0, 6, 0, true, true),
        rule(515, "listAllhydraraw|listAllhydracooked", 0, 0, 20, 0, 40, 0, true, true));

    private FoodSourceTrackerLookup() {}

    public static Optional<FoodTrackerState.Values> find(RecipeItemStack consumed) {
        for (Rule rule : CROP_RULES) {
            if (matches(rule, consumed)) return Optional.of(rule.values());
        }
        for (Rule rule : FOOD_RULES) if (matches(rule, consumed)) return Optional.of(rule.values());
        return Optional.empty();
    }

    private static boolean matches(Rule rule, RecipeItemStack consumed) {
        if (rule.excludesGtOwned() && consumed.itemId().namespace().equals("gt6modern")) return false;
        if (rule.excludesMeatSubstitute()
                && consumed.tags().contains(FoodCropRuleCatalog.tag("listAllmeatsubstitute"))) return false;
        return rule.names().stream().map(FoodCropRuleCatalog::tag).anyMatch(consumed.tags()::contains);
    }

    private static Rule rule(int line, String names, int alcohol, int caffeine, int dehydration,
            int sugar, int fat, int radiation, boolean excludeMeatSubstitute, boolean excludeGtOwned) {
        return new Rule(line, List.of(names.split("\\|")),
            new FoodTrackerState.Values(alcohol, caffeine, dehydration, sugar, fat, radiation),
            excludeMeatSubstitute, excludeGtOwned);
    }

    private static List<Rule> cropRules() {
        var rules = new ArrayList<Rule>();
        FoodCropRuleCatalog.definitions().forEach(definition -> {
            var values = definition.nutrition();
            rules.add(new Rule(definition.sourceLine(), definition.legacyNames(),
                new FoodTrackerState.Values(values.get(0), values.get(1), values.get(2), values.get(3),
                    values.get(4), values.get(5)), false, false));
        });
        rules.addAll(CROP_EXTRAS);
        rules.sort(java.util.Comparator.comparingInt(Rule::sourceLine));
        return List.copyOf(rules);
    }
}
