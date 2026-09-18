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

/** Slimeball and jellyfish callbacks from the pinned OreDict loader lines 110-165. */
public final class OreDictionarySlimeballRules {
    public static final String SOURCE_PATH =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_OreDict.java";
    public record Emission(int sourceLine, String eventId, UniversalProcessingRecipe recipe) {}
    public record Generify(int sourceLine, String eventId, RecipeItemStack source,
        RecipeItemStack target) {}
    private OreDictionarySlimeballRules() {}

    public static void install(OreDictionaryRuleRegistry registry,
            Predicate<RecipeItemStack> ingredable, Predicate<RecipeItemStack> isTar,
            Predicate<RecipeItemStack> laterExcluded,
            Function<String, Optional<RecipeItemStack>> items,
            BiFunction<Long, Long, List<FluidVolume>> waters,
            BiFunction<String, Long, FluidVolume> fluids,
            Function<RecipeMapId, EnergyTypeId> energyTypes,
            Consumer<Generify> generify, Consumer<Emission> output) {
        registry.listen(SOURCE_PATH + ":110", List.of("slimeball"), event -> {
            if (isTar.test(event.stack()) || !ingredable.test(event.stack())) return;
            basic(event, items, energyTypes, output);
            if (laterExcluded.test(event.stack())) return;
            waterMixers(124, event, waters, fluids, energyTypes, output);
            emitFluid(125, event, "squeezer", 64, "slime_green", 250, fluids, energyTypes, output);
            emitFluid(126, event, "juicer", 64, "slime_green", 125, fluids, energyTypes, output);
            emit(127, event, "centrifuge", 64, List.of(ingredient(event.stack(), event.stack().itemCount())),
                List.of(), List.of(), List.of(fluids.apply("latex", 72L), fluids.apply("glue", 250L)),
                null, 0, energyTypes, output);
            emit(128, event, "drying", 128, List.of(ingredient(event.stack(), event.stack().itemCount())),
                optionalOutput(items, "MD.SC2.ItemSlimeRubber"), List.of(),
                List.of(fluids.apply("distilled_water", 50L)), null, 0, energyTypes, output);
        });
        colored(registry, "slimeballBlue", 130, "slime_blue", items, waters, fluids,
            energyTypes, generify, output);
        colored(registry, "slimeballPink", 139, "slime_pink", items, waters, fluids,
            energyTypes, generify, output);
        colored(registry, "slimeballSwet", 148, "slime_green", items, waters, fluids,
            energyTypes, generify, output);
        registry.listen(SOURCE_PATH + ":157", List.of("slimeballAnimal"), event -> {
            waterMixers(159, event, waters, fluids, energyTypes, output);
            emit(160, event, "centrifuge", 64,
                List.of(ingredient(event.stack(), event.stack().itemCount())), List.of(), List.of(),
                List.of(fluids.apply("glue", 250L)), null, 0, energyTypes, output);
        });
        registry.listen(SOURCE_PATH + ":162", List.of("foodJellyfishraw"), event -> {
            emit(163, event, "squeezer", 16,
                List.of(ingredient(event.stack(), event.stack().itemCount())),
                List.of(withCount(required(items, "minecraft:slime_ball"), 1)), List.of(), List.of(),
                List.of(9000), 0, energyTypes, output);
            emit(164, event, "juicer", 16,
                List.of(ingredient(event.stack(), event.stack().itemCount())),
                List.of(withCount(required(items, "minecraft:slime_ball"), 1)), List.of(), List.of(),
                List.of(7000), 0, energyTypes, output);
            emit(165, event, "centrifuge", 16,
                List.of(ingredient(event.stack(), event.stack().itemCount())), List.of(), List.of(),
                List.of(fluids.apply("glue", 500L)), null, 0, energyTypes, output);
        });
    }

    private static void basic(OreDictionaryRuleRegistry.Registration event,
            Function<String, Optional<RecipeItemStack>> items,
            Function<RecipeMapId, EnergyTypeId> energyTypes, Consumer<Emission> output) {
        emit(113, event, "mixer", 16,
            List.of(ingredient(event.stack(), event.stack().itemCount()),
                ingredient(required(items, "dust.blaze.u9"), 1)),
            List.of(withCount(required(items, "minecraft:magma_cream"), 1)),
            List.of(), List.of(), null, 0, energyTypes, output);
        emit(114, event, "mixer", 16,
            List.of(ingredient(event.stack(), 9), ingredient(required(items, "dust.blaze"), 1)),
            List.of(withCount(required(items, "minecraft:magma_cream"), 9)),
            List.of(), List.of(), null, 0, energyTypes, output);
        emit(116, event, "loom", 16,
            List.of(ingredient(event.stack(), event.stack().itemCount()),
                ingredient(required(items, "OP.plantGtFiber.first"), 4)),
            List.of(withCount(required(items, "minecraft:lead"), 2)),
            List.of(), List.of(), null, 3, energyTypes, output);
        emit(117, event, "loom", 16,
            List.of(ingredient(event.stack(), event.stack().itemCount()),
                ingredient(required(items, "minecraft:string"), 4)),
            List.of(withCount(required(items, "minecraft:lead"), 2)),
            List.of(), List.of(), null, 3, energyTypes, output);
        emit(119, event, "laminator", 16,
            List.of(ingredient(event.stack(), event.stack().itemCount()),
                ingredient(required(items, "minecraft:piston"), 1)),
            List.of(withCount(required(items, "minecraft:sticky_piston"), 1)),
            List.of(), List.of(), null, 0, energyTypes, output);
    }

    private static void colored(OreDictionaryRuleRegistry registry, String name, int listenerLine,
            String slimeFluid, Function<String, Optional<RecipeItemStack>> items,
            BiFunction<Long, Long, List<FluidVolume>> waters,
            BiFunction<String, Long, FluidVolume> fluids,
            Function<RecipeMapId, EnergyTypeId> energyTypes,
            Consumer<Generify> generify, Consumer<Emission> output) {
        int mixerLine = listenerLine + 2;
        registry.listen(SOURCE_PATH + ":" + listenerLine, List.of(name), event -> {
            waterMixers(mixerLine, event, waters, fluids, energyTypes, output);
            emitFluid(mixerLine + 1, event, "squeezer", 64, slimeFluid, 250,
                fluids, energyTypes, output);
            emitFluid(mixerLine + 2, event, "juicer", 64, slimeFluid, 125,
                fluids, energyTypes, output);
            emit(mixerLine + 3, event, "centrifuge", 64,
                List.of(ingredient(event.stack(), event.stack().itemCount())), List.of(), List.of(),
                List.of(fluids.apply("latex", 72L), fluids.apply("glue", 250L)),
                null, 0, energyTypes, output);
            emit(mixerLine + 4, event, "drying", 128,
                List.of(ingredient(event.stack(), event.stack().itemCount())),
                optionalOutput(items, "MD.SC2.ItemSlimeRubber"), List.of(),
                List.of(fluids.apply("distilled_water", 50L)), null, 0, energyTypes, output);
            generify.accept(new Generify(mixerLine + 5, event.eventId(), event.stack(),
                withCount(required(items, "minecraft:slime_ball"), 1)));
        });
    }

    private static void waterMixers(int line, OreDictionaryRuleRegistry.Registration event,
            BiFunction<Long, Long, List<FluidVolume>> waters,
            BiFunction<String, Long, FluidVolume> fluids,
            Function<RecipeMapId, EnergyTypeId> energyTypes, Consumer<Emission> output) {
        for (var water : List.copyOf(waters.apply(250L, 200L))) {
            emit(line, event, "mixer", 16,
                List.of(ingredient(event.stack(), event.stack().itemCount())), List.of(),
                List.of(water), List.of(fluids.apply("glue", 250L)), null, 0,
                energyTypes, output);
        }
    }

    private static void emitFluid(int line, OreDictionaryRuleRegistry.Registration event,
            String map, long ticks, String fluid, long amount,
            BiFunction<String, Long, FluidVolume> fluids,
            Function<RecipeMapId, EnergyTypeId> energyTypes, Consumer<Emission> output) {
        emit(line, event, map, ticks,
            List.of(ingredient(event.stack(), event.stack().itemCount())), List.of(), List.of(),
            List.of(fluids.apply(fluid, amount)), null, 0, energyTypes, output);
    }

    private static RecipeItemStack required(
            Function<String, Optional<RecipeItemStack>> items, String key) {
        return items.apply(key).orElseThrow(
            () -> new IllegalStateException("Missing OreDict slime recipe item: " + key));
    }

    private static List<RecipeItemStack> optionalOutput(
            Function<String, Optional<RecipeItemStack>> items, String key) {
        return items.apply(key).map(stack -> List.of(withCount(stack, 1))).orElseGet(List::of);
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

    private static void emit(int line, OreDictionaryRuleRegistry.Registration event,
            String mapPath, long ticks, List<RecipeIngredient> inputs,
            List<RecipeItemStack> outputs, List<FluidVolume> fluidInputs,
            List<FluidVolume> fluidOutputs, List<Integer> chances, int selector,
            Function<RecipeMapId, EnergyTypeId> energyTypes, Consumer<Emission> output) {
        var map = RecipeMapId.gt6Modern(mapPath);
        String eventIdentity = HexFormat.of().formatHex(
            event.eventId().getBytes(StandardCharsets.UTF_8));
        String fluidSuffix = line == 124 || line == 132 || line == 141 || line == 150 || line == 159
            ? "/" + fluidInputs.getFirst().fluidId().toString().replace(':', '/') : "";
        boolean noNbtChecks = inputs.stream().allMatch(input ->
            !(input.selector() instanceof RecipeItemSelector.Item item)
                || item.legacyNbt().isEmpty());
        var recipe = new UniversalProcessingRecipe(
            RecipeId.gt6Modern("oredict/slime/" + line + fluidSuffix + "/" + eventIdentity),
            map, inputs, outputs, chances, fluidInputs, fluidOutputs, ticks,
            new EnergyRequirement(energyTypes.apply(map), 16), 0,
            new RecipeFlags(false, noNbtChecks, true), selector);
        output.accept(new Emission(line, event.eventId(), recipe));
    }
}
