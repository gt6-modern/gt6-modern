// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeItemStack;

/** Log crafting probes and rewrites from the pinned OreDict lines 207-228. */
public final class OreDictionaryWoodCraftingRules {
    public static final String SOURCE_PATH =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_OreDict.java";

    public enum CraftingKind { REMOVE, SHAPED, SHAPELESS }

    public record AddFlags(boolean buffered, boolean protectedFromRemoval,
        boolean checkCollisions, boolean onlyIfHasResult) {}

    public record Sawing(int sourceLine, String eventId, int metadata,
        long energyPerTick, long durationTicks, boolean foodItem, long lubricantAmount,
        RecipeItemStack input, List<RecipeItemStack> outputs) {
        public Sawing { outputs = List.copyOf(outputs); }
    }

    public record Crafting(int sourceLine, String eventId, int metadata,
        CraftingKind kind, RecipeItemStack input, Optional<RecipeItemStack> output,
        Optional<String> toolSymbol, Optional<AddFlags> addFlags) {}

    private static final MaterialId WOOD = MaterialId.gt6Modern("wood");
    private static final MaterialId WOOD_RUBBER = MaterialId.gt6Modern("wood_rubber");
    private static final MaterialId BARK = MaterialId.gt6Modern("bark");

    private OreDictionaryWoodCraftingRules() {}

    public static void install(OreDictionaryRuleRegistry registry,
            Predicate<RecipeItemStack> isGtLog1, Predicate<RecipeItemStack> ignored,
            Predicate<RecipeItemStack> wildcardMetadata,
            BiFunction<RecipeItemStack, Integer, RecipeItemStack> concreteVariant,
            Function<RecipeItemStack, Optional<RecipeItemStack>> craftingResult,
            boolean nerfedWood, RecipeMaterialOutputs.FormResolver forms,
            Consumer<Sawing> sawing, Consumer<Crafting> crafting) {
        registry.listen(SOURCE_PATH + ":207", List.of("logWood", "logRubber"), event -> {
            if (isGtLog1.test(event.stack()) || ignored.test(event.stack())) return;
            MaterialId wood = event.name().equals("logRubber") ? WOOD_RUBBER : WOOD;
            if (wildcardMetadata.test(event.stack())) {
                for (int metadata = 0; metadata < Short.MAX_VALUE; metadata++) {
                    RecipeItemStack input = concreteVariant.apply(event.stack(), metadata);
                    Optional<RecipeItemStack> planks = craftingResult.apply(input);
                    if (planks.isEmpty()) {
                        if (metadata < 16) continue;
                        break;
                    }
                    emit(event.eventId(), metadata, input, planks.orElseThrow(), true,
                        nerfedWood, wood, forms, sawing, crafting);
                }
            } else {
                craftingResult.apply(event.stack()).ifPresent(planks ->
                    emit(event.eventId(), -1, event.stack(), planks, false,
                        nerfedWood, wood, forms, sawing, crafting));
            }
        });
    }

    private static void emit(String eventId, int metadata, RecipeItemStack input,
            RecipeItemStack planks, boolean wildcard, boolean nerfedWood,
            MaterialId wood,
            RecipeMaterialOutputs.FormResolver forms,
            Consumer<Sawing> sawing, Consumer<Crafting> crafting) {
        long firstScale = Math.multiplyExact(planks.itemCount(), 3) / 2;
        long sawCount = wildcard ? Math.multiplyExact(firstScale, 3) / 2 : firstScale;
        var sawOutputs = new ArrayList<RecipeItemStack>();
        sawOutputs.add(withCount(planks, sawCount));
        forms.resolve(wood, "dust", 1).ifPresent(sawOutputs::add);
        forms.resolve(BARK, "dust_small", 2).ifPresent(sawOutputs::add);
        if (sawOutputs.size() == 3) {
            sawing.accept(new Sawing(wildcard ? 214 : 224, eventId, metadata,
                16, 128, false, 5, input, sawOutputs));
        }

        crafting.accept(new Crafting(wildcard ? 215 : 225, eventId, metadata,
            CraftingKind.REMOVE, input, Optional.empty(), Optional.empty(), Optional.empty()));
        long shapedCount = nerfedWood ? planks.itemCount()
            : Math.multiplyExact(planks.itemCount(), 5) / 4;
        crafting.accept(new Crafting(wildcard ? 216 : 226, eventId, metadata,
            CraftingKind.SHAPED, input, Optional.of(withCount(planks, shapedCount)),
            Optional.of("s"), Optional.of(addFlags())));
        long shapelessCount = planks.itemCount() / (nerfedWood ? 2 : 1);
        crafting.accept(new Crafting(wildcard ? 217 : 227, eventId, metadata,
            CraftingKind.SHAPELESS, input, Optional.of(withCount(planks, shapelessCount)),
            Optional.empty(), Optional.of(addFlags())));
    }

    private static AddFlags addFlags() {
        // CR.DEF_NCC | CR.ONLY_IF_HAS_RESULT = BUF + NO_REM + no collision check + result guard.
        return new AddFlags(true, true, false, true);
    }

    private static RecipeItemStack withCount(RecipeItemStack stack, long count) {
        return new RecipeItemStack(stack.itemId(), count, stack.tags(), stack.components(),
            stack.componentPatch(), stack.materialForm());
    }
}
