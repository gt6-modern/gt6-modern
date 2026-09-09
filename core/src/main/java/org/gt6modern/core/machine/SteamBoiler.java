// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;

/** Bronze 1202 conversion, cooling and pressure from MultiTileEntityBoilerTank. */
public final class SteamBoiler {
    public record Snapshot(int schema, long heat, int water, boolean distilled, long steam,
                           int efficiency, int cooldown) {
        public Snapshot {
            if (schema != 1 || heat < 0 || water < 0 || water > 4000 || steam < 0
                || steam > 509920 || efficiency < 5000 || efficiency > 10000
                || cooldown < 0 || cooldown > 128) throw new IllegalArgumentException("invalid boiler state");
        }
    }
    private Snapshot state = new Snapshot(1, 0, 0, false, 0, 10000, 128);
    public Snapshot snapshot() { return state; }
    public void restore(Snapshot value) { state = Objects.requireNonNull(value); }
    public int fillWater(int amount, boolean distilled, boolean simulate) {
        if (amount <= 0 || (state.water > 0 && state.distilled != distilled)) return 0;
        int accepted = Math.min(amount, 4000-state.water);
        if (!simulate) state = new Snapshot(1, state.heat, state.water+accepted, distilled,
            state.steam, state.efficiency, state.cooldown);
        return accepted;
    }
    public boolean receiveHeat(long amount, boolean simulate) {
        if (amount <= 0 || amount > Long.MAX_VALUE-state.heat) return false;
        if (!simulate) state = new Snapshot(1, state.heat+amount, state.water, state.distilled,
            state.steam, state.efficiency, Math.max(32, state.cooldown));
        return true;
    }
    public void tick(boolean calcificationRoll) {
        // A restored, already overpressurized state is a world hazard, not another
        // conversion opportunity. The host destroys it before running normal transfers.
        if (state.steam >= 480000) return;
        long heat = state.heat, steam = state.steam;
        int water = state.water, efficiency = state.efficiency, cooldown = state.cooldown;
        int conversions = (int)Math.min(187, Math.min(heat/80, water));
        if (conversions > 0) {
            water -= conversions;
            if (calcificationRoll && water > 0 && !state.distilled) efficiency = Math.max(5000, efficiency-conversions);
            steam += (long)conversions*efficiency*160/10000;
            heat -= conversions*80L;
            cooldown = 128;
        }
        if (cooldown-- <= 0) {
            heat = Math.max(0, heat-1536);
            steam = Math.max(0, steam-3072);
            cooldown = heat == 0 ? 128 : 0;
        }
        state = new Snapshot(1, heat, water, state.distilled, steam, efficiency, cooldown);
    }
    public long offeredSteam() {
        long excess = state.steam-240000;
        return excess <= 0 ? 0 : Math.min(excess, excess > 120000 ? 96 : 48);
    }
    public void deliverSteam(long delivered) {
        if (delivered < 0 || delivered > offeredSteam()) throw new IllegalArgumentException("invalid steam delivery");
        state = new Snapshot(1, state.heat, state.water, state.distilled, state.steam-delivered,
            state.efficiency, state.cooldown);
    }
    public boolean explosive() { return state.heat > 480000 || state.steam >= 480000; }
    public int barometer() { return state.steam == 0 ? 0 : state.steam >= 480000 ? 31 : (int)(1 + state.steam*30/480000); }
    public boolean pressurizedBreak() { return barometer() > 4; }
    public float explosionPower() { return (float)Math.max(1, Math.sqrt(state.steam)/100); }
    public float contactDamage() {
        double combined = (double)state.heat + state.steam/2;
        return combined > 2000 ? (float)Math.min(10, combined/2000) : 0;
    }
}
