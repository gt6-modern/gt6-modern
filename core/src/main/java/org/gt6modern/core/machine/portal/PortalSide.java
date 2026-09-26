// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.portal;

/**
 * Which side of a paired portal channel an endpoint sits on.
 *
 * <p>Legacy anchor: every {@code MultiTileEntityMiniPortal*} subclass keeps two
 * static lists ({@code sListWorldSide} and the destination-side list, e.g.
 * {@code sListTwilightSide}); a portal only ever pairs with the opposite list.</p>
 */
public enum PortalSide {
    A,
    B;

    public PortalSide opposite() {
        return this == A ? B : A;
    }
}
