// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.registry.NamespacedId;

/** Finite projection of the three sixteen-color legacy decorative MTE panel families. */
public final class LegacyMachineColorRecipeStacks {
    private static final NamespacedId BLOCK_STATE = NamespacedId.parse("minecraft:block_state");
    private static final Set<Integer> BASE_IDS = Set.of(32452, 32468, 32484);

    private LegacyMachineColorRecipeStacks() {
    }

    public static Optional<RecipeItemStack> resolvePanel(int baseLegacyId, int color) {
        if (!BASE_IDS.contains(baseLegacyId) || color < 0 || color > 15) {
            return Optional.empty();
        }
        var matches = MachineCatalog.loadDefault().getByLegacyId(baseLegacyId).stream()
            .filter(entry -> entry.family() == MachineFamily.PLACEABLE)
            .toList();
        if (matches.size() != 1) {
            throw new IllegalStateException(
                "Expected one placeable colored panel carrier for legacy MTE " + baseLegacyId
                    + " but found " + matches.size()
            );
        }
        Map<NamespacedId, String> components = Map.of(
            BLOCK_STATE, "{\"color\":\"" + color + "\"}"
        );
        return Optional.of(new RecipeItemStack(
            matches.getFirst().id(),
            1,
            Set.of(),
            components,
            new RecipeComponentPatch(components, Set.of()),
            Optional.empty()
        ));
    }
}

