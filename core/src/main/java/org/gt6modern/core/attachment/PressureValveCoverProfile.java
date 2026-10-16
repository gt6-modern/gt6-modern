// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.attachment;

import java.util.List;
import java.util.Optional;
import org.gt6modern.core.registry.NamespacedId;

/** Pure PressureValve2000 contracts consumed by the finite platform runtime. CoverPressureValve L44-63. */
public final class PressureValveCoverProfile {
    public static final int LEGACY_META = 2000;
    public static final long CROWBAR_WORK = 10_000;
    private static final PressureValveCoverProfile PROFILE = new PressureValveCoverProfile();
    private static final AttachmentId ID = AttachmentId.gt6Modern("cover_pressure_valve");
    private PressureValveCoverProfile() {}
    public static List<PressureValveCoverProfile> all() { return List.of(PROFILE); }
    public static Optional<PressureValveCoverProfile> find(AttachmentId id) {
        return ID.equals(id) ? Optional.of(PROFILE) : Optional.empty();
    }
    public AttachmentId id() { return ID; }
    public NamespacedId itemId() { return new NamespacedId("gt6modern", "standalone_multi_item_technological_2000"); }
    /** Generic FLUID eligibility is insufficient: the runtime must check the exact pipe shape. */
    public boolean canAttach(boolean fluidPipe, int tanks, boolean adjacentFluidPipe) {
        return fluidPipe && tanks == 1 && !adjacentFluidPipe;
    }
    public boolean interceptConnect(boolean adjacentFluidPipe) { return adjacentFluidPipe; }
    /** Called in post-tick using host-local age, not the server-wide phase clock. */
    public boolean active(boolean serverSide, boolean stopped, long localAge, boolean fluidPipe) {
        return serverSide && !stopped && localAge > 2 && fluidPipe;
    }
    public enum Destination { NONE, ADJACENT_TANK, GAS_EXHAUST }
    /** Select before transfer. An existing refusing tank must never fall back to exhaust. */
    public Destination destination(boolean full, boolean adjacentTank, boolean gas, boolean collisionBox) {
        if (!full) return Destination.NONE;
        if (adjacentTank) return Destination.ADJACENT_TANK;
        return gas && !collisionBox ? Destination.GAS_EXHAUST : Destination.NONE;
    }
    /** Raw temperature magnitude only. Platform runtime supplies entity eligibility/protection and world effects.
     * Input is FL.temperature(tTank.getFluid()), not pipe-wall temperature. UT L2983-2986. */
    public float thermalDamage(long fluidKelvin) {
        if (fluidKelvin > 320) return Math.max(1, Math.min(10, 2.0F * (fluidKelvin - 300) / 50.0F));
        if (fluidKelvin < 260) return Math.max(1, Math.min(10, 2.0F * (270 - fluidKelvin) / 25.0F));
        return 0;
    }
}
