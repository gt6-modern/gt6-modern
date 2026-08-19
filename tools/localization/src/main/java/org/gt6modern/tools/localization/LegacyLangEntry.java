// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.localization;

import java.util.Objects;

/** One string property from a legacy Forge Configuration language file. */
public record LegacyLangEntry(int line, String rawKey, String normalizedKey, String value) {
    public LegacyLangEntry {
        if (line < 1) {
            throw new IllegalArgumentException("line must be positive");
        }
        Objects.requireNonNull(rawKey, "rawKey");
        Objects.requireNonNull(normalizedKey, "normalizedKey");
        Objects.requireNonNull(value, "value");
        if (rawKey.isBlank() || normalizedKey.isBlank()) {
            throw new IllegalArgumentException("legacy keys must not be blank");
        }
    }
}
