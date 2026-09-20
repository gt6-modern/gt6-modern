// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.rule.PrefixRecipeRule.FormAmount;

/** Source Handlers217-244 compressor domain; registration belongs to the F04 owner. */
public final class CompressorRuleDefinitions {
    private static final CompleteContentCatalog CONTENT = CompleteContentCatalog.loadDefault();
    private static final Set<MaterialId> FORCED_BOULES = java.util.stream.Stream.concat(
        RuleMaterialProfiles.members("Sapphire").stream(), RuleMaterialProfiles.members("Hexorium").stream())
        .map(RuleMaterialProfile::materialId).collect(java.util.stream.Collectors.toUnmodifiableSet());

    private record Condition(String source, Predicate<RuleMaterialProfile> predicate) {}

    private CompressorRuleDefinitions() {}
    public static List<AnvilRuleDefinitions.SourceRule> all() { return all(Optional.empty(), Optional.empty()); }
    public static List<AnvilRuleDefinitions.SourceRule> all(Optional<RecipeItemStack> ic2Plantball,
                                                           Optional<RecipeItemStack> hbmBiomass) {
        var result = new ArrayList<AnvilRuleDefinitions.SourceRule>();
        String[] inputs = {"dust", "compressed", "plate", "plateTriple", "blockPlate", "blockSolid", "ingot", "billet"};
        long[] inputCounts = {1, 9, 9, 3, 1, 1, 1, 1};
        String[] outputs = {"plateGem", "plateDense", "plateDense", "plateDense", "plateDense", "plateDense", "compressed", "plateSteamcraft"};
        long[] easyTicks = {16, 144, 144, 144, 144, 144, 16, 10};
        for (boolean easy : List.of(false, true)) {
            for (int index = 0; index < inputs.length; index++) {
                int line = (easy ? 226 : 217) + index;
                Condition condition = index == 0 ? dust(easy) : workable(easy);
                add(result, line, inputs[index], inputCounts[index], outputs[index],
                    easy ? easyTicks[index] : 0, easy ? 0 : 256, List.of(), condition);
            }
        }
        var external = ic2Plantball.isPresent() ? ic2Plantball : hbmBiomass;
        if (external.isPresent()) {
            int firstLine = ic2Plantball.isPresent() ? 236 : 241;
            String[] plants = {"plantGtBerry", "plantGtBlossom", "plantGtTwig", "plantGtWart"};
            long[] counts = {16, 8, 4, 8};
            var source = external.orElseThrow();
            var output = new RecipeItemStack(source.itemId(), 1, source.tags(), source.components(),
                source.componentPatch(), source.materialForm());
            var anti = new Condition("ANTIMATTER.NOT", material -> !material.hasProperty("ANTIMATTER"));
            for (int index = 0; index < plants.length; index++) {
                add(result, firstLine + index, plants[index], counts[index], null, 16, 0, List.of(output), anti);
            }
        }
        return List.copyOf(result);
    }

    private static Condition workable(boolean easy) {
        String source = "new And(ANTIMATTER.NOT, COATED.NOT, tEasyWorkable" + (easy ? "" : ".NOT") + ")";
        return new Condition(source, material -> !material.hasProperty("ANTIMATTER")
            && !material.hasProperty("COATED")
            && easy == (material.hasProperty("FURNACE") || material.hasProperty("SOFT")));
    }

    private static Condition dust(boolean easy) {
        String source = "new Nor(gemLegendary, gemExquisite, gemFlawless, bouleGt, MT.Ice, ANTIMATTER, LAYERED, COATED, tEasyWorkable"
            + (easy ? ".NOT" : "") + ")";
        return new Condition(source, material -> {
            boolean crystals = material.hasProperty("GEMS") && material.hasProperty("TRANSPARENT")
                && material.hasProperty("CRYSTAL") && !material.hasProperty("PEARL");
            return !material.hasProperty("ANTIMATTER") && !material.hasProperty("LAYERED")
                && !material.hasProperty("COATED") && !material.materialId().equals(MaterialId.gt6Modern("ice"))
                && !crystals && !FORCED_BOULES.contains(material.materialId())
                && easy == (material.hasProperty("FURNACE") || material.hasProperty("SOFT"));
        });
    }

    private static void add(List<AnvilRuleDefinitions.SourceRule> result, int line, String input, long inputCount,
                            String output, long duration, long multiplier, List<RecipeItemStack> additionalOutputs,
                            Condition condition) {
        var template = new PrefixRecipeRule(RecipeId.gt6Modern("forming/handlers_" + line),
            RecipeMapId.gt6Modern("compressor"), List.of(form(input, inputCount)),
            output == null ? List.of() : List.of(form(output, 1)), List.of(), additionalOutputs, List.of(),
            List.of(), List.of(), duration, multiplier,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16), false, false,
            PrefixRecipeRule.Transform.IDENTITY, condition.predicate());
        result.add(new AnvilRuleDefinitions.SourceRule(line, "RM.Compressor.add", condition.source(), template));
    }

    private static FormAmount form(String legacyId, long count) {
        var entry = CONTENT.forms().stream().filter(value -> value.legacyId().equals(legacyId)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Unknown source form " + legacyId));
        return new FormAmount(entry.path(), RuleMaterialProfiles.formAmount(entry.path()), count);
    }
}

