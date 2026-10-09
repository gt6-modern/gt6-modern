// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport.energy;

import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;

/**
 * Legacy electric wire accounting state. Pure core: no Minecraft imports.
 * Mirrors {@code MultiTileEntityWireElectric} transfer/accounting semantics:
 * per-segment loss, post-loss over-voltage / over-amperage burn accounting,
 * per-tick transfer telemetry, and 512-tick burn counter decay.
 */
public final class ElectricWireState {

    public static final int BURN_LIMIT = 16;

    /** Burn counter decrements once every 512 distinct loaded ticks. */
    public static final int DECAY_PERIOD = 512;

    /** Legacy decay phase: loadedTicks % 512 == 2. */
    public static final int DECAY_PHASE = 2;

    private static final long NOT_TICKED = Long.MIN_VALUE;

    /** Pinned CS.java voltage tiers; index == damage tier. */
    private static final long[] VOLTAGE = {
        8L,
        32L,
        128L,
        512L,
        2_048L,
        8_192L,
        32_768L,
        131_072L,
        524_288L,
        2_097_152L,
        8_388_608L,
        33_554_432L,
        134_217_728L,
        536_870_912L,
        2_147_483_648L,
        8_589_934_592L
    };

    private final long maximumPacketSize;
    private final long packetBandwidth;
    private final long perSegmentLoss;

    private long packetsThisTick;
    private long wattsThisTick;
    private long lastWattage;
    private int burnCounter;

    private long lastAdvanceTick = NOT_TICKED;
    private long loadedTicks;

    public ElectricWireState(long maximumPacketSize, long packetBandwidth, long perSegmentLoss) {
        if (maximumPacketSize <= 0) {
            throw new IllegalArgumentException("maximumPacketSize must be positive");
        }
        if (packetBandwidth <= 0) {
            throw new IllegalArgumentException("packetBandwidth must be positive");
        }
        if (perSegmentLoss < 0) {
            throw new IllegalArgumentException("perSegmentLoss must be non-negative");
        }
        this.maximumPacketSize = maximumPacketSize;
        this.packetBandwidth = packetBandwidth;
        this.perSegmentLoss = perSegmentLoss;
    }

    public long maximumPacketSize() {
        return maximumPacketSize;
    }

    public long packetBandwidth() {
        return packetBandwidth;
    }

    public long perSegmentLoss() {
        return perSegmentLoss;
    }

    public long packetsThisTick() {
        return packetsThisTick;
    }

    public long wattsThisTick() {
        return wattsThisTick;
    }

    public long lastWattage() {
        return lastWattage;
    }

    public int burnCounter() {
        return burnCounter;
    }

    public boolean shouldBurn() {
        return burnCounter >= BURN_LIMIT;
    }

    /**
     * Apply legacy per-segment loss to an EU offer. No mutation. Only EU yields a value;
     * other families yield empty. Post-loss magnitude &le; loss is absorbed (empty).
     * The returned packet keeps the signed direction (post-loss) and packet count.
     */
    public Optional<EnergyPacket> attenuate(EnergyPacket offer) {
        Objects.requireNonNull(offer, "offer");
        EnergyTypeId type = offer.energyType();
        if (!StarterEnergyTypes.ELECTRICITY.equals(type)) {
            return Optional.empty();
        }
        long magnitude = offer.absoluteSize();
        if (magnitude <= perSegmentLoss) {
            return Optional.empty();
        }
        long postLoss = magnitude - perSegmentLoss;
        long signed = offer.signedSize() < 0 ? -postLoss : postLoss;
        return Optional.of(new EnergyPacket(type, signed, offer.packetCount()));
    }

    /**
     * Account an accepted post-loss EU offer (already attenuated; not attenuated again).
     *
     * <ul>
     *   <li>{@code acceptedPackets == 0} yields zero billing and no state effect.</li>
     *   <li>{@code acceptedPackets} must be in {@code [0, offer.packetCount()]}.</li>
     *   <li>Non-EU offers are rejected with {@link IllegalArgumentException}.</li>
     *   <li>Overload: POST-LOSS magnitude &gt; rating OR accumulated accepted packet count
     *       (including this call) &gt; bandwidth. An overloaded call bills the full
     *       {@code offer.packetCount()} (legacy burn loss, even on partial accept) and
     *       increments the burn counter by one (capped at 16).</li>
     *   <li>Telemetry reflects only actually accepted packets.</li>
     *   <li>{@code simulate == true} performs no mutation and predicts the same billed value.</li>
     * </ul>
     */
    public long accountAccepted(EnergyPacket postLossOffer, long acceptedPackets, boolean simulate) {
        Objects.requireNonNull(postLossOffer, "postLossOffer");
        if (!StarterEnergyTypes.ELECTRICITY.equals(postLossOffer.energyType())) {
            throw new IllegalArgumentException("accountAccepted requires an EU (electricity) offer");
        }
        if (acceptedPackets < 0 || acceptedPackets > postLossOffer.packetCount()) {
            throw new IllegalArgumentException("acceptedPackets out of range [0, " + postLossOffer.packetCount() + "]");
        }
        if (acceptedPackets == 0) {
            return 0L;
        }

        long offerMagnitude = postLossOffer.absoluteSize();
        long nextPackets = addSaturated(packetsThisTick, acceptedPackets);
        boolean overloaded = offerMagnitude > maximumPacketSize || nextPackets > packetBandwidth;

        long billed = overloaded ? postLossOffer.packetCount() : acceptedPackets;
        long addedWatts = saturatedMultiply(offerMagnitude, acceptedPackets);

        if (!simulate) {
            packetsThisTick = nextPackets;
            wattsThisTick = addSaturated(wattsThisTick, addedWatts);
            if (overloaded && burnCounter < BURN_LIMIT) {
                burnCounter++;
            }
        }
        return billed;
    }

    /**
     * Advance simulated game time. Idempotent for the same {@code gameTime}.
     *
     * <p>First call ever records the tick without resetting. On an adjacent next tick
     * (gameTime == last + 1) {@code lastWattage} becomes this tick's accumulated wattage;
     * otherwise (gap, including backward time) it becomes 0. Current packets/watts clear.
     * Decay is driven by a per-instance loaded-tick counter incremented once per distinct
     * {@code advanceTick} call, decaying at phase {@value #DECAY_PHASE}. The burn-due check
     * precedes decay, so a due counter stays due.
     */
    public void advanceTick(long gameTime) {
        if (lastAdvanceTick == NOT_TICKED) {
            lastAdvanceTick = gameTime;
            loadedTicks++;
            return;
        }
        if (gameTime == lastAdvanceTick) {
            return;
        }
        loadedTicks++;
        boolean adjacent = gameTime == lastAdvanceTick + 1;

        boolean dueBeforeDecay = burnCounter >= BURN_LIMIT;
        if (Math.floorMod(loadedTicks, (long) DECAY_PERIOD) == DECAY_PHASE && !dueBeforeDecay && burnCounter > 0) {
            burnCounter--;
        }

        lastWattage = adjacent ? wattsThisTick : 0L;
        packetsThisTick = 0L;
        wattsThisTick = 0L;
        lastAdvanceTick = gameTime;
    }

    /**
     * Clone all state and advance the clone to {@code gameTime}. The live instance is
     * untouched, so callers can predict counters as if the tick had advanced without
     * mutating real state when the last real tick is stale.
     */
    public ElectricWireState copyForTick(long gameTime) {
        ElectricWireState copy = new ElectricWireState(maximumPacketSize, packetBandwidth, perSegmentLoss);
        copy.packetsThisTick = packetsThisTick;
        copy.wattsThisTick = wattsThisTick;
        copy.lastWattage = lastWattage;
        copy.burnCounter = burnCounter;
        copy.lastAdvanceTick = lastAdvanceTick;
        copy.loadedTicks = loadedTicks;
        copy.advanceTick(gameTime);
        return copy;
    }

    /**
     * Legacy contact damage from {@code lastWattage}: loops the pinned voltage tiers and
     * returns the first index whose threshold is &ge; magnitude, multiplied by 4. If the
     * magnitude exceeds every threshold, the tier equals the array length (16). Equality
     * counts as reaching the next tier boundary (8 =&gt; 0, 32 =&gt; 4, 33 =&gt; 8, huge =&gt; 64).
     */
    public long contactDamage() {
        long magnitude = Math.abs(lastWattage);
        int tier = 0;
        while (tier < VOLTAGE.length && magnitude > VOLTAGE[tier]) {
            tier++;
        }
        return (long) tier * 4L;
    }

    private static long addSaturated(long a, long b) {
        long result = a + b;
        if (((a ^ result) & (b ^ result)) < 0) {
            return a < 0 ? Long.MIN_VALUE : Long.MAX_VALUE;
        }
        return result;
    }

    private static long saturatedMultiply(long a, long b) {
        if (a == 0 || b == 0) {
            return 0L;
        }
        try {
            return Math.multiplyExact(a, b);
        } catch (ArithmeticException ex) {
            return ((a < 0) ^ (b < 0)) ? Long.MIN_VALUE : Long.MAX_VALUE;
        }
    }
}
