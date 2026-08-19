// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.form.MaterialFormRegistry;
import org.gt6modern.core.material.MaterialRegistry;
import org.gt6modern.core.recipe.KineticPowerRequirement;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeMapId;

/** Codec-owned DTO kept outside core and converted only after full validation. */
public record ProcessingRecipeData(
    ResourceLocation recipeMap,
    RecipeStackData input,
    List<RecipeStackData> outputs,
    long durationTicks,
    long kineticPowerPerTick
) {
    private static final Codec<Long> POSITIVE_LONG = Codec.LONG.validate(value ->
        value > 0
            ? DataResult.success(value)
            : DataResult.error(() -> "Value must be positive: " + value)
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

    public static final Codec<ProcessingRecipeData> CODEC = RecordCodecBuilder.create(instance ->
        instance.group(
            ResourceLocation.CODEC.fieldOf("recipe_map")
                .forGetter(ProcessingRecipeData::recipeMap),
            RecipeStackData.CODEC.fieldOf("input").forGetter(ProcessingRecipeData::input),
            OUTPUTS_CODEC.fieldOf("outputs").forGetter(ProcessingRecipeData::outputs),
            POSITIVE_LONG.fieldOf("duration_ticks")
                .forGetter(ProcessingRecipeData::durationTicks),
            POSITIVE_LONG.fieldOf("kinetic_power_per_tick")
                .forGetter(ProcessingRecipeData::kineticPowerPerTick)
        ).apply(instance, ProcessingRecipeData::new)
    );

    public ProcessingRecipeData {
        outputs = List.copyOf(outputs);
    }

    public ProcessingRecipe toCore(
        ResourceLocation resourceId,
        MaterialRegistry materials,
        MaterialFormRegistry forms
    ) {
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
        return new ProcessingRecipeData(
            ResourceLocation.parse(recipe.recipeMapId().toString()),
            RecipeStackData.fromCore(recipe.input()),
            recipe.outputs().stream().map(RecipeStackData::fromCore).toList(),
            recipe.durationTicks(),
            recipe.requiredPower().unitsPerTick()
        );
    }
}
