// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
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

/** The seven advanced input families from pinned MultiItemTechnological, not a new tier ladder. */
public final class B02AdvancedManufacturingRecipes {
    public static final String LEGACY_SOURCE = "src/main/java/gregtech/items/MultiItemTechnological.java";
    public static final String LEGACY_COMMIT = FormingRuleCatalog.LEGACY_COMMIT;
    private static final MaterialCatalog MATERIALS = MaterialCatalog.loadDefault();
    private static final List<UniversalProcessingRecipe> ALL = definitions();

    private B02AdvancedManufacturingRecipes() {}

    public static List<UniversalProcessingRecipe> all() { return ALL; }

    private static List<UniversalProcessingRecipe> definitions() {
        var result = new ArrayList<UniversalProcessingRecipe>();
        for (var plastic : RuleMaterialProfiles.members("Plastic")) {
            var plate = form(plastic.materialId(), "plate", 1);
            if (plate.isEmpty()) continue;
            for (var silica : RuleMaterialProfiles.members("SiO2")) {
                var dust = form(silica.materialId(), "dust", 1);
                if (dust.isPresent()) press(result, 551,
                    plastic.materialId().value().path() + "/" + silica.materialId().value().path(),
                    List.of(plate.orElseThrow(), dust.orElseThrow()), 30000, 64);
            }
        }
        press(result, 575, "platinum_plate", List.of(part(30000, 1), part(30005, 1)), 30006, 64);
        press(result, 613, "elite_part", List.of(required("MT.Au", "wire_fine"),
            required("MT.Signalum", "wire_fine"), required("MT.RedstoneAlloy", "plate_gem_tiny")), 30104, 16);
        press(result, 616, "ultimate_part", List.of(required("MT.Pt", "wire_fine"),
            required("MT.Signalum", "wire_fine"), required("MT.RedstoneAlloy", "plate_gem_tiny")), 30106, 16);
        press(result, 689, "elite_board", List.of(part(30006, 1), part(30104, 4)), 30204, 64);
        press(result, 691, "ultimate_board", List.of(part(30006, 1), part(30106, 4)), 30206, 64);
        result.add(recipe(730, "advanced_circuit", StarterRecipeMaps.BATH,
            List.of(part(30204, 1)), 30303, List.of(fluid("molten.tin", 72)), 64,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0)));
        result.add(recipe(731, "elite_circuit", StarterRecipeMaps.BATH,
            List.of(part(30204, 1)), 30304, List.of(fluid("molten.solderingalloy", 72)), 64,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0)));
        result.add(recipe(736, "master_circuit", StarterRecipeMaps.BATH,
            List.of(part(30206, 1)), 30305, List.of(fluid("molten.tin", 72)), 64,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0)));
        result.add(recipe(737, "ultimate_circuit", StarterRecipeMaps.BATH,
            List.of(part(30206, 1)), 30306, List.of(fluid("molten.solderingalloy", 72)), 64,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0)));
        fillLaser(result, 398, "argon", 11003);
        fillLaser(result, 399, "krypton", 11004);
        fillLaser(result, 400, "xenon", 11005);
        result.add(recipe(401, "helium_neon_laser", StarterRecipeMaps.CANNER,
            List.of(part(11000, 1)), 11006, List.of(fluid("heliumneon", 1000)), 128,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16)));
        press(result, 767, "diamond_processor", List.of(part(30500, 1), part(30401, 1)), 30501, 16);
        press(result, 768, "ruby_processor", List.of(part(30500, 1), part(30402, 1)), 30502, 16);
        press(result, 769, "emerald_processor", List.of(part(30500, 1), part(30403, 1)), 30503, 16);
        press(result, 770, "sapphire_processor", List.of(part(30500, 1), part(30404, 1)), 30504, 16);
        // Native standard circuit sources verified against exact legacy rows.
        press(result, 574, "gold_plate", List.of(part(30000, 1), part(30003, 1)), 30004, 64);
        press(result, 676, "copper_advanced_board", List.of(part(30002, 1), part(30103, 4)), 30202, 64);
        press(result, 677, "copper_elite_board", List.of(part(30002, 1), part(30104, 4)), 30202, 64);
        press(result, 678, "copper_master_board", List.of(part(30002, 1), part(30105, 4)), 30202, 64);
        press(result, 679, "copper_ultimate_board", List.of(part(30002, 1), part(30106, 4)), 30202, 64);
        press(result, 680, "gold_basic_board", List.of(part(30004, 1), part(30101, 4)), 30201, 64);
        press(result, 681, "gold_good_board", List.of(part(30004, 1), part(30102, 4)), 30202, 64);
        press(result, 682, "gold_advanced_board", List.of(part(30004, 1), part(30103, 4)), 30203, 64);
        press(result, 683, "gold_elite_board", List.of(part(30004, 1), part(30104, 4)), 30204, 64);
        press(result, 684, "gold_master_board", List.of(part(30004, 1), part(30105, 4)), 30204, 64);
        press(result, 685, "gold_ultimate_board", List.of(part(30004, 1), part(30106, 4)), 30204, 64);
        press(result, 686, "platinum_basic_board", List.of(part(30006, 1), part(30101, 4)), 30201, 64);
        press(result, 687, "platinum_good_board", List.of(part(30006, 1), part(30102, 4)), 30202, 64);
        press(result, 688, "platinum_advanced_board", List.of(part(30006, 1), part(30103, 4)), 30203, 64);
        press(result, 690, "platinum_master_board", List.of(part(30006, 1), part(30105, 4)), 30205, 64);
        result.add(recipe(723, "good_board_lead", StarterRecipeMaps.BATH,
            List.of(part(30202, 1)), 30301, List.of(fluid("molten.lead", 72)), 64,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0)));
        result.add(recipe(725, "good_board_soldering_alloy", StarterRecipeMaps.BATH,
            List.of(part(30202, 1)), 30302, List.of(fluid("molten.solderingalloy", 72)), 64,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0)));
        result.add(recipe(726, "advanced_board_lead", StarterRecipeMaps.BATH,
            List.of(part(30203, 1)), 30301, List.of(fluid("molten.lead", 72)), 64,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0)));
        result.add(recipe(727, "advanced_board_tin", StarterRecipeMaps.BATH,
            List.of(part(30203, 1)), 30302, List.of(fluid("molten.tin", 72)), 64,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0)));
        result.add(recipe(728, "advanced_board_soldering_alloy", StarterRecipeMaps.BATH,
            List.of(part(30203, 1)), 30303, List.of(fluid("molten.solderingalloy", 72)), 64,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0)));
        result.add(recipe(729, "elite_board_lead", StarterRecipeMaps.BATH,
            List.of(part(30204, 1)), 30302, List.of(fluid("molten.lead", 72)), 64,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0)));
        result.add(recipe(732, "master_board_lead", StarterRecipeMaps.BATH,
            List.of(part(30205, 1)), 30303, List.of(fluid("molten.lead", 72)), 64,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0)));
        result.add(recipe(733, "master_board_tin", StarterRecipeMaps.BATH,
            List.of(part(30205, 1)), 30304, List.of(fluid("molten.tin", 72)), 64,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0)));
        result.add(recipe(734, "master_board_soldering_alloy", StarterRecipeMaps.BATH,
            List.of(part(30205, 1)), 30305, List.of(fluid("molten.solderingalloy", 72)), 64,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0)));
        result.add(recipe(735, "ultimate_board_lead", StarterRecipeMaps.BATH,
            List.of(part(30206, 1)), 30304, List.of(fluid("molten.lead", 72)), 64,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0)));
        result.sort(java.util.Comparator.comparing(UniversalProcessingRecipe::id));
        return List.copyOf(result);
    }

    private static void fillLaser(List<UniversalProcessingRecipe> result, int line, String gas, int output) {
        result.add(recipe(line, gas + "_laser", StarterRecipeMaps.CANNER,
            List.of(part(11000, 1)), output, List.of(fluid(gas, 1000)), 128,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16)));
    }

    private static void press(List<UniversalProcessingRecipe> result, int line, String suffix,
            List<RecipeIngredient> inputs, int output, long ticks) {
        result.add(recipe(line, suffix, StarterRecipeMaps.PRESS, inputs, output, List.of(), ticks,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16)));
    }

    private static UniversalProcessingRecipe recipe(int line, String suffix, RecipeMapId map,
            List<RecipeIngredient> inputs, int output, List<FluidVolume> fluids, long ticks,
            EnergyRequirement energy) {
        return new UniversalProcessingRecipe(RecipeId.gt6Modern("b02/advanced/source_%04d/".formatted(line) + suffix),
            map, inputs, List.of(item(output, 1)), null, fluids, List.of(), ticks, energy, 0,
            new RecipeFlags(false, true, true));
    }

    private static RecipeIngredient required(String symbol, String form) {
        MaterialId material = MATERIALS.resolveLegacySymbol(symbol).orElseThrow().id();
        return form(material, form, 1).orElseThrow(() -> new IllegalStateException("Missing " + symbol + "/" + form));
    }

    private static Optional<RecipeIngredient> form(MaterialId material, String form, long count) {
        return CatalogRecipeFormResolver.resolve(material, form, count).map(stack -> {
            RecipeItemSelector selector = stack.components().containsKey(NamespacedId.parse("gt6modern:material_id"))
                ? new RecipeItemSelector.CatalogMaterial(material, form)
                : new RecipeItemSelector.Item(stack.itemId(), stack.components());
            return new RecipeIngredient(selector, count);
        });
    }

    private static RecipeIngredient part(int meta, long count) {
        return new RecipeIngredient(new RecipeItemSelector.Item(item(meta, count).itemId(), Map.of()), count);
    }

    private static RecipeItemStack item(int meta, long count) {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_technological_" + meta),
            count, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static FluidVolume fluid(String legacyName, long amount) {
        return new FluidVolume(CompleteFluidCatalog.loadDefault().resolveLegacyName(legacyName).orElseThrow().id(), amount);
    }
}
