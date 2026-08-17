// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.worldgen.audit;

import java.util.Locale;

/** Explicit audit modes; a report must never blur baseline and replacement evidence. */
public enum WorldgenAuditMode {
    VANILLA_BASELINE,
    GT6_REPLACEMENT;

    public static WorldgenAuditMode parse(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Worldgen audit mode must not be blank");
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                "Unknown worldgen audit mode: " + value,
                exception
            );
        }
    }

    public String serializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
