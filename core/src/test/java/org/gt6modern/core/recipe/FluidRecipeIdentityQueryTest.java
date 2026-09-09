// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.*;
import org.junit.jupiter.api.Test;

class FluidRecipeIdentityQueryTest {
    @Test void sealedBarrelFindsRecipeIdentityBelowItsNominalInputAmountWithoutWeakeningNormalFind() {
        // Recipe449 -> findRecipeInternal -> isRecipeInputEqual(F,T): T ignores stack amounts.
        var cider=FluidId.parse("gt6modern:cider");
        var vinegar=FluidId.parse("gt6modern:vinegar");
        var recipe=new FluidProcessingRecipe(RecipeId.gt6Modern("f08/cider_identity"),StarterRecipeMaps.FERMENTER,0,
            List.of(new FluidVolume(cider,50)),List.of(new FluidVolume(vinegar,10)),128,
            new EnergyRequirement(StarterEnergyTypes.HEAT,16));
        var index=new FluidRecipeIndex(List.of(recipe));
        assertTrue(index.find(StarterRecipeMaps.FERMENTER,0,List.of(new FluidVolume(cider,2)),StarterEnergyTypes.HEAT,16).isEmpty());
        assertEquals(recipe,index.findIgnoringAmounts(StarterRecipeMaps.FERMENTER,0,List.of(cider),StarterEnergyTypes.HEAT,16).orElseThrow());
        assertTrue(index.findIgnoringAmounts(StarterRecipeMaps.FERMENTER,1,List.of(cider),StarterEnergyTypes.HEAT,16).isEmpty());
        assertTrue(index.findIgnoringAmounts(StarterRecipeMaps.FERMENTER,0,List.of(vinegar),StarterEnergyTypes.HEAT,16).isEmpty());
    }
}
