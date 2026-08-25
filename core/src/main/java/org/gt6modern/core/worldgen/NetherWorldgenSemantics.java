// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

/**
 * T127G-W-I2 (D100): explicit Nether dimension constants that the 1.21.1
 * platform no longer derives the way 1.7.10 did.
 *
 * <p>Legacy {@code WD.waterLevel} (WD.java L429-L430,
 * {@code tWorld.provider.hasNoSky ? 31 : 62}) used the Nether's skyless
 * dimension type to pin the effective water level to Y=31 - the surface of
 * the 1.7.10 Nether lava sea. Modern {@code Level#getSeaLevel()} carries no
 * Nether definition (it falls back to 63), so the bedrock-ore trail upper
 * bound and every later Nether decoration anchor must read this constant
 * instead (decision D100).</p>
 */
public final class NetherWorldgenSemantics {
    /** Legacy Nether water level = lava-sea surface (WD.java L429-L430). */
    public static final int WATER_LEVEL = 31;

    private NetherWorldgenSemantics() {
    }
}
