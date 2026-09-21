// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.gt6modern.core.machine.portal.PortalRedstoneRelay;

/**
 * Runtime registry of the per-portal redstone relay states, keyed by the
 * stable pairing node id. The paired portal writes staged samples through
 * {@link #stage} even across dimensions, without holding a BlockEntity
 * reference — the modern equivalent of the legacy direct writes into
 * {@code mTarget.xRedstone/xComparator[OPOS[tSide]]}. Each portal commits and
 * emits its own staged values from its own server tick, so block updates run
 * in the emitting portal's level.
 *
 * <p>States are in-memory only: registration follows {@code PortalRuntime}
 * register/unregister, mirroring the legacy static portal lists cleared on
 * server start/stop.</p>
 */
public final class PortalRedstoneChannels {

    private static final Map<Long, PortalRedstoneRelay> RELAYS = new ConcurrentHashMap<>();

    private PortalRedstoneChannels() {
    }

    /** Registers (or returns the existing) relay state for the portal node. */
    public static PortalRedstoneRelay register(long nodeId) {
        if (nodeId < 0) throw new IllegalArgumentException("nodeId: " + nodeId);
        return RELAYS.computeIfAbsent(nodeId, key -> new PortalRedstoneRelay());
    }

    public static void unregister(long nodeId) {
        RELAYS.remove(nodeId);
    }

    public static PortalRedstoneRelay relay(long nodeId) {
        return RELAYS.get(nodeId);
    }

    /**
     * Stages one sampled face into the target portal's relay; writes to an
     * unregistered (unloaded/removed) target are silently dropped, matching
     * the legacy stale-{@code mTarget} behaviour.
     */
    public static void stage(long nodeId, int face, int redstone, int comparator) {
        PortalRedstoneRelay relay = RELAYS.get(nodeId);
        if (relay != null) relay.stage(face, redstone, comparator);
    }

    /** Test reset; clears every registered relay state. */
    public static void resetAll() {
        RELAYS.clear();
    }
}
