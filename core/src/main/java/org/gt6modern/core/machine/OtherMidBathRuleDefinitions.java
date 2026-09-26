// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.machine.LegacyMachineColorRecipeStacks;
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
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;
import org.gt6modern.core.recipe.rule.LegacyColoredRecipeStacks;
import org.gt6modern.core.recipe.rule.LegacyDyeFluidRecipes;
import org.gt6modern.core.recipe.rule.LegacyGrassRecipeStacks;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.registry.NamespacedId;

/** Source-shaped Slicer and Bath definitions from Loader_Recipes_Other L396-476. */
public final class OtherMidBathRuleDefinitions {
    public static final String LEGACY_SOURCE =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_Other.java";
    public static final String LEGACY_COMMIT = FormingRuleCatalog.LEGACY_COMMIT;
    public static final Set<Integer> OWNED_SOURCE_LINES = Set.of(
        420, 424, 426, 427, 428, 429, 430, 431, 432, 433, 434, 435,
        439, 440, 441, 442, 450, 451, 452, 453, 455, 456, 457, 458,
        461, 462, 463, 467, 468, 469, 470, 471, 472);

    /** GT6 stateful outputs which cannot be emitted until their real carriers exist. */
    public static final Set<Integer> STATE_CARRIER_PENDING_SOURCE_LINES = Set.of();
    public static final Set<Integer> EXTERNAL_CARRIER_PENDING_SOURCE_LINES = Set.of(426);

    private static final CompleteContentCatalog CONTENT = CompleteContentCatalog.loadDefault();
    private static final CompleteFluidCatalog FLUIDS = CompleteFluidCatalog.loadDefault();
    private static final RecipeFlags OPTIMIZED = new RecipeFlags(false, true, true);
    private static final List<UniversalProcessingRecipe> ALL = definitions();

    private OtherMidBathRuleDefinitions() {}

    public static List<UniversalProcessingRecipe> all() { return ALL; }

    public static Set<Integer> reachableSourceLines() {
        var result = new LinkedHashSet<>(OWNED_SOURCE_LINES);
        result.removeAll(STATE_CARRIER_PENDING_SOURCE_LINES);
        result.removeAll(EXTERNAL_CARRIER_PENDING_SOURCE_LINES);
        if (FLUIDS.resolveLegacyName("mana").isEmpty()) {
            result.removeAll(Set.of(424, 426, 427, 428, 429, 430, 431, 432, 433, 434, 435));
        }
        return Set.copyOf(result);
    }

    private static List<UniversalProcessingRecipe> definitions() {
        var result = new ArrayList<UniversalProcessingRecipe>();
        slicer(result);
        manaBaths(result);
        paperBaths(result);
        coloredBaths(result);
        grassBaths(result);
        return List.copyOf(result);
    }

    private static void slicer(List<UniversalProcessingRecipe> result) {
        var output = requiredForm(material("MT.Paper"), "plateTiny", 9);
        add(result, 420, StarterRecipeMaps.SLICER, 16, 16, 0,
            List.of(ingredient(item("minecraft:paper", 1)), catalyst(
                "gt6modern:standalone_multi_item_technological_10902")),
            output, List.of(), "paper_grid");
    }

    private static void manaBaths(List<UniversalProcessingRecipe> result) {
        var mana = FLUIDS.resolveLegacyName("mana");
        if (mana.isEmpty()) return;
        FluidId fluid = mana.orElseThrow().id();
        mana(result, 424, "minecraft:coarse_dirt", "minecraft:podzol", fluid, 1);
        // L426 is additionally gated by the external EtFu_Dirt carrier and is intentionally absent.
        mana(result, 427, "minecraft:dirt", "minecraft:grass_block", fluid, 1);
        mana(result, 428, "minecraft:podzol", "minecraft:mycelium", fluid, 1);
        mana(result, 429, "minecraft:glass", "minecraft:sand", fluid, 1);
        manaStainedGlass(result, fluid);
        mana(result, 431, "minecraft:cobblestone", "minecraft:mossy_cobblestone", fluid, 1);
        mana(result, 432, "minecraft:stone_bricks", "minecraft:mossy_stone_bricks", fluid, 1);
        mana(result, 433, "minecraft:stone", "minecraft:chiseled_stone_bricks", fluid, 1);
        mana(result, 434, "minecraft:lapis_ore", "minecraft:lapis_block", fluid, 5);
        mana(result, 435, "minecraft:redstone_ore", "minecraft:redstone_block", fluid, 5);
    }

    private static void manaStainedGlass(List<UniversalProcessingRecipe> result, FluidId mana) {
        var colors = List.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink",
            "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black");
        for (String color : colors) {
            add(result, 430, StarterRecipeMaps.BATH, 0, 16, 0,
                List.of(ingredient(item("minecraft:" + color + "_stained_glass", 1))),
                item("minecraft:sand", 1), List.of(new FluidVolume(mana, 1)), "mana_" + color);
        }
    }

    private static void mana(List<UniversalProcessingRecipe> result, int line, String input,
                             String output, FluidId mana, long amount) {
        RecipeIngredient ingredient = input.startsWith("#")
            ? new RecipeIngredient(new RecipeItemSelector.Tag(
                NamespacedId.parse(input.substring(1)), Map.of()), 1)
            : ingredient(item(input, 1));
        add(result, line, StarterRecipeMaps.BATH, 0, 16, 0, List.of(ingredient),
            item(output, 1), List.of(new FluidVolume(mana, amount)), "mana");
    }

    private static void paperBaths(List<UniversalProcessingRecipe> result) {
        FluidId glue = FLUIDS.resolveLegacyName("glue").orElseThrow(() ->
            new IllegalStateException("Missing source Glue fluid" )).id();
        String[] forms = {"plateDouble", "plateTriple", "plateQuadruple", "plateQuintuple"};
        int[] lines = {439, 440, 441, 442};
        long[] paper = {2, 3, 4, 5};
        long[] glueAmounts = {125, 250, 375, 500};
        long[] ticks = {16, 32, 48, 64};
        for (int i = 0; i < lines.length; i++) {
            var output = requiredForm(material("MT.Paper"), forms[i], 1);
            add(result, lines[i], StarterRecipeMaps.BATH, 0, ticks[i], (int) paper[i],
                List.of(ingredient(item("minecraft:paper", paper[i]))), output,
                List.of(new FluidVolume(glue, glueAmounts[i])), "paper_" + paper[i]);
        }
    }

    private static void coloredBaths(List<UniversalProcessingRecipe> result) {
        coloredBlocks(result, 450, "cfoam");
        coloredBlocks(result, 451, "asphalt");
        coloredBlocks(result, 452, "concrete");
        coloredBlocks(result, 453, "concrete_reinforced");
        coloredSlabs(result, 455, "cfoam");
        coloredSlabs(result, 456, "asphalt");
        coloredSlabs(result, 457, "concrete");
        coloredSlabs(result, 458, "concrete_reinforced");
        coloredPanels(result, 461, 32452);
        coloredPanels(result, 462, 32468);
        coloredPanels(result, 463, 32484);
    }

    private static void coloredBlocks(List<UniversalProcessingRecipe> result, int line,
                                      String registryPath) {
        for (int color = 0; color < 16; color++) {
            RecipeItemStack output = LegacyColoredRecipeStacks.resolveBlock(registryPath, color)
                .orElseThrow(() -> new IllegalStateException(
                    "Missing registered colored block " + registryPath));
            for (FluidVolume dye : LegacyDyeFluidRecipes.resolveRequired(color, 24, FLUIDS)) {
                add(result, line, StarterRecipeMaps.BATH, 0, 16, 0,
                    List.of(ingredient(item("gt6modern:" + registryPath, 1))), output,
                    List.of(dye), color + "/" + dye.fluidId().value().path());
            }
        }
    }

    private static void coloredSlabs(List<UniversalProcessingRecipe> result, int line,
                                     String fullBlockRegistryPath) {
        for (int color = 0; color < 16; color++) {
            RecipeItemStack output = LegacyColoredRecipeStacks.resolveSlab(fullBlockRegistryPath, color)
                .orElseThrow(() -> new IllegalStateException(
                    "Missing registered colored slab " + fullBlockRegistryPath));
            for (FluidVolume dye : LegacyDyeFluidRecipes.resolveRequired(color, 48, FLUIDS)) {
                add(result, line, StarterRecipeMaps.BATH, 0, 16, 0,
                    List.of(ingredient(item("gt6modern:" + fullBlockRegistryPath + "_slab", 1))), output,
                    List.of(dye), color + "/" + dye.fluidId().value().path());
            }
        }
    }

    private static void grassBaths(List<UniversalProcessingRecipe> result) {
        int[] lines = {467, 468, 469, 470, 471, 472};
        int[] dyeColors = {2, 10, 0, 7, 11, 3};
        for (int variant = 0; variant < lines.length; variant++) {
            int outputVariant = variant;
            RecipeItemStack output = LegacyGrassRecipeStacks.resolve(outputVariant).orElseThrow(() ->
                new IllegalStateException("Missing registered GT6 grass variant " + outputVariant));
            for (FluidVolume dye : LegacyDyeFluidRecipes.resolveRequired(dyeColors[variant], 24, FLUIDS)) {
                add(result, lines[variant], StarterRecipeMaps.BATH, 0, 16, 0,
                    List.of(ingredient(item("minecraft:grass_block", 1))), output, List.of(dye),
                    variant + "/" + dye.fluidId().value().path());
            }
        }
    }

    private static void coloredPanels(List<UniversalProcessingRecipe> result, int line,
                                      int baseLegacyId) {
        for (int outputColor = 0; outputColor < 16; outputColor++) {
            int actualOutputColor = outputColor;
            RecipeItemStack output = LegacyMachineColorRecipeStacks.resolvePanel(baseLegacyId, actualOutputColor)
                .orElseThrow(() -> new IllegalStateException(
                    "Missing registered colored panel family " + baseLegacyId));
            for (FluidVolume dye : LegacyDyeFluidRecipes.resolveRequired(outputColor, 144, FLUIDS)) {
                for (int inputColor = 0; inputColor < 16; inputColor++) {
                    int actualInputColor = inputColor;
                    RecipeItemStack input = LegacyMachineColorRecipeStacks.resolvePanel(baseLegacyId, actualInputColor)
                        .orElseThrow(() -> new IllegalStateException(
                            "Missing registered colored panel family " + baseLegacyId));
                    add(result, line, StarterRecipeMaps.BATH, 0, 16, 0,
                        List.of(ingredient(input)), output, List.of(dye),
                        actualOutputColor + "/" + actualInputColor + "/" + dye.fluidId().value().path(),
                        RecipeFlags.LEGACY_DEFAULTS);
                }
            }
        }
    }

    private static void add(List<UniversalProcessingRecipe> result, int line,
                            org.gt6modern.core.recipe.RecipeMapId map, long power, long ticks,
                            int selector, List<RecipeIngredient> inputs, RecipeItemStack output,
                            List<FluidVolume> fluids, String suffix) {
        add(result, line, map, power, ticks, selector, inputs, output, fluids, suffix, OPTIMIZED);
    }

    private static void add(List<UniversalProcessingRecipe> result, int line,
                            org.gt6modern.core.recipe.RecipeMapId map, long power, long ticks,
                            int selector, List<RecipeIngredient> inputs, RecipeItemStack output,
                            List<FluidVolume> fluids, String suffix, RecipeFlags flags) {
        result.add(new UniversalProcessingRecipe(RecipeId.gt6Modern("f04/other_mid/"
                + "source_%04d/".formatted(line) + suffix), map, inputs, List.of(output),
            List.of(10000), fluids, List.of(), ticks,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, power), 0, flags, selector));
    }

    private static Optional<RecipeItemStack> form(MaterialId material, String legacyForm, long count) {
        var entry = CONTENT.forms().stream().filter(candidate -> candidate.legacyId().equals(legacyForm))
            .findFirst().orElseThrow(() -> new IllegalStateException("Unknown form " + legacyForm));
        return CatalogRecipeFormResolver.resolve(material, entry.path(), count);
    }

    private static RecipeItemStack requiredForm(MaterialId material, String legacyForm, long count) {
        return form(material, legacyForm, count).orElseThrow(() ->
            new IllegalStateException("Missing reviewed Other mid-Bath carrier " + material + "/" + legacyForm));
    }

    private static MaterialId material(String symbol) {
        return MaterialCatalog.loadDefault().resolveLegacySymbol(symbol).orElseThrow().id();
    }

    private static RecipeIngredient ingredient(RecipeItemStack stack) {
        return new RecipeIngredient(new RecipeItemSelector.Item(stack.itemId(), stack.components()),
            stack.itemCount());
    }

    private static RecipeIngredient catalyst(String id) {
        return new RecipeIngredient(new RecipeItemSelector.Item(NamespacedId.parse(id), Map.of()), 0);
    }

    private static RecipeItemStack item(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }
}