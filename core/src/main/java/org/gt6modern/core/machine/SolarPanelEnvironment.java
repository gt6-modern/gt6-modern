// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

/** Minecraft-free observation used by an electric solar panel tick. */
public record SolarPanelEnvironment(
    boolean skyVisible,
    boolean thundering,
    boolean twilightForest,
    boolean daytime,
    boolean raining,
    boolean wetBiome
) {
}
