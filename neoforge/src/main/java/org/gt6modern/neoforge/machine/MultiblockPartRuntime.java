// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.nbt.CompoundTag;

import org.gt6modern.core.multiblock.MultiblockPartBinding;

/**
 * Part-side multiblock runtime: holds the binding to the controller and
 * detaches when the controller disappears.
 *
 * <p>Legacy anchor: a part with no valid target behaves standalone; the
 * controller overwrites the target on every successful structure check. The
 * port stores the binding as data (structure id + packed controller position
 * + design/mode) instead of a tile-entity reference.</p>
 */
public final class MultiblockPartRuntime {

    /** Read-only view the part uses to validate its controller. */
    @FunctionalInterface
    public interface ControllerProbe {
        boolean controllerPresent(long controllerPos);
    }

    private MultiblockPartBinding binding = MultiblockPartBinding.UNBOUND;

    public MultiblockPartBinding binding() {
        return binding;
    }

    public boolean isBound() {
        return binding.bound();
    }

    /**
     * Accepts a binding handed out by a controller. Re-binding to a different
     * controller (or structure) is always allowed — the last controller wins,
     * as in legacy {@code setTarget}.
     */
    public void bind(MultiblockPartBinding newBinding) {
        this.binding = java.util.Objects.requireNonNull(newBinding, "newBinding");
    }

    /**
     * Validates the current binding; detaches and returns false when the
     * controller is gone. An unbound part is valid (standalone).
     */
    public boolean validate(ControllerProbe probe) {
        if (!binding.bound()) {
            return true;
        }
        if (!probe.controllerPresent(binding.controllerPos())) {
            binding = MultiblockPartBinding.UNBOUND;
            return false;
        }
        return true;
    }

    public void detach() {
        binding = MultiblockPartBinding.UNBOUND;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (binding.bound()) {
            tag.putString("structure", binding.structureId());
            tag.putLong("controller", binding.controllerPos());
            tag.putLong("flags", binding.packedFlags());
        }
        return tag;
    }

    public void load(CompoundTag tag) {
        if (tag == null || !tag.contains("structure") || !tag.contains("controller")) {
            binding = MultiblockPartBinding.UNBOUND;
            return;
        }
        int design = 0;
        int mode = 0;
        if (tag.contains("flags")) {
            long flags = tag.getLong("flags");
            design = (int) ((flags >>> 1) & 0xFFFFFFFFL);
            mode = (int) ((flags >>> 33) & 0x7FFFFFFFL);
        }
        binding = MultiblockPartBinding.of(tag.getString("structure"), tag.getLong("controller"), design, mode);
    }
}
