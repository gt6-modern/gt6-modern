// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.multiblock;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Pure controller-side record of which parts are currently bound to it.
 *
 * <p>Legacy anchor: the controller is the authoritative side; parts point at
 * it and re-bind via {@code checkAndSetTarget} on every structure check. The
 * port keeps the part set in the controller and derives bind/unbind changes
 * so the platform layer can sync only the delta ({@link Diff}).</p>
 */
public final class MultiblockControllerLink {

    /** Delta between two part sets, for client sync / telemetry. */
    public record Diff(Set<Long> added, Set<Long> removed) {
        public Diff {
            added = Set.copyOf(added);
            removed = Set.copyOf(removed);
        }

        public boolean empty() {
            return added.isEmpty() && removed.isEmpty();
        }
    }

    private final Set<Long> parts = new LinkedHashSet<>();

    /** @return true if the part was not already bound. */
    public boolean bind(long partPos) {
        return parts.add(partPos);
    }

    /** @return true if the part was bound and is now unbound. */
    public boolean unbind(long partPos) {
        return parts.remove(partPos);
    }

    public boolean isBound(long partPos) {
        return parts.contains(partPos);
    }

    public int size() {
        return parts.size();
    }

    public Set<Long> boundParts() {
        return Collections.unmodifiableSet(parts);
    }

    /** Drops every binding; returns the removed positions. */
    public List<Long> clearAll() {
        List<Long> removed = new ArrayList<>(parts);
        parts.clear();
        return removed;
    }

    /** Reconciles towards the desired part set; returns the delta to sync. */
    public Diff reconcile(Set<Long> desired) {
        Set<Long> added = new LinkedHashSet<>(desired);
        Set<Long> removed = new LinkedHashSet<>();
        for (Long current : parts) {
            if (!desired.contains(current)) {
                removed.add(current);
            } else {
                added.remove(current);
            }
        }
        parts.addAll(added);
        parts.removeAll(removed);
        return new Diff(added, removed);
    }
}
