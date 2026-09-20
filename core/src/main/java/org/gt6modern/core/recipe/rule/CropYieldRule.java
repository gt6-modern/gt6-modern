// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.StarterRecipeMaps;

/** The four crop helper branches at pinned RM.java L770-777. */
public final class CropYieldRule {
    private CropYieldRule() {}

    /** Raw signed volume deliberately precedes source FL.zero normalization. */
    public record MachineYield(RecipeMapId recipeMap, long rawFluidAmountMb,
                               int solidChanceBasisPoints) {}

    public static List<MachineYield> evaluate(boolean hasFluid, long amountMb,
            boolean hasRemains, int chanceBasisPoints) {
        var yields = new ArrayList<MachineYield>(4);
        if (hasFluid) {
            yields.add(new MachineYield(StarterRecipeMaps.SQUEEZER, amountMb,
                chanceBasisPoints - 1000));
            long juiceAmount = amountMb - (amountMb < 100
                ? amountMb / 3 : 1 + amountMb / 250) * 25;
            yields.add(new MachineYield(StarterRecipeMaps.JUICER, juiceAmount,
                chanceBasisPoints));
        }
        if (hasRemains) {
            yields.add(new MachineYield(StarterRecipeMaps.SHREDDER, 0, chanceBasisPoints));
            yields.add(new MachineYield(StarterRecipeMaps.MORTAR, 0, chanceBasisPoints / 2));
        }
        return List.copyOf(yields);
    }
}
