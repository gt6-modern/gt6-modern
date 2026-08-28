// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;
import java.util.Optional;
public record ThermosSnapshot(int schemaVersion, Optional<CeramicJugFluid> contents) {
    public static final int CURRENT_SCHEMA_VERSION = 1;
    public ThermosSnapshot { if (contents == null) throw new IllegalArgumentException("contents"); }
}
