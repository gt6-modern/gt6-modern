// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Focused source-domain check that does not initialize the unrelated full Forming catalog. */
class OreDictionarySlimeDomainTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test void sourceVanillaSlimeballPublishesItsCompleteOrdinaryCallbackFamily() {
        var recipes = OreDictionaryProcessingDomain.prepare(REGISTRIES, tag -> {
            if (tag == ItemTags.LOGS) return List.of(Items.OAK_LOG);
            if (tag == ItemTags.PLANKS) return List.of(Items.OAK_PLANKS);
            if (tag == ItemTags.SAPLINGS) return List.of(Items.OAK_SAPLING);
            if (tag == ItemTags.WOODEN_SLABS) return List.of(Items.OAK_SLAB);
            return List.of();
        });
        var expectedInput = NamespacedId.parse("minecraft:slime_ball");
        var lines = recipes.stream()
            .filter(recipe -> !recipe.itemInputs().isEmpty())
            .filter(recipe -> recipe.itemInputs().getFirst().selector()
                instanceof org.gt6modern.core.recipe.RecipeItemSelector.Item item
                && item.itemId().equals(expectedInput))
            .map(recipe -> Integer.parseInt(recipe.id().value().path().split("/")[2]))
            .sorted().toList();
        assertEquals(List.of(113, 114, 116, 117, 119, 124, 124, 124, 124, 125, 126, 127, 128), lines);
        var drying = recipes.stream().filter(recipe -> recipe.id().value().path()
            .startsWith("oredict/slime/128/")).findFirst().orElseThrow();
        assertEquals(50, drying.fluidOutputs().getFirst().amountMb());
    }
}
