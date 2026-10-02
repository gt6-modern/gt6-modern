// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Owned beam fireproofing calls from Loader_Recipes_Woods47-84. */
public final class WoodBeamFireproofingRuleDefinitions {
    private static final NamespacedId MATERIAL = NamespacedId.parse("gt6modern:material_id");
    private static final NamespacedId BLOCK_STATE = NamespacedId.parse("minecraft:block_state");
    private static final RecipeMapId LAMINATOR = RecipeMapId.gt6Modern("laminator");
    private static final RecipeMapId BATH = RecipeMapId.gt6Modern("bath");
    private static final FluidId LONG_FIRE_RESISTANCE = FluidId.parse("gt6modern:potion_fireresistance_long");
    private static final List<UniversalProcessingRecipe> RULES = definitions();

    private WoodBeamFireproofingRuleDefinitions() {}

    public static List<UniversalProcessingRecipe> all() {
        return RULES;
    }

    private static List<UniversalProcessingRecipe> definitions() {
        var result = new ArrayList<UniversalProcessingRecipe>();
        String[] beams = {"beam_1", "beam_2", "beam_3", "beam_a", "beam_b", "beam_c"};
        for (int beam = 0; beam < beams.length; beam++) {
            int variants = beam == 5 ? 1 : 4; // BeamC has only the approved BlueSpruce identity.
            for (int variant = 0; variant < variants; variant++) {
                addLaminator(result, 53 + beam, beams[beam], variant, "plate", 6);
                addLaminator(result, 66 + beam, beams[beam], variant, "foil", 24);
                addBath(result, 77 + beam, beams[beam], variant);
            }
        }
        return List.copyOf(result);
    }

    private static void addLaminator(List<UniversalProcessingRecipe> result, int line, String beam,
                                     int variant, String waxForm, long waxCount) {
        var wax = form(waxForm, "wax_refractory", waxCount);
        result.add(new UniversalProcessingRecipe(id(line, beam, variant), LAMINATOR,
            List.of(ingredient(wax), ingredient(palette(beam, variant, 1))),
            List.of(palette(beam + "_fireproof", variant, 1)), null, List.of(), List.of(), 192,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), 0, RecipeFlags.LEGACY_DEFAULTS));
    }

    private static void addBath(List<UniversalProcessingRecipe> result, int line, String beam, int variant) {
        result.add(new UniversalProcessingRecipe(id(line, beam, variant), BATH,
            List.of(ingredient(palette(beam, variant, 1))),
            List.of(palette(beam + "_fireproof", variant, 1)), null,
            List.of(new FluidVolume(LONG_FIRE_RESISTANCE, 100)), List.of(), 192,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 0), 0, RecipeFlags.LEGACY_DEFAULTS));
    }

    private static RecipeId id(int line, String beam, int variant) {
        return RecipeId.gt6Modern("forming/woods/source_%04d/%s/variant_%d".formatted(line, beam, variant));
    }

    private static RecipeIngredient ingredient(RecipeItemStack stack) {
        return new RecipeIngredient(new RecipeItemSelector.Item(stack.itemId(), stack.components()), stack.itemCount());
    }

    private static RecipeItemStack form(String form, String material, long count) {
        var components = Map.of(MATERIAL, "\"gt6modern:" + material + "\"");
        return new RecipeItemStack(MaterialFormKeys.formItemId(form), count, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }

    private static RecipeItemStack palette(String item, int variant, long count) {
        var components = Map.of(BLOCK_STATE, "{\"variant\":\"" + variant + "\"}");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:" + item), count, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }
}

