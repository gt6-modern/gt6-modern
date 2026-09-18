// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidCatalogEntry;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Remaining source-shaped definitions from Loader_Recipes_Other109-218. */
public final class OtherEarlyResidualRuleDefinitions {
    public static final String LEGACY_SOURCE =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_Other.java";
    public static final String LEGACY_COMMIT = FormingRuleCatalog.LEGACY_COMMIT;
    public static final Set<Integer> OWNED_SOURCE_LINES = Set.of(
        109, 110, 111, 114, 115, 116, 117, 122, 123, 126, 127,
        139, 185, 186, 187, 189, 190, 193, 196, 199, 202, 204,
        207, 209, 212, 214, 217, 218);

    private static final long U = MaterialAmount.UNITS_PER_WHOLE;
    private static final RecipeFlags FLAGS = new RecipeFlags(false, true, true);
    private static final MaterialCatalog MATERIALS = MaterialCatalog.loadDefault();
    private static final CompleteFluidCatalog FLUIDS = CompleteFluidCatalog.loadDefault();
    private static final List<Color> COLORS = List.of(
        new Color("black", "black"), new Color("red", "red"),
        new Color("green", "green"), new Color("brown", "brown"),
        new Color("blue", "blue"), new Color("purple", "purple"),
        new Color("cyan", "cyan"), new Color("lightgray", "light_gray"),
        new Color("gray", "gray"), new Color("pink", "pink"),
        new Color("lime", "lime"), new Color("yellow", "yellow"),
        new Color("lightblue", "light_blue"), new Color("magenta", "magenta"),
        new Color("orange", "orange"), new Color("white", "white"));
    private static final List<Water> WATERS = List.of(
        new Water("water", FluidId.parse("minecraft:water")),
        new Water("mineral", requireFluid("potion.mineralwater")),
        new Water("distilled", requireFluid("ic2distilledwater")),
        new Water("spectral_dew", requireFluid("spectral_dew")));
    private static final List<UniversalProcessingRecipe> ALL = definitions();

    private OtherEarlyResidualRuleDefinitions() {}

    public static List<UniversalProcessingRecipe> all() {
        return ALL;
    }

    private static List<UniversalProcessingRecipe> definitions() {
        var result = new ArrayList<UniversalProcessingRecipe>();
        directMaterialRecipes(result);
        dyeRecipes(result);
        resinRecipes(result);
        clayAndGrassRecipes(result);
        woodDustRecipes(result);
        woodStickRecipes(result);
        result.sort(Comparator.comparing(UniversalProcessingRecipe::id));
        return List.copyOf(result);
    }

    private static void directMaterialRecipes(List<UniversalProcessingRecipe> result) {
        MaterialId copper = material("MT.Cu");
        MaterialId redstone = material("MT.Redstone");
        MaterialId mingrade = material("MT.Mingrade");
        add(result, 109, "copper_redstone/whole", StarterRecipeMaps.MIXER, 64, 0,
            List.of(dustInput(copper, U), dustInput(redstone, U)),
            List.of(dustOutput(mingrade, 2 * U)), List.of(), List.of());
        add(result, 110, "copper_redstone/small", StarterRecipeMaps.MIXER, 16, 0,
            List.of(dustInput(copper, U / 4), dustInput(redstone, U / 4)),
            List.of(dustOutput(mingrade, U / 2)), List.of(), List.of());
        add(result, 111, "copper_redstone/tiny", StarterRecipeMaps.MIXER, 8, 0,
            List.of(dustInput(copper, U / 9), dustInput(redstone, U / 9)),
            List.of(dustOutput(mingrade, 2 * U / 9)), List.of(), List.of());

        for (MaterialId sapphire : members("Sapphire")) {
            String suffix = sapphire.value().path();
            add(result, 114, suffix, StarterRecipeMaps.MIXER, 144, 0,
                List.of(dustInput(sapphire, 4 * U), dustInput(redstone, 5 * U)),
                List.of(dustOutput(material("MT.EnergiumRed"), 9 * U)), List.of(), List.of());
            add(result, 115, suffix, StarterRecipeMaps.MIXER, 144, 0,
                List.of(dustInput(sapphire, 4 * U / 9), dustInput(redstone, 5 * U / 9)),
                List.of(dustOutput(material("MT.EnergiumRed"), U)), List.of(), List.of());
            add(result, 116, suffix, StarterRecipeMaps.MIXER, 144, 0,
                List.of(dustInput(sapphire, 4 * U), dustInput(material("MT.Nikolite"), 5 * U)),
                List.of(dustOutput(material("MT.EnergiumCyan"), 9 * U)), List.of(), List.of());
            add(result, 117, suffix, StarterRecipeMaps.MIXER, 144, 0,
                List.of(dustInput(sapphire, 4 * U / 9), dustInput(material("MT.Nikolite"), 5 * U / 9)),
                List.of(dustOutput(material("MT.EnergiumCyan"), U)), List.of(), List.of());
        }

        Optional<FluidVolume> germanium = materialFluid("molten.germanium", U);
        for (MaterialId diamond : members("Diamond")) {
            String suffix = diamond.value().path();
            var inputs = List.of(dustInput(material("MT.Obsidian"), U), dustInput(diamond, U));
            add(result, 122, suffix, StarterRecipeMaps.MIXER, 256, 0, inputs,
                List.of(dustOutput(material("MT.RefinedObsidian"), U)), List.of(), List.of());
            add(result, 123, suffix, StarterRecipeMaps.INJECTOR, 256, 0, inputs,
                List.of(formOutput(material("MT.RefinedObsidian"), "ingot", 1)),
                List.of(germanium), List.of());
        }
        for (MaterialId glowstone : members("Glowstone")) {
            add(result, 126, glowstone.value().path(), StarterRecipeMaps.INJECTOR, 256, 0,
                List.of(dustInput(glowstone, U)),
                List.of(formOutput(material("MT.RefinedGlowstone"), "ingot", 1)),
                List.of(germanium), List.of());
        }
        add(result, 127, "refined_obsidian", StarterRecipeMaps.INJECTOR, 256, 0,
            List.of(dustInput(material("MT.RefinedObsidian"), U)),
            List.of(formOutput(material("MT.RefinedObsidian"), "ingot", 1)),
            List.of(germanium), List.of());
    }

    private static void dyeRecipes(List<UniversalProcessingRecipe> result) {
        for (Color color : COLORS) {
            var dye = Optional.of(new RecipeIngredient(new RecipeItemSelector.Tag(
                NamespacedId.parse("c:dyes/" + color.tagPath()), Map.of()), 1));
            for (Water water : WATERS) {
                add(result, 139, color.fluidPath() + "/" + water.key(), StarterRecipeMaps.MIXER, 16, 0,
                    List.of(dye), List.of(), List.of(Optional.of(new FluidVolume(water.id(), 144))),
                    List.of(fluid("dye.watermixed." + color.fluidPath(), 216)));
            }
        }
    }

    private static void resinRecipes(List<UniversalProcessingRecipe> result) {
        var resin = itemInput("gt6modern:standalone_multi_item_food_12050", 1);
        add(result, 185, "resin", StarterRecipeMaps.JUICER, 64, 0, List.of(resin), List.of(), List.of(),
            List.of(fluid("latex", 72)));
        add(result, 186, "resin", StarterRecipeMaps.SQUEEZER, 64, 0, List.of(resin), List.of(), List.of(),
            List.of(fluid("latex", 144)));
        add(result, 187, "resin", StarterRecipeMaps.CENTRIFUGE, 64, 0, List.of(resin), List.of(), List.of(),
            List.of(fluid("latex", 144), fluid("glue", 250)));
        for (Water water : WATERS) {
            add(result, 189, "resin/" + water.key(), StarterRecipeMaps.MIXER, 16, 0,
                List.of(resin), List.of(), List.of(Optional.of(new FluidVolume(water.id(), 250))),
                List.of(fluid("glue", 250)));
        }
        add(result, 190, "resin_piston", StarterRecipeMaps.LAMINATOR, 16, 0,
            List.of(resin, itemInput("minecraft:piston", 1)),
            List.of(Optional.of(item("minecraft:sticky_piston", 1))), List.of(), List.of());
    }

    private static void clayAndGrassRecipes(List<UniversalProcessingRecipe> result) {
        for (String clay : List.of("minecraft:clay_ball",
                "gt6modern:standalone_multi_item_food_12310",
                "gt6modern:standalone_multi_item_food_12311",
                "gt6modern:standalone_multi_item_food_12312",
                "gt6modern:standalone_multi_item_food_12313",
                "gt6modern:standalone_multi_item_food_12314")) {
            add(result, 193, NamespacedId.parse(clay).path(), StarterRecipeMaps.MIXER, 16, 0,
                List.of(itemInput(clay, 1), dustInput(material("MT.Redstone"), U),
                    dustInput(material("MT.Basalz"), U / 9), dustInput(material("MT.Obsidian"), U)),
                List.of(dustOutput(material("MT.Petrotheum"), 2 * U)), List.of(), List.of());
        }
        for (String clay : List.of("minecraft:clay", "gt6modern:brown_clay", "gt6modern:red_clay",
                "gt6modern:yellow_clay", "gt6modern:blue_clay", "gt6modern:white_clay")) {
            add(result, 196, NamespacedId.parse(clay).path(), StarterRecipeMaps.MIXER, 64, 0,
                List.of(itemInput(clay, 1), dustInput(material("MT.Redstone"), 4 * U),
                    dustInput(material("MT.Basalz"), 4 * U / 9), dustInput(material("MT.Obsidian"), 4 * U)),
                List.of(dustOutput(material("MT.Petrotheum"), 8 * U)), List.of(), List.of());
        }
        add(result, 199, "dry_grass", StarterRecipeMaps.LOOM, 16, 10,
            List.of(itemInput("gt6modern:standalone_multi_item_food_12001", 7)),
            List.of(Optional.of(item("gt6modern:machine/placeable/32013", 1))), List.of(), List.of());
    }

    private static void woodDustRecipes(List<UniversalProcessingRecipe> result) {
        var wood = new LinkedHashSet<>(members("Wood"));
        wood.add(material("MT.Bark"));
        wood.add(material("MT.Paper"));
        addWoodDustForm(result, wood, 202, 204, "dust_tiny", U / 9, 2, 9, 8);
        addWoodDustForm(result, wood, 207, 209, "dust_small", U / 4, 2, 4, 8);
        addWoodDustForm(result, wood, 212, 214, "dust", U, 2, 1, 32);
    }

    private static void addWoodDustForm(List<UniversalProcessingRecipe> result, Set<MaterialId> materials,
            int mixerLine, int bathLine, String form, long glycerylUnits, long outputCount,
            long bathInputCount, long mixerTicks) {
        for (MaterialId material : materials) {
            var one = formInput(material, form, 1);
            String suffix = material.value().path();
            add(result, mixerLine, suffix, StarterRecipeMaps.MIXER, mixerTicks, 0,
                List.of(one), List.of(formOutput(material("MT.Dynamite"), form, outputCount)),
                List.of(materialFluid("glyceryl", glycerylUnits)), List.of());
            for (Water water : WATERS) {
                add(result, bathLine, suffix + "/" + water.key(), StarterRecipeMaps.BATH, 16, 0,
                    List.of(formInput(material, form, bathInputCount)),
                    List.of(Optional.of(item("minecraft:paper", 1))),
                    List.of(Optional.of(new FluidVolume(water.id(),
                        water.key().equals("distilled") ? 100 : 125))), List.of());
            }
        }
    }

    private static void woodStickRecipes(List<UniversalProcessingRecipe> result) {
        for (MaterialId wood : members("WoodNormal")) {
            var sticks = formInput(wood, "stick", 8);
            String suffix = wood.value().path();
            var wool = Optional.of(new RecipeIngredient(new RecipeItemSelector.Tag(
                NamespacedId.parse("minecraft:wool"), Map.of()), 1));
            add(result, 217, suffix, StarterRecipeMaps.LOOM, 16, 0,
                List.of(wool, sticks), List.of(Optional.of(item("minecraft:painting", 1))),
                List.of(), List.of());
            add(result, 218, suffix, StarterRecipeMaps.LOOM, 16, 0,
                List.of(itemInput("minecraft:leather", 1), sticks),
                List.of(Optional.of(item("minecraft:item_frame", 1))), List.of(), List.of());
        }
    }

    private static Optional<RecipeIngredient> dustInput(MaterialId material, long units) {
        var nativeStack = nativeDust(material, units);
        if (nativeStack.isPresent()) return nativeStack.map(OtherEarlyResidualRuleDefinitions::ingredient);
        return dustForm(material, units).map(form -> new RecipeIngredient(
            new RecipeItemSelector.CatalogMaterial(material, form.path()), form.count()));
    }

    private static Optional<RecipeItemStack> dustOutput(MaterialId material, long units) {
        var nativeStack = nativeDust(material, units);
        if (nativeStack.isPresent()) return nativeStack;
        return dustForm(material, units).flatMap(form ->
            CatalogRecipeFormResolver.resolve(material, form.path(), form.count()));
    }

    private static Optional<RecipeItemStack> nativeDust(MaterialId material, long units) {
        if (units % U != 0) return Optional.empty();
        if (material.equals(material("MT.Redstone"))) return Optional.of(item("minecraft:redstone", units / U));
        if (material.equals(material("MT.Glowstone"))) {
            return Optional.of(item("minecraft:glowstone_dust", units / U));
        }
        return Optional.empty();
    }

    private static Optional<DustForm> dustForm(MaterialId material, long units) {
        if (units <= 0) throw new IllegalArgumentException("Nonpositive dust amount");
        for (String path : List.of("dust", "dust_small", "dust_tiny", "dust_div72")) {
            long formUnits = RuleMaterialProfiles.formAmount(path).units();
            if (units % formUnits != 0) continue;
            long count = units / formUnits;
            if (CatalogRecipeFormResolver.resolve(material, path, count).isPresent()) {
                return Optional.of(new DustForm(path, count));
            }
        }
        return Optional.empty();
    }

    private static Optional<RecipeIngredient> formInput(MaterialId material, String form, long count) {
        if (CatalogRecipeFormResolver.resolve(material, form, count).isEmpty()) return Optional.empty();
        return Optional.of(new RecipeIngredient(new RecipeItemSelector.CatalogMaterial(material, form), count));
    }

    private static Optional<RecipeItemStack> formOutput(MaterialId material, String form, long count) {
        return CatalogRecipeFormResolver.resolve(material, form, count);
    }

    private static Optional<RecipeIngredient> itemInput(String id, long count) {
        return Optional.of(ingredient(item(id, count)));
    }

    private static RecipeIngredient ingredient(RecipeItemStack stack) {
        return new RecipeIngredient(new RecipeItemSelector.Item(stack.itemId(), stack.components()), stack.itemCount());
    }

    private static RecipeItemStack item(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static Optional<FluidVolume> materialFluid(String legacyName, long materialUnits) {
        return fluidEntry(legacyName).map(entry -> new FluidVolume(entry.id(),
            Math.multiplyExact(entry.amountPerMaterialUnitMb(), materialUnits) / U));
    }

    private static Optional<FluidVolume> fluid(String legacyName, long amount) {
        return fluidEntry(legacyName).map(entry -> new FluidVolume(entry.id(), amount));
    }

    private static Optional<FluidCatalogEntry> fluidEntry(String legacyName) {
        return FLUIDS.resolveLegacyName(legacyName);
    }

    private static FluidId requireFluid(String legacyName) {
        return fluidEntry(legacyName).orElseThrow(() ->
            new IllegalStateException("Unavailable fluid " + legacyName)).id();
    }

    private static void add(List<UniversalProcessingRecipe> result, int line, String suffix,
            RecipeMapId map, long duration, int selector,
            List<Optional<RecipeIngredient>> inputs, List<Optional<RecipeItemStack>> outputs,
            List<Optional<FluidVolume>> fluidInputs, List<Optional<FluidVolume>> fluidOutputs) {
        if (inputs.stream().anyMatch(Optional::isEmpty) || outputs.stream().anyMatch(Optional::isEmpty)
                || fluidInputs.stream().anyMatch(Optional::isEmpty)
                || fluidOutputs.stream().anyMatch(Optional::isEmpty)) return;
        var concreteOutputs = outputs.stream().map(Optional::orElseThrow).toList();
        result.add(new UniversalProcessingRecipe(
            RecipeId.gt6Modern("f04/other/early_residual/source_%04d/%s".formatted(line, suffix)), map,
            inputs.stream().map(Optional::orElseThrow).toList(), concreteOutputs,
            java.util.Collections.nCopies(concreteOutputs.size(), 10000),
            fluidInputs.stream().map(Optional::orElseThrow).toList(),
            fluidOutputs.stream().map(Optional::orElseThrow).toList(), duration,
            new EnergyRequirement(energyType(map), map.equals(StarterRecipeMaps.BATH) ? 0 : 16),
            0, FLAGS, selector));
    }

    private static EnergyTypeId energyType(RecipeMapId map) {
        if (map.equals(StarterRecipeMaps.MIXER) || map.equals(StarterRecipeMaps.JUICER)
                || map.equals(StarterRecipeMaps.CENTRIFUGE)) return StarterEnergyTypes.KINETIC_ROTATION;
        if (map.equals(StarterRecipeMaps.SQUEEZER) || map.equals(StarterRecipeMaps.LAMINATOR)
                || map.equals(StarterRecipeMaps.LOOM)) return StarterEnergyTypes.KINETIC_PUSH;
        return StarterEnergyTypes.ELECTRICITY;
    }

    private static List<MaterialId> members(String group) {
        return RuleMaterialProfiles.members(group).stream().map(profile -> profile.materialId()).toList();
    }

    private static MaterialId material(String symbol) {
        return MATERIALS.resolveLegacySymbol(symbol).orElseThrow().id();
    }

    private record Color(String fluidPath, String tagPath) {}
    private record Water(String key, FluidId id) {}
    private record DustForm(String path, long count) {}
}

