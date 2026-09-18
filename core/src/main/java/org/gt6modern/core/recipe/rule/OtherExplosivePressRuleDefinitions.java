// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Other L641-669 explosive and empty-bullet Press family. */
public final class OtherExplosivePressRuleDefinitions {
    public static final String LEGACY_SOURCE = "src/main/java/gregtech/loaders/c/Loader_Recipes_Other.java";
    public static final String LEGACY_COMMIT = FormingRuleCatalog.LEGACY_COMMIT;
    private static final CompleteContentCatalog CONTENT = CompleteContentCatalog.loadDefault();
    private static final MaterialId GUNPOWDER = material("MT.Gunpowder");
    private static final MaterialId DYNAMITE = material("MT.Dynamite");
    private static final MaterialId BRASS = material("MT.Brass");
    private static final MaterialId EMPTY = material("MT.Empty");
    private static final List<UniversalProcessingRecipe> ALL = definitions();

    private OtherExplosivePressRuleDefinitions() {}

    public static List<UniversalProcessingRecipe> all() {
        return ALL;
    }

    private static List<UniversalProcessingRecipe> definitions() {
        var result = new ArrayList<UniversalProcessingRecipe>();
        for (var silica : RuleMaterialProfiles.members("SiO2")) {
            var dust = inputForm(silica.materialId(), "dust", 2);
            var blockDust = form(silica.materialId(), "blockDust", 2);
            if (dust.isEmpty() || blockDust.isEmpty()) continue;
            addExplosive(result, 642, silica.materialId(), 0, 16, dust.orElseThrow(),
                inputFormRequired(GUNPOWDER, "dust", 2), item("minecraft:string", 1),
                item("gt6modern:machine/placeable/32104", 1));
            addExplosive(result, 643, silica.materialId(), 0, 16, dust.orElseThrow(),
                inputFormRequired(GUNPOWDER, "dust", 2), item("gt6modern:form_plant_gt_fiber", 1),
                item("gt6modern:machine/placeable/32104", 1));
            addExplosive(result, 644, silica.materialId(), 0, 144, blockDust.orElseThrow(),
                formRequired(GUNPOWDER, "blockDust", 2), item("minecraft:string", 9),
                item("gt6modern:machine/placeable/32104", 9));
            addExplosive(result, 645, silica.materialId(), 0, 144, blockDust.orElseThrow(),
                formRequired(GUNPOWDER, "blockDust", 2), item("gt6modern:form_plant_gt_fiber", 9),
                item("gt6modern:machine/placeable/32104", 9));
        }

        addExplosivePairs(result, 647, 1, 16, "dust", 1, 1, "gt6modern:machine/placeable/32713", 1);
        addExplosivePairs(result, 649, 1, 144, "blockDust", 1, 9, "gt6modern:machine/placeable/32713", 9);
        addExplosivePairs(result, 652, 2, 64, "dust", 2, 1, "gt6modern:machine/placeable/32712", 1);
        addExplosivePairs(result, 654, 2, 576, "blockDust", 2, 9, "gt6modern:machine/placeable/32712", 9);

        addBullet(result, 658, 10896, 16, "dustDiv72", 8, 1, "bulletGtSmall", 1);
        addBullet(result, 659, 10897, 32, "dustDiv72", 16, 2, "bulletGtMedium", 1);
        addBullet(result, 660, 10898, 64, "dustDiv72", 24, 3, "bulletGtLarge", 1);
        addBullet(result, 661, 10896, 16, "dustTiny", 1, 1, "bulletGtSmall", 1);
        addBullet(result, 662, 10897, 32, "dustTiny", 2, 2, "bulletGtMedium", 1);
        addBullet(result, 663, 10898, 64, "dustTiny", 3, 3, "bulletGtLarge", 1);
        addBullet(result, 664, 10896, 144, "dustSmall", 4, 9, "bulletGtSmall", 9);
        addBullet(result, 665, 10897, 288, "dustSmall", 8, 18, "bulletGtMedium", 9);
        addBullet(result, 666, 10898, 192, "dustSmall", 4, 9, "bulletGtLarge", 3);
        addBullet(result, 667, 10896, 144, "dust", 1, 9, "bulletGtSmall", 9);
        addBullet(result, 668, 10897, 288, "dust", 2, 18, "bulletGtMedium", 9);
        addBullet(result, 669, 10898, 192, "dust", 1, 9, "bulletGtLarge", 3);
        return List.copyOf(result);
    }

    private static void addExplosivePairs(List<UniversalProcessingRecipe> result, int firstLine,
                                          int selector, long ticks, String form, long dynamiteCount,
                                          long bindingCount, String outputId, long outputCount) {
        var dynamite = formRequired(DYNAMITE, form, dynamiteCount);
        result.add(recipe(firstLine, null, selector, ticks,
            List.of(ingredient(dynamite), ingredient(item("minecraft:string", bindingCount))),
            item(outputId, outputCount)));
        result.add(recipe(firstLine + 1, null, selector, ticks,
            List.of(ingredient(dynamite), ingredient(item("gt6modern:form_plant_gt_fiber", bindingCount))),
            item(outputId, outputCount)));
    }

    private static void addExplosive(List<UniversalProcessingRecipe> result, int line, MaterialId member,
                                     int selector, long ticks, RecipeItemStack first,
                                     RecipeItemStack second, RecipeItemStack third, RecipeItemStack output) {
        result.add(recipe(line, member, selector, ticks,
            List.of(ingredient(first), ingredient(second), ingredient(third)), output));
    }

    private static void addBullet(List<UniversalProcessingRecipe> result, int line, int mould,
                                  long ticks, String powderForm, long powderCount, long brassCount,
                                  String outputForm, long outputCount) {
        result.add(recipe(line, null, 0, ticks, List.of(
            catalyst("gt6modern:standalone_multi_item_technological_" + mould),
            ingredient(inputFormRequired(GUNPOWDER, powderForm, powderCount)),
            ingredient(formRequired(BRASS, "plateTiny", brassCount))),
            formRequired(EMPTY, outputForm, outputCount)));
    }

    private static UniversalProcessingRecipe recipe(int line, MaterialId member, int selector,
                                                     long ticks, List<RecipeIngredient> inputs,
                                                     RecipeItemStack output) {
        String path = "f04/other/press/source_%04d".formatted(line)
            + (member == null ? "" : "/" + member.value().path());
        return new UniversalProcessingRecipe(RecipeId.gt6Modern(path), StarterRecipeMaps.PRESS,
            inputs, List.of(output), List.of(10000), List.of(), List.of(), ticks,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16), 0,
            new RecipeFlags(false, true, true), selector);
    }

    private static RecipeItemStack formRequired(MaterialId material, String legacyForm, long count) {
        return form(material, legacyForm, count).orElseThrow(() ->
            new IllegalStateException("Unavailable Press form " + material + "/" + legacyForm));
    }

    private static RecipeItemStack inputFormRequired(MaterialId material, String legacyForm, long count) {
        return inputForm(material, legacyForm, count).orElseThrow(() ->
            new IllegalStateException("Unavailable Press input form " + material + "/" + legacyForm));
    }

    private static Optional<RecipeItemStack> inputForm(MaterialId material, String legacyForm, long count) {
        if (!legacyForm.equals("dust")) return form(material, legacyForm, count);
        if (material.equals(material("MT.Redstone"))) return Optional.of(item("minecraft:redstone", count));
        if (material.equals(GUNPOWDER)) return Optional.of(item("minecraft:gunpowder", count));
        if (material.equals(material("MT.Glowstone"))) return Optional.of(item("minecraft:glowstone_dust", count));
        return form(material, legacyForm, count);
    }

    private static Optional<RecipeItemStack> form(MaterialId material, String legacyForm, long count) {
        var entry = CONTENT.forms().stream().filter(form -> form.legacyId().equals(legacyForm))
            .findFirst().orElseThrow(() -> new IllegalStateException("Unknown Press form " + legacyForm));
        return CatalogRecipeFormResolver.resolve(material, entry.path(), count);
    }

    private static RecipeIngredient ingredient(RecipeItemStack stack) {
        return new RecipeIngredient(new RecipeItemSelector.Item(stack.itemId(), stack.components()), stack.itemCount());
    }

    private static RecipeIngredient catalyst(String id) {
        return new RecipeIngredient(new RecipeItemSelector.Item(NamespacedId.parse(id), Map.of()), 0);
    }

    private static RecipeItemStack item(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static MaterialId material(String symbol) {
        return MaterialCatalog.loadDefault().resolveLegacySymbol(symbol).orElseThrow().id();
    }
}

