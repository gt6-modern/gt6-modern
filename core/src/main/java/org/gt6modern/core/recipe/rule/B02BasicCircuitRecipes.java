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

/** Copper plate, basic and good circuits from the pinned MultiItemTechnological source. */
public final class B02BasicCircuitRecipes {
    private static final List<UniversalProcessingRecipe> ALL = definitions();

    private static List<UniversalProcessingRecipe> definitions() {
        var result = new ArrayList<UniversalProcessingRecipe>(List.of(
            press(573, 30000, 30001, 1, 30002),
            press(674, 30002, 30101, 4, 30201),
            solder(720, "molten.lead"),
            solder(721, "molten.tin"),
            solder(722, "molten.solderingalloy"),
            press(675, 30002, 30102, 4, 30202),
            recipe(724, StarterRecipeMaps.BATH, List.of(part(30202, 1)), 30302,
                List.of(new FluidVolume(CompleteFluidCatalog.loadDefault().resolveLegacyName("molten.tin")
                    .orElseThrow().id(), 72)), new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0))));
        // Source line 609: choose the pinned copper/red-alloy/redstone-alloy combination.
        var goodWire = form(MaterialId.gt6Modern("copper"), "wire_fine", 1);
        var redWire = form(MaterialId.gt6Modern("red_alloy"), "wire_fine", 1);
        var goodChip = form(MaterialId.gt6Modern("redstone_alloy"), "plate_gem_tiny", 1);
        if (goodWire.isPresent() && redWire.isPresent() && goodChip.isPresent()) {
            result.add(new UniversalProcessingRecipe(RecipeId.gt6Modern("b02/basic_circuit/source_609/copper"),
                StarterRecipeMaps.PRESS, List.of(goodWire.orElseThrow(), redWire.orElseThrow(), goodChip.orElseThrow()),
                List.of(stack(30102, 1)), null, List.of(), List.of(), 16,
                new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16), 0, new RecipeFlags(false, true, true)));
        }
        var chipMaterials = List.of("silicon", "germanium", "redstone_alloy");
        for (var copper : RuleMaterialProfiles.members("Cu")) {
            for (int i = 0; i < chipMaterials.size(); i++) {
                var chip = MaterialId.gt6Modern(chipMaterials.get(i));
                addPart(result, 598 + i, copper.materialId(), chip, 9, "dust");
                addPart(result, 601 + i, copper.materialId(), chip, 1, "dust_tiny");
            }
        }
        return List.copyOf(result);
    }

    private static void addPart(List<UniversalProcessingRecipe> recipes, int line, MaterialId copper,
            MaterialId chip, int count, String dustForm) {
        var wire = form(copper, "wire_fine", count);
        var dust = form(MaterialId.gt6Modern("redstone"), dustForm, 1);
        var plate = form(chip, "plate_gem_tiny", count);
        // Unmigrated silicon/germanium forms must not turn into ordinary metal plates.
        if (wire.isEmpty() || dust.isEmpty() || plate.isEmpty()) return;
        recipes.add(new UniversalProcessingRecipe(
            RecipeId.gt6Modern("b02/basic_circuit/source_" + line + "/" + copper.value().path()),
            StarterRecipeMaps.PRESS, List.of(wire.orElseThrow(), dust.orElseThrow(), plate.orElseThrow()),
            List.of(stack(30101, count)), null, List.of(), List.of(), 16,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16), 0, new RecipeFlags(false, true, true)));
    }

    private static Optional<RecipeIngredient> form(MaterialId material, String form, int count) {
        return CatalogRecipeFormResolver.resolve(material, form, count).map(stack -> {
            RecipeItemSelector selector = stack.components().containsKey(NamespacedId.parse("gt6modern:material_id"))
                ? new RecipeItemSelector.CatalogMaterial(material, form)
                : new RecipeItemSelector.Item(stack.itemId(), stack.components());
            return new RecipeIngredient(selector, count);
        });
    }

    private B02BasicCircuitRecipes() {}

    public static List<UniversalProcessingRecipe> all() {
        return ALL;
    }

    private static UniversalProcessingRecipe press(int line, int first, int second, int count, int result) {
        return recipe(line, StarterRecipeMaps.PRESS, List.of(part(first, 1), part(second, count)),
            result, List.of(), new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16));
    }

    private static UniversalProcessingRecipe solder(int line, String legacyFluid) {
        var fluid = CompleteFluidCatalog.loadDefault().resolveLegacyName(legacyFluid).orElseThrow().id();
        return recipe(line, StarterRecipeMaps.BATH, List.of(part(30201, 1)), 30301,
            List.of(new FluidVolume(fluid, 72)), new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0));
    }

    private static UniversalProcessingRecipe recipe(int line, RecipeMapId map, List<RecipeIngredient> items,
            int result, List<FluidVolume> fluids, EnergyRequirement power) {
        return new UniversalProcessingRecipe(RecipeId.gt6Modern("b02/basic_circuit/source_" + line),
            map, items, List.of(stack(result, 1)), null, fluids, List.of(), 64, power, 0,
            new RecipeFlags(false, true, true));
    }

    private static RecipeIngredient part(int meta, int count) {
        return new RecipeIngredient(new RecipeItemSelector.Item(item(meta), Map.of()), count);
    }

    private static RecipeItemStack stack(int meta, int count) {
        return new RecipeItemStack(item(meta), count, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static NamespacedId item(int meta) {
        return NamespacedId.parse("gt6modern:standalone_multi_item_technological_" + meta);
    }
}
