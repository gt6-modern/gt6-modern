// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.fluid;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/** Locks the nine GT-owned fluids which already have registered world blocks. */
class FluidWorldBlockAssociationTest {
    @Test
    void everyWorldPlacedFluidCreatesItsRegisteredLiquidBlock() {
        Map<ResourceLocation, Supplier<Block>> blocks = new LinkedHashMap<>();
        blocks.putAll(Gt6Blocks.fluidBodyBlocks());
        blocks.putAll(Gt6Blocks.surfaceWaterBlocks());
        assertEquals(9, blocks.size(), "world-placed GT fluid carrier census");

        blocks.forEach((id, block) -> assertEquals(
            block.get(),
            Gt6Fluids.source(FluidId.parse(id.toString()))
                .get().defaultFluidState().createLegacyBlock().getBlock(),
            id.toString()
        ));
    }
}
