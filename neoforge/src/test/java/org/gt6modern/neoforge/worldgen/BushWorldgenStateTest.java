// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import net.minecraft.world.level.block.Blocks;
import org.gt6modern.neoforge.block.BushBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/** Locks the legacy WorldgenBushes stage-3 placement contract. */
class BushWorldgenStateTest {
    @Test
    void everyGeneratedBushCellStartsMature() {
        assertEquals(
            3,
            Gt6SurfacePlantFeature.matureBushState(Gt6Blocks.bushBlock())
                .getValue(BushBlock.AGE)
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> Gt6SurfacePlantFeature.matureBushState(Blocks.OAK_LEAVES)
        );
    }
}
