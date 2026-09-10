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

/** Slab/plank generify, assembler and oil-bath callbacks from OreDict lines 231–263. */
public final class OreDictionaryLateWoodRules {
    public static final String SOURCE_PATH =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_OreDict.java";

    public record Emission(int sourceLine, String eventId, UniversalProcessingRecipe recipe) {}
    public record Generify(int sourceLine, String eventId, RecipeItemStack source,
        RecipeItemStack target) {}

    private static final MaterialId REDSTONE = MaterialId.gt6Modern("redstone");
    private static final MaterialId DIAMOND = MaterialId.gt6Modern("diamond");

    private OreDictionaryLateWoodRules() {}

    public static void install(OreDictionaryRuleRegistry registry,
            Predicate<RecipeItemStack> ignored,
            RecipeMaterialOutputs.FormResolver forms,
            Function<String, Optional<RecipeItemStack>> items,
            BiFunction<String, Long, Optional<FluidVolume>> fluids,
            Function<RecipeMapId, EnergyTypeId> energyTypes,
            Consumer<Generify> generify, Consumer<Emission> output) {
        registry.listen(SOURCE_PATH + ":231", List.of("slabWood"), event ->
            item(items, "IL.Plank_Slab").ifPresent(target -> generify.accept(
                new Generify(232, event.eventId(), event.stack(), target))));

        registry.listen(SOURCE_PATH + ":234",
            List.of("plankSkyroot", "plankWeedwood", "plankWood"), event -> {
                item(items, "IL.Plank").ifPresent(target -> generify.accept(
                    new Generify(235, event.eventId(), event.stack(), target)));

                assemblerWithForm(237, event, 32, 8, REDSTONE, "dust", 1,
                    "minecraft:note_block", forms, items, energyTypes, output);
                assemblerWithForm(238, event, 64, 8, DIAMOND, "gem", 1,
                    "minecraft:jukebox", forms, items, energyTypes, output);
                assemblerSelected(242, event, 16, 1, 1, "minecraft:oak_button",
                    items, energyTypes, output);
                assemblerSelected(243, event, 32, 2, 2,
                    "minecraft:oak_pressure_plate", items, energyTypes, output);
                assemblerSelected(244, event, 48, 3, 3, "minecraft:oak_trapdoor",
                    items, energyTypes, output);
                assemblerSelected(245, event, 64, 4, 4, "minecraft:crafting_table",
                    items, energyTypes, output);
                assemblerSelected(246, event, 96, 2, 6, "minecraft:oak_door",
                    items, energyTypes, output);
                assemblerSelected(247, event, 128, 8, 8, "minecraft:chest",
                    items, energyTypes, output);
                assemblerBookshelf(event, items, energyTypes, output);

                if (ignored.test(event.stack())) return;
                item(items, "IL.MaCu_Polished_Planks").ifPresent(polished -> {
                    bath(253, event, "oil_fish", 1000, polished,
                        fluids, energyTypes, output);
                    bath(254, event, "oil_whale", 500, polished,
                        fluids, energyTypes, output);
                });
                var treated = item(items, "IL.IE_Treated_Planks")
                    .or(() -> item(items, "IL.Treated_Planks"));
                treated.ifPresent(target -> {
                    bath(257, event, "oil_seed", 100, target, fluids, energyTypes, output);
                    bath(258, event, "oil_lin", 100, target, fluids, energyTypes, output);
                    bath(259, event, "oil_hemp", 100, target, fluids, energyTypes, output);
                    bath(260, event, "oil_nut", 100, target, fluids, energyTypes, output);
                    bath(261, event, "oil_olive", 100, target, fluids, energyTypes, output);
                    bath(262, event, "oil_sunflower", 100, target, fluids, energyTypes, output);
                    bath(263, event, "oil_creosote", 100, target, fluids, energyTypes, output);
                });
            });
    }

    private static void assemblerWithForm(int line,
            OreDictionaryRuleRegistry.Registration event, long duration, long plankCount,
            MaterialId material, String form, long formCount, String outputKey,
            RecipeMaterialOutputs.FormResolver forms,
            Function<String, Optional<RecipeItemStack>> items,
            Function<RecipeMapId, EnergyTypeId> energyTypes, Consumer<Emission> output) {
        var materialInput = forms.resolve(material, form, formCount);
        var result = item(items, outputKey);
        if (materialInput.isEmpty() || result.isEmpty()) return;
        emit(line, event, "assembler", 16, duration,
            List.of(ingredient(event.stack(), plankCount),
                ingredient(materialInput.orElseThrow(), formCount)),
            result.orElseThrow(), List.of(), 0, energyTypes, output);
    }

    private static void assemblerSelected(int line,
            OreDictionaryRuleRegistry.Registration event, long duration, long plankCount,
            int selector, String outputKey,
            Function<String, Optional<RecipeItemStack>> items,
            Function<RecipeMapId, EnergyTypeId> energyTypes, Consumer<Emission> output) {
        item(items, outputKey).ifPresent(result -> emit(line, event, "assembler", 16,
            duration, List.of(ingredient(event.stack(), plankCount)), result,
            List.of(), selector, energyTypes, output));
    }

    private static void assemblerBookshelf(OreDictionaryRuleRegistry.Registration event,
            Function<String, Optional<RecipeItemStack>> items,
            Function<RecipeMapId, EnergyTypeId> energyTypes, Consumer<Emission> output) {
        var book = item(items, "minecraft:book");
        var bookshelf = item(items, "minecraft:bookshelf");
        if (book.isEmpty() || bookshelf.isEmpty()) return;
        emit(248, event, "assembler", 16, 64,
            List.of(ingredient(event.stack(), 6), ingredient(book.orElseThrow(), 3)),
            bookshelf.orElseThrow(), List.of(), 0, energyTypes, output);
    }

    private static void bath(int line, OreDictionaryRuleRegistry.Registration event,
            String fluid, long amount, RecipeItemStack result,
            BiFunction<String, Long, Optional<FluidVolume>> fluids,
            Function<RecipeMapId, EnergyTypeId> energyTypes, Consumer<Emission> output) {
        fluids.apply(fluid, amount).ifPresent(value -> emit(line, event, "bath", 0, 144,
            List.of(ingredient(event.stack(), event.stack().itemCount())), result,
            List.of(value), 0, energyTypes, output));
    }

    private static void emit(int line, OreDictionaryRuleRegistry.Registration event,
            String mapPath, long eut, long duration, List<RecipeIngredient> inputs,
            RecipeItemStack result, List<FluidVolume> fluidInputs, int selector,
            Function<RecipeMapId, EnergyTypeId> energyTypes, Consumer<Emission> output) {
        var map = RecipeMapId.gt6Modern(mapPath);
        String eventIdentity = HexFormat.of().formatHex(
            event.eventId().getBytes(StandardCharsets.UTF_8));
        boolean noNbtChecks = inputs.stream().allMatch(input ->
            !(input.selector() instanceof RecipeItemSelector.Item item)
                || item.legacyNbt().isEmpty());
        var recipe = new UniversalProcessingRecipe(
            RecipeId.gt6Modern("oredict/wood/" + line + "/" + eventIdentity), map,
            inputs, List.of(withCount(result, 1)), List.of(10000), fluidInputs,
            List.of(), duration, new EnergyRequirement(energyTypes.apply(map), eut), 0,
            new RecipeFlags(false, noNbtChecks, true), selector);
        output.accept(new Emission(line, event.eventId(), recipe));
    }

    private static Optional<RecipeItemStack> item(
            Function<String, Optional<RecipeItemStack>> items, String key) {
        return items.apply(key).map(stack -> withCount(stack, 1));
    }

    private static RecipeIngredient ingredient(RecipeItemStack stack, long count) {
        var identity = new TreeMap<>(stack.components());
        var legacyNbt = Optional.ofNullable(
            identity.remove(NamespacedId.parse("minecraft:custom_data")));
        return new RecipeIngredient(new RecipeItemSelector.Item(
            stack.itemId(), identity, legacyNbt), count);
    }

    private static RecipeItemStack withCount(RecipeItemStack stack, long count) {
        return new RecipeItemStack(stack.itemId(), count, stack.tags(), stack.components(),
            stack.componentPatch(), stack.materialForm());
    }
}
