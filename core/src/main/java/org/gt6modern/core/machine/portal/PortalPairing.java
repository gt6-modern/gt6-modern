// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.portal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Pairing registry for one portal channel: the pure equivalent of the legacy
 * per-class static portal lists plus the {@code mTarget} bookkeeping.
 *
 * <p>Legacy anchor: {@code addThisPortalToLists} adds the portal to its side
 * list, re-runs {@code findTargetPortal} on the whole opposite list, then on
 * itself; {@code removeThisPortalFromLists} drops the portal and re-finds the
 * target of every portal that pointed at it; {@code disableThisPortal} clears
 * the pairing. Only active portals hold targets.</p>
 */
public final class PortalPairing {

    private final String channel;
    private final Map<Long, PortalEndpoint> endpoints = new HashMap<>();
    private final Map<Long, Long> targets = new HashMap<>();
    /** Optional observation hook (e.g. BlockEntity::setChanged), fired on link changes. */
    private final Consumer<Long> changeListener;

    public PortalPairing(String channel) {
        this(channel, null);
    }

    public PortalPairing(String channel, Consumer<Long> changeListener) {
        this.channel = java.util.Objects.requireNonNull(channel, "channel");
        this.changeListener = changeListener;
    }

    public String channel() {
        return channel;
    }

    /**
     * Registers (or re-registers with updated state) an endpoint and
     * re-evaluates it plus the whole opposite side, mirroring
     * {@code addThisPortalToLists}. Inactive endpoints stay listed (legacy
     * keeps them in the lists only while active; unregistration happens on
     * disable) but never hold or receive a target.
     */
    public synchronized void register(PortalEndpoint endpoint) {
        PortalEndpoint previous = endpoints.put(endpoint.nodeId(), endpoint);
        if (previous != null && previous.side() != endpoint.side()) {
            // A side flip invalidates stale links on both sides.
            reevaluateAll();
            return;
        }
        if (endpoint.active()) {
            reevaluateOppositeSide(endpoint.side());
            reevaluate(endpoint.nodeId());
        } else {
            clearTarget(endpoint.nodeId());
        }
    }

    /** Legacy {@code removeThisPortalFromLists}: drop the endpoint and re-link dependents. */
    public synchronized void unregister(long nodeId) {
        PortalEndpoint removed = endpoints.remove(nodeId);
        if (removed == null) return;
        clearTarget(nodeId);
        reevaluateOppositeSide(removed.side());
    }

    /** Current target of the given endpoint, or {@code null} when unpaired. */
    public synchronized PortalEndpoint targetOf(long nodeId) {
        Long target = targets.get(nodeId);
        return target == null ? null : endpoints.get(target);
    }

    public synchronized PortalEndpoint endpoint(long nodeId) {
        return endpoints.get(nodeId);
    }

    public synchronized int size() {
        return endpoints.size();
    }

    private void reevaluateOppositeSide(PortalSide side) {
        for (PortalEndpoint endpoint : list(side.opposite())) {
            reevaluate(endpoint.nodeId());
        }
    }

    private void reevaluateAll() {
        for (Long nodeId : List.copyOf(endpoints.keySet())) {
            reevaluate(nodeId);
        }
    }

    private void reevaluate(long nodeId) {
        PortalEndpoint self = endpoints.get(nodeId);
        if (self == null || !self.active()) {
            clearTarget(nodeId);
            return;
        }
        PortalEndpoint target = PortalLinkLogic.selectTarget(
                list(self.side().opposite()), self.x(), self.y(), self.z(),
                PortalLinkLogic.LEGACY_MAX_RANGE_SQUARED);
        setTarget(nodeId, target == null ? null : target.nodeId());
    }

    private void setTarget(long nodeId, Long target) {
        Long current = targets.get(nodeId);
        if (current == null ? target == null : current.equals(target)) return;
        if (target == null) targets.remove(nodeId);
        else targets.put(nodeId, target);
        changed(nodeId);
    }

    private void clearTarget(long nodeId) {
        setTarget(nodeId, null);
        // Every portal that pointed at the removed/cleared endpoint re-finds.
        for (Long dependent : List.copyOf(targets.keySet())) {
            if (Long.valueOf(nodeId).equals(targets.get(dependent))) {
                reevaluate(dependent);
            }
        }
    }

    private List<PortalEndpoint> list(PortalSide side) {
        List<PortalEndpoint> result = new ArrayList<>();
        for (PortalEndpoint endpoint : endpoints.values()) {
            if (endpoint.side() == side) result.add(endpoint);
        }
        return result;
    }

    private void changed(long nodeId) {
        if (changeListener != null) changeListener.accept(nodeId);
    }
}
