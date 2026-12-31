// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;

/** Source Potions L182 onward: ordered ANY member, form, and source template loops. */
public final class FoodPotionRuleCatalog {
    private record Template(int line, String sourceKey, String input, long inputMb,
                            String output, long outputMb, long ticks) {}
    private static final List<Template> TEMPLATES = List.of(
        new Template(183, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-183-c16-addrecipe1-785e317447d54934", "gt6modern:distilled_water", 750, "gt6modern:potion_thick", 750, 48),
        new Template(184, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-184-c16-addrecipe1-5736bf3539ea7a80", "gt6modern:potion_damage", 750, "gt6modern:potion_damage_strong", 750, 48),
        new Template(185, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-185-c16-addrecipe1-a848ff33fdb7aa6c", "gt6modern:potion_health", 750, "gt6modern:potion_health_strong", 750, 48),
        new Template(186, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-186-c16-addrecipe1-677354b9fc37ff24", "gt6modern:potion_jump", 750, "gt6modern:potion_jump_strong", 750, 48),
        new Template(187, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-187-c16-addrecipe1-429deadfebfc71c5", "gt6modern:potion_speed", 750, "gt6modern:potion_speed_strong", 750, 48),
        new Template(188, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-188-c16-addrecipe1-2bab6c85ac427c16", "gt6modern:potion_strength", 750, "gt6modern:potion_strength_strong", 750, 48),
        new Template(189, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-189-c16-addrecipe1-a303480232782a35", "gt6modern:potion_regen", 750, "gt6modern:potion_regen_strong", 750, 48),
        new Template(190, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-190-c16-addrecipe1-ae3ee4fab0974261", "gt6modern:potion_poison", 750, "gt6modern:potion_poison_strong", 750, 48),
        new Template(191, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-191-c16-addrecipe1-8cac9abf1342bce5", "gt6modern:potion_damage_splash", 750, "gt6modern:potion_damage_strong_splash", 750, 48),
        new Template(192, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-192-c16-addrecipe1-16d6813d33de492e", "gt6modern:potion_health_splash", 750, "gt6modern:potion_health_strong_splash", 750, 48),
        new Template(193, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-193-c16-addrecipe1-2a49391a37bf10e3", "gt6modern:potion_jump_splash", 750, "gt6modern:potion_jump_strong_splash", 750, 48),
        new Template(194, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-194-c16-addrecipe1-ecc20bca0ca1e210", "gt6modern:potion_speed_splash", 750, "gt6modern:potion_speed_strong_splash", 750, 48),
        new Template(195, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-195-c16-addrecipe1-6f1a706046046dc9", "gt6modern:potion_strength_splash", 750, "gt6modern:potion_strength_strong_splash", 750, 48),
        new Template(196, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-196-c16-addrecipe1-f24f5bb301d47453", "gt6modern:potion_regen_splash", 750, "gt6modern:potion_regen_strong_splash", 750, 48),
        new Template(197, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-197-c16-addrecipe1-b76bca316a3dba34", "gt6modern:potion_poison_splash", 750, "gt6modern:potion_poison_strong_splash", 750, 48),
        new Template(198, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-198-c16-addrecipe1-961539fd9f5f6078", "gt6modern:potion_damage_lingering", 750, "gt6modern:potion_damage_strong_lingering", 750, 48),
        new Template(199, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-199-c16-addrecipe1-91c6c45d7d1966f4", "gt6modern:potion_health_lingering", 750, "gt6modern:potion_health_strong_lingering", 750, 48),
        new Template(200, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-200-c16-addrecipe1-025bdf3f29b0b935", "gt6modern:potion_jump_lingering", 750, "gt6modern:potion_jump_strong_lingering", 750, 48),
        new Template(201, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-201-c16-addrecipe1-3950488e856ac164", "gt6modern:potion_speed_lingering", 750, "gt6modern:potion_speed_strong_lingering", 750, 48),
        new Template(202, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-202-c16-addrecipe1-19a07103638cd2f5", "gt6modern:potion_strength_lingering", 750, "gt6modern:potion_strength_strong_lingering", 750, 48),
        new Template(203, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-203-c16-addrecipe1-a40ad5562d96ef7a", "gt6modern:potion_regen_lingering", 750, "gt6modern:potion_regen_strong_lingering", 750, 48),
        new Template(204, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-204-c16-addrecipe1-e755db4bc2464004", "gt6modern:potion_poison_lingering", 750, "gt6modern:potion_poison_strong_lingering", 750, 48),
        new Template(205, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-205-c16-addrecipe1-a155435253d665d3", "gt6modern:potion_speed_long", 750, "gt6modern:potion_speed", 750, 48),
        new Template(206, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-206-c16-addrecipe1-241130b7d57cf8cc", "gt6modern:potion_strength_long", 750, "gt6modern:potion_strength", 750, 48),
        new Template(207, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-207-c16-addrecipe1-5eb5638b262b1ede", "gt6modern:potion_regen_long", 750, "gt6modern:potion_regen", 750, 48),
        new Template(208, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-208-c16-addrecipe1-16debdba12d81450", "gt6modern:potion_poison_long", 750, "gt6modern:potion_poison", 750, 48),
        new Template(209, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-209-c16-addrecipe1-c49cca455d1d2e6b", "gt6modern:potion_fireresistance_long", 750, "gt6modern:potion_fireresistance", 750, 48),
        new Template(210, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-210-c16-addrecipe1-901cb6128c2130dd", "gt6modern:potion_nightvision_long", 750, "gt6modern:potion_nightvision", 750, 48),
        new Template(211, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-211-c16-addrecipe1-b276d1fe1fed0f49", "gt6modern:potion_weakness_long", 750, "gt6modern:potion_weakness", 750, 48),
        new Template(212, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-212-c16-addrecipe1-2268cfac3d96bbbb", "gt6modern:potion_slowness_long", 750, "gt6modern:potion_slowness", 750, 48),
        new Template(213, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-213-c16-addrecipe1-b5b9f2db4b891099", "gt6modern:potion_waterbreathing_long", 750, "gt6modern:potion_waterbreathing", 750, 48),
        new Template(214, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-214-c16-addrecipe1-e3bf6048d4dde6ea", "gt6modern:potion_invisibility_long", 750, "gt6modern:potion_invisibility", 750, 48),
        new Template(215, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-215-c16-addrecipe1-9e2bf42eaa5c1387", "gt6modern:potion_speed_long_splash", 750, "gt6modern:potion_speed_splash", 750, 48),
        new Template(216, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-216-c16-addrecipe1-7b11f6277eabfb91", "gt6modern:potion_strength_long_splash", 750, "gt6modern:potion_strength_splash", 750, 48),
        new Template(217, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-217-c16-addrecipe1-8e82bd68b780332e", "gt6modern:potion_regen_long_splash", 750, "gt6modern:potion_regen_splash", 750, 48),
        new Template(218, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-218-c16-addrecipe1-497d2be9f5fda42b", "gt6modern:potion_poison_long_splash", 750, "gt6modern:potion_poison_splash", 750, 48),
        new Template(219, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-219-c16-addrecipe1-fbe8f7d9a0db9990", "gt6modern:potion_fireresistance_long_splash", 750, "gt6modern:potion_fireresistance_splash", 750, 48),
        new Template(220, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-220-c16-addrecipe1-4c5abf1db0d82eac", "gt6modern:potion_nightvision_long_splash", 750, "gt6modern:potion_nightvision_splash", 750, 48),
        new Template(221, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-221-c16-addrecipe1-16677caed8cf2f23", "gt6modern:potion_weakness_long_splash", 750, "gt6modern:potion_weakness_splash", 750, 48),
        new Template(222, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-222-c16-addrecipe1-b8c1546ba405a6d4", "gt6modern:potion_slowness_long_splash", 750, "gt6modern:potion_slowness_splash", 750, 48),
        new Template(223, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-223-c16-addrecipe1-7996c6bf162d9f0c", "gt6modern:potion_waterbreathing_long_splash", 750, "gt6modern:potion_waterbreathing_splash", 750, 48),
        new Template(224, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-224-c16-addrecipe1-f9defd98958bf0d3", "gt6modern:potion_invisibility_long_splash", 750, "gt6modern:potion_invisibility_splash", 750, 48),
        new Template(225, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-225-c16-addrecipe1-8c8ecfe766da4179", "gt6modern:potion_speed_long_lingering", 750, "gt6modern:potion_speed_lingering", 750, 48),
        new Template(226, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-226-c16-addrecipe1-843258276afba8af", "gt6modern:potion_strength_long_lingering", 750, "gt6modern:potion_strength_lingering", 750, 48),
        new Template(227, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-227-c16-addrecipe1-e685800c45c850e7", "gt6modern:potion_regen_long_lingering", 750, "gt6modern:potion_regen_lingering", 750, 48),
        new Template(228, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-228-c16-addrecipe1-0f599b18662d6c10", "gt6modern:potion_poison_long_lingering", 750, "gt6modern:potion_poison_lingering", 750, 48),
        new Template(229, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-229-c16-addrecipe1-79a0c68222a2c1b8", "gt6modern:potion_fireresistance_long_lingering", 750, "gt6modern:potion_fireresistance_lingering", 750, 48),
        new Template(230, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-230-c16-addrecipe1-3cbc0766ee4d0b27", "gt6modern:potion_nightvision_long_lingering", 750, "gt6modern:potion_nightvision_lingering", 750, 48),
        new Template(231, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-231-c16-addrecipe1-74667593749a7c6a", "gt6modern:potion_weakness_long_lingering", 750, "gt6modern:potion_weakness_lingering", 750, 48),
        new Template(232, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-232-c16-addrecipe1-e7ce9590fa53a6b4", "gt6modern:potion_slowness_long_lingering", 750, "gt6modern:potion_slowness_lingering", 750, 48),
        new Template(233, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-233-c16-addrecipe1-639e31040566f1e1", "gt6modern:potion_waterbreathing_long_lingering", 750, "gt6modern:potion_waterbreathing_lingering", 750, 48),
        new Template(234, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_potions.java-234-c16-addrecipe1-4460f5af59f911d9", "gt6modern:potion_invisibility_long_lingering", 750, "gt6modern:potion_invisibility_lingering", 750, 48)
    );
    /** Members already provided by the reviewed glowstone-empower batch (D221). */
    private static final java.util.Set<String> REVIEWED_GLOWSTONE_MATERIALS =
        java.util.Set.of("gt6modern:glowstone", "gt6modern:gloomstone");
    private static final Map<RecipeId, FoodRecipeSource> SOURCES = new java.util.LinkedHashMap<>();
    private static final List<UniversalProcessingRecipe> RECIPES = build();

    private FoodPotionRuleCatalog() {}

    public static List<UniversalProcessingRecipe> all() { return RECIPES; }
    public static Map<RecipeId, FoodRecipeSource> sources() {
        return java.util.Collections.unmodifiableMap(SOURCES);
    }

    private static List<UniversalProcessingRecipe> build() {
        var recipes = new ArrayList<UniversalProcessingRecipe>();
        String[] forms = {"dust", "dust_small", "dust_tiny"};
        long[] counts = {1, 4, 9};
        for (var member : RuleMaterialProfiles.members("Glowstone")) {
            // D221: the reviewed glowstone-empower batch owns glowstone/gloomstone rows.
            if (REVIEWED_GLOWSTONE_MATERIALS.contains(member.materialId().toString())) continue;
            for (int form = 0; form < forms.length; form++) {
                var input = FoodMaterialItems.resolve(member.materialId(), forms[form], counts[form]);
                if (input.isEmpty()) continue; // Source tStack != null availability check.
                for (var template : TEMPLATES) {
                    RecipeId id = RecipeId.gt6Modern("distillery/f05_glowstone_"
                        + member.materialId().toString().replace(':', '_') + "_" + forms[form] + "_l" + template.line());
                    recipes.add(new UniversalProcessingRecipe(id, StarterRecipeMaps.DISTILLERY,
                        List.of(new RecipeIngredient(FoodMaterialItems.selector(input.orElseThrow()), counts[form])),
                        List.of(), List.of(),
                        List.of(new FluidVolume(FluidId.parse(template.input()), template.inputMb())),
                        List.of(new FluidVolume(FluidId.parse(template.output()), template.outputMb())),
                        template.ticks(), new EnergyRequirement(StarterEnergyTypes.HEAT, 16), 0,
                        new RecipeFlags(false, true, true)));
                    SOURCES.put(id, new FoodRecipeSource(template.sourceKey(),
                        "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Potions.java",
                        Integer.toString(template.line()), "RM.Distillery.addRecipe1", FoodRecipeSource.PINNED_COMMIT));
                }
            }
        }
        return List.copyOf(recipes);
    }
}
