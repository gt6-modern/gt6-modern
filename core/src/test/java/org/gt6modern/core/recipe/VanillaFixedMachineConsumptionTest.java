// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.recipe.rule.VanillaFixedMachineRuleDefinitions;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class VanillaFixedMachineConsumptionTest {
    @Test
    void minecartBoxUnboxRowsPreserveExactStacksAndMachineCosts() {
        var rules = VanillaFixedMachineRuleDefinitions.all().stream()
            .filter(r -> r.id().toString().matches(".*source_04(?:18|19|20|21)/.*")).toList();
        assertEquals(8, rules.size());
        for (int line = 418; line <= 421; line++) {
            String marker = "source_%04d".formatted(line);
            var atLine = rules.stream().filter(r -> r.id().toString().contains(marker)).toList();
            assertEquals(2, atLine.size());
            assertTrue(atLine.stream().allMatch(r -> r.durationTicks() == 16
                && r.energy().equals(new EnergyRequirement(org.gt6modern.core.energy.StarterEnergyTypes.ELECTRICITY, 16))));
        }
        var chestBox = rules.stream().filter(r -> r.id().toString().contains("source_0418/boxinator")).findFirst().orElseThrow();
        assertEquals(NamespacedId.parse("minecraft:chest"), ((RecipeItemSelector.Item) chestBox.itemInputs().get(0).selector()).itemId());
        assertEquals(NamespacedId.parse("minecraft:minecart"), ((RecipeItemSelector.Item) chestBox.itemInputs().get(1).selector()).itemId());
        assertEquals(NamespacedId.parse("minecraft:chest_minecart"), chestBox.itemOutputs().getFirst().itemId());
    }

    @Test
    void sawingExpandsOnlyTheFivePinnedFluidRoutes() {
        var rules = VanillaFixedMachineRuleDefinitions.all().stream()
            .filter(r -> r.id().toString().contains("source_0590/cutter/")).toList();
        assertEquals(5, rules.size());
        assertEquals(java.util.Set.of(32L, 96L, 128L),
            rules.stream().map(UniversalProcessingRecipe::durationTicks).collect(Collectors.toSet()));
        assertEquals(java.util.Set.of(50L, 150L, 200L),
            rules.stream().map(r -> r.fluidInputs().getFirst().amountMb()).collect(Collectors.toSet()));
        assertTrue(rules.stream().allMatch(r -> r.recipeMapId().equals(StarterRecipeMaps.CUTTER)
            && r.energy().energyType().equals(org.gt6modern.core.energy.StarterEnergyTypes.KINETIC_ROTATION)
            && r.energy().unitsPerTick() == 16));
    }

    @Test
    void expandsEveryReachableFixedHelperIntoExecutableMachineRecipes() {
        var rules = VanillaFixedMachineRuleDefinitions.all();
        var sourceLine = Pattern.compile("source_(\\d{4})");
        assertEquals(VanillaFixedMachineRuleDefinitions.REACHABLE_SOURCE_LINES,
            rules.stream().map(r -> {
                var match = sourceLine.matcher(r.id().toString());
                assertTrue(match.find());
                return Integer.parseInt(match.group(1));
            }).collect(Collectors.toSet()));
        assertTrue(rules.stream().allMatch(r -> r.durationTicks() > 0));
        assertTrue(rules.stream().allMatch(r -> r.energy().unitsPerTick() >= 0));
        assertTrue(rules.stream().anyMatch(r -> r.recipeMapId().equals(StarterRecipeMaps.BOXINATOR)));
        assertTrue(rules.stream().anyMatch(r -> r.recipeMapId().equals(StarterRecipeMaps.UNBOXINATOR)));
        assertTrue(rules.stream().anyMatch(r -> r.recipeMapId().equals(RecipeMapId.gt6Modern("hammer"))));
        assertTrue(rules.stream().anyMatch(r -> r.recipeMapId().equals(StarterRecipeMaps.CRUSHER)));
        assertTrue(rules.stream().anyMatch(r -> r.recipeMapId().equals(StarterRecipeMaps.CUTTER)));
        assertTrue(rules.stream().filter(r -> r.id().value().path().contains("source_0531/")).count() == 2);
        assertTrue(rules.stream().filter(r -> r.id().value().path().contains("source_0418/")).count() == 2);
        assertEquals(rules.size(), rules.stream().map(UniversalProcessingRecipe::id).distinct().count(),
            "expanded fixed-machine recipes must have unique stable IDs");
        assertEquals(80, rules.stream().filter(r -> r.id().value().path().contains("source_0587/cutter/")).count());
        assertEquals(80, rules.stream().filter(r -> r.id().value().path().contains("source_0588/cutter/")).count());
        assertTrue(rules.stream().allMatch(r -> r.id().value().path().matches("[a-z0-9/._-]+")));
        assertTrue(rules.stream().filter(r -> r.id().value().path().contains("source_0957/"))
            .noneMatch(r -> r.id().value().path().contains("@")));
        var coloredWool = rules.stream()
            .filter(r -> r.id().value().path().contains("source_0719/shredder/")).toList();
        assertEquals(16, coloredWool.size());
        assertTrue(coloredWool.stream().anyMatch(r -> r.id().value().path().endsWith("minecraft_white_wool")));
        var ironHorseArmor = rules.stream()
            .filter(r -> r.id().value().path().contains("source_0751/")).toList();
        var saddles = rules.stream()
            .filter(r -> r.id().value().path().contains("source_0755/")).toList();
        assertFalse(ironHorseArmor.isEmpty());
        assertFalse(saddles.isEmpty());
        assertTrue(ironHorseArmor.stream().allMatch(r -> r.itemInputs().size() == 2));
        assertTrue(saddles.stream().allMatch(r -> r.itemInputs().size() == 3));
    }

    @Test
    void preservesCatalystSlotsAndBindsEveryPoweredRecipeToAConsumerEnergyFamily() {
        var rules = VanillaFixedMachineRuleDefinitions.all();
        var latheShape = rules.stream()
            .filter(r -> r.id().value().path().contains("source_0525/lathe"))
            .findFirst().orElseThrow().itemInputs().getFirst();
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_random_tools_6000"),
            ((RecipeItemSelector.Item) latheShape.selector()).itemId());
        assertEquals(0, latheShape.itemCount());

        var catalog = MachineCatalog.loadDefault();
        assertTrue(rules.stream().filter(r -> r.energy().unitsPerTick() != 0)
            .allMatch(r -> {
                var accepted = RecipeEnergyBinding.acceptedLegacyUnitCodes(catalog, r.recipeMapId());
                return accepted.isEmpty() || RecipeEnergyBinding.legacyUnitCode(r.energy().energyType())
                    .map(accepted::contains).orElse(false);
            }),
            "every powered fixed vanilla recipe must use an energy family accepted by its map");
        assertEquals(org.gt6modern.core.energy.StarterEnergyTypes.HEAT,
            recipeAt(rules, 529, "extruder").energy().energyType());
        assertEquals(org.gt6modern.core.energy.StarterEnergyTypes.KINETIC_ROTATION,
            recipeAt(rules, 902, "centrifuge").energy().energyType());
        assertEquals(org.gt6modern.core.energy.EnergyTypeId.gt6Modern("cryo"),
            recipeAt(rules, 662, "freezer").energy().energyType());

        var blazeFraction = recipeAt(rules, 907, "mixer").itemInputs().getFirst();
        assertEquals(1, blazeFraction.itemCount());
        assertEquals(NamespacedId.parse("minecraft:blaze_powder"),
            ((RecipeItemSelector.Item) blazeFraction.selector()).itemId());
        for (int sourceLine : java.util.List.of(889, 893, 894, 895, 896)) {
            assertTrue(recipeAt(rules, sourceLine, "mixer").itemInputs().stream().anyMatch(input ->
                input.itemCount() == 1
                    && ((RecipeItemSelector.Item) input.selector()).itemId()
                        .equals(NamespacedId.parse("minecraft:blaze_powder"))));
        }
        var blazeDust = recipeAt(rules, 908, "mixer").itemInputs().getFirst();
        assertEquals(9, blazeDust.itemCount());
        assertEquals(NamespacedId.parse("minecraft:blaze_powder"),
            ((RecipeItemSelector.Item) blazeDust.selector()).itemId());
        var blazeRodMortar = rules.stream().filter(r -> r.id().value().path().contains("source_0705/mortar/")
            && ((RecipeItemSelector.Item) r.itemInputs().getFirst().selector()).itemId()
                .equals(NamespacedId.parse("minecraft:blaze_rod"))).findFirst().orElseThrow();
        assertEquals(NamespacedId.parse("minecraft:blaze_powder"), blazeRodMortar.itemOutputs().getFirst().itemId());
        assertEquals(3, blazeRodMortar.itemOutputs().getFirst().itemCount());
        assertEquals(NamespacedId.parse("minecraft:sugar"),
            ((RecipeItemSelector.Item) recipeAt(rules, 891, "mixer").itemInputs().getFirst().selector()).itemId());
        assertEquals(NamespacedId.parse("minecraft:bone_meal"),
            recipeAt(rules, 902, "centrifuge").itemOutputs().getFirst().itemId());
        assertEquals(new org.gt6modern.core.fluid.FluidVolume(
                org.gt6modern.core.fluid.FluidId.gt6Modern("slime"), 250),
            recipeAt(rules, 902, "centrifuge").fluidOutputs().getFirst());
        assertEquals(new org.gt6modern.core.fluid.FluidVolume(
                org.gt6modern.core.fluid.FluidId.gt6Modern("slime"), 125),
            recipeAt(rules, 903, "centrifuge").fluidOutputs().getFirst());
        var obsidianMixing = rules.stream()
            .filter(r -> r.id().value().path().contains("source_0882/mixer/")).toList();
        assertEquals(4, obsidianMixing.size());
        assertTrue(obsidianMixing.stream().allMatch(r -> r.fluidInputs().stream().anyMatch(fluid ->
            fluid.equals(new org.gt6modern.core.fluid.FluidVolume(
                org.gt6modern.core.fluid.FluidId.parse("minecraft:lava"), 1000)))));
    }

    @Test
    void juicerAndSqueezerKeepFluidOutputsUnconditionalAndItemChancesSeparate() {
        var rules = VanillaFixedMachineRuleDefinitions.all().stream().filter(r -> {
            String path = r.id().value().path();
            return path.matches(".*source_(08(?:0[2-9]|[1-3][0-9])|08(?:4[1-9]|[5-6][0-9]|7[0-4]))/.*");
        }).toList();
        assertEquals(72, rules.size());
        assertEquals(38, rules.stream().filter(r -> r.recipeMapId().equals(RecipeMapId.gt6Modern("squeezer"))).count());
        assertEquals(34, rules.stream().filter(r -> r.recipeMapId().equals(RecipeMapId.gt6Modern("juicer"))).count());
        assertTrue(rules.stream().allMatch(r -> r.fluidInputs().isEmpty() && r.fluidOutputs().size() == 1));
        assertTrue(rules.stream().allMatch(r -> r.energy().energyType()
            .equals(org.gt6modern.core.energy.StarterEnergyTypes.KINETIC_ROTATION)));

        var melon = recipeAt(rules, 802, "squeezer");
        assertEquals(2250, melon.fluidOutputs().getFirst().amountMb());
        assertEquals(java.util.List.of(6000), melon.outputChances());
        var squidInk = recipeAt(rules, 839, "squeezer");
        assertTrue(squidInk.itemOutputs().isEmpty());
        assertTrue(squidInk.outputChances().isEmpty());
        assertEquals(288, squidInk.fluidOutputs().getFirst().amountMb());
    }

    @Test
    void biomassExpandsReviewedSourceCarriersAcrossTheExactPinnedFluidRoutes() {
        var rules = VanillaFixedMachineRuleDefinitions.all().stream().filter(r -> {
            var matcher = Pattern.compile("source_(\\d{4})").matcher(r.id().value().path());
            if (!matcher.find()) return false;
            int line = Integer.parseInt(matcher.group(1));
            return line >= 936 && line <= 960 && line != 956;
        }).toList();
        assertEquals(2368, rules.size());
        assertEquals(576, rules.stream().filter(r -> r.id().value().path().contains("source_0940/")).count());
        assertEquals(384, rules.stream().filter(r -> r.id().value().path().contains("source_0942/")).count());
        assertTrue(rules.stream().allMatch(r -> r.recipeMapId().equals(RecipeMapId.gt6Modern("fermenter"))
            && r.itemInputs().size() == 1 && r.itemInputs().getFirst().itemCount() == 1
            && r.itemOutputs().isEmpty() && r.outputChances().isEmpty()
            && r.fluidInputs().size() == 1 && r.fluidOutputs().size() == 1
            && r.energy().equals(new EnergyRequirement(
                org.gt6modern.core.energy.StarterEnergyTypes.HEAT, 16))));
        var representative = rules.stream().filter(r -> r.id().value().path()
            .contains("source_0936/fermenter/brown_mushroom_block/minecraft_brown_mushroom_block/rotten_drink"))
            .findFirst().orElseThrow();
        assertEquals(135, representative.fluidInputs().getFirst().amountMb());
        assertEquals(405, representative.fluidOutputs().getFirst().amountMb());
        assertEquals(16, representative.durationTicks());
    }

    private static UniversalProcessingRecipe recipeAt(
        java.util.List<UniversalProcessingRecipe> rules, int line, String map
    ) {
        String marker = "source_%04d/%s".formatted(line, map);
        return rules.stream().filter(r -> r.id().value().path().contains(marker)).findFirst().orElseThrow();
    }
}
