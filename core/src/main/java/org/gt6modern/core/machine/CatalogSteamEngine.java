// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;

/** The 28 catalog piston engines; the separate dedicated Bronze engine retains its contract. */
public final class CatalogSteamEngine {
    public static final int STEAM_PER_BATCH = 200;
    public record Definition(int legacyId, long output, long efficiencyBasisPoints) {
        public Definition {
            if (!catalogId(legacyId) || output <= 0 || output > 256
                || efficiencyBasisPoints < 0 || efficiencyBasisPoints > 10_000) {
                throw new IllegalArgumentException("Invalid catalog steam engine definition");
            }
        }
        public long steamCapacity() { return 400 * output; }
        public long energyCapacity() { return 2_000 * output; }
        public static Definition from(MachineCatalogEntry entry) {
            if (!supports(entry)) throw new IllegalArgumentException("Not a catalog steam engine");
            Definition definition = new Definition(entry.legacyId(), Long.parseLong(entry.output()), entry.efficiency());
            if (entry.capacity() != definition.energyCapacity()) throw new IllegalArgumentException("Unexpected engine capacity");
            return definition;
        }
    }

    public record Snapshot(int version, int legacyId, long steamMb, long storedKu,
                           int state, int piston, boolean active, boolean stopped, boolean emitted) {
        public static final int VERSION = 1;
    }

    /** One natural tick; condensate and offered energy leave this state whether a receiver accepts them. */
    public record TickResult(long batches, long consumedSteam, long producedKu, long condensateMb,
                             long signedOfferKu, long overflowKu, long ventedSteamMb, long stoppedDecayKu) {}

    private final Definition definition;
    private long steamMb, storedKu;
    private int state, piston;
    private boolean active, stopped, emitted;

    public CatalogSteamEngine(Definition definition) { this.definition = Objects.requireNonNull(definition); }

    public static boolean supports(MachineCatalogEntry entry) {
        return entry.family() == MachineFamily.STEAM_ENGINE && entry.legacyClass().equals("MultiTileEntityEngineSteam")
            && catalogId(entry.legacyId());
    }

    private static boolean catalogId(int id) {
        return id >= 1300 && id <= 1313 || id >= 1350 && id <= 1363;
    }

    public Definition definition() { return definition; }
    public long steamMb() { return steamMb; }
    public long storedKu() { return storedKu; }
    public boolean stopped() { return stopped; }
    public boolean active() { return active; }

    public long fillSteam(long amount, boolean simulate) {
        if (amount <= 0 || stopped) return 0;
        long accepted = Math.min(amount, definition.steamCapacity() - steamMb);
        if (!simulate) steamMb += accepted;
        return accepted;
    }

    public void setStopped(boolean value) { stopped = value; }

    public TickResult tick(long localTimer, boolean syncSecond) {
        if (localTimer < 0) throw new IllegalArgumentException("Negative engine timer");
        if (active && localTimer % (32 - state) == 0) piston = (piston + 1) & 3;
        long batches = 0, produced = 0;
        if (!stopped) {
            batches = steamMb / STEAM_PER_BATCH;
            steamMb -= batches * STEAM_PER_BATCH;
            // Aggregate units conversion, not floor-rounded once per batch.
            produced = batches * 100 * definition.efficiencyBasisPoints() / 10_000;
            storedKu += produced;
        }
        long capacity = definition.energyCapacity();
        if (syncSecond) state = (int) Math.min(31, storedKu * 32 / capacity);
        long output = definition.output() * (state + 1) / 16;
        active = !stopped && storedKu > output && output * 2 > definition.output();
        emitted = false;
        long offer = 0;
        if (active) {
            offer = piston > 1 ? -output : output;
            storedKu -= output;
        }
        long overflow = 0, vented = 0, decay = 0;
        if (storedKu >= capacity) {
            overflow = storedKu - (capacity - 1);
            storedKu = capacity - 1;
            if (state > 30) {
                stopped = true;
                vented = steamMb;
                steamMb = 0;
            } else state = 31;
        }
        if (stopped && storedKu > 0) {
            decay = Math.min(storedKu, Math.max(1, capacity / 64));
            storedKu -= decay;
        }
        return new TickResult(batches, batches * STEAM_PER_BATCH, produced, batches, offer, overflow, vented, decay);
    }

    /** Delivery is observational; the legacy piston spends its offered amount irrespective of receipt. */
    public void recordDelivery(boolean accepted) { emitted = accepted && active; }

    public Snapshot snapshot() {
        return new Snapshot(Snapshot.VERSION, definition.legacyId(), steamMb, storedKu, state, piston, active, stopped, emitted);
    }

    public void restore(Snapshot candidate) {
        Objects.requireNonNull(candidate);
        if (candidate.version() != Snapshot.VERSION || candidate.legacyId() != definition.legacyId()
            || candidate.steamMb() < 0 || candidate.steamMb() > definition.steamCapacity()
            || candidate.storedKu() < 0 || candidate.storedKu() >= definition.energyCapacity()
            || candidate.state() < 0 || candidate.state() > 31 || candidate.piston() < 0 || candidate.piston() > 3
            || candidate.emitted() && !candidate.active()) {
            throw new IllegalArgumentException("Invalid or foreign catalog steam engine snapshot");
        }
        steamMb = candidate.steamMb(); storedKu = candidate.storedKu();
        state = candidate.state(); piston = candidate.piston(); active = candidate.active();
        stopped = candidate.stopped(); emitted = candidate.emitted();
    }
}
