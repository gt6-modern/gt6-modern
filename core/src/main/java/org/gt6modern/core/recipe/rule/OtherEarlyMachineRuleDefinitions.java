// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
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

/** Source-shaped early machine definitions from Loader_Recipes_Other149-166 and 225-395. */
public final class OtherEarlyMachineRuleDefinitions {
    private static final NamespacedId MATERIAL_COMPONENT = NamespacedId.parse("gt6modern:material_id");
    public static final String LEGACY_SOURCE =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_Other.java";
    public static final String LEGACY_COMMIT = FormingRuleCatalog.LEGACY_COMMIT;
    public static final Set<Integer> OWNED_SOURCE_LINES = Set.of(
        149, 151, 153, 154, 158, 159, 160, 161, 162, 163, 164, 165, 166,
        226, 227, 231, 233, 234, 235, 236, 237, 238,
        240, 241, 242, 243, 244, 245, 247, 249,
        253, 254, 257, 258, 261, 262, 265, 266, 269, 270, 273, 274,
        277, 278, 281, 282, 285, 286, 289, 290, 293, 294, 297, 298, 301, 302,
        306, 307, 308, 311, 312, 315, 316, 317, 318, 319, 322, 323,
        327, 329, 331, 333, 335, 337, 339, 341, 343, 345, 347, 349, 351);
    /** The pinned source gates these rows on three Phase-13-only external fluids. */
    public static final Set<Integer> CONDITIONAL_UNAVAILABLE_SOURCE_LINES = Set.of(226, 227);
    /**
     * These source rows produce {@code BlocksGT.Asphalt} with meaningful dye metadata.
     * The current host exposes only one stateless {@code gt6modern:asphalt} carrier, so
     * emitting that same stack for every row would erase gameplay-visible color.
     */
    public static final Map<Integer, String> ASPHALT_COLOR_BY_SOURCE_LINE = Map.ofEntries(
        Map.entry(327, "gray"), Map.entry(329, "white"), Map.entry(331, "black"),
        Map.entry(333, "gray"), Map.entry(335, "lightgray"), Map.entry(337, "lightblue"),
        Map.entry(339, "lime"), Map.entry(341, "green"), Map.entry(343, "red"),
        Map.entry(345, "yellow"), Map.entry(347, "orange"), Map.entry(349, "pink"),
        Map.entry(351, "brown"));
    public static final Map<Integer, String> CONCRETE_OUTPUT_BY_SOURCE_LINE = Map.of(
        322, "BlocksGT.ConcreteReinforced/DYE_INDEX_LightGray",
        323, "BlocksGT.Concrete/DYE_INDEX_LightGray");
    public static final Set<Integer> GT6_VARIANT_OUTPUT_PENDING_SOURCE_LINES =
        variantOutputPendingLines();
    public static final Set<Integer> REACHABLE_SOURCE_LINES = reachableLines();

    private static final RecipeFlags OPTIMIZED = new RecipeFlags(false, true, true);
    private static final MaterialCatalog MATERIALS = MaterialCatalog.loadDefault();
    private static final CompleteFluidCatalog FLUIDS = CompleteFluidCatalog.loadDefault();
    public static final long ASPHALT_MATERIAL_UNIT_MB = FLUIDS.resolveLegacyName("molten.asphalt")
        .orElseThrow().amountPerMaterialUnitMb();
    private static final List<Water> WATERS = List.of(
        new Water("water", FluidId.parse("minecraft:water")),
        new Water("mineral", requireFluid("potion.mineralwater")),
        new Water("distilled", requireFluid("ic2distilledwater")),
        new Water("spectral_dew", requireFluid("spectral_dew")));
    private static final List<UniversalProcessingRecipe> ALL = definitions();

    private OtherEarlyMachineRuleDefinitions() {}

    public static List<UniversalProcessingRecipe> all() {
        return ALL;
    }

    private static Set<Integer> reachableLines() {
        var result = new LinkedHashSet<>(OWNED_SOURCE_LINES);
        result.removeAll(CONDITIONAL_UNAVAILABLE_SOURCE_LINES);
        result.removeAll(GT6_VARIANT_OUTPUT_PENDING_SOURCE_LINES);
        return Set.copyOf(result);
    }

    private static Set<Integer> variantOutputPendingLines() {
        var result = new LinkedHashSet<>(ASPHALT_COLOR_BY_SOURCE_LINE.keySet());
        result.addAll(CONCRETE_OUTPUT_BY_SOURCE_LINE.keySet());
        return Set.copyOf(result);
    }

    private static List<UniversalProcessingRecipe> definitions() {
        var result = new ArrayList<UniversalProcessingRecipe>();
        laserRecipes(result);
        nativeAdvancedLenses(result);
        waterLoopRecipes(result);
        dryConcreteRecipes(result);
        result.sort(java.util.Comparator.comparing(UniversalProcessingRecipe::id));
        return List.copyOf(result);
    }

    private static void laserRecipes(List<UniversalProcessingRecipe> result) {
        for (var member : members("Diamond")) {
            laser(result, 149, member, "plate_gem", 1, "green", 256, 30401);
        }
        for (var member : members("Emerald")) {
            laser(result, 151, member, "plate_gem", 1, "green", 256, 30403);
        }
        MaterialId ruby = material("MT.Ruby");
        for (var member : members("Sapphire")) {
            if (!member.equals(ruby)) laser(result, 153, member, "plate_gem", 1, "green", 256, 30404);
        }
        laser(result, 154, ruby, "plate_gem", 1, "green", 256, 30402);
        for (var member : members("Cu")) {
            laser(result, 158, member, "foil", 4, "red", 16, 30001);
        }
        laser(result, 159, material("MT.Au"), "foil", 4, "red", 16, 30003);
        laser(result, 160, material("MT.Pt"), "foil", 4, "red", 16, 30005);
        laser(result, 161, material("MT.Thaumium"), "foil", 4, "red", 16, 30011);
        laser(result, 162, material("MT.Manasteel"), "foil", 4, "red", 16, 30011);
        laser(result, 163, material("MT.Mithril"), "foil", 4, "red", 16, 30011);
        laser(result, 164, material("MT.Netherite"), "foil", 4, "red", 16, 30011);
        laser(result, 165, material("MT.Enderium"), "foil", 4, "red", 16, 30013);
        laser(result, 166, material("MT.Signalum"), "foil", 4, "red", 16, 30015);
    }

    private static void laser(List<UniversalProcessingRecipe> result, int line, MaterialId material,
            String form, long count, String lensColor, long rate, int outputMeta) {
        var input = ingredient(material, form, count);
        if (input.isEmpty()) return;
        var lens = new RecipeIngredient(new RecipeItemSelector.Tag(
            NamespacedId.parse("c:lenses/" + lensColor), Map.of()), 0);
        add(result, line, StarterRecipeMaps.LASER_ENGRAVER, StarterEnergyTypes.LIGHT, rate, 64,
            List.of(input.orElseThrow(), lens), List.of(nativeItem(
                "gt6modern:standalone_multi_item_technological_" + outputMeta, 1)),
            List.of(), List.of(), material.value().path());
    }

    /** MT lens declarations, not material RGB or a blanket form_lens tag. */
    private static void nativeAdvancedLenses(List<UniversalProcessingRecipe> result) {
        var greenLenses = List.of(
            "MT.DiamondGreen", "MT.Emerald", "MT.GreenSapphire", "MT.Spinel", "MT.JasperGreen",
            "MT.TigerEyeGreen", "MT.AventurineGreen", "MT.Amazonite", "MT.Jade", "MT.GreenMiddle",
            "MT.InfusedEarth", "MT.HexoriumGreen");
        for (var member : members("Diamond")) {
            nativeLenses(result, 149, member, "plate_gem", 1, 256, 30401, greenLenses);
        }
        for (var member : members("Emerald")) {
            nativeLenses(result, 151, member, "plate_gem", 1, 256, 30403, greenLenses);
        }
        MaterialId ruby = material("MT.Ruby");
        for (var member : members("Sapphire")) {
            if (!member.equals(ruby)) {
                nativeLenses(result, 153, member, "plate_gem", 1, 256, 30404, greenLenses);
            }
        }
        nativeLenses(result, 154, ruby, "plate_gem", 1, 256, 30402, greenLenses);
        var redLenses = List.of(
            "MT.DiamondRed", "MT.Bixbite", "MT.Ruby", "MT.BalasRuby", "MT.Almandine", "MT.Spessartine",
            "MT.Jasper", "MT.TigerEyeRed", "MT.AventurineRed", "MT.OnyxRed", "MT.CrimsonMiddle",
            "MT.Zircon", "MT.Redstone", "MT.InfusedFire", "MT.HexoriumRed", "MT.OREMATS.Realgar");
        for (var member : members("Cu")) {
            nativeLenses(result, 158, member, "foil", 4, 16, 30001, redLenses);
        }
        nativeLenses(result, 159, "MT.Au", "foil", 4, 16, 30003, redLenses);
        nativeLenses(result, 160, "MT.Pt", "foil", 4, 16, 30005, redLenses);
    }

    private static void nativeLenses(List<UniversalProcessingRecipe> result, int line, String inputSymbol,
            String form, long count, long rate, int output, List<String> lensSymbols) {
        nativeLenses(result, line, material(inputSymbol), form, count, rate, output, lensSymbols);
    }

    private static void nativeLenses(List<UniversalProcessingRecipe> result, int line, MaterialId inputMaterial,
            String form, long count, long rate, int output, List<String> lensSymbols) {
        var input = ingredient(inputMaterial, form, count);
        if (input.isEmpty()) return;
        for (String symbol : lensSymbols) {
            MaterialId lensMaterial = material(symbol);
            // Physical resolution needs a positive count; the matching catalyst consumes zero.
            var lens = ingredient(lensMaterial, "lens", 1);
            if (lens.isEmpty()) continue;
            add(result, line, StarterRecipeMaps.LASER_ENGRAVER, StarterEnergyTypes.LIGHT, rate, 64,
                List.of(input.orElseThrow(), new RecipeIngredient(lens.orElseThrow().selector(), 0)),
                List.of(nativeItem("gt6modern:standalone_multi_item_technological_" + output, 1)),
                List.of(), List.of(), inputMaterial.value().path() + "/native_lens/" + lensMaterial.value().path());
        }
    }

    private static void waterLoopRecipes(List<UniversalProcessingRecipe> result) {
        for (Water water : WATERS) {
            addForms(result, 231, StarterRecipeMaps.BATH, StarterEnergyTypes.ELECTRICITY, 0, 16,
                List.of(spec("MT.Coal", "dust", 1)), List.of(spec("MT.HydratedCoal", "dust", 1)),
                List.of(volume(water, 125)), List.of(), water.key());

            cryo(result, water, 233, "MT.NaNO3", false);
            cryo(result, water, 234, "MT.NaNO3", true);
            cryo(result, water, 235, "MT.KNO3", false);
            cryo(result, water, 236, "MT.KNO3", true);
            cryo(result, water, 237, "MT.Niter", false);
            cryo(result, water, 238, "MT.Niter", true);

            fluix(result, water, 240, "gem", "MT.VoidQuartz", false);
            fluix(result, water, 241, "dust", "MT.VoidQuartz", false);
            fluix(result, water, 242, "gem", "MT.NetherQuartz", true);
            fluix(result, water, 243, "dust", "MT.NetherQuartz", true);
            fluix(result, water, 244, "gem", "MT.MilkyQuartz", true);
            fluix(result, water, 245, "dust", "MT.MilkyQuartz", true);

            addForms(result, 249, StarterRecipeMaps.MIXER, StarterEnergyTypes.KINETIC_ROTATION, 16, 16,
                List.of(spec("MT.ConstructionFoam", "dust", 1)), List.of(),
                List.of(volume(water, 100)), List.of(fluid("ic2constructionfoam", 100)), water.key());
            cfoamRecipes(result, water);

            addForms(result, 306, StarterRecipeMaps.MIXER, StarterEnergyTypes.KINETIC_ROTATION, 16, 16,
                List.of(spec("MT.Indigo", "dust_tiny", 1)), List.of(),
                List.of(volume(water, 144)), List.of(fluid("indigo", 144)), water.key());
            addForms(result, 307, StarterRecipeMaps.MIXER, StarterEnergyTypes.KINETIC_ROTATION, 16, 36,
                List.of(spec("MT.Indigo", "dust_small", 1)), List.of(),
                List.of(volume(water, 324)), List.of(fluid("indigo", 324)), water.key());
            addForms(result, 308, StarterRecipeMaps.MIXER, StarterEnergyTypes.KINETIC_ROTATION, 16, 144,
                List.of(spec("MT.Indigo", "dust", 1)), List.of(),
                List.of(volume(water, 1296)), List.of(fluid("indigo", 1296)), water.key());
            addForms(result, 311, StarterRecipeMaps.MIXER, StarterEnergyTypes.KINETIC_ROTATION, 16, 144,
                List.of(spec("MT.Concrete", "block_dust", 1)), List.of(),
                List.of(volume(water, 4500)), List.of(fluid("concrete", 1296)), water.key());
            addForms(result, 312, StarterRecipeMaps.MIXER, StarterEnergyTypes.KINETIC_ROTATION, 16, 16,
                List.of(spec("MT.Concrete", "dust", 1)), List.of(),
                List.of(volume(water, 500)), List.of(fluid("concrete", 144)), water.key());
        }

        // This call is lexically inside FL.waters but does not depend on tWater; keep one effective definition.
        addForms(result, 247, StarterRecipeMaps.MIXER, StarterEnergyTypes.KINETIC_ROTATION, 16, 144,
            List.of(spec("MT.Peridot", "dust", 2), spec("MT.RareEarth", "dust", 1),
                spec("MT.MeteoricIron", "dust", 1), spec("MT.Obsidian", "dust", 5)),
            List.of(spec("MT.STONES.SkyStone", "dust", 9)), List.of(), List.of(), "sky_stone");
    }

    private static void cryo(List<UniversalProcessingRecipe> result, Water water, int line,
            String nitrate, boolean large) {
        addForms(result, line, StarterRecipeMaps.CRYO_MIXER, StarterEnergyTypes.CRYO, 16,
            large ? 128 : 32,
            List.of(spec("MT.Redstone", "dust", large ? 4 : 1),
                spec("MT.Blizz", "dust_tiny", large ? 4 : 1),
                spec(nitrate, "dust", large ? 4 : 1)),
            List.of(spec("MT.Cryotheum", "dust", large ? 8 : 2)),
            List.of(volume(water, large ? 1000 : 250)), List.of(), water.key());
    }

    private static void fluix(List<UniversalProcessingRecipe> result, Water water, int line,
            String form, String quartz, boolean redstone) {
        var inputs = new ArrayList<FormSpec>();
        inputs.add(spec("MT.ChargedCertusQuartz", form, 1));
        inputs.add(spec(quartz, form, 1));
        if (redstone) inputs.add(spec("MT.Redstone", "dust", 1));
        addForms(result, line, StarterRecipeMaps.MIXER, StarterEnergyTypes.KINETIC_ROTATION, 16, 64,
            inputs, List.of(spec("MT.Fluix", form, 2)), List.of(volume(water, 500)), List.of(), water.key());
    }

    private static void cfoamRecipes(List<UniversalProcessingRecipe> result, Water water) {
        var clay = members("Clay");
        var silica = members("SiO2");
        addCfoamGroup(result, water, clay, silica, 253, "ic2constructionfoam",
            List.of("MT.Stone", "MT.Concrete", "MT.Talc", "MT.STONES.Rhyolite", "MT.STONES.Gneiss",
                "MT.STONES.Shale", "MT.Oilshale", "MT.Dolomite", "MT.STONES.Chert", "MT.Asbestos"));
        addCfoamGroup(result, water, clay, silica, 257, "cfoam.white",
            List.of("MT.STONES.Diorite", "MT.STONES.Marble", "MT.Chalk", "MT.CaCO3", "MT.Endstone",
                "MT.STONES.Livingrock", "MT.STONES.Holystone", "MT.STONES.Castlerock"));
        addCfoamGroup(result, water, clay, silica, 261, "cfoam.black",
            List.of("MT.STONES.Basalt", "MT.STONES.Gabbro", "MT.STONES.GraniteBlack", "MT.STONES.Deepslate"));
        addCfoamGroup(result, water, clay, silica, 265, "cfoam.gray",
            List.of("MT.STONES.Migmatite", "MT.STONES.Eclogite", "MT.STONES.SpaceRock", "MT.STONES.Slate",
                "MT.STONES.Cragrock"));
        addCfoamGroup(result, water, clay, silica, 269, "cfoam.lightgray",
            List.of("MT.STONES.Andesite", "MT.STONES.Dacite", "MT.STONES.Deadrock", "MT.STONES.Greywacke",
                "MT.STONES.MoonRock", "MT.STONES.MoonTurf"));
        addCfoamGroup(result, water, clay, silica, 273, "cfoam.lightblue", List.of("MT.STONES.Blueschist"));
        addCfoamGroup(result, water, clay, silica, 277, "cfoam.lime",
            List.of("MT.STONES.Greenschist", "MT.STONES.Betweenstone", "MT.PrismarineLight"));
        addCfoamGroup(result, water, clay, silica, 281, "cfoam.green",
            List.of("MT.STONES.Pitstone", "MT.PrismarineDark", "MT.STONES.Mazestone"));
        addCfoamGroup(result, water, clay, silica, 285, "cfoam.red",
            List.of("MT.STONES.Redrock", "MT.STONES.MarsRock", "MT.STONES.MarsSand", "MT.Netherrack",
                "MT.STONES.GraniteRed", "MT.STONES.Granite"));
        addCfoamGroup(result, water, clay, silica, 289, "cfoam.yellow",
            List.of("MT.STONES.Komatiite", "MT.STONES.Templerock"));
        addCfoamGroup(result, water, clay, silica, 293, "cfoam.orange", List.of("MT.STONES.Limestone"));
        addCfoamGroup(result, water, clay, silica, 297, "cfoam.pink",
            List.of("MT.STONES.Quartzite", "MT.STONES.Siltstone"));
        addCfoamGroup(result, water, clay, silica, 301, "cfoam.brown",
            List.of("MT.STONES.Umber", "MT.STONES.Kimberlite"));
    }

    private static void addCfoamGroup(List<UniversalProcessingRecipe> result, Water water,
            List<MaterialId> clays, List<MaterialId> silica, int smallLine, String outputFluid,
            List<String> rockSymbols) {
        for (MaterialId clay : clays) for (MaterialId sand : silica) for (String rockSymbol : rockSymbols) {
            MaterialId rock = material(rockSymbol);
            String key = water.key() + "/" + rock.value().path() + "/" + sand.value().path()
                + "/" + clay.value().path();
            addForms(result, smallLine, StarterRecipeMaps.MIXER, StarterEnergyTypes.KINETIC_ROTATION, 16, 128,
                List.of(spec(rock, "dust", 6), spec(sand, "dust", 2), spec(clay, "dust_small", 1)),
                List.of(), List.of(volume(water, 1000)), List.of(fluid(outputFluid, 1000)), key);
            addForms(result, smallLine + 1, StarterRecipeMaps.MIXER, StarterEnergyTypes.KINETIC_ROTATION, 16, 512,
                List.of(spec(rock, "dust", 24), spec(sand, "dust", 8), spec(clay, "dust", 1)),
                List.of(), List.of(volume(water, 4000)), List.of(fluid(outputFluid, 4000)), key);
        }
    }

    private static void dryConcreteRecipes(List<UniversalProcessingRecipe> result) {
        var calcites = Set.copyOf(members("Calcite"));
        MaterialId concrete = material("MT.Concrete");
        for (MaterialId rock : members("Stone")) {
            if (rock.equals(concrete) || calcites.contains(rock)) continue;
            for (MaterialId calcite : calcites) for (MaterialId ash : members("Ash")) {
                String key = rock.value().path() + "/" + calcite.value().path() + "/" + ash.value().path();
                addForms(result, 315, StarterRecipeMaps.MIXER, StarterEnergyTypes.KINETIC_ROTATION, 16, 1296,
                    List.of(spec(rock, "block_dust", 9), spec(calcite, "block_dust", 1),
                        spec(ash, "block_dust", 1)), List.of(spec(concrete, "block_dust", 11)),
                    List.of(), List.of(), key);
                addForms(result, 316, StarterRecipeMaps.MIXER, StarterEnergyTypes.KINETIC_ROTATION, 16, 1296,
                    List.of(spec(rock, "block_dust", 9), spec(calcite, "block_dust", 1),
                        spec(ash, "dust", 9)), List.of(spec(concrete, "block_dust", 11)),
                    List.of(), List.of(), key);
                addForms(result, 317, StarterRecipeMaps.MIXER, StarterEnergyTypes.KINETIC_ROTATION, 16, 1296,
                    List.of(spec(rock, "block_dust", 9), spec(calcite, "dust", 9),
                        spec(ash, "block_dust", 1)), List.of(spec(concrete, "block_dust", 11)),
                    List.of(), List.of(), key);
                addForms(result, 318, StarterRecipeMaps.MIXER, StarterEnergyTypes.KINETIC_ROTATION, 16, 144,
                    List.of(spec(rock, "block_dust", 1), spec(calcite, "dust", 1), spec(ash, "dust", 1)),
                    List.of(spec(concrete, "dust", 11)), List.of(), List.of(), key);
                addForms(result, 319, StarterRecipeMaps.MIXER, StarterEnergyTypes.KINETIC_ROTATION, 16, 16,
                    List.of(spec(rock, "dust", 9), spec(calcite, "dust", 1), spec(ash, "dust", 1)),
                    List.of(spec(concrete, "dust", 11)), List.of(), List.of(), key);
            }
        }

    }

    private static void addForms(List<UniversalProcessingRecipe> result, int line, RecipeMapId map,
            EnergyTypeId energy, long rate, long duration, List<FormSpec> inputSpecs, List<FormSpec> outputSpecs,
            List<FluidVolume> fluidInputs, List<FluidVolume> fluidOutputs, String suffix) {
        addForms(result, line, map, energy, rate, duration, inputSpecs, outputSpecs,
            fluidInputs, fluidOutputs, suffix, List.of());
    }

    private static void addForms(List<UniversalProcessingRecipe> result, int line, RecipeMapId map,
            EnergyTypeId energy, long rate, long duration, List<FormSpec> inputSpecs, List<FormSpec> outputSpecs,
            List<FluidVolume> fluidInputs, List<FluidVolume> fluidOutputs, String suffix,
            List<RecipeItemStack> nativeOutputs) {
        var inputs = new ArrayList<RecipeIngredient>();
        for (FormSpec spec : inputSpecs) {
            var input = ingredient(spec.material(), spec.form(), spec.count());
            if (input.isEmpty()) return;
            inputs.add(input.orElseThrow());
        }
        var outputs = new ArrayList<RecipeItemStack>();
        for (FormSpec spec : outputSpecs) {
            var output = resolve(spec.material(), spec.form(), spec.count());
            if (output.isEmpty()) return;
            outputs.add(output.orElseThrow());
        }
        outputs.addAll(nativeOutputs);
        add(result, line, map, energy, rate, duration, inputs, outputs, fluidInputs, fluidOutputs, suffix);
    }

    private static void add(List<UniversalProcessingRecipe> result, int line, RecipeMapId map,
            EnergyTypeId energy, long rate, long duration, List<RecipeIngredient> itemInputs,
            List<RecipeItemStack> itemOutputs, List<FluidVolume> fluidInputs,
            List<FluidVolume> fluidOutputs, String suffix) {
        String mapPath = map.value().path();
        result.add(new UniversalProcessingRecipe(RecipeId.gt6Modern("f04/other_early/" + mapPath
                + "/source_" + String.format(java.util.Locale.ROOT, "%04d", line) + "/" + suffix),
            map, itemInputs, itemOutputs, null, fluidInputs, fluidOutputs, duration,
            new EnergyRequirement(energy, rate), 0, OPTIMIZED));
    }

    private static Optional<RecipeIngredient> ingredient(MaterialId material, String form, long count) {
        var stack = resolve(material, form, count);
        if (stack.isEmpty()) return Optional.empty();
        RecipeItemStack actual = stack.orElseThrow();
        RecipeItemSelector selector = actual.components().containsKey(MATERIAL_COMPONENT)
            ? new RecipeItemSelector.CatalogMaterial(material, form)
            : new RecipeItemSelector.Item(actual.itemId(), actual.components());
        return Optional.of(new RecipeIngredient(selector, count));
    }

    private static Optional<RecipeItemStack> resolve(MaterialId material, String form, long count) {
        // LoaderUnificationTargets maps these source identities to vanilla physical carriers.
        if (material.equals(material("MT.Redstone")) && form.equals("dust")) {
            return Optional.of(nativeItem("minecraft:redstone", count));
        }
        if (material.equals(material("MT.NetherQuartz")) && form.equals("gem")) {
            return Optional.of(nativeItem("minecraft:quartz", count));
        }
        return CatalogRecipeFormResolver.resolve(material, form, count);
    }

    private static FormSpec spec(String sourceSymbol, String form, long count) {
        return spec(material(sourceSymbol), form, count);
    }

    private static FormSpec spec(MaterialId material, String form, long count) {
        return new FormSpec(material, form, count);
    }

    private static List<MaterialId> members(String group) {
        return RuleMaterialProfiles.members(group).stream().map(RuleMaterialProfile::materialId).toList();
    }

    private static MaterialId material(String sourceSymbol) {
        return MATERIALS.resolveLegacySymbol(sourceSymbol).orElseThrow(() ->
            new IllegalStateException("Missing source material " + sourceSymbol)).id();
    }

    private static FluidId requireFluid(String legacyName) {
        return FLUIDS.resolveLegacyName(legacyName).orElseThrow(() ->
            new IllegalStateException("Missing source fluid " + legacyName)).id();
    }

    private static FluidVolume fluid(String legacyName, long amount) {
        return new FluidVolume(requireFluid(legacyName), amount);
    }

    private static FluidVolume volume(Water water, long amount) {
        return new FluidVolume(water.id(), amount);
    }

    private static RecipeItemStack nativeItem(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private record Water(String key, FluidId id) {}
    private record FormSpec(MaterialId material, String form, long count) {}
}

