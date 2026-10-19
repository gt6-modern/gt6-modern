// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport.energy;

/** Pinned MultiTileEntityAxle accounting. A host tick, not an observation, publishes its last transfer. */
public final class RotationalAxleState {
    private final long maximumSpeed;
    private final long maximumPower;
    private long ticks;
    private long transferredSpeed;
    private long transferredPower;
    private long transferredEnergy;
    private long transferredLast;
    private int rotation;
    private int previousRotation;
    private boolean broken;

    public RotationalAxleState(long maximumSpeed, long maximumPower) {
        if (maximumSpeed <= 0 || maximumPower <= 0) throw new IllegalArgumentException("Positive axle limits required");
        Math.multiplyExact(maximumSpeed, maximumPower);
        this.maximumSpeed = maximumSpeed;
        this.maximumPower = maximumPower;
    }

    public long maximumSpeed() { return maximumSpeed; }
    public long maximumPower() { return maximumPower; }
    public long maximumUnits() { return maximumSpeed * maximumPower; }
    public long transferredLast() { return transferredLast; }
    public long transferredPower() { return transferredPower; }
    public int rotation() { return rotation; }
    public boolean broken() { return broken; }
    public boolean ready() { return ticks > 0 && !broken; }
    public boolean spinningUp() { return previousRotation == 0; }

    public void tick() {
        if (ticks < Long.MAX_VALUE) ticks++;
        if (transferredSpeed == 0 && ticks > 5) rotation = 0;
        transferredLast = transferredEnergy;
        transferredEnergy = transferredSpeed = transferredPower = 0;
        previousRotation = rotation;
    }

    /** Before routing: direction is receiver-relative, even if the downstream receiver refuses. */
    public void rotate(long speed, boolean positiveAxisEntry) {
        if (speed == 0 || speed == Long.MIN_VALUE) throw new IllegalArgumentException("Invalid speed");
        rotation = speed < 0 ? (positiveAxisEntry ? 2 : 1) : (positiveAxisEntry ? 1 : 2);
    }

    /**
     * After real downstream execution, or the source's explicit spin-up consumption.
     * Overload consumes the original offer and pops the axle, even after short downstream delivery.
     */
    public long account(long speed, long offeredPower, long acceptedPower) {
        if (speed == 0 || speed == Long.MIN_VALUE || offeredPower <= 0
                || acceptedPower < 0 || acceptedPower > offeredPower) throw new IllegalArgumentException("Invalid transfer");
        Math.multiplyExact(Math.abs(speed), offeredPower);
        if (!ready()) return 0;
        transferredSpeed = addSaturated(transferredSpeed, speed);
        transferredPower = addSaturated(transferredPower, acceptedPower);
        transferredEnergy = addSaturated(transferredEnergy, Math.multiplyExact(Math.abs(speed), acceptedPower));
        if (Math.abs(speed) > maximumSpeed || transferredPower > maximumPower) {
            broken = true;
            return offeredPower;
        }
        return acceptedPower;
    }

    /** Only the visual latch persists in the pinned source. No transfer, tick age or send authority survives load. */
    public void restoreRotation(int visual) {
        if (visual < 0 || visual > 2) throw new IllegalArgumentException("Invalid rotation latch");
        rotation = visual;
        previousRotation = 0;
        ticks = transferredSpeed = transferredPower = transferredEnergy = transferredLast = 0;
        broken = false;
    }

    private static long addSaturated(long a, long b) {
        long result = a + b;
        return ((a ^ result) & (b ^ result)) < 0 ? (a < 0 ? Long.MIN_VALUE : Long.MAX_VALUE) : result;
    }
}
