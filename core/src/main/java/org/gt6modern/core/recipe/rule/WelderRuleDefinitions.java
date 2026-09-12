// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.rule.PrefixRecipeRule.FormAmount;

/** All 46 Welder branches at Handlers:319-368, including source configuration selectors. */
public final class WelderRuleDefinitions {
    public record SourceRule(AnvilRuleDefinitions.SourceRule source, int selector) {}
    private static final List<SourceRule> RULES = definitions();
    private WelderRuleDefinitions() {}
    public static List<SourceRule> all() { return RULES; }

    private static List<SourceRule> definitions() {
        var rules = new ArrayList<SourceRule>();
        String[] inputs = {"ingot", "ingot", "ingot", "ingot", "ingot", "plate_curved", "plate_curved",
            "plate_curved", "plate_curved", "plate_curved", "casing_small", "bolt", "bolt", "stick"};
        long[] counts = {2,3,4,5,9,1,1,3,6,12,2,4,8,2};
        String[] outputs = {"ingot_double", "ingot_triple", "ingot_quadruple", "ingot_quintuple", "block_solid",
            "pipe_tiny", "pipe_small", "pipe_medium", "pipe_large", "pipe_huge", "plate", "stick", "stick_long", "stick_long"};
        int[] selectors = {2,3,4,5,9,1,2,3,4,5,2,4,8,2};
        long[] ticks = {32,48,64,80,144,16,16,48,96,192,16,8,16,16};
        for (boolean easy : List.of(false, true)) {
            for (int i = 0; i < inputs.length; i++) {
                add(rules, (easy ? 334 : 319) + i, List.of(form(inputs[i], counts[i])),
                    form(outputs[i], i == 5 ? 2 : 1), selectors[i], easy, i < 11, ticks[i]);
            }
            add(rules, easy ? 360 : 350, List.of(form("plate_curved", 4), form("ring", 1)),
                form("rotor", 1), 0, easy, false, 64);
            String[] plates = {"plate", "plate_double", "plate_quadruple", "plate_dense"};
            String[] casings = {"casing_machine", "casing_machine_double", "casing_machine_quadruple", "casing_machine_dense"};
            long[] casingTicks = {128,224,416,896};
            for (int rod = 0; rod < 2; rod++) {
                for (int plate = 0; plate < plates.length; plate++) {
                    add(rules, (easy ? 361 : 351) + rod * 4 + plate,
                        List.of(form(plates[plate], 6), form(rod == 0 ? "stick_long" : "stick", rod == 0 ? 2 : 4)),
                        form(casings[plate], 1), 0, easy, false, casingTicks[plate]);
                }
            }
        }
        return List.copyOf(rules);
    }
    private static FormAmount form(String path, long count) {
        return new FormAmount(path, RuleMaterialProfiles.formAmount(path), count);
    }
    private static void add(List<SourceRule> rules, int line, List<FormAmount> inputs, FormAmount output,
                            int selector, boolean easy, boolean uncoated, long easyTicks) {
        String condition = "new And(ANTIMATTER.NOT, FLAMMABLE.NOT, SMITHABLE, tEasyHeatable"
            + (easy ? "" : ".NOT") + (uncoated ? ", COATED.NOT" : "") + ")";
        var template = new PrefixRecipeRule(RecipeId.gt6Modern("forming/handlers_" + line),
            RecipeMapId.parse("gt6modern:welder"), inputs, List.of(output), List.of(), List.of(), List.of(),
            List.of(), List.of(), easy ? easyTicks : 0, easy ? 0 : 64,
            new EnergyRequirement(EnergyTypeId.gt6Modern("light"), 16), false, false,
            PrefixRecipeRule.Transform.IDENTITY, material -> !material.hasProperty("ANTIMATTER")
                && !material.hasProperty("FLAMMABLE") && material.hasProperty("SMITHABLE")
                && material.hasProperty("FURNACE") == easy && (!uncoated || !material.hasProperty("COATED")));
        rules.add(new SourceRule(new AnvilRuleDefinitions.SourceRule(line, "RM.Welder.add", condition, template), selector));
    }
}

