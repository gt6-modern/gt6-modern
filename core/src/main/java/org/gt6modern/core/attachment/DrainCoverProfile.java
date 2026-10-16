// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.List;
import java.util.Optional;
import org.gt6modern.core.registry.NamespacedId;

/** Pure timing, quantity and gravity contracts. The finite platform consumer owns world mutation.
 * XP, quanta and optional biome/entity compatibility remain OPEN. CoverDrain L64-224. */
public final class DrainCoverProfile {
    public static final int LEGACY_META = 1020;
    public static final int SPECIAL_WATER_AMOUNT = 16_000;
    public static final long CROWBAR_WORK = 10_000;
    private static final DrainCoverProfile PROFILE = new DrainCoverProfile();
    private static final AttachmentId ID = AttachmentId.gt6Modern("cover_drain");
    private DrainCoverProfile() {}
    public static List<DrainCoverProfile> all() { return List.of(PROFILE); }
    public static Optional<DrainCoverProfile> find(AttachmentId id) {
        return ID.equals(id) ? Optional.of(PROFILE) : Optional.empty();
    }
    public AttachmentId id() { return ID; }
    public NamespacedId itemId() { return new NamespacedId("gt6modern", "standalone_multi_item_technological_1020"); }
    public AttachmentHostRequirement hostRequirement() { return AttachmentHostRequirement.FLUID; }
    public boolean canAttach(boolean ticking, boolean fluidHandler) { return ticking && fluidHandler; }
    public boolean active(boolean serverSide, boolean stopped, boolean fluidHandler) {
        return serverSide && !stopped && fluidHandler;
    }
    public boolean rainDue(long serverTick) { return serverTick % 100 == 10; }
    public boolean xpDue(long serverTick) { return serverTick % 100 == 50; }
    public boolean worldFluidDue(long serverTick, boolean blockUpdate) { return blockUpdate || serverTick % 20 == 5; }
    public boolean entityDue(long serverTick) { return serverTick % 20 == 5; }
    public boolean playerXpDue(long serverTick) { return serverTick % 5 == 0; }
    /** Weather, face obstruction, exposure and supporting block must also be checked by the owner. */
    public long rainAmount(float rainfall, float biomeTemperature, boolean thunder) {
        return rainfall > 0 && biomeTemperature >= 0.2F
            ? (long) Math.max(1, rainfall * 10_000) * (thunder ? 2 : 1) : 0;
    }
    /** Source side indices: down=0, up=1, horizontals=2..5. Ordinary fluids L147. */
    public boolean ordinaryFluidDirection(int side, boolean gas, boolean lighterThanAir) {
        return side >= 0 && side < 6 && (side >= 2 || gas || side == (lighterThanAir ? 0 : 1));
    }
    /** BlockBaseFluid quanta use density direction, without the ordinary gas exception. */
    public boolean quantaDirection(int side, int densityDirection) {
        return side >= 0 && side < 6 && (side >= 2 || side == (densityDirection > 0 ? 0 : 1));
    }
    public int slimeAmount(int slimeSize) { return Math.max(1, slimeSize); }
    public long sewageAmount(float width, float height) { return Math.max(1, (long) (20 * width * width * height)); }
}
