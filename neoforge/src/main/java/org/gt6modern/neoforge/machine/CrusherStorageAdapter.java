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

        Optional<MaterialFormStack> input = inventory.semanticInput();
        if (input.isEmpty() || !outputsFit(recipe.outputs())) {
            return false;
        }
        if (!machine.tryStart(recipe, input.orElseThrow())) {
            return false;
        }

        inventory.consumeInputExact(Math.toIntExact(recipe.input().itemCount()));
        return true;
    }

    public ProcessingTickResult tick(ProcessingStateMachine machine, boolean workAvailable) {
        Objects.requireNonNull(machine, "machine");
        boolean outputsFit = machine.state().phase() != ProcessingPhase.IDLE
            && outputsFit(machine.state().pendingOutputs());
        ProcessingTickResult result = machine.tick(workAvailable, outputsFit);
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

    private void insertOutputsExact(List<MaterialFormStack> outputs) {
        inventory.insertOutputExact(outputAdapter.apply(outputs.getFirst()));
    }
}
