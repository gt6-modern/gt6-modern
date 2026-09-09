// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.PipeBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class StandaloneBarsPresentationTest {
    @Test
    void registeredBarsExposeNativeFourWayConnectionShapes() {
        for (String material : List.of("wood", "brass", "steel", "titanium", "tungstensteel", "adamantium")) {
            var block = Gt6Blocks.catalogStandaloneBlocks().get(ResourceLocation.fromNamespaceAndPath(
                "gt6modern", "bars_" + material)).get();
            assertInstanceOf(IronBarsBlock.class, block, material);
            assertEquals(false, block.defaultBlockState().getValue(PipeBlock.NORTH));
            assertEquals(false, block.defaultBlockState().getValue(PipeBlock.EAST));
            assertEquals(false, block.defaultBlockState().getValue(PipeBlock.SOUTH));
            assertEquals(false, block.defaultBlockState().getValue(PipeBlock.WEST));
        }
    }
}
