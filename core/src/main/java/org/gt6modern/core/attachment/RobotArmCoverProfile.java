// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.gt6modern.core.registry.NamespacedId;

/** The ten CoverRobotArm registrations in pinned MultiItemTechnological L48-53. */
public record RobotArmCoverProfile(int tier, int legacyMeta, int timing) {
    public static final int TRANSFER_LIMIT = 64;
    public static final long SCREWDRIVER_WORK = 200;
    public static final long CROWBAR_WORK = 10_000;
    private static final List<RobotArmCoverProfile> PROFILES = List.of(
        new RobotArmCoverProfile(0, 12080, 512),
        new RobotArmCoverProfile(1, 12081, 256),
        new RobotArmCoverProfile(2, 12082, 128),
        new RobotArmCoverProfile(3, 12083, 64),
        new RobotArmCoverProfile(4, 12084, 32),
        new RobotArmCoverProfile(5, 12085, 16),
        new RobotArmCoverProfile(6, 12086, 8),
        new RobotArmCoverProfile(7, 12087, 4),
        new RobotArmCoverProfile(8, 12088, 2),
        new RobotArmCoverProfile(9, 12089, 1)
    );
    private static final Map<AttachmentId, RobotArmCoverProfile> BY_ID = PROFILES.stream()
        .collect(Collectors.toUnmodifiableMap(RobotArmCoverProfile::id, Function.identity()));

    public RobotArmCoverProfile {
        if (tier < 0 || tier > 9 || legacyMeta != 12080 + tier || timing != (512 >> tier)) {
            throw new IllegalArgumentException("Not a pinned RobotArm registration");
        }
    }

    public static List<RobotArmCoverProfile> all() { return PROFILES; }

    /** Exact identity matching, never class-name, prefix or tier inference. */
    public static Optional<RobotArmCoverProfile> find(AttachmentId id) {
        return Optional.ofNullable(BY_ID.get(id));
    }

    public AttachmentId id() { return AttachmentId.gt6Modern("cover_robot_arm_" + legacyMeta); }
    public NamespacedId itemId() {
        return new NamespacedId("gt6modern", "standalone_multi_item_technological_" + legacyMeta);
    }

    /** Uses the server-wide phase, including a wrapped signed server tick counter. */
    public boolean due(long serverTick) { return Math.floorMod(serverTick, timing) == 0; }

    public static final long MONKEYWRENCH_WORK = 1_000;
    public static final long MAGNIFYING_GLASS_WORK = 1;

    /** Signed source value; direction and selected endpoint are independent. No sided-index mapping. */
    public record Configuration(short selection, boolean outward) {
        public boolean selectsSource() { return selection < 0; }
        public int rawSlot() { return selectsSource() ? -1 - selection : selection; }
        public boolean selectsHost() { return selectsSource() == outward; }

        public Configuration monkeywrench(boolean itemPipe) {
            return itemPipe
                ? new Configuration((short) (selection >= 0 ? -1 - selection : selection), false)
                : new Configuration(selection, !outward);
        }

        public Configuration screwdriver(boolean sneaking, boolean itemPipe) {
            int maximum = itemPipe ? -1 : Short.MAX_VALUE;
            int next = Math.max(Short.MIN_VALUE, Math.min(maximum, selection + (sneaking ? -1 : 1)));
            return new Configuration((short) next, outward);
        }
    }

    public Configuration initialConfiguration(boolean itemPipe) {
        return new Configuration((short) (itemPipe ? -1 : 0), !itemPipe);
    }
}
