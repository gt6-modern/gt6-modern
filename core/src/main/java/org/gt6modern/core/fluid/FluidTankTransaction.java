// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.fluid;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Atomic exact mutations across one or more core tanks.
 * A failed step restores every participating tank to its pre-transaction snapshot.
 */
public final class FluidTankTransaction {
    private final List<Mutation> mutations = new ArrayList<>();

    public FluidTankTransaction drain(SingleFluidTank tank, FluidId fluidId, long amountMb) {
        requirePositive(amountMb);
        mutations.add(new Drain(tank, fluidId, amountMb));
        return this;
    }

    public FluidTankTransaction fill(SingleFluidTank tank, FluidVolume volume) {
        mutations.add(new Fill(tank, volume));
        return this;
    }

    /**
     * Applies every staged mutation exactly-once; a failed step restores every
     * participating tank to its pre-transaction snapshot. The transaction is
     * spent afterwards: a second {@link #commit()} on the same instance is a
     * no-op that returns {@code true}.
     */
    public boolean commit() {
        if (mutations.isEmpty()) {
            return true;
        }
        Map<SingleFluidTank, FluidTankSnapshot> before = new IdentityHashMap<>();
        for (Mutation mutation : mutations) {
            before.putIfAbsent(mutation.tank(), mutation.tank().snapshot());
        }
        boolean committed = true;
        for (Mutation mutation : mutations) {
            if (!mutation.apply()) {
                before.forEach(SingleFluidTank::restore);
                committed = false;
                break;
            }
        }
        mutations.clear();
        return committed;
    }

    private static void requirePositive(long amountMb) {
        if (amountMb <= 0) {
            throw new IllegalArgumentException("Transaction amount must be positive");
        }
    }

    private sealed interface Mutation permits Drain, Fill {
        SingleFluidTank tank();

        boolean apply();
    }

    private record Drain(SingleFluidTank tank, FluidId fluidId, long amountMb)
        implements Mutation {
        private Drain {
            Objects.requireNonNull(tank, "tank");
            Objects.requireNonNull(fluidId, "fluidId");
        }

        @Override
        public boolean apply() {
            return tank.extract(fluidId, amountMb, false) == amountMb;
        }
    }

    private record Fill(SingleFluidTank tank, FluidVolume volume) implements Mutation {
        private Fill {
            Objects.requireNonNull(tank, "tank");
            Objects.requireNonNull(volume, "volume");
        }

        @Override
        public boolean apply() {
            return tank.insert(volume, false) == volume.amountMb();
        }
    }
}
