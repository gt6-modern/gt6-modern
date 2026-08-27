// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.fluid.FluidVolume;

/** Versioned semantic state of one placed barometer gas cylinder. */
public record BarometerGasCylinderSnapshot(int schemaVersion, long limitMb, Optional<FluidVolume> contents) {
    public static final int CURRENT_SCHEMA_VERSION = 1;

    public BarometerGasCylinderSnapshot {
        Objects.requireNonNull(contents, "contents");
    }
}
