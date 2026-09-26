// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.function.BooleanSupplier;

import org.gt6modern.core.energy.PacketEnergyBuffer;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;

/**
 * Formed-only native packet energy interface of a multiblock controller.
 *
 * <p>Legacy anchor: {@code TileEntityBase10MultiBlockBase} routes every
 * part-side energy access to the controller's own storage while the structure
 * stands; an unformed controller is a dead shell. The port keeps one
 * {@link PacketEnergyBuffer} per controller BE and gates its native handler
 * on the formed state, so unformed multiblocks accept nothing.</p>
 */
public final class MultiblockEnergyRuntime {

    private final PacketEnergyBuffer buffer;
    private final Gt6EnergyHandler handler;
    private final BooleanSupplier formed;

    public MultiblockEnergyRuntime(PacketEnergyBuffer buffer, Gt6EnergyHandler handler,
                                   BooleanSupplier formed) {
        this.buffer = java.util.Objects.requireNonNull(buffer, "buffer");
        this.handler = java.util.Objects.requireNonNull(handler, "handler");
        this.formed = java.util.Objects.requireNonNull(formed, "formed");
    }

    /**
     * The controller's receive boundary, or {@code null} while unformed
     * (which the capability registration treats as "no capability").
     */
    public Gt6EnergyHandler handler() {
        return formed.getAsBoolean() ? handler : null;
    }

    /** The shared controller buffer (persists through the generic machine payload). */
    public PacketEnergyBuffer buffer() {
        return buffer;
    }
}
