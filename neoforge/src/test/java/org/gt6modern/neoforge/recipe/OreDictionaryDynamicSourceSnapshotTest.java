// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalRecipeIndex;
import org.junit.jupiter.api.Test;

class OreDictionaryDynamicSourceSnapshotTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test void aRemovedTagMemberDoesNotReappearFromThePreviousSnapshot() {
        var adapter = new ItemStackRecipeAdapter();
        var cherry = adapter.toRecipeInput(new ItemStack(Items.CHERRY_LOG), REGISTRIES)
            .orElseThrow();
        var present = new UniversalRecipeIndex(OreDictionaryProcessingDomain.prepare(
            REGISTRIES, tag -> tag == ItemTags.LOGS ? List.of(Items.CHERRY_LOG) : List.of()));
        assertTrue(present.findManual(RecipeMapId.gt6Modern("coke_oven"),
            List.of(cherry), List.of(), 16).isPresent());

        var removed = new UniversalRecipeIndex(OreDictionaryProcessingDomain.prepare(
            REGISTRIES, ignored -> List.of()));
        assertFalse(removed.findManual(RecipeMapId.gt6Modern("coke_oven"),
            List.of(cherry), List.of(), 16).isPresent());
    }
}
