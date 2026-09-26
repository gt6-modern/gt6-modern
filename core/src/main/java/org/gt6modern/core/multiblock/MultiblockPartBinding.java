// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.multiblock;

import java.util.Objects;

/**
 * A multiblock part's binding to its controller.
 *
 * <p>Legacy anchor: {@code MultiTileEntityMultiBlockPart} stores a target
 * ({@code getTarget/setTarget}) plus the design and the part mode the
 * controller assigned. This record models the same facts neutrally: the
 * structure id instead of legacy registry numbers, and the controller
 * position as a packed long instead of a tile-entity reference, so core
 * stays world-free.</p>
 */
public record MultiblockPartBinding(String structureId, long controllerPos, int design, int mode) {

    public static final MultiblockPartBinding UNBOUND = new MultiblockPartBinding(null, 0L, 0, 0);

    public MultiblockPartBinding {
        if (structureId == null && (controllerPos != 0L || design != 0 || mode != 0)) {
            throw new IllegalArgumentException("unbound bindings must be all-zero");
        }
        if (structureId != null && controllerPos == 0L) {
            throw new IllegalArgumentException("bound binding requires a controller position");
        }
    }

    public boolean bound() {
        return structureId != null;
    }

    /** Neutral encoding; the platform layer stores the longs plus the id string. */
    public long packedFlags() {
        return ((long) design << 1) | ((long) mode << 33);
    }

    public static MultiblockPartBinding of(String structureId, long controllerPos, int design, int mode) {
        return new MultiblockPartBinding(Objects.requireNonNull(structureId, "structureId"),
                controllerPos, design, mode);
    }

    public MultiblockPartBinding unbound() {
        return UNBOUND;
    }
}
