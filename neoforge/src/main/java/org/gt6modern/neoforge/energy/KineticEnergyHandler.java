// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.energy;

import org.gt6modern.core.energy.EnergyPacket;

/** Sided platform boundary for whole signed KU packets. */
@FunctionalInterface
public interface KineticEnergyHandler {
    /** Returns the number of whole packets accepted. */
    long receive(EnergyPacket packet, boolean simulate);
}
