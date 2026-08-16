// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.fluid;

import java.util.Objects;
import java.util.Optional;

/** Versioned semantic tank content suitable for platform persistence adapters. */
public record FluidTankSnapshot(int schemaVersion, Optional<FluidVolume> contents) {
    public static final int CURRENT_SCHEMA_VERSION = 1;

    public FluidTankSnapshot {
        Objects.requireNonNull(contents, "contents");
    }

    public static FluidTankSnapshot empty() {
        return new FluidTankSnapshot(CURRENT_SCHEMA_VERSION, Optional.empty());
    }

    public static FluidTankSnapshot of(FluidVolume contents) {
        return new FluidTankSnapshot(CURRENT_SCHEMA_VERSION, Optional.of(contents));
    }
}
