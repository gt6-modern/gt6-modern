// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;

/** Pinned MultiTileEntityGearBox geometry, signed whole-packet accounting and tick publication. */
public final class CustomGearboxState {
    private final long maximumSpeed;
    private int configuration;
    private boolean jammed;
    private boolean usedGear;
    private boolean ignoringPower;
    private long ticks;
    private long currentSpeed;
    private long currentPower;
    private long transferredLast;
    private int inputSides;
    private int lastInputSides;
    private int rotationData;
    private int order;
    private boolean emitting;

    /** Side numbers are down/up/north/south/west/east; output speeds are receiver-relative. */
    @FunctionalInterface public interface Output {
        long accept(int side, long signedSpeed, long packets);
    }
    /** A break event clears the configuration once; the platform owns scrap RNG and item drops. */
    public record Injection(long acceptedPackets, int brokenGearCount, boolean overspeedBreak) { }

    public CustomGearboxState(CustomGearboxDefinition definition) {
        maximumSpeed = Objects.requireNonNull(definition, "definition").maximumSpeed();
    }

    public int configuration() { return configuration; }
    public int gearMask() { return configuration & 63; }
    public int axleAxis() { return configuration >>> 6; }
    public boolean jammed() { return jammed; }
    public boolean gearsWork() { return validGeometry(configuration); }
    public int rotationData() { return rotationData; }
    public long transferredLast() { return transferredLast; }
    public int lastInputSides() { return lastInputSides; }
    public long currentPower() { return currentPower; }
    public long currentSpeed() { return currentSpeed; }

    /** A paid assembly change resets running energy and unjams, without restarting the age grace. */
    public void configure(int value) {
        requireConfiguration(value);
        configuration = value;
        jammed = false;
        clearTransient();
    }

    /** World restore keeps only assembly and jam. No power, tick age or telemetry is replayed. */
    public void restore(int value, boolean stopped) {
        configure(value);
        jammed = stopped;
        ticks = 0;
    }

    /** Source switch/controller operation; a jammed tick discards the running buffer. */
    public void setJammed(boolean value) { jammed = value; }

    public boolean connected(int side) {
        requireSide(side);
        return hasGear(side) || onAxis(side);
    }

    /** Source eight-bit configuration: six face bits, then none/X/Y/Z in the upper two bits. */
    public static boolean validGeometry(int configuration) {
        requireConfiguration(configuration);
        int mask = configuration & 63;
        int count = Integer.bitCount(mask);
        if (count <= 1) return true;
        int axisMask = axisMask(configuration >>> 6);
        if (count == 2) {
            boolean opposite = mask == 3 || mask == 12 || mask == 48;
            return !opposite || (mask & axisMask) != 0;
        }
        if (count <= 4) {
            if (axisMask != 0 && (mask & axisMask) == axisMask) return false;
            return (mask & 3) == 0 || (mask & 12) == 0 || (mask & 48) == 0;
        }
        return false;
    }

    /** Simulation never calls a receiver or modifies assembly, jam, rotation, age or accounting. */
    public Injection inject(int side, long signedSpeed, long packets, boolean simulate, Output output) {
        requireSide(side);
        if (signedSpeed == 0 || signedSpeed == Long.MIN_VALUE || packets <= 0)
            throw new IllegalArgumentException("Invalid rotational packet offer");
        long speed = Math.abs(signedSpeed);
        Math.multiplyExact(speed, packets);
        if (emitting || jammed || !connected(side)) return accepted(0);
        // Only a compatible buffered merge needs a representable combined RU value.
        // This is a mathematical long boundary, not a transport throughput budget.
        if (usedGear && !ignoringPower && speed <= maximumSpeed && gearsWork()
                && !(onAxis(side) && !hasGear(side) && !hasGear(side ^ 1))
                && rotations(side, signedSpeed < 0) == rotationData) {
            long minimumSpeed = Math.min(speed, currentSpeed);
            packets = Math.min(packets, Long.MAX_VALUE / minimumSpeed - currentPower);
            if (packets == 0) return accepted(0);
        }
        if (simulate) return accepted(ignoringPower ? 0 : packets);
        Objects.requireNonNull(output, "output");
        inputSides |= 1 << side;
        if (speed > maximumSpeed) {
            if (ticks < 10) return accepted(packets);
            int brokenGears = Integer.bitCount(gearMask());
            configuration = 0;
            clearTransient();
            return new Injection(packets, brokenGears, true);
        }
        if (onAxis(side) && !hasGear(side) && !hasGear(side ^ 1))
            return accepted(offer(output, side ^ 1, signedSpeed, packets));
        if (!gearsWork()) return accepted(packets); // The pinned invalid-interlock loss.
        int rotations = rotations(side, signedSpeed < 0);
        if (usedGear) {
            if (rotations != rotationData) {
                rotationData = 0;
                jammed = true;
                return accepted(packets);
            }
            if (ignoringPower) return accepted(0);
            long combined = currentPower + packets;
            long minimumSpeed = Math.min(speed, currentSpeed);
            currentPower = combined;
            currentSpeed = minimumSpeed;
            return accepted(packets);
        }
        rotationData = rotations;
        if (rotations == 0) return accepted(0);
        usedGear = true;
        // Even a rejected fresh input wakes the retained buffer for the following output tick.
        ignoringPower = currentPower > 0;
        if (ignoringPower) return accepted(0);
        currentPower = packets;
        currentSpeed = speed;
        return accepted(packets);
    }

    /** One host tick drains real receivers and publishes the actually emitted RU, not input quotes. */
    public void tick(Output output) {
        Objects.requireNonNull(output, "output");
        if (ticks < Long.MAX_VALUE) ticks++;
        if (jammed || !gearsWork()) currentPower = 0;
        long before = currentPower;
        if (usedGear && currentPower > 0) {
            int deferredSides = 0;
            boolean progress = true;
            while (progress) {
                progress = false;
                long usable = Math.max(1, currentPower / 3);
                for (int i = 0; i < 6; i++) {
                    int side = (order + i) % 6;
                    if (((inputSides | deferredSides) & (1 << side)) != 0) continue;
                    long speed = outputSpeed(side);
                    if (speed == 0) continue;
                    long offered = Math.min(usable, currentPower);
                    long used = offer(output, side, speed, offered);
                    currentPower -= used;
                    // A legal handler can accept only one packet per call indefinitely. Treat
                    // short acceptance as backpressure for this tick, not permission to spin.
                    // Full acceptors retain the source's geometric /3 redistribution; residue
                    // keeps the existing fresh-input wake rule. See D188, decision 5.
                    if (used < offered) deferredSides |= 1 << side;
                    if (currentPower == 0) { progress = false; break; }
                    if (used > 0) progress = true;
                }
                order = (order + 1) % 6;
            }
        }
        transferredLast = Math.multiplyExact(before - currentPower, currentSpeed);
        if (!usedGear) rotationData &= ~64;
        lastInputSides = inputSides;
        inputSides = 0;
        usedGear = false;
    }

    private long outputSpeed(int side) {
        if (hasGear(side)) return (rotationData & (1 << side)) != 0 ? currentSpeed : -currentSpeed;
        if (onAxis(side) && hasGear(side ^ 1))
            return (rotationData & (1 << (side ^ 1))) == 0 ? currentSpeed : -currentSpeed;
        return 0;
    }

    private int rotations(int side, boolean negative) {
        int data = negative ? 1 << side : 0;
        if (onAxis(side)) {
            if (!negative) data |= 1 << (side ^ 1);
            if (hasGear(side)) {
                if (!negative) data |= gearMask() & ~sideAxisMask(side);
            } else if (hasGear(side ^ 1)) {
                if (negative) data |= gearMask() & ~sideAxisMask(side);
            } else return rotationData;
        } else if (hasGear(side)) {
            if (negative) data |= 1 << (side ^ 1);
            if (!negative) data |= gearMask() & ~sideAxisMask(side);
        } else return rotationData;
        return (data & gearMask()) | 64;
    }

    private void clearTransient() {
        currentSpeed = currentPower = transferredLast = 0;
        inputSides = lastInputSides = rotationData = order = 0;
        ignoringPower = usedGear = false;
    }
    private boolean hasGear(int side) { return (gearMask() & (1 << side)) != 0; }
    private boolean onAxis(int side) { return (axisMask(axleAxis()) & (1 << side)) != 0; }
    private static int sideAxisMask(int side) { return 3 << (side & ~1); }
    private static int axisMask(int axis) { return switch (axis) { case 1 -> 48; case 2 -> 3; case 3 -> 12; default -> 0; }; }
    private static Injection accepted(long packets) { return new Injection(packets, 0, false); }
    /** A live portal can synchronously route an offer back into this same owner. */
    private long offer(Output output, int side, long speed, long packets) {
        emitting = true;
        try {
            return checkedAccepted(output.accept(side, speed, packets), packets);
        } finally {
            emitting = false;
        }
    }
    private static long checkedAccepted(long used, long offered) {
        if (used < 0 || used > offered) throw new IllegalArgumentException("Receiver returned invalid packet count");
        return used;
    }
    private static void requireSide(int side) {
        if (side < 0 || side > 5) throw new IllegalArgumentException("Invalid side");
    }
    private static void requireConfiguration(int value) {
        if (value < 0 || value > 255) throw new IllegalArgumentException("Invalid gearbox configuration");
    }
}
