// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;

/** Finite projection of the five pinned placeable Rope MTE outputs used by Loom recipes. */
public final class LegacyRopeRecipeStacks {
    private static final List<Integer> LEGACY_IDS = List.of(32011, 32012, 32108, 32014, 32112);

    private LegacyRopeRecipeStacks() {
    }

    public static List<Integer> legacyIds() {
        return LEGACY_IDS;
    }

    public static Optional<RecipeItemStack> resolve(int legacyId) {
        if (!LEGACY_IDS.contains(legacyId)) {
            return Optional.empty();
        }
        var matches = MachineCatalog.loadDefault().getByLegacyId(legacyId).stream()
            .filter(entry -> entry.family() == MachineFamily.PLACEABLE)
            .toList();
        if (matches.size() != 1) {
            throw new IllegalStateException(
                "Expected one placeable Rope carrier for legacy MTE " + legacyId
                    + " but found " + matches.size()
            );
        }
        return Optional.of(new RecipeItemStack(
            matches.get(0).id(),
            1,
            Set.of(),
            Map.of(),
            RecipeComponentPatch.EMPTY,
            Optional.empty()
        ));
    }
}

