// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.registry.NamespacedId;

/** F04 source extruder domain; registered by the domain owner. */
public final class ExtruderRuleDefinitions {
    private ExtruderRuleDefinitions() {}

    private static final CompleteContentCatalog CONTENT = CompleteContentCatalog.loadDefault();
    private static final RecipeMapId MAP = RecipeMapId.gt6Modern("extruder");
    // Recipe942-945: source inputs have no old NBT; modern material identity is still mandatory.
    private static final RecipeFlags FLAGS = new RecipeFlags(false, true, true);
    private static final Set<String> FODDER_TAGS = Set.of("EXTRUDER_FODDER", "INGOT_BASED", "GEM_BASED", "DUST_BASED");

    private record Shape(int itemSuffix, String legacyOutputForm, int moduleDuration,
                         int stoneDuration, int stoneInput, int stoneOutput) {}

    // Fifteen source shape positions repeated by each input family, then by ordinary/low-heat moulds.
    private static final List<Shape> SHAPES = List.of(
        new Shape(1, "plate", 64, 32, 1, 1),
        new Shape(25, "plateCurved", 64, 32, 1, 1),
        new Shape(27, "stick", 32, 32, 1, 2),
        new Shape(2, "stickLong", 64, 32, 1, 1),
        new Shape(3, "bolt", 16, 8, 1, 8),
        new Shape(6, "", 64, 32, 1, 1),
        new Shape(14, "", 64, 32, 1, 1),
        new Shape(17, "toolHeadRawShovel", 64, 32, 1, 1),
        new Shape(15, "toolHeadRawSword", 128, 64, 2, 1),
        new Shape(19, "toolHeadRawHoe", 128, 64, 2, 1),
        new Shape(16, "toolHeadRawPickaxe", 192, 96, 3, 1),
        new Shape(18, "toolHeadRawAxe", 192, 96, 3, 1),
        new Shape(23, "gearGt", 256, 128, 4, 1),
        new Shape(26, "gearGtSmall", 64, 32, 1, 1),
        new Shape(20, "toolHeadHammer", 384, 192, 6, 1));

    private enum Output {
        PILL, FORESTRY_WAX_CAPSULE, FORESTRY_REFRACTORY_CAPSULE, FORESTRY_MAGIC_CAPSULE,
        GLASS_PLATE, GLASS_TUBE, BOTTLE, PLASTIC_CAN, IC2_CELL, IC2_FOOD_CAN, FOOD_CAN, REACTOR_ROD
    }

    private record Loop(int sourceLine, List<String> materials, int mould, int inputUnits, Output output) {}

    // All 25 source loop bodies are classified. Foreign outputs remain absent without their source mods.
    private static final List<Loop> LOOPS = List.of(
        new Loop(210, List.of("wax_plant", "wax_paraffin"), 10024, 1, Output.PILL),
        new Loop(211, List.of("wax_plant", "wax_paraffin"), 10224, 1, Output.PILL),
        new Loop(218, List.of("wax_bee"), 10024, 1, Output.PILL),
        new Loop(219, List.of("wax_bee"), 10224, 1, Output.PILL),
        new Loop(221, List.of("wax_bee"), 10005, 3, Output.FORESTRY_WAX_CAPSULE),
        new Loop(222, List.of("wax_bee"), 10205, 3, Output.FORESTRY_WAX_CAPSULE),
        new Loop(231, List.of("wax_refractory"), 10005, 3, Output.FORESTRY_REFRACTORY_CAPSULE),
        new Loop(232, List.of("wax_refractory"), 10205, 3, Output.FORESTRY_REFRACTORY_CAPSULE),
        new Loop(241, List.of("wax_magic", "wax_amnesic"), 10005, 3, Output.FORESTRY_MAGIC_CAPSULE),
        new Loop(242, List.of("wax_magic", "wax_amnesic"), 10205, 3, Output.FORESTRY_MAGIC_CAPSULE),
        new Loop(251, List.of("glass"), 10001, 1, Output.GLASS_PLATE),
        new Loop(252, List.of("glass"), 10201, 1, Output.GLASS_PLATE),
        new Loop(254, List.of("glass"), 10005, 1, Output.GLASS_TUBE),
        new Loop(255, List.of("glass"), 10205, 1, Output.GLASS_TUBE),
        new Loop(256, List.of("glass"), 10024, 1, Output.BOTTLE),
        new Loop(257, List.of("glass"), 10224, 1, Output.BOTTLE),
        new Loop(265, List.of("plastic"), 10005, 3, Output.PLASTIC_CAN),
        new Loop(266, List.of("plastic"), 10205, 3, Output.PLASTIC_CAN),
        new Loop(274, List.of("tin"), 10005, 1, Output.IC2_CELL),
        new Loop(275, List.of("tin"), 10205, 1, Output.IC2_CELL),
        new Loop(276, List.of("tin"), 10024, 1, Output.IC2_FOOD_CAN),
        new Loop(277, List.of("tin"), 10224, 1, Output.IC2_FOOD_CAN),
        new Loop(284, List.of("tin_alloy"), 10005, 1, Output.FOOD_CAN),
        new Loop(285, List.of("tin_alloy"), 10205, 1, Output.FOOD_CAN),
        new Loop(292, List.of("zirconium"), 10005, 1, Output.REACTOR_ROD));

    private static final class Holder {
        private static final List<UniversalProcessingRecipe> ALL = build();
    }

    public static List<UniversalProcessingRecipe> all() {
        return Holder.ALL;
    }

    private static List<UniversalProcessingRecipe> build() {
        List<UniversalProcessingRecipe> result = new ArrayList<>();
        fixedFamily(result, 44, "blackstone", "gt6modern:standalone_multi_item_random_tools_6002", true, true);
        fixedFamily(result, 75, "basalt", "gt6modern:standalone_multi_item_random_tools_6001", true, true);
        fixedFamily(result, 106, "stone", "gt6modern:standalone_multi_item_random_tools_6000", true, false);
        fixedFamily(result, 137, "stone", "minecraft:stone", false, false);
        fixedFamily(result, 168, "stone", "minecraft:cobblestone", false, false);
        materialLoops(result);
        result.sort(java.util.Comparator.comparing(UniversalProcessingRecipe::id));
        return List.copyOf(result);
    }

    private static void materialLoops(List<UniversalProcessingRecipe> recipes) {
        for (Loop loop : LOOPS) {
            var output = loopOutput(loop.output());
            if (output.isEmpty()) continue;
            for (String materialPath : loop.materials()) {
                MaterialId material = MaterialId.gt6Modern(materialPath);
                for (var prefix : CONTENT.activeForms()) {
                    if (prefix.legacyTags().stream().noneMatch(FODDER_TAGS::contains)) continue;
                    long amount = RuleMaterialProfiles.formAmount(prefix.path()).units();
                    long whole = MaterialAmount.UNITS_PER_WHOLE;
                    if (amount < whole / 64 || amount > whole || whole % amount != 0) continue;
                    long count = whole / amount * loop.inputUnits();
                    if (loop.inputUnits() == 3 && count > prefix.stackSize()) continue;
                    var input = CatalogRecipeFormResolver.resolve(material, prefix.path(), count);
                    if (input.isEmpty()) continue; // Source ST.valid(tStack): unavailable prefix/material combination.
                    if (loop.output() == Output.GLASS_PLATE
                            && input.orElseThrow().itemId().equals(output.orElseThrow().itemId())
                            && input.orElseThrow().components().equals(output.orElseThrow().components())) continue;
                    long duration = 64L * loop.inputUnits(), rate = 16;
                    if (loop.output() == Output.REACTOR_ROD) {
                        var profile = RuleMaterialProfiles.require(material);
                        duration = Math.max(64, (long) (((profile.meltingPointKelvin() - 293)
                            * (1 + profile.weight(MaterialAmount.ONE_WHOLE))) / 6144));
                        rate = 96;
                    }
                    recipes.add(recipe(loop.sourceLine(), "/" + materialPath + "/" + prefix.path(),
                        input.orElseThrow(), count, loop.mould(), output.orElseThrow(), duration, rate));
                }
            }
        }
    }

    private static Optional<RecipeItemStack> loopOutput(Output output) {
        return switch (output) {
            // LoaderItemList776,2028-2030,2144: these are external items, not aliases for owned GT containers.
            case FORESTRY_WAX_CAPSULE, FORESTRY_REFRACTORY_CAPSULE, FORESTRY_MAGIC_CAPSULE,
                 IC2_CELL, IC2_FOOD_CAN -> Optional.empty();
            case PILL -> Optional.of(item("gt6modern:standalone_multi_item_food_31000", 1));
            case GLASS_PLATE -> Optional.of(requiredForm("glass", "plate_gem", 1));
            case GLASS_TUBE -> Optional.of(requiredForm("technical/empty", "chemtube", 3));
            case BOTTLE -> Optional.of(item("minecraft:glass_bottle", 1));
            case PLASTIC_CAN -> Optional.of(item("gt6modern:machine/fluid_tank/32715", 1));
            case FOOD_CAN -> Optional.of(item("gt6modern:standalone_multi_item_random_tools_998", 1));
            case REACTOR_ROD -> Optional.of(item("gt6modern:machine/nuclear_reactor/9201", 1));
        };
    }

    private static RecipeItemStack requiredForm(String material, String form, long count) {
        return CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(material), form, count)
            .orElseThrow(() -> new IllegalStateException("Missing source extruder output: " + material + "/" + form));
    }

    private static void fixedFamily(List<UniversalProcessingRecipe> recipes, int firstLine,
                                    String material, String inputId, boolean module, boolean basaltFallback) {
        for (int mouldFamily = 0; mouldFamily < 2; mouldFamily++) {
            for (int offset = 0; offset < SHAPES.size(); offset++) {
                Shape shape = SHAPES.get(offset);
                RecipeItemStack output;
                if (shape.legacyOutputForm().isEmpty()) {
                    // Loader44-104 NeLi -> NePl -> native Basalt fallback, with BRICK3 distinct from STONE0.
                    String id = basaltFallback
                        ? shape.itemSuffix() == 6 ? "gt6modern:basalt_bricks" : "gt6modern:basalt"
                        : shape.itemSuffix() == 6 ? "minecraft:stone_bricks" : "minecraft:stone";
                    output = item(id, 1);
                } else {
                    String path = CONTENT.forms().stream().filter(form -> form.legacyId().equals(shape.legacyOutputForm()))
                        .findFirst().orElseThrow().path();
                    output = CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(material), path,
                        module ? 1 : shape.stoneOutput()).orElseThrow(() -> new IllegalStateException(
                            "Missing source extruder output: " + material + "/" + path));
                }
                int line = firstLine + mouldFamily * 15 + offset;
                recipes.add(recipe(line, "", item(inputId, module ? 1 : shape.stoneInput()),
                    module ? 0 : shape.stoneInput(), 10000 + mouldFamily * 200 + shape.itemSuffix(), output,
                    module ? shape.moduleDuration() : shape.stoneDuration(), 16));
            }
        }
    }

    private static UniversalProcessingRecipe recipe(int sourceLine, String suffix, RecipeItemStack input,
            long consumedCount, int mould, RecipeItemStack output, long duration, long rate) {
        String id = "f04/extruder/source_" + String.format(java.util.Locale.ROOT, "%04d", sourceLine) + suffix;
        return new UniversalProcessingRecipe(RecipeId.gt6Modern(id), MAP,
            List.of(new RecipeIngredient(new RecipeItemSelector.Item(input.itemId(), input.components()), consumedCount),
                new RecipeIngredient(new RecipeItemSelector.Item(NamespacedId.parse(
                    "gt6modern:standalone_multi_item_technological_" + mould), Map.of()), 0)),
            List.of(output), List.of(10000), List.of(), List.of(), duration,
            new EnergyRequirement(StarterEnergyTypes.HEAT, rate), 0, FLAGS);
    }

    private static RecipeItemStack item(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }
}

