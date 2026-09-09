// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.recipe.rule.MaterialFormConversionRule.Direct;
import org.gt6modern.core.recipe.rule.MaterialFormConversionRule.DivisiblePrefixFamily;
import org.gt6modern.core.recipe.rule.MaterialFormConversionRule.LegacyShape;
import org.gt6modern.core.recipe.rule.MaterialFormConversionRule.MaterialSetPolicy;
import org.gt6modern.core.recipe.rule.MaterialFormConversionRule.PrefixConversion;
import org.gt6modern.core.recipe.rule.MaterialFormConversionRule.TaggedInputs;

/** D086 rules for the 64 T120 calls in pinned Loader_Recipes_Handlers.java L552-L625. */
public final class HandlerCraftingRuleCatalog {
    public static final String LEGACY_SOURCE =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_Handlers.java";

    private HandlerCraftingRuleCatalog() {
    }

    public static List<MaterialFormConversionRule> rules() {
        List<MaterialFormConversionRule> rules = new ArrayList<>();

        one(rules, 552, "ore_raw", "gem", 1);
        one(rules, 553, "ore_raw", "raw_ore_chunk", 3);
        one(rules, 554, "crushed", "crushed_tiny", 9);
        one(rules, 555, "crushed", "gem_flawed", 1);
        one(rules, 556, "crushed_purified", "crushed_purified_tiny", 9);
        one(rules, 557, "crushed_purified", "gem_flawed", 1);
        one(rules, 558, "crushed_centrifuged", "crushed_centrifuged_tiny", 9);
        one(rules, 559, "crushed_centrifuged", "gem_flawed", 1);
        one(rules, 560, "ingot", "nugget", 9);
        one(rules, 561, "ingot", "chunk_gt", 4);
        one(rules, 562, "billet", "nugget", 6);
        one(rules, 563, "dust", "dust_tiny", 9);
        one(rules, 564, "dust", "dust_small", 4);
        one(rules, 565, "dust_tiny", "dust_div72", 8);
        one(rules, 566, "dust_small", "dust_div72", 18);
        one(rules, 567, "block_raw", "ore_raw", 9);
        one(rules, 568, "block_dust", "dust", 9);
        one(rules, 569, "block_dust", "dust_small", 36);
        one(rules, 570, "block_ingot", "ingot", 9);
        one(rules, 571, "block_ingot", "chunk_gt", 36);
        one(rules, 572, "block_gem", "gem", 9);
        one(rules, 573, "block_plate", "plate", 9);
        one(rules, 574, "block_plate_gem", "plate_gem", 9);

        many(rules, 576, "raw_ore_chunk", 3, "ore_raw", 1);
        many(rules, 577, "crushed_tiny", 9, "crushed", 1);
        many(rules, 578, "crushed_purified_tiny", 9, "crushed_purified", 1);
        many(rules, 579, "crushed_centrifuged_tiny", 9, "crushed_centrifuged", 1);
        many(rules, 580, "ingot", 2, "billet", 3);
        many(rules, 581, "ingot", 3, "nugget", 27);
        many(rules, 582, "ingot", 4, "billet", 6);
        many(rules, 583, "ingot", 5, "nugget", 45);
        many(rules, 584, "ingot", 6, "billet", 9);
        many(rules, 585, "ingot", 7, "nugget", 63);
        many(rules, 586, "ingot", 8, "billet", 12);
        many(rules, 587, "ingot", 9, "block_ingot", 1);
        many(rules, 588, "billet", 2, "nugget", 12);
        many(rules, 589, "billet", 3, "ingot", 2);
        many(rules, 590, "billet", 4, "nugget", 24);
        many(rules, 591, "billet", 5, "nugget", 30);
        many(rules, 592, "billet", 6, "ingot", 4);
        many(rules, 593, "billet", 7, "nugget", 42);
        many(rules, 594, "billet", 8, "nugget", 48);
        many(rules, 595, "billet", 9, "ingot", 6);
        many(rules, 596, "chunk_gt", 4, "ingot", 1);
        many(rules, 597, "chunk_gt", 8, "billet", 3);
        many(rules, 598, "nugget", 6, "billet", 1);
        many(rules, 599, "nugget", 9, "ingot", 1);
        many(rules, 600, "dust_div72", 8, "dust_tiny", 1);
        many(rules, 601, "dust_tiny", 9, "dust", 1);
        many(rules, 602, "dust_small", 4, "dust", 1);
        many(rules, 603, "dust_small", 8, "dust", 2);
        many(rules, 604, "ore_raw", 9, "block_raw", 1);
        many(rules, 605, "dust", 9, "block_dust", 1);
        many(rules, 606, "gem", 9, "block_gem", 1);
        many(rules, 607, "plate", 9, "block_plate", 1);
        many(rules, 608, "plate_gem", 9, "block_plate_gem", 1);
        many(rules, 609, "plate_tiny", 5, "casing_small", 1);
        many(rules, 610, "plate_tiny", 9, "casing_small", 2);
        many(rules, 611, "plate_gem_tiny", 5, "casing_small", 1);
        many(rules, 612, "plate_gem_tiny", 9, "casing_small", 2);

        rules.add(rule(615, LegacyShape.ADVANCED_CRAFTING_1_TO_Y, new TaggedInputs(
            "STANDARD_ORE", Set.of("ore_raw"), 1, "ore_raw", 1
        )));
        rules.add(rule(616, LegacyShape.ADVANCED_CRAFTING_1_TO_Y, new TaggedInputs(
            "DENSE_ORE", Set.of("ore_raw"), 1, "ore_raw", 2
        )));
        rules.add(rule(624, LegacyShape.ADVANCED_CRAFTING_X_TO_Y,
            new DivisiblePrefixFamily(
                "wire_gt", 1, 16, DivisiblePrefixFamily.Direction.PACK, 9
            )));
        rules.add(rule(625, LegacyShape.ADVANCED_CRAFTING_1_TO_Y,
            new DivisiblePrefixFamily(
                "wire_gt", 1, 16, DivisiblePrefixFamily.Direction.UNPACK, 16
            )));

        return List.copyOf(rules);
    }

    /** Proven runtime slice with exact X-to-Y matching and unambiguous direct 1-to-Y rules. */
    public static List<MaterialFormConversionRule> runtimeRules() {
        List<MaterialFormConversionRule> sourceRules = rules();
        Map<String, Integer> directOneToYOutputsByInput = new HashMap<>();
        for (MaterialFormConversionRule rule : sourceRules) {
            if (rule.legacyShape() != LegacyShape.ADVANCED_CRAFTING_1_TO_Y
                    || !(rule.prefixPlan() instanceof Direct direct)) {
                continue;
            }
            directOneToYOutputsByInput.merge(direct.conversion().inputForm(), 1, Integer::sum);
        }
        return sourceRules.stream()
            .filter(rule -> rule.legacyShape() == LegacyShape.ADVANCED_CRAFTING_X_TO_Y
                || isUnambiguousDirectOneToY(rule, directOneToYOutputsByInput))
            .toList();
    }

    private static boolean isUnambiguousDirectOneToY(
        MaterialFormConversionRule rule,
        Map<String, Integer> outputsByInput
    ) {
        return rule.legacyShape() == LegacyShape.ADVANCED_CRAFTING_1_TO_Y
            && rule.prefixPlan() instanceof Direct direct
            && outputsByInput.getOrDefault(direct.conversion().inputForm(), 0) == 1;
    }

    private static void one(
        List<MaterialFormConversionRule> rules,
        int line,
        String input,
        String output,
        int outputCount
    ) {
        rules.add(rule(
            line,
            LegacyShape.ADVANCED_CRAFTING_1_TO_Y,
            new Direct(new PrefixConversion(input, 1, output, outputCount))
        ));
    }

    private static void many(
        List<MaterialFormConversionRule> rules,
        int line,
        String input,
        int inputCount,
        String output,
        int outputCount
    ) {
        rules.add(rule(
            line,
            LegacyShape.ADVANCED_CRAFTING_X_TO_Y,
            new Direct(new PrefixConversion(input, inputCount, output, outputCount))
        ));
    }

    private static MaterialFormConversionRule rule(
        int line,
        LegacyShape shape,
        MaterialFormConversionRule.PrefixPlan plan
    ) {
        return new MaterialFormConversionRule(
            "loader_recipes_handlers:l" + line,
            LEGACY_SOURCE,
            line,
            shape,
            plan,
            MaterialSetPolicy.REGISTERED_INPUT_AND_OUTPUT,
            false
        );
    }
}
