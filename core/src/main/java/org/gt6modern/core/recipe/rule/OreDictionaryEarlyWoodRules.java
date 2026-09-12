// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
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
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Sapling, rubber-log and pre-crafting log callbacks from OreDict lines 170–205. */
public final class OreDictionaryEarlyWoodRules {
    public static final String SOURCE_PATH =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_OreDict.java";

    public record Emission(int sourceLine, String eventId, UniversalProcessingRecipe recipe) {}
    public record Sawing(int sourceLine, String eventId, long energyPerTick, long durationTicks,
        boolean foodItem, long lubricantAmount, RecipeItemStack input,
        List<RecipeItemStack> outputs) {}
    public record Extractor(int sourceLine, String eventId, RecipeItemStack input,
        RecipeItemStack output) {}
    public record Pulverizing(int sourceLine, String eventId, RecipeItemStack input,
        RecipeItemStack primary, Optional<RecipeItemStack> secondary,
        int secondaryChance, boolean overwrite) {}
    public record RemoveSmelting(int sourceLine, String eventId, RecipeItemStack input,
        RecipeItemStack output) {}

    private static final MaterialId WOOD = MaterialId.gt6Modern("wood");
    private static final MaterialId WOOD_RUBBER = MaterialId.gt6Modern("wood_rubber");
    private static final MaterialId RUBBER = MaterialId.gt6Modern("rubber");
    private static final MaterialId BARK = MaterialId.gt6Modern("bark");
    private static final MaterialId CHARCOAL = MaterialId.gt6Modern("charcoal");

    private OreDictionaryEarlyWoodRules() {}

    public static void install(OreDictionaryRuleRegistry registry,
            Predicate<RecipeItemStack> isGtLog1, Predicate<RecipeItemStack> ignored,
            boolean removeCharcoalSmelting, RecipeMaterialOutputs.FormResolver forms,
            Function<String, Optional<RecipeItemStack>> items,
            LongFunction<List<FluidVolume>> waters,
            BiFunction<String, Long, Optional<FluidVolume>> fluids,
            Function<RecipeMapId, EnergyTypeId> energyTypes,
            Consumer<Emission> output, Consumer<Sawing> sawing,
            Consumer<Extractor> extractor, Consumer<Pulverizing> pulverizing,
            Consumer<RemoveSmelting> removeSmelting) {
        registry.listen(SOURCE_PATH + ":170", List.of("treeSapling"), event ->
            forms.resolve(WOOD, "stick", 1).ifPresent(result -> sawing.accept(new Sawing(
                171, event.eventId(), 16, 16, false, 1, event.stack(), List.of(result)))));

        registry.listen(SOURCE_PATH + ":173", List.of("logRubber"), event -> {
            var resin = resin(items);
            forms.resolve(RUBBER, "dust_small", 2).ifPresent(result -> extractor.accept(
                new Extractor(174, event.eventId(), event.stack(), result)));
            forms.resolve(WOOD_RUBBER, "dust", 6).ifPresent(primary -> pulverizing.accept(
                new Pulverizing(175, event.eventId(), event.stack(), primary,
                    resin, 33, false)));
            fluids.apply("resin_rubber", 200L).ifPresent(resinFluid -> emit(177, event,
                "squeezer", 16, 64, List.of(ingredient(event.stack())),
                resin.map(List::of).orElseGet(List::of), List.of(),
                List.of(resinFluid), resin.isPresent() ? List.of(5000) : List.of(),
                energyTypes, output));
        });

        registry.listen(SOURCE_PATH + ":179", List.of("logWood", "logRubber"), event -> {
            if (removeCharcoalSmelting) {
                item(items, "minecraft:charcoal").ifPresent(charcoal -> removeSmelting.accept(
                    new RemoveSmelting(180, event.eventId(), event.stack(), charcoal)));
            }
            if (isGtLog1.test(event.stack())) return;

            item(items, "IL.MaCu_Polished_Logs").ifPresent(polished -> {
                emitWithFluid(185, event, "bath", 0, 144, "oil_fish", 3000,
                    List.of(polished), List.of(10000), fluids, energyTypes, output);
                emitWithFluid(186, event, "bath", 0, 144, "oil_whale", 1500,
                    List.of(polished), List.of(10000), fluids, energyTypes, output);
            });
            item(items, "BlocksGT.Log1.wet").ifPresent(wet -> {
                for (FluidVolume water : List.copyOf(waters.apply(1000))) {
                    emit(189, event, "freezer", 16, 16, List.of(ingredient(event.stack())),
                        List.of(wet), List.of(water), List.of(), List.of(10000),
                        energyTypes, output);
                }
            });
            item(items, "BlocksGT.Log1.dry").ifPresent(dry ->
                emitWithFluidOutput(190, event, "drying", 16, 128,
                    "distilled_water", 64, List.of(dry), fluids, energyTypes, output));
            item(items, "BlocksGT.Log1.fermented").ifPresent(fermented ->
                emit(191, event, "fermenter", 16, 128,
                    List.of(ingredient(event.stack())), List.of(fermented), List.of(),
                    List.of(), List.of(10000), energyTypes, output));

            if (ignored.test(event.stack())) return;
            boolean rubber = event.name().equals("logRubber");
            MaterialId wood = rubber ? WOOD_RUBBER : WOOD;
            String beamKey = rubber ? "BlocksGT.Beam2.rubber" : "BlocksGT.Beam2.normal";
            int pressureLine = rubber ? 199 : 201;
            var pressureOutputs = outputs(items, forms, beamKey, BARK, "dust", 1);
            if (!pressureOutputs.isEmpty()) {
                for (FluidVolume water : List.copyOf(waters.apply(200))) {
                    emit(pressureLine, event, "pressure_washer", 16, 64,
                        List.of(ingredient(event.stack())), pressureOutputs, List.of(water),
                        List.of(), chances(pressureOutputs.size()), energyTypes, output);
                }
            }
            var latheOutputs = formOutputs(forms, wood,
                new FormAmount("stick_long", 4), new FormAmount("dust", 2));
            if (latheOutputs.size() == 2) emit(204, event, "lathe", 16, 80,
                List.of(ingredient(event.stack())), latheOutputs, List.of(), List.of(),
                chances(2), energyTypes, output);
            forms.resolve(CHARCOAL, "gem", 1).ifPresent(charcoal ->
                emitWithFluidOutput(205, event, "coke_oven", 0, 3600,
                    "oil_creosote", 200, List.of(charcoal), fluids, energyTypes, output));
        });
    }

    private static Optional<RecipeItemStack> resin(
            Function<String, Optional<RecipeItemStack>> items) {
        return items.apply("IL.IC2_Resin").or(() -> items.apply("IL.Resin"))
            .map(stack -> withCount(stack, 1));
    }

    private static Optional<RecipeItemStack> item(
            Function<String, Optional<RecipeItemStack>> items, String key) {
        return items.apply(key).map(stack -> withCount(stack, 1));
    }

    private static List<RecipeItemStack> outputs(
            Function<String, Optional<RecipeItemStack>> items,
            RecipeMaterialOutputs.FormResolver forms, String itemKey,
            MaterialId material, String form, long count) {
        var result = new ArrayList<RecipeItemStack>();
        item(items, itemKey).ifPresent(result::add);
        forms.resolve(material, form, count).ifPresent(result::add);
        return result.size() == 2 ? List.copyOf(result) : List.of();
    }

    private static List<RecipeItemStack> formOutputs(
            RecipeMaterialOutputs.FormResolver forms, MaterialId material,
            FormAmount... requested) {
        var result = new ArrayList<RecipeItemStack>();
        for (FormAmount output : requested) {
            var resolved = forms.resolve(material, output.form(), output.count());
            if (resolved.isEmpty()) return List.of();
            result.add(resolved.orElseThrow());
        }
        return List.copyOf(result);
    }

    private static void emitWithFluid(int line, OreDictionaryRuleRegistry.Registration event,
            String map, long eut, long duration, String fluid, long amount,
            List<RecipeItemStack> outputs, List<Integer> chances,
            BiFunction<String, Long, Optional<FluidVolume>> fluids,
            Function<RecipeMapId, EnergyTypeId> energyTypes, Consumer<Emission> output) {
        fluids.apply(fluid, amount).ifPresent(value -> emit(line, event, map, eut, duration,
            List.of(ingredient(event.stack())), outputs, List.of(value), List.of(), chances,
            energyTypes, output));
    }

    private static void emitWithFluidOutput(int line,
            OreDictionaryRuleRegistry.Registration event, String map, long eut, long duration,
            String fluid, long amount, List<RecipeItemStack> outputs,
            BiFunction<String, Long, Optional<FluidVolume>> fluids,
            Function<RecipeMapId, EnergyTypeId> energyTypes, Consumer<Emission> output) {
        fluids.apply(fluid, amount).ifPresent(value -> emit(line, event, map, eut, duration,
            List.of(ingredient(event.stack())), outputs, List.of(), List.of(value),
            chances(outputs.size()), energyTypes, output));
    }

    private static void emit(int line, OreDictionaryRuleRegistry.Registration event,
            String mapPath, long eut, long duration, List<RecipeIngredient> inputs,
            List<RecipeItemStack> outputs, List<FluidVolume> fluidInputs,
            List<FluidVolume> fluidOutputs, List<Integer> chances,
            Function<RecipeMapId, EnergyTypeId> energyTypes, Consumer<Emission> output) {
        var map = RecipeMapId.gt6Modern(mapPath);
        String eventIdentity = HexFormat.of().formatHex(
            event.eventId().getBytes(StandardCharsets.UTF_8));
        String fluidIdentity = fluidInputs.isEmpty() ? "" : "/"
            + fluidInputs.getFirst().fluidId().toString().replace(':', '/');
        boolean noNbtChecks = inputs.stream().allMatch(input ->
            !(input.selector() instanceof RecipeItemSelector.Item item)
                || item.legacyNbt().isEmpty());
        var recipe = new UniversalProcessingRecipe(
            RecipeId.gt6Modern("oredict/wood/" + line + fluidIdentity + "/" + eventIdentity),
            map, inputs, outputs, chances, fluidInputs, fluidOutputs, duration,
            new EnergyRequirement(energyTypes.apply(map), eut), 0,
            new RecipeFlags(false, noNbtChecks, true));
        output.accept(new Emission(line, event.eventId(), recipe));
    }

    private static RecipeIngredient ingredient(RecipeItemStack stack) {
        var identity = new TreeMap<>(stack.components());
        var legacyNbt = Optional.ofNullable(
            identity.remove(NamespacedId.parse("minecraft:custom_data")));
        return new RecipeIngredient(new RecipeItemSelector.Item(
            stack.itemId(), identity, legacyNbt), stack.itemCount());
    }

    private static RecipeItemStack withCount(RecipeItemStack stack, long count) {
        return new RecipeItemStack(stack.itemId(), count, stack.tags(), stack.components(),
            stack.componentPatch(), stack.materialForm());
    }

    private static List<Integer> chances(int count) {
        return java.util.Collections.nCopies(count, 10000);
    }

    private record FormAmount(String form, long count) {}
}
