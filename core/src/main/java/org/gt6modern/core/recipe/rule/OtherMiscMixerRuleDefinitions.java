// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidCatalogEntry;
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
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Source-shaped Mixer definitions from Loader_Recipes_Other477-635. */
public final class OtherMiscMixerRuleDefinitions {
    public static final String LEGACY_SOURCE =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_Other.java";
    public static final String LEGACY_COMMIT = FormingRuleCatalog.LEGACY_COMMIT;
    private static final long U = MaterialAmount.UNITS_PER_WHOLE;
    private static final RecipeFlags FLAGS = new RecipeFlags(false, true, true);
    private static final List<String> COLORS = List.of(
        "black", "red", "green", "brown", "blue", "purple", "cyan", "lightgray",
        "gray", "pink", "lime", "yellow", "lightblue", "magenta", "orange", "white");
    private static final List<UniversalProcessingRecipe> ALL = definitions();

    private OtherMiscMixerRuleDefinitions() {}

    public static List<UniversalProcessingRecipe> all() {
        return ALL;
    }

    private static List<UniversalProcessingRecipe> definitions() {
        var result = new ArrayList<UniversalProcessingRecipe>();
        addDyeAndFoam(result);
        addClayAndMineralCompounds(result);
        addQuartz(result);
        addGunpowder(result);
        addThermalCompounds(result);
        addIronWood(result);
        addDyeCombinations(result);
        // Other596-599 need sixteen distinct colored Glass outputs. The current
        // standalone catalog exposes one stateless block, so these calls remain unavailable.
        addLubricants(result);
        addRoadStripe(result);
        result.sort(Comparator.comparing(UniversalProcessingRecipe::id));
        return List.copyOf(result);
    }

    private static void addDyeAndFoam(List<UniversalProcessingRecipe> result) {
        var oils = List.of(
            new FluidRow(477, "sunfloweroil"), new FluidRow(478, "oliveoil"),
            new FluidRow(479, "nutoil"), new FluidRow(480, "seedoil"),
            new FluidRow(481, "linoil"), new FluidRow(482, "hempoil"));
        for (String color : COLORS) {
            for (DyeSource source : dyeSources(color)) {
                for (FluidRow oil : oils) {
                    add(result, oil.line(), "dye/" + color + "/" + source.key(), List.of(), List.of(),
                        List.of(scaledFluid(source.legacyName(), source.amountMb(), 3, 2),
                            materialFluid(oil.legacyName(), U / 50)),
                        List.of(fluid("dye.chemical." + color, 2000)), 16);
                }
            }
            add(result, 484, "cfoam/" + color, List.of(), List.of(),
                List.of(fluid("dye.chemical." + color, 1000 / 9), fluid("ic2constructionfoam", 100)),
                List.of(fluid("cfoam." + color, 100)), 16);
            add(result, 485, "cfoam_owned/" + color + "/small", List.of(dustInput("MT.Pd", U / 4)),
                List.of(), List.of(fluid("cfoam." + color, 100)),
                List.of(fluid("cfoam.owned." + color, 100)), 16);
            add(result, 486, "cfoam_owned/" + color + "/whole", List.of(dustInput("MT.Pd", U)),
                List.of(), List.of(fluid("cfoam." + color, 400)),
                List.of(fluid("cfoam.owned." + color, 400)), 64);
        }
    }

    private static List<DyeSource> dyeSources(String color) {
        var result = new ArrayList<DyeSource>();
        result.add(new DyeSource("watermixed", "dye.watermixed." + color, 1000));
        result.add(new DyeSource("flower", "dye.flower." + color, 1000));
        if (color.equals("black")) result.add(new DyeSource("squidink", "squidink", 1000));
        if (color.equals("blue")) {
            result.add(new DyeSource("indigo", "indigo", 1000));
            result.add(new DyeSource("blueberryjuice", "blueberryjuice", 250));
        }
        if (color.equals("red")) {
            result.add(new DyeSource("cranberryjuice", "binnie.juicecranberry", 250));
        }
        return List.copyOf(result);
    }

    private static void addClayAndMineralCompounds(List<UniversalProcessingRecipe> result) {
        for (MaterialId clay : members("Clay")) {
            add(result, 494, "clay/" + path(clay),
                List.of(dustInput("MT.Redstone", U), dustInput("MT.Basalz", U / 9),
                    dustInput(clay, U), dustInput("MT.Obsidian", U)),
                List.of(dustOutput("MT.Petrotheum", 2 * U)), List.of(), List.of(), 16);
        }
        for (MaterialId silica : members("SiO2")) {
            String suffix = "silica/" + path(silica);
            add(result, 497, suffix, List.of(itemInput("gt6modern:standalone_multi_item_food_12314", 2),
                dustInput(silica, U), dustInput("MT.PotassiumFeldspar", U)),
                List.of(dustOutput("MT.Porcelain", 4 * U)), List.of(), List.of(), 64);
            add(result, 498, suffix, List.of(dustInput("MT.Kaolinite", 2 * U), dustInput(silica, U),
                dustInput("MT.PotassiumFeldspar", U)),
                List.of(dustOutput("MT.Porcelain", 4 * U)), List.of(), List.of(), 64);
            add(result, 499, suffix, List.of(dustInput("MT.Kaolinite", U / 2), dustInput(silica, U / 4),
                dustInput("MT.PotassiumFeldspar", U / 4)),
                List.of(dustOutput("MT.Porcelain", U)), List.of(), List.of(), 16);
        }
        for (MaterialId glowstone : members("Glowstone")) {
            String suffix = "glowstone/" + path(glowstone);
            add(result, 502, suffix, List.of(dustInput("MT.Stone", U), dustInput("MT.Netherrack", U),
                dustInput("MT.Redstone", U), dustInput(glowstone, U)),
                List.of(dustOutput("MT.ArcaneCompound", U / 2)), List.of(), List.of(), 16);
            add(result, 503, suffix, List.of(dustInput("MT.Stone", U / 4), dustInput("MT.Netherrack", U / 4),
                dustInput("MT.Redstone", U / 4), dustInput(glowstone, U / 4)),
                List.of(dustOutput("MT.ArcaneCompound", U / 8)), List.of(), List.of(), 16);
            add(result, 504, suffix, List.of(dustInput("MT.Stone", U / 9), dustInput("MT.Netherrack", U / 9),
                dustInput("MT.Redstone", U / 9), dustInput(glowstone, U / 9)),
                List.of(dustOutput("MT.ArcaneCompound", U / 18)), List.of(), List.of(), 16);
        }
        add(result, 506, "silver_iodide/whole", List.of(dustInput("MT.Ag", U), dustInput("MT.I", U)),
            List.of(dustOutput("MT.AgI", 2 * U)), List.of(), List.of(), 16);
        add(result, 507, "silver_iodide/small", List.of(dustInput("MT.Ag", U / 4), dustInput("MT.I", U / 4)),
            List.of(dustOutput("MT.AgI", U / 2)), List.of(), List.of(), 16);
        add(result, 508, "silver_iodide/tiny", List.of(dustInput("MT.Ag", U / 9), dustInput("MT.I", U / 9)),
            List.of(dustOutput("MT.AgI", 2 * U / 9)), List.of(), List.of(), 16);
    }

    private static void addQuartz(List<UniversalProcessingRecipe> result) {
        MaterialId blackQuartz = material("MT.BlackQuartz");
        var carbons = List.of(new Carbon(0, "MT.C", 2 * U), new Carbon(1, "MT.Coal", U),
            new Carbon(2, "MT.Charcoal", U));
        for (MaterialId quartz : members("Quartz")) {
            if (quartz.equals(blackQuartz)) continue;
            for (var form : List.of(new QuartzForm(511, "dust"), new QuartzForm(516, "gem"))) {
                for (Carbon carbon : carbons) {
                    add(result, form.firstLine() + carbon.offset(), path(quartz) + "/" + form.form(),
                        List.of(dustInput(carbon.symbol(), carbon.units()), formInput(quartz, form.form(), 1)),
                        List.of(dustOutput(blackQuartz, U)), List.of(), List.of(), 16);
                }
            }
        }
    }

    private static void addGunpowder(List<UniversalProcessingRecipe> result) {
        var carbons = List.of(new Carbon(0, "MT.C", 2), new Carbon(1, "MT.Charcoal", 2),
            new Carbon(2, "MT.Coal", 1), new Carbon(3, "MT.CoalCoke", 1));
        for (Carbon carbon : carbons) {
            addGunpowder(result, 522 + carbon.offset(), "soul_sand/blaze", carbon, "MT.SoulSand", U,
                "MT.Blaze", U / 9, 3 * U, 64);
            addGunpowder(result, 526 + carbon.offset(), "soul_sand/sulfur", carbon, "MT.SoulSand", U,
                "MT.S", U, 3 * U, 64);
            addGunpowder(result, 530 + carbon.offset(), "soul_sand/sulfur_small", carbon, "MT.SoulSand", U / 4,
                "MT.S", U / 4, 3 * U / 4, 16);
            addGunpowder(result, 534 + carbon.offset(), "soul_sand/sulfur_tiny", carbon, "MT.SoulSand", U / 9,
                "MT.S", U / 9, 3 * U / 9, 8);
        }
        for (String niter : List.of("MT.NaNO3", "MT.KNO3", "MT.Niter")) {
            String niterPath = path(material(niter));
            for (Carbon carbon : carbons) {
                addGunpowder(result, 539 + carbon.offset(), niterPath + "/blaze", carbon, niter, U,
                    "MT.Blaze", U / 9, 4 * U, 64);
                addGunpowder(result, 543 + carbon.offset(), niterPath + "/sulfur", carbon, niter, U,
                    "MT.S", U, 4 * U, 64);
                addGunpowder(result, 547 + carbon.offset(), niterPath + "/sulfur_small", carbon, niter, U / 4,
                    "MT.S", U / 4, U, 16);
                addGunpowder(result, 551 + carbon.offset(), niterPath + "/sulfur_tiny", carbon, niter, U / 9,
                    "MT.S", U / 9, 4 * U / 9, 8);
            }
            for (MaterialId silica : members("SiO2")) {
                addAerotheum(result, 556, niter, "MT.Blitz", silica);
                addAerotheum(result, 557, niter, "MT.Breeze", silica);
            }
            addCryotheum(result, 559, niter, U, U / 9, itemInput("minecraft:snowball", 1), 2 * U, 16,
                niterPath + "/snowball");
            addCryotheum(result, 560, niter, U, U / 9, dustInput("MT.Snow", U / 4), 2 * U, 16,
                niterPath + "/snow_dust_small");
            addCryotheum(result, 561, niter, 4 * U, 4 * U / 9, itemInput("minecraft:snow_block", 1), 8 * U, 64,
                niterPath + "/snow_block");
            addCryotheum(result, 562, niter, 4 * U, 4 * U / 9, dustInput("MT.Snow", U), 8 * U, 64,
                niterPath + "/snow_dust");
        }
    }

    private static void addGunpowder(List<UniversalProcessingRecipe> result, int line, String suffix,
            Carbon carbon, String second, long secondUnits, String third, long thirdUnits,
            long outputUnits, long duration) {
        long carbonUnits = Math.multiplyExact(carbon.units(), secondUnits);
        add(result, line, suffix + "/" + path(material(carbon.symbol())),
            List.of(dustInput(carbon.symbol(), carbonUnits), dustInput(second, secondUnits),
                dustInput(third, thirdUnits)),
            List.of(dustOutput("MT.Gunpowder", outputUnits)), List.of(), List.of(), duration);
    }

    private static void addAerotheum(List<UniversalProcessingRecipe> result, int line, String niter,
            String coldMaterial, MaterialId silica) {
        add(result, line, path(material(niter)) + "/" + path(material(coldMaterial)) + "/" + path(silica),
            List.of(dustInput("MT.Redstone", U), dustInput(niter, U), dustInput(coldMaterial, U / 9),
                dustInput(silica, U)),
            List.of(dustOutput("MT.Aerotheum", 2 * U)), List.of(), List.of(), 16);
    }

    private static void addCryotheum(List<UniversalProcessingRecipe> result, int line, String niter,
            long baseUnits, long blizzUnits, Optional<RecipeIngredient> snow, long outputUnits,
            long duration, String suffix) {
        add(result, line, suffix, List.of(dustInput("MT.Redstone", baseUnits), dustInput(niter, baseUnits),
            dustInput("MT.Blizz", blizzUnits), snow),
            List.of(dustOutput("MT.Cryotheum", outputUnits)), List.of(), List.of(), duration);
    }

    private static void addThermalCompounds(List<UniversalProcessingRecipe> result) {
        add(result, 564, "pyrotheum/blaze_fluid",
            List.of(dustInput("MT.Redstone", U), dustInput("MT.Coal", U), dustInput("MT.S", U)),
            List.of(dustOutput("MT.Pyrotheum", 2 * U)), List.of(fluid("blaze", 1000)), List.of(), 16);
        add(result, 565, "pyrotheum/blaze_dust",
            List.of(dustInput("MT.Redstone", U), dustInput("MT.Blaze", U / 9), dustInput("MT.Coal", U),
                dustInput("MT.S", U)),
            List.of(dustOutput("MT.Pyrotheum", 2 * U)), List.of(), List.of(), 16);
        add(result, 567, "thermal_compounds/mana", List.of(), List.of(),
            List.of(fluid("pyrotheum", 1), fluid("cryotheum", 1), fluid("petrotheum", 1),
                fluid("aerotheum", 1)),
            List.of(fluid("mana", 10)), 16);
    }

    private static void addIronWood(List<UniversalProcessingRecipe> result) {
        addIronWood(result, 570, 32, 2 * U, List.of(dustInput("MT.GildedIron", U), dustInput("MT.LiveRoot", U)));
        addIronWood(result, 571, 32, 2 * U, ironWoodInputs("MT.Fe", U, U, U / 9));
        addIronWood(result, 572, 32, 2 * U, ironWoodInputs("MT.Steel", U, U, U / 9));
        addIronWood(result, 573, 32, 2 * U, ironWoodInputs("MT.Knightmetal", U, U, U / 9));
        addIronWood(result, 574, 32, 2 * U, ironWoodInputs("MT.OREMATS.BrownLimonite", 4 * U, U, U / 9));
        addIronWood(result, 575, 32, 2 * U, ironWoodInputs("MT.OREMATS.YellowLimonite", 4 * U, U, U / 9));
        addIronWood(result, 576, 64, 4 * U, ironWoodInputs("MT.Fe2O3", 5 * U, 2 * U, 2 * U / 9));
        addIronWood(result, 577, 96, 6 * U, ironWoodInputs("MT.OREMATS.Magnetite", 7 * U, 3 * U, 3 * U / 9));
        addIronWood(result, 578, 96, 6 * U,
            ironWoodInputs("MT.OREMATS.BasalticMineralSand", 7 * U, 3 * U, 3 * U / 9));
        addIronWood(result, 579, 96, 6 * U,
            ironWoodInputs("MT.OREMATS.GraniticMineralSand", 7 * U, 3 * U, 3 * U / 9));
    }

    private static List<Optional<RecipeIngredient>> ironWoodInputs(String iron, long ironUnits,
            long rootUnits, long goldUnits) {
        return List.of(dustInput(iron, ironUnits), dustInput("MT.LiveRoot", rootUnits),
            dustInput("MT.Au", goldUnits));
    }

    private static void addIronWood(List<UniversalProcessingRecipe> result, int line, long duration,
            long outputUnits, List<Optional<RecipeIngredient>> inputs) {
        add(result, line, "ironwood", inputs, List.of(dustOutput("MT.IronWood", outputUnits)),
            List.of(), List.of(), duration);
    }

    private static void addDyeCombinations(List<UniversalProcessingRecipe> result) {
        var rows = List.of(
            new DyeMix(583, "red", "blue", "purple"), new DyeMix(584, "green", "blue", "cyan"),
            new DyeMix(585, "red", "white", "pink"), new DyeMix(586, "green", "white", "lime"),
            new DyeMix(587, "blue", "white", "lightblue"),
            new DyeMix(588, "purple", "pink", "magenta"),
            new DyeMix(589, "red", "yellow", "orange"),
            new DyeMix(590, "black", "white", "gray"),
            new DyeMix(591, "gray", "white", "lightgray"));
        for (String family : List.of("watermixed", "flower", "chemical")) {
            for (DyeMix row : rows) {
                add(result, row.line(), "dye_mix/" + family, List.of(), List.of(),
                    List.of(fluid("dye." + family + "." + row.first(), 1000),
                        fluid("dye." + family + "." + row.second(), 1000)),
                    List.of(fluid("dye." + family + "." + row.output(), 2000)), 64);
            }
        }
    }

    private static void addLubricants(List<UniversalProcessingRecipe> result) {
        var rows = List.of(
            new Lubricant(611, "hotfryingoil", 1000), new Lubricant(612, "sunfloweroil", 1000),
            new Lubricant(613, "oliveoil", 1000), new Lubricant(614, "nutoil", 1000),
            new Lubricant(615, "linoil", 1000), new Lubricant(616, "hempoil", 1000),
            new Lubricant(617, "fishoil", 1000), new Lubricant(618, "whaleoil", 1000),
            new Lubricant(619, "seedoil", 1000), new Lubricant(620, "plantoil", 1000),
            new Lubricant(621, "canolaoil", 2000), new Lubricant(622, "creosote", 2000),
            new Lubricant(623, "soulsandoil", 3000), new Lubricant(624, "liquid_light_oil", 3000),
            new Lubricant(625, "lightoil", 3000), new Lubricant(626, "oil", 4000),
            new Lubricant(627, "hotcrude", 4000), new Lubricant(628, "liquid_medium_oil", 4000),
            new Lubricant(629, "liquid_heavy_oil", 5000),
            new Lubricant(630, "heavyoil", 5000),
            new Lubricant(631, "liquid_extra_heavy_oil", 6000));
        for (String material : List.of("MT.Talc", "MT.Redstone")) {
            for (Lubricant row : rows) {
                add(result, row.line(), "lubricant/" + path(material(material)),
                    List.of(dustInput(material, U)), List.of(), List.of(fluid(row.oil(), 1000)),
                    List.of(fluid("lubricant", row.outputMb())), 16);
            }
        }
    }

    private static void addRoadStripe(List<UniversalProcessingRecipe> result) {
        add(result, 635, "road_stripe", List.of(dustInput("MT.Glass", U), dustInput("MT.Asphalt", U)),
            List.of(Optional.of(item("gt6modern:rail_road", 4))),
            List.of(fluid("latex", 1000), fluid("dye.chemical.white", 1000)), List.of(), 64);
    }

    private static Optional<RecipeIngredient> dustInput(String legacySymbol, long units) {
        return dustInput(material(legacySymbol), units);
    }

    private static Optional<RecipeIngredient> dustInput(MaterialId material, long units) {
        var nativeStack = nativeDust(material, units);
        if (nativeStack.isPresent()) {
            var stack = nativeStack.orElseThrow();
            return Optional.of(new RecipeIngredient(
                new RecipeItemSelector.Item(stack.itemId(), stack.components()), stack.itemCount()));
        }
        return dustForm(material, units).map(form -> {
            var provider = org.gt6modern.core.content.CatalogMaterialBindings.vanillaItem(material, form.path());
            if (provider.isPresent()) {
                var itemId = provider.orElseThrow();
                return new RecipeIngredient(
                    new RecipeItemSelector.Item(itemId, Map.of()), form.count());
            }
            return new RecipeIngredient(
                new RecipeItemSelector.CatalogMaterial(material, form.path()), form.count());
        });
    }

    private static Optional<RecipeItemStack> dustOutput(String legacySymbol, long units) {
        return dustOutput(material(legacySymbol), units);
    }

    private static Optional<RecipeItemStack> dustOutput(MaterialId material, long units) {
        var nativeStack = nativeDust(material, units);
        if (nativeStack.isPresent()) return nativeStack;
        return dustForm(material, units).flatMap(form ->
            CatalogRecipeFormResolver.resolve(material, form.path(), form.count()));
    }

    private static Optional<RecipeItemStack> nativeDust(MaterialId material, long units) {
        if (units % U != 0) return Optional.empty();
        String itemId;
        if (material.equals(material("MT.Redstone"))) itemId = "minecraft:redstone";
        else if (material.equals(material("MT.Gunpowder"))) itemId = "minecraft:gunpowder";
        else if (material.equals(material("MT.Glowstone"))) itemId = "minecraft:glowstone_dust";
        else return Optional.empty();
        return Optional.of(item(itemId, units / U));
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
        if (material.equals(material("MT.NetherQuartz")) && form.equals("gem")) {
            return itemInput("minecraft:quartz", count);
        }
        if (CatalogRecipeFormResolver.resolve(material, form, count).isEmpty()) return Optional.empty();
        return Optional.of(new RecipeIngredient(new RecipeItemSelector.CatalogMaterial(material, form), count));
    }

    private static Optional<RecipeIngredient> itemInput(String id, long count) {
        var stack = item(id, count);
        return Optional.of(new RecipeIngredient(new RecipeItemSelector.Item(stack.itemId(), stack.components()), count));
    }

    private static RecipeItemStack item(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static Optional<FluidVolume> materialFluid(String legacyName, long materialUnits) {
        var entry = fluidEntry(legacyName);
        if (entry.isEmpty()) return Optional.empty();
        long scaled = Math.multiplyExact(entry.orElseThrow().amountPerMaterialUnitMb(), materialUnits);
        if (scaled % U != 0) {
            throw new IllegalStateException("Non-integral material fluid amount: " + legacyName);
        }
        return Optional.of(new FluidVolume(entry.orElseThrow().id(), scaled / U));
    }

    private static Optional<FluidVolume> scaledFluid(String legacyName, long baseAmount,
            long numerator, long denominator) {
        return fluidEntry(legacyName).map(entry ->
            new FluidVolume(entry.id(), Math.multiplyExact(baseAmount, numerator) / denominator));
    }

    private static Optional<FluidVolume> fluid(String legacyName, long amountMb) {
        return fluidEntry(legacyName).map(entry -> new FluidVolume(entry.id(), amountMb));
    }

    private static Optional<FluidCatalogEntry> fluidEntry(String legacyName) {
        return CompleteFluidCatalog.loadDefault().resolveLegacyName(legacyName);
    }

    private static void add(List<UniversalProcessingRecipe> result, int line, String suffix,
            List<Optional<RecipeIngredient>> itemInputs, List<Optional<RecipeItemStack>> itemOutputs,
            List<Optional<FluidVolume>> fluidInputs, List<Optional<FluidVolume>> fluidOutputs,
            long duration) {
        if (itemInputs.stream().anyMatch(Optional::isEmpty)
                || itemOutputs.stream().anyMatch(Optional::isEmpty)
                || fluidInputs.stream().anyMatch(Optional::isEmpty)
                || fluidOutputs.stream().anyMatch(Optional::isEmpty)) return;
        var outputs = itemOutputs.stream().map(Optional::orElseThrow).toList();
        result.add(new UniversalProcessingRecipe(
            RecipeId.gt6Modern("f04/other/mixer/source_%04d/%s".formatted(line, suffix)),
            StarterRecipeMaps.MIXER,
            itemInputs.stream().map(Optional::orElseThrow).toList(), outputs,
            java.util.Collections.nCopies(outputs.size(), 10000),
            fluidInputs.stream().map(Optional::orElseThrow).toList(),
            fluidOutputs.stream().map(Optional::orElseThrow).toList(), duration,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION, 16), 0, FLAGS));
    }

    private static List<MaterialId> members(String group) {
        return RuleMaterialProfiles.members(group).stream().map(profile -> profile.materialId()).toList();
    }

    private static MaterialId material(String legacySymbol) {
        return MaterialCatalog.loadDefault().resolveLegacySymbol(legacySymbol).orElseThrow().id();
    }

    private static String path(MaterialId material) {
        return material.value().path();
    }

    private record FluidRow(int line, String legacyName) {}
    private record DyeSource(String key, String legacyName, long amountMb) {}
    private record DyeMix(int line, String first, String second, String output) {}
    private record Lubricant(int line, String oil, long outputMb) {}
    private record Carbon(int offset, String symbol, long units) {}
    private record QuartzForm(int firstLine, String form) {}
    private record DustForm(String path, long count) {}
}

