// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidDefinition;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.KineticPowerRequirement;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeItemInput;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.registry.DomainRegistry;

/**
 * Codec-owned DTO kept outside core and converted only after full validation.
 *
 * <p>Two shapes share this codec: the legacy single-input crusher shape ({@code input} plus
 * optional {@code kinetic_power_per_tick}) and the generalized T127F shape ({@code item_inputs}
 * with per-output {@code output_chances}, fluid sides and an explicit energy family). The
 * legacy shape round-trips byte-identically for the three deterministic starter Crusher JSONs;
 * Gold uses the generalized shape for its reviewed chance byproduct. Generalized fields are
 * optional and only present when the recipe actually uses them.</p>
 */
public record ProcessingRecipeData(
    ResourceLocation recipeMap,
    RecipeStackData input,
    List<RecipeStackData> outputs,
    long durationTicks,
    long kineticPowerPerTick,
    Optional<List<RecipeStackData>> itemInputs,
    Optional<List<Integer>> outputChances,
    Optional<List<FluidVolumeData>> fluidInputs,
    Optional<List<FluidVolumeData>> fluidOutputs,
    Optional<ResourceLocation> energyType,
    Optional<Long> energyUnitsPerTick
) {
    private static final Codec<Long> NON_NEGATIVE_LONG = Codec.LONG.validate(value ->
        value >= 0
            ? DataResult.success(value)
            : DataResult.error(() -> "Value must not be negative: " + value)
    );
    private static final Codec<Long> POSITIVE_LONG = Codec.LONG.validate(value ->
        value > 0
            ? DataResult.success(value)
            : DataResult.error(() -> "Value must be positive: " + value)
    );
    private static final Codec<Integer> CHANCE = Codec.INT.validate(value ->
        value >= 0 && value <= ProcessingRecipe.MAX_CHANCE_BASIS_POINTS
            ? DataResult.success(value)
            : DataResult.error(() -> "Chance must be within [0, 10000] basis points: " + value)
    );
    private static final Codec<List<RecipeStackData>> OUTPUTS_CODEC =
        RecipeStackData.CODEC.listOf().validate(outputs -> {
            if (outputs.isEmpty()) {
                return DataResult.error(() -> "Recipe must have at least one output");
            }
            if (outputs.size() > 12) {
                return DataResult.error(() -> "Crusher recipe cannot have more than 12 outputs");
            }
            return DataResult.success(outputs);
        });
    private static final Codec<List<Integer>> CHANCES_CODEC =
        CHANCE.listOf().validate(chances -> {
            if (chances.isEmpty()) {
                return DataResult.error(() -> "Chance list must not be empty");
            }
            return DataResult.success(chances);
        });
    private static final Codec<List<FluidVolumeData>> FLUID_LIST_CODEC =
        FluidVolumeData.CODEC.listOf().validate(volumes -> {
            if (volumes.isEmpty()) {
                return DataResult.error(() -> "Fluid list must not be empty");
            }
            return DataResult.success(volumes);
        });

    public static final Codec<ProcessingRecipeData> CODEC = RecordCodecBuilder.create(instance ->
        instance.group(
            ResourceLocation.CODEC.fieldOf("recipe_map")
                .forGetter(ProcessingRecipeData::recipeMap),
            RecipeStackData.CODEC.fieldOf("input").forGetter(ProcessingRecipeData::input),
            OUTPUTS_CODEC.fieldOf("outputs").forGetter(ProcessingRecipeData::outputs),
            POSITIVE_LONG.fieldOf("duration_ticks")
                .forGetter(ProcessingRecipeData::durationTicks),
            NON_NEGATIVE_LONG.fieldOf("kinetic_power_per_tick")
                .forGetter(ProcessingRecipeData::kineticPowerPerTick),
            RecipeStackData.CODEC.listOf().optionalFieldOf("item_inputs")
                .forGetter(ProcessingRecipeData::itemInputs),
            CHANCES_CODEC.optionalFieldOf("output_chances")
                .forGetter(ProcessingRecipeData::outputChances),
            FLUID_LIST_CODEC.optionalFieldOf("fluid_inputs")
                .forGetter(ProcessingRecipeData::fluidInputs),
            FLUID_LIST_CODEC.optionalFieldOf("fluid_outputs")
                .forGetter(ProcessingRecipeData::fluidOutputs),
            ResourceLocation.CODEC.optionalFieldOf("energy_type")
                .forGetter(ProcessingRecipeData::energyType),
            NON_NEGATIVE_LONG.optionalFieldOf("energy_units_per_tick")
                .forGetter(ProcessingRecipeData::energyUnitsPerTick)
        ).apply(instance, ProcessingRecipeData::new)
    );

    public ProcessingRecipeData {
        outputs = List.copyOf(outputs);
        itemInputs = itemInputs.map(List::copyOf);
        outputChances = outputChances.map(List::copyOf);
        fluidInputs = fluidInputs.map(List::copyOf);
        fluidOutputs = fluidOutputs.map(List::copyOf);
    }

    /** True when the payload carries the generalized multi-input/chance/fluid shape. */
    public boolean generalized() {
        return itemInputs.isPresent();
    }

    public ProcessingRecipe toCore(
        ResourceLocation resourceId,
        org.gt6modern.core.material.MaterialRegistry materials,
        org.gt6modern.core.form.MaterialFormRegistry forms,
        DomainRegistry<FluidId, FluidDefinition> fluids
    ) {
        EnergyRequirement energy = energyType
            .map(type -> new EnergyRequirement(
                new org.gt6modern.core.energy.EnergyTypeId(type.getNamespace(), type.getPath()),
                energyUnitsPerTick.orElseThrow(() -> new IllegalArgumentException(
                    "energy_type requires energy_units_per_tick: " + resourceId))
            ))
            .orElseGet(() -> new EnergyRequirement(
                StarterEnergyTypes.KINETIC_PUSH, kineticPowerPerTick));
        if (energy.unitsPerTick() != kineticPowerPerTick) {
            throw new IllegalArgumentException(
                "Energy rate must match kinetic_power_per_tick: " + resourceId);
        }
        if (generalized()) {
            List<RecipeItemInput> inputs = itemInputs.orElseThrow().stream()
                .map(stack -> new RecipeItemInput(
                    stack.toCore(materials, forms).variant(),
                    stack.count()))
                .toList();
            List<Integer> chances = outputChances
                .orElseThrow(() -> new IllegalArgumentException(
                    "Generalized recipe requires output_chances: " + resourceId));
            
            return ProcessingRecipe.generalized(
                new RecipeId(resourceId.getNamespace(), resourceId.getPath()),
                new RecipeMapId(recipeMap.getNamespace(), recipeMap.getPath()),
                inputs,
                outputs.stream().map(output -> output.toCore(materials, forms)).toList(),
                chances,
                fluidInputs.orElse(List.of()).stream()
                    .map(volume -> volume.toCore(fluids)).toList(),
                fluidOutputs.orElse(List.of()).stream()
                    .map(volume -> volume.toCore(fluids)).toList(),
                durationTicks,
                energy,
                0,
                RecipeFlags.LEGACY_DEFAULTS
            );
        }
        return new ProcessingRecipe(
            new RecipeId(resourceId.getNamespace(), resourceId.getPath()),
            new RecipeMapId(recipeMap.getNamespace(), recipeMap.getPath()),
            input.toCore(materials, forms),
            outputs.stream().map(output -> output.toCore(materials, forms)).toList(),
            durationTicks,
            new KineticPowerRequirement(kineticPowerPerTick)
        );
    }

    public static ProcessingRecipeData fromCore(ProcessingRecipe recipe) {
        if (usesGeneralizedShape(recipe)) {
            return new ProcessingRecipeData(
                ResourceLocation.parse(recipe.recipeMapId().toString()),
                RecipeStackData.fromCore(recipe.input()),
                recipe.outputs().stream().map(RecipeStackData::fromCore).toList(),
                recipe.durationTicks(),
                recipe.requiredPower().unitsPerTick(),
                Optional.of(recipe.itemInputs().stream()
                    .map(itemInput -> new RecipeStackData(
                        ResourceLocation.parse(itemInput.variant().materialId().toString()),
                        ResourceLocation.parse(itemInput.variant().formId().toString()),
                        Math.toIntExact(itemInput.itemCount())
                    )).toList()),
                Optional.of(recipe.outputChances()),
                // T127G/D087: generalized recipes may have an empty fluid side; the
                // non-empty-list codec validation means an empty side is encoded by
                // omitting the field entirely (decodes back to an empty list).
                recipe.fluidInputs().isEmpty()
                    ? Optional.empty()
                    : Optional.of(recipe.fluidInputs().stream()
                        .map(FluidVolumeData::fromCore).toList()),
                recipe.fluidOutputs().isEmpty()
                    ? Optional.empty()
                    : Optional.of(recipe.fluidOutputs().stream()
                        .map(FluidVolumeData::fromCore).toList()),
                Optional.of(ResourceLocation.parse(recipe.energy().energyType().toString())),
                Optional.of(recipe.energy().unitsPerTick())
            );
        }
        return new ProcessingRecipeData(
            ResourceLocation.parse(recipe.recipeMapId().toString()),
            RecipeStackData.fromCore(recipe.input()),
            recipe.outputs().stream().map(RecipeStackData::fromCore).toList(),
            recipe.durationTicks(),
            recipe.requiredPower().unitsPerTick(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty()
        );
    }

    /**
     * A recipe uses the generalized JSON shape unless it is exactly the legacy single-input
     * surface: one consumed primary input, all-full chances, no fluids, kinetic-push energy,
     * no special value and the legacy default flags.
     */
    private static boolean usesGeneralizedShape(ProcessingRecipe recipe) {
        boolean legacySingleInput = recipe.itemInputs().size() == 1
            && recipe.itemInputs().getFirst().isConsumed()
            && recipe.itemInputs().getFirst().variant().equals(recipe.input().variant())
            && recipe.itemInputs().getFirst().itemCount() == recipe.input().itemCount();
        boolean legacyChances = !recipe.hasChanceOutputs()
            && recipe.outputChances().stream()
                .allMatch(chance -> chance == ProcessingRecipe.UNSET_CHANCE
                    || chance == ProcessingRecipe.FULL_CHANCE);
        return !legacySingleInput
            || !legacyChances
            || !recipe.fluidInputs().isEmpty()
            || !recipe.fluidOutputs().isEmpty()
            || !recipe.energy().energyType().equals(StarterEnergyTypes.KINETIC_PUSH)
            || recipe.specialValue() != ProcessingRecipe.NO_SPECIAL_VALUE
            || !recipe.flags().equals(RecipeFlags.LEGACY_DEFAULTS);
    }
}
