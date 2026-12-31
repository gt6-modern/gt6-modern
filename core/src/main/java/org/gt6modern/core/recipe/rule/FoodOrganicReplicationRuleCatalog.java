// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/**
 * Legacy MultiItemFood.java replicateOrganic crop/plant subset: each call registers four
 * RM.Replicator.addRecipe2 variants (legacy Source RM.java:674-677) with the two selector
 * tag items (ST.tag(aTag1), ST.tag(aTag2)) as non-consuming catalysts and the four
 * biomass/neutral-matter/charged-matter/UUM fluid combinations.
 */
public final class FoodOrganicReplicationRuleCatalog {
    public static final String LEGACY_SOURCE = "src/main/java/gregtech/items/MultiItemFood.java";
    public static final String LEGACY_SYMBOL = "RM.replicateOrganic";
    public static final String LEGACY_COMMIT = FoodRecipeSource.PINNED_COMMIT;
    private static final RecipeFlags FLAGS = new RecipeFlags(false, true, true);

    private FoodOrganicReplicationRuleCatalog() {}

    public static List<UniversalProcessingRecipe> all() {
        return RECIPES;
    }

    public static Map<RecipeId, FoodRecipeSource> sources() {
        return java.util.Collections.unmodifiableMap(SOURCES);
    }

    /** One legacy replicateOrganic call: source line, circuit tags (aTag1, aTag2) and output. */
    record Row(int line, int tagA, int tagB, RecipeItemStack output) {}

    static final List<Row> ROWS = List.of(
        item(61, 1, 2, "gt6modern:standalone_multi_item_food_12000"),
        item(62, 1, 3, "minecraft:wheat"),
        item(63, 1, 4, "gt6modern:standalone_multi_item_food_12004"),
        item(64, 1, 5, "gt6modern:standalone_multi_item_food_12005"),
        item(65, 1, 6, "gt6modern:standalone_multi_item_food_12006"),
        item(66, 1, 7, "gt6modern:standalone_multi_item_food_12007"),
        // Legacy falls back to the GT6-owned items when Ars Magica / IC2 are absent (clean install).
        item(100, 2, 3, "gt6modern:standalone_multi_item_food_12010"),
        item(101, 2, 4, "gt6modern:standalone_multi_item_food_12011"),
        item(105, 2, 5, "gt6modern:standalone_multi_item_food_12050"),
        item(120, 2, 6, "gt6modern:standalone_multi_item_food_12201"),
        item(275, 3, 4, "gt6modern:standalone_multi_item_food_0"),
        item(281, 4, 5, "gt6modern:standalone_multi_item_food_10"),
        item(286, 4, 6, "gt6modern:standalone_multi_item_food_20"),
        item(292, 4, 7, "gt6modern:standalone_multi_item_food_30"),
        item(300, 4, 8, "gt6modern:standalone_multi_item_food_40"),
        item(301, 4, 13, "gt6modern:standalone_multi_item_food_42"),
        item(308, 4, 9, "gt6modern:standalone_multi_item_food_50"),
        item(313, 3, 5, "gt6modern:standalone_multi_item_food_60"),
        item(317, 3, 6, "gt6modern:standalone_multi_item_food_63"),
        item(321, 3, 7, "gt6modern:standalone_multi_item_food_66"),
        item(325, 3, 8, "gt6modern:standalone_multi_item_food_70"),
        // Same (4, 9) pair and fluids as the chili pepper row above; legacy addRecipe's collision
        // check rejects this later carrot registration, so only chili exists in legacy. The modern
        // catalog keeps both rows and relies on RecipeId order (0308 < 0332): chili matches first
        // and carrot stays unreachable, as locked by FoodOrganicReplicationRuleCatalogTest.
        item(332, 4, 9, "minecraft:carrot"),
        item(337, 4, 11, "minecraft:poisonous_potato"),
        item(342, 4, 10, "minecraft:potato"),
        item(381, 4, 12, "minecraft:pumpkin"),
        item(386, 3, 9, "gt6modern:standalone_multi_item_food_90"),
        item(392, 3, 10, "gt6modern:standalone_multi_item_food_100"),
        item(396, 5, 6, "gt6modern:standalone_multi_item_food_110"),
        item(400, 5, 7, "gt6modern:standalone_multi_item_food_120"),
        item(404, 5, 8, "gt6modern:standalone_multi_item_food_130"),
        item(408, 5, 9, "gt6modern:standalone_multi_item_food_140"),
        item(412, 5, 10, "gt6modern:standalone_multi_item_food_150"),
        item(416, 5, 11, "gt6modern:standalone_multi_item_food_160"),
        item(420, 5, 12, "gt6modern:standalone_multi_item_food_170"),
        item(424, 5, 13, "gt6modern:standalone_multi_item_food_180"),
        item(428, 5, 14, "gt6modern:standalone_multi_item_food_190"),
        item(432, 5, 15, "gt6modern:standalone_multi_item_food_200"),
        item(439, 3, 11, "gt6modern:standalone_multi_item_food_210"),
        item(446, 3, 12, "gt6modern:standalone_multi_item_food_220"),
        item(453, 3, 13, "minecraft:apple"),
        item(460, 3, 14, "gt6modern:standalone_multi_item_food_240"),
        item(464, 3, 15, "minecraft:melon"),
        item(469, 6, 7, "gt6modern:standalone_multi_item_food_250"),
        item(473, 6, 8, "gt6modern:standalone_multi_item_food_260"),
        item(478, 2, 8, "gt6modern:standalone_multi_item_food_270"),
        item(483, 2, 7, "gt6modern:standalone_multi_item_food_280"),
        item(487, 2, 9, "gt6modern:standalone_multi_item_food_290"),
        item(943, 8, 9, "minecraft:brown_mushroom_block"),
        item(944, 8, 10, "minecraft:red_mushroom_block"),
        item(945, 8, 11, "minecraft:nether_wart"),
        form(946, 8, 12, "milk", "plant_gt_wart"),
        form(947, 8, 13, "glowstone", "plant_gt_wart"),
        form(949, 9, 10, "tea", "plant_gt_blossom"),
        form(950, 9, 11, "mint", "plant_gt_blossom"),
        form(951, 9, 12, "indigo", "plant_gt_blossom"),
        item(961, 10, 19, "minecraft:sugar_cane"),
        item(962, 10, 20, "minecraft:cactus"),
        item(963, 10, 21, "minecraft:vine"),
        item(964, 10, 22, "minecraft:lily_pad"),
        item(966, 10, 24, "minecraft:cocoa_beans")
    );

    private static final List<UniversalProcessingRecipe> RECIPES = build();
    private static final Map<RecipeId, FoodRecipeSource> SOURCES = buildSources(RECIPES);

    private static List<UniversalProcessingRecipe> build() {
        var recipes = new ArrayList<UniversalProcessingRecipe>(ROWS.size() * 4);
        for (Row row : ROWS) {
            for (int version = 0; version < 4; version++) {
                var inputs = List.of(selector(row.tagA()), selector(row.tagB()));
                long euPerTick = version < 2 ? 16 : 256;
                List<FluidVolume> fluids = fluidInputs(version);
                RecipeId id = RecipeId.gt6Modern("f04/food/replicator/source_%04d_r%d".formatted(row.line(), version + 1));
                recipes.add(new UniversalProcessingRecipe(id, StarterRecipeMaps.REPLICATOR,
                    inputs, List.of(row.output()), List.of(10000), fluids, List.of(), 256,
                    new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, euPerTick), 0, FLAGS, 0));
            }
        }
        return List.copyOf(recipes);
    }

    /** Legacy RM.java:674-677: four fluid combinations, two at 16 EU/t and two at 256 EU/t. */
    private static List<FluidVolume> fluidInputs(int version) {
        var neutral = new FluidVolume(FluidId.gt6Modern("neutralmatter"), 1);
        var charged = new FluidVolume(FluidId.gt6Modern("chargedmatter"), 1);
        var biomass = new FluidVolume(FluidId.gt6Modern("biomass"), 1000);
        var ic2biomass = new FluidVolume(FluidId.gt6Modern("ic2biomass"), 1000);
        var uum = new FluidVolume(FluidId.gt6Modern("ic2uumatter"), 10);
        return switch (version) {
            case 0 -> List.of(neutral, charged, biomass);
            case 1 -> List.of(neutral, charged, ic2biomass);
            case 2 -> List.of(uum, biomass);
            default -> List.of(uum, ic2biomass);
        };
    }

    private static RecipeIngredient selector(int tag) {
        return new RecipeIngredient(new RecipeItemSelector.Item(VanillaNativeRecipeDefinitions.SELECTOR_TAG_ITEM,
            Map.of(VanillaNativeRecipeDefinitions.SELECTOR_CONFIGURATION, Integer.toString(tag))), 0);
    }

    private static Row item(int line, int tagA, int tagB, String id) {
        return new Row(line, tagA, tagB, new RecipeItemStack(NamespacedId.parse(id), 1, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty()));
    }

    private static Row form(int line, int tagA, int tagB, String material, String formPath) {
        RecipeItemStack stack = CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(material), formPath, 1)
            .orElseThrow(() -> new IllegalStateException("Unavailable replicateOrganic form " + material + "/" + formPath));
        return new Row(line, tagA, tagB, stack);
    }

    private static Map<RecipeId, FoodRecipeSource> buildSources(List<UniversalProcessingRecipe> recipes) {
        var result = new LinkedHashMap<RecipeId, FoodRecipeSource>();
        for (UniversalProcessingRecipe recipe : recipes) {
            String suffix = recipe.id().value().path();
            int start = suffix.indexOf("source_") + "source_".length();
            int line = Integer.parseInt(suffix.substring(start, start + 4));
            result.put(recipe.id(), new FoodRecipeSource(
                "source/MultiItemFood.java#L" + line + "#" + LEGACY_SYMBOL,
                "legacy-reference/" + LEGACY_SOURCE,
                Integer.toString(line), LEGACY_SYMBOL, LEGACY_COMMIT));
        }
        return result;
    }
}
