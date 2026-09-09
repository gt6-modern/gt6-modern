// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

/** Four source open-pot material predicates, independent of adjustable capacity. */
public final class MeasuringPotFluidPolicy {
    private MeasuringPotFluidPolicy() { }
    public static boolean allows(int legacyId, long materialMeltingPoint, CeramicJugFluid fluid) {
        if (fluid == null || fluid.phase() != CeramicJugFluid.Phase.LIQUID || fluid.plasma() || fluid.powerConducting()) return false;
        long maximum = switch (legacyId) {
            case 32738 -> materialMeltingPoint;
            case 32743, 32744, 32077 -> materialMeltingPoint - 50;
            default -> throw new IllegalArgumentException("Unknown measuring pot: " + legacyId);
        };
        boolean acidProof = legacyId == 32743 || legacyId == 32744;
        boolean magicProof = legacyId == 32744 || legacyId == 32077;
        return fluid.temperatureKelvin() <= maximum && (!fluid.acid() || acidProof) && (!fluid.magic() || magicProof);
    }
}
