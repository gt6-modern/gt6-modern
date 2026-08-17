// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.Direction;

/**
 * Server-side BlockEntity contract for a position that participates in a
 * transport topology.
 *
 * <p>Concrete transport families decide compatibility. The lifecycle adapter
 * only asks both endpoints and never invents a connection.</p>
 */
public interface TransportNodeHost {
    boolean canConnectTransport(Direction side, TransportNodeHost neighbor);
}
