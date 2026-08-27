// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;

/** Exact weather/daylight and successful-emission semantics of GT6 electric solar panels. */
public final class SolarPanelState {
    private SolarPanelSnapshot snapshot;

    public SolarPanelState(long outputPerTick) {
        snapshot = new SolarPanelSnapshot(1, outputPerTick, 0, false, false, false, false, false);
    }

    public SolarPanelState(SolarPanelSnapshot snapshot) {
        this.snapshot = Objects.requireNonNull(snapshot, "snapshot");
    }

    public SolarPanelSnapshot snapshot() { return snapshot; }

    public void setStopped(boolean stopped) {
        boolean resumed = snapshot.stopped() && !stopped;
        snapshot = copy(snapshot.storedEnergy(), stopped, snapshot.active(), snapshot.emittedEnergy(),
            resumed ? false : snapshot.skyKnown(), snapshot.skyVisible());
    }

    public void invalidateSkyCache() {
        snapshot = copy(snapshot.storedEnergy(), snapshot.stopped(), snapshot.active(),
            snapshot.emittedEnergy(), false, snapshot.skyVisible());
    }

    /**
     * Evaluates generation.  The caller supplies {@code emitted} only after its real
     * receiver dispatch; a rejected dispatch deliberately leaves the offered energy intact.
     */
    public void tick(SolarPanelEnvironment environment, boolean refreshSky, boolean emitted) {
        Objects.requireNonNull(environment, "environment");
        if (snapshot.stopped()) return;
        boolean skyKnown = snapshot.skyKnown();
        boolean skyVisible = snapshot.skyVisible();
        if (!skyKnown || refreshSky) {
            skyKnown = true;
            skyVisible = environment.skyVisible();
        }
        long energy = generated(environment, skyVisible);
        boolean active = energy >= snapshot.minimumOutput();
        boolean success = active && emitted;
        snapshot = copy(success ? 0 : energy, false, active, success, skyKnown, skyVisible);
    }

    /** The literal legacy branch order, isolated for deterministic mutation-sensitive tests. */
    public static long generated(SolarPanelEnvironment environment, boolean skyVisible, long output) {
        if (!skyVisible || environment.thundering()) return 0;
        if (environment.twilightForest()) return output / 2;
        if (environment.daytime()) {
            return environment.raining() && environment.wetBiome() ? output / 8 : output;
        }
        return environment.raining() && environment.wetBiome() ? 0 : output / 8;
    }

    private long generated(SolarPanelEnvironment environment, boolean skyVisible) {
        return generated(environment, skyVisible, snapshot.outputPerTick());
    }

    private SolarPanelSnapshot copy(long stored, boolean stopped, boolean active, boolean emitted,
                                     boolean skyKnown, boolean skyVisible) {
        return new SolarPanelSnapshot(1, snapshot.outputPerTick(), stored, stopped, active,
            emitted, skyKnown, skyVisible);
    }
}
