// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import org.gt6modern.neoforge.block.CatalogColoredBlock;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class StandaloneColorStateTest {
    @Test
    void registeredSourceColoredBlocksCanActuallyRepresentAllSixteenColors() {
        for (String path : List.of("asphalt", "cfoam", "cfoam_fresh", "concrete",
                "concrete_reinforced", "glass", "glass_glow")) {
            var block = Gt6Blocks.catalogStandaloneBlocks().get(
                ResourceLocation.fromNamespaceAndPath("gt6modern", path)).get();
            var color = block.getStateDefinition().getProperty("color");
            assertNotNull(color, path + " must carry its source color in placed state");
            assertEquals(16, color.getPossibleValues().size(), path);
            for (int index = 0; index < 16; index++) {
                var state = block.defaultBlockState().setValue(CatalogColoredBlock.COLOR, index);
                var picked = block.getCloneItemStack(null, BlockPos.ZERO, state);
                assertEquals(Integer.toString(index), picked.get(DataComponents.BLOCK_STATE).properties().get("color"));
                assertEquals(StandaloneBlockColors.block(state, null, BlockPos.ZERO, 0),
                    StandaloneBlockColors.item(picked, 0));
            }
        }
    }
}
