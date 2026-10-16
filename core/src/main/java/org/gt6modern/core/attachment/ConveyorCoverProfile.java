// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.gt6modern.core.registry.NamespacedId;

/** The ten CoverConveyor registrations in pinned MultiItemTechnological L48-51. */
public record ConveyorCoverProfile(int tier, int legacyMeta, int timing) {
    public static final int TRANSFER_LIMIT = 64;
    public static final long SCREWDRIVER_WORK = 1_000;
    public static final long CROWBAR_WORK = 10_000;
    private static final List<ConveyorCoverProfile> PROFILES = List.of(
        new ConveyorCoverProfile(0, 12040, 512),
        new ConveyorCoverProfile(1, 12041, 256),
        new ConveyorCoverProfile(2, 12042, 128),
        new ConveyorCoverProfile(3, 12043, 64),
        new ConveyorCoverProfile(4, 12044, 32),
        new ConveyorCoverProfile(5, 12045, 16),
        new ConveyorCoverProfile(6, 12046, 8),
        new ConveyorCoverProfile(7, 12047, 4),
        new ConveyorCoverProfile(8, 12048, 2),
        new ConveyorCoverProfile(9, 12049, 1)
    );
    private static final Map<AttachmentId, ConveyorCoverProfile> BY_ID = PROFILES.stream()
        .collect(Collectors.toUnmodifiableMap(ConveyorCoverProfile::id, Function.identity()));

    public ConveyorCoverProfile {
        if (tier < 0 || tier > 9 || legacyMeta != 12040 + tier || timing != (512 >> tier)) {
            throw new IllegalArgumentException("Not a pinned Conveyor registration");
        }
    }

    public static List<ConveyorCoverProfile> all() { return PROFILES; }

    /** Exact identity matching, never class-name, prefix or tier inference. */
    public static Optional<ConveyorCoverProfile> find(AttachmentId id) {
        return Optional.ofNullable(BY_ID.get(id));
    }

    public AttachmentId id() { return AttachmentId.gt6Modern("cover_conveyor_" + legacyMeta); }
    public NamespacedId itemId() {
        return new NamespacedId("gt6modern", "standalone_multi_item_technological_" + legacyMeta);
    }

    /** Uses the server-wide phase, including a wrapped signed server tick counter. */
    public boolean due(long serverTick) { return Math.floorMod(serverTick, timing) == 0; }

    public boolean defaultOutward(boolean itemPipe) { return !itemPipe; }

    /** Source screwdriver behavior: item pipes remain import-only. */
    public boolean configuredOutward(boolean currentOutward, boolean itemPipe) {
        return !itemPipe && !currentOutward;
    }
}
