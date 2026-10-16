// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.gt6modern.core.registry.NamespacedId;

/** Ten pinned CoverPump registrations, MultiItemTechnological L48–50 / CoverPump L52–74. */
public record PumpCoverProfile(int tier, int legacyMeta, int throughput) {
    public static final int PERIOD = 20;
    public static final int PHASE = 5;
    public static final long SCREWDRIVER_WORK = 1_000;
    public static final long CROWBAR_WORK = 10_000;
    private static final List<PumpCoverProfile> PROFILES = List.of(
        new PumpCoverProfile(0, 12020, 250),
        new PumpCoverProfile(1, 12021, 1_000),
        new PumpCoverProfile(2, 12022, 4_000),
        new PumpCoverProfile(3, 12023, 16_000),
        new PumpCoverProfile(4, 12024, 64_000),
        new PumpCoverProfile(5, 12025, 256_000),
        new PumpCoverProfile(6, 12026, 1_024_000),
        new PumpCoverProfile(7, 12027, 4_096_000),
        new PumpCoverProfile(8, 12028, 16_384_000),
        new PumpCoverProfile(9, 12029, 65_536_000)
    );
    private static final Map<AttachmentId, PumpCoverProfile> BY_ID = PROFILES.stream()
        .collect(Collectors.toUnmodifiableMap(PumpCoverProfile::id, Function.identity()));
    private static final List<String> TIER_NAMES = List.of(
        "ULV", "LV", "MV", "HV", "EV", "IV", "LuV", "ZPM", "UV", "PUV1");

    public PumpCoverProfile {
        if (tier < 0 || tier > 9 || legacyMeta != 12020 + tier || throughput != (250 << (2 * tier))) {
            throw new IllegalArgumentException("Not a pinned Pump registration");
        }
    }

    public static List<PumpCoverProfile> all() { return PROFILES; }

    /** Exact registered identity, not a class-name or prefix test. */
    public static Optional<PumpCoverProfile> find(AttachmentId id) {
        return Optional.ofNullable(BY_ID.get(id));
    }

    public AttachmentId id() { return AttachmentId.gt6Modern("cover_pump_" + legacyMeta); }
    public NamespacedId itemId() {
        return new NamespacedId("gt6modern", "standalone_multi_item_technological_" + legacyMeta);
    }
    public String tierName() { return TIER_NAMES.get(tier); }

    /** Caller supplies the global server tick, never a host age or dimension game time. */
    public boolean due(long serverTick) { return Math.floorMod(serverTick, PERIOD) == PHASE; }
    public boolean defaultOutward(boolean fluidPipe) { return !fluidPipe; }

    /** Pipe screwdriver clicks are successful tool operations but always select import. */
    public boolean configuredOutward(boolean currentOutward, boolean fluidPipe) {
        return !fluidPipe && !currentOutward;
    }
}
