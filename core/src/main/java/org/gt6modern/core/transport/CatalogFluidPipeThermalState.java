// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

/**
 * Pure retained-temperature state for a B04 fluid pipe thermal core.
 *
 * <p>Holds the retained temperature in kelvin and tracks whether the current
 * observation round has already seen a positive-amount channel.</p>
 */
public final class CatalogFluidPipeThermalState {

    private long temperatureKelvin = 293L;
    private boolean observedPositive;

    public CatalogFluidPipeThermalState() {}

    public void beginObservation() {
        observedPositive = false;
    }

    public void observeChannel(long amount, long temperatureKelvin) {
        if (amount <= 0L) {
            return;
        }
        if (!observedPositive) {
            this.temperatureKelvin = temperatureKelvin;
            observedPositive = true;
        } else if (temperatureKelvin > this.temperatureKelvin) {
            this.temperatureKelvin = temperatureKelvin;
        }
    }

    public void endObservation(long ambientKelvin) {
        if (observedPositive) {
            return;
        }
        if (temperatureKelvin < ambientKelvin) {
            temperatureKelvin++;
        } else if (temperatureKelvin > ambientKelvin) {
            temperatureKelvin--;
        }
    }

    public long temperatureKelvin() {
        return temperatureKelvin;
    }

    /** Pinned pipe contact: multiplier 1, minimum 1 and cap 5; observation is unchanged. */
    public float contactDamage() {
        if (temperatureKelvin > 320) {
            return Math.max(1F, Math.min(5F, (temperatureKelvin - 300) / 50F));
        }
        if (temperatureKelvin < 260) {
            // Clamp before subtraction: the observation state also accepts signed long samples.
            return temperatureKelvin <= 145 ? 5F : Math.max(1F, (270 - temperatureKelvin) / 25F);
        }
        return 0F;
    }
    /** Pinned gas leakage: multiplier 2, minimum 1 and cap 10. */
    public float gasLeakDamage() {
        if (temperatureKelvin > 320) {
            return Math.max(1F, Math.min(10F, (temperatureKelvin - 300) / 25F));
        }
        if (temperatureKelvin < 260) {
            return temperatureKelvin <= 145 ? 10F : Math.max(1F, (270 - temperatureKelvin) / 12.5F);
        }
        return 0F;
    }
    /** Source checks retained heat for every channel, including empty channels. */
    public boolean overheated(long maximumKelvin) {
        return temperatureKelvin > maximumKelvin;
    }
}
