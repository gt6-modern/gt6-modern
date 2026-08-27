// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import java.util.Optional;

/** Versioned, platform-neutral persistent state for legacy entry 32740. */
public record CeramicJugSnapshot(int schemaVersion, Optional<CeramicJugFluid> contents) {
    public static final int CURRENT_SCHEMA_VERSION = 1;

    public CeramicJugSnapshot {
        Objects.requireNonNull(contents, "contents");
    }
}
