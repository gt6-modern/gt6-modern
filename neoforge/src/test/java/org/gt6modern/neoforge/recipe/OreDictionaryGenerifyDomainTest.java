// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalRecipeIndex;
import org.junit.jupiter.api.Test;

class OreDictionaryGenerifyDomainTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test void sourceWoodRegistrationsPublishCanonicalPaletteTargets() {
        var adapter = new ItemStackRecipeAdapter();
        var index = new UniversalRecipeIndex(OreDictionaryProcessingDomain.prepare(REGISTRIES,
            tag -> {
                if (tag == ItemTags.WOODEN_SLABS) return List.of(Items.OAK_SLAB);
                if (tag == ItemTags.PLANKS) return List.of(Items.OAK_PLANKS);
                return List.of();
            }));
        assertGenerify(index, adapter, Items.OAK_SLAB, "gt6modern:planks_slab");
        assertGenerify(index, adapter, Items.OAK_PLANKS, "gt6modern:planks");
    }

    private static void assertGenerify(UniversalRecipeIndex index,
            ItemStackRecipeAdapter adapter, Item source, String targetId) {
        var input = adapter.toRecipeInput(new ItemStack(source), REGISTRIES).orElseThrow();
        var recipe = index.findManual(RecipeMapId.gt6Modern("generifier"),
            List.of(input), List.of(), 16).orElseThrow().recipe();
        var target = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(targetId)));
        target.set(DataComponents.BLOCK_STATE,
            new BlockItemStateProperties(Map.of("variant", "9")));
        assertEquals(adapter.toRecipeInput(target, REGISTRIES).orElseThrow(),
            recipe.itemOutputs().getFirst());
    }
}
