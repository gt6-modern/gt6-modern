// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/**
 * Regression for review defect PR208 #2: {@code OreDictionaryProcessingDomain} installs
 * {@code OreDictionarySlimeballRules} with only two water-family mixer routes
 * ({@code minecraft:water} + {@code gt6modern:distilled_water}), so the slimeball mixer
 * loses the mineral-water and spectral-dew routes that pinned
 * {@code Loader_Recipes_OreDict.java:124} iterates via {@code FL.waters(250, 200)}.
 *
 * <p>Expected volumes follow the pinned legacy
 * {@code gregapi/data/FL.java:687-689} derivation, where
 * {@code waters(250, 200) = waters(250, 200, 250)}:
 * {@code minecraft:water} 250, {@code gt6modern:potion_mineralwater} 250,
 * {@code gt6modern:distilled_water} 200, {@code gt6modern:spectral_dew} 250.
 *
 * <p>Asserts the actually published platform recipes from
 * {@link OreDictionaryProcessingDomain#prepare}, not the core callback with a mocked provider.
 */
class OreDictionarySlimeWaterFamilyPlatformTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final NamespacedId SLIMEBALL = NamespacedId.parse("minecraft:slime_ball");

    @Test void vanillaSlimeballPublishesAllFourLegacyWaterMixerRoutesWithExactVolume() {
        var recipes = OreDictionaryProcessingDomain.prepare(REGISTRIES, tag -> {
            if (tag == ItemTags.LOGS) return List.of(Items.OAK_LOG);
            if (tag == ItemTags.PLANKS) return List.of(Items.OAK_PLANKS);
            if (tag == ItemTags.SAPLINGS) return List.of(Items.OAK_SAPLING);
            if (tag == ItemTags.WOODEN_SLABS) return List.of(Items.OAK_SLAB);
            return List.of();
        });
        var waterRoutes = new LinkedHashMap<String, Long>();
        recipes.stream()
            .filter(recipe -> recipe.id().value().path().startsWith("oredict/slime/124/"))
            .filter(recipe -> !recipe.fluidInputs().isEmpty())
            .filter(recipe -> !recipe.itemInputs().isEmpty()
                && recipe.itemInputs().getFirst().selector()
                    instanceof RecipeItemSelector.Item item
                && item.itemId().equals(SLIMEBALL))
            .forEach(recipe -> {
                var fluid = recipe.fluidInputs().getFirst();
                waterRoutes.put(fluid.fluidId().toString(), fluid.amountMb());
            });
        assertEquals(4, waterRoutes.size(),
            "legacy FL.waters(250, 200) publishes four slimeball mixer routes");
        assertEquals(Map.of(
            "minecraft:water", 250L,
            "gt6modern:potion_mineralwater", 250L,
            "gt6modern:distilled_water", 200L,
            "gt6modern:spectral_dew", 250L), waterRoutes);
    }
}
