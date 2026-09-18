// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.OtherImplosionRuleDefinitions;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Consumer contract for the reachable expansion of all 36 Other709-764 calls. */
class OtherImplosionConsumptionTest {
    private static final Pattern SOURCE_LINE = Pattern.compile("/source_(\\d{4})/");
    private static final List<Shape> SHAPES = List.of(
        new Shape(0, 1, 1, "plate_gem"),
        new Shape(1, 1, 1, "gem"),
        new Shape(2, 2, 4, "gem_flawless"),
        new Shape(3, 4, 8, "gem_exquisite")
    );

    @Test
    void everyReachableGroupMemberMatchesTheIndependentThirtySixCallExpansion() {
        var expected = expected();
        assertFalse(expected.isEmpty());
        assertEquals(expected, OtherImplosionRuleDefinitions.all());
        assertEquals(expected.size(), expected.stream().map(UniversalProcessingRecipe::id).distinct().count());
    }

    @Test
    void selectorDustExplosiveAndMachineCostsRemainSourceExact() {
        var lines = new HashSet<Integer>();
        for (var recipe : OtherImplosionRuleDefinitions.all()) {
            int selector = recipe.selector();
            var shape = SHAPES.get(selector);
            lines.add(sourceLine(recipe));
            assertEquals(StarterRecipeMaps.IMPLOSION_COMPRESSOR, recipe.recipeMapId(), recipe.id().toString());
            assertEquals(2, recipe.itemInputs().size(), recipe.id().toString());
            assertEquals(shape.dustCount(), recipe.itemInputs().get(0).itemCount(), recipe.id().toString());
            assertEquals(8L * shape.explosiveMultiplier(), recipe.itemInputs().get(1).itemCount(),
                recipe.id().toString());
            var explosive = (RecipeItemSelector.Item) recipe.itemInputs().get(1).selector();
            assertEquals("minecraft:tnt", explosive.itemId().toString(), recipe.id().toString());
            assertTrue(explosive.components().isEmpty(), recipe.id().toString());
            assertEquals(List.of(10000), recipe.outputChances(), recipe.id().toString());
            assertEquals(1, recipe.itemOutputs().size(), recipe.id().toString());
            assertEquals(256, recipe.durationTicks(), recipe.id().toString());
            assertEquals(new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0), recipe.energy(),
                recipe.id().toString());
            assertEquals(0, recipe.specialValue(), recipe.id().toString());
            assertEquals(RecipeFlags.LEGACY_DEFAULTS, recipe.flags(), recipe.id().toString());
            assertTrue(recipe.fluidInputs().isEmpty(), recipe.id().toString());
            assertTrue(recipe.fluidOutputs().isEmpty(), recipe.id().toString());
        }
        assertEquals(sourceLines(), lines, "Every source call retains at least one reachable expansion");
    }

    @Test
    void canonicalCatalogAndVanillaStacksAreMachineMatchable() {
        for (var expected : expected()) {
            var physical = expected.itemInputs().stream().map(input -> {
                var selector = (RecipeItemSelector.Item) input.selector();
                var components = selector.components();
                return new RecipeItemStack(selector.itemId(), input.itemCount(), Set.of(), components,
                    new RecipeComponentPatch(components, Set.of()), Optional.empty());
            }).toList();
            var match = UniversalRecipeMatcher.match(expected, physical, List.of()).orElseThrow();
            assertEquals(List.of(new RecipeItemAllocation(0, 0, expected.itemInputs().get(0).itemCount()),
                new RecipeItemAllocation(1, 1, expected.itemInputs().get(1).itemCount())), match.itemAllocations(),
                expected.id().toString());
        }
    }

    private static List<UniversalProcessingRecipe> expected() {
        var result = new ArrayList<UniversalProcessingRecipe>();
        addGroup(result, "diamond", 711, members("Diamond"), Optional.of(material("MT.DiamondIndustrial")));
        addGroup(result, "sapphire", 717, members("Sapphire"), Optional.of(material("MT.Sapphire")));
        addGroup(result, "emerald", 723, members("Emerald"), Optional.of(material("MT.Emerald")));
        addGroup(result, "amethyst", 729, members("Amethyst"), Optional.empty());
        addGroup(result, "garnet", 735, members("Garnet"), Optional.empty());
        addGroup(result, "jasper", 741, members("Jasper"), Optional.empty());
        addGroup(result, "tiger_eye", 747, members("TigerEye"), Optional.empty());
        addGroup(result, "aventurine", 753, members("Aventurine"), Optional.empty());
        addGroup(result, "explicit_gems", 759, List.of(
            material("MT.Spinel"), material("MT.BalasRuby"), material("MT.Topaz"),
            material("MT.BlueTopaz"), material("MT.Tanzanite"), material("MT.Zanite"),
            material("MT.Amazonite"), material("MT.Alexandrite"), material("MT.Opal"),
            material("MT.OnyxRed"), material("MT.OnyxBlack"), material("MT.Peridot"),
            material("MT.Dioptase"), material("MT.Craponite")), Optional.empty());
        result.sort(Comparator.comparing(UniversalProcessingRecipe::id));
        return List.copyOf(result);
    }

    private static void addGroup(List<UniversalProcessingRecipe> result, String group, int firstLine,
            List<MaterialId> members, Optional<MaterialId> fixedOutput) {
        for (MaterialId member : members) {
            for (var shape : SHAPES) {
                var dust = CatalogRecipeFormResolver.resolve(member, "dust", shape.dustCount());
                MaterialId outputMaterial = fixedOutput.orElse(member);
                var output = output(outputMaterial, shape.outputForm());
                if (dust.isEmpty() || output.isEmpty()) continue;
                var tnt = item("minecraft:tnt", 8L * shape.explosiveMultiplier());
                result.add(new UniversalProcessingRecipe(RecipeId.gt6Modern(
                        "f04/other/implosion/source_%04d/%s/%s/minecraft_tnt".formatted(
                            firstLine + shape.selector(), group, member.value().path())),
                    StarterRecipeMaps.IMPLOSION_COMPRESSOR,
                    List.of(ingredient(dust.orElseThrow()), ingredient(tnt)),
                    List.of(output.orElseThrow()), List.of(10000), List.of(), List.of(), 256,
                    new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0), 0, RecipeFlags.LEGACY_DEFAULTS,
                    shape.selector()));
            }
        }
    }

    private static Optional<RecipeItemStack> output(MaterialId material, String form) {
        if (material.equals(MaterialId.gt6Modern("emerald")) && form.equals("gem")) {
            return Optional.of(item("minecraft:emerald", 1));
        }
        return CatalogRecipeFormResolver.resolve(material, form, 1);
    }

    private static RecipeIngredient ingredient(RecipeItemStack stack) {
        return new RecipeIngredient(new RecipeItemSelector.Item(stack.itemId(), stack.components()),
            stack.itemCount());
    }

    private static RecipeItemStack item(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static List<MaterialId> members(String group) {
        return RuleMaterialProfiles.members(group).stream().map(profile -> profile.materialId()).toList();
    }

    private static MaterialId material(String legacySymbol) {
        return MaterialCatalog.loadDefault().resolveLegacySymbol(legacySymbol).orElseThrow().id();
    }

    private static int sourceLine(UniversalProcessingRecipe recipe) {
        var matcher = SOURCE_LINE.matcher(recipe.id().toString());
        assertTrue(matcher.find(), recipe.id().toString());
        return Integer.parseInt(matcher.group(1));
    }

    private static Set<Integer> sourceLines() {
        return Set.of(711, 712, 713, 714, 717, 718, 719, 720, 723, 724, 725, 726,
            729, 730, 731, 732, 735, 736, 737, 738, 741, 742, 743, 744,
            747, 748, 749, 750, 753, 754, 755, 756, 759, 760, 761, 762);
    }

    private record Shape(int selector, long dustCount, long explosiveMultiplier, String outputForm) {}
}
