// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.List;
import java.util.Optional;
import java.util.function.IntBinaryOperator;
import org.gt6modern.core.registry.NamespacedId;

/** Source-only CoverVent contract; no installed-cover or world consumer. */
public final class VentCoverProfile {
    public static final int LEGACY_META = 1022;
    public static final int PERIOD = 360;
    public static final int AIR_AMOUNT = 256_000;
    public static final int ANY_SIDE = 6;
    public static final long CROWBAR_WORK = 10_000;
    private static final VentCoverProfile PROFILE = new VentCoverProfile();
    private static final AttachmentId ID = AttachmentId.gt6Modern("cover_vent");

    private VentCoverProfile() {}
    public static List<VentCoverProfile> all() { return List.of(PROFILE); }
    public static Optional<VentCoverProfile> find(AttachmentId id) {
        return ID.equals(id) ? Optional.of(PROFILE) : Optional.empty();
    }
    public AttachmentId id() { return ID; }
    public NamespacedId itemId() {
        return new NamespacedId("gt6modern", "standalone_multi_item_technological_1022");
    }
    public AttachmentHostRequirement hostRequirement() { return AttachmentHostRequirement.FLUID; }
    public boolean canAttach(boolean ticking, boolean fluidHandler) { return ticking && fluidHandler; }

    /** Legacy face numbers 0..5; signed Java remainder on the global server clock. */
    public boolean due(long serverTick, int side) {
        checkSide(side);
        return serverTick % PERIOD == 30 + 60 * side;
    }
    public boolean canCollect(long serverTick, int side, boolean serverSide, boolean stopped,
                              boolean fluidHandler, boolean collectableAir) {
        return due(serverTick, side) && serverSide && !stopped && fluidHandler && collectableAir;
    }

    /** Only the three source-native dimensions. Custom biome/planet resolution remains OPEN. */
    public Optional<NamespacedId> nativeAir(NamespacedId dimension) {
        return switch (dimension.toString()) {
            case "minecraft:overworld" -> Optional.of(new NamespacedId("gt6modern", "air"));
            case "minecraft:the_nether" -> Optional.of(new NamespacedId("gt6modern", "netherair"));
            case "minecraft:the_end" -> Optional.of(new NamespacedId("gt6modern", "enderair"));
            default -> Optional.empty();
        };
    }

    /** FL.fill_ tries covered face then ANY, stopping at the first positive actual fill.
     * A partial positive fill is final; it never tops up through ANY or visits six faces.
     * This pure callback contract does not discover capabilities or mutate a world. */
    public int firstAcceptedFill(int side, IntBinaryOperator fill) {
        checkSide(side);
        int accepted = fill.applyAsInt(side, AIR_AMOUNT);
        if (accepted > 0) return accepted;
        accepted = fill.applyAsInt(ANY_SIDE, AIR_AMOUNT);
        return Math.max(0, accepted);
    }
    private static void checkSide(int side) {
        if (side < 0 || side > 5) throw new IllegalArgumentException("Not a physical cover face");
    }
}
