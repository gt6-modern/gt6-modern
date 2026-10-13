// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.UUID;

/** Source Mechanical Safe ownership. An owner is a saved UUID, not an online player. */
public final class MechanicalSafeState {
    public static final int SLOT_COUNT = 15;
    public static final int SLOT_LIMIT = 64;
    private UUID owner;

    public UUID owner() { return owner; }

    /** Pure permission query; rendering, menu validation and probes must never claim a safe. */
    public boolean permits(UUID actor) {
        return owner == null || owner.equals(actor);
    }

    /**
     * Server interaction entry point. The first non-null entity claims an unowned safe.
     * The source also accepts a null query while unclaimed, but it never binds an owner.
     */
    public boolean allowInteraction(UUID actor) {
        if (owner == null && actor != null) owner = actor;
        return permits(actor);
    }

    /** Ordinary placement leaves the safe unclaimed; sneaking claims it immediately. */
    public void placedBy(UUID actor, boolean sneaking) {
        if (sneaking) allowInteraction(actor);
    }

    /** Restores the platform's versioned world state; harvested item state has no owner. */
    public void loadOwner(UUID savedOwner) {
        owner = savedOwner;
    }
}
