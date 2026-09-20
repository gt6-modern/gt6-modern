// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Platform projection of the GT-owned early wood outputs and Cutter helper. */
class OreDictionaryEarlyWoodPlatformTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test void saplingAndLogSourcesPublishEveryGtOwnedEarlyWoodRoute() {
        var recipes = OreDictionaryProcessingDomain.prepare(REGISTRIES, tag -> {
            if (tag == ItemTags.SAPLINGS) return List.of(Items.OAK_SAPLING);
            if (tag == ItemTags.LOGS) return List.of(Items.OAK_LOG, Items.CHERRY_LOG);
            if (tag == ItemTags.WOODEN_SLABS) return List.of(Items.OAK_SLAB);
            if (tag == ItemTags.PLANKS) return List.of(Items.OAK_PLANKS);
            return List.of();
        });
        Map<Integer, Long> counts = recipes.stream()
            .filter(recipe -> recipe.id().value().path().startsWith("oredict/wood/")
                || recipe.id().value().path().startsWith("oredict/sawing/"))
            .collect(Collectors.groupingBy(OreDictionaryEarlyWoodPlatformTest::sourceLine,
                Collectors.counting()));
        assertEquals(Map.of(171, 5L, 189, 44L, 190, 11L, 191, 11L,
            201, 4L, 204, 1L, 205, 1L), Map.ofEntries(
                Map.entry(171, counts.getOrDefault(171, 0L)),
                Map.entry(189, counts.getOrDefault(189, 0L)),
                Map.entry(190, counts.getOrDefault(190, 0L)),
                Map.entry(191, counts.getOrDefault(191, 0L)),
                Map.entry(201, counts.getOrDefault(201, 0L)),
                Map.entry(204, counts.getOrDefault(204, 0L)),
                Map.entry(205, counts.getOrDefault(205, 0L))));
        assertEquals(List.of(189, 189, 189, 189, 190, 191), recipes.stream()
            .filter(recipe -> inputItem(recipe).equals("minecraft:oak_log"))
            .map(OreDictionaryEarlyWoodPlatformTest::sourceLine).sorted().toList());
        assertEquals(List.of(189, 189, 189, 189, 190, 191, 201, 201, 201, 201,
            204, 205), recipes.stream()
            .filter(recipe -> inputItem(recipe).equals("minecraft:cherry_log"))
            .map(OreDictionaryEarlyWoodPlatformTest::sourceLine).sorted().toList());

        var frozen = recipe(recipes, 189);
        assertEquals(NamespacedId.parse("gt6modern:log_frozen"),
            frozen.itemOutputs().getFirst().itemId());
        assertEquals(1000, frozen.fluidInputs().getFirst().amountMb());
        var drying = recipe(recipes, 190);
        assertEquals(NamespacedId.parse("gt6modern:log_dry"),
            drying.itemOutputs().getFirst().itemId());
        assertEquals(64, drying.fluidOutputs().getFirst().amountMb());
        assertEquals(NamespacedId.parse("gt6modern:log_rotten"),
            recipe(recipes, 191).itemOutputs().getFirst().itemId());

        var pressure = recipe(recipes, 201);
        assertEquals(NamespacedId.parse("gt6modern:beam_2"),
            pressure.itemOutputs().getFirst().itemId());
        assertEquals(2, pressure.itemOutputs().size());
        assertEquals(200, pressure.fluidInputs().getFirst().amountMb());

        assertEquals(Map.of(
            "minecraft:water", "4@64",
            "gt6modern:spectral_dew", "4@64",
            "gt6modern:potion_mineralwater", "4@64",
            "gt6modern:distilled_water", "3@48",
            "gt6modern:lubricant", "1@16"
        ), fluidScales(recipes, 171));
        assertEquals(Map.of(
            "minecraft:water", "1000@16",
            "gt6modern:potion_mineralwater", "1000@16",
            "gt6modern:distilled_water", "1000@16",
            "gt6modern:spectral_dew", "1000@16"
        ), fluidScales(recipes, 189));
        assertEquals(Map.of(
            "minecraft:water", "200@64",
            "gt6modern:potion_mineralwater", "200@64",
            "gt6modern:distilled_water", "200@64",
            "gt6modern:spectral_dew", "200@64"
        ), fluidScales(recipes, 201));
    }

    private static Map<String, String> fluidScales(
            List<org.gt6modern.core.recipe.UniversalProcessingRecipe> recipes, int line) {
        var result = new LinkedHashMap<String, String>();
        recipes.stream().filter(recipe -> sourceLine(recipe) == line).forEach(recipe -> {
            var fluid = recipe.fluidInputs().getFirst();
            result.put(fluid.fluidId().toString(),
                fluid.amountMb() + "@" + recipe.durationTicks());
        });
        return result;
    }

    private static org.gt6modern.core.recipe.UniversalProcessingRecipe recipe(
            List<org.gt6modern.core.recipe.UniversalProcessingRecipe> recipes, int line) {
        return recipes.stream().filter(recipe -> sourceLine(recipe) == line)
            .findFirst().orElseThrow();
    }

    private static int sourceLine(org.gt6modern.core.recipe.UniversalProcessingRecipe recipe) {
        return Integer.parseInt(recipe.id().value().path().split("/")[2]);
    }

    private static String inputItem(
            org.gt6modern.core.recipe.UniversalProcessingRecipe recipe) {
        if (recipe.itemInputs().isEmpty()
                || !(recipe.itemInputs().getFirst().selector()
                    instanceof org.gt6modern.core.recipe.RecipeItemSelector.Item item)) {
            return "";
        }
        return item.itemId().toString();
    }
}
