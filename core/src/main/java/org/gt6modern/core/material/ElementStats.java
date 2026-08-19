// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.material;

import java.util.Objects;
import java.util.regex.Pattern;

/** Element identity values needed by the starter catalog. */
public record ElementStats(String symbol, int protons, int neutrons) {
    private static final Pattern SYMBOL = Pattern.compile("[A-Z][a-z]?");

    public ElementStats {
        Objects.requireNonNull(symbol, "symbol");
        if (!SYMBOL.matcher(symbol).matches()) {
            throw new IllegalArgumentException("Invalid element symbol: " + symbol);
        }
        if (protons <= 0) {
            throw new IllegalArgumentException("Protons must be positive");
        }
        if (neutrons < 0) {
            throw new IllegalArgumentException("Neutrons must not be negative");
        }
    }
}
