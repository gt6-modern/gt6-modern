// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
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

/**
 * Source {@code MultiItemFood.java L251-270}: centrifuge processing for the twenty
 * GT6 comb items ({@code gt6modern:comb_<id>} from {@code BumbleComb}). Behavioral port
 * of the legacy {@code RM.Centrifuge.addRecipe1(T, 16, 64, ...)} table: EU/t 16,
 * duration 64 ticks, kinetic rotation energy.
 *
 * <p>Legacy chance indices align to the trailing item output varargs only
 * ({@code Recipe.java:749-769}); trailing chance entries with no matching output are
 * ignored by the legacy loop. The sandy comb row therefore keeps its single sand output
 * at index 0 = 10000 (guaranteed) even though the source literal lists a second 1000.</p>
 *
 * <p>Clean-install boundaries preserved at output level, following the F05 precedent for
 * Food L536/L537: Forestry/EtFu output-only addon items (FR_Propolis in the honey comb;
 * FR_Propolis_Pulsating and EtFu_Chorus_Fruit in the end comb) are absent clean-install
 * in legacy {@code IL.get} and are omitted. The legacy replacement fallbacks that do
 * exist clean-install are kept: jungle comb keeps {@code minecraft:string}
 * (FR_Propolis_Silky fallback), sticky comb keeps the GT rubber resin item
 * {@code gt6modern:standalone_multi_item_food_12050} (FR_Propolis_Sticky -> IC2_Resin ->
 * IL.Resin fallback), and the amnesic comb keeps {@code gt6modern:lubricant}
 * ({@code FL.lube}: missing "rc lubricant" falls back to "lubricant").</p>
 *
 * <p>Legacy {@code OM.dust} form fallbacks: bone dust is disabled in legacy
 * ({@code OP.java:601}) so {@code OM.dust(MT.Bone)} yields 4x dust_small
 * ({@code OM.java:460-466}); blaze dust_tiny is disabled ({@code OP.java:602}) so
 * {@code OM.dust(MT.Blaze, U9)} yields 8x dust_div72, and blaze sticks are disabled
 * ({@code OP.java:604}) so the pyro comb has no stick output. Those catalog forms are
 * resolved directly, never through vanilla provider aliases (bone+dust ->
 * minecraft:bone_meal, blaze+dust_tiny -> minecraft:blaze_powder).</p>
 */
public final class CombProcessingRuleCatalog {
    private static final String LEGACY_FILE =
        "legacy-reference/src/main/java/gregtech/items/MultiItemFood.java";
    private static final String LEGACY_SYMBOL = "RM.Centrifuge.addRecipe1";
    private static final long DURATION_TICKS = 64;
    private static final long EU_PER_TICK = 16;

    private CombProcessingRuleCatalog() {}

    private record FluidOut(String id, long mb) {}

    private record ItemOut(String kind, String ref, String form, long count, int chance) {}

    private record Row(String comb, int line, List<FluidOut> fluids, List<ItemOut> outputs) {}

    private static FluidOut fluid(String id, long mb) {
        return new FluidOut(id, mb);
    }

    private static ItemOut form(String material, String form, long count, int chance) {
        return new ItemOut("form", material, form, count, chance);
    }

    private static ItemOut item(String id, long count, int chance) {
        return new ItemOut("item", id, null, count, chance);
    }

    private static Row row(String comb, int line, List<FluidOut> fluids, ItemOut... outputs) {
        return new Row(comb, line, fluids, List.of(outputs));
    }

    private static final List<Row> ROWS = List.of(
        row("honey", 251, List.of(fluid("gt6modern:for_honey", 100)),
            form("wax_bee", "dust", 1, 10000)),
        row("water", 252, List.of(fluid("minecraft:water", 1000)),
            form("wax_bee", "dust", 1, 10000)),
        row("magic", 253, List.of(fluid("gt6modern:potion_ambrosia", 100)),
            form("wax_magic", "dust", 1, 10000)),
        row("nether", 254, List.of(fluid("gt6modern:blaze", 144)),
            form("wax_refractory", "dust", 1, 10000)),
        row("end", 255, List.of(fluid("gt6modern:dragonbreath", 125)),
            form("endstone", "dust", 1, 10000)),
        row("rock", 256, List.of(fluid("gt6modern:concrete", 144)),
            form("stone", "dust", 1, 10000)),
        row("jungle", 257, List.of(fluid("gt6modern:molten_chocolate", 144)),
            form("cocoa", "dust", 1, 10000), item("minecraft:string", 1, 1000)),
        row("frozen", 258, List.of(fluid("gt6modern:ice", 1000)),
            form("ice", "dust", 1, 10000)),
        row("shroom", 259, List.of(fluid("gt6modern:mushroomsoup", 1000)),
            item("minecraft:red_mushroom_block", 1, 6000),
            item("minecraft:brown_mushroom_block", 1, 6000)),
        row("sandy", 260, List.of(fluid("gt6modern:cactuswater", 100)),
            item("minecraft:sand", 1, 10000)),
        row("clay", 261, List.of(fluid("gt6modern:concrete", 144)),
            form("clay", "dust", 1, 2000), form("clay_brown", "dust", 1, 2000),
            form("clay_red", "dust", 1, 2000), form("bentonite", "dust", 1, 2000),
            form("palygorskite", "dust", 1, 2000), form("kaolinite", "dust", 1, 2000)),
        row("sticky", 262, List.of(fluid("gt6modern:latex", 144)),
            form("wax_bee", "dust", 1, 10000),
            item("gt6modern:standalone_multi_item_food_12050", 1, 3000)),
        row("royal", 263,
            List.of(fluid("gt6modern:for_honey", 50), fluid("gt6modern:royaljelly", 10)),
            form("wax_bee", "dust", 1, 10000)),
        row("soul", 264, List.of(fluid("gt6modern:soulsandoil", 50)),
            form("wax_soulful", "dust", 1, 10000), form("soulsand", "dust", 1, 9000)),
        row("amnesic", 265, List.of(fluid("gt6modern:lubricant", 1000)),
            form("wax_amnesic", "dust", 1, 10000)),
        row("military", 266, List.of(fluid("gt6modern:potion_damage", 50)),
            form("bone", "dust_small", 4, 10000), item("minecraft:bone", 1, 500),
            item("minecraft:rotten_flesh", 1, 500), item("minecraft:spider_eye", 1, 250)),
        row("pyro", 267, List.of(fluid("gt6modern:blaze", 72)),
            form("blaze", "dust_div72", 8, 10000)),
        row("cryo", 268, List.of(fluid("gt6modern:ice", 500)),
            form("blizz", "dust_tiny", 1, 10000), form("blizz", "stick", 1, 1000)),
        row("aero", 269, List.of(fluid("gt6modern:dragonbreath", 50)),
            form("blitz", "dust_tiny", 1, 10000), form("blitz", "stick", 1, 500),
            form("breeze", "stick", 1, 500)),
        row("tera", 270, List.of(fluid("gt6modern:concrete", 144)),
            form("basalz", "dust_tiny", 1, 10000), form("basalz", "stick", 1, 1000))
    );

    private static final List<UniversalProcessingRecipe> RECIPES;
    private static final Map<RecipeId, FoodRecipeSource> SOURCES = new LinkedHashMap<>();

    static {
        var recipes = new ArrayList<UniversalProcessingRecipe>();
        for (Row row : ROWS) {
            List<RecipeItemStack> outputs = new ArrayList<>();
            List<Integer> chances = new ArrayList<>();
            boolean resolvable = true;
            for (ItemOut out : row.outputs()) {
                Optional<RecipeItemStack> stack = out.kind().equals("form")
                    ? FoodMaterialItems.resolve(MaterialId.gt6Modern(out.ref()), out.form(), out.count())
                    : Optional.of(plainItem(out.ref(), out.count()));
                if (stack.isEmpty()) {
                    resolvable = false;
                    break;
                }
                outputs.add(stack.orElseThrow());
                chances.add(out.chance());
            }
            if (!resolvable) continue;
            List<FluidVolume> fluidOutputs = new ArrayList<>();
            for (FluidOut outFluid : row.fluids()) {
                fluidOutputs.add(new FluidVolume(FluidId.parse(outFluid.id()), outFluid.mb()));
            }
            RecipeId id = RecipeId.gt6Modern("centrifuge/f05_comb_" + row.comb());
            recipes.add(new UniversalProcessingRecipe(id, StarterRecipeMaps.CENTRIFUGE,
                List.of(new RecipeIngredient(new RecipeItemSelector.Item(
                    NamespacedId.parse("gt6modern:comb_" + row.comb()), Map.of()), 1)),
                outputs, chances, List.of(), fluidOutputs, DURATION_TICKS,
                new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION, EU_PER_TICK),
                0, new RecipeFlags(false, true, true)));
            SOURCES.put(id, new FoodRecipeSource(
                "source/MultiItemFood.java#L" + row.line() + "#" + LEGACY_SYMBOL,
                LEGACY_FILE, Integer.toString(row.line()), LEGACY_SYMBOL,
                FoodRecipeSource.PINNED_COMMIT));
        }
        RECIPES = List.copyOf(recipes);
    }

    public static List<UniversalProcessingRecipe> all() {
        return RECIPES;
    }

    public static Map<RecipeId, FoodRecipeSource> sources() {
        return java.util.Collections.unmodifiableMap(SOURCES);
    }

    private static RecipeItemStack plainItem(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
