// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import org.gt6modern.core.multiblock.MultiblockControllerLink;
import org.gt6modern.core.multiblock.MultiblockFormationCheck;
import org.gt6modern.core.multiblock.MultiblockFormationResult;
import org.gt6modern.core.multiblock.MultiblockFormedState;
import org.gt6modern.core.multiblock.MultiblockPartSpec;
import org.gt6modern.core.multiblock.MultiblockStructureDefinition;

/**
 * Controller-side multiblock runtime: runs structure checks, tracks formed
 * state, and owns the authoritative part binding set.
 *
 * <p>Legacy anchor: {@code TileEntityBase10MultiBlockBase} re-checks every
 * 600 ticks and on neighbor changes; parts re-bind to the controller through
 * {@code checkAndSetTarget}. Here the controller reconciles its part set in
 * one pass and exposes only the bind/unbind delta for sync.</p>
 */
public final class MultiblockControllerRuntime {

    private final MultiblockStructureDefinition definition;
    private final MultiblockControllerLink link = new MultiblockControllerLink();
    private final java.lang.Runnable formedListener;
    private MultiblockFormedState formedState = MultiblockFormedState.UNFORMED;
    private MultiblockControllerLink.Diff lastDiff = new MultiblockControllerLink.Diff(Set.of(), Set.of());
    private FormationTransition pendingTransition = FormationTransition.NONE;

    /** One-shot formed-state flip report, consumed by the visual layer (H03 S10). */
    public enum FormationTransition { NONE, FORMED, UNFORMED }

    public MultiblockControllerRuntime(MultiblockStructureDefinition definition) {
        this(definition, null);
    }

    /** @param formedListener notified after every formed-state flip (e.g. {@code BlockEntity::setChanged}). */
    public MultiblockControllerRuntime(MultiblockStructureDefinition definition, Runnable formedListener) {
        this.definition = java.util.Objects.requireNonNull(definition, "definition");
        this.formedListener = formedListener;
    }

    public MultiblockStructureDefinition definition() {
        return definition;
    }

    public MultiblockFormedState formedState() {
        return formedState;
    }

    /** Delta produced by the most recent {@link #recheck} call. */
    public MultiblockControllerLink.Diff lastDiff() {
        return lastDiff;
    }

    /** Level-backed re-check, as used from BlockEntity ticks. */
    public MultiblockFormationResult recheck(Level level, BlockPos controllerPos, Direction facing) {
        return recheck(MultiblockStructureRuntime.check(level, controllerPos, facing, definition),
                controllerPos, facing);
    }

    /** Probe-backed re-check: same reconciliation, world access stays outside. */
    public MultiblockFormationResult recheck(MultiblockFormationCheck.Probe probe, BlockPos controllerPos,
                                             Direction facing) {
        return recheck(MultiblockFormationCheck.evaluate(definition, probe), controllerPos, facing);
    }

    private MultiblockFormationResult recheck(MultiblockFormationResult result, BlockPos controllerPos,
                                              Direction facing) {
        if (result.formed()) {
            setFormed(MultiblockFormedState.of(0, controllerSpecMode()));
            lastDiff = link.reconcile(desiredPartPositions(controllerPos, facing));
        } else {
            setFormed(MultiblockFormedState.UNFORMED);
            lastDiff = new MultiblockControllerLink.Diff(Set.of(), Set.copyOf(link.clearAll()));
        }
        return result;
    }

    private void setFormed(MultiblockFormedState newState) {
        setFormed(newState, true);
    }

    private void setFormed(MultiblockFormedState newState, boolean reportTransition) {
        if (!newState.equals(formedState)) {
            if (reportTransition) {
                pendingTransition = newState.formed()
                    ? FormationTransition.FORMED : FormationTransition.UNFORMED;
            }
            formedState = newState;
            if (formedListener != null) {
                formedListener.run();
            }
        }
    }

    /**
     * Returns and clears the pending formed-state flip (H03 S10). Deserialization
     * (chunk load) does not report a transition; only live rechecks do.
     */
    public FormationTransition consumeTransition() {
        FormationTransition transition = pendingTransition;
        pendingTransition = FormationTransition.NONE;
        return transition;
    }

    private int controllerSpecMode() {
        MultiblockPartSpec controller = definition.cellAt(0, 0, 0);
        return controller != null ? controller.mode() : 0;
    }

    /** World-space positions of all MACHINE_PART cells, per the current facing. */
    public Set<Long> desiredPartPositions(BlockPos controllerPos, Direction facing) {
        Set<Long> desired = new HashSet<>();
        for (MultiblockPartSpec spec : definition.parts()) {
            if (spec.kind() == MultiblockPartSpec.Kind.MACHINE_PART) {
                desired.add(MultiblockStructureRuntime
                        .offset(controllerPos, facing, spec.dx(), spec.dy(), spec.dz()).asLong());
            }
        }
        return desired;
    }

    public boolean isBound(long partPos) {
        return link.isBound(partPos);
    }

    public int boundCount() {
        return link.size();
    }

    /** Neutral snapshot of the formed state for persistence. */
    public net.minecraft.nbt.CompoundTag save() {
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.putLong("formed_v1", formedState.packed());
        return tag;
    }

    /** Restores the formed state; missing/corrupt input falls back to UNFORMED. */
    public void load(net.minecraft.nbt.CompoundTag tag) {
        if (tag == null || !tag.contains("formed_v1")) {
            setFormed(MultiblockFormedState.UNFORMED);
            return;
        }
        setFormed(MultiblockFormedState.unpack(tag.getLong("formed_v1")), false);
    }
}
