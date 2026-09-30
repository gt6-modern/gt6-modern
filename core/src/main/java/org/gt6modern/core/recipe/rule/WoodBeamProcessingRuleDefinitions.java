// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Machine recipes projected from every modern-owned entry in Woods189-201. */
public final class WoodBeamProcessingRuleDefinitions {
    private static final NamespacedId MATERIAL = NamespacedId.parse("gt6modern:material_id");
    private static final NamespacedId BLOCK_STATE = NamespacedId.parse("minecraft:block_state");
    private static final CompleteFluidCatalog FLUIDS = CompleteFluidCatalog.loadDefault();
    private static final RecipeMapId LATHE = RecipeMapId.gt6Modern("lathe");
    private static final RecipeMapId COKE_OVEN = RecipeMapId.gt6Modern("coke_oven");
    private static final List<UniversalProcessingRecipe> RULES = definitions();

    private WoodBeamProcessingRuleDefinitions() {}

    public static List<UniversalProcessingRecipe> all() {
        return RULES;
    }

    private static List<UniversalProcessingRecipe> definitions() {
        var result = new ArrayList<UniversalProcessingRecipe>();
        for (var beam : beams()) {
            for (boolean fireproof : List.of(false, true)) {
                var entry = fireproof && beam.family().equals("beam_2") && beam.variant() == 2
                    ? fireproofRubberSlot() : beam;
                String beamItem = entry.family() + (fireproof ? "_fireproof" : "");
                String plankItem = entry.plankFamily() + (fireproof && entry.customPlank() ? "_fireproof" : "");
                var input = palette(beamItem, entry.variant(), 1);
                var outputs = List.of(palette(plankItem, entry.plankVariant(), entry.plankCountBuzz()),
                    form("dust", entry.material(), 1));
                addSawing(result, input, outputs, beamItem, entry.variant());
                result.add(recipe(193, beamItem, entry.variant(), LATHE, input,
                    List.of(form("stick_long", entry.material(), entry.stickCountLathe()),
                        form("dust", entry.material(), 1)), List.of(), List.of(), 80, 16, "lathe"));
                var charcoal = new ArrayList<RecipeItemStack>();
                for (int count = 0; count < entry.charcoalCount(); count++) {
                    charcoal.add(exact("minecraft:charcoal", 1));
                }
                result.add(recipe(197, beamItem, entry.variant(), COKE_OVEN, input, charcoal, List.of(),
                    entry.creosoteAmount() == 0 ? List.of() : List.of(new FluidVolume(
                        requireFluid("creosote"), entry.creosoteAmount())), 3600, 0, "coke_oven"));
            }
        }
        return List.copyOf(result);
    }

    private static void addSawing(List<UniversalProcessingRecipe> result, RecipeItemStack input,
                                  List<RecipeItemStack> outputs, String beam, int variant) {
        var fluids = List.of(
            new SawFluid(org.gt6modern.core.fluid.StarterFluids.WATER, 16, 512),
            new SawFluid(requireFluid("spectral_dew"), 16, 512),
            new SawFluid(requireFluid("potion.mineralwater"), 16, 512),
            new SawFluid(requireFluid("ic2distilledwater"), 12, 384),
            new SawFluid(requireFluid("lubricant"), 4, 128));
        for (var fluid : fluids) {
            result.add(recipe(192, beam, variant, StarterRecipeMaps.CUTTER, input, outputs,
                List.of(new FluidVolume(fluid.id(), fluid.amount())), List.of(), fluid.duration(), 16,
                "sawing_" + fluid.id().value().path()));
        }
    }

    private static UniversalProcessingRecipe recipe(int line, String beam, int variant, RecipeMapId map,
                                                     RecipeItemStack input, List<RecipeItemStack> outputs,
                                                     List<FluidVolume> fluidInputs, List<FluidVolume> fluidOutputs,
                                                     long duration, long energy, String branch) {
        return new UniversalProcessingRecipe(RecipeId.gt6Modern(
            "forming/woods/source_%04d/%s/variant_%d/%s".formatted(line, beam, variant, branch)), map,
            List.of(ingredient(input)), outputs, null, fluidInputs, fluidOutputs, duration,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, energy), 0, RecipeFlags.LEGACY_DEFAULTS);
    }

    private static RecipeIngredient ingredient(RecipeItemStack stack) {
        return new RecipeIngredient(new RecipeItemSelector.Item(stack.itemId(), stack.components()), stack.itemCount());
    }

    private static RecipeItemStack form(String form, String material, long count) {
        var components = Map.of(MATERIAL, "\"gt6modern:" + material + "\"");
        return new RecipeItemStack(MaterialFormKeys.formItemId(form), count, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }

    private static RecipeItemStack exact(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static RecipeItemStack palette(String item, int variant, long count) {
        NamespacedId id = NamespacedId.parse(item.contains(":") ? item : "gt6modern:" + item);
        if (id.namespace().equals("minecraft")) {
            return new RecipeItemStack(id, count, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        }
        boolean singleton = item.startsWith("planks2") || item.startsWith("beam_c");
        var components = singleton ? Map.<NamespacedId, String>of()
            : Map.of(BLOCK_STATE, "{\"variant\":\"" + variant + "\"}");
        return new RecipeItemStack(id, count, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }

    private static FluidId requireFluid(String sourceName) {
        return FLUIDS.resolveLegacyName(sourceName).orElseThrow(
            () -> new IllegalArgumentException("Missing source Woods fluid " + sourceName)).id();
    }

    private static String material(String sourceSymbol) {
        MaterialId id = MaterialCatalog.loadDefault().resolveLegacySymbol(sourceSymbol).orElseThrow().id();
        return id.value().path();
    }

    private static List<BeamSpec> beams() {
        return List.of(
            vanilla("beam_1", 0, "oak", "MT.WOODS.Oak"),
            vanilla("beam_1", 1, "spruce", "MT.WOODS.Spruce"),
            vanilla("beam_1", 2, "birch", "MT.WOODS.Birch"),
            vanilla("beam_1", 3, "jungle", "MT.WOODS.Jungle"),
            vanilla("beam_2", 0, "acacia", "MT.WOODS.Acacia"),
            vanilla("beam_2", 1, "dark_oak", "MT.WOODS.DarkOak"),
            new BeamSpec("beam_2", 2, "minecraft:jungle_planks", 0, false, material("MT.WoodRubber"), 5, 2, 1, 300),
            custom("beam_2", 3, "planks", 9, "MT.Wood", 7, 5, 1, 200),
            custom("beam_a", 0, "planks", 0, "MT.WoodRubber", 7, 5, 1, 300),
            custom("beam_a", 1, "planks", 1, "MT.WOODS.Maple", 7, 5, 1, 350),
            custom("beam_a", 2, "planks", 2, "MT.WOODS.Willow", 7, 5, 2, 400),
            custom("beam_a", 3, "planks", 3, "MT.WOODS.BlueMahoe", 7, 5, 1, 200),
            custom("beam_b", 0, "planks", 4, "MT.WOODS.Hazel", 7, 5, 1, 200),
            custom("beam_b", 1, "planks", 5, "MT.WOODS.Cinnamon", 7, 5, 1, 200),
            custom("beam_b", 2, "planks", 6, "MT.WOODS.Coconut", 7, 5, 1, 200),
            custom("beam_b", 3, "planks", 7, "MT.WOODS.Rainbowood", 7, 5, 1, 400),
            custom("beam_c", 0, "planks2", 0, "MT.WOODS.BlueSpruce", 7, 5, 1, 200));
    }

    private static BeamSpec fireproofRubberSlot() {
        // LoaderWoodDictionary176 uses the short constructor with the Jungle plank entry;
        // unlike normal line175, it does not carry the explicit Rubber material/stick override.
        return new BeamSpec("beam_2", 2, "minecraft:jungle_planks", 0, false,
            material("MT.WOODS.Jungle"), 5, 5, 1, 300);
    }

    private static BeamSpec vanilla(String family, int variant, String plank, String material) {
        return new BeamSpec(family, variant, "minecraft:" + plank + "_planks", 0, false,
            material(material), 7, 5, 1, 200);
    }

    private static BeamSpec custom(String family, int variant, String plankFamily, int plankVariant,
                                   String material, int plankCount, int stickCount,
                                   int charcoal, int creosote) {
        return new BeamSpec(family, variant, plankFamily, plankVariant, true, material(material),
            plankCount, stickCount, charcoal, creosote);
    }

    private record BeamSpec(String family, int variant, String plankFamily, int plankVariant,
                            boolean customPlank, String material, int plankCountBuzz,
                            int stickCountLathe, int charcoalCount, int creosoteAmount) {}
    private record SawFluid(FluidId id, long amount, long duration) {}
}

