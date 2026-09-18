// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialCatalog;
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
import org.gt6modern.core.transport.CompleteTransportCatalog;

/** Other L818-894 Nanofab family; implementation follows its focused behavior RED. */
public final class OtherNanofabRuleDefinitions {
    public static final String LEGACY_SOURCE = "src/main/java/gregtech/loaders/c/Loader_Recipes_Other.java";
    public static final String LEGACY_COMMIT = FormingRuleCatalog.LEGACY_COMMIT;
    private static final CompleteContentCatalog CONTENT = CompleteContentCatalog.loadDefault();
    private static final MaterialId CARBON = material("MT.C");
    private static final MaterialId GRAPHENE = material("MT.Graphene");
    private static final List<UniversalProcessingRecipe> ALL = rows().stream()
        .map(OtherNanofabRuleDefinitions::recipe).toList();

    private OtherNanofabRuleDefinitions() {}

    public static List<UniversalProcessingRecipe> all() {
        return ALL;
    }

    private static List<Row> rows() {
        var rows = new ArrayList<Row>();
        add(rows, 818, 0, 64, "dustDiv72", 18, "foil", 1);
        add(rows, 819, 0, 256, "dustTiny", 9, "foil", 4);
        add(rows, 820, 0, 64, "dustSmall", 1, "foil", 1);
        add(rows, 821, 0, 256, "dust", 1, "foil", 4);
        add(rows, 823, 1, 256, "dustTiny", 9, "plate", 1);
        add(rows, 824, 1, 256, "dustSmall", 4, "plate", 1);
        add(rows, 825, 1, 256, "dust", 1, "plate", 1);
        add(rows, 827, 2, 256, "dustTiny", 9, "plateCurved", 1);
        add(rows, 828, 2, 256, "dustSmall", 4, "plateCurved", 1);
        add(rows, 829, 2, 256, "dust", 1, "plateCurved", 1);
        add(rows, 831, 3, 128, "dustDiv72", 36, "casingSmall", 1);
        add(rows, 832, 3, 256, "dustTiny", 9, "casingSmall", 2);
        add(rows, 833, 3, 128, "dustSmall", 2, "casingSmall", 1);
        add(rows, 834, 3, 256, "dust", 1, "casingSmall", 2);
        add(rows, 836, 4, 32, "dustDiv72", 9, "wireFine", 1);
        add(rows, 837, 4, 256, "dustTiny", 9, "wireFine", 8);
        add(rows, 838, 4, 64, "dustSmall", 1, "wireFine", 2);
        add(rows, 839, 4, 256, "dust", 1, "wireFine", 8);
        add(rows, 841, 5, 128, "dustDiv72", 36, "wireGt01", 1);
        add(rows, 842, 5, 256, "dustTiny", 9, "wireGt01", 2);
        add(rows, 843, 5, 128, "dustSmall", 2, "wireGt01", 1);
        add(rows, 844, 5, 256, "dust", 1, "wireGt01", 2);
        add(rows, 846, 6, 32, "dustDiv72", 9, "bolt", 1);
        add(rows, 847, 6, 256, "dustTiny", 9, "bolt", 8);
        add(rows, 848, 6, 64, "dustSmall", 1, "bolt", 2);
        add(rows, 849, 6, 256, "dust", 1, "bolt", 8);
        add(rows, 851, 7, 128, "dustDiv72", 36, "stick", 1);
        add(rows, 852, 7, 256, "dustTiny", 9, "stick", 2);
        add(rows, 853, 7, 128, "dustSmall", 2, "stick", 1);
        add(rows, 854, 7, 256, "dust", 1, "stick", 2);
        add(rows, 856, 8, 256, "dustTiny", 9, "stickLong", 1);
        add(rows, 857, 8, 256, "dustSmall", 4, "stickLong", 1);
        add(rows, 858, 8, 256, "dust", 1, "stickLong", 1);
        add(rows, 860, 9, 64, "dustDiv72", 18, "ring", 1);
        add(rows, 861, 9, 256, "dustTiny", 9, "ring", 4);
        add(rows, 862, 9, 64, "dustSmall", 1, "ring", 1);
        add(rows, 863, 9, 256, "dust", 1, "ring", 4);
        add(rows, 865, 10, 256, "dustTiny", 9, "gearGtSmall", 1);
        add(rows, 866, 10, 256, "dustSmall", 4, "gearGtSmall", 1);
        add(rows, 867, 10, 256, "dust", 1, "gearGtSmall", 1);
        add(rows, 869, 11, 1024, "dustTiny", 36, "gearGt", 1);
        add(rows, 870, 11, 1024, "dustSmall", 16, "gearGt", 1);
        add(rows, 871, 11, 1024, "dust", 4, "gearGt", 1);
        add(rows, 873, 12, 1088, "dustSmall", 17, "rotor", 1);
        add(rows, 874, 12, 4352, "dust", 17, "rotor", 4);
        add(rows, 876, 13, 128, "dustDiv72", 36, "pipeTiny", 1);
        add(rows, 877, 13, 256, "dustTiny", 9, "pipeTiny", 2);
        add(rows, 878, 13, 128, "dustSmall", 2, "pipeTiny", 1);
        add(rows, 879, 13, 256, "dust", 1, "pipeTiny", 2);
        add(rows, 881, 14, 256, "dustTiny", 9, "pipeSmall", 1);
        add(rows, 882, 14, 256, "dustSmall", 4, "pipeSmall", 1);
        add(rows, 883, 14, 256, "dust", 1, "pipeSmall", 1);
        add(rows, 885, 15, 768, "dustTiny", 27, "pipeMedium", 1);
        add(rows, 886, 15, 768, "dustSmall", 12, "pipeMedium", 1);
        add(rows, 887, 15, 768, "dust", 3, "pipeMedium", 1);
        add(rows, 889, 16, 1536, "dustTiny", 54, "pipeLarge", 1);
        add(rows, 890, 16, 1536, "dustSmall", 24, "pipeLarge", 1);
        add(rows, 891, 16, 1536, "dust", 6, "pipeLarge", 1);
        add(rows, 893, 17, 3072, "dustSmall", 48, "pipeHuge", 1);
        add(rows, 894, 17, 3072, "dust", 12, "pipeHuge", 1);
        return List.copyOf(rows);
    }

    private static void add(List<Row> rows, int line, int selector, long ticks,
                            String inputForm, long inputCount, String outputForm, long outputCount) {
        rows.add(new Row(line, selector, ticks, inputForm, inputCount, outputForm, outputCount));
    }

    private static UniversalProcessingRecipe recipe(Row row) {
        var input = form(CARBON, row.inputForm(), row.inputCount());
        var output = row.outputForm().startsWith("pipe") ? transport(row) : form(GRAPHENE, row.outputForm(), row.outputCount());
        return new UniversalProcessingRecipe(
            RecipeId.gt6Modern("f04/other/nanofab/source_%04d".formatted(row.line())),
            StarterRecipeMaps.NANOFAB,
            List.of(new RecipeIngredient(new RecipeItemSelector.Item(input.itemId(), input.components()), input.itemCount())),
            List.of(output), List.of(10000), List.of(), List.of(), row.ticks(),
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), 0,
            new RecipeFlags(false, true, true), row.selector());
    }

    private static RecipeItemStack transport(Row row) {
        int legacyId = switch (row.outputForm()) {
            case "pipeTiny" -> 26500;
            case "pipeSmall" -> 26501;
            case "pipeMedium" -> 26502;
            case "pipeLarge" -> 26503;
            case "pipeHuge" -> 26504;
            default -> throw new IllegalArgumentException("Unknown Nanofab transport " + row.outputForm());
        };
        var entry = CompleteTransportCatalog.loadDefault().byLegacyId(legacyId)
            .orElseThrow(() -> new IllegalStateException("Missing Carbon transport " + legacyId));
        if (!entry.materialId().equals(CARBON)) {
            throw new IllegalStateException("Nanofab transport is not Carbon: " + entry.id());
        }
        return new RecipeItemStack(entry.id(), row.outputCount(), Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static RecipeItemStack form(MaterialId material, String legacyForm, long count) {
        var form = CONTENT.forms().stream().filter(entry -> entry.legacyId().equals(legacyForm))
            .findFirst().orElseThrow(() -> new IllegalStateException("Unknown Nanofab form " + legacyForm));
        return CatalogRecipeFormResolver.resolve(material, form.path(), count)
            .orElseThrow(() -> new IllegalStateException("Unavailable Nanofab form " + material + "/" + legacyForm));
    }

    private static MaterialId material(String symbol) {
        return MaterialCatalog.loadDefault().resolveLegacySymbol(symbol).orElseThrow().id();
    }

    private record Row(int line, int selector, long ticks, String inputForm,
                       long inputCount, String outputForm, long outputCount) {}
}

