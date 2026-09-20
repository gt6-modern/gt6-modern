// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.gt6modern.core.Gt6ModernCore;

/** GT6 Modern vanilla-crafting serializers. */
public final class Gt6RecipeSerializers {
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
        DeferredRegister.create(Registries.RECIPE_SERIALIZER, Gt6ModernCore.MOD_ID);

    public static final Supplier<RecipeSerializer<HandlerMaterialConversionRecipe>>
        HANDLER_MATERIAL_CONVERSION = SERIALIZERS.register(
            "handler_material_conversion",
            () -> new SimpleCraftingRecipeSerializer<>(HandlerMaterialConversionRecipe::new)
        );

    private Gt6RecipeSerializers() {
    }

    public static final Supplier<RecipeSerializer<SourceCraftingRecipe>> SOURCE_CRAFTING =
        SERIALIZERS.register("source_crafting", SourceCraftingRecipe.Serializer::new);
    public static final Supplier<RecipeSerializer<SourceShapelessRecipe>> SOURCE_SHAPELESS =
        SERIALIZERS.register("source_shapeless", SourceShapelessRecipe.Serializer::new);

    public static void register(IEventBus modEventBus) {
        SERIALIZERS.register(modEventBus);
    }
}
