// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

/** Pinned MultiTileEntityTurbineSteam: a real steam tank feeds two conversion passes. */
public final class SteamTurbine {
    public static final int STEAM_PER_EU = 2;
    // The turbine declares this locally; the unrelated CS global is 160.
    public static final int STEAM_PER_WATER = 200;
    private final long input;
    private final long output;
    private final EnergyConverterLogic converter;
    private int steam;
    private long storage;
    private long pending;
    private int remainder;
    private int mode;
    private boolean stopped;
    private boolean reversed;

    public SteamTurbine(long input, long output) {
        if (input <= 16 || input > Integer.MAX_VALUE / 8 || output <= 0 || output > input)
            throw new IllegalArgumentException("Invalid turbine parameters");
        this.input = input;
        this.output = output;
        converter = new EnergyConverterLogic(input, output, output / 2, output * 2, 1, true, true);
    }

    public long inputRecommended() { return input; }
    public long outputRecommended() { return output; }
    public int tankCapacity() { return Math.toIntExact(input * 8); }
    public Snapshot snapshot() { return new Snapshot(1, steam, storage, pending, remainder, mode, stopped, reversed); }
    public record Snapshot(int schema, int steam, long storage, long pending, int remainder,
                           int mode, boolean stopped, boolean reversed) { }
    public record Tick(long signedOutput, int consumedSteam, int distilledWater, boolean active) { }

    public int fill(int offered, boolean simulate) {
        if (offered <= 0 || stopped) return 0;
        int accepted = Math.min(offered, tankCapacity() - steam);
        if (!simulate) steam += accepted;
        return accepted;
    }

    /** Stopping prevents new admission, not conversion of already-paid steam/pending energy. */
    public void setStopped(boolean value) { stopped = value; }
    public void setMode(int value) {
        if (value < 0 || value > 15) throw new IllegalArgumentException("Invalid turbine mode");
        mode = value;
    }
    /** Motor reversal clears only the capacitor, never the tank or deferred second half. */
    public void reverse() { storage = 0; reversed = !reversed; }
    public int plunge() { int removed = steam; steam = 0; return removed; }

    public Tick tick() {
        int consumed = 0, water = 0;
        if (pending > 0) {
            storage = Math.addExact(storage, pending);
            pending = 0;
        } else if (steam >= input) {
            consumed = steam;
            pending = consumed / STEAM_PER_EU;
            storage = Math.addExact(storage, pending);
            int total = remainder + consumed;
            water = total / STEAM_PER_WATER;
            remainder = total % STEAM_PER_WATER;
            steam = 0;
        }
        // STEAM is consumption-limited: a full tank clamps to outMax rather than overloading.
        // The source waste drain applies even without a receiver and even below outputMin.
        var result = converter.convert(storage, mode, 3);
        storage = result.storageEnergy();
        return new Tick(reversed ? -result.outputUnits() : result.outputUnits(), consumed, water,
            result.canEmit());
    }

    public void restore(Snapshot value) {
        if (value == null || value.schema() != 1 || value.steam() < 0 || value.steam() > tankCapacity()
                || value.storage() < 0 || value.storage() > Long.MAX_VALUE / output - input * 4
                || value.pending() < 0 || value.pending() > tankCapacity() / STEAM_PER_EU
                || value.remainder() < 0 || value.remainder() >= STEAM_PER_WATER
                || value.mode() < 0 || value.mode() > 15)
            throw new IllegalArgumentException("Invalid turbine snapshot");
        steam = value.steam(); storage = value.storage(); pending = value.pending();
        remainder = value.remainder(); mode = value.mode(); stopped = value.stopped(); reversed = value.reversed();
    }
}
