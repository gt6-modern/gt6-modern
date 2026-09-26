// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.portal;

import java.util.Objects;

/**
 * One registered portal endpoint in a pairing channel.
 *
 * <p>Legacy anchor: the {@code MultiTileEntityMiniPortal} tile entities
 * themselves are the list members; {@code xCoord/yCoord/zCoord} feed the
 * closest-target scan and {@code mActive} gates pairing. The dimension string
 * replaces the legacy {@code worldObj.provider.dimensionId} checks.</p>
 *
 * @param nodeId    stable runtime identity, unique across restarts of the registry
 * @param channel   portal channel id (legacy: one portal class per channel)
 * @param side      channel side; only opposite sides pair
 * @param dimension dimension the portal lives in
 * @param active    legacy {@code mActive}: activated portals only participate
 */
public record PortalEndpoint(
        long nodeId,
        String channel,
        PortalSide side,
        String dimension,
        int x,
        int y,
        int z,
        boolean active) {

    public PortalEndpoint {
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(side, "side");
        Objects.requireNonNull(dimension, "dimension");
    }

    /** Squared horizontal (XZ) distance to the given coordinates, as the legacy scan uses. */
    public long horizontalDistanceSquared(int px, int pz) {
        long dx = px - x;
        long dz = pz - z;
        return dx * dx + dz * dz;
    }
}
