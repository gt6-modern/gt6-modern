// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.fluid.FluidVolume;

/** Versioned semantic state shared by placed and portable porcelain cups. */
public record PorcelainCupSnapshot(int schemaVersion, Optional<FluidVolume> contents) {
    public static final int CURRENT_SCHEMA_VERSION = 1;

    public PorcelainCupSnapshot {
        Objects.requireNonNull(contents, "contents");
    }

    public static PorcelainCupSnapshot empty() {
        return new PorcelainCupSnapshot(CURRENT_SCHEMA_VERSION, Optional.empty());
    }
}
