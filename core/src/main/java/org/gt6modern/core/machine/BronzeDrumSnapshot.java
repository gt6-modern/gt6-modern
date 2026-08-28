// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import java.util.Optional;

/** Versioned persistence boundary for the Bronze/Invar/Stainless metal-drum family. */
public record BronzeDrumSnapshot(int schemaVersion, Optional<CeramicJugFluid> contents) {
    public static final int CURRENT_SCHEMA_VERSION = 1;

    public BronzeDrumSnapshot {
        Objects.requireNonNull(contents, "contents");
    }
}
