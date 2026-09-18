// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;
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

/** Lossless projection of the legacy {@code RM.generify(ItemStack, ItemStack)} recipe shape. */
public final class OreDictionaryGenerifyRecipe {
    private static final NamespacedId AIR = NamespacedId.parse("minecraft:air");
    private static final NamespacedId CUSTOM_DATA = NamespacedId.parse("minecraft:custom_data");
    private static final RecipeMapId GENERIFIER = RecipeMapId.gt6Modern("generifier");

    private OreDictionaryGenerifyRecipe() {}

    public static Optional<UniversalProcessingRecipe> project(RecipeItemStack source,
            RecipeItemStack target, int sourceLine, String eventId, EnergyTypeId energyType) {
        if (invalid(source) || invalid(target) || sourceLine <= 0 || eventId == null
                || eventId.isBlank() || energyType == null) {
            return Optional.empty();
        }

        var sourceComponents = new TreeMap<>(source.components());
        var legacyNbt = Optional.ofNullable(sourceComponents.remove(CUSTOM_DATA));
        var selector = new RecipeItemSelector.Item(source.itemId(), sourceComponents, legacyNbt);
        var input = new RecipeIngredient(selector, source.itemCount());
        var encodedEvent = HexFormat.of().formatHex(eventId.getBytes(StandardCharsets.UTF_8));
        var id = RecipeId.gt6Modern("oredict/generify/" + sourceLine + "/" + encodedEvent);

        return Optional.of(new UniversalProcessingRecipe(
            id,
            GENERIFIER,
            List.of(input),
            List.of(target),
            List.of(10_000),
            List.of(),
            List.of(),
            1,
            new EnergyRequirement(energyType, 0),
            0,
            RecipeFlags.LEGACY_DEFAULTS
        ));
    }

    private static boolean invalid(RecipeItemStack stack) {
        return stack == null || stack.itemCount() <= 0 || stack.itemId().equals(AIR);
    }
}
