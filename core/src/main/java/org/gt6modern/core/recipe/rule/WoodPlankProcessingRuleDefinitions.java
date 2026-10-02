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

/** Machine rules for the modern-owned PlankEntry identities in Woods209-272. */
public final class WoodPlankProcessingRuleDefinitions {
    private static final NamespacedId MATERIAL = NamespacedId.parse("gt6modern:material_id");
    private static final NamespacedId BLOCK_STATE = NamespacedId.parse("minecraft:block_state");
    private static final CompleteFluidCatalog FLUIDS = CompleteFluidCatalog.loadDefault();
    private static final List<UniversalProcessingRecipe> RULES = definitions();

    private WoodPlankProcessingRuleDefinitions() {}

    public static List<UniversalProcessingRecipe> all() {
        return RULES;
    }

    private static List<UniversalProcessingRecipe> definitions() {
        var result = new ArrayList<UniversalProcessingRecipe>();
        for (var plank : planks()) {
            var one = item(plank.item(), plank.variant(), 1);
            result.add(recipe(215, plank, StarterRecipeMaps.INJECTOR,
                item(plank.item(), plank.variant(), 9),
                List.of(form("rock_gt", "petrified_wood", 4)),
                List.of(new FluidVolume(requireFluid("potion.mineralwater"), 1000)), 128, "injector"));
            if (plank.stickKind() != StickKind.NONE) {
                RecipeItemStack stick = plank.stickKind() == StickKind.VANILLA
                    ? exact("minecraft:stick", 2) : form("stick", plank.material(), 2);
                result.add(recipe(241, plank, StarterRecipeMaps.LATHE, one, List.of(stick), List.of(), 16, "lathe"));
            }
            addSawing(result, plank, one);
        }
        return List.copyOf(result);
    }

    private static void addSawing(List<UniversalProcessingRecipe> result, PlankSpec plank, RecipeItemStack input) {
        var fluids = List.of(
            new SawFluid(org.gt6modern.core.fluid.StarterFluids.WATER, 12, 288),
            new SawFluid(requireFluid("spectral_dew"), 12, 288),
            new SawFluid(requireFluid("potion.mineralwater"), 12, 288),
            new SawFluid(requireFluid("ic2distilledwater"), 9, 216),
            new SawFluid(requireFluid("lubricant"), 3, 72));
        for (var fluid : fluids) {
            result.add(recipe(271, plank, StarterRecipeMaps.CUTTER, input,
                List.of(item(plank.slab(), plank.variant(), 2)),
                List.of(new FluidVolume(fluid.id(), fluid.amount())), fluid.duration(),
                "sawing_" + fluid.id().value().path()));
        }
    }

    private static UniversalProcessingRecipe recipe(int line, PlankSpec plank, RecipeMapId map,
                                                     RecipeItemStack input, List<RecipeItemStack> outputs,
                                                     List<FluidVolume> fluids, long duration, String branch) {
        return new UniversalProcessingRecipe(RecipeId.gt6Modern(
            "forming/woods/source_%04d/%s/variant_%d/%s".formatted(line,
                NamespacedId.parse(plank.item()).path(), plank.variant(), branch)), map,
            List.of(ingredient(input)), outputs, null, fluids, List.of(), duration,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), 0, RecipeFlags.LEGACY_DEFAULTS);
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

    private static RecipeItemStack item(String id, int variant, long count) {
        var item = NamespacedId.parse(id);
        if (item.namespace().equals("minecraft") || item.path().startsWith("planks2")) return exact(id, count);
        var components = Map.of(BLOCK_STATE, "{\"variant\":\"" + variant + "\"}");
        return new RecipeItemStack(item, count, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }

    private static FluidId requireFluid(String sourceName) {
        return FLUIDS.resolveLegacyName(sourceName).orElseThrow(
            () -> new IllegalArgumentException("Missing source Woods fluid " + sourceName)).id();
    }

    private static String material(String symbol) {
        return MaterialCatalog.loadDefault().resolveLegacySymbol(symbol).orElseThrow().id().value().path();
    }

    private static List<PlankSpec> planks() {
        var result = new ArrayList<PlankSpec>();
        result.add(vanilla("oak", "MT.WOODS.Oak"));
        result.add(vanilla("spruce", "MT.WOODS.Spruce"));
        result.add(vanilla("birch", "MT.WOODS.Birch"));
        result.add(vanilla("jungle", "MT.WOODS.Jungle"));
        result.add(vanilla("acacia", "MT.WOODS.Acacia"));
        result.add(vanilla("dark_oak", "MT.WOODS.DarkOak"));
        var internal = List.of(
            new InternalPlank("planks", 0, "MT.WoodRubber", StickKind.MATERIAL),
            new InternalPlank("planks", 1, "MT.WOODS.Maple", StickKind.MATERIAL),
            new InternalPlank("planks", 2, "MT.WOODS.Willow", StickKind.MATERIAL),
            new InternalPlank("planks", 3, "MT.WOODS.BlueMahoe", StickKind.MATERIAL),
            new InternalPlank("planks", 4, "MT.WOODS.Hazel", StickKind.MATERIAL),
            new InternalPlank("planks", 5, "MT.WOODS.Cinnamon", StickKind.MATERIAL),
            new InternalPlank("planks", 6, "MT.WOODS.Coconut", StickKind.MATERIAL),
            new InternalPlank("planks", 7, "MT.WOODS.Rainbowood", StickKind.MATERIAL),
            new InternalPlank("planks", 8, "MT.WOODS.Compressed", StickKind.NONE),
            new InternalPlank("planks", 9, "MT.Wood", StickKind.VANILLA),
            new InternalPlank("planks", 10, "MT.WoodTreated", StickKind.VANILLA),
            new InternalPlank("planks", 11, "MT.Wood", StickKind.VANILLA),
            new InternalPlank("planks", 12, "MT.WOODS.Dead", StickKind.MATERIAL),
            new InternalPlank("planks", 13, "MT.WOODS.Rotten", StickKind.MATERIAL),
            new InternalPlank("planks", 14, "MT.WOODS.Mossy", StickKind.MATERIAL),
            new InternalPlank("planks", 15, "MT.WOODS.Frozen", StickKind.MATERIAL),
            new InternalPlank("planks2", 0, "MT.WOODS.BlueSpruce", StickKind.MATERIAL));
        for (var entry : internal) {
            String material = material(entry.materialSymbol());
            result.add(new PlankSpec("gt6modern:" + entry.family(), "gt6modern:" + entry.family() + "_slab",
                entry.variant(), material, entry.stickKind()));
            result.add(new PlankSpec("gt6modern:" + entry.family() + "_fireproof",
                "gt6modern:" + entry.family() + "_fireproof_slab", entry.variant(), material, entry.stickKind()));
        }
        return List.copyOf(result);
    }

    private static PlankSpec vanilla(String path, String material) {
        return new PlankSpec("minecraft:" + path + "_planks", "minecraft:" + path + "_slab", 0,
            material(material), StickKind.MATERIAL);
    }

    private enum StickKind { NONE, VANILLA, MATERIAL }
    private record InternalPlank(String family, int variant, String materialSymbol, StickKind stickKind) {}
    private record PlankSpec(String item, String slab, int variant, String material, StickKind stickKind) {}
    private record SawFluid(FluidId id, long amount, long duration) {}
}
