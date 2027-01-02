// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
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

/** Pinned Loader_MultiTileEntities L1096/L1100: fill the two portable energy cells. */
public final class B03PortablePowerCellRecipes {
    // Legacy 200 U of gas converts to 200,000 mB; each source uses 16 EU/t × 256 ticks.
    private static final long GAS_AMOUNT_MB = 200_000L;
    private static final long DURATION_TICKS = 256L;
    private static final long ENERGY_PER_TICK = 16L;

    private static final List<UniversalProcessingRecipe> ALL = List.of(
        fill("source_1096/hydrogen", "hydrogen", "battery_box", 14700, 14701),
        fill("source_1100/helium_3", "helium_3", "multiblock_processor", 14600, 14601));

    private B03PortablePowerCellRecipes() {}

    public static List<UniversalProcessingRecipe> all() {
        return ALL;
    }

    private static UniversalProcessingRecipe fill(String source, String gas, String family,
            int emptyId, int activeId) {
        NamespacedId empty = NamespacedId.parse("gt6modern:machine/" + family + "/" + emptyId);
        NamespacedId active = NamespacedId.parse("gt6modern:machine/" + family + "/" + activeId);
        var input = new RecipeIngredient(new RecipeItemSelector.Item(empty, Map.of()), 1);
        var output = new RecipeItemStack(active, 1, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
        return new UniversalProcessingRecipe(
            RecipeId.gt6Modern("b03/portable_power_cell/" + source), StarterRecipeMaps.CANNER,
            List.of(input), List.of(output), null,
            List.of(new FluidVolume(FluidId.gt6Modern(gas), GAS_AMOUNT_MB)), List.of(),
            DURATION_TICKS, new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, ENERGY_PER_TICK),
            0, RecipeFlags.LEGACY_DEFAULTS);
    }
}
