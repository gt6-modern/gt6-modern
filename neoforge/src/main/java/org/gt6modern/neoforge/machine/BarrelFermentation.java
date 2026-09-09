// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.machine.BarrelOperatingState;
import org.gt6modern.core.machine.CeramicJugFluid;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.recipe.FluidProcessingRecipeManager;
import org.gt6modern.neoforge.fluid.Gt6Fluids;

/** Server recipe selection for the pure sealed-barrel clock, using actual long stored amounts. */
final class BarrelFermentation {
    private BarrelFermentation() { }
    static Optional<FluidVolume> tick(BarrelOperatingState state, FluidStack contents, long amount) {
        if (!state.sealed()) return Optional.empty();
        var input = CeramicJugFluidPolicy.classify(contents).orElse(null);
        if (input == null) return state.tick(null, null, false, false);
        var recipe = FluidProcessingRecipeManager.instance().index().findIgnoringAmounts(
            RecipeMapId.gt6Modern("fermenter"), 0, java.util.List.of(input.fluidId()),
            EnergyTypeId.gt6Modern("heat"), Long.MAX_VALUE).orElse(null);
        if (recipe == null || recipe.fluidInputs().size() != 1 || recipe.fluidOutputs().size() != 1) {
            return state.tick(null, null, false, false);
        }
        var result = CeramicJugFluidPolicy.classify(new FluidStack(
            Gt6Fluids.source(recipe.fluidOutputs().getFirst().fluidId()).get(), 1)).orElse(null);
        return state.tick(recipe, new FluidVolume(input.fluidId(), amount),
            input.phase() == CeramicJugFluid.Phase.GAS,
            result == null || result.phase() == CeramicJugFluid.Phase.GAS);
    }
}
