// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertFalse;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class MaterialDynamicOcclusionTest {
    @Test
    void aMaterialSelectedAtRuntimeCannotPermanentlyOccludeItsNeighboursAsSolidStone() {
        var block = Gt6Blocks.catalogFormBlocks().get(ResourceLocation.fromNamespaceAndPath(
            "gt6modern", "form_block_solid")).get();
        assertFalse(block.defaultBlockState().canOcclude(),
            "The same blockstate can carry translucent materials through its BE");
    }
}
