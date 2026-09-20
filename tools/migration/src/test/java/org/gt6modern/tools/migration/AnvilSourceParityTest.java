// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.rule.AnvilRuleDefinitions;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;
import org.gt6modern.core.recipe.rule.PrefixRecipeRule;
import org.junit.jupiter.api.Test;

class AnvilSourceParityTest {
    @Test
    void allThirtyFourNonShreddingTemplatesRetainActualConstructorArguments() throws Exception {
        LegacyReferenceAvailability.assumePresent();
        String source = JavaSourceSanitizer.stripComments(Files.readString(Path.of(
            System.getProperty("gt6modern.handlerLegacyRoot")).resolve(FormingRuleCatalog.LEGACY_SOURCE)));
        var calls = Pattern.compile("RM\\.(Anvil|AnvilBendBig|AnvilBendSmall)\\s*\\.add\\(new RecipeMapHandlerPrefix\\(")
            .matcher(source);
        var definitions = AnvilRuleDefinitions.all();
        var catalog = CompleteContentCatalog.loadDefault();
        int count = 0;
        while (calls.find()) {
            int line = (int) source.substring(0, calls.start()).chars().filter(value -> value == '\n').count() + 1;
            int open = calls.end() - 1;
            int close = LegacyRecipeCatalogGenerator.closeParen(source, open);
            var args = LegacyRecipeCatalogGenerator.splitArguments(source.substring(open + 1, close));
            var definition = definitions.stream().filter(entry -> entry.sourceLine() == line).findFirst().orElseThrow();
            var rule = definition.template();
            assertEquals("RM." + calls.group(1) + ".add", definition.legacySymbol());
            assertEquals(args.get(18).replaceAll("\\s+", ""), definition.conditionSource().replaceAll("\\s+", ""));
            assertEquals(forms(catalog, args, 0, 2), rule.inputs());
            assertEquals(forms(catalog, args, 9, 11), rule.outputs());
            assertEquals(Long.parseLong(args.get(5)), rule.energy().unitsPerTick());
            assertEquals(Long.parseLong(args.get(6)), rule.durationTicks());
            assertEquals(Long.parseLong(args.get(7)), rule.multiplier());
            assertEquals(args.get(17).equals("T"), rule.flatFluidCosts());
            assertEquals(args.get(16).equals("T"), rule.pulverizedRemains());
            assertEquals(PrefixRecipeRule.Transform.IDENTITY, rule.transform());
            boolean empty = args.get(13).equals("ST.emptySlot()");
            assertEquals(empty ? 1 : 0, rule.additionalInputs().size());
            if (empty) {
                assertTrue(rule.additionalInputs().getFirst().selector() instanceof RecipeItemSelector.EmptySlot);
                assertEquals(0, rule.additionalInputs().getFirst().itemCount());
            }
            String tail = source.substring(close + 1, source.indexOf(';', close));
            assertEquals(tail.contains(".chances(10000, 9000)") ? List.of(10000, 9000) : List.of(10000), rule.chances());
            count++;
        }
        assertEquals(34, count);
        assertEquals(count, definitions.size());
    }

    private static List<PrefixRecipeRule.FormAmount> forms(CompleteContentCatalog catalog,
                                                           List<String> args, int first, int second) {
        List<PrefixRecipeRule.FormAmount> result = new ArrayList<>();
        for (int index : new int[] {first, second}) {
            if (args.get(index).equals("null")) continue;
            var form = catalog.activeForms().stream().filter(entry -> entry.legacyId().equals(args.get(index)))
                .findFirst().orElseThrow();
            result.add(new PrefixRecipeRule.FormAmount(form.path(), new MaterialAmount(number(form.materialAmountExpression())),
                Long.parseLong(args.get(index + 1))));
        }
        return List.copyOf(result);
    }

    private static long number(String expression) {
        String[] factors = expression.replace(" ", "").split("(?=[*/])|(?<=[*/])");
        long value = literal(factors[0]);
        for (int index = 1; index < factors.length; index += 2) {
            value = factors[index].equals("*") ? value * literal(factors[index + 1]) : value / literal(factors[index + 1]);
        }
        return value;
    }

    private static long literal(String token) {
        if (token.equals("U")) return MaterialAmount.UNITS_PER_WHOLE;
        if (token.startsWith("U")) return MaterialAmount.UNITS_PER_WHOLE / Long.parseLong(token.substring(1));
        return Long.parseLong(token);
    }
}
