// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Random;
import org.gt6modern.core.worldgen.FluidSpringDefinition;

/** Shared Minecraft-free ordering kernel for the legacy spring body loop. */
final class FluidSpringBodyScheduler {
    private FluidSpringBodyScheduler() { }

    static boolean placeBody(Access access, int minX, int maxX, int minZ, int maxZ,
                             int floorY, Random random, FluidSpringDefinition spring) {
        boolean bodyPlaced = false;
        for (int i = 0; i <= 6; i++) {
            for (int x = minX + i; x <= maxX - i; x++) {
                for (int z = minZ + i; z <= maxZ - i; z++) {
                    int sealY = floorY + i + 1;
                    if (!access.isSolid(x, sealY, z) && access.canWrite(x, sealY, z)) {
                        access.setSeal(x, sealY, z);
                    }
                    if (i > 0 && access.canWrite(x, floorY + i, z)) {
                        bodyPlaced |= access.setBody(x, floorY + i, z);
                    }
                    // Legacy WorldgenFluidSpring L77-L79: draw, then probe.
                    if (spring.hasSpringFluid() && i > 2 && random.nextInt(16) == 0
                            && access.isBedrock(x, floorY, z)) {
                        access.placeSpring(x, floorY, z, spring);
                    }
                }
            }
        }
        return bodyPlaced;
    }

    interface Access {
        boolean isSolid(int x, int y, int z);
        boolean canWrite(int x, int y, int z);
        boolean setSeal(int x, int y, int z);
        boolean setBody(int x, int y, int z);
        boolean isBedrock(int x, int y, int z);
        boolean placeSpring(int x, int y, int z, FluidSpringDefinition spring);
    }
}
