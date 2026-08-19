// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

/** Hazards of a fluid offered to one catalog pipe. */
public record TransportMediumProperties(
    long temperatureKelvin,
    boolean gas,
    boolean acid,
    boolean plasma,
    boolean magic,
    boolean flammable
) {
    public TransportMediumProperties {
        if (temperatureKelvin < 0) {
            throw new IllegalArgumentException("Fluid temperature must be non-negative");
        }
    }
}
