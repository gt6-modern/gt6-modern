// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Optional;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.FluidProcessingRecipe;

/** Legacy barrel mode and sealed fermentation clock, shared by every barrel material. */
public final class BarrelOperatingState {
    public record Snapshot(int mode, long sealedTicks) { }
    private final boolean canSeal;
    private int mode;
    private long sealedTicks;
    private long maximumTicks;
    private FluidProcessingRecipe selected;
    private long selectedAmount;
    private boolean completedLastTick;
    public BarrelOperatingState(boolean canSeal) { this.canSeal = canSeal; }
    public Snapshot snapshot() { return new Snapshot(mode, sealedTicks); }
    public void restore(Snapshot saved) {
        java.util.Objects.requireNonNull(saved);
        if (saved.mode() < 0 || saved.mode() > 3 || saved.sealedTicks() < 0
            || !canSeal && (saved.mode() & 2) != 0) throw new IllegalArgumentException("Invalid barrel mode/progress");
        mode = saved.mode();
        sealedTicks = saved.sealedTicks();
        maximumTicks = 0;
        selected = null;
        completedLastTick = false;
    }
    public void toggleAutomaticOutput() { mode ^= 1; }
    public void softHammer(boolean hasContents) {
        if (!hasContents) { mode &= 2; resetProgress(); }
        else if (canSeal) { mode ^= 2; resetProgress(); }
    }
    public void resetProgress() { sealedTicks = 0; maximumTicks = 0; selected = null; completedLastTick = false; }
    /** Completion can consume the input even when the source ratio rounds its output down to zero. */
    public boolean completedLastTick() { return completedLastTick; }
    public long sealedTicks() { return sealedTicks; }
    public long maximumTicks() { return maximumTicks; }
    public boolean sealed() { return (mode & 2) != 0; }
    public boolean automaticOutput() { return (mode & 1) != 0; }
    public Optional<FluidVolume> tick(FluidProcessingRecipe recipe, FluidVolume contents,
                                    boolean inputGas, boolean outputGas) {
        completedLastTick = false;
        if (!sealed()) return Optional.empty();
        if (recipe == null || contents == null || inputGas || outputGas || recipe.selector() != 0
            || !recipe.recipeMapId().equals(org.gt6modern.core.recipe.RecipeMapId.gt6Modern("fermenter"))
            || recipe.fluidInputs().size() != 1 || recipe.fluidOutputs().size() != 1
            || !recipe.fluidInputs().getFirst().fluidId().equals(contents.fluidId())) {
            resetProgress();
            return Optional.empty();
        }
        try {
            if (maximumTicks == 0 || !recipe.equals(selected) || selectedAmount != contents.amountMb()) {
                long work = Math.max(1, Math.multiplyExact(recipe.durationTicks(), recipe.requiredEnergy().unitsPerTick()));
                long total = Math.multiplyExact(work, contents.amountMb());
                long unit = recipe.fluidInputs().getFirst().amountMb();
                maximumTicks = total / unit + (total % unit == 0 ? 0 : 1);
                selected = recipe;
                selectedAmount = contents.amountMb();
                return Optional.empty();
            }
            if (sealedTicks < maximumTicks) {
                sealedTicks++;
                return Optional.empty();
            }
            var output = recipe.fluidOutputs().getFirst();
            long amount = Math.multiplyExact(output.amountMb(), contents.amountMb())
                / recipe.fluidInputs().getFirst().amountMb();
            resetProgress();
            completedLastTick = true;
            return amount <= 0 ? Optional.empty() : Optional.of(output.withAmount(amount));
        } catch (ArithmeticException overflow) {
            resetProgress();
            return Optional.empty();
        }
    }
}
