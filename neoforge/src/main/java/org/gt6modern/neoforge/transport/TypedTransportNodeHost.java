// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.Direction;
import org.gt6modern.core.transport.TransportType;

/** A transport host whose family identity supplies the default connection policy. */
public interface TypedTransportNodeHost extends TransportNodeHost {
    TransportType transportType();

    @Override
    default boolean canConnectTransport(Direction side, TransportNodeHost neighbor) {
        return side != null
            && neighbor instanceof TypedTransportNodeHost typedNeighbor
            && transportType().familyId().equals(typedNeighbor.transportType().familyId());
    }
}
