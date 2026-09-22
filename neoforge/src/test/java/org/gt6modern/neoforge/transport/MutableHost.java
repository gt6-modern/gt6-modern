// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.util.EnumSet;
import net.minecraft.core.Direction;

/** Test transport host with per-side open/close connectivity. */
final class MutableHost implements TransportNodeHost {
    private final EnumSet<Direction> openSides = EnumSet.allOf(Direction.class);

    @Override
    public boolean canConnectTransport(Direction side, TransportNodeHost neighbor) {
        return openSides.contains(side) && neighbor instanceof MutableHost;
    }
}
