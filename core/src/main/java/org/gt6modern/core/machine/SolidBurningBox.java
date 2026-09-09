// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;

/** Bronze 1102 semantics from MultiTileEntityGeneratorSolid; coal/charcoal M1 fuel slice. */
public final class SolidBurningBox {
    public enum Fuel { COAL, CHARCOAL }
    public record Snapshot(int schema, Fuel fuel, int fuelCount, Fuel ash, int ashCount,
                           Fuel pendingType, int pendingAsh, long heat, boolean burning) {
        public Snapshot {
            if (schema != 1 || fuelCount < 0 || fuelCount > 64 || ashCount < 0 || ashCount > 64
                || pendingAsh < 0 || pendingAsh > 1 || heat < 0 || heat > 30047
                || (fuelCount > 0 && fuel == null) || (ashCount > 0 && ash == null)
                || (pendingAsh > 0 && pendingType == null)) throw new IllegalArgumentException("invalid solid box state");
        }
    }
    public record Tick(long heat, boolean burnFront) {}
    private Snapshot state = new Snapshot(1, null, 0, null, 0, null, 0, 0, false);
    public Snapshot snapshot() { return state; }
    public void restore(Snapshot value) { state = Objects.requireNonNull(value); }
    public void ignite() { state = copy(state.fuelCount, state.ash, state.ashCount, state.pendingType, state.pendingAsh, state.heat, true); }
    public int insert(Fuel fuel, int amount, boolean simulate) {
        Objects.requireNonNull(fuel);
        if (amount <= 0 || (state.fuelCount > 0 && state.fuel != fuel)) return 0;
        int accepted = Math.min(amount, 64 - state.fuelCount);
        if (!simulate) state = new Snapshot(1, fuel, state.fuelCount + accepted, state.ash,
            state.ashCount, state.pendingType, state.pendingAsh, state.heat, state.burning);
        return accepted;
    }
    public int extractAsh(int amount, boolean simulate) {
        int result = Math.min(Math.max(0, amount), state.ashCount);
        if (!simulate) state = copy(state.fuelCount, state.ash, state.ashCount-result,
            state.pendingType, state.pendingAsh, state.heat, state.burning);
        return result;
    }
    public int extractFuel(int amount, boolean simulate) {
        if (state.burning) return 0;
        int result = Math.min(Math.max(0, amount), state.fuelCount);
        if (!simulate) state = copy(state.fuelCount-result, state.ash, state.ashCount,
            state.pendingType, state.pendingAsh, state.heat, false);
        return result;
    }
    public Tick tick(boolean air) {
        if (!state.burning) return new Tick(0, false);
        long offered = state.heat >= 24 ? 24 : 0;
        long heat = state.heat - offered;
        boolean burnFront = heat < 48;
        int fuel = state.fuelCount, ash = state.ashCount, pending = state.pendingAsh;
        Fuel ashType = state.ash, pendingType = state.pendingType;
        if (burnFront) {
            if (pending > 0 && ash < 64 && (ash == 0 || ashType == pendingType)) {
                ashType = pendingType;
                ash += pending;
                pending = 0;
            }
            if (pending == 0 && fuel > 0 && air) {
                fuel--;
                // RecipeMapFurnaceFuel: 1600 furnace ticks * 25 GU; MT Coal/Charcoal U/4 ash.
                heat += 30000;
                pendingType = state.fuel;
                pending = 1;
            }
        }
        state = copy(fuel, ashType, ash, pendingType, pending, heat, heat >= 24);
        return new Tick(offered, burnFront);
    }
    private Snapshot copy(int fuel, Fuel ashType, int ash, Fuel pendingType, int pending,
                          long heat, boolean burning) {
        return new Snapshot(1, state.fuel, fuel, ashType, ash, pendingType, pending, heat, burning);
    }
}
