// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.machine.ProcessingStateMachine;
import org.gt6modern.core.machine.ProcessingTickEvent;
import org.gt6modern.core.machine.ProcessingTickResult;
import org.gt6modern.core.recipe.ProcessingRecipe;

/** Applies pure-core start and completion transitions to Crusher storage without interleaving. */
public final class CrusherStorageAdapter {
    static final int TIER_ONE_PARALLEL_CAP = 4;
    private final CrusherInventory inventory;
    private final Function<MaterialFormStack, ItemStack> outputAdapter;

    public CrusherStorageAdapter(
        CrusherInventory inventory,
        Function<MaterialFormStack, ItemStack> outputAdapter
    ) {
        this.inventory = Objects.requireNonNull(inventory, "inventory");
        this.outputAdapter = Objects.requireNonNull(outputAdapter, "outputAdapter");
    }

    public boolean tryStart(ProcessingStateMachine machine, ProcessingRecipe recipe) {
        Objects.requireNonNull(machine, "machine");
        Objects.requireNonNull(recipe, "recipe");
        if (machine.state().phase() != ProcessingPhase.IDLE) {
            return false;
        }
        // The original vertical-slice Crusher deliberately owns one output slot (D019).
        // Generalized multi-output and chance recipes are consumed by the catalog-backed basic
        // processing runtime; this legacy shell must leave their input untouched instead of
        // throwing from output preflight after a data reload publishes them.
        if (!supports(recipe)) {
            return false;
        }

        Optional<MaterialFormStack> input = inventory.semanticInput();
        if (input.isEmpty()) {
            return false;
        }
        MaterialFormStack available = input.orElseThrow();
        int maximumByInput = Math.toIntExact(Math.min(
            TIER_ONE_PARALLEL_CAP,
            available.itemCount() / recipe.input().itemCount()
        ));
        for (int batchCount = maximumByInput; batchCount >= 1; batchCount--) {
            List<MaterialFormStack> outputs = scaledOutputs(recipe.outputs(), batchCount);
            if (!outputsFit(outputs)) {
                continue;
            }
            if (machine.tryStart(recipe, available, batchCount)) {
                inventory.consumeInputExact(Math.toIntExact(
                    Math.multiplyExact(recipe.input().itemCount(), batchCount)
                ));
                return true;
            }
        }
        return false;
    }

    static boolean supports(ProcessingRecipe recipe) {
        Objects.requireNonNull(recipe, "recipe");
        return recipe.outputs().size() == 1 && !recipe.hasChanceOutputs();
    }

    public ProcessingTickResult tick(ProcessingStateMachine machine, boolean workAvailable) {
        return tick(machine, workAvailable, true);
    }

    public ProcessingTickResult tick(
        ProcessingStateMachine machine,
        boolean workAvailable,
        boolean completionAllowed
    ) {
        Objects.requireNonNull(machine, "machine");
        boolean outputsFit = machine.state().phase() != ProcessingPhase.IDLE
            && outputsFit(machine.state().pendingOutputs());
        ProcessingTickResult result = machine.tick(workAvailable, outputsFit, completionAllowed);
        if (result.event() == ProcessingTickEvent.COMPLETED) {
            insertOutputsExact(result.completedOutputs());
        }
        return result;
    }

    private boolean outputsFit(List<MaterialFormStack> outputs) {
        if (outputs.size() != 1) {
            throw new IllegalArgumentException("Starter Crusher storage supports one output stack");
        }
        return inventory.canAcceptOutput(outputAdapter.apply(outputs.getFirst()));
    }

    private static List<MaterialFormStack> scaledOutputs(
        List<MaterialFormStack> outputs,
        int batchCount
    ) {
        return outputs.stream().map(output -> new MaterialFormStack(
            output.variant(), Math.multiplyExact(output.itemCount(), batchCount)
        )).toList();
    }

    private void insertOutputsExact(List<MaterialFormStack> outputs) {
        inventory.insertOutputExact(outputAdapter.apply(outputs.getFirst()));
    }
}
