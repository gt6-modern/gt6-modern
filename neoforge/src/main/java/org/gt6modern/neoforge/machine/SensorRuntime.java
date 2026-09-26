// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorState;

/**
 * Platform glue between a SENSOR-family catalog machine and the pure-core
 * sensor logic.
 *
 * <p>Measurement semantics (pinned legacy 3703e403): the sensor samples the
 * tile entity adjacent to its connection side and derives {@code (value, max)}
 * from it. This slice ports the two container-backed families:</p>
 * <ul>
 *   <li>item-family (Item-/Stack-/Weight-O-Meter, legacy
 *       {@code MultiTileEntityItemometer}): value = total stored item count,
 *       max = sum of per-slot stack limits;</li>
 *   <li>fluid-family (Fluid-/Bucket-/Kilo-Bucket-/Gibbl-/Kilo-Gibbl-O-Meter):
 *       value = total contained mB, max = total tank capacity.</li>
 * </ul>
 *
 * <p>The connection side is the block's horizontal facing in this slice;
 * legacy wrench re-routing of the second facing is deferred. Non-container
 * measurement sources (light, time, temperature, …) report (0, 0) for now.</p>
 */
final class SensorRuntime {
    private SensorState state = new SensorState();

    SensorState state() {
        return state;
    }

    /** Server tick: sample the neighbour at {@code connectionSide} and recompute. */
    boolean tick(Level level, net.minecraft.core.BlockPos pos, Direction connectionSide) {
        long[] sample = measure(level, pos.relative(connectionSide), connectionSide.getOpposite());
        return state.tick(sample[0], sample[1]);
    }

    private static long[] measure(Level level, net.minecraft.core.BlockPos neighborPos, Direction from) {
        IFluidHandler fluids = level.getCapability(Capabilities.FluidHandler.BLOCK, neighborPos, from);
        if (fluids != null) {
            long value = 0;
            long max = 0;
            for (int tank = 0; tank < fluids.getTanks(); tank++) {
                value += fluids.getFluidInTank(tank).getAmount();
                max += fluids.getTankCapacity(tank);
            }
            return new long[] {value, max};
        }
        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, neighborPos, from);
        if (items != null) {
            long value = 0;
            long max = 0;
            for (int slot = 0; slot < items.getSlots(); slot++) {
                value += items.getStackInSlot(slot).getCount();
                max += items.getSlotLimit(slot);
            }
            return new long[] {value, max};
        }
        return new long[] {0, 0};
    }

    /** Restores persisted mode/set point; the redstone level is re-derived on the next tick. */
    void load(SensorMode mode, int setPoint) {
        state = new SensorState(mode, setPoint);
    }
}
