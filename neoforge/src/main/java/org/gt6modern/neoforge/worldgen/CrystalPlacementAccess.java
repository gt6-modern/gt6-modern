// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

/** Small production boundary used by the crystal planner and its level adapter. */
interface CrystalPlacementAccess {
    boolean isAir(int x, int y, int z);
    boolean isRockContact(int x, int y, int z);
    boolean canWrite(int x, int y, int z);
    boolean setCrystal(int x, int y, int z, int variant);
    boolean isCrystal(int x, int y, int z);
}
