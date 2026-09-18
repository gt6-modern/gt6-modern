// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.FormCatalogEntry;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;
import org.gt6modern.core.recipe.rule.RuleMaterialProfile;
import org.gt6modern.core.recipe.rule.RuleMaterialTarget;
import org.gt6modern.core.recipe.UniversalRecipeIndex;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Independent source oracle: expected pairs and constants come from the pinned constructor calls. */
class FormingSourceParityTest {
    @BeforeAll
    static void legacySourcesAvailable() {
        LegacyReferenceAvailability.assumePresent();
    }

    @Test
    void everyApplicableRollingConstructorProducesThePinnedMatchingResult() throws Exception {
        Path legacy = Path.of(System.getProperty("gt6modern.handlerLegacyRoot"));
        String source = JavaSourceSanitizer.stripComments(Files.readString(
            legacy.resolve(FormingRuleCatalog.LEGACY_SOURCE)));
        var call = Pattern.compile("RM\\.RollingMill\\s*\\.add\\(new RecipeMapHandlerPrefix\\(").matcher(source);
        CompleteContentCatalog catalog = CompleteContentCatalog.loadDefault();
        List<List<String>> constructors = new ArrayList<>();
        while (call.find()) {
            int open = call.end() - 1;
            int close = LegacyRecipeCatalogGenerator.closeParen(source, open);
            constructors.add(LegacyRecipeCatalogGenerator.splitArguments(source.substring(open + 1, close)));
        }
        assertEquals(22, constructors.size(), "Pinned rolling family source was incompletely enumerated");

        MaterialId material = MaterialId.gt6Modern("copper");
        RuleMaterialTarget self = new RuleMaterialTarget(material, MaterialAmount.ONE_WHOLE);
        for (boolean easy : List.of(false, true)) {
            RuleMaterialProfile fixture = new RuleMaterialProfile(material, 2, 1357, 2835, 8.96,
                easy ? Set.of("SMITHABLE", "SOFT") : Set.of("SMITHABLE"), self, self, self, self);
            var index = new UniversalRecipeIndex(FormingRuleCatalog.rollingMill(catalog, List.of(fixture)));
            for (List<String> arguments : constructors) {
                if (arguments.get(14).contains("tEasyWorkable.NOT") == easy) continue;
                FormCatalogEntry input = form(catalog, arguments.getFirst());
                FormCatalogEntry output = form(catalog, arguments.get(7));
                if (!catalog.supports(material, input.path()) || !catalog.supports(material, output.path())) continue;
                Map<NamespacedId, String> components = Map.of(
                    NamespacedId.parse("gt6modern:material_id"), "\"gt6modern:copper\"");
                RecipeItemStack available = new RecipeItemStack(
                    NamespacedId.parse("gt6modern:" + input.registryPath()), 1, Set.of(), components,
                    new RecipeComponentPatch(components, Set.of()), Optional.empty());
                var match = index.find(StarterRecipeMaps.ROLLING_MILL, List.of(available), List.of(),
                    StarterEnergyTypes.KINETIC_ROTATION, 16).orElseThrow();
                long declaredDuration = number(arguments.get(4));
                long amount = Math.max(number(input.materialAmountExpression()), number(output.materialAmountExpression()));
                long product = amount * number(arguments.get(5)) * 3;
                long expectedTicks = declaredDuration > 0 ? declaredDuration
                    : Math.max(1, (product + MaterialAmount.UNITS_PER_WHOLE - 1) / MaterialAmount.UNITS_PER_WHOLE);
                assertEquals(expectedTicks, match.recipe().durationTicks(), arguments.toString());
                assertEquals(NamespacedId.parse("gt6modern:" + output.registryPath()),
                    match.recipe().itemOutputs().getFirst().itemId(), arguments.toString());
                assertEquals(number(arguments.get(8)), match.recipe().itemOutputs().getFirst().itemCount());
                assertEquals(number(arguments.get(1)), match.itemAllocations().getFirst().consumedCount());
            }
        }
    }

    private static FormCatalogEntry form(CompleteContentCatalog catalog, String legacy) {
        return catalog.activeForms().stream().filter(form -> form.legacyId().equals(legacy))
            .findFirst().orElseThrow();
    }

    /** Only multiplication/division of integer and U-denominator constants occurs in these fixtures. */
    private static long number(String expression) {
        String compact = expression.replace(" ", "");
        String[] factors = compact.split("(?=[*/])|(?<=[*/])");
        long value = literal(factors[0]);
        for (int i = 1; i < factors.length; i += 2) {
            long right = literal(factors[i + 1]);
            value = factors[i].equals("*") ? value * right : value / right;
        }
        return value;
    }

    private static long literal(String token) {
        if (token.equals("U")) return MaterialAmount.UNITS_PER_WHOLE;
        if (token.startsWith("U")) return MaterialAmount.UNITS_PER_WHOLE / Long.parseLong(token.substring(1));
        return Long.parseLong(token);
    }
}
