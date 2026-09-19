// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Independent actual source oracle, including both nested prefix loops, not runtime table enumeration. */
class CompoundMixingSourceParityTest {
    @Test void allFiftyOneSourceCallsRetainEveryAvailableInputRatioAndCompoundIdentity() throws Exception {
        LegacyReferenceAvailability.assumePresent();
        var legacy = Path.of(System.getProperty("gt6modern.repoRoot")).resolve("legacy-reference");
        var source = JavaSourceSanitizer.stripComments(Files.readString(legacy.resolve(
            "src/main/java/gregtech/loaders/c/Loader_Recipes_Other.java"))).split("\\R");
        var ids = new java.util.HashMap<String, String>();
        var idMatcher = Pattern.compile("IL\\.(Compound_\\w+)\\s*\\.set\\(addItem\\(\\s*(\\d+),")
            .matcher(Files.readString(legacy.resolve("src/main/java/gregtech/items/MultiItemRandomTools.java")));
        while (idMatcher.find()) ids.put(idMatcher.group(1), "gt6modern:standalone_multi_item_random_tools_" + idMatcher.group(2));
        assertEquals(5, ids.size());
        var rules = FormingRuleCatalog.all().stream().filter(recipe -> recipe.id().toString()
            .startsWith("gt6modern:f04/other/source_")).collect(java.util.stream.Collectors.toMap(
                recipe -> recipe.id().toString(), recipe -> recipe));
        int calls = 0, instances = 0;
        List<String> prefixesA = prefixMembers(source[70]);
        List<String> prefixesB = prefixMembers(source[98]);
        for (int line = 53; line <= 105; line++) {
            String text = source[line - 1];
            int call = text.indexOf("RM.Mixer.addRecipe2(");
            if (call < 0) continue;
            calls++;
            int open = text.indexOf('(', call);
            var args = LegacyRecipeCatalogGenerator.splitArguments(text.substring(open + 1,
                LegacyRecipeCatalogGenerator.closeParen(text, open)));
            assertEquals(6, args.size());
            for (String first : text.contains("tPrefixA") ? prefixesA : List.of("")) {
                for (String second : text.contains("tPrefixB") ? prefixesB : List.of("")) {
                    var inputA = stack(args.get(3).replace("tPrefixA", first).replace("tPrefixB", second), ids);
                    var inputB = stack(args.get(4).replace("tPrefixA", first).replace("tPrefixB", second), ids);
                    if (inputA.isEmpty() || inputB.isEmpty()) continue; // Source invalid form input is not registered.
                    String id = "gt6modern:f04/other/source_" + String.format(java.util.Locale.ROOT, "%04d", line)
                        + (first.isEmpty() ? "" : "/" + modernForm(first))
                        + (second.isEmpty() ? "" : "/" + modernForm(second));
                    var recipe = rules.get(id);
                    assertNotNull(recipe, "Source compound instance " + id);
                    assertEquals(RecipeMapId.gt6Modern("mixer"), recipe.recipeMapId());
                    assertEquals(org.gt6modern.core.energy.StarterEnergyTypes.KINETIC_ROTATION, recipe.energy().energyType());
                    assertEquals(Long.parseLong(args.get(1).trim()), recipe.energy().unitsPerTick());
                    assertEquals(Long.parseLong(args.get(2).trim()), recipe.durationTicks());
                    assertEquals(new RecipeFlags(false, true, true), recipe.flags());
                    assertEquals(List.of(), recipe.fluidInputs());
                    assertEquals(List.of(), recipe.fluidOutputs());
                    assertEquals(0, recipe.selector());
                    assertEquals(0, recipe.specialValue());
                    assertEquals(List.of(10000), recipe.outputChances());
                    assertEquals(List.of(stack(args.get(5), ids).orElseThrow()), recipe.itemOutputs());
                    assertEquals(List.of(ingredient(inputA.orElseThrow()), ingredient(inputB.orElseThrow())), recipe.itemInputs());
                    instances++;
                }
            }
        }
        assertEquals(51, calls);
        assertEquals(instances, rules.size(), "No invented extra source compound instances");
    }
    private static RecipeIngredient ingredient(RecipeItemStack stack) {
        return new RecipeIngredient(new RecipeItemSelector.Item(stack.itemId(), stack.components()), stack.itemCount());
    }
    private static List<String> prefixMembers(String line) {
        var members = Pattern.compile("new OreDictPrefix\\[\\]\\s*\\{([^}]+)}").matcher(line);
        assertTrue(members.find(), "Source nested prefix array must be present");
        return java.util.Arrays.stream(members.group(1).split(",")).map(String::trim).toList();
    }
    private static Optional<RecipeItemStack> stack(String expression, Map<String, String> ids) {
        var compound = Pattern.compile("IL\\.(Compound_\\w+)\\s*\\.get\\(\\s*(\\d+)\\)").matcher(expression.trim());
        if (compound.matches()) return Optional.of(new RecipeItemStack(NamespacedId.parse(ids.get(compound.group(1))),
            Long.parseLong(compound.group(2)), Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty()));
        var form = Pattern.compile("(\\w+)\\s*\\.mat\\((MT\\.\\w+)\\s*,\\s*(\\d+)\\)").matcher(expression.trim());
        assertTrue(form.matches(), expression);
        var material = MaterialCatalog.loadDefault().resolveLegacySymbol(form.group(2)).orElseThrow().id();
        String path = modernForm(form.group(1));
        if (!CompleteContentCatalog.loadDefault().supports(material, path)) return Optional.empty();
        var components = Map.of(NamespacedId.parse("gt6modern:material_id"), "\"" + material + "\"");
        return Optional.of(new RecipeItemStack(NamespacedId.parse("gt6modern:form_" + path),
            Long.parseLong(form.group(3)), Set.of(), components, new RecipeComponentPatch(components, Set.of()), Optional.empty()));
    }
    private static String modernForm(String legacy) {
        return CompleteContentCatalog.loadDefault().forms().stream().filter(form -> form.legacyId().equals(legacy))
            .findFirst().orElseThrow().path();
    }
}
