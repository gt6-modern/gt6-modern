// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.FormCatalogEntry;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.rule.PrefixRecipeRule.FormAmount;
import org.gt6modern.core.registry.NamespacedId;

/** Source Handlers739-844 extrusion prefixes; the F04 owner registers this domain. */
public final class ExtrusionPrefixRuleDefinitions {
    private static final long U = MaterialAmount.UNITS_PER_WHOLE;
    private static final Set<String> NORMAL_TAGS = Set.of("EXTRUDER_FODDER", "INGOT_BASED", "GEM_BASED");
    private static final Set<String> SIMPLE_TAGS = Set.of("EXTRUDER_FODDER", "INGOT_BASED", "GEM_BASED", "DUST_BASED");

    private record Shape(String legacyOutput, int suffix, boolean notSmithable) {}

    // Handlers741-769 and774-802 repeat these 29 positions with the two actual mould families.
    private static final List<Shape> SHAPES = List.of(
        new Shape("ingot", 6, false), new Shape("plate", 1, false),
        new Shape("plateCurved", 25, false), new Shape("stick", 27, false),
        new Shape("stickLong", 2, false), new Shape("bolt", 3, false),
        new Shape("ring", 4, false), new Shape("wireGt01", 7, false),
        new Shape("casingSmall", 8, false), new Shape("toolHeadRawShovel", 17, false),
        new Shape("pipeTiny", 9, false), new Shape("pipeSmall", 10, false),
        new Shape("pipeMedium", 11, false), new Shape("pipeLarge", 12, false),
        new Shape("pipeHuge", 13, false), new Shape("toolHeadRawSword", 15, false),
        new Shape("toolHeadRawHoe", 19, false), new Shape("toolHeadRawSaw", 22, false),
        new Shape("toolHeadRawPickaxe", 16, false), new Shape("toolHeadRawAxe", 18, false),
        new Shape("toolHeadFile", 21, false), new Shape("toolHeadHammer", 20, false),
        new Shape("gearGt", 23, false), new Shape("gearGtSmall", 26, false),
        new Shape("blockSolid", 14, false), new Shape("capcellcon", 28, false),
        new Shape("plateTiny", 30, false), new Shape("foil", 29, true),
        new Shape("wireFine", 31, true));

    private record Condition(boolean simple, boolean notSmithable) implements Predicate<RuleMaterialProfile> {
        @Override public boolean test(RuleMaterialProfile material) {
            return !material.hasProperty("ANTIMATTER") && material.hasProperty("EXTRUDER")
                && material.hasProperty("EXTRUDER_SIMPLE") == simple
                && material.forging().amount().units() >= U
                && (!notSmithable || !material.hasProperty("SMITHABLE"));
        }

        String source() {
            String base = "new And(ANTIMATTER.NOT, EXTRUDER_SIMPLE" + (simple ? "" : ".NOT")
                + ", EXTRUDER, fullforge())";
            return notSmithable ? "new And(SMITHABLE.NOT, " + base + ")" : base;
        }
    }

    private static final class Holder {
        private static final List<AnvilRuleDefinitions.SourceRule> ALL = definitions();
    }

    private ExtrusionPrefixRuleDefinitions() {}

    public static List<AnvilRuleDefinitions.SourceRule> all() {
        return Holder.ALL;
    }

    private static List<AnvilRuleDefinitions.SourceRule> definitions() {
        var catalog = CompleteContentCatalog.loadDefault();
        List<AnvilRuleDefinitions.SourceRule> result = new ArrayList<>();
        for (boolean ordinaryMould : List.of(true, false)) {
            Set<String> tags = ordinaryMould ? NORMAL_TAGS : SIMPLE_TAGS;
            for (var input : catalog.activeForms()) {
                if (input.legacyTags().stream().noneMatch(tags::contains)) continue;
                for (int offset = 0; offset < SHAPES.size(); offset++) {
                    var shape = SHAPES.get(offset);
                    var output = catalog.forms().stream().filter(form -> form.legacyId().equals(shape.legacyOutput()))
                        .findFirst().orElseThrow();
                    if (input.legacyId().equals(output.legacyId())) continue;
                    long inputUnits = RuleMaterialProfiles.formAmount(input.path()).units();
                    long outputUnits = RuleMaterialProfiles.formAmount(output.path()).units();
                    long inputCount = 1, outputCount = 1;
                    if (outputUnits > inputUnits) inputCount = Math.ceilDiv(outputUnits, inputUnits);
                    else outputCount = inputUnits / outputUnits;
                    if (inputCount > 64 || outputCount < 1) continue;
                    List<FormAmount> outputs = outputCount > 64
                        ? List.of(new FormAmount(output.path(), outputUnits, 64),
                            new FormAmount(output.path(), outputUnits, Math.min(64, outputCount - 64)))
                        : List.of(new FormAmount(output.path(), outputUnits, outputCount));
                    int line = (ordinaryMould ? 741 : 774) + offset;
                    int mould = (ordinaryMould ? 10000 : 10200) + shape.suffix();
                    if (ordinaryMould) add(result, line, input, inputUnits, inputCount, outputs,
                        mould, 0, new Condition(false, shape.notSmithable()));
                    // Source uses the uncapped ratio for simple work, even when the second output is capped64.
                    long duration = Math.ceilDiv(Math.multiplyExact(Math.multiplyExact(outputUnits, outputCount), 64), U);
                    add(result, line, input, inputUnits, inputCount, outputs,
                        mould, duration, new Condition(true, shape.notSmithable()));
                }
            }
        }
        return List.copyOf(result);
    }

    private static void add(List<AnvilRuleDefinitions.SourceRule> result, int line, FormCatalogEntry input,
            long units, long count, List<FormAmount> outputs, int mould, long duration, Condition condition) {
        String path = "forming/extrusion_handlers_" + line + "/" + input.path()
            + (condition.simple() ? "/simple" : "/normal");
        var template = new PrefixRecipeRule(RecipeId.gt6Modern(path), RecipeMapId.gt6Modern("extruder"),
            List.of(new FormAmount(input.path(), units, count)), outputs,
            List.of(new RecipeIngredient(new RecipeItemSelector.Item(NamespacedId.parse(
                "gt6modern:standalone_multi_item_technological_" + mould), Map.of()), 0)),
            List.of(), java.util.Collections.nCopies(outputs.size(), 10000), List.of(), List.of(),
            duration, 0, new EnergyRequirement(StarterEnergyTypes.HEAT, condition.simple() ? 16 : 96),
            false, false, PrefixRecipeRule.Transform.FORGING, condition);
        result.add(new AnvilRuleDefinitions.SourceRule(line, "addExtruderRecipe", condition.source(), template));
    }
}

