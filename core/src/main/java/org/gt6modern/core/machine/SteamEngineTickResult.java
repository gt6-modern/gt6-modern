// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

/** Exact accounting for one server-side steam-to-kinetic conversion tick. */
public record SteamEngineTickResult(
    long conversions,
    long steamConsumedMb,
    long kineticProduced,
    long conversionLoss,
    long condensateProducedMb,
    long condensateStoredMb,
    long condensateDiscardedMb
) {
    public SteamEngineTickResult {
        if (conversions < 0 || steamConsumedMb < 0 || kineticProduced < 0
            || conversionLoss < 0 || condensateProducedMb < 0
            || condensateStoredMb < 0 || condensateDiscardedMb < 0) {
            throw new IllegalArgumentException("Steam conversion accounting cannot be negative");
        }
        if (condensateProducedMb != condensateStoredMb + condensateDiscardedMb) {
            throw new IllegalArgumentException("Condensate storage/loss must equal production");
        }
    }

    public boolean converted() {
        return conversions > 0;
    }

    public static SteamEngineTickResult idle() {
        return new SteamEngineTickResult(0, 0, 0, 0, 0, 0, 0);
    }
}
