// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.form.MaterialFormStack;

/**
 * Generalized immutable processing-recipe value model for the T127F recipe migration.
 *
 * <p>Legacy reference: {@code gregapi/recipes/Recipe.java} L662–714 — {@code mInputs/mOutputs},
 * {@code mFluidInputs/mFluidOutputs}, {@code mChances} in basis points (10000 = 100%),
 * {@code mDuration/mEUt/mSpecialValue}, and the flag fields. The first six components and the
 * six-argument constructor preserve the original single-input Crusher surface used by existing
 * callers; the appended components default to legacy-compatible values.</p>
 *
 * <p>Model rules:
 * <ul>
 *   <li>{@link #input} is the primary consumed input and must equal the first entry of
 *   {@link #itemInputs}; template (0-count) inputs may only follow it.</li>
 *   <li>{@link #requiredPower} is the legacy-compat kinetic rate alias; {@link #energy} is the
 *   generalized family-qualified requirement and must declare the same per-tick rate. The energy
 *   family is bound to the recipe map (see {@link RecipeEnergyBinding}).</li>
 *   <li>{@link #specialValue} carries a map-typed number (Crucible temperature K, Fusion startup
 *   LU, BlastFurnace heat); its semantic unit is declared by the recipe map, mirroring the legacy
 *   {@code mSpecialValue} plus {@code mNEISpecialValuePre/Post/Multiplier}.</li>
 * </ul>
 * </p>
 */
public record ProcessingRecipe(
    RecipeId id,
    RecipeMapId recipeMapId,
    MaterialFormStack input,
    List<MaterialFormStack> outputs,
    long durationTicks,
    KineticPowerRequirement requiredPower,
    List<RecipeItemInput> itemInputs,
    List<Integer> outputChances,
    List<FluidVolume> fluidInputs,
    List<FluidVolume> fluidOutputs,
    EnergyRequirement energy,
    long specialValue,
    RecipeFlags flags
) {
    /** Basis points denominator of the legacy chance system: 10000 = 100%. */
    public static final int MAX_CHANCE_BASIS_POINTS = 10000;
    /** Legacy unset chance value; a stored 0 behaves as a guaranteed output (see L756–767). */
    public static final int UNSET_CHANCE = 0;
    public static final int FULL_CHANCE = MAX_CHANCE_BASIS_POINTS;
    /** Legacy unset {@code mSpecialValue}. */
    public static final long NO_SPECIAL_VALUE = 0;

    /**
     * Legacy single-input constructor. Keeps the original Crusher surface: one consumed input,
     * guaranteed outputs, no fluids, no special value, and default flags. The generalized energy
     * requirement defaults to the Crusher slice's kinetic-push family (D025).
     */
    public ProcessingRecipe(
        RecipeId id,
        RecipeMapId recipeMapId,
        MaterialFormStack input,
        List<MaterialFormStack> outputs,
        long durationTicks,
        KineticPowerRequirement requiredPower
    ) {
        this(
            id,
            recipeMapId,
            input,
            outputs,
            durationTicks,
            requiredPower,
            List.of(RecipeItemInput.of(input)),
            null,
            List.of(),
            List.of(),
            new EnergyRequirement(
                StarterEnergyTypes.KINETIC_PUSH,
                requiredPower.unitsPerTick()
            ),
            NO_SPECIAL_VALUE,
            RecipeFlags.LEGACY_DEFAULTS
        );
    }

    /**
     * Generalized factory. The primary consumed input is derived from the first item input, which
     * therefore must not be a template.
     */
    public static ProcessingRecipe generalized(
        RecipeId id,
        RecipeMapId recipeMapId,
        List<RecipeItemInput> itemInputs,
        List<MaterialFormStack> outputs,
        List<Integer> outputChances,
        List<FluidVolume> fluidInputs,
        List<FluidVolume> fluidOutputs,
        long durationTicks,
        EnergyRequirement energy,
        long specialValue,
        RecipeFlags flags
    ) {
        Objects.requireNonNull(itemInputs, "itemInputs");
        var normalized = new java.util.LinkedHashMap<org.gt6modern.core.form.MaterialFormVariant, RecipeItemInput>();
        for (RecipeItemInput item : itemInputs) {
            normalized.merge(item.variant(), item, (first, second) -> {
                if (first.isTemplate() || second.isTemplate()) {
                    throw new IllegalArgumentException("Repeated template requires distinct universal slots");
                }
                return new RecipeItemInput(first.variant(), Math.addExact(first.itemCount(), second.itemCount()));
            });
        }
        itemInputs = List.copyOf(normalized.values());
        if (itemInputs.isEmpty() || itemInputs.getFirst().isTemplate()) {
            throw new IllegalArgumentException(
                "Generalized recipe requires a consumed primary item input"
            );
        }
        RecipeItemInput primary = itemInputs.getFirst();
        MaterialFormStack primaryStack = new MaterialFormStack(
            primary.variant(),
            primary.itemCount()
        );
        return new ProcessingRecipe(
            id,
            recipeMapId,
            primaryStack,
            outputs,
            durationTicks,
            new KineticPowerRequirement(energy.unitsPerTick()),
            itemInputs,
            outputChances,
            fluidInputs,
            fluidOutputs,
            energy,
            specialValue,
            flags
        );
    }

    public ProcessingRecipe {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(recipeMapId, "recipeMapId");
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(outputs, "outputs");
        Objects.requireNonNull(requiredPower, "requiredPower");
        Objects.requireNonNull(energy, "energy");
        Objects.requireNonNull(itemInputs, "itemInputs");
        Objects.requireNonNull(fluidInputs, "fluidInputs");
        Objects.requireNonNull(fluidOutputs, "fluidOutputs");
        Objects.requireNonNull(flags, "flags");
        outputs = List.copyOf(outputs);
        itemInputs = List.copyOf(itemInputs);
        fluidInputs = List.copyOf(fluidInputs);
        fluidOutputs = List.copyOf(fluidOutputs);

        if (outputs.isEmpty() && fluidOutputs.isEmpty()) {
            throw new IllegalArgumentException("Processing recipe must have at least one output");
        }
        // Null entries in outputs are impossible: List.copyOf (above) rejects nulls.
        if (durationTicks <= 0) {
            throw new IllegalArgumentException("Processing duration must be positive");
        }

        // Chance outputs: parallel to outputs, basis points, 0 = legacy unset (guaranteed).
        outputChances = outputChances == null
            ? List.copyOf(java.util.Collections.nCopies(outputs.size(), FULL_CHANCE))
            : List.copyOf(outputChances);
        if (outputChances.size() != outputs.size()) {
            throw new IllegalArgumentException(
                "Output chance count must match output count: "
                    + outputChances.size() + " != " + outputs.size()
            );
        }
        for (int chance : outputChances) {
            if (chance < UNSET_CHANCE || chance > MAX_CHANCE_BASIS_POINTS) {
                throw new IllegalArgumentException(
                    "Output chance must be within [0, 10000] basis points: " + chance
                );
            }
        }

        // Multi item inputs: non-empty, first entry mirrors the primary consumed input.
        if (itemInputs.isEmpty()) {
            throw new IllegalArgumentException("Processing recipe must have at least one item input");
        }
        // Null entries in itemInputs are impossible: List.copyOf (above) rejects nulls.
        RecipeItemInput primary = itemInputs.getFirst();
        if (primary.isTemplate()
            || !primary.variant().equals(input.variant())
            || primary.itemCount() != input.itemCount()) {
            throw new IllegalArgumentException(
                "First item input must be the consumed primary input"
            );
        }
        Set<org.gt6modern.core.form.MaterialFormVariant> inputVariants = new HashSet<>();
        for (RecipeItemInput itemInput : itemInputs) {
            if (!inputVariants.add(itemInput.variant())) {
                throw new IllegalArgumentException(
                    "Duplicate item input variant: " + itemInput.variant().formId()
                );
            }
        }

        validateFluids("input", fluidInputs);
        validateFluids("output", fluidOutputs);

        // The generalized energy requirement must agree with the legacy kinetic rate alias.
        if (energy.unitsPerTick() != requiredPower.unitsPerTick()) {
            throw new IllegalArgumentException(
                "Energy requirement rate must match required kinetic power rate: "
                    + energy.unitsPerTick() + " != " + requiredPower.unitsPerTick()
            );
        }

        if (specialValue < 0) {
            throw new IllegalArgumentException("Special value must not be negative");
        }
    }

    private static void validateFluids(String kind, List<FluidVolume> volumes) {
        Set<FluidId> ids = new HashSet<>();
        for (FluidVolume volume : volumes) {
            if (!ids.add(volume.fluidId())) {
                throw new IllegalArgumentException("Duplicate fluid " + kind + " identity: "
                    + volume.fluidId());
            }
        }
    }

    /**
     * Effective chance of the output at {@code index} in basis points, 10000 = 100%.
     * A stored 0 keeps the legacy behavior of an unset chance: the output is guaranteed.
     */
    public int outputChanceBasisPoints(int index) {
        int chance = outputChances.get(index);
        return chance == UNSET_CHANCE ? FULL_CHANCE : chance;
    }

    /** True when this recipe declares any non-guaranteed (probability &lt; 100%) output. */
    public boolean hasChanceOutputs() {
        return outputChances.stream().anyMatch(chance -> chance != UNSET_CHANCE
            && chance != FULL_CHANCE);
    }
}
