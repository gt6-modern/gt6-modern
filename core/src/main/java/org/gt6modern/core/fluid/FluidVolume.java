// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.fluid;

import java.util.Objects;

/** A positive quantity of one semantic fluid, measured in millibuckets (1 mB = 1 L). */
public record FluidVolume(FluidId fluidId, long amountMb) {
    public FluidVolume {
        Objects.requireNonNull(fluidId, "fluidId");
        if (amountMb <= 0) {
            throw new IllegalArgumentException("Fluid amount must be positive: " + amountMb);
        }
    }

    public FluidVolume withAmount(long newAmountMb) {
        return new FluidVolume(fluidId, newAmountMb);
    }
}
