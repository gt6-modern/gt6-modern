// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

/**
 * The machine-local environment snapshot the Bumbliary ticks against.
 *
 * <p>Behavioral port of the legacy environment inputs (pinned legacy
 * {@code 3703e403}): {@code WD.envTemp} Kelvin temperature, the biome
 * {@code rainfall} humidity, whether the machine sees the sky ({@code mSky}),
 * rain/thunder state and the daytime flag.</p>
 */
public record BumbliaryEnvironment(
        long temperatureK,
        float humidity,
        boolean sky,
        boolean raining,
        boolean thundering,
        boolean daytime) {

    /** Legacy {@code DEFAULT_ENVIRONMENT_TEMPERATURE} placeholder before first sampling. */
    public static final long DEFAULT_TEMPERATURE = 295;

    public static final BumbliaryEnvironment DEFAULT =
        new BumbliaryEnvironment(DEFAULT_TEMPERATURE, 1.0F, false, false, false, true);
}
