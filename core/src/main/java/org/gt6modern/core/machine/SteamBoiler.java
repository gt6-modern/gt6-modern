// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;

/** Single-block boiler conversion, cooling and pressure from MultiTileEntityBoilerTank. */
public final class SteamBoiler {
    public record Snapshot(int schema, int legacyId, long heat, int water, boolean distilled, long steam,
                           int efficiency, int cooldown) {
        /** The original Bronze 1202 snapshot API remains source- and behavior-compatible. */
        public Snapshot(int schema, long heat, int water, boolean distilled, long steam,
                        int efficiency, int cooldown) {
            this(schema, 1202, heat, water, distilled, steam, efficiency, cooldown);
        }
        public Snapshot {
            if (schema != 1 || heat < 0 || water < 0 || water > 4000 || steam < 0
                || steam > maximumSteam(legacyId) || efficiency < 5000 || efficiency > 10000
                || cooldown < 0 || cooldown > 128) throw new IllegalArgumentException("invalid boiler state");
        }
    }
    private final int legacyId;
    private final int output;
    private Snapshot state;

    public SteamBoiler() { this(1202); }
    public SteamBoiler(int legacyId) {
        this.output = outputFor(legacyId);
        this.legacyId = legacyId;
        state = new Snapshot(1, legacyId, 0, 0, false, 0, 10000, 128);
    }
    public static boolean supports(int legacyId) {
        return legacyId >= 1200 && legacyId <= 1212 || legacyId >= 1250 && legacyId <= 1262;
    }
    private static int outputFor(int legacyId) {
        if (!supports(legacyId)) throw new IllegalArgumentException("unknown boiler identity");
        int ordinary = switch (legacyId >= 1250 ? legacyId - 50 : legacyId) {
            case 1200, 1203 -> 32;
            case 1201 -> 40;
            case 1202, 1210 -> 48;
            case 1211 -> 56;
            case 1204 -> 64;
            case 1205 -> 192;
            case 1206, 1209 -> 224;
            case 1207, 1208 -> 256;
            case 1212 -> 512;
            default -> throw new IllegalArgumentException("unknown boiler identity");
        };
        return legacyId >= 1250 ? ordinary * 4 : ordinary;
    }
    private static long maximumSteam(int legacyId) {
        long capacity = outputFor(legacyId) * 10000L;
        // Preserve the old Bronze bound, and bind other variants to their own
        // capacity plus one live conversion (before output and the hazard check).
        return capacity + Math.min(4000, capacity / 2560) * 160;
    }
    public int legacyId() { return legacyId; }
    public int outputPerTick() { return output; }
    public long capacity() { return output * 10000L; }
    public int conversionLimit() { return (int)(capacity() / 2560); }
    public Snapshot snapshot() { return state; }
    public void restore(Snapshot value) {
        Objects.requireNonNull(value);
        if (value.legacyId != legacyId) throw new IllegalArgumentException("foreign boiler identity");
        state = value;
    }
    public int fillWater(int amount, boolean distilled, boolean simulate) {
        if (amount <= 0 || (state.water > 0 && state.distilled != distilled)) return 0;
        int accepted = Math.min(amount, 4000-state.water);
        if (!simulate) state = new Snapshot(1, legacyId, state.heat, state.water+accepted, distilled,
            state.steam, state.efficiency, state.cooldown);
        return accepted;
    }
    public boolean receiveHeat(long amount, boolean simulate) {
        if (amount <= 0 || amount > Long.MAX_VALUE-state.heat) return false;
        if (!simulate) state = new Snapshot(1, legacyId, state.heat+amount, state.water, state.distilled,
            state.steam, state.efficiency, Math.max(32, state.cooldown));
        return true;
    }
    public void tick(boolean calcificationRoll) {
        // A restored, already overpressurized state is a world hazard, not another
        // conversion opportunity. The host destroys it before running normal transfers.
        if (state.steam >= capacity()) return;
        long heat = state.heat, steam = state.steam;
        int water = state.water, efficiency = state.efficiency, cooldown = state.cooldown;
        int conversions = (int)Math.min(conversionLimit(), Math.min(heat/80, water));
        if (conversions > 0) {
            water -= conversions;
            if (calcificationRoll && water > 0 && !state.distilled) efficiency = Math.max(5000, efficiency-conversions);
            steam += (long)conversions*efficiency*160/10000;
            heat -= conversions*80L;
            cooldown = 128;
        }
        if (cooldown-- <= 0) {
            heat = Math.max(0, heat-output*32L);
            steam = Math.max(0, steam-output*64L);
            cooldown = heat == 0 ? 128 : 0;
        }
        state = new Snapshot(1, legacyId, heat, water, state.distilled, steam, efficiency, cooldown);
    }
    public long offeredSteam() {
        long excess = state.steam-capacity()/2;
        return excess <= 0 ? 0 : Math.min(excess, excess > capacity()/4 ? output*2L : output);
    }
    public void deliverSteam(long delivered) {
        if (delivered < 0 || delivered > offeredSteam()) throw new IllegalArgumentException("invalid steam delivery");
        state = new Snapshot(1, legacyId, state.heat, state.water, state.distilled, state.steam-delivered,
            state.efficiency, state.cooldown);
    }
    public boolean explosive() { return state.heat > capacity() || state.steam >= capacity(); }
    public int barometer() { return state.steam == 0 ? 0 : state.steam >= capacity() ? 31 : (int)(1 + state.steam*30/capacity()); }
    public boolean pressurizedBreak() { return barometer() > 4; }
    public float explosionPower() { return (float)Math.max(1, Math.sqrt(state.steam)/100); }
    public float contactDamage() {
        double combined = (double)state.heat + state.steam/2;
        return combined > 2000 ? (float)Math.min(10, combined/2000) : 0;
    }
}
