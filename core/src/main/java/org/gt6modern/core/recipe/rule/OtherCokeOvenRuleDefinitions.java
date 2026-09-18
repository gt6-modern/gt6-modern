// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidCatalogEntry;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.CoalFamilyMaterials;
import org.gt6modern.core.material.Material;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Source-shaped CokeOven definitions from Loader_Recipes_Other775-815. */
public final class OtherCokeOvenRuleDefinitions {
    public static final String LEGACY_SOURCE =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_Other.java";
    public static final String LEGACY_COMMIT = FormingRuleCatalog.LEGACY_COMMIT;
    private static final Set<Integer> REVIEWED_LINES = Set.of(
        776, 779, 781, 782,
        792, 795, 797, 798,
        807, 809, 810, 811, 812, 813, 814
    );
    private static final List<Row> ROWS = List.of(
        row(775, CoalFamilyMaterials.COAL, "gem", 1, "Creosote", 1, 2, 3600,
            CoalFamilyMaterials.COAL_COKE, "gem", 1),
        row(776, CoalFamilyMaterials.COAL, "nugget", 9, "Creosote", 1, 2, 3600,
            CoalFamilyMaterials.COAL_COKE, "ingot", 1),
        row(777, CoalFamilyMaterials.COAL, "chunk_gt", 4, "Creosote", 1, 2, 3600,
            CoalFamilyMaterials.COAL_COKE, "ingot", 1),
        row(778, CoalFamilyMaterials.COAL, "billet", 3, "Creosote", 1, 1, 7200,
            CoalFamilyMaterials.COAL_COKE, "ingot", 2),
        row(779, CoalFamilyMaterials.COAL, "ingot", 1, "Creosote", 1, 2, 3600,
            CoalFamilyMaterials.COAL_COKE, "ingot", 1),
        row(780, CoalFamilyMaterials.COAL, "ore_raw", 1, "Creosote", 1, 1, 7200,
            CoalFamilyMaterials.COAL_COKE, "ingot", 2),
        row(781, CoalFamilyMaterials.COAL, "crushed", 1, "Creosote", 1, 2, 3600,
            CoalFamilyMaterials.COAL_COKE, "ingot", 1),
        row(782, CoalFamilyMaterials.COAL, "crushed_tiny", 9, "Creosote", 1, 2, 3600,
            CoalFamilyMaterials.COAL_COKE, "ingot", 1),
        row(783, CoalFamilyMaterials.COAL, "crushed_purified", 1, "Creosote", 1, 2, 3600,
            CoalFamilyMaterials.COAL_COKE, "chunk_gt", 1, 5),
        row(784, CoalFamilyMaterials.COAL, "crushed_purified_tiny", 9, "Creosote", 1, 2, 3600,
            CoalFamilyMaterials.COAL_COKE, "chunk_gt", 1, 5),
        row(785, CoalFamilyMaterials.COAL, "crushed_centrifuged", 1, "Creosote", 1, 2, 3600,
            CoalFamilyMaterials.COAL_COKE, "chunk_gt", 1, 6),
        row(786, CoalFamilyMaterials.COAL, "crushed_centrifuged_tiny", 9, "Creosote", 1, 2, 3600,
            CoalFamilyMaterials.COAL_COKE, "chunk_gt", 1, 6),
        row(787, CoalFamilyMaterials.COAL, "block_raw", 1, "Creosote", 9, 1, 32400,
            CoalFamilyMaterials.COAL_COKE, "block_ingot", 2),
        row(788, CoalFamilyMaterials.COAL, "block_ingot", 1, "Creosote", 9, 2, 32400,
            CoalFamilyMaterials.COAL_COKE, "block_ingot", 1),
        row(789, CoalFamilyMaterials.COAL, "block_gem", 1, "Creosote", 9, 2, 32400,
            CoalFamilyMaterials.COAL_COKE, "block_gem", 1),

        row(791, CoalFamilyMaterials.LIGNITE, "gem", 1, "Creosote", 3, 4, 3600,
            CoalFamilyMaterials.LIGNITE_COKE, "gem", 1),
        row(792, CoalFamilyMaterials.LIGNITE, "nugget", 9, "Creosote", 3, 4, 3600,
            CoalFamilyMaterials.LIGNITE_COKE, "ingot", 1),
        row(793, CoalFamilyMaterials.LIGNITE, "chunk_gt", 4, "Creosote", 3, 4, 3600,
            CoalFamilyMaterials.LIGNITE_COKE, "ingot", 1),
        row(794, CoalFamilyMaterials.LIGNITE, "billet", 3, "Creosote", 3, 2, 7200,
            CoalFamilyMaterials.LIGNITE_COKE, "ingot", 2),
        row(795, CoalFamilyMaterials.LIGNITE, "ingot", 1, "Creosote", 3, 4, 3600,
            CoalFamilyMaterials.LIGNITE_COKE, "ingot", 1),
        row(796, CoalFamilyMaterials.LIGNITE, "ore_raw", 1, "Creosote", 3, 2, 7200,
            CoalFamilyMaterials.LIGNITE_COKE, "ingot", 2),
        row(797, CoalFamilyMaterials.LIGNITE, "crushed", 1, "Creosote", 3, 4, 3600,
            CoalFamilyMaterials.LIGNITE_COKE, "ingot", 1),
        row(798, CoalFamilyMaterials.LIGNITE, "crushed_tiny", 9, "Creosote", 3, 4, 3600,
            CoalFamilyMaterials.LIGNITE_COKE, "ingot", 1),
        row(799, CoalFamilyMaterials.LIGNITE, "crushed_purified", 1, "Creosote", 3, 4, 3600,
            CoalFamilyMaterials.LIGNITE_COKE, "chunk_gt", 1, 5),
        row(800, CoalFamilyMaterials.LIGNITE, "crushed_purified_tiny", 9, "Creosote", 3, 4, 3600,
            CoalFamilyMaterials.LIGNITE_COKE, "chunk_gt", 1, 5),
        row(801, CoalFamilyMaterials.LIGNITE, "crushed_centrifuged", 1, "Creosote", 3, 4, 3600,
            CoalFamilyMaterials.LIGNITE_COKE, "chunk_gt", 1, 6),
        row(802, CoalFamilyMaterials.LIGNITE, "crushed_centrifuged_tiny", 9, "Creosote", 3, 4, 3600,
            CoalFamilyMaterials.LIGNITE_COKE, "chunk_gt", 1, 6),
        row(803, CoalFamilyMaterials.LIGNITE, "block_raw", 1, "Creosote", 27, 2, 32400,
            CoalFamilyMaterials.LIGNITE_COKE, "block_ingot", 2),
        row(804, CoalFamilyMaterials.LIGNITE, "block_ingot", 1, "Creosote", 27, 4, 32400,
            CoalFamilyMaterials.LIGNITE_COKE, "block_ingot", 1),
        row(805, CoalFamilyMaterials.LIGNITE, "block_gem", 1, "Creosote", 27, 4, 32400,
            CoalFamilyMaterials.LIGNITE_COKE, "block_gem", 1),

        row(807, CoalFamilyMaterials.OIL_SHALE, "dust", 1, "Oil", 1, 4, 3600,
            CoalFamilyMaterials.ASPHALT, "dust_tiny", 1),
        row(808, CoalFamilyMaterials.OIL_SHALE, "ore_raw", 1, "Oil", 1, 2, 7200,
            CoalFamilyMaterials.ASPHALT, "dust_tiny", 2),
        row(809, CoalFamilyMaterials.OIL_SHALE, "crushed", 1, "Oil", 1, 4, 3600,
            CoalFamilyMaterials.ASPHALT, "dust_tiny", 1),
        row(810, CoalFamilyMaterials.OIL_SHALE, "crushed_tiny", 9, "Oil", 1, 4, 3600,
            CoalFamilyMaterials.ASPHALT, "dust_tiny", 1),
        row(811, CoalFamilyMaterials.OIL_SHALE, "crushed_purified", 1, "Oil", 1, 4, 3600,
            CoalFamilyMaterials.ASPHALT, "dust_tiny", 1),
        row(812, CoalFamilyMaterials.OIL_SHALE, "crushed_purified_tiny", 9, "Oil", 1, 4, 3600,
            CoalFamilyMaterials.ASPHALT, "dust_tiny", 1),
        row(813, CoalFamilyMaterials.OIL_SHALE, "crushed_centrifuged", 1, "Oil", 1, 4, 3600,
            CoalFamilyMaterials.ASPHALT, "dust_tiny", 1),
        row(814, CoalFamilyMaterials.OIL_SHALE, "crushed_centrifuged_tiny", 9, "Oil", 1, 4, 3600,
            CoalFamilyMaterials.ASPHALT, "dust_tiny", 1),
        row(815, CoalFamilyMaterials.OIL_SHALE, "block_dust", 1, "Oil", 9, 4, 32400,
            CoalFamilyMaterials.ASPHALT, "dust", 1)
    );
    private static final List<UniversalProcessingRecipe> ALL = ROWS.stream()
        .map(OtherCokeOvenRuleDefinitions::recipe).toList();
    private static final List<UniversalProcessingRecipe> ADDITIONAL = ROWS.stream()
        .filter(row -> !REVIEWED_LINES.contains(row.line()))
        .map(OtherCokeOvenRuleDefinitions::recipe).toList();

    private OtherCokeOvenRuleDefinitions() {}

    public static List<UniversalProcessingRecipe> all39() {
        return ALL;
    }

    public static List<UniversalProcessingRecipe> additional24() {
        return ADDITIONAL;
    }

    private static UniversalProcessingRecipe recipe(Row row) {
        var outputs = new ArrayList<RecipeItemStack>(row.outputSlots());
        for (int slot = 0; slot < row.outputSlots(); slot++) {
            outputs.add(stack(row.outputMaterial(), row.outputForm(), row.outputCount()));
        }
        return new UniversalProcessingRecipe(
            RecipeId.gt6Modern("f04/other/coke_oven/source_%04d".formatted(row.line())),
            StarterRecipeMaps.COKE_OVEN,
            List.of(new RecipeIngredient(inputSelector(row), row.inputCount())),
            outputs,
            java.util.Collections.nCopies(outputs.size(), 10000),
            List.of(),
            List.of(fluid(row.fluidLegacyName(), row.fluidNumerator(), row.fluidDenominator())),
            row.durationTicks(),
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0),
            0,
            RecipeFlags.LEGACY_DEFAULTS
        );
    }

    private static RecipeItemSelector inputSelector(Row row) {
        if (row.line() == 775) {
            return new RecipeItemSelector.Item(NamespacedId.parse("minecraft:coal"), Map.of());
        }
        return new RecipeItemSelector.CatalogMaterial(row.inputMaterial().id(), row.inputForm());
    }

    private static FluidVolume fluid(String legacyName, long numerator, long denominator) {
        FluidCatalogEntry entry = CompleteFluidCatalog.loadDefault().resolveLegacyName(legacyName)
            .orElseThrow(() -> new IllegalStateException("Missing source fluid " + legacyName));
        long scaled = Math.multiplyExact(entry.amountPerMaterialUnitMb(), numerator);
        if (scaled % denominator != 0) {
            throw new IllegalStateException("Non-integral source fluid amount " + legacyName);
        }
        return new FluidVolume(entry.id(), scaled / denominator);
    }

    private static RecipeItemStack stack(Material material, String form, long count) {
        return CatalogRecipeFormResolver.resolve(material.id(), form, count)
            .orElseThrow(() -> new IllegalStateException(
                "Unavailable CokeOven output " + material.id() + "/" + form));
    }

    private static Row row(int line, Material inputMaterial, String inputForm, long inputCount,
            String fluidLegacyName, long fluidNumerator, long fluidDenominator, long durationTicks,
            Material outputMaterial, String outputForm, long outputCount) {
        return row(line, inputMaterial, inputForm, inputCount, fluidLegacyName, fluidNumerator,
            fluidDenominator, durationTicks, outputMaterial, outputForm, outputCount, 1);
    }

    private static Row row(int line, Material inputMaterial, String inputForm, long inputCount,
            String fluidLegacyName, long fluidNumerator, long fluidDenominator, long durationTicks,
            Material outputMaterial, String outputForm, long outputCount, int outputSlots) {
        return new Row(line, inputMaterial, inputForm, inputCount, fluidLegacyName, fluidNumerator,
            fluidDenominator, durationTicks, outputMaterial, outputForm, outputCount, outputSlots);
    }

    private record Row(
        int line,
        Material inputMaterial,
        String inputForm,
        long inputCount,
        String fluidLegacyName,
        long fluidNumerator,
        long fluidDenominator,
        long durationTicks,
        Material outputMaterial,
        String outputForm,
        long outputCount,
        int outputSlots
    ) {}
}

