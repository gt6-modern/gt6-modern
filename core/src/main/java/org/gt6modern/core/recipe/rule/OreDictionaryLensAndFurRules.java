// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.Function;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** The four white-lens callbacks and single fur callback from the pinned OreDict loader. */
public final class OreDictionaryLensAndFurRules {
    public static final String SOURCE_PATH = "src/main/java/gregtech/loaders/c/Loader_Recipes_OreDict.java";
    public record Emission(int sourceLine, String eventId, UniversalProcessingRecipe recipe) {}
    private OreDictionaryLensAndFurRules() {}

    /**
     * Installs source listeners; the consumer collects candidates for the owner's atomic publication.
     * Required item keys: minecraft:stone, minecraft:chiseled_stone_bricks, minecraft:leather,
     * IL.Module_Stone_Generator, IL.Module_Basalt_Generator, IL.Module_Blackstone_Generator,
     * and IL.Shape_Slicer_Flat. Module IDs are owned random-tools 6000/6001/6002;
     * the flat slicer is owned technological item 10901.
     * Optional keys IL.NeLi_Basalt_Polished / IL.NePl_Basalt_Polished and
     * IL.NeLi_Blackstone_Bricks / IL.NePl_Blackstone_Bricks retain that precedence,
     * each finally requiring gt6modern:basalt_bricks when neither optional item exists.
     * Resolvers supply actual identities and component state; recipe quantities come from the source.
     */
    public static void install(OreDictionaryRuleRegistry registry,
            Function<String, Optional<RecipeItemStack>> items,
            Function<RecipeMapId, EnergyTypeId> energyTypes, Consumer<Emission> output) {
        registry.listen(SOURCE_PATH + ":74", List.of("craftingLensWhite"), event -> {
            var lens = ingredient(event.stack(), 0);
            var chiseled = required(items, "minecraft:chiseled_stone_bricks");
            emit(75, "laser_engraver", 64, event,
                List.of(ingredient(required(items, "minecraft:stone"), 1), lens), chiseled, energyTypes, output);
            emit(76, "laser_engraver", 128, event,
                List.of(ingredient(required(items, "IL.Module_Stone_Generator"), 0), lens), chiseled, energyTypes, output);
            emit(77, "laser_engraver", 128, event,
                List.of(ingredient(required(items, "IL.Module_Basalt_Generator"), 0), lens),
                fallback(items, "IL.NeLi_Basalt_Polished", "IL.NePl_Basalt_Polished"), energyTypes, output);
            emit(78, "laser_engraver", 128, event,
                List.of(ingredient(required(items, "IL.Module_Blackstone_Generator"), 0), lens),
                fallback(items, "IL.NeLi_Blackstone_Bricks", "IL.NePl_Blackstone_Bricks"), energyTypes, output);
        });
        registry.listen(SOURCE_PATH + ":98", List.of("craftingFur"), event ->
            emit(99, "slicer", 16, event,
                List.of(ingredient(event.stack(), event.stack().itemCount()),
                    ingredient(required(items, "IL.Shape_Slicer_Flat"), 0)),
                required(items, "minecraft:leather"), energyTypes, output));
    }

    private static RecipeItemStack required(Function<String, Optional<RecipeItemStack>> items, String key) {
        return items.apply(key).orElseThrow(() -> new IllegalStateException("Missing OreDict recipe item: " + key));
    }

    private static RecipeItemStack fallback(Function<String, Optional<RecipeItemStack>> items,
            String primary, String secondary) {
        return items.apply(primary).or(() -> items.apply(secondary))
            .orElseGet(() -> required(items, "gt6modern:basalt_bricks"));
    }

    private static RecipeIngredient ingredient(RecipeItemStack stack, long count) {
        var identity = new TreeMap<>(stack.components());
        // Only the explicit projection of legacy NBT is exemptible; modern components remain strict.
        var legacyNbt = Optional.ofNullable(identity.remove(NamespacedId.parse("minecraft:custom_data")));
        return new RecipeIngredient(new RecipeItemSelector.Item(stack.itemId(), identity, legacyNbt), count);
    }

    private static void emit(int sourceLine, String mapPath, long ticks,
            OreDictionaryRuleRegistry.Registration event, List<RecipeIngredient> inputs, RecipeItemStack result,
            Function<RecipeMapId, EnergyTypeId> energyTypes, Consumer<Emission> output) {
        var map = RecipeMapId.gt6Modern(mapPath);
        String eventIdentity = HexFormat.of().formatHex(event.eventId().getBytes(StandardCharsets.UTF_8));
        boolean noNbtChecks = inputs.stream()
            .allMatch(input -> ((RecipeItemSelector.Item) input.selector()).legacyNbt().isEmpty());
        var oneResult = new RecipeItemStack(result.itemId(), 1, result.tags(), result.components(),
            result.componentPatch(), result.materialForm());
        var recipe = new UniversalProcessingRecipe(
            RecipeId.gt6Modern("oredict/lens_fur/" + sourceLine + "/" + eventIdentity), map,
            inputs, List.of(oneResult), List.of(10000), List.of(), List.of(), ticks,
            new EnergyRequirement(energyTypes.apply(map), 16), 0, new RecipeFlags(false, noNbtChecks, true));
        output.accept(new Emission(sourceLine, event.eventId(), recipe));
    }
}
