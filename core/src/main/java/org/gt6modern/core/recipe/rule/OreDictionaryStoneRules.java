// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.material.MaterialId;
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

/** Source callbacks at Loader_Recipes_OreDict.java86-96, not a static tag recipe substitution. */
public final class OreDictionaryStoneRules {
    public static final String SOURCE_PATH = "src/main/java/gregtech/loaders/c/Loader_Recipes_OreDict.java";
    public record Emission(int sourceLine, String eventId, UniversalProcessingRecipe recipe) {}
    private OreDictionaryStoneRules() {}
    public static void install(OreDictionaryRuleRegistry registry, RecipeMaterialOutputs.FormResolver forms,
            Function<RecipeMapId, EnergyTypeId> energyTypes, Consumer<Emission> output) {
        registry.listen(SOURCE_PATH + ":86", List.of("stoneNetherBrick"), event -> {
            emit(87, "hammer", event, List.of(netherBrick(3)), List.of(10000), energyTypes, output);
            emit(88, "crusher", event, Collections.nCopies(4, netherBrick(1)),
                List.of(10000, 9000, 8000, 7000), energyTypes, output);
        });
        installRock(registry, forms, energyTypes, output, "stoneNetherrack", "netherrack", 91);
        installRock(registry, forms, energyTypes, output, "stoneEndstone", "endstone", 95);
    }

    private static void installRock(OreDictionaryRuleRegistry registry, RecipeMaterialOutputs.FormResolver forms,
            Function<RecipeMapId, EnergyTypeId> energyTypes, Consumer<Emission> output,
            String oreName, String material, int hammerLine) {
        registry.listen(SOURCE_PATH + ":" + (hammerLine - 1), List.of(oreName), event -> {
            forms.resolve(MaterialId.gt6Modern(material), "rock_gt", 4).ifPresent(rock ->
                emit(hammerLine, "hammer", event, List.of(rock), List.of(10000), energyTypes, output));
            forms.resolve(MaterialId.gt6Modern(material), "rock_gt", 4).ifPresent(rock ->
                emit(hammerLine + 1, "crusher", event, List.of(rock), List.of(10000), energyTypes, output));
        });
    }

    private static RecipeItemStack netherBrick(long count) {
        return new RecipeItemStack(NamespacedId.parse("minecraft:nether_brick"), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static void emit(int sourceLine, String mapPath, OreDictionaryRuleRegistry.Registration event,
            List<RecipeItemStack> items, List<Integer> chances,
            Function<RecipeMapId, EnergyTypeId> energyTypes, Consumer<Emission> output) {
        var map = RecipeMapId.gt6Modern(mapPath);
        var stack = event.stack();
        var identity = new java.util.TreeMap<>(stack.components());
        // Only the explicitly projected old compound is optional legacy NBT. Modern identity stays required.
        var legacyNbt = Optional.ofNullable(identity.remove(NamespacedId.parse("minecraft:custom_data")));
        // Reversible encoding preserves distinct original registration identities without slug collisions.
        String encodedEvent = HexFormat.of().formatHex(event.eventId().getBytes(StandardCharsets.UTF_8));
        var recipe = new UniversalProcessingRecipe(
            RecipeId.gt6Modern("oredict/stone/" + sourceLine + "/" + encodedEvent), map,
            List.of(new RecipeIngredient(new RecipeItemSelector.Item(stack.itemId(), identity, legacyNbt), stack.itemCount())),
            items, chances, List.of(), List.of(), 16, new EnergyRequirement(energyTypes.apply(map), 16),
            0, new RecipeFlags(false, legacyNbt.isEmpty(), true));
        output.accept(new Emission(sourceLine, event.eventId(), recipe));
    }
}
