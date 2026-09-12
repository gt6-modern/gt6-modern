// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.LongFunction;
import java.util.function.Predicate;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Tar callback family from the pinned OreDict loader lines 101-108. */
public final class OreDictionaryTarRules {
    public static final String SOURCE_PATH =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_OreDict.java";
    public record Emission(int sourceLine, String eventId, UniversalProcessingRecipe recipe) {}
    private OreDictionaryTarRules() {}

    public static void install(OreDictionaryRuleRegistry registry,
            Predicate<RecipeItemStack> ingredable,
            Function<String, Optional<RecipeItemStack>> items,
            BiFunction<Long, Long, List<FluidVolume>> waters,
            LongFunction<FluidVolume> glue,
            Function<RecipeMapId, EnergyTypeId> energyTypes,
            Consumer<Emission> output) {
        registry.listen(SOURCE_PATH + ":101", List.of("itemTar"), event -> {
            if (!ingredable.test(event.stack())) return;
            var tar = ingredient(event.stack(), event.stack().itemCount());
            emit(103, event, "laminator",
                List.of(tar, ingredient(required(items, "minecraft:piston"), 1)),
                List.of(withCount(required(items, "minecraft:sticky_piston"), 1)),
                List.of(), List.of(), 0, energyTypes, output);
            for (var water : List.copyOf(waters.apply(250L, 200L))) {
                emit(105, event, "mixer", List.of(tar), List.of(), List.of(water),
                    List.of(glue.apply(250)), 0, energyTypes, output);
            }
            emit(107, event, "loom",
                List.of(tar, ingredient(required(items, "OP.plantGtFiber.first"), 4)),
                List.of(withCount(required(items, "minecraft:lead"), 2)),
                List.of(), List.of(), 3, energyTypes, output);
            emit(108, event, "loom",
                List.of(tar, ingredient(required(items, "minecraft:string"), 4)),
                List.of(withCount(required(items, "minecraft:lead"), 2)),
                List.of(), List.of(), 3, energyTypes, output);
        });
    }

    private static RecipeItemStack required(
            Function<String, Optional<RecipeItemStack>> items, String key) {
        return items.apply(key).orElseThrow(
            () -> new IllegalStateException("Missing OreDict tar recipe item: " + key));
    }

    private static RecipeItemStack withCount(RecipeItemStack stack, long count) {
        return new RecipeItemStack(stack.itemId(), count, stack.tags(), stack.components(),
            stack.componentPatch(), stack.materialForm());
    }

    private static RecipeIngredient ingredient(RecipeItemStack stack, long count) {
        var identity = new TreeMap<>(stack.components());
        var legacyNbt = Optional.ofNullable(
            identity.remove(NamespacedId.parse("minecraft:custom_data")));
        return new RecipeIngredient(
            new RecipeItemSelector.Item(stack.itemId(), identity, legacyNbt), count);
    }

    private static void emit(int sourceLine, OreDictionaryRuleRegistry.Registration event,
            String mapPath, List<RecipeIngredient> inputs, List<RecipeItemStack> outputs,
            List<FluidVolume> fluidInputs, List<FluidVolume> fluidOutputs, int selector,
            Function<RecipeMapId, EnergyTypeId> energyTypes, Consumer<Emission> output) {
        var map = RecipeMapId.gt6Modern(mapPath);
        String eventIdentity = HexFormat.of().formatHex(
            event.eventId().getBytes(StandardCharsets.UTF_8));
        String suffix = sourceLine == 105
            ? "/" + fluidInputs.getFirst().fluidId().toString().replace(':', '/') : "";
        boolean noNbtChecks = inputs.stream().allMatch(input ->
            !(input.selector() instanceof RecipeItemSelector.Item item)
                || item.legacyNbt().isEmpty());
        var recipe = new UniversalProcessingRecipe(
            RecipeId.gt6Modern("oredict/tar/" + sourceLine + suffix + "/" + eventIdentity),
            map, inputs, outputs, null, fluidInputs, fluidOutputs, 16,
            new EnergyRequirement(energyTypes.apply(map), 16), 0,
            new RecipeFlags(false, noNbtChecks, true), selector);
        output.accept(new Emission(sourceLine, event.eventId(), recipe));
    }
}
