// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidDefinition;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.StarterFluidDefinitions;
import org.gt6modern.core.recipe.FluidProcessingRecipe;
import org.gt6modern.core.registry.DomainRegistry;

/** Strict JSON bridge for fluid-only recipe definitions. */
public final class FluidProcessingRecipeJson {
    private FluidProcessingRecipeJson() {
    }

    private static final class DefaultFluids {
        // The built-in catalog is fixed across recipe reloads. Keep this mutable
        // registry private; catalog.registry() still gives callers independent copies.
        private static final DomainRegistry<FluidId, FluidDefinition> REGISTRY =
            createRegistry();

        private static DomainRegistry<FluidId, FluidDefinition> createRegistry() {
            DomainRegistry<FluidId, FluidDefinition> registry =
                CompleteFluidCatalog.loadDefault().registry();
            registry.register(StarterFluidDefinitions.WATER);
            return registry;
        }
    }

    public static FluidProcessingRecipe decode(ResourceLocation id, JsonElement json) {
        return decode(id, json, DefaultFluids.REGISTRY);
    }

    static FluidProcessingRecipe decode(
        ResourceLocation id,
        JsonElement json,
        DomainRegistry<FluidId, FluidDefinition> fluids
    ) {
        try {
            FluidProcessingRecipeData data = FluidProcessingRecipeData.CODEC
                .parse(JsonOps.INSTANCE, json)
                .getOrThrow(message -> new IllegalArgumentException(message));
            return data.toCore(id, fluids);
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException(
                "Invalid GT6 Modern fluid processing recipe " + id + ": "
                    + exception.getMessage(),
                exception
            );
        }
    }

    public static JsonElement encode(FluidProcessingRecipe recipe) {
        return FluidProcessingRecipeData.CODEC
            .encodeStart(JsonOps.INSTANCE, FluidProcessingRecipeData.fromCore(recipe))
            .getOrThrow(message -> new IllegalArgumentException(
                "Cannot encode GT6 Modern fluid processing recipe " + recipe.id() + ": "
                    + message
            ));
    }
}
