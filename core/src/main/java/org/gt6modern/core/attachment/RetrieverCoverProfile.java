// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.gt6modern.core.machine.filter.FilterState.ItemIdentity;
import org.gt6modern.core.registry.NamespacedId;

/** Source preparation only: CoverRetrieverItem L49-149; no routing or installed-cover consumer. */
public final class RetrieverCoverProfile {
    public static final int LEGACY_META = 1031;
    public static final int PERIOD = 20;
    public static final int PHASE = 15;
    public static final int TRANSFER_LIMIT = 64;
    public static final long SCREWDRIVER_WORK = 1_000;
    public static final long SOFT_HAMMER_WORK = 10_000;
    public static final long MAGNIFYING_GLASS_WORK = 1;
    public static final long CROWBAR_WORK = 10_000;
    private static final RetrieverCoverProfile PROFILE = new RetrieverCoverProfile();
    private static final AttachmentId ID = AttachmentId.gt6Modern("cover_retriever_item");

    private RetrieverCoverProfile() {}
    public static List<RetrieverCoverProfile> all() { return List.of(PROFILE); }
    public static Optional<RetrieverCoverProfile> find(AttachmentId id) {
        return ID.equals(id) ? Optional.of(PROFILE) : Optional.empty();
    }
    public AttachmentId id() { return ID; }
    public NamespacedId itemId() {
        return new NamespacedId("gt6modern", "standalone_multi_item_technological_1031");
    }
    public AttachmentHostRequirement hostRequirement() { return AttachmentHostRequirement.ITEM_PIPE; }
    public boolean canAttach(boolean ticking, boolean itemPipe) { return ticking && itemPipe; }

    /** Exact source remainder, on the server-wide clock rather than a host-local timer. */
    public boolean due(long serverTick) { return serverTick % PERIOD == PHASE; }

    /** onStoppedUpdate sets one on resume; stopping itself does not consume an existing marker. */
    public short onStoppedUpdate(short pending, boolean stopped) { return stopped ? pending : (short) 1; }

    public record Attempt(boolean run, short pending) {}

    /** Clear before the scan, even if no transfer succeeds. A blocked entrance keeps the marker. */
    public Attempt beginAttempt(long serverTick, short pending, boolean serverSide,
                                boolean stopped, boolean itemPipe, boolean capacityAvailable) {
        boolean run = serverSide && !stopped && (due(serverTick) || pending != 0)
            && itemPipe && capacityAvailable;
        return new Attempt(run, run ? (short) 0 : pending);
    }

    /** A finite metadata-equivalent identity, using the reviewed Filter-block carrier mapping.
     * Optional data is deliberately discarded. Platform ghost copying/persistence is not implemented here. */
    public record Configuration(ItemIdentity sample, boolean inverted) {
        public Configuration {
            if (sample != null) sample = new ItemIdentity(sample.carrier(), sample.variant(), Map.of());
        }
        public static Configuration empty() { return new Configuration(null, false); }
        public Configuration screwdriver() { return new Configuration(sample, !inverted); }
        public Configuration softHammer() { return new Configuration(null, inverted); }
        public Configuration configureIfEmpty(ItemIdentity held) {
            return sample == null && held != null ? new Configuration(held, inverted) : this;
        }
        public boolean accepts(ItemIdentity candidate) {
            if (candidate == null) return false;
            if (sample == null) return true;
            boolean matches = sample.carrier().equals(candidate.carrier())
                && sample.variant().equals(candidate.variant());
            return matches != inverted;
        }
    }
}
