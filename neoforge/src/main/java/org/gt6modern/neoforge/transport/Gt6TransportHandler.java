// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import org.gt6modern.core.energy.EnergyConductionResult;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportMediumProperties;
import org.gt6modern.core.transport.TransportReservation;

/** Sided platform view of a catalog transport node. */
public interface Gt6TransportHandler {
    TransportCatalogEntry definition();
    TransportReservation reserve(long offeredUnits, boolean simulate);
    boolean accepts(TransportMediumProperties medium);
    EnergyConductionResult transferEnergy(EnergyPacket packet, boolean simulate);
    int redstoneSignal();
    void setRedstoneSignal(int signal);
}
