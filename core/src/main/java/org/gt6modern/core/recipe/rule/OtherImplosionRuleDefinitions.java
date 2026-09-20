// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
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
import org.gt6modern.core.registry.NamespacedId;

/** Source-shaped ImplosionCompressor definitions from Loader_Recipes_Other709-764. */
public final class OtherImplosionRuleDefinitions {
    public static final String LEGACY_SOURCE =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_Other.java";
    public static final String LEGACY_COMMIT = FormingRuleCatalog.LEGACY_COMMIT;
    private static final List<Shape> SHAPES = List.of(
        new Shape(0, 1, 1, "plate_gem"),
        new Shape(1, 1, 1, "gem"),
        new Shape(2, 2, 4, "gem_flawless"),
        new Shape(3, 4, 8, "gem_exquisite")
    );
    private static final List<UniversalProcessingRecipe> ALL = definitions();

    private OtherImplosionRuleDefinitions() {}

    public static List<UniversalProcessingRecipe> all() {
        return ALL;
    }

    private static List<UniversalProcessingRecipe> definitions() {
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
            for (Shape shape : SHAPES) {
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
                    new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0), 0,
                    RecipeFlags.LEGACY_DEFAULTS, shape.selector()));
            }
        }
    }

    private static Optional<RecipeItemStack> output(MaterialId material, String form) {
        // LoaderUnificationTargets maps this one source output to the owned vanilla item.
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

    private record Shape(int selector, long dustCount, long explosiveMultiplier, String outputForm) {}
}

