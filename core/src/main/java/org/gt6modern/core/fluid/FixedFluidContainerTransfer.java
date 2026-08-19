// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.fluid;

import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.registry.NamespacedId;

/** Exact all-or-nothing fixed-container conversion rules with explicit conservation results. */
public final class FixedFluidContainerTransfer {
    private FixedFluidContainerTransfer() {
    }

    public static Optional<FillResult> fill(
        FixedFluidContainerDefinition container,
        NamespacedId inputItem,
        FluidVolume available
    ) {
        Objects.requireNonNull(container, "container");
        Objects.requireNonNull(inputItem, "inputItem");
        Objects.requireNonNull(available, "available");
        FluidVolume required = container.contents();
        if (!inputItem.equals(container.emptyItemId())
                || !available.fluidId().equals(required.fluidId())
                || available.amountMb() < required.amountMb()) {
            return Optional.empty();
        }
        return Optional.of(new FillResult(
            container.fullItemId(),
            required,
            available.amountMb() - required.amountMb()
        ));
    }

    public static Optional<DrainResult> drain(
        FixedFluidContainerDefinition container,
        NamespacedId inputItem,
        long requestedMb
    ) {
        Objects.requireNonNull(container, "container");
        Objects.requireNonNull(inputItem, "inputItem");
        if (!inputItem.equals(container.fullItemId())
                || requestedMb < container.contents().amountMb()) {
            return Optional.empty();
        }
        return Optional.of(new DrainResult(
            container.emptyItemId(),
            container.contents(),
            requestedMb - container.contents().amountMb()
        ));
    }

    public record FillResult(
        NamespacedId outputItem,
        FluidVolume consumed,
        long fluidRemainingMb
    ) {
        public FillResult {
            Objects.requireNonNull(outputItem, "outputItem");
            Objects.requireNonNull(consumed, "consumed");
            if (fluidRemainingMb < 0) {
                throw new IllegalArgumentException("Fluid remainder cannot be negative");
            }
        }
    }

    public record DrainResult(
        NamespacedId outputItem,
        FluidVolume produced,
        long requestRemainderMb
    ) {
        public DrainResult {
            Objects.requireNonNull(outputItem, "outputItem");
            Objects.requireNonNull(produced, "produced");
            if (requestRemainderMb < 0) {
                throw new IllegalArgumentException("Request remainder cannot be negative");
            }
        }
    }
}
