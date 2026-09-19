// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.fluid.FluidDefinition;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.FluidProcessingRecipe;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.registry.DomainRegistry;

/**
 * Strict data-pack DTO for a fluid-driven processing recipe.
 *
 * <p>P12-F03: recipes may optionally declare item outputs (with parallel
 * basis-point chances) alongside the fluid outputs.</p>
 */
public record FluidProcessingRecipeData(
    ResourceLocation recipeMap,
    int selector,
    List<FluidVolumeData> fluidInputs,
    List<FluidVolumeData> fluidOutputs,
    List<RecipeStackData> itemOutputs,
    List<Integer> itemOutputChances,
    long durationTicks,
    ResourceLocation energyType,
    long energyUnitsPerTick
) {
    private static final Codec<Integer> NON_NEGATIVE_INT = Codec.INT.validate(value ->
        value >= 0
            ? DataResult.success(value)
            : DataResult.error(() -> "Selector must not be negative: " + value)
    );
    private static final Codec<Long> POSITIVE_LONG = Codec.LONG.validate(value ->
        value > 0
            ? DataResult.success(value)
            : DataResult.error(() -> "Value must be positive: " + value)
    );
    private static final Codec<List<FluidVolumeData>> VOLUMES =
        FluidVolumeData.CODEC.listOf().validate(values ->
            values.isEmpty()
                ? DataResult.error(() -> "Fluid list must not be empty")
                : DataResult.success(values)
        );
    private static final Codec<Integer> CHANCE = Codec.intRange(0, 10000);

    public static final Codec<FluidProcessingRecipeData> CODEC =
        RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("recipe_map")
                .forGetter(FluidProcessingRecipeData::recipeMap),
            NON_NEGATIVE_INT.fieldOf("selector")
                .forGetter(FluidProcessingRecipeData::selector),
            VOLUMES.fieldOf("fluid_inputs")
                .forGetter(FluidProcessingRecipeData::fluidInputs),
            VOLUMES.fieldOf("fluid_outputs")
                .forGetter(FluidProcessingRecipeData::fluidOutputs),
            RecipeStackData.CODEC.listOf().optionalFieldOf("item_outputs", List.of())
                .forGetter(FluidProcessingRecipeData::itemOutputs),
            CHANCE.listOf().optionalFieldOf("item_output_chances", List.of())
                .forGetter(FluidProcessingRecipeData::itemOutputChances),
            POSITIVE_LONG.fieldOf("duration_ticks")
                .forGetter(FluidProcessingRecipeData::durationTicks),
            ResourceLocation.CODEC.fieldOf("energy_type")
                .forGetter(FluidProcessingRecipeData::energyType),
            POSITIVE_LONG.fieldOf("energy_units_per_tick")
                .forGetter(FluidProcessingRecipeData::energyUnitsPerTick)
        ).apply(instance, FluidProcessingRecipeData::new));

    public FluidProcessingRecipeData {
        fluidInputs = List.copyOf(fluidInputs);
        fluidOutputs = List.copyOf(fluidOutputs);
        itemOutputs = List.copyOf(itemOutputs);
        itemOutputChances = List.copyOf(itemOutputChances);
        if (itemOutputChances.size() != itemOutputs.size()) {
            throw new IllegalArgumentException(
                "Item output chance count must match item output count: "
                    + itemOutputChances.size() + " != " + itemOutputs.size()
            );
        }
    }

    public FluidProcessingRecipe toCore(
        ResourceLocation resourceId,
        DomainRegistry<FluidId, FluidDefinition> fluids
    ) {
        return toCore(
            resourceId,
            fluids,
            org.gt6modern.core.material.StarterMaterials.createRegistry(),
            org.gt6modern.core.form.StarterMaterialForms.createRegistry()
        );
    }

    public FluidProcessingRecipe toCore(
        ResourceLocation resourceId,
        DomainRegistry<FluidId, FluidDefinition> fluids,
        org.gt6modern.core.material.MaterialRegistry materials,
        org.gt6modern.core.form.MaterialFormRegistry forms
    ) {
        return new FluidProcessingRecipe(
            new RecipeId(resourceId.getNamespace(), resourceId.getPath()),
            new RecipeMapId(recipeMap.getNamespace(), recipeMap.getPath()),
            selector,
            fluidInputs.stream().map(value -> value.toCore(fluids)).toList(),
            fluidOutputs.stream().map(value -> value.toCore(fluids)).toList(),
            itemOutputs.stream().map(stack -> stack.toCore(materials, forms)).toList(),
            itemOutputChances,
            durationTicks,
            new EnergyRequirement(
                new EnergyTypeId(energyType.getNamespace(), energyType.getPath()),
                energyUnitsPerTick
            )
        );
    }

    public static FluidProcessingRecipeData fromCore(FluidProcessingRecipe recipe) {
        return new FluidProcessingRecipeData(
            ResourceLocation.parse(recipe.recipeMapId().toString()),
            recipe.selector(),
            recipe.fluidInputs().stream().map(FluidVolumeData::fromCore).toList(),
            recipe.fluidOutputs().stream().map(FluidVolumeData::fromCore).toList(),
            recipe.itemOutputs().stream().map(RecipeStackData::fromCore).toList(),
            recipe.itemOutputChances(),
            recipe.durationTicks(),
            ResourceLocation.parse(recipe.requiredEnergy().energyType().toString()),
            recipe.requiredEnergy().unitsPerTick()
        );
    }
}
