// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidCatalogEntry;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.machine.LegacyRopeRecipeStacks;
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
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;
import org.gt6modern.core.recipe.rule.LegacyColoredRecipeStacks;
import org.gt6modern.core.recipe.rule.LegacyDyeFluidRecipes;
import org.gt6modern.core.recipe.rule.LegacyGrassRecipeStacks;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.registry.NamespacedId;

/** Other late specialty families: Lightning, Drying, Centrifuge, Coagulator, Crystallisation and Loom. */
public final class OtherLateSpecialtyRuleDefinitions {
    public static final String LEGACY_SOURCE = "src/main/java/gregtech/loaders/c/Loader_Recipes_Other.java";
    public static final String LEGACY_COMMIT = FormingRuleCatalog.LEGACY_COMMIT;

    private static final long U = MaterialAmount.UNITS_PER_WHOLE;
    private static final MaterialCatalog MATERIALS = MaterialCatalog.loadDefault();
    private static final CompleteFluidCatalog FLUIDS = CompleteFluidCatalog.loadDefault();
    private static final List<String> DYE_MATERIALS = List.of(
        "MT.Black", "MT.Red", "MT.Green", "MT.Brown", "MT.Blue", "MT.Purple", "MT.Cyan", "MT.LightGray",
        "MT.Gray", "MT.Pink", "MT.Lime", "MT.Yellow", "MT.LightBlue", "MT.Magenta", "MT.Orange", "MT.White");
    private static final List<String> GASES = List.of("MT.He", "MT.Ne", "MT.Ar", "MT.Kr", "MT.Xe", "MT.Rn");
    private static final List<Crystal> CRYSTALS = List.of(
        new Crystal(683, "MT.Si", U / 9, "MT.Si", 35 * U / 9, "MT.Si", 1, 16, 72000, 1),
        new Crystal(684, "MT.Ge", U / 9, "MT.Ge", 35 * U / 9, "MT.Ge", 1, 16, 72000, 1),
        new Crystal(685, "MT.RedstoneAlloy", U / 9, "MT.RedstoneAlloy", 35 * U / 9, "MT.RedstoneAlloy", 1, 16, 72000, 1),
        new Crystal(686, "MT.NikolineAlloy", U / 9, "MT.NikolineAlloy", 35 * U / 9, "MT.NikolineAlloy", 1, 16, 72000, 1),
        new Crystal(687, "MT.Si", U, "MT.Si", 35 * U, "MT.Si", 9, 16, 648000, 9),
        new Crystal(688, "MT.Ge", U, "MT.Ge", 35 * U, "MT.Ge", 9, 16, 648000, 9),
        new Crystal(689, "MT.RedstoneAlloy", U, "MT.RedstoneAlloy", 35 * U, "MT.RedstoneAlloy", 9, 16, 648000, 9),
        new Crystal(690, "MT.NikolineAlloy", U, "MT.NikolineAlloy", 35 * U, "MT.NikolineAlloy", 9, 16, 648000, 9),
        new Crystal(692, "MT.Al2O3", U / 9, "MT.Al2O3", 29 * U / 9, "MT.Sapphire", 1, 256, 18000, 1),
        new Crystal(693, "MT.Al2O3", U, "MT.Al2O3", 29 * U, "MT.Sapphire", 9, 256, 156000, 9),
        new Crystal(695, "MT.Mg", 2 * U / 3, "MT.Al2O3", 10 * U / 3, "MT.GreenSapphire", 1, 256, 18000, 1),
        new Crystal(696, "MT.Ti", 2 * U / 3, "MT.Al2O3", 10 * U / 3, "MT.YellowSapphire", 1, 256, 18000, 1),
        new Crystal(697, "MT.Cu", 2 * U / 3, "MT.Al2O3", 10 * U / 3, "MT.OrangeSapphire", 1, 256, 18000, 1),
        new Crystal(698, "MT.Fe", 2 * U / 3, "MT.Al2O3", 10 * U / 3, "MT.BlueSapphire", 1, 256, 18000, 1),
        new Crystal(699, "MT.V", 2 * U / 3, "MT.Al2O3", 10 * U / 3, "MT.PurpleSapphire", 1, 256, 18000, 1),
        new Crystal(700, "MT.Cr", 2 * U / 3, "MT.Al2O3", 10 * U / 3, "MT.Ruby", 1, 256, 18000, 1),
        new Crystal(701, "MT.Mg", 2 * U, "MT.Al2O3", 10 * U, "MT.GreenSapphire", 3, 256, 52000, 3),
        new Crystal(702, "MT.Ti", 2 * U, "MT.Al2O3", 10 * U, "MT.YellowSapphire", 3, 256, 52000, 3),
        new Crystal(703, "MT.Cu", 2 * U, "MT.Al2O3", 10 * U, "MT.OrangeSapphire", 3, 256, 52000, 3),
        new Crystal(704, "MT.Fe", 2 * U, "MT.Al2O3", 10 * U, "MT.BlueSapphire", 3, 256, 52000, 3),
        new Crystal(705, "MT.V", 2 * U, "MT.Al2O3", 10 * U, "MT.PurpleSapphire", 3, 256, 52000, 3),
        new Crystal(706, "MT.Cr", 2 * U, "MT.Al2O3", 10 * U, "MT.Ruby", 3, 256, 52000, 3));
    private static final List<UniversalProcessingRecipe> ALL = definitions();

    private OtherLateSpecialtyRuleDefinitions() {}

    public static List<UniversalProcessingRecipe> all() {
        return ALL;
    }

    private static List<UniversalProcessingRecipe> definitions() {
        var result = new ArrayList<UniversalProcessingRecipe>();
        add(result, 638, "certus", StarterRecipeMaps.LIGHTNING, 2048, 16, 1,
            List.of(formInput("MT.CertusQuartz", "gem", 1)), List.of(formOutput("MT.ChargedCertusQuartz", "gem", 1)),
            List.of(), List.of());
        for (int color = 0; color < 16; color++) {
            MaterialId dye = material(DYE_MATERIALS.get(color));
            add(result, 673, "water_" + color, StarterRecipeMaps.DRYING, 40, 16, 0,
                List.of(), List.of(formOutput(dye, "dust_tiny", 1)),
                List.of(dyeFluid(color, "dye.watermixed.")), List.of(fluid("ic2distilledwater", 20)));
            add(result, 674, "flower_" + color, StarterRecipeMaps.DRYING, 20, 16, 0,
                List.of(), List.of(formOutput(dye, "dust_tiny", 1)),
                List.of(dyeFluid(color, "dye.flower.")), List.of(fluid("ic2distilledwater", 10)));
        }
        add(result, 677, "fish_oil", StarterRecipeMaps.CENTRIFUGE, 16, 64, 0,
            List.of(), List.of(), List.of(legacyMaterialFluid("fishoil", U / 8)),
            List.of(legacyMaterialFluid("mercury", 1)));
        add(result, 678, "whale_oil", StarterRecipeMaps.CENTRIFUGE, 16, 64, 0,
            List.of(), List.of(), List.of(legacyMaterialFluid("whaleoil", U / 8)),
            List.of(legacyMaterialFluid("mercury", 1)));
        add(result, 680, "latex", StarterRecipeMaps.COAGULATOR, 256, 0, 0,
            List.of(), List.of(formOutput("MT.Rubber", "nugget", 1)), List.of(fluid("latex", 144 / 9)), List.of());
        for (String gasSymbol : GASES) {
            Optional<FluidVolume> gas = materialFluid(gasSymbol, FluidPhase.GAS, U);
            String gasName = material(gasSymbol).value().path();
            for (Crystal crystal : CRYSTALS) {
                add(result, crystal.line(), gasName, StarterRecipeMaps.CRYSTALLISATION_CRUCIBLE,
                    crystal.duration(), crystal.eut(), 0,
                    List.of(dustInput(crystal.inputMaterial(), crystal.inputUnits())),
                    List.of(formOutput(crystal.outputMaterial(), "boule_gt", crystal.outputCount())),
                    List.of(scale(gas, crystal.gasMultiplier()),
                        materialFluid(crystal.moltenMaterial(), FluidPhase.LIQUID, crystal.moltenUnits())),
                    List.of());
            }
        }
        for (int color = 0; color < 16; color++) {
            addLoom(result, 767, "fiber_" + color, formInput(DYE_MATERIALS.get(15 - color), "plant_gt_fiber", 4), 32011);
        }
        addLoom(result, 768, "copper_fiber", formInput("MT.Cu", "plant_gt_fiber", 4), 32011);
        addLoom(result, 769, "string", itemInput("minecraft:string", 4), 32012);
        addLoom(result, 770, "plastic", formInput("MT.Plastic", "wire_fine", 4), 32014);
        addLoom(result, 771, "vine", itemInput("minecraft:vine", 4), 32108);
        for (var profile : RuleMaterialProfiles.members("Steel")) {
            addLoom(result, 773, profile.materialId().value().path(), formInput(profile.materialId(), "wire_fine", 4), 32112);
        }
        add(result, 913, "ender_te", StarterRecipeMaps.LIGHTNING, 512, 512, 0,
            List.of(formInput("MT.Netherite", "block_solid", 1)), List.of(formOutput("MT.NetherStar", "gem", 1)),
            List.of(fluid("molten.enderpearl", 1000), fluid("soulsandoil", 5000)), List.of());
        add(result, 930, "ender", StarterRecipeMaps.LIGHTNING, 512, 512, 0,
            List.of(formInput("MT.Netherite", "block_solid", 1)), List.of(formOutput("MT.NetherStar", "gem", 1)),
            List.of(fluid("molten.enderpearl", 576), fluid("soulsandoil", 5000)), List.of());
        result.sort(Comparator.comparing(UniversalProcessingRecipe::id));
        return List.copyOf(result);
    }

    private static void addLoom(List<UniversalProcessingRecipe> result, int line, String suffix,
            Optional<RecipeIngredient> input, int ropeId) {
        add(result, line, suffix, StarterRecipeMaps.LOOM, line == 773 ? 64 : 16, 16, 10,
            List.of(input), List.of(LegacyRopeRecipeStacks.resolve(ropeId)), List.of(), List.of());
    }

    private static Optional<FluidVolume> dyeFluid(int color, String prefix) {
        return LegacyDyeFluidRecipes.requiredSources(color).stream()
            .filter(source -> source.legacyName().startsWith(prefix)).findFirst()
            .flatMap(source -> fluid(source.legacyName(), LegacyDyeFluidRecipes.scaleRoundUp(source.sourceAmountMb(), 6)));
    }

    private static Optional<RecipeIngredient> dustInput(String symbol, long units) {
        MaterialId id = material(symbol);
        for (String form : List.of("dust", "dust_small", "dust_tiny", "dust_div72")) {
            long formUnits = RuleMaterialProfiles.formAmount(form).units();
            if (units % formUnits == 0) {
                var stack = CatalogRecipeFormResolver.resolve(id, form, units / formUnits);
                if (stack.isPresent()) return stack.map(OtherLateSpecialtyRuleDefinitions::ingredient);
            }
        }
        return Optional.empty();
    }

    private static Optional<RecipeIngredient> formInput(String symbol, String form, long count) {
        return formInput(material(symbol), form, count);
    }

    private static Optional<RecipeIngredient> formInput(MaterialId material, String form, long count) {
        return CatalogRecipeFormResolver.resolve(material, form, count).map(OtherLateSpecialtyRuleDefinitions::ingredient);
    }

    private static Optional<RecipeIngredient> itemInput(String id, long count) {
        return Optional.of(ingredient(item(id, count)));
    }

    private static Optional<RecipeItemStack> formOutput(String symbol, String form, long count) {
        return formOutput(material(symbol), form, count);
    }

    private static Optional<RecipeItemStack> formOutput(MaterialId material, String form, long count) {
        if (material.equals(material("MT.NetherStar")) && form.equals("gem")) return Optional.of(item("minecraft:nether_star", count));
        return CatalogRecipeFormResolver.resolve(material, form, count);
    }

    private static Optional<FluidVolume> materialFluid(String materialSymbol, FluidPhase phase, long units) {
        MaterialId material = material(materialSymbol);
        return FLUIDS.entries().stream()
            .filter(entry -> entry.materialId().equals(material.toString()) && entry.phase() == phase)
            .findFirst().map(entry -> new FluidVolume(entry.id(),
            Math.multiplyExact(entry.amountPerMaterialUnitMb(), units) / U));
    }

    private static Optional<FluidVolume> legacyMaterialFluid(String legacyName, long units) {
        return fluidEntry(legacyName).map(entry -> {
            long numerator = Math.multiplyExact(entry.amountPerMaterialUnitMb(), units);
            long amount = numerator / U + (numerator % U == 0 ? 0 : 1);
            return new FluidVolume(entry.id(), amount);
        });
    }

    private static Optional<FluidVolume> scale(Optional<FluidVolume> fluid, long multiplier) {
        return fluid.map(value -> new FluidVolume(value.fluidId(), Math.multiplyExact(value.amountMb(), multiplier)));
    }

    private static Optional<FluidVolume> fluid(String legacyName, long amount) {
        return fluidEntry(legacyName).map(entry -> new FluidVolume(entry.id(), amount));
    }

    private static Optional<FluidCatalogEntry> fluidEntry(String legacyName) {
        return FLUIDS.resolveLegacyName(legacyName);
    }

    private static RecipeIngredient ingredient(RecipeItemStack stack) {
        return new RecipeIngredient(new RecipeItemSelector.Item(stack.itemId(), stack.components()), stack.itemCount());
    }

    private static RecipeItemStack item(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static MaterialId material(String symbol) {
        return MATERIALS.resolveLegacySymbol(symbol).orElseThrow(() -> new IllegalStateException("Missing material " + symbol)).id();
    }

    private static void add(List<UniversalProcessingRecipe> result, int line, String suffix,
            RecipeMapId map, long duration, long eut, int selector,
            List<Optional<RecipeIngredient>> inputs, List<Optional<RecipeItemStack>> outputs,
            List<Optional<FluidVolume>> fluidInputs, List<Optional<FluidVolume>> fluidOutputs) {
        if (inputs.stream().anyMatch(Optional::isEmpty) || outputs.stream().anyMatch(Optional::isEmpty)
                || fluidInputs.stream().anyMatch(Optional::isEmpty) || fluidOutputs.stream().anyMatch(Optional::isEmpty)) return;
        var concreteOutputs = outputs.stream().map(Optional::orElseThrow).toList();
        result.add(new UniversalProcessingRecipe(
            RecipeId.gt6Modern("f04/other/late/source_%04d/%s".formatted(line, suffix)), map,
            inputs.stream().map(Optional::orElseThrow).toList(), concreteOutputs,
            java.util.Collections.nCopies(concreteOutputs.size(), 10000),
            fluidInputs.stream().map(Optional::orElseThrow).toList(),
            fluidOutputs.stream().map(Optional::orElseThrow).toList(), duration,
            new EnergyRequirement(energyType(map), eut), 0, RecipeFlags.LEGACY_DEFAULTS, selector));
    }

    private static EnergyTypeId energyType(RecipeMapId map) {
        if (map.equals(StarterRecipeMaps.CENTRIFUGE)) return StarterEnergyTypes.KINETIC_ROTATION;
        if (map.equals(StarterRecipeMaps.LOOM)) return StarterEnergyTypes.KINETIC_PUSH;
        return StarterEnergyTypes.ELECTRICITY;
    }

    private record Crystal(int line, String inputMaterial, long inputUnits, String moltenMaterial,
        long moltenUnits, String outputMaterial, long outputCount, long eut, long duration, long gasMultiplier) {}
}